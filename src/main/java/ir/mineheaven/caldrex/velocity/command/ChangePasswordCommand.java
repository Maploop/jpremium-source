package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.common.PasswordPolicy;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

public class ChangePasswordCommand extends AbstractVelocityPlayerCommand {
    public ChangePasswordCommand(CaldrexVelocity plugin) {
        super(plugin, "changePassword");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "changePasswordErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "changePasswordErrorUserNotLogged");
        } else if (!user.hasHashedPassword()) {
            this.messageHandler.sendMessage(user, "changePasswordErrorUserHasNotPassword");
        } else {
            boolean confirmPassword = this.configuration.getBoolean("confirmPassword");
            if (arguments.length != (confirmPassword ? 3 : 2)) {
                this.messageHandler.sendMessage(user, "changePasswordErrorUsage");
            } else if (!PasswordPolicy.confirmationMatches(arguments, 1, confirmPassword)) {
                this.messageHandler.sendMessage(user, "changePasswordErrorDifferentNewPasswords");
            } else {
                String safePasswordPattern = this.configuration.getString("safePasswordPattern");
                PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
                String hashedPassword = PasswordHashing.hash(passwordHashingAlgorithm, arguments[1]);
                PasswordPolicy.Violation violation = PasswordPolicy.validate(arguments[1], safePasswordPattern, player.getUsername(), this.plugin.getBlockedPasswords());
                if (violation == PasswordPolicy.Violation.UNSAFE_PATTERN) {
                    this.messageHandler.sendMessage(user, "changePasswordErrorUnsafeNewPassword");
                } else if (violation == PasswordPolicy.Violation.CONTAINS_NICKNAME) {
                    this.messageHandler.sendMessage(user, "changePasswordErrorNewPasswordContainsNickname");
                } else if (violation == PasswordPolicy.Violation.BLOCKED) {
                    this.messageHandler.sendMessage(user, "changePasswordErrorPasswordTooWeak");
                } else if (this.rejectPassword(player, user, arguments[0], "changePasswordErrorWrongCurrentPassword")) {
                    return;
                } else {
                    user.setHashedPassword(hashedPassword);
                    this.messageHandler.sendMessage(user, "changePasswordSuccessPasswordChanged");
                    this.database.updateUser(user);
                    this.plugin.fireEventAsync((Object) (new UserEvent.ChangePassword(user, player)));
                }
            }
        }

    }
}
