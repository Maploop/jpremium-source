package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.common.PlayerUUIDType;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

import java.util.UUID;

public class CrackedCommand extends AbstractVelocityPlayerCommand {
    public CrackedCommand(CaldrexVelocity plugin) {
        super(plugin, "cracked");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        PlayerUUIDType uniqueIdsType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");
        if (!uniqueIdsType.supportsAccountTypeChanges()) {
            this.messageHandler.sendMessage(user, "crackedErrorFeatureDisabled");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "crackedErrorUserBedrock");
        } else if (!user.isPremium()) {
            this.messageHandler.sendMessage(user, "crackedErrorUserNotPremium");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(user, "crackedErrorUserHasNotPassword");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(user, "crackedErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "crackedErrorWrongPassword")) {
            return;
        } else {
            this.runWithConfirmation(user, "crackedConfirmation", () -> {
                user.setPremiumId(null);
                this.messageHandler.disconnect(user, "crackedSuccessCrackedTurnedOn");
                this.database.updateUser(user);
                this.plugin.fireEventAsync((Object) (new UserEvent.Cracked(user, player)));
            });
        }

    }
}
