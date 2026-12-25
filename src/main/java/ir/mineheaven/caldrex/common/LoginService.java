package ir.mineheaven.caldrex.common;

import java.time.Instant;

/** Platform-neutral part of /login, shared by the velocity and bungee commands. */
public final class LoginService {
    public enum Result { OK, WRONG_PASSWORD, WRONG_TOTP }

    @FunctionalInterface
    public interface TotpAuthorizer {
        boolean authorize(String secret, int code);
    }

    private LoginService() {
    }

    /** Message key to send when /login cannot run for this user, or null when it can. */
    public static String precondition(CaldrexUserImpl user, int argumentCount) {
        if (user.isBedrock()) {
            return "loginErrorUserBedrock";
        }
        if (user.isPremium()) {
            return "loginErrorUserPremium";
        }
        if (!user.isRegistered()) {
            return "loginErrorUserNotRegistered";
        }
        if (user.isLogged()) {
            return "loginErrorUserAlreadyLogged";
        }
        if (argumentCount != (user.hasVerificationToken() ? 2 : 1)) {
            return user.hasVerificationToken() ? "loginErrorSecurityUsage" : "loginErrorUsage";
        }
        return null;
    }

    /** Judges the password and, when the user has 2FA, the TOTP code. Attempt counting stays with the caller. */
    public static Result verify(CaldrexUserImpl user, String[] arguments, String hashedPassword, TotpAuthorizer authorizer) {
        if (!PasswordHashing.check(arguments[0], hashedPassword)) {
            return Result.WRONG_PASSWORD;
        }
        if (user.hasVerificationToken()) {
            int code;
            try {
                code = Integer.parseInt(arguments[1]);
            } catch (NumberFormatException exception) {
                return Result.WRONG_TOTP;
            }
            if (!authorizer.authorize(user.getVerificationToken(), code)) {
                return Result.WRONG_TOTP;
            }
        }
        return Result.OK;
    }

    /** Marks the user logged in and updates addresses, timestamps, session and (optionally) the password hash. */
    public static void applySuccess(CaldrexUserImpl user, String address, Instant now, int sessionMinutes,
                                    boolean rehash, PasswordHashing.HashAlgorithm algorithm,
                                    String hashedPassword, String password) {
        user.setLogged(true);
        user.setAuthenticationDeadline(0L);
        user.setLastAddress(address);
        user.setLastSeen(now);
        if (rehash && PasswordHashing.usesDifferentAlgorithm(algorithm, hashedPassword)) {
            user.setHashedPassword(PasswordHashing.hash(algorithm, password));
        }
        if (!user.hasFirstAddress()) {
            user.setFirstAddress(address);
        }
        if (!user.hasFirstSeen()) {
            user.setFirstSeen(now);
        }
        if (sessionMinutes > 0) {
            user.setSessionExpires(now.plusSeconds((long) sessionMinutes * 60L));
        }
    }
}
