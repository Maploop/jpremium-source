package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PlayerUUIDType;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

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
