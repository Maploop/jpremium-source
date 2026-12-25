package ir.mineheaven.caldrex.common;

import java.time.Instant;

/**
 * Registration state changes shared by the velocity and bungee commands.
 * Messages, events, hashing and configuration lookups stay in the platform commands.
 */
public final class RegistrationService {
    private RegistrationService() {
    }

    /** Resets every registration related field of the profile (unregister / forceUnregister). */
    public static void clearRegistration(CaldrexUserImpl user) {
        user.setLogged(false);
        user.setHashedPassword(null);
        user.setVerificationToken(null);
        user.setEmailAddress(null);
        user.setSessionExpires(null);
        user.setLastAddress(null);
        user.setLastSeen(null);
        user.setFirstAddress(null);
        user.setFirstSeen(null);
        user.setPendingSecondFactorSecret(null);
        user.setCaptchaCode(null);
    }

    /**
     * Logs an online player in right after the password was stored (register / forceRegister).
     *
     * @param overwriteFirst true = always set the first address/seen (forceRegister), false = only when missing (register)
     * @param sessionMinutes automaticSessionTime in minutes, 0 or less = no session
     */
    public static void markRegistered(CaldrexUserImpl user, String address, Instant now, int sessionMinutes, boolean overwriteFirst) {
        user.setLogged(true);
        user.setAuthenticationDeadline(0L);
        user.setLastAddress(address);
        user.setLastSeen(now);
        if (overwriteFirst || !user.hasFirstAddress()) {
            user.setFirstAddress(address);
        }

        if (overwriteFirst || !user.hasFirstSeen()) {
            user.setFirstSeen(now);
        }

        if (sessionMinutes > 0) {
            user.setSessionExpires(now.plusSeconds((long) sessionMinutes * 60L));
        }
    }
}
