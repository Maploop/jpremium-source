package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.SessionService;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;


public class DestroySessionCommand extends AbstractVelocityPlayerCommand {
    public DestroySessionCommand(CaldrexVelocity caldrexVelocity) {
        super(caldrexVelocity, "destroySession");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUserNotLogged");
        } else if (!user.hasSession()) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUserHasNotSession");
        } else if (arguments.length != 0) {
            this.messageHandler.sendMessage(user, "destroySessionErrorUsage");
        } else {
            SessionService.destroy(user);
            this.messageHandler.sendMessage(user, "destroySessionSuccessSessionDestroyed");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.DestroySession(user, player)));
        }

    }
}
