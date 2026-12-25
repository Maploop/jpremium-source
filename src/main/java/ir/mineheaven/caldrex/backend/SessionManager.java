package ir.mineheaven.caldrex.backend;

import com.google.gson.JsonObject;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks the proxy-supplied state of players connected to this backend. */
public class SessionManager {
    private final Map<UUID, PlayerSessionData> sessions = new ConcurrentHashMap<>();

    public Optional<PlayerSessionData> find(UUID playerId) {
        return Optional.ofNullable(this.sessions.get(playerId));
    }

    public void add(PlayerSessionData session) {
        this.sessions.put(session.getPlayerId(), session);
    }

    public void remove(PlayerSessionData session) {
        this.sessions.remove(session.getPlayerId());
    }

    public static class PlayerSessionData {
        private final UUID playerId;
        private CaldrexUserImpl.LoginState loginState;
        private String captchaCode;
        private JsonObject profileJson;
        private boolean captchaRendered;

        private PlayerSessionData(UUID playerId) {
            this.playerId = playerId;
            this.loginState = CaldrexUserImpl.LoginState.UNKNOWN;
        }

        public static PlayerSessionData forPlayer(Player player) {
            return new PlayerSessionData(player.getUniqueId());
        }

        public UUID getPlayerId() {
            return this.playerId;
        }

        public CaldrexUserImpl.LoginState getLoginState() {
            return this.loginState;
        }

        public void setLoginState(CaldrexUserImpl.LoginState loginState) {
            this.loginState = loginState;
        }

        public String getCaptchaCode() {
            return this.captchaCode;
        }

        public void setCaptchaCode(String captchaCode) {
            this.captchaCode = captchaCode;
        }

        public JsonObject getProfileJson() {
            return this.profileJson;
        }

        public void setProfileJson(String json) {
            this.profileJson = CaldrexUtils.GSON.fromJson(json, JsonObject.class);
        }

        public boolean isCaptchaRendered() {
            return this.captchaRendered;
        }

        public void setCaptchaRendered(boolean rendered) {
            this.captchaRendered = rendered;
        }

        public boolean hasCaptchaCode() {
            return this.captchaCode != null;
        }

        public boolean hasProfileJson() {
            return this.profileJson != null;
        }

        public Player getPlayer() {
            return Bukkit.getPlayer(this.playerId);
        }
    }
}
