package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.LoginService;
import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

import java.time.Instant;

public class LoginCommand extends AbstractVelocityPlayerCommand {
    public LoginCommand(CaldrexVelocity plugin) {
        super(plugin, "login");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        String problem = LoginService.precondition(user, arguments.length);
        if (problem != null) {
            this.messageHandler.sendMessage(user, problem);
            return;
        }

        String password = arguments[0];
        String hashedPassword = user.getHashedPassword();
        int sessionMinutes = this.configuration.getInt("automaticSessionTime");
        int maxTries = this.configuration.getInt("maximumLoginTriesBeforeDisconnection");
        boolean rehash = this.configuration.getBoolean("rehashPasswordWhenUsingDifferentAlgorithm");
        PasswordHashing.HashAlgorithm algorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
        String address = player.getRemoteAddress().getAddress().getHostAddress();
        Boolean credentialsValid = null;
        if (maxTries > 0 && !SessionCache.tryReserveAddressAttempt(address, maxTries)) {
            this.messageHandler.disconnect(user, "loginErrorAddressBanned");
            return;
        }

        try {
            credentialsValid = this.verifyCredentials(player, user, arguments, hashedPassword);
        } finally {
            if (maxTries > 0) {
                if (credentialsValid != null && !credentialsValid) {
                    SessionCache.commitAddressAttempt(address);
                } else {
                    SessionCache.releaseAddressAttempt(address);
                }
            }
        }

        if (!credentialsValid) {
            return;
        }

        Instant now = Instant.now();
        LoginService.applySuccess(user, address, now, sessionMinutes, rehash, algorithm, hashedPassword, password);
        this.messageHandler.clearActionBar(user);
        this.messageHandler.removeBossBar(user);
        this.messageHandler.sendTitle(user, "loginSuccessLogged");
        if (!user.hasEmailAddress()) {
            this.messageHandler.sendMessage(user, "loginReminderEmail");
        }

        if (!user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "loginReminderSecondFactor");
        }

        this.redirectHandler.sendBackendData(user, player);
        this.redirectHandler.redirectToMainServer(user);
        this.database.updateUser(user);
        this.plugin.fireEventAsync((Object) (new UserEvent.Login(user, player)));
        if (user.hasSession()) {
            this.plugin.fireEventAsync((Object) (new UserEvent.StartSession(user, player)));
        }
    }

    /** Judges the password (and the TOTP code); the attempt counter is handled by the caller, atomically. */
    private boolean verifyCredentials(Player player, CaldrexUserImpl user, String[] arguments, String hashedPassword) {
        LoginService.Result result = LoginService.verify(user, arguments, hashedPassword,
                (secret, code) -> this.plugin.getGoogleAuthenticator().authorize(secret, code));
        if (result == LoginService.Result.OK) {
            return true;
        }

        UserEvent.FailedLogin.Reason reason = result == LoginService.Result.WRONG_PASSWORD
                ? UserEvent.FailedLogin.Reason.WRONG_PASSWORD : UserEvent.FailedLogin.Reason.WRONG_TOTP;
        this.plugin.fireEventAsync((Object) (new UserEvent.FailedLogin(user, player, reason)));
        this.messageHandler.sendMessage(user, result == LoginService.Result.WRONG_PASSWORD ? "loginErrorWrongPassword" : "loginErrorWrongCode");
        return false;
    }
}
