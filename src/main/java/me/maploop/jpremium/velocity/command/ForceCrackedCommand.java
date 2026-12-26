package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.SessionCache;
import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PlayerUUIDType;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

/** Clears the premium identity from a profile with an existing password. */
public class ForceCrackedCommand extends AbstractVelocityForceCommand {

    public ForceCrackedCommand(CaldrexVelocity plugin) {
        super(plugin, "forceCracked");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        PlayerUUIDType uuidType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");

        if (!uuidType.supportsAccountTypeChanges()) {
            this.messageHandler.sendMessage(sender, "forceCrackedErrorFeatureDisabled");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forceCrackedErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceCrackedErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(sender, "forceCrackedErrorUserBedrock");
        } else if (!user.isPremium()) {
            this.messageHandler.sendMessage(sender, "forceCrackedUserAlreadyCracked");
        } else if (!user.hasHashedPassword()) {
            this.deletePasswordlessUser(sender, user);
        } else {
            user.setPremiumId(null);
            this.messageHandler.sendMessage(sender, "forceCrackedSuccessCrackedTurnedOn");
            this.messageHandler.disconnect(user, "crackedSuccessCrackedTurnedOn");
            this.database.updateUser(user);
            this.plugin.fireEventAsync(new UserEvent.Cracked(user, sender));
        }
    }

    /** A premium account without a password cannot become cracked, so it is removed and the player registers again. */
    private void deletePasswordlessUser(CommandSource sender, CaldrexUserImpl user) {
        this.plugin.getLogger().warning("forceCracked deletes passwordless premium account " + user.getLastNickname()
                + " (old UUID " + user.getUniqueId() + ")");
        this.database.deleteUser(user);
        SessionCache.removeRecoveryCode(user.getUniqueId());
        SessionCache.removeConnectedProfile(user);
        this.messageHandler.disconnect(user, "forceCrackedDeletedKickedMessage");
        this.messageHandler.sendMessage(sender, "forceCrackedSuccessUserDeleted");
    }
}
