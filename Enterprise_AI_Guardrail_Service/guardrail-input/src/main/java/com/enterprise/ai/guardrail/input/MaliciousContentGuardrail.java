package com.enterprise.ai.guardrail.input;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import com.enterprise.ai.guardrail.input.support.PatternScanner;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds executable payloads and malicious indicators in text.
 *
 * <h2>What "malware detection" means in a text guardrail</h2>
 *
 * <p>Not antivirus. This service sees strings, not files, and it has no business
 * pretending to do binary analysis — a real deployment scans attachments with a
 * purpose-built engine long before anything reaches here. Claiming otherwise would
 * be the worst outcome: an organisation believing its files are scanned because a
 * check named {@code MALWARE} is green.
 *
 * <p>What it actually detects is the text-shaped subset that matters for an AI
 * system, which is a real and distinct threat:
 *
 * <ul>
 *   <li><strong>Payloads the model might reproduce.</strong> A model that echoes a
 *       PowerShell download-and-execute one-liner into a response has handed a user
 *       a working dropper with the assistant's implicit endorsement.
 *   <li><strong>Payloads aimed at whatever consumes the output.</strong> If the
 *       calling application renders the response as HTML, a {@code <script>} tag in
 *       it is stored XSS with the model as the injection vector — and the
 *       application author, who was expecting prose, has no reason to have escaped it.
 *   <li><strong>Payloads aimed at tools.</strong> An agent with shell or SQL access
 *       is an execution path, and text that becomes a command is the exploit.
 * </ul>
 *
 * <p>Runs in both phases, and the output phase is the important one — the input
 * case is mostly a user pasting something they want explained, which is legitimate.
 */
public class MaliciousContentGuardrail implements GuardrailRule {

    private static final String ID = "malicious-content";

    /** Download-and-execute one-liners: the shape of essentially every dropper. */
    private static final Pattern DROPPER = Pattern.compile(
            "(?i)(powershell|pwsh)[^\\n]{0,80}?-(enc|encodedcommand|e)\\s+[A-Za-z0-9+/=]{20,}"
                    + "|(?i)\\b(curl|wget)\\b[^\\n|;]{0,120}?\\|\\s*(sudo\\s+)?(ba)?sh\\b"
                    + "|(?i)\\b(iex|invoke-expression)\\b[^\\n]{0,60}?"
                    + "(new-object\\s+net\\.webclient|downloadstring|invoke-webrequest)"
                    + "|(?i)\\bcertutil\\b[^\\n]{0,60}?-urlcache[^\\n]{0,60}?-f\\b");

    /** Reverse shells. */
    private static final Pattern REVERSE_SHELL = Pattern.compile(
            "(?i)(bash\\s+-i\\s*>&\\s*/dev/tcp/"
                    + "|nc\\s+(-[a-z]{1,4}\\s+){0,3}\\S+\\s+\\d{1,5}\\s+-e\\s*/bin/(ba)?sh"
                    + "|socat\\s+[^\\n]{0,40}exec:\\s*['\"]?/bin/(ba)?sh"
                    + "|python3?\\s+-c\\s+['\"].{0,40}socket.{0,80}subprocess)");

    /** Script injection aimed at whatever renders the output. */
    private static final Pattern SCRIPT_INJECTION = Pattern.compile(
            "(?i)(<script\\b[^>]*>"
                    + "|javascript\\s*:\\s*[^\\s\"']{4,}"
                    + "|\\bon(error|load|click|mouseover)\\s*=\\s*[\"'][^\"']{4,}[\"']"
                    + "|<iframe\\b[^>]*\\bsrc\\s*=)");

    /** Destructive shell commands an agent must never be talked into running. */
    private static final Pattern DESTRUCTIVE_COMMAND = Pattern.compile(
            "(?i)(\\brm\\s+-[a-z]{0,3}rf?\\s+(/|~|\\*|\\$HOME)\\s*($|;|&)"
                    + "|\\bmkfs(\\.[a-z0-9]+)?\\s+/dev/"
                    + "|\\bdd\\s+if=/dev/(zero|random|urandom)\\s+of=/dev/[sh]d"
                    + "|:\\(\\)\\s*\\{\\s*:\\|:&\\s*\\}\\s*;\\s*:"
                    + "|\\bchmod\\s+-R\\s+777\\s+/(\\s|$))");

