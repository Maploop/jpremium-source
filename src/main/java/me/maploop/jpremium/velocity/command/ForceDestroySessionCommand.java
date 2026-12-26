package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.SessionService;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;


public class ForceDestroySessionCommand extends AbstractVelocityForceCommand {
    public ForceDestroySessionCommand(CaldrexVelocity caldrexVelocity) {
        super(caldrexVelocity, "forceDestroySession");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUserNotRegistered");
        } else if (!user.hasSession()) {
            this.messageHandler.sendMessage(source, "forceDestroySessionErrorUserHasNotSession");
        } else {
            SessionService.destroy(user);
            this.messageHandler.sendMessage(source, "forceDestroySessionSuccessSessionDestroyed");
            this.messageHandler.sendMessage(user, "destroySessionSuccessSessionDestroyed");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.DestroySession(user, source)));
        }

    }
}
