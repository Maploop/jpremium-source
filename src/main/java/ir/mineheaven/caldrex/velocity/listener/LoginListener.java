package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.ResultedEvent.ComponentResult;
import com.velocitypowered.api.event.connection.LoginEvent;
import com.velocitypowered.api.proxy.Player;
import java.time.Instant;
import java.util.UUID;

/** Loads Floodgate profiles and rejects other logins with no pre-login profile. */
public final class LoginListener {
    private final CaldrexVelocity plugin;

    public LoginListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe(order = PostOrder.FIRST)
    public EventTask onLogin(LoginEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        String nickname = player.getUsername();
        if (SessionCache.fromUUID(playerId).isPresent()) {
            return null;
        }
        boolean floodgateEnabled = plugin.getConfiguration().getBoolean("floodgateSupport");
        if (floodgateEnabled && playerId.getMostSignificantBits() == 0L) {
            return EventTask.async(() -> loadFloodgateProfile(player, playerId, nickname));
        }
        String reason = "preLoginErrorUserNotLoaded";
        if (floodgateEnabled && !CaldrexUtils.compileUsernamePattern(plugin.getConfiguration().getString("allowedUsernamePattern")).matcher(nickname).matches()) {
            reason = "preLoginErrorInvalidNickname";
        }
        event.setResult(ComponentResult.denied(plugin.getMessageHandler().buildComponent(reason, nickname)));
        return null;
    }

    private void loadFloodgateProfile(Player player, UUID playerId, String nickname) {
        CaldrexUserImpl profile = plugin.getDatabase().fetchUserProfileByUniqueId(playerId).orElse(null);
        if (profile != null) {
            SessionCache.putConnectedProfile(playerId, profile);
            if (!nickname.equals(profile.getLastNickname())) {
                profile.setLastNickname(nickname);
                plugin.getDatabase().updateUser(profile);
            }
            return;
        }

        profile = new CaldrexUserImpl(playerId);
        profile.setLastNickname(nickname);
        profile.setFirstAddress(player.getRemoteAddress().getAddress().getHostAddress());
        profile.setFirstSeen(Instant.now());
        plugin.getDatabase().insertUser(profile);
        SessionCache.putConnectedProfile(playerId, profile);
        plugin.fireEventAsync(new UserEvent.Register(profile, null));
    }
}
