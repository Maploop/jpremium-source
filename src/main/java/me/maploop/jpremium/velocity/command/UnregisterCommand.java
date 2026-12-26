package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.RegistrationService;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class UnregisterCommand extends AbstractVelocityPlayerCommand {
    public UnregisterCommand(CaldrexVelocity plugin) {
        super(plugin, "unregister");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "unregisterErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "unregisterErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "unregisterErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "unregisterErrorUserNotLogged");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(user, "unregisterErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "unregisterErrorWrongPassword")) {
            return;
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "unregisterErrorSecondFactorActivated");
        } else {
            this.runWithConfirmation(user, "unregisterConfirmation", () -> {
                RegistrationService.clearRegistration(user);
                this.messageHandler.disconnect(user, "unregisterSuccessUnregistered");
                this.database.updateUser(user);
                this.plugin.fireEventAsync((Object) (new UserEvent.Unregister(user, player)));
            });
        }

    }
}
