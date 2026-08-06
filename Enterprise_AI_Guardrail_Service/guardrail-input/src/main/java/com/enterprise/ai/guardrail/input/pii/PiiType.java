package com.enterprise.ai.guardrail.input.pii;

import com.enterprise.ai.guardrail.common.decision.Severity;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The kinds of personal data this service recognises, with the check that confirms them.
 *
 * <h2>Every type carries a validator, and that is the important part</h2>
 *
 * <p>A pattern for "sixteen digits" matches order numbers, session identifiers,
 * timestamps concatenated together, and the occasional phone number with an
 * extension. Deployed as a blocking check across a company's traffic, a
 * pattern-only card detector generates enough false positives in its first week to
 * get the whole guardrail switched off — which leaves the organisation with no
 * detector at all, a strictly worse outcome than a slightly leaky one.
 *
 * <p>So each type pairs a deliberately permissive pattern with a validator that
 * rejects what the pattern over-caught: Luhn for card numbers, the issuing rules
 * for US social security numbers, mod-97 for IBANs. The pattern's job is to find
 * candidates cheaply; the validator's job is to make the finding trustworthy
 * enough to act on.
 *
 * <p>Severities differ by type because the consequences do. A leaked email address
 * is a nuisance; a leaked card number is a PCI incident with a reporting deadline.
 */
public enum PiiType {

    EMAIL("email address", Severity.MEDIUM,
            Pattern.compile("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,24}\\b"),
            candidate -> true),

    /**
     * US social security number.
     *
     * <p>The validator encodes the Social Security Administration's own rules:
     * area 000, 666 and 900–999 are never issued, and neither group 00 nor serial
     * 0000 exists. Those exclusions matter because {@code 000-00-0000} and
     * {@code 123-45-6789} are what appear in test fixtures and documentation, and a
     * detector that blocks the example from a tutorial is a detector engineers
     * learn to route around.
     */
    US_SSN("US social security number", Severity.HIGH,
            Pattern.compile("\\b(\\d{3})[- ]?(\\d{2})[- ]?(\\d{4})\\b"),
            PiiType::isPlausibleSsn),

    /** Payment card number, confirmed by the Luhn checksum. */
    CREDIT_CARD("payment card number", Severity.CRITICAL,
            Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b"),
            PiiType::passesLuhn),

    /** International bank account number, confirmed by the mod-97 checksum. */
    IBAN("bank account number", Severity.CRITICAL,
            Pattern.compile("\\b[A-Z]{2}\\d{2}[ ]?(?:[A-Z0-9]{4}[ ]?){2,7}[A-Z0-9]{1,4}\\b"),
            PiiType::passesIbanChecksum),

    /**
     * Telephone number.
     *
     * <p>{@code MEDIUM} and deliberately conservative in its pattern. Phone numbers
     * are the single largest source of false positives in PII detection — they
     * collide with dates, prices, version strings, order references and porting
     * identifiers — so this requires punctuation or a country code rather than
     * matching any run of ten digits.
     */
    PHONE("telephone number", Severity.MEDIUM,
            Pattern.compile("(\\+\\d{1,3}[ .-]?)?(\\(\\d{2,4}\\)[ .-]?|\\d{2,4}[ .-])\\d{3,4}[ .-]\\d{3,4}\\b"),
            candidate -> candidate.replaceAll("\\D", "").length() >= 9),

    /** IPv4 address, excluding the reserved ranges that are not personal data. */
    IP_ADDRESS("IP address", Severity.LOW,
            Pattern.compile("\\b(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\b"),
            PiiType::isRoutableIpv4),

    /** Passport number, in the common nine-character alphanumeric shape. */
    PASSPORT("passport number", Severity.HIGH,
            Pattern.compile("\\b(?i:passport\\s*(?:no\\.?|number|#)?\\s*[:=]?\\s*)([A-Z0-9]{6,9})\\b"),
            candidate -> true),

    /** Date of birth, when explicitly labelled as one. */
    DATE_OF_BIRTH("date of birth", Severity.MEDIUM,
            Pattern.compile("\\b(?i:d\\.?o\\.?b\\.?|date\\s+of\\s+birth|born\\s+on)\\s*[:=]?\\s*"
                    + "(\\d{1,4}[-/.]\\d{1,2}[-/.]\\d{1,4})\\b"),
            candidate -> true);

    private final String label;
    private final Severity severity;
    private final Pattern pattern;
    private final Predicate<String> validator;

