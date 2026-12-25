package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceActivateSecondFactorCommand extends AbstractVelocityForceCommand {
    public ForceActivateSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "forceActivateSecondFactor");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserNotRegistered");
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserHasAlreadySecondFactor");
        } else if (!user.hasPendingSecondFactorSecret()) {
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorErrorUserNotRequestedSecondFactor");
        } else {
            user.setVerificationToken(user.getPendingSecondFactorSecret());
            user.setPendingSecondFactorSecret(null);
            this.messageHandler.sendMessage(source, "forceActivateSecondFactorSuccessSecondFactorActivated");
            this.messageHandler.sendMessage(user, "activateSecondFactorSuccessSecondFactorActivated");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.ActivateSecondFactor(user, source)));
        }

    }
}
