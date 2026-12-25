package ir.mineheaven.caldrex.backend;

import com.google.gson.JsonElement;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

public class Placeholder extends PlaceholderExpansion {
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private final Plugin plugin;
    private final SessionManager sessionManager;

    public Placeholder(Plugin plugin, SessionManager sessionManager) {
        this.plugin = plugin;
        this.sessionManager = sessionManager;
    }

    public String getIdentifier() {
        return "Caldrex";
    }

    public String getAuthor() {
        return "Jakubson";
    }

    public String getVersion() {
        return this.plugin.getDescription().getVersion();
    }

    public String onRequest(OfflinePlayer player, String params) {
        if (Objects.isNull(player)) {
            return null;
        } else {
            UUID uniqueId = player.getUniqueId();
            SessionManager.PlayerSessionData session = this.sessionManager.find(uniqueId).orElse(null);
            if (Objects.isNull(session)) {
                return null;
            } else if (params.startsWith("state")) {
                return session.getLoginState().name();
            } else if (params.startsWith("captcha_code")) {
                return session.getCaptchaCode();
            } else if (params.startsWith("unique_id")) {
                return this.getProfileText(session, "uniqueId");
            } else if (params.startsWith("premium_id")) {
                return this.getProfileText(session, "premiumId");
            } else if (params.startsWith("last_nickname")) {
                return this.getProfileText(session, "lastNickname");
            } else if (params.startsWith("hashed_password")) {
                return this.getProfileText(session, "hashedPassword");
            } else if (params.startsWith("verification_token")) {
                return this.getProfileText(session, "verificationToken");
            } else if (params.startsWith("email_address")) {
                return this.getProfileText(session, "emailAddress");
            } else if (params.startsWith("session_expires")) {
                return this.formatProfileTimestamp(session, "sessionExpires");
            } else if (params.startsWith("last_server")) {
                return this.getProfileText(session, "lastServer");
            } else if (params.startsWith("last_address")) {
                return this.getProfileText(session, "lastAddress");
            } else if (params.startsWith("last_seen")) {
                return this.formatProfileTimestamp(session, "lastSeen");
            } else if (params.startsWith("first_address")) {
                return this.getProfileText(session, "firstAddress");
            } else {
                return params.startsWith("first_seen") ? this.formatProfileTimestamp(session, "firstSeen") : null;
            }
        }
    }

    private String getProfileText(SessionManager.PlayerSessionData session, String field) {
        return this.formatProfileValue(session, field, JsonElement::getAsString);
    }

    private String formatProfileTimestamp(SessionManager.PlayerSessionData session, String field) {
        return this.formatProfileValue(session, field, (element) -> timeFormatter.format(Instant.ofEpochSecond(element.getAsLong())));
    }

    private String formatProfileValue(SessionManager.PlayerSessionData session, String field, Function<JsonElement, String> formatter) {
        return session.hasProfileJson() && session.getProfileJson().has(field) ? formatter.apply(session.getProfileJson().get(field)) : "<null>";
    }
}
