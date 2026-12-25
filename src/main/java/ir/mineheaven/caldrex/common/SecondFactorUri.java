package ir.mineheaven.caldrex.common;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class SecondFactorUri {
    private SecondFactorUri() {
    }

    public static String build(String serverName, String username, String secret) {
        String issuer = encode(serverName);
        return String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s", issuer, encode(username), secret, issuer);
    }

    /** Message used when messages.yml of an older installation has no requestSecondFactorManualSecret key. */
    public static final String DEFAULT_MANUAL_SECRET_MESSAGE = "&8[&a&l»&8] &7Cannot scan the QR code? Add this key manually in your authenticator app: &f%secret% &7Then execute /activatesecondfactor <password> <code>!";

    /** Link to the external QR service (api.qrserver.com); the enrollment URI, including the secret, is sent to it. */
    public static String qrCodeUrl(String enrollmentUri) {
        return "https://api.qrserver.com/v1/create-qr-code/?size=256x256&data="
                + URLEncoder.encode(enrollmentUri, StandardCharsets.UTF_8);
    }

    /**
     * Text of the manual-secret message.
     *
     * @param configured value of requestSecondFactorManualSecret in messages.yml (null = key missing, "" = disabled)
     * @return the text with %secret% replaced, or null when the server owner disabled the message
     */
    public static String manualSecretText(String configured, String secret) {
        String template = configured == null ? DEFAULT_MANUAL_SECRET_MESSAGE : configured;
        return template.isEmpty() ? null : template.replace("%secret%", secret);
    }

    private static String encode(String value) {
        return URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8).replace("+", "%20");
    }
}
