package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import java.util.Map;

/** Starts password recovery and schedules the recovery email for the selected profile. */
public class ForceRequestPasswordRecoveryCommand extends AbstractVelocityForceCommand {

    public ForceRequestPasswordRecoveryCommand(CaldrexVelocity plugin) {
        super(plugin, "forceRequestPasswordRecovery");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoveryErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoveryErrorUserNotExist");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoveryErrorUserNotRegistered");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoveryErrorUserHasNotPassword");
        } else if (!user.hasEmailAddress()) {
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoveryErrorUserHasNotEmailAddress");
        } else {
            String recoveryCode = CaldrexUtils.generateRecoveryCode();

            user.setRecoveryCode(recoveryCode);
            this.messageHandler.sendMessage(sender, "forceRequestPasswordRecoverySuccessRequestedPasswordRecovery");
            this.messageHandler.sendMessage(user, "requestPasswordRecoverySuccessRequestedPasswordRecovery");
            this.database.updateUser(user);
            this.plugin.fireEventAsync(new UserEvent.RecoveryPassword(user, sender));
            String subject = this.configuration.getString("passwordRecoverySubject");
            String emailTemplate = this.plugin.getRecoveryEmailTemplate();

            this.plugin.runAsync(() -> {
                this.messageHandler.sendEmail(user, subject, emailTemplate, Map.of("%code%", recoveryCode, "%nickname%", java.util.Objects.toString(user.getLastNickname(), ""), "%address%", java.util.Objects.toString(user.getLastAddress(), "unknown")));
            });
        }
    }
}
