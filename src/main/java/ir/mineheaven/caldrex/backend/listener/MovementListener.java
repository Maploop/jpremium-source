package ir.mineheaven.caldrex.backend.listener;

import ir.mineheaven.caldrex.backend.SessionManager;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerMoveEvent;

public class MovementListener extends AbstractInteractionRestrictor {
    public MovementListener(SessionManager sessionManager) {
        super(sessionManager);
    }

    @EventHandler(
            priority = EventPriority.HIGH,
            ignoreCancelled = true
    )
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if ((from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) && this.isInteractionRestricted(event.getPlayer())) {
            from.setYaw(to.getYaw());
            from.setPitch(to.getPitch());
            event.setTo(from);
        }

    }
}
