package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceDeactivateSecondFactorCommand extends AbstractVelocityForceCommand {
    public ForceDeactivateSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "forceDeactivateSecondFactor");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUserNotRegistered");
        } else if (!user.hasVerificationToken()) {
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorErrorUserHasNotSecondFactor");
        } else {
            user.setVerificationToken(null);
            this.messageHandler.sendMessage(source, "forceDeactivateSecondFactorSuccessSecondFactorDeactivated");
            this.messageHandler.sendMessage(user, "deactivateSecondFactorSuccessSecondFactorDeactivated");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.DeactivateSecondFactor(user, source)));
        }

    }
}
