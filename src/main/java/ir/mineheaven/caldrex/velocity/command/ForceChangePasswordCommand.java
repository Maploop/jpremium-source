package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

/** Replaces the password of an existing registered profile. */
public class ForceChangePasswordCommand extends AbstractVelocityForceCommand {

    public ForceChangePasswordCommand(CaldrexVelocity plugin) {
        super(plugin, "forceChangePassword");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(sender, "forceChangePasswordErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceChangePasswordErrorUserNotExist");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(sender, "forceChangePasswordErrorUserNotRegistered");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(sender, "forceChangePasswordErrorUserHasNotPassword");
        } else if (this.rejectWeakPassword(sender, user, arguments[1])) {
            return;
        } else {
            PasswordHashing.HashAlgorithm hashAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
            String hashedPassword = PasswordHashing.hash(hashAlgorithm, arguments[1]);

            user.setHashedPassword(hashedPassword);
            this.messageHandler.sendMessage(sender, "forceChangePasswordSuccessPasswordChanged");
            this.messageHandler.sendMessage(user, "changePasswordSuccessPasswordChanged");
            this.database.updateUser(user);
            this.plugin.fireEventAsync(new UserEvent.ChangePassword(user, sender));
        }
    }
}
