package ir.mineheaven.caldrex.common;

import ir.mineheaven.caldrex.library.BCrypt;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Objects;

public class PasswordHashing {
    private static final DigestHasher SHA256_DIGEST_HASHER;
    private static final DigestHasher SHA512_DIGEST_HASHER;
    private static final BcryptHasher BCRYPT_HASHER;

    static {
        SHA256_DIGEST_HASHER = new DigestHasher(HashAlgorithm.SHA256);
        SHA512_DIGEST_HASHER = new DigestHasher(HashAlgorithm.SHA512);
        BCRYPT_HASHER = new BcryptHasher();
    }

    private PasswordHashing() {
        throw new AssertionError();
    }

    public static String hash(HashAlgorithm hashAlgorithm, String password) {
        switch (hashAlgorithm) {
            case SHA256 -> {
                return SHA256_DIGEST_HASHER.hash(password);
            }
            case SHA512 -> {
                return SHA512_DIGEST_HASHER.hash(password);
            }
            case BCRYPT -> {
                return BCRYPT_HASHER.hash(password);
            }
            default -> throw new IllegalArgumentException();
        }
    }

    public static boolean check(String password, String storedHash) {
        HashAlgorithm hashAlgorithm = HashAlgorithm.valueOf(storedHash.split("\\$")[0]);
        switch (hashAlgorithm) {
            case SHA256 -> {
                return SHA256_DIGEST_HASHER.check(password, storedHash);
            }
            case SHA512 -> {
                return SHA512_DIGEST_HASHER.check(password, storedHash);
            }
            case BCRYPT -> {
                return BCRYPT_HASHER.check(password, storedHash);
            }
            default -> throw new IllegalArgumentException();
        }
    }

    public static boolean usesDifferentAlgorithm(HashAlgorithm hashAlgorithm, String storedHash) {
        HashAlgorithm storedAlgorithm = HashAlgorithm.valueOf(storedHash.split("\\$")[0]);
        return !Objects.equals(hashAlgorithm, storedAlgorithm);
    }

    public enum HashAlgorithm {
        SHA256("SHA-256", 64),
        SHA512("SHA-512", 128),
        BCRYPT("BCRYPT", -1);

        private final String name;
        private final int bits;

        HashAlgorithm(String name, int bits) {
            this.name = name;
            this.bits = bits;
        }

    }

    private static class DigestHasher {
        private final HashAlgorithm algorithm;
        private final SecureRandom random;

        private DigestHasher(HashAlgorithm hashAlgorithm) {
            this.algorithm = hashAlgorithm;
            this.random = new SecureRandom();
            // Fail fast at start-up if the algorithm is unavailable.
            this.newDigest();
        }

        /**
         * MessageDigest is stateful and NOT thread-safe, so every digest gets its own instance
         * (commands run on a thread pool). SecureRandom is thread-safe and stays shared.
         */
        private MessageDigest newDigest() {
            try {
                return MessageDigest.getInstance(this.algorithm.name);
            } catch (NoSuchAlgorithmException noSuchAlgorithmException) {
                throw new RuntimeException(noSuchAlgorithmException);
            }
        }

        private String generateSalt() {
            byte[] saltBytes = new byte[16];
            this.random.nextBytes(saltBytes);
            return String.format("%016x", new BigInteger(1, saltBytes));
        }

        private String digestHex(String input) {
            return this.digestHex(input, StandardCharsets.UTF_8);
        }

        private String digestHex(String input, Charset charset) {
            byte[] inputBytes = input.getBytes(charset);
            byte[] digest = this.newDigest().digest(inputBytes);
            return String.format("%0" + this.algorithm.bits + "x", new BigInteger(1, digest));
        }

        private String hash(String password) {
            String salt = this.generateSalt();
            String passwordDigest = this.digestHex(password);
            String saltedDigest = this.digestHex(passwordDigest + salt);
            return this.algorithm + "$" + salt + "$" + saltedDigest;
        }

        private boolean check(String password, String storedHash) {
            String[] parts = storedHash.split("\\$");
            if (this.matches(password, parts[1], parts[2], StandardCharsets.UTF_8)) {
                return true;
            }
            // Hashes written before UTF-8 was fixed used the server's default charset.
            Charset legacy = Charset.defaultCharset();
            return !legacy.equals(StandardCharsets.UTF_8) && this.matches(password, parts[1], parts[2], legacy);
        }

        private boolean matches(String password, String salt, String expected, Charset charset) {
            return this.digestHex(this.digestHex(password, charset) + salt).equals(expected);
        }
    }

    private static class BcryptHasher {
        private String hash(String password) {
            String salt = BCrypt.gensalt();
            String hashed = BCrypt.hashpw(password, salt);
            return hashed.replace("$2a", "BCRYPT");
        }

        private boolean check(String password, String storedHash) {
            String bcryptHash = storedHash.replace("BCRYPT", "$2a");
            return BCrypt.checkpw(password, bcryptHash);
        }
    }
}