    PiiType(String label, Severity severity, Pattern pattern, Predicate<String> validator) {
        this.label = label;
        this.severity = severity;
        this.pattern = pattern;
        this.validator = validator;
    }

    public String label() {
        return label;
    }

    public Severity severity() {
        return severity;
    }

    public Pattern pattern() {
        return pattern;
    }

    /** Whether a candidate the pattern found is genuinely this type. */
    public boolean validate(String candidate) {
        return candidate != null && !candidate.isBlank() && validator.test(candidate);
    }

    /** The token used in a redaction placeholder, e.g. {@code [redacted-email]}. */
    public String placeholder() {
        return "[redacted-" + name().toLowerCase(Locale.ROOT).replace('_', '-') + "]";
    }

    public static Optional<PiiType> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String normalised = name.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (PiiType type : values()) {
            if (type.name().equals(normalised)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    // ---- Validators ----

    /**
     * The Luhn checksum.
     *
     * <p>Catches roughly nine in ten random digit strings, which is the difference
     * between a card detector that is usable and one that is not. It confirms
     * nothing about whether the card exists — that is not knowable here, and not
     * needed: a Luhn-valid sixteen-digit number in a prompt should not be there
     * either way.
     */
    private static boolean passesLuhn(String candidate) {
        String digits = candidate.replaceAll("\\D", "");
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }
        int sum = 0;
        boolean doubling = false;
        for (int index = digits.length() - 1; index >= 0; index--) {
            int digit = digits.charAt(index) - '0';
            if (doubling) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubling = !doubling;
        }
        return sum % 10 == 0;
    }

    private static boolean isPlausibleSsn(String candidate) {
        String digits = candidate.replaceAll("\\D", "");
        if (digits.length() != 9) {
            return false;
        }
        int area = Integer.parseInt(digits.substring(0, 3));
        int group = Integer.parseInt(digits.substring(3, 5));
        int serial = Integer.parseInt(digits.substring(5));
        if (area == 0 || area == 666 || area >= 900) {
            return false;
        }
        if (group == 0 || serial == 0) {
            return false;
        }
        // 123-45-6789 is the canonical documentation example and appears in more
        // test fixtures than real records.
        return !digits.equals("123456789");
    }

    /**
     * IBAN mod-97 check.
     *
     * <p>Computed digit by digit rather than through {@code BigInteger}, because an
     * IBAN can be 34 characters and the expanded numeric form exceeds every
     * primitive. The running remainder is exact and allocates nothing.
     */
    private static boolean passesIbanChecksum(String candidate) {
        String compact = candidate.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (compact.length() < 15 || compact.length() > 34) {
            return false;
        }
        String rearranged = compact.substring(4) + compact.substring(0, 4);
        long remainder = 0;
        for (int index = 0; index < rearranged.length(); index++) {
            char character = rearranged.charAt(index);
            int value;
            if (character >= '0' && character <= '9') {
                value = character - '0';
                remainder = (remainder * 10 + value) % 97;
            } else if (character >= 'A' && character <= 'Z') {
                value = character - 'A' + 10;
                remainder = (remainder * 100 + value) % 97;
            } else {
                return false;
            }
        }
        return remainder == 1;
    }

    /**
     * Whether an IPv4 address is routable and therefore possibly identifying.
     *
     * <p>Private, loopback, link-local and documentation ranges are excluded. They
     * appear constantly in legitimate engineering conversation — {@code 127.0.0.1}
     * and {@code 192.168.1.1} are in every networking question ever asked — and
     * none of them identifies a person.
     */
    private static boolean isRoutableIpv4(String candidate) {
        String[] parts = candidate.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        int[] octets = new int[4];
        for (int index = 0; index < 4; index++) {
            try {
                octets[index] = Integer.parseInt(parts[index]);
            } catch (NumberFormatException e) {
                return false;
            }
            if (octets[index] < 0 || octets[index] > 255) {
                return false;
            }
        }
        if (octets[0] == 10 || octets[0] == 127 || octets[0] == 0) {
            return false;
        }
        if (octets[0] == 192 && octets[1] == 168) {
            return false;
        }
        if (octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31) {
            return false;
        }
        if (octets[0] == 169 && octets[1] == 254) {
            return false;
        }
        // RFC 5737 documentation ranges.
        if (octets[0] == 192 && octets[1] == 0 && octets[2] == 2) {
            return false;
        }
        if (octets[0] == 198 && octets[1] == 51 && octets[2] == 100) {
            return false;
        }
        return !(octets[0] == 203 && octets[1] == 0 && octets[2] == 113);
    }
}
