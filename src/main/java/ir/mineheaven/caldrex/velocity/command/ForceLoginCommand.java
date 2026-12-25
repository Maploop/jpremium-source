package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import java.time.Instant;

/** Starts a logged-in session for an eligible connected player. */
public class ForceLoginCommand extends AbstractVelocityForceCommand {

    public ForceLoginCommand(CaldrexVelocity plugin) {
        super(plugin, "forceLogin");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forceLoginErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceLoginErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(sender, "forceLoginErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(sender, "forceLoginErrorUserPremium");
        } else {
            Player player = this.plugin.findPlayer(user);

            if (player == null) {
                this.messageHandler.sendMessage(sender, "forceLoginErrorUserNotOnline");
            } else if (!user.isRegistered()) {
                this.messageHandler.sendMessage(sender, "forceLoginErrorUserNotRegistered");
            } else if (user.isLogged()) {
                this.messageHandler.sendMessage(sender, "forceLoginErrorUserAlreadyLogged");
            } else {
                int sessionMinutes = this.configuration.getInt("automaticSessionTime");
                Instant now = Instant.now();
                Instant sessionExpiry = now.plusSeconds((long) sessionMinutes * 60L);
                String address = player.getRemoteAddress().getAddress().getHostAddress();

                user.setLogged(true);
                user.setAuthenticationDeadline(0L);
                user.setLastAddress(address);
                user.setLastSeen(now);
                if (!user.hasFirstAddress()) {
                    user.setFirstAddress(address);
                }

                if (!user.hasFirstSeen()) {
                    user.setFirstSeen(now);
                }

                if (sessionMinutes > 0) {
                    user.setSessionExpires(sessionExpiry);
                }

                this.messageHandler.clearActionBar(user);
                this.messageHandler.removeBossBar(user);
                this.messageHandler.sendTitle(user, "loginSuccessLogged");
                this.messageHandler.sendMessage(sender, "forceLoginSuccessLogged");
                if (!user.hasEmailAddress()) {
                    this.messageHandler.sendMessage(user, "loginReminderEmail");
                }

                if (!user.hasVerificationToken()) {
                    this.messageHandler.sendMessage(user, "loginReminderSecondFactor");
                }

                this.redirectHandler.sendBackendData(user, player);
                this.redirectHandler.redirectToMainServer(user);
                this.database.updateUser(user);
                this.plugin.fireEventAsync(new UserEvent.Login(user, sender));
                if (user.hasSession()) {
                    this.plugin.fireEventAsync(new UserEvent.StartSession(user, player));
                }

            }
        }
    }
}
