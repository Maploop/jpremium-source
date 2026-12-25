package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerChooseInitialServerEvent;
import com.velocitypowered.api.proxy.server.RegisteredServer;

/** Lets the redirect handler select the initial server from the player's session state. */
public final class InitialServerListener {
    private final CaldrexVelocity plugin;

    public InitialServerListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onInitialServerChoice(PlayerChooseInitialServerEvent event) {
        SessionCache.fromUUID(event.getPlayer().getUniqueId()).ifPresent(profile -> {
            RegisteredServer target = plugin.getRedirectHandler().determineInitialServer(profile);
            if (target != null) {
                event.setInitialServer(target);
            }
        });
    }
}
