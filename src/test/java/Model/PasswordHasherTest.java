package Model;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for {@link PasswordHasher}: salted PBKDF2 verifiers (SRS FR-A-03, DATA-05). */
class PasswordHasherTest {

    /** Few iterations, so the tests run fast; the format and the checks are the same. */
    private final PasswordHasher hasher = new PasswordHasher(1_000, new SecureRandom());

    private static char[] pw(String text) {
        return text.toCharArray();
    }

    @Test
    void verifierHasTheDocumentedFormat() {
        String[] parts = hasher.hash(pw("Jellyfish2026")).split("\\$");

        assertEquals(4, parts.length);
        assertEquals("pbkdf2-sha256", parts[0]);
        assertEquals("1000", parts[1]);
        assertEquals(24, parts[2].length(), "16-byte salt in Base64");
        assertEquals(44, parts[3].length(), "32-byte hash in Base64");
    }

    @Test
    void theRightPasswordMatches() {
        String verifier = hasher.hash(pw("Jellyfish2026"));

        assertTrue(hasher.matches(pw("Jellyfish2026"), verifier));
    }

    @Test
    void anyOtherPasswordDoesNotMatch() {
        String verifier = hasher.hash(pw("Jellyfish2026"));

        assertFalse(hasher.matches(pw("Jellyfish2027"), verifier), "one character different");
        assertFalse(hasher.matches(pw("jellyfish2026"), verifier), "upper/lower case matters");
        assertFalse(hasher.matches(pw("Jellyfish2026 "), verifier), "a space at the end matters");
        assertFalse(hasher.matches(pw(""), verifier));
    }

    @Test
    void theSamePasswordGetsANewSaltEveryTime() {
        String first = hasher.hash(pw("Jellyfish2026"));
        String second = hasher.hash(pw("Jellyfish2026"));

        assertNotEquals(first, second);
        assertTrue(hasher.matches(pw("Jellyfish2026"), first));
        assertTrue(hasher.matches(pw("Jellyfish2026"), second));
    }

    @Test
    void theVerifierNeverContainsThePassword() {
        assertFalse(hasher.hash(pw("Jellyfish2026")).contains("Jellyfish2026"));
    }

    @Test
    void theIterationCountIsReadFromTheVerifier() {
        String madeWithFewIterations = hasher.hash(pw("Jellyfish2026"));
        PasswordHasher other = new PasswordHasher(5_000, new SecureRandom());

        assertTrue(other.matches(pw("Jellyfish2026"), madeWithFewIterations));
    }

    @Test
    void theRealHasherUsesTheDefaultIterationCount() {
        String verifier = new PasswordHasher().hash(pw("Jellyfish2026"));

        assertTrue(verifier.startsWith("pbkdf2-sha256$" + PasswordHasher.DEFAULT_ITERATIONS + "$"));
    }

    @Test
    void damagedVerifiersAreRecognised() {
        String good = hasher.hash(pw("Jellyfish2026"));
        String[] damaged = {
            null, "", "Jellyfish2026",                              // nothing, or a plain password
            good.replace("pbkdf2-sha256", "md5"),                     // another method
            good.substring(0, good.lastIndexOf('$')),                 // a part missing
            good.replace("$1000$", "$many$"),                         // count is not a number
            good.replace("$1000$", "$0$"),                            // count below 1
            good.substring(0, good.length() - 4) + "!!!!",            // hash is not Base64
            "pbkdf2-sha256$1000$AAAA$" + good.split("\\$")[3],       // salt too short
        };
        for (String verifier : damaged) {
            assertFalse(PasswordHasher.isWellFormed(verifier), String.valueOf(verifier));
        }
        assertTrue(PasswordHasher.isWellFormed(good));
        assertThrows(IllegalArgumentException.class, () -> hasher.matches(pw("x"), "damaged"));
    }

    @Test
    void missingValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
        assertThrows(IllegalArgumentException.class,
                () -> hasher.matches(null, hasher.hash(pw("Jellyfish2026"))));
        assertThrows(IllegalArgumentException.class, () -> new PasswordHasher(0, new SecureRandom()));
        assertThrows(IllegalArgumentException.class, () -> new PasswordHasher(10, null));
    }
}
