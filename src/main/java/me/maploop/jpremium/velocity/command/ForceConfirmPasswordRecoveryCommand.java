package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PasswordHashing;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceConfirmPasswordRecoveryCommand extends AbstractVelocityForceCommand {
    public ForceConfirmPasswordRecoveryCommand(CaldrexVelocity plugin) {
        super(plugin, "forceConfirmPasswordRecovery");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(source, "forceConfirmPasswordRecoveryErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceConfirmPasswordRecoveryErrorUserNotExist");
        } else if (!user.hasRecoveryCode()) {
            this.messageHandler.sendMessage(source, "forceConfirmPasswordRecoveryErrorUserHasNotRecoveryCode");
        } else if (this.rejectWeakPassword(source, user, arguments[1])) {
            return;
        } else {
            PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
            String hashedPassword = PasswordHashing.hash(passwordHashingAlgorithm, arguments[1]);
            user.setHashedPassword(hashedPassword);
            user.setRecoveryCode(null);
            this.messageHandler.sendMessage(source, "forceConfirmPasswordRecoverySuccessConfirmedPasswordRecovery");
            this.messageHandler.sendMessage(user, "confirmPasswordRecoverySuccessConfirmedPasswordRecovery");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.RecoveryPassword(user, source)));
        }

    }
}
