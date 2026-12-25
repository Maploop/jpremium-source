package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.common.PasswordPolicy;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

/** Creates a password for a logged-in profile that does not have one. */
public class CreatePasswordCommand extends AbstractVelocityPlayerCommand {

    public CreatePasswordCommand(CaldrexVelocity plugin) {
        super(plugin, "createPassword");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "createPasswordErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "createPasswordErrorUserNotLogged");
        } else if (user.hasHashedPassword()) {
            this.messageHandler.sendMessage(user, "createPasswordErrorUserAlreadyHasPassword");
        } else {
            boolean confirmPassword = this.configuration.getBoolean("confirmPassword");

            if (arguments.length != (confirmPassword ? 2 : 1)) {
                this.messageHandler.sendMessage(user, "createPasswordErrorUsage");
            } else {
                String passwordPattern = this.configuration.getString("safePasswordPattern");
                PasswordHashing.HashAlgorithm hashAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
                String hashedPassword = PasswordHashing.hash(hashAlgorithm, arguments[0]);

                PasswordPolicy.Violation violation = PasswordPolicy.validate(arguments[0], passwordPattern, player.getUsername(), this.plugin.getBlockedPasswords());

                if (!PasswordPolicy.confirmationMatches(arguments, 0, confirmPassword)) {
                    this.messageHandler.sendMessage(user, "createPasswordErrorDifferentPasswords");
                } else if (violation == PasswordPolicy.Violation.UNSAFE_PATTERN) {
                    this.messageHandler.sendMessage(user, "createPasswordErrorUnsafePassword");
                } else if (violation == PasswordPolicy.Violation.CONTAINS_NICKNAME) {
                    this.messageHandler.sendMessage(user, "createPasswordErrorPasswordContainsNickname");
                } else if (violation == PasswordPolicy.Violation.BLOCKED) {
                    this.messageHandler.sendMessage(user, "createPasswordErrorPasswordTooWeak");
                } else {
                    user.setHashedPassword(hashedPassword);
                    this.messageHandler.sendMessage(user, "createPasswordSuccessPasswordCreated");
                    this.database.updateUser(user);
                    this.plugin.fireEventAsync(new UserEvent.CreatePassword(user, player));
                }
            }
        }
    }
}
