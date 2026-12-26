package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class ActivateSecondFactorCommand extends AbstractVelocityPlayerCommand {
    public ActivateSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "activateSecondFactor");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserNotLogged");
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserHasAlreadySecondFactor");
        } else if (!user.hasPendingSecondFactorSecret()) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUserNotRequestedSecondFactor");
        } else if (arguments.length != 2) {
            this.messageHandler.sendMessage(user, "activateSecondFactorErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "activateSecondFactorErrorWrongPassword")) {
            return;
        } else {
            int number;
            try {
                number = Integer.parseInt(arguments[1]);
            } catch (NumberFormatException exception) {
                this.messageHandler.sendMessage(user, "activateSecondFactorErrorWrongCode");
                return;
            }

            if (!this.plugin.getGoogleAuthenticator().authorize(user.getPendingSecondFactorSecret(), number)) {
                this.messageHandler.sendMessage(user, "activateSecondFactorErrorWrongCode");
            } else {
                user.setVerificationToken(user.getPendingSecondFactorSecret());
                user.setPendingSecondFactorSecret(null);
                this.messageHandler.sendMessage(user, "activateSecondFactorSuccessSecondFactorActivated");
                this.database.updateUser(user);
                this.plugin.fireEventAsync((Object) (new UserEvent.ActivateSecondFactor(user, player)));
            }
        }

    }
}
