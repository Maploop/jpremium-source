package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;

/** Removes disconnected profiles from the online cache and records the previous server. */
public final class DisconnectListener {
    private final CaldrexVelocity plugin;

    public DisconnectListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        if (event.getLoginStatus() == DisconnectEvent.LoginStatus.CONFLICTING_LOGIN) {
            // A second connection was rejected because the account is already online: it does not own the cached profile.
            return;
        }
        Player player = event.getPlayer();
        Player activePlayer = plugin.getProxyServer().getPlayer(player.getUniqueId()).orElse(null);
        if (activePlayer != null && activePlayer != player && activePlayer.isActive()) {
            // Another live connection already uses this unique id: keep its profile.
            return;
        }
        CaldrexUserImpl profile = SessionCache.fromUUID(player.getUniqueId()).orElse(null);
        if (profile == null) {
            return;
        }
        SessionCache.removeConnectedProfile(profile);
        if (!profile.isLogged()) {
            profile.setAuthenticationDeadline(0L);
            profile.setForcedHostTarget(null);
            plugin.getMessageHandler().removeBossBar(profile);
        }
        profile.setLogged(false);
        profile.setPendingSecondFactorSecret(null);
        profile.clearPendingConfirmation();

        ServerConnection connection = event.getPlayer().getCurrentServer().orElse(null);
        if (plugin.getConfiguration().getBoolean("lastServerRedirection") && connection != null) {
            String previousServer = connection.getServerInfo().getName();
            if (!plugin.getConfiguration().getStringList("mainServerNames").contains(previousServer)
                    && !plugin.getConfiguration().getStringList("limboServerNames").contains(previousServer)) {
                profile.setLastServer(previousServer);
                plugin.runAsync(() -> plugin.getDatabase().updateUser(profile));
            }
        }
    }
}
