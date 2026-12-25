package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.connection.PreLoginEvent;

/** Runs profile lookup after other pre-login listeners have set the connection mode. */
public final class PreLoginListener {
    private final CaldrexVelocity plugin;

    public PreLoginListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe(order = PostOrder.LAST)
    public EventTask onPreLogin(PreLoginEvent event) {
        if (!event.getResult().isAllowed() || !event.getConnection().isActive()) {
            return null;
        }
        if (plugin.getConfiguration().getBoolean("floodgateSupport") && event.getResult().isForceOfflineMode()) {
            return null;
        }
        return EventTask.async(new PreLoginHandler(plugin, event));
    }
}
