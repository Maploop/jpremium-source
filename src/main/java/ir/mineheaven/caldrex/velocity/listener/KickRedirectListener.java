package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.KickedFromServerEvent;
import com.velocitypowered.api.event.player.KickedFromServerEvent.Notify;
import com.velocitypowered.api.event.player.KickedFromServerEvent.RedirectPlayer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.text.Component;

import java.util.List;

public class KickRedirectListener {
    private final CaldrexVelocity plugin;

    public KickRedirectListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void kickRedirectListener(KickedFromServerEvent event) {
        Player player = event.getPlayer();
        CaldrexUserImpl user = SessionCache.fromUUID(player.getUniqueId()).orElse(null);
        if (user != null && user.isRedirectingToLastServer()) {
            user.setRedirectingToLastServer(false);
            List mainServers = this.plugin.getConfiguration().getStringList("mainServerNames");
            Component errorMessage = this.plugin.getMessageHandler().buildComponent("lastServerRedirectionError", player.getUsername());
            if (player.getCurrentServer().isPresent() && mainServers.contains(player.getCurrentServer().get().getServerInfo().getName())) {
                event.setResult(Notify.create(errorMessage));
                return;
            }

            RegisteredServer target = this.plugin.getRedirectHandler().getRandomServer(mainServers);
            // No reachable main server: keep the default result of the kick.
            if (target != null) {
                event.setResult(RedirectPlayer.create(target, errorMessage));
            }
        }

    }
}
