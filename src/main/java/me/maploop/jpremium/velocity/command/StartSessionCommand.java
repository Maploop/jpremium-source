package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.SessionService;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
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
