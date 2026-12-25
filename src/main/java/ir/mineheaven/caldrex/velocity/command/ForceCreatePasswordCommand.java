package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceCreatePasswordCommand extends AbstractVelocityForceCommand {
    public ForceCreatePasswordCommand(CaldrexVelocity plugin) {
        super(plugin, "forceCreatePassword");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(source, "forceCreatePasswordErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceCreatePasswordErrorUserNotExist");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceCreatePasswordErrorUserNotRegistered");
        } else if (user.hasHashedPassword()) {
            this.messageHandler.sendMessage(source, "forceCreatePasswordErrorUserAlreadyHasPassword");
        } else if (this.rejectWeakPassword(source, user, arguments[1])) {
            return;
        } else {
            PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
            String hashedPassword = PasswordHashing.hash(passwordHashingAlgorithm, arguments[1]);
            user.setHashedPassword(hashedPassword);
            this.messageHandler.sendMessage(source, "forceCreatePasswordSuccessPasswordCreated");
            this.messageHandler.sendMessage(user, "createPasswordSuccessPasswordCreated");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.CreatePassword(user, source)));
        }

    }
}
