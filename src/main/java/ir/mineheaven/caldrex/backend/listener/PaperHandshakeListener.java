package ir.mineheaven.caldrex.backend.listener;

import com.destroystokyo.paper.event.player.PlayerHandshakeEvent;
import ir.mineheaven.caldrex.backend.HandshakeData;
import ir.mineheaven.caldrex.backend.PluginConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.logging.Logger;

public class PaperHandshakeListener implements Listener {
    private final PluginConfiguration config;
    private final HandshakeData handshakeData;

    private PaperHandshakeListener(Logger logger, PluginConfiguration config) {
        this.config = config;
        this.handshakeData = new HandshakeData(logger, config);
    }

    public static void register(Plugin plugin, Logger logger, PluginConfiguration config) {
        plugin.getServer().getPluginManager().registerEvents(new PaperHandshakeListener(logger, config), plugin);
    }

    @EventHandler(
            priority = EventPriority.LOW
    )
    public void onPlayerHandshake(PlayerHandshakeEvent event) {
        String handshake = event.getOriginalHandshake();
        HandshakeData.Result result = this.handshakeData.decode(handshake);
        if (result.isValid()) {
            event.setServerHostname("");
            event.setUniqueId(result.getPremiumId());
            event.setSocketAddressHostname(result.getSocketAddressHostname());
            event.setPropertiesJson(result.getPropertiesJson());
        } else {
            event.setFailed(true);
            event.setFailMessage(this.config.getDisconnectionMessage());
        }

    }
}
