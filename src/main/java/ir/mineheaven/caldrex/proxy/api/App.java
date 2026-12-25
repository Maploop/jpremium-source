package ir.mineheaven.caldrex.proxy.api;

import ir.mineheaven.caldrex.proxy.api.user.User;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Public proxy interface for accessing profiles and invoking Caldrex operations. */
public interface App {
    static App getApp() {
        return CaldrexApi.getApp();
    }

    Set<? extends User> getUserProfiles();

    Optional<? extends User> getUserProfileByUniqueId(UUID uniqueId);

    Optional<? extends User> getUserProfileByPremiumId(UUID premiumId);

    Optional<? extends User> getUserProfileByNickname(String nickname);

    Optional<? extends User> fetchUserProfileByUniqueId(UUID uniqueId);

    Optional<? extends User> fetchUserProfileByPremiumId(UUID premiumId);

    Optional<? extends User> fetchUserProfileByNickname(String nickname);

    void forceLogin(User user);

    void forceRegister(User user, String password);

    void forceUnregister(User user);

    void forceChangePassword(User user, String password);

    void forceCreatePassword(User user, String password);

    void forcePremium(User user);

    void forceCracked(User user);

    void forceStartSession(User user);

    void forceDestroySession(User user);

    void forceChangeEmailAddress(User user, String emailAddress);

    void forcePurgeUserProfile(User user);

    /**
     * @deprecated
     */
    @Deprecated
    void forceRecoveryPassword(User user);

    boolean validatePassword(User user, String password);

    boolean validateSecondFactorCode(User user, int code);
}
