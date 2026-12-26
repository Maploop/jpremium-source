package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.CaldrexUtils;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class ChangeEmailAddressCommand extends AbstractVelocityPlayerCommand {
    public ChangeEmailAddressCommand(CaldrexVelocity plugin) {
        super(plugin, "changeEmailAddress");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "changeEmailAddressErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "changeEmailAddressErrorUserNotLogged");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(user, "changeEmailAddressErrorUserHasNotPassword");
        } else if (arguments.length != 2) {
            this.messageHandler.sendMessage(user, "changeEmailAddressErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "changeEmailAddressErrorWrongPassword")) {
            return;
        } else if (!CaldrexUtils.EMAIL_PATTERN.matcher(arguments[1]).matches()) {
            this.messageHandler.sendMessage(user, "changeEmailAddressErrorWrongEmailAddress");
        } else {
            user.setEmailAddress(arguments[1]);
            this.messageHandler.sendMessage(user, "changeEmailAddressSuccessEmailAddressChanged");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.ChangeEmailAddress(user, player)));
        }

    }
}
