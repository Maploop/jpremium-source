package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.common.RegistrationService;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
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
