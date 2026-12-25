package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;

/** Forwards the player's current session state each time a backend server is connected. */
public class ServerPostConnectListener {
    private final CaldrexVelocity plugin;

    public ServerPostConnectListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onServerConnected(ServerPostConnectEvent event) {
        Player player = event.getPlayer();
        SessionCache.fromUUID(player.getUniqueId()).ifPresent(profile -> {
            if (profile.isRedirectingToLastServer()) {
                profile.setRedirectingToLastServer(false);
                plugin.getMessageHandler().sendMessage(profile, "lastServerRedirection");
            }
            plugin.getRedirectHandler().sendBackendData(profile, player);
        });
    }
}
