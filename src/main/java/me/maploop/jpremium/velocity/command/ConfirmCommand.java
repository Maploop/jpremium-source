package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.velocity.CaldrexVelocity;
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
