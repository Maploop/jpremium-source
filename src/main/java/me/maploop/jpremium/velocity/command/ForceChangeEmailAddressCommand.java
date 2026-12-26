package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.CaldrexUtils;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceChangeEmailAddressCommand extends AbstractVelocityForceCommand {
    public ForceChangeEmailAddressCommand(CaldrexVelocity plugin) {
        super(plugin, "forceChangeEmailAddress");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(source, "forceChangeEmailAddressErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceChangeEmailAddressErrorUserNotExist");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceChangeEmailAddressErrorUserNotRegistered");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(source, "forceChangeEmailAddressErrorUserHasNotPassword");
        } else {
            String emailAddress = arguments[1].toLowerCase();
            if (!CaldrexUtils.EMAIL_PATTERN.matcher(emailAddress).matches()) {
                this.messageHandler.sendMessage(source, "forceChangeEmailAddressErrorWrongEmailAddress");
            } else {
                user.setEmailAddress(emailAddress);
                this.messageHandler.sendMessage(source, "forceChangeEmailAddressSuccessEmailAddressChanged");
                this.messageHandler.sendMessage(user, "changeEmailAddressSuccessEmailAddressChanged");
                this.database.updateUser(user);
                this.plugin.fireEventAsync((Object) (new UserEvent.ChangeEmailAddress(user, source)));
            }
        }

    }
}
