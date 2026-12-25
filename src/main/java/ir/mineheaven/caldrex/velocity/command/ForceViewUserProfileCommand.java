package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** Renders a stored profile for the administrative profile command. */
public class ForceViewUserProfileCommand extends AbstractVelocityForceCommand {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    public ForceViewUserProfileCommand(CaldrexVelocity plugin) {
        super(plugin, "forceViewUserProfile");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forceViewUserProfileErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceViewUserProfileErrorUserNotExist");
        } else {
            this.messageHandler.sendMessage(sender, user, "forceViewUserProfileSuccessProfile", "%unique_id%", this.formatValue(user.getUniqueId()), "%premium_id%", this.formatValue(user.getPremiumId()), "%nickname%", this.formatValue(user.getLastNickname()), "%hashed_password%", this.formatValue(user.getHashedPassword()), "%email_address%", this.formatValue(user.getEmailAddress()), "%session_expires%", this.formatValue(user.getSessionExpires()), "%last_server%", this.formatValue(user.getLastServer()), "%last_address%", this.formatValue(user.getLastAddress()), "%last_seen%", this.formatValue(user.getLastSeen()), "%first_address%", this.formatValue(user.getFirstAddress()), "%first_seen%", this.formatValue(user.getFirstSeen()));
        }
    }

    private String formatValue(Instant instant) {
        return instant != null ? ForceViewUserProfileCommand.DATE_FORMAT.format(instant) : LegacyComponentSerializer.legacyAmpersand().serialize(this.messageHandler.buildComponent("forceViewUserProfileSuccessNoData", ""));
    }

    private String formatValue(Object value) {
        return value != null ? value.toString() : LegacyComponentSerializer.legacyAmpersand().serialize(this.messageHandler.buildComponent("forceViewUserProfileSuccessNoData", ""));
    }
}
