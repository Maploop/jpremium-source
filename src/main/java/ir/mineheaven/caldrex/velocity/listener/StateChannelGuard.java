package ir.mineheaven.caldrex.velocity.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.Player;

/** Only the proxy may write to the backend state channel; drop anything a client sends. */
public class StateChannelGuard {
    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (event.getSource() instanceof Player && event.getIdentifier().getId().equals("caldrex:state")) {
            event.setResult(PluginMessageEvent.ForwardResult.handled());
        }
    }
}
