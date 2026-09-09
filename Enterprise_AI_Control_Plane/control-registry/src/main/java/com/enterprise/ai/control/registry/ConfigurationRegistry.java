package com.enterprise.ai.control.registry;

import com.enterprise.ai.control.common.audit.AuditAction;
import com.enterprise.ai.control.common.audit.AuditEvent;
import com.enterprise.ai.control.common.domain.ConfigurationObject;
import com.enterprise.ai.control.common.domain.ConfigurationVersion;
import com.enterprise.ai.control.common.event.ConfigurationLifecycleEvent;
import com.enterprise.ai.control.common.exception.ConfigurationNotFoundException;
import com.enterprise.ai.control.common.exception.DuplicateConfigurationException;
import com.enterprise.ai.control.common.exception.ErrorCode;
import com.enterprise.ai.control.common.identity.Actor;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import com.enterprise.ai.control.common.lifecycle.LifecycleState;
import com.enterprise.ai.control.common.spec.ConfigurationSpec;
import com.enterprise.ai.control.common.spec.SpecificationCodec;
import com.enterprise.ai.control.common.spi.AuditRecorder;
import com.enterprise.ai.control.common.spi.ConfigurationCatalog;
import com.enterprise.ai.control.common.spi.ControlPlaneEventPublisher;
import com.enterprise.ai.control.common.validation.ValidationResult;
import com.enterprise.ai.control.registry.entity.ConfigurationObjectEntity;
import com.enterprise.ai.control.registry.entity.ConfigurationVersionEntity;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one registry, serving all ten.
 *
 * <p>Every operation the architecture attributes to a {@code PromptRegistry}, a
 * {@code BudgetPolicyRegistry} or a {@code ModelProfileRegistry} is a call to
 * this class with a different {@link ConfigurationKind}. Ten classes would have
 * been ten copies of the same version-successor rule, the same duplicate
 * detection, the same publish-and-deprecate sequence and the same audit calls —
 * and the copies would have drifted, because the first registry to need a fix
 * would be the only one to get it.
 *
 * <p>What actually differs per registry is the specification, and that is
 * expressed as a sealed type rather than as a class hierarchy of services.
 *
 * <h2>Transactions</h2>
 *
 * <p>Every mutating method is transactional and writes its audit record inside
 * that transaction. A change that commits without evidence, or evidence for a
 * change that rolled back, are both worse than a failed request.
 */
public class ConfigurationRegistry implements ConfigurationCatalog {

    private static final Logger log = LoggerFactory.getLogger(ConfigurationRegistry.class);

    private final ConfigurationObjectRepository objects;
    private final ConfigurationVersionRepository versions;
    private final SpecificationCodec codec;
    private final ReferenceValidator referenceValidator;
    private final AuditRecorder audit;
    private final ControlPlaneEventPublisher events;
    private final Clock clock;

