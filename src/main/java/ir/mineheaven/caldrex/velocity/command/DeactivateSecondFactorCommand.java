package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class DeactivateSecondFactorCommand extends AbstractVelocityPlayerCommand {
    public DeactivateSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "deactivateSecondFactor");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUserNotLogged");
        } else if (!user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUserHasNotSecondFactor");
        } else if (arguments.length != 2) {
            this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "deactivateSecondFactorErrorWrongPassword")) {
            return;
        } else {
            int number;
            try {
                number = Integer.parseInt(arguments[1]);
            } catch (NumberFormatException exception) {
                this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorWrongCode");
                return;
            }

            if (!this.plugin.getGoogleAuthenticator().authorize(user.getVerificationToken(), number)) {
                this.messageHandler.sendMessage(user, "deactivateSecondFactorErrorWrongCode");
            } else {
                user.setVerificationToken(null);
                this.messageHandler.sendMessage(user, "deactivateSecondFactorSuccessSecondFactorDeactivated");
                this.database.updateUser(user);
                this.plugin.fireEventAsync((Object) (new UserEvent.DeactivateSecondFactor(user, player)));
            }
        }

    }
}
