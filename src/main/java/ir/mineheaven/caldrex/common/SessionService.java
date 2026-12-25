package ir.mineheaven.caldrex.common;

import java.time.Instant;

/** Session state changes shared by the velocity and bungee commands. */
public final class SessionService {
    private SessionService() {
    }

    /** Starts a manual session that expires after the given number of minutes. */
    public static void startManual(CaldrexUserImpl user, int manualSessionMinutes) {
        user.setSessionExpires(Instant.now().plusSeconds((long) manualSessionMinutes * 60L));
    }

    /** Ends the session of the user. */
    public static void destroy(CaldrexUserImpl user) {
        user.setSessionExpires(null);
    }
}
