package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.SessionService;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;


public class StartSessionCommand extends AbstractVelocityPlayerCommand {
    public StartSessionCommand(CaldrexVelocity caldrexVelocity) {
        super(caldrexVelocity, "startSession");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "startSessionErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "startSessionErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "startSessionErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "startSessionErrorUserNotLogged");
        } else if (user.hasSession()) {
            this.messageHandler.sendMessage(user, "startSessionErrorUserHasAlreadySession");
        } else if (arguments.length != 0) {
            this.messageHandler.sendMessage(user, "startSessionErrorUsage");
        } else {
            SessionService.startManual(user, this.configuration.getInt("manuallySessionTime"));
            this.messageHandler.sendMessage(user, "startSessionSuccessSessionStarted");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.StartSession(user, player)));
        }

    }
}
