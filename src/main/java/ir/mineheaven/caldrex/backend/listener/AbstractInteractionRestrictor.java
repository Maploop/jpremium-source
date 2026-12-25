package ir.mineheaven.caldrex.backend.listener;

import ir.mineheaven.caldrex.backend.SessionManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Listener;

public abstract class AbstractInteractionRestrictor implements Listener {
    private final SessionManager sessionManager;

    public AbstractInteractionRestrictor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    protected boolean isInteractionRestricted(Entity entity) {
        return entity instanceof Player && this.sessionManager.find(entity.getUniqueId()).filter((user) -> !user.getPlayer().hasMetadata("NPC")).filter((user) -> !user.getLoginState().isAuthenticated()).isPresent();
    }

    protected void cancelIfRestricted(Cancellable event, Entity entity) {
        if (this.isInteractionRestricted(entity)) {
            event.setCancelled(true);
        }

    }
}
