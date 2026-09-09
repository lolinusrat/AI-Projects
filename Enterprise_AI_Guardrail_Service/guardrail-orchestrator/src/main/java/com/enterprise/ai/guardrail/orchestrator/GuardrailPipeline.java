package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Runs the detectors a profile asked for, in tiers.
 *
 * <h2>Why tiers rather than "all at once" or "one at a time"</h2>
 *
 * <p>Running everything concurrently is fastest and wasteful: a request carrying an
 * obvious injection still pays for groundedness scoring over four documents. Running
 * strictly in sequence allows short-circuiting but serialises latency that did not
 * need to be serialised, and this service sits in front of every AI request in the
 * enterprise — the input pipeline's latency is added to every one of them, twice.
 *
 * <p>So detectors are grouped by {@link GuardrailRule#order()} into tiers. Within a
 * tier they run concurrently; between tiers the pipeline checks whether it already
 * has a decision it cannot improve on. Cheap and decisive checks declare a low
 * order, expensive ones a high order, and the common case — a clean request — still
 * runs almost everything in parallel.
 *
 * <h2>Short-circuiting is narrower than it looks</h2>
 *
 * <p>Only a {@code BLOCK} short-circuits, and only when the profile is not
 * configured to gather full evidence. Stopping early on a {@code REDACT} would be
 * wrong: redaction needs every span from every detector, and a pipeline that
 * stopped at the first would return text with one card number removed and the
 * next one intact.
 *
 * <p>Even on a block, a profile can require the full sweep. An organisation
 * investigating an incident wants to know everything that was wrong with a request,
 * not just the first thing — and "we stopped looking" is a poor answer in an audit.
 */
public class GuardrailPipeline {

    private static final Logger log = LoggerFactory.getLogger(GuardrailPipeline.class);

    private final List<GuardrailRule> rules;
    private final RuleExecutor executor;
    private final Phase phase;
    private final boolean shortCircuit;

    public GuardrailPipeline(Phase phase, List<GuardrailRule> rules, RuleExecutor executor,
                             boolean shortCircuit) {
        this.phase = phase;
        this.executor = executor;
        this.shortCircuit = shortCircuit;
        this.rules = rules.stream()
                .filter(rule -> rule.supports(phase))
                .sorted(Comparator.comparingInt(GuardrailRule::order)
                        .thenComparing(GuardrailRule::id))
                .toList();
    }

    /** The detectors registered for this phase, in execution order. */
    public List<GuardrailRule> rules() {
        return rules;
    }

    public Phase phase() {
        return phase;
    }

    /** Runs the profile's checks against {@code context}. */
    public Mono<List<GuardrailResult>> execute(GuardrailExecutionContext context) {
        List<GuardrailRule> applicable = applicableTo(context);
        if (applicable.isEmpty()) {
            return Mono.just(List.of());
        }

        List<List<GuardrailRule>> tiers = intoTiers(applicable);
        List<GuardrailResult> collected = new ArrayList<>();

        return Flux.fromIterable(tiers)
                .concatMap(tier -> runTier(context, tier, collected))
                // takeUntil rather than takeWhile: the tier that produced the
                // blocking result must still be included, since its evidence is
                // the justification for the decision.
                .takeUntil(ignored -> shouldStop(context, collected))
                .then(Mono.fromSupplier(() -> List.copyOf(collected)));
    }

    private Mono<Void> runTier(GuardrailExecutionContext context, List<GuardrailRule> tier,
                               List<GuardrailResult> collected) {
        return Flux.fromIterable(tier)
                .flatMap(rule -> executor.execute(rule, context))
                .doOnNext(result -> {
                    // The ledger is the single writer for results; the local list is
                    // only what this pipeline needs to inspect between tiers.
                    context.ledger().record(result);
                    synchronized (collected) {
                        collected.add(result);
                    }
                })
                .then();
    }

    /**
     * The detectors this profile enabled, that have something to work on.
     *
     * <p>A profile naming a check with no detector registered is worth a warning
     * rather than silence: it means the Control Plane published a policy this
     * service cannot fully enforce, and the operator should know the difference
     * between "the check passed" and "nothing implements that check here".
     */
    private List<GuardrailRule> applicableTo(GuardrailExecutionContext context) {
        List<GuardrailRule> applicable = new ArrayList<>();
        for (GuardrailRule rule : rules) {
            CheckSetting setting = context.settingFor(rule.check());
            if (setting.enabled()) {
                applicable.add(rule);
            }
        }
        for (var check : context.profile().enabledChecks(phase)) {
            boolean implemented = rules.stream().anyMatch(rule -> rule.check() == check);
            if (!implemented) {
                log.warn("profile '{}' enables check {} for the {} phase, but no detector "
                                + "implements it in this service version",
                        context.guardrailProfileId(), check, phase);
            }
        }
        return applicable;
    }

    private List<List<GuardrailRule>> intoTiers(List<GuardrailRule> applicable) {
        Map<Integer, List<GuardrailRule>> byOrder = new LinkedHashMap<>();
        for (GuardrailRule rule : applicable) {
            byOrder.computeIfAbsent(rule.order(), key -> new ArrayList<>()).add(rule);
        }
        return List.copyOf(byOrder.values());
    }

    private boolean shouldStop(GuardrailExecutionContext context, List<GuardrailResult> collected) {
        if (context.budgetExhausted()) {
            log.warn("request {} exhausted its {}ms guardrail budget; remaining checks will not run",
                    context.requestId(), context.profile().totalBudget().toMillis());
            return true;
        }
        if (!shortCircuit) {
            return false;
        }
        synchronized (collected) {
            return collected.stream().anyMatch(result ->
                    result.completed()
                            && result.decision() == Decision.BLOCK
                            && context.settingFor(result.check()).mode()
                            == CheckSetting.EnforcementMode.BLOCKING);
        }
    }
}
