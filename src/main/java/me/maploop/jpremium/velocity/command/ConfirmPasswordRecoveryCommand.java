package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PasswordHashing;
import me.maploop.jpremium.common.PasswordPolicy;
import me.maploop.jpremium.common.SessionCache;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class ConfirmPasswordRecoveryCommand extends AbstractVelocityPlayerCommand {
    public ConfirmPasswordRecoveryCommand(CaldrexVelocity plugin) {
        super(plugin, "confirmPasswordRecovery");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorUserNotRegistered");
        } else if (!user.hasRecoveryCode()) {
            this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorUserHasNotRecoveryCode");
        } else {
            boolean confirmPassword = this.configuration.getBoolean("confirmPassword");
            if (arguments.length != (confirmPassword ? 3 : 2)) {
                this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorUsage");
            } else if (!PasswordPolicy.confirmationMatches(arguments, 1, confirmPassword)) {
                this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorDifferentNewPasswords");
            } else {
                String safePasswordPattern = this.configuration.getString("safePasswordPattern");
                PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
                String hashedPassword = PasswordHashing.hash(passwordHashingAlgorithm, arguments[1]);
                PasswordPolicy.Violation violation = PasswordPolicy.validate(arguments[1], safePasswordPattern, player.getUsername(), this.plugin.getBlockedPasswords());
                if (violation == PasswordPolicy.Violation.UNSAFE_PATTERN) {
                    this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorUnsafeNewPassword");
                } else if (violation == PasswordPolicy.Violation.CONTAINS_NICKNAME) {
                    this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorNewPasswordContainsNickname");
                } else if (violation == PasswordPolicy.Violation.BLOCKED) {
                    this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorPasswordTooWeak");
                } else if (!SessionCache.consumeRecoveryCode(user.getUniqueId(), arguments[0])) {
                    this.messageHandler.sendMessage(user, "confirmPasswordRecoveryErrorWrongRecoveryCode");
                } else {
                    user.setHashedPassword(hashedPassword);
                    this.messageHandler.sendMessage(user, "confirmPasswordRecoverySuccessConfirmedPasswordRecovery");
                    this.database.updateUser(user);
                    this.plugin.fireEventAsync((Object) (new UserEvent.RecoveryPassword(user, player)));
                }
            }
        }

    }
}
