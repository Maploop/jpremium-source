package ir.mineheaven.caldrex.backend;

import ir.mineheaven.caldrex.common.Base64Util;
import ir.mineheaven.caldrex.common.CaldrexUtils;

import java.util.UUID;
import java.util.logging.Logger;

public class HandshakeData {
    private static final String MSG_DECODE_EXCEPTION = "An unexpected exception occurred during decoding the handshake packet (%s)!";
    private static final String MSG_TOO_LARGE = "The handshake packet is too large (%s) - maximum is 8000!";
    private static final String MSG_INCORRECT_ARGUMENTS = "The handshake packet contains incorrect arguments count (%s)!";
    private static final String MSG_INCORRECT_TOKEN = "The handshake packet contains an incorrect access token (%s)!";
    private final Logger logger;
    private final PluginConfiguration config;

    public HandshakeData(Logger logger, PluginConfiguration config) {
        this.logger = logger;
        this.config = config;
    }

    public Result decode(String handshake) {
        try {
            return this.parseForwardedHandshake(handshake);
        } catch (Throwable throwable) {
            this.logDecodeWarning("An unexpected exception occurred during decoding the handshake packet (%s)!", Base64Util.encodeUtf8(handshake));
            throwable.printStackTrace();
            return Result.invalid();
        }
    }

    private Result parseForwardedHandshake(String handshake) {
        if (handshake.length() > 8000) {
            this.logDecodeWarning("The handshake packet is too large (%s) - maximum is 8000!", handshake.length());
            return Result.invalid();
        } else {
            String[] parts = handshake.split("\u0000");
            if (parts.length != 3 && parts.length != 4) {
                this.logDecodeWarning("The handshake packet contains incorrect arguments count (%s)!", Base64Util.encodeUtf8(handshake));
                return Result.invalid();
            } else {
                String receivedToken = parts[0];
                String socketAddressHostname = parts[1];
                String premiumIdText = parts[2];
                String propertiesJson = parts.length > 3 ? parts[3] : "[]";
                String expectedToken = this.config.getAccessToken();
                if (!expectedToken.equals(receivedToken)) {
                    this.logDecodeWarning("The handshake packet contains an incorrect access token (%s)!", Base64Util.encodeUtf8(handshake));
                    return Result.invalid();
                } else {
                    return Result.ofForwardingData(CaldrexUtils.trimmedToUUID(premiumIdText), socketAddressHostname, propertiesJson);
                }
            }
        }
    }

    private void logDecodeWarning(String format, Object... arguments) {
        this.logger.warning(String.format(format, arguments));
    }

    public static class Result {
        private static final Result EMPTY = new Result(null, null, null);
        private final UUID premiumId;
        private final String socketAddressHostname;
        private final String propertiesJson;

        private Result(UUID premiumId, String socketAddressHostname, String propertiesJson) {
            this.premiumId = premiumId;
            this.socketAddressHostname = socketAddressHostname;
            this.propertiesJson = propertiesJson;
        }

        public static Result invalid() {
            return EMPTY;
        }

        public static Result ofForwardingData(UUID premiumId, String socketAddressHostname, String propertiesJson) {
            return new Result(premiumId, socketAddressHostname, propertiesJson);
        }

        public UUID getPremiumId() {
            return this.premiumId;
        }

        public String getSocketAddressHostname() {
            return this.socketAddressHostname;
        }

        public String getPropertiesJson() {
            return this.propertiesJson;
        }

        public boolean isValid() {
            return this.premiumId != null && this.socketAddressHostname != null && this.propertiesJson != null;
        }

        public String toForwardedHostname() {
            return "\u0000" + this.socketAddressHostname + "\u0000" + this.premiumId + "\u0000" + this.propertiesJson;
        }
    }
}
