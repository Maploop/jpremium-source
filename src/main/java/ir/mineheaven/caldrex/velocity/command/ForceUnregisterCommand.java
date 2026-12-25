package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.RegistrationService;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceUnregisterCommand extends AbstractVelocityForceCommand {
    public ForceUnregisterCommand(CaldrexVelocity plugin) {
        super(plugin, "forceUnregister");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(source, "forceUnregisterErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceUnregisterErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceUnregisterErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceUnregisterErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceUnregisterErrorUserNotRegistered");
        } else {
            RegistrationService.clearRegistration(user);
            this.messageHandler.sendMessage(source, "forceUnregisterSuccessUnregistered");
            this.messageHandler.disconnect(user, "unregisterSuccessUnregistered");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.Unregister(user, source)));
        }

    }
}
