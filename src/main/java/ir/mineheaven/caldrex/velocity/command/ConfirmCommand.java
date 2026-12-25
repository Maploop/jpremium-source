package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

/** Executes a player's pending confirmation before it expires. */
public class ConfirmCommand extends AbstractVelocityPlayerCommand {

    public ConfirmCommand(CaldrexVelocity plugin) {
        super(plugin, "confirm");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.hasPendingConfirmation()) {
            this.messageHandler.sendMessage(user, "confirmNotWaiting");
        } else {
            user.runPendingConfirmation();
        }
    }
}
