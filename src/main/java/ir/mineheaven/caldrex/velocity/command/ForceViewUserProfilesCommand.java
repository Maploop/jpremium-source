package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import java.util.Collection;

/** Lists profiles sharing the address supplied to the administrative command. */
public class ForceViewUserProfilesCommand extends AbstractVelocityCommand {

    public ForceViewUserProfilesCommand(CaldrexVelocity plugin) {
        super(plugin, "forceViewUserProfiles", "caldrex.command.forceViewUserProfiles");
    }

    public void executeCommand(CommandSource sender, String[] arguments) {
        if (arguments.length < 1) {
            this.messageHandler.sendMessage(sender, "forceViewUserProfilesErrorUsage");
        } else {
            String address = arguments[0];

            this.messageHandler.sendMessage(sender, "forceViewUserProfilesLoadingProfiles");
            Collection<CaldrexUserImpl> profiles = this.database.getUsersByIp(address);

            if (profiles.isEmpty()) {
                this.messageHandler.sendMessage(sender, "forceViewUserProfilesErrorUsersNotExist");
            } else {
                this.messageHandler.sendMessage(sender, "forceViewUserProfilesSuccessHeader");
                int ordinal = 1;

                for (CaldrexUserImpl user : profiles) {
                    this.messageHandler.sendMessage(sender, user.getLastNickname(), "forceViewUserProfilesSuccessProfile", "%ordinal%", String.valueOf(ordinal++), "%unique_id%", user.getUniqueId().toString(), "%premium_id%", user.getPremiumId() != null ? user.getPremiumId().toString() : "-", "%email_address%", user.getEmailAddress() != null ? user.getEmailAddress() : "-", "%session_expires%", user.getSessionExpires() != null ? user.getSessionExpires().toString() : "-", "%last_server%", user.getLastServer() != null ? user.getLastServer() : "-", "%last_address%", user.getLastAddress() != null ? user.getLastAddress() : "-", "%last_seen%", user.getLastSeen() != null ? user.getLastSeen().toString() : "-", "%first_address%", user.getFirstAddress() != null ? user.getFirstAddress() : "-", "%first_seen%", user.getFirstSeen() != null ? user.getFirstSeen().toString() : "-");
                }

            }
        }
    }
}
