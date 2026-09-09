package com.enterprise.ai.control.registry;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.spec.ConfigurationSpec;
import com.enterprise.ai.control.common.spec.ModelProfileSpec;
import com.enterprise.ai.control.common.spec.ModelSpec;
import com.enterprise.ai.control.common.spec.SpecificationCodec;
import com.enterprise.ai.control.common.validation.ValidationResult;
import com.enterprise.ai.control.registry.entity.ConfigurationObjectEntity;
import com.enterprise.ai.control.registry.entity.ConfigurationVersionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Checks a specification against the objects it names.
 *
 * <p>Three questions a specification cannot answer about itself:
 *
 * <ol>
 *   <li>does everything it references exist,
 *   <li>can the models behind a profile actually do what the profile claims,
 *   <li>and does following its references lead back to it.
 * </ol>
 *
 * <p>All three are caught at submission rather than at publication. The
 * publication-time consistency check still runs — it has to, because an object
 * can be archived after a version referencing it was approved — but catching a
 * typo in a policy name when the author is still looking at it costs one HTTP
 * response, and catching it at publication costs a review cycle.
 *
 * <p>Holds repositories rather than the {@link ConfigurationRegistry} because
 * the registry holds this. The alternative is a constructor cycle and a lazy
 * proxy to break it, which is a lot of machinery to express "the validator reads
 * the same two tables".
 */
public class ReferenceValidator {

    /**
     * Ceiling on the reference graph walk.
     *
     * <p>The cycle detector already terminates on a visited set. This is a guard
     * against a pathological graph making a submission slow rather than wrong —
     * in a healthy platform the deepest chain is roughly use case → agent →
     * prompt → profile → model.
     */
    private static final int MAX_TRAVERSAL_DEPTH = 32;

    private final ConfigurationObjectRepository objects;
    private final ConfigurationVersionRepository versions;
    private final SpecificationCodec codec;

    public ReferenceValidator(ConfigurationObjectRepository objects,
                              ConfigurationVersionRepository versions,
                              SpecificationCodec codec) {
        this.objects = objects;
        this.versions = versions;
        this.codec = codec;
    }

    /**
     * Validates the references of a specification about to be stored.
     *
     * @param kind     the kind of the object the specification belongs to
     * @param objectId the object the specification belongs to
     * @param spec     the specification
     * @param result   collects every issue found
     */
    public void validate(ConfigurationKind kind, String objectId, ConfigurationSpec spec,
                         ValidationResult result) {
        Set<ConfigurationRef> references = spec.references();

        for (ConfigurationRef reference : references) {
            if (!objects.existsById(ConfigurationObjectEntity.idOf(reference.kind(),
                    reference.objectId()))) {
                result.add("spec", "references " + reference + ", which is not registered");
                continue;
            }
            if (reference.kind() == ConfigurationKind.MODEL) {
                checkModelIsSelectable(reference, result);
            }
        }

        // A self-reference is a cycle of length one, and the graph walk below
        // starts from the references rather than the object, so it would miss it.
        if (references.contains(new ConfigurationRef(kind, objectId))) {
            result.add("spec", "references itself");
        }

        if (spec instanceof ModelProfileSpec profile) {
            checkModelCapabilities(profile, result);
        }

        detectCycle(kind, objectId, references, result);
    }

