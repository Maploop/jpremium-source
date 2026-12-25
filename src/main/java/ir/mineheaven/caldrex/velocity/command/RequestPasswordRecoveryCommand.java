package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

import java.util.Map;

public class RequestPasswordRecoveryCommand extends AbstractVelocityPlayerCommand {
    public RequestPasswordRecoveryCommand(CaldrexVelocity plugin) {
        super(plugin, "requestPasswordRecovery");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorUserNotRegistered");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorUserHasNotPassword");
        } else if (!user.hasEmailAddress()) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorUserHasNotEmailAddress");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorUsage");
        } else if (!user.getEmailAddress().equalsIgnoreCase(arguments[0])) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorWrongEmailAddress");
        } else if (user.hasRecoveryCode()) {
            this.messageHandler.sendMessage(user, "requestPasswordRecoveryErrorRecoveringDelay");
        } else {
            String recoveryCode = CaldrexUtils.generateRecoveryCode();
            user.setRecoveryCode(recoveryCode);
            this.messageHandler.sendMessage(user, "requestPasswordRecoverySuccessRequestedPasswordRecovery");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.RecoveryPassword(user, player)));
            String passwordRecoverySubject = this.configuration.getString("passwordRecoverySubject");
            String recoveryEmailTemplate = this.plugin.getRecoveryEmailTemplate();
            this.plugin.runAsync(() -> this.messageHandler.sendEmail(user, passwordRecoverySubject, recoveryEmailTemplate, Map.of("%code%", recoveryCode, "%nickname%", java.util.Objects.toString(user.getLastNickname(), ""), "%address%", java.util.Objects.toString(user.getLastAddress(), "unknown"))));
        }

    }
}
