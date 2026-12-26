package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

/** Disconnects the player and deletes their stored profile. */
public class ForcePurgeUserProfileCommand extends AbstractVelocityForceCommand {

    public ForcePurgeUserProfileCommand(CaldrexVelocity plugin) {
        super(plugin, "forcePurgeUserProfile");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forcePurgeUserProfileErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forcePurgeUserProfileErrorUserNotExist");
        } else {
            this.messageHandler.disconnect(user, "forcePurgeUserProfileSuccessKickedMessage");
            this.messageHandler.sendMessage(sender, "forcePurgeUserProfileSuccessUserProfilePurged");
            this.database.deleteUser(user);
        }
    }
}