    /**
     * Refuses a profile whose models cannot do what it advertises.
     *
     * <p>A profile declaring {@code structuredOutputSupported} over a model that
     * cannot be constrained to a schema is a promise the platform will break at
     * request time, against a vendor, on a caller's behalf — and the caller will
     * report it as a platform fault because from where they stand it is one.
     *
     * <p>Checked against <em>every</em> candidate, not the first. The whole point
     * of a candidate list is that any of them may serve the request, so a
     * capability only the primary has is a capability that disappears during a
     * failover.
     */
    private void checkModelCapabilities(ModelProfileSpec profile, ValidationResult result) {
        Set<ModelSpec.Capability> required = profile.requiredCapabilities();
        if (required.isEmpty() && profile.candidateModels().isEmpty()) {
            return;
        }
        for (String candidate : profile.candidateModels()) {
            Optional<ModelSpec> model = latestSpec(ConfigurationKind.MODEL, candidate)
                    .filter(ModelSpec.class::isInstance)
                    .map(ModelSpec.class::cast);
            if (model.isEmpty()) {
                continue; // already reported as a missing reference
            }
            ModelSpec modelSpec = model.get();
            for (ModelSpec.Capability capability : required) {
                if (!modelSpec.supports(capability)) {
                    result.add("spec.candidateModels",
                            "model '" + candidate + "' does not support " + capability
                                    + ", which this profile advertises");
                }
            }
            if (profile.maxOutputTokens() > modelSpec.maxOutputTokens()) {
                result.add("spec.maxOutputTokens",
                        "profile allows " + profile.maxOutputTokens() + " output tokens but model '"
                                + candidate + "' generates at most " + modelSpec.maxOutputTokens());
            }
            if (profile.contextWindowTokens() > modelSpec.contextWindowTokens()) {
                result.add("spec.contextWindowTokens",
                        "profile assumes a " + profile.contextWindowTokens()
                                + "-token context but model '" + candidate + "' accepts "
                                + modelSpec.contextWindowTokens());
            }
        }
    }

    private void checkModelIsSelectable(ConfigurationRef reference, ValidationResult result) {
        latestSpec(reference.kind(), reference.objectId())
                .filter(ModelSpec.class::isInstance)
                .map(ModelSpec.class::cast)
                .filter(model -> !model.isSelectable())
                .ifPresent(model -> result.add("spec",
                        "model '" + reference.objectId() + "' is " + model.status()
                                + " and must not be named by a new profile"));
    }

    /**
     * Walks the reference graph looking for a path back to the origin.
     *
     * <p>Breadth-first from the new specification's references. Reaching the
     * object being validated means storing this specification would close a
     * cycle — a use case whose agent runs a prompt bound to a profile whose
     * routing policy falls back to that same profile, and similar shapes that are
     * obvious in a diagram and invisible in four separate review screens.
     *
     * <p>Follows the <em>latest</em> version of each object rather than the
     * published one. A cycle that exists only among drafts is still a cycle the
     * moment they are all published, and reporting it now is cheaper than
     * discovering it during a publication that must then be abandoned.
     */
    private void detectCycle(ConfigurationKind kind, String objectId,
                             Set<ConfigurationRef> references, ValidationResult result) {
        ConfigurationRef origin = new ConfigurationRef(kind, objectId);
        Set<ConfigurationRef> visited = new HashSet<>();
        Deque<List<ConfigurationRef>> queue = new ArrayDeque<>();
        references.forEach(reference -> queue.add(List.of(reference)));

        while (!queue.isEmpty()) {
            List<ConfigurationRef> path = queue.poll();
            if (path.size() > MAX_TRAVERSAL_DEPTH) {
                continue;
            }
            ConfigurationRef current = path.get(path.size() - 1);
            if (current.equals(origin)) {
                result.add("spec", "creates a reference cycle: " + origin + " -> "
                        + String.join(" -> ", path.stream().map(ConfigurationRef::toString).toList()));
                return;
            }
            if (!visited.add(current)) {
                continue;
            }
            for (ConfigurationRef next : referencesOf(current)) {
                List<ConfigurationRef> extended = new ArrayList<>(path);
                extended.add(next);
                queue.add(extended);
            }
        }
    }

    private Set<ConfigurationRef> referencesOf(ConfigurationRef reference) {
        return latestSpec(reference.kind(), reference.objectId())
                .map(ConfigurationSpec::references)
                .orElseGet(Set::of);
    }

    /**
     * The specification of an object's highest-numbered version, in any state.
     *
     * <p>{@code findAllVersions} returns newest first, so the first element is the
     * one to read.
     */
    private Optional<ConfigurationSpec> latestSpec(ConfigurationKind kind, String objectId) {
        List<ConfigurationVersionEntity> all = versions.findAllVersions(kind, objectId);
        return all.isEmpty() ? Optional.empty()
                : Optional.of(codec.fromJson(all.get(0).getSpec()));
    }
}
