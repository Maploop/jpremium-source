package ir.mineheaven.caldrex.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public class Base64Util {
    private Base64Util() {
        throw new AssertionError();
    }

    public static String encodeUtf8(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public static UUID convertHandshakeToUuid(String handshakeValue) {
        return UUID.fromString(handshakeValue.replaceAll("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
    }

    public static boolean isClassAvailable(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }
}
