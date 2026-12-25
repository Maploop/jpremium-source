package ir.mineheaven.caldrex.common;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Pattern;

public class CaldrexUtils {
    /** Parses key=value lines. Only the first '=' separates; lines without a key or '=' are skipped. */
    public static java.util.Map<String, String> parseProperties(java.util.List<String> lines) {
        java.util.Map<String, String> properties = new java.util.LinkedHashMap<>();
        for (String line : lines) {
            int separator = line.indexOf('=');
            if (separator > 0) {
                properties.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
            }
        }
        return properties;
    }

    public static final Pattern USERNAME_PATTERN = Pattern.compile("[a-zA-Z0-9_]{2,16}");
    public static final Pattern EMAIL_PATTERN = Pattern.compile("[\\S]{2,32}@[\\S]{2,32}\\.[a-zA-Z]{2,16}");
    public static final Gson GSON = (new GsonBuilder()).excludeFieldsWithoutExposeAnnotation().registerTypeAdapter(Instant.class, (new TypeAdapter<Instant>() {
        public void write(JsonWriter writer, Instant instant) throws IOException {
            writer.value(instant.getEpochSecond());
        }

        public Instant read(JsonReader reader) throws IOException {
            return Instant.ofEpochSecond(reader.nextLong());
        }
    }).nullSafe()).create();
    private static final Random RANDOM = new SecureRandom();
    private static final String ALPHANUMERIC_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final String CAPTCHA_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String NUMERIC_CHARACTERS = "0123456789";

    private CaldrexUtils() {
        throw new AssertionError();
    }

    public static String generateRandomString(int length) {
        return generateRandomCharacters(ALPHANUMERIC_CHARACTERS, length);
    }

    public static String generateRecoveryCode() {
        return generateRandomCharacters(CAPTCHA_CHARACTERS, 6);
    }

    public static String generateCaptchaCode() {
        return generateRandomCharacters(NUMERIC_CHARACTERS, 6);
    }

    private static String generateRandomCharacters(String characters, int length) {
        StringBuilder builder = new StringBuilder(length);

        for (int index = 0; index < length; ++index) {
            int charactersLength = characters.length();
            int randomIndex = RANDOM.nextInt(charactersLength);
            char character = characters.charAt(randomIndex);
            builder.append(character);
        }

        return builder.toString();
    }

    public static UUID generateOfflineModeUUID(String username) {
        String offlineName = "OfflinePlayer:" + username;
        return UUID.nameUUIDFromBytes(offlineName.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static <T> T[] prependArgument(T[] arguments, T argument) {
        Object[] result = Arrays.copyOf(arguments, arguments.length + 1);
        result[0] = argument;
        System.arraycopy(arguments, 0, result, 1, arguments.length);
        return (T[]) result;
    }

    public static <T> T[] dropLastArgument(T[] arguments) {
        Object[] result = Arrays.copyOf(arguments, arguments.length - 1);
        System.arraycopy(arguments, 0, result, 0, arguments.length - 1);
        return (T[]) result;
    }

    public static UUID trimmedToUUID(String trimmed) {
        return trimmed != null && !trimmed.isEmpty() ? UUID.fromString(trimmed.replaceAll("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")) : null;
    }

    public static String UUIDToTrimmed(UUID uuid) {
        return uuid == null ? null : uuid.toString().replace("-", "");
    }

    public static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    public static Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public static String getTrimmedUUID(UUID uuid) {
        return UUIDToTrimmed(uuid);
    }

    public static UUID parseTrimmedUUID(String trimmed) {
        return trimmedToUUID(trimmed);
    }

    public static Instant fromSqlTimestamp(Timestamp timestamp) {
        return toInstant(timestamp);
    }

    public static Timestamp toSqlTimestamp(Instant instant) {
        return toTimestamp(instant);
    }

    public static Pattern compileUsernamePattern(String regex) {
        return regex != null && !regex.isBlank() ? Pattern.compile(regex) : USERNAME_PATTERN;
    }

    public static Optional<UUID> trimmedToUuidOptional(String value) {
        try {
            if (value.length() == 32) {
                return Optional.of(UUID.fromString(value.replaceAll("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")));
            }

            if (value.length() == 36) {
                return Optional.of(UUID.fromString(value));
            }
        } catch (IllegalArgumentException exception) {
        }

        return Optional.empty();
    }

    /** Profile JSON for back-end servers: never carries the password hash or the second factor secret. */
    public static String toBackendJson(CaldrexUserImpl profile) {
        com.google.gson.JsonObject json = GSON.toJsonTree(profile).getAsJsonObject();
        json.remove("hashedPassword");
        json.remove("verificationToken");
        return GSON.toJson(json);
    }
}
