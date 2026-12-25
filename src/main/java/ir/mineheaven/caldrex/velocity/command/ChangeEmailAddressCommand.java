package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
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
