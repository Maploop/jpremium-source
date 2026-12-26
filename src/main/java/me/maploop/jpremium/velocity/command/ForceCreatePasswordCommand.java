package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PasswordHashing;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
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