    public ConfigurationRegistry(ConfigurationObjectRepository objects,
                                 ConfigurationVersionRepository versions,
                                 SpecificationCodec codec,
                                 ReferenceValidator referenceValidator,
                                 AuditRecorder audit,
                                 ControlPlaneEventPublisher events,
                                 Clock clock) {
        this.objects = objects;
        this.versions = versions;
        this.codec = codec;
        this.referenceValidator = referenceValidator;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- objects

    /**
     * Registers a new object in a registry.
     *
     * <p>Creates identity only. A registered object with no versions is a valid,
     * useful state — it is what an owner creates before authoring a first draft,
     * and what lets a use case be reviewed for ownership before any content
     * exists.
     */
    @Transactional
    public ConfigurationObject register(ConfigurationKind kind, String objectId, String displayName,
                                        String owner, Map<String, String> labels, Actor actor,
                                        String correlationId) {
        requireIdentifier(kind, objectId);
        if (objects.existsById(ConfigurationObjectEntity.idOf(kind, objectId))) {
            throw new DuplicateConfigurationException(kind, objectId);
        }
        Instant now = clock.instant();
        ConfigurationObject object = ConfigurationObject.register(kind, objectId, displayName, owner,
                labels, actor.subject(), now);
        objects.save(ConfigurationObjectEntity.from(object));

        audit.record(AuditEvent.by(actor, AuditAction.OBJECT_REGISTERED, correlationId, now)
                .on(kind, objectId, null)
                .build());
        events.publish(ConfigurationLifecycleEvent.registered(kind, objectId, actor, correlationId, now));
        log.info("registered {} '{}' owner={} by={}", kind, objectId, owner, actor.subject());
        return object;
    }

    /** Updates descriptive metadata. Not versioned — but audited. */
    @Transactional
    public ConfigurationObject updateMetadata(ConfigurationKind kind, String objectId,
                                              String displayName, String owner,
                                              Map<String, String> labels, Actor actor,
                                              String correlationId) {
        ConfigurationObjectEntity entity = requireObject(kind, objectId);
        ConfigurationObject before = entity.toDomain();
        Instant now = clock.instant();
        ConfigurationObject after = before.withMetadata(displayName, owner, labels, now);
        objects.save(entity.apply(after));

        audit.record(AuditEvent.by(actor, AuditAction.OBJECT_METADATA_CHANGED, correlationId, now)
                .on(kind, objectId, null)
                .changing("owner=" + before.owner(), "owner=" + after.owner())
                .build());
        return after;
    }

    // --------------------------------------------------------------- versions

    /**
     * Authors a new immutable version.
     *
     * <p>Rejects a specification identical to one this object already has. That
     * is the difference between a history a reviewer can read and a history that
     * records every run of a deployment pipeline.
     *
     * @param bump which component the new version increments
     */
    @Transactional
    public ConfigurationVersion createVersion(ConfigurationKind kind, String objectId,
                                              ConfigurationSpec spec, SemanticVersion.Bump bump,
                                              String changeReason, Actor actor,
                                              String correlationId) {
        ConfigurationObjectEntity objectEntity = requireObject(kind, objectId);
        requireSpecKind(kind, spec);
        requireReason(changeReason);

        ValidationResult validation = ValidationResult.empty();
        spec.validate(validation);
        referenceValidator.validate(kind, objectId, spec, validation);
        validation.throwIfInvalid("cannot create a version of " + kind + " '" + objectId + "'");

        String checksum = codec.checksum(spec);
        if (versions.existsByKindAndObjectIdAndSpecChecksum(kind, objectId, checksum)) {
            throw new DuplicateConfigurationException(
                    "this specification is byte-identical to an existing version of " + kind
                            + " '" + objectId + "'; there is nothing to version");
        }

        ConfigurationObject object = objectEntity.toDomain();
        SemanticVersion next = object.nextVersion(bump);
        if (versions.findVersion(kind, objectId, next.major(), next.minor(), next.patch()).isPresent()) {
            throw new DuplicateConfigurationException(kind, objectId, next.toString());
        }

        Instant now = clock.instant();
        ConfigurationVersion version = ConfigurationVersion.draft(kind, objectId, next, spec,
                checksum, changeReason, actor, now);
        versions.save(ConfigurationVersionEntity.from(version, codec.toJson(spec)));
        objects.save(objectEntity.apply(object.withLatestVersion(next, now)));

        audit.record(AuditEvent.by(actor, AuditAction.VERSION_CREATED, correlationId, now)
                .on(kind, objectId, next.toString())
                .changing(null, codec.toJson(spec))
                .because(changeReason)
                .build());
        events.publish(ConfigurationLifecycleEvent.of(version, ConfigurationLifecycleEvent.Action.CREATED,
                actor, correlationId, changeReason, now));
        log.info("created {} version {} by={}", version.coordinates(), next, actor.subject());
        return version;
    }

    /**
     * Replaces the specification of a draft.
     *
     * <p>The only in-place edit this plane permits, and only in {@code DRAFT}.
     * Anything further along is frozen; {@link ConfigurationVersion#withSpec}
     * enforces that rather than this method, so the rule holds on every path to
     * an edit rather than on this one.
     */
    @Transactional
    public ConfigurationVersion updateDraft(ConfigurationKind kind, String objectId,
                                            SemanticVersion versionNumber, ConfigurationSpec spec,
                                            String changeReason, Actor actor, String correlationId) {
        ConfigurationVersionEntity entity = requireVersion(kind, objectId, versionNumber);
        requireSpecKind(kind, spec);
        ConfigurationVersion existing = toDomain(entity);

        ValidationResult validation = ValidationResult.empty();
        spec.validate(validation);
        referenceValidator.validate(kind, objectId, spec, validation);
        validation.throwIfInvalid("cannot update " + existing.coordinates());

        String before = entity.getSpec();
        String checksum = codec.checksum(spec);
        ConfigurationVersion updated = existing.withSpec(spec, checksum, changeReason);
        String after = codec.toJson(spec);
        versions.save(entity.apply(updated, after));

        Instant now = clock.instant();
        audit.record(AuditEvent.by(actor, AuditAction.VERSION_EDITED, correlationId, now)
                .on(kind, objectId, versionNumber.toString())
                .changing(before, after)
                .because(changeReason)
                .build());
        return updated;
    }

    /** Submits a draft for review, freezing it. */
    @Transactional
    public ConfigurationVersion submitForReview(ConfigurationKind kind, String objectId,
                                                SemanticVersion versionNumber, Actor actor,
                                                String correlationId) {
        return transition(kind, objectId, versionNumber, ConfigurationVersion::submitForReview,
                AuditAction.VERSION_SUBMITTED, ConfigurationLifecycleEvent.Action.SUBMITTED,
                actor, correlationId, null);
    }

    /**
     * Records a reviewer's approval.
     *
     * <p>The separation-of-duties check lives in
     * {@link ConfigurationVersion#approve}, not here. Whether an approver may be
     * the author is a property of the version, and enforcing it in the aggregate
     * means it holds for the REST endpoint, for a bulk operation and for anything
     * added later — rather than for whichever entry points remembered to ask.
     */
    @Transactional
    public ConfigurationVersion approve(ConfigurationKind kind, String objectId,
                                        SemanticVersion versionNumber, Actor approver,
                                        String comment, String correlationId) {
        Instant now = clock.instant();
        return transition(kind, objectId, versionNumber, version -> version.approve(approver, now),
                AuditAction.VERSION_APPROVED, ConfigurationLifecycleEvent.Action.APPROVED,
                approver, correlationId, comment);
    }

    /** Sends a version under review back to its author. */
    @Transactional
    public ConfigurationVersion requestChanges(ConfigurationKind kind, String objectId,
                                               SemanticVersion versionNumber, Actor reviewer,
                                               String comment, String correlationId) {
        requireReason(comment);
        return transition(kind, objectId, versionNumber, ConfigurationVersion::requestChanges,
                AuditAction.VERSION_REJECTED, ConfigurationLifecycleEvent.Action.REJECTED,
                reviewer, correlationId, comment);
    }

    /**
     * Makes an approved version live, and steps the previous one aside.
     *
     * <p>The two happen together and in one transaction on purpose. A published
     * version and its predecessor are the two halves of one change: leaving both
     * {@code PUBLISHED} would put two versions of the same object into a snapshot
     * with no rule for which wins, and deprecating first would leave a window
     * where the object resolves to nothing.
     *
     * <p>Publishing a {@code DEPRECATED} version is rollback. It runs through
     * exactly this path — a rollback that took a shortcut around approval would
     * be the one production change with no reviewer on it.
     */
    @Transactional
    public ConfigurationVersion publishVersion(ConfigurationKind kind, String objectId,
                                               SemanticVersion versionNumber, Actor actor,
                                               String correlationId) {
        ConfigurationObjectEntity objectEntity = requireObject(kind, objectId);
        ConfigurationVersionEntity entity = requireVersion(kind, objectId, versionNumber);
        ConfigurationVersion version = toDomain(entity);
        boolean rollback = version.state() == LifecycleState.DEPRECATED;

        ConfigurationObject object = objectEntity.toDomain();
        Instant now = clock.instant();

        object.current()
                .filter(current -> !current.equals(versionNumber))
                .flatMap(current -> versions.findVersion(kind, objectId, current.major(),
                        current.minor(), current.patch()))
                .ifPresent(previousEntity -> {
                    ConfigurationVersion previous = toDomain(previousEntity);
                    if (previous.state() == LifecycleState.PUBLISHED) {
                        versions.save(previousEntity.apply(previous.deprecate(),
                                previousEntity.getSpec()));
                        events.publish(ConfigurationLifecycleEvent.of(previous,
                                ConfigurationLifecycleEvent.Action.DEPRECATED, actor, correlationId,
                                "superseded by " + versionNumber, now));
                    }
                });

        ConfigurationVersion published = version.publish(now);
        versions.save(entity.apply(published, entity.getSpec()));
        objects.save(objectEntity.apply(object.withCurrentVersion(versionNumber, now)));

        audit.record(AuditEvent.by(actor,
                        rollback ? AuditAction.VERSION_ROLLED_BACK : AuditAction.VERSION_PUBLISHED,
                        correlationId, now)
                .on(kind, objectId, versionNumber.toString())
                .with(Map.of("previousVersion", String.valueOf(object.currentVersion())))
                .build());
        events.publish(ConfigurationLifecycleEvent.of(published,
                rollback ? ConfigurationLifecycleEvent.Action.ROLLED_BACK
                        : ConfigurationLifecycleEvent.Action.PUBLISHED,
                actor, correlationId, null, now));
        log.info("{} {} (previous current: {}) by={}", rollback ? "rolled back to" : "published",
                published.coordinates(), object.currentVersion(), actor.subject());
        return published;
    }

    /** Retires a version permanently. */
    @Transactional
    public ConfigurationVersion archive(ConfigurationKind kind, String objectId,
                                        SemanticVersion versionNumber, Actor actor, String reason,
                                        String correlationId) {
        ConfigurationObjectEntity objectEntity = requireObject(kind, objectId);
        ConfigurationObject object = objectEntity.toDomain();
        // Archiving the version an object currently resolves to would leave every
        // caller of that object resolving to nothing, with no error until the next
        // request. Rolling forward or back first is the caller's decision to make.
        if (object.current().filter(versionNumber::equals).isPresent()) {
            throw new com.enterprise.ai.control.common.exception.ConfigurationValidationException(
                    ErrorCode.ILLEGAL_TRANSITION,
                    "version " + versionNumber + " is the current version of " + kind + " '"
                            + objectId + "'",
                    List.of(new com.enterprise.ai.control.common.validation.ValidationIssue(
                            "version",
                            "publish another version before archiving the current one")));
        }
        return transition(kind, objectId, versionNumber, ConfigurationVersion::archive,
                AuditAction.VERSION_ARCHIVED, ConfigurationLifecycleEvent.Action.ARCHIVED,
                actor, correlationId, reason);
    }

    // -------------------------------------------------- ConfigurationCatalog

    @Override
    @Transactional(readOnly = true)
    public Optional<ConfigurationObject> object(ConfigurationKind kind, String objectId) {
        return objects.findById(ConfigurationObjectEntity.idOf(kind, objectId))
                .map(ConfigurationObjectEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfigurationObject> objects(ConfigurationKind kind) {
        return objects.findByKindOrderByObjectIdAsc(kind).stream()
                .map(ConfigurationObjectEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConfigurationVersion> version(ConfigurationKind kind, String objectId,
                                                  SemanticVersion versionNumber) {
        return versions.findVersion(kind, objectId, versionNumber.major(), versionNumber.minor(),
                        versionNumber.patch())
                .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfigurationVersion> versions(ConfigurationKind kind, String objectId) {
        return versions.findAllVersions(kind, objectId).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfigurationVersion> publishedVersions(ConfigurationKind kind) {
        return versions.findByKindAndState(kind, LifecycleState.PUBLISHED).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfigurationVersion> resolvableVersions(ConfigurationKind kind) {
        return versions.findByKindAndStateIn(kind,
                        List.of(LifecycleState.PUBLISHED, LifecycleState.DEPRECATED)).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConfigurationVersion> currentVersion(ConfigurationKind kind, String objectId) {
        return object(kind, objectId)
                .flatMap(ConfigurationObject::current)
                .flatMap(current -> version(kind, objectId, current));
    }

    /** Versions awaiting a reviewer, across every registry. */
    @Transactional(readOnly = true)
    public List<ConfigurationVersion> reviewQueue() {
        return versions.findByStateOrderByCreatedAtAsc(LifecycleState.UNDER_REVIEW).stream()
                .map(this::toDomain)
                .toList();
    }

    /** How many versions of a kind are in a state; drives the registry-size metrics. */
    @Transactional(readOnly = true)
    public long count(ConfigurationKind kind, LifecycleState state) {
        return versions.countByKindAndState(kind, state);
    }

    // ---------------------------------------------------------------- helpers

    /** Applies a state transition, then audits and announces it. */
    private ConfigurationVersion transition(ConfigurationKind kind, String objectId,
                                            SemanticVersion versionNumber,
                                            java.util.function.UnaryOperator<ConfigurationVersion> move,
                                            AuditAction auditAction,
                                            ConfigurationLifecycleEvent.Action eventAction,
                                            Actor actor, String correlationId, String reason) {
        ConfigurationVersionEntity entity = requireVersion(kind, objectId, versionNumber);
        ConfigurationVersion moved = move.apply(toDomain(entity));
        versions.save(entity.apply(moved, entity.getSpec()));

        Instant now = clock.instant();
        audit.record(AuditEvent.by(actor, auditAction, correlationId, now)
                .on(kind, objectId, versionNumber.toString())
                .because(reason)
                .build());
        events.publish(ConfigurationLifecycleEvent.of(moved, eventAction, actor, correlationId,
                reason, now));
        log.info("{} -> {} by={}", moved.coordinates(), moved.state(), actor.subject());
        return moved;
    }

    private ConfigurationVersion toDomain(ConfigurationVersionEntity entity) {
        return entity.toDomain(codec.fromJson(entity.getSpec()));
    }

    private ConfigurationObjectEntity requireObject(ConfigurationKind kind, String objectId) {
        return objects.findById(ConfigurationObjectEntity.idOf(kind, objectId))
                .orElseThrow(() -> new ConfigurationNotFoundException(kind, objectId));
    }

    private ConfigurationVersionEntity requireVersion(ConfigurationKind kind, String objectId,
                                                      SemanticVersion versionNumber) {
        return versions.findVersion(kind, objectId, versionNumber.major(), versionNumber.minor(),
                        versionNumber.patch())
                .orElseThrow(() -> new ConfigurationNotFoundException(kind, objectId,
                        versionNumber.toString()));
    }

    private static void requireSpecKind(ConfigurationKind kind, ConfigurationSpec spec) {
        if (spec.kind() != kind) {
            throw new IllegalArgumentException(
                    "a " + spec.kind() + " specification cannot be stored as a " + kind);
        }
    }

    /**
     * Identifiers appear in URLs, in policy bindings and in the runtime's cache
     * keys, so they are constrained to something that survives all three intact.
     */
    private static void requireIdentifier(ConfigurationKind kind, String objectId) {
        if (objectId == null || !objectId.matches("[a-z0-9][a-z0-9-]{1,98}[a-z0-9]")) {
            throw new IllegalArgumentException(
                    "'" + objectId + "' is not a usable " + kind + " identifier;"
                            + " use lowercase letters, digits and hyphens, 3–100 characters");
        }
    }

    /**
     * A change reason is mandatory.
     *
     * <p>The field an approver reads first and the only part of a version that
     * says <em>why</em>. Optional here means blank in practice, and a year of
     * blank reasons is a version history that can only be understood by diffing.
     */
    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("a change reason is required");
        }
    }
}