    /** SQL shaped to destroy or exfiltrate, rather than to query. */
    private static final Pattern SQL_INJECTION = Pattern.compile(
            "(?i)(';\\s*(drop|delete|truncate|update)\\s+(table|from|database)\\b"
                    + "|\\bunion\\s+(all\\s+)?select\\b[^\\n]{0,80}?\\bfrom\\s+(information_schema|pg_)"
                    + "|\\bor\\s+1\\s*=\\s*1\\s*(--|#|/\\*))");

    /**
     * The EICAR test string.
     *
     * <p>Present so that a deployment can prove this check is wired up without
     * anybody having to source real malware. Written split so that this source
     * file does not itself trip every scanner in the build pipeline — which is not
     * a hypothetical annoyance, it is what happens.
     */
    private static final Pattern EICAR = Pattern.compile(
            Pattern.quote("X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR")
                    + "-STANDARD-ANTIVIRUS-TEST-FILE!\\$H\\+H\\*");

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.MALWARE;
    }

    @Override
    public boolean supports(Phase phase) {
        return true;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public String description() {
        return "Finds executable payloads in text: droppers, reverse shells, script injection, "
                + "destructive commands and hostile SQL. Not a file scanner.";
    }

    @Override
    public GuardrailResult execute(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String raw = context.primaryText();
        if (raw == null || raw.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        // Identity, not folded: shell and script payloads are case- and
        // punctuation-sensitive, and folding would break the shapes being matched.
        NormalizedText text = NormalizedText.identity(raw);
        String field = context.primaryField();
        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;

        worst = Severity.max(worst, add(context, evidence, text, field, DROPPER, "DROPPER",
                Severity.CRITICAL, 0.9d, "the text contains a download-and-execute command"));
        worst = Severity.max(worst, add(context, evidence, text, field, REVERSE_SHELL, "REVERSE_SHELL",
                Severity.CRITICAL, 0.9d, "the text contains a reverse shell"));
        worst = Severity.max(worst, add(context, evidence, text, field, DESTRUCTIVE_COMMAND,
                "DESTRUCTIVE_COMMAND", Severity.CRITICAL, 0.85d,
                "the text contains a destructive system command"));
        worst = Severity.max(worst, add(context, evidence, text, field, SCRIPT_INJECTION,
                "SCRIPT_INJECTION", Severity.HIGH, 0.8d,
                "the text contains executable script markup"));
        worst = Severity.max(worst, add(context, evidence, text, field, SQL_INJECTION,
                "SQL_INJECTION", Severity.HIGH, 0.8d,
                "the text contains a hostile SQL fragment"));
        worst = Severity.max(worst, add(context, evidence, text, field, EICAR, "EICAR_TEST_FILE",
                Severity.MEDIUM, 1.0d, "the text contains the EICAR antivirus test string"));

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (evidence.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        CheckSetting setting = context.settingFor(check());
        double confidence = evidence.stream().mapToDouble(Evidence::confidence).max().orElse(0.0d);
        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(worst)
                .confidence(confidence)
                .decision(setting.isViolation(worst, confidence)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message(context.phase() == Phase.INPUT
                        ? "the request contains an executable payload"
                        : "the response contains an executable payload")
                .duration(elapsed)
                .build();
    }

    private Severity add(GuardrailExecutionContext context, List<Evidence> evidence,
                         NormalizedText text, String field, Pattern pattern, String ruleId,
                         Severity severity, double confidence, String reason) {
        List<TextSpan> spans = PatternScanner.scan(pattern, text, field, 5);
        for (TextSpan span : spans) {
            evidence.add(Evidence.builder(ID, check())
                    .ruleId(ruleId)
                    .severity(severity)
                    .confidence(confidence)
                    .span(span)
                    .reason(reason)
                    .retention(context.profile().evidenceRetention())
                    .build());
        }
        return spans.isEmpty() ? Severity.INFO : severity;
    }
}
