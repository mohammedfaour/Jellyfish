package Model;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Turns the administrator password into a salted verifier, so the password itself is never
 * saved (SRS FR-A-03, DATA-05).
 * <p>
 * The verifier is PBKDF2 with HMAC-SHA-256, which is part of Java, with a new random
 * 16-byte salt for every password. It is one line of text:
 * {@code pbkdf2-sha256$<iterations>$<salt in Base64>$<hash in Base64>}. Checking a password
 * repeats the same calculation with the saved salt and iteration count and compares the
 * results in constant time.
 */
public final class PasswordHasher {

    /** Iterations for a new password: slow enough to make guessing expensive. */
    public static final int DEFAULT_ITERATIONS = 210_000;

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PREFIX = "pbkdf2-sha256";
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private final int iterations;
    private final SecureRandom random;

    /** Creates the hasher of the real program. */
    public PasswordHasher() {
        this(DEFAULT_ITERATIONS, new SecureRandom());
    }

    /**
     * Package-private: tests use fewer iterations, so they run fast.
     *
     * @param iterations iterations for new passwords, 1 or more
     * @param random     source of the salts
     */
    PasswordHasher(int iterations, SecureRandom random) {
        if (iterations < 1 || random == null) {
            throw new IllegalArgumentException("iterations must be 1 or more and random not null");
        }
        this.iterations = iterations;
        this.random = random;
    }

    /**
     * @param password the password; it is not kept
     * @return a new verifier with a new random salt
     * @throws IllegalArgumentException if password is null
     */
    public String hash(char[] password) {
        if (password == null) {
            throw new IllegalArgumentException("password must not be null");
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, iterations);
        Base64.Encoder base64 = Base64.getEncoder();
        return PREFIX + "$" + iterations + "$" + base64.encodeToString(salt) + "$"
                + base64.encodeToString(hash);
    }

    /**
     * @param password a password typed by the user
     * @param verifier a verifier made by {@link #hash(char[])}
     * @return true if the password is the one the verifier was made from
     * @throws IllegalArgumentException if password is null or the verifier is not well formed
     */
    public boolean matches(char[] password, String verifier) {
        if (password == null) {
            throw new IllegalArgumentException("password must not be null");
        }
        Parts parts = parse(verifier);
        if (parts == null) {
            throw new IllegalArgumentException("not a password verifier");
        }
        byte[] actual = pbkdf2(password, parts.salt(), parts.iterations());
        return MessageDigest.isEqual(actual, parts.hash());
    }

    /**
     * @param verifier text read from the credentials file
     * @return true if it has the form of a verifier made by this class
     */
    public static boolean isWellFormed(String verifier) {
        return parse(verifier) != null;
    }

    /** The three parts of a verifier, or null if the text is not a verifier. */
    private static Parts parse(String verifier) {
        if (verifier == null) {
            return null;
        }
        String[] fields = verifier.strip().split("\\$");
        if (fields.length != 4 || !fields[0].equals(PREFIX)) {
            return null;
        }
        try {
            int iterations = Integer.parseInt(fields[1]);
            byte[] salt = Base64.getDecoder().decode(fields[2]);
            byte[] hash = Base64.getDecoder().decode(fields[3]);
            if (iterations < 1 || salt.length != SALT_BYTES || hash.length != HASH_BITS / 8) {
                return null;
            }
            return new Parts(iterations, salt, hash);
        } catch (IllegalArgumentException e) { // not a number, or not Base64
            return null;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITHM + " is not available in this Java", e);
        } finally {
            spec.clearPassword();
        }
    }

    private record Parts(int iterations, byte[] salt, byte[] hash) {
    }
}
