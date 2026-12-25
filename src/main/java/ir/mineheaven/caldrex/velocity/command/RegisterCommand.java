package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.common.RegistrationService;
import ir.mineheaven.caldrex.common.PasswordPolicy;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

import java.time.Instant;
import java.util.Collection;

public class RegisterCommand extends AbstractVelocityPlayerCommand {
    public RegisterCommand(CaldrexVelocity plugin) {
        super(plugin, "register");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "registerErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "registerErrorUserPremium");
        } else if (user.isRegistered()) {
            this.messageHandler.sendMessage(user, "registerErrorUserAlreadyRegistered");
        } else {
            boolean confirmPassword = this.configuration.getBoolean("confirmPassword");
            boolean verifyCaptcha = this.configuration.getBoolean("verifyCaptchaCode");
            int expectedArgs = (confirmPassword ? 2 : 1) + (verifyCaptcha ? 1 : 0);
            if (arguments.length != expectedArgs) {
                this.messageHandler.sendMessage(user, "registerErrorUsage");
            } else {
                int maximumUserProfilesPerAddress = this.configuration.getInt("maximumUserProfilesPerAddress");
                if (maximumUserProfilesPerAddress > 0) {
                    String remoteAddress = player.getRemoteAddress().getAddress().getHostAddress();
                    Collection<CaldrexUserImpl> items = this.database.getUsersByIp(remoteAddress);
                    if ((long) items.size() >= (long) maximumUserProfilesPerAddress) {
                        this.messageHandler.sendMessage(user, "registerErrorUserHasTooManyAccounts");
                        return;
                    }
                }

                String password = arguments[0];
                if (confirmPassword && !PasswordPolicy.confirmationMatches(arguments, 0, true)) {
                    this.messageHandler.sendMessage(user, "registerErrorDifferentPasswords");
                } else {
                    String safePasswordPattern = this.configuration.getString("safePasswordPattern");
                    PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
                    PasswordPolicy.Violation violation = PasswordPolicy.validate(password, safePasswordPattern, player.getUsername(), this.plugin.getBlockedPasswords());
                    if (violation == PasswordPolicy.Violation.UNSAFE_PATTERN) {
                        this.messageHandler.sendMessage(user, "registerErrorUnsafePassword");
                    } else if (violation == PasswordPolicy.Violation.CONTAINS_NICKNAME) {
                        this.messageHandler.sendMessage(user, "registerErrorPasswordContainsNickname");
                    } else if (violation == PasswordPolicy.Violation.BLOCKED) {
                        this.messageHandler.sendMessage(user, "registerErrorPasswordTooWeak");
                    } else if (verifyCaptcha) {
                        String captcha = arguments[arguments.length - 1];
                        String captchaCode = user.getCaptchaCode();
                        if (captchaCode != null && !captchaCode.isEmpty() && !captchaCode.equals(captcha)) {
                            this.messageHandler.sendMessage(user, "registerErrorWrongCaptchaCode");
                        } else {
                            this.doRegister(player, user, password, passwordHashingAlgorithm);
                        }
                    } else {
                        this.doRegister(player, user, password, passwordHashingAlgorithm);
                    }
                }
            }
        }

    }

    private void doRegister(Player player, CaldrexUserImpl user, String password, PasswordHashing.HashAlgorithm algo) {
        long authenticationDeadline = user.getAuthenticationDeadline();
        int maximumAuthorisationTime = this.configuration.getInt("maximumAuthorisationTime");
        if (maximumAuthorisationTime > 0 && authenticationDeadline > 0L && authenticationDeadline - System.currentTimeMillis() <= 0L) {
            this.messageHandler.sendMessage(user, "registerErrorTimeElapsed");
            this.plugin.fireEventAsync((Object) (new UserEvent.FailedLogin(user, player, UserEvent.FailedLogin.Reason.TIMEOUT)));
        } else {
            int automaticSessionTime = this.configuration.getInt("automaticSessionTime");
            String hashedPassword = PasswordHashing.hash(algo, password);
            user.setHashedPassword(hashedPassword);
            Instant now = Instant.now();
            String remoteAddress = player.getRemoteAddress().getAddress().getHostAddress();
            RegistrationService.markRegistered(user, remoteAddress, now, automaticSessionTime, false);

            this.messageHandler.clearActionBar(user);
            this.messageHandler.removeBossBar(user);
            this.messageHandler.sendTitle(user, "registerSuccessRegistered");
            this.redirectHandler.sendBackendData(user, player);
            this.redirectHandler.redirectToMainServer(user);
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.Register(user, player)));
            if (user.hasSession()) {
                this.plugin.fireEventAsync((Object) (new UserEvent.StartSession(user, player)));
            }

        }
    }
}
