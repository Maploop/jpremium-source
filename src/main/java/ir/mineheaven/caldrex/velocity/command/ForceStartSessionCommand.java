package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.SessionService;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;


public class ForceStartSessionCommand extends AbstractVelocityForceCommand {
    public ForceStartSessionCommand(CaldrexVelocity caldrexVelocity) {
        super(caldrexVelocity, "forceStartSession");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserNotLogged");
        } else if (user.hasSession()) {
            this.messageHandler.sendMessage(source, "forceStartSessionErrorUserAlreadyHasSession");
        } else {
            SessionService.startManual(user, this.configuration.getInt("manuallySessionTime"));
            this.messageHandler.sendMessage(source, "forceStartSessionSuccessSessionStarted");
            this.messageHandler.sendMessage(user, "startSessionSuccessSessionStarted");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.StartSession(user, source)));
        }

    }
}
