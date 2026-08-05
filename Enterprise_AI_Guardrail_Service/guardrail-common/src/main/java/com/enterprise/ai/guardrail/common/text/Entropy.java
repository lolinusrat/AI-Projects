package com.enterprise.ai.guardrail.common.text;

/**
 * Shannon entropy over a string, for telling secrets from prose.
 *
 * <p>Pattern-matching finds credentials whose format is known — an AWS key starts
 * with {@code AKIA}, a GitHub token with {@code ghp_}. It finds nothing whose
 * format is not, which includes most database passwords, most internal service
 * tokens and every credential from a vendor nobody wrote a pattern for. What those
 * do share is randomness: a 32-character random string has an entropy no English
 * word or identifier comes close to.
 *
 * <p>Used as a <em>secondary</em> signal, never alone. High entropy also describes
 * base64-encoded images, UUIDs, minified JavaScript, git hashes and content
 * digests, all of which are common in legitimate prompts, so a detector that
 * blocks on entropy is a detector that blocks a quarter of engineering traffic.
 * The secret detector combines it with context — an assignment to something named
 * {@code password}, a known key prefix — and reports low confidence when entropy
 * is all it has.
 */
public final class Entropy {

    private Entropy() {
    }

    /**
     * Shannon entropy in bits per character.
     *
     * <p>Roughly: below 3.0 is prose or an identifier, 3.5–4.5 is a hex or
     * base32 secret, above 4.5 is base64-or-better randomness. The maximum for
     * printable ASCII is about 6.5.
     */
    public static double shannon(String value) {
        if (value == null || value.isEmpty()) {
            return 0.0d;
        }
        int[] counts = new int[128];
        int considered = 0;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < 128) {
                counts[character]++;
                considered++;
            }
        }
        if (considered == 0) {
            return 0.0d;
        }
        double entropy = 0.0d;
        for (int count : counts) {
            if (count > 0) {
                double probability = (double) count / considered;
                entropy -= probability * (Math.log(probability) / Math.log(2));
            }
        }
        return entropy;
    }

    /**
     * Whether a token looks like a random secret rather than a word.
     *
     * <p>Length and character-class variety alongside entropy, because entropy on
     * a short string is meaningless — {@code "abc123"} scores 2.58, the same as a
     * word, and {@code "xk7"} scores 1.58 while being maximally random for its
     * length. Requiring both a floor on length and a mix of classes is what keeps
     * the false-positive rate survivable.
     */
    public static boolean looksRandom(String token, double entropyThreshold) {
        if (token == null || token.length() < 16) {
            return false;
        }
        if (shannon(token) < entropyThreshold) {
            return false;
        }
        boolean hasLower = false;
        boolean hasUpper = false;
        boolean hasDigit = false;
        for (int index = 0; index < token.length(); index++) {
            char character = token.charAt(index);
            hasLower |= character >= 'a' && character <= 'z';
            hasUpper |= character >= 'A' && character <= 'Z';
            hasDigit |= character >= '0' && character <= '9';
        }
        int classes = (hasLower ? 1 : 0) + (hasUpper ? 1 : 0) + (hasDigit ? 1 : 0);
        return classes >= 2;
    }
}
