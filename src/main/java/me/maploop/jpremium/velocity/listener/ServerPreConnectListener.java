package me.maploop.jpremium.velocity.listener;

import me.maploop.jpremium.common.SessionCache;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.util.List;

/** Keeps players without an authenticated session within the configured limbo servers. */
public final class ServerPreConnectListener {
    private final CaldrexVelocity plugin;

    public ServerPreConnectListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onServerPreConnect(ServerPreConnectEvent event) {
        SessionCache.fromUUID(event.getPlayer().getUniqueId()).ifPresent(profile -> {
            List<String> limboServers = plugin.getConfiguration().getStringList("limboServerNames");
            RegisteredServer target = event.getResult().getServer().orElse(null);
            if (!profile.isLogged() && target != null && !limboServers.isEmpty()
                    && !limboServers.contains(target.getServerInfo().getName())) {
                event.setResult(ServerPreConnectEvent.ServerResult.denied());
            }
        });
    }
}
