package ir.mineheaven.caldrex.velocity;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.velocity.command.*;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PasswordHashing;
import ir.mineheaven.caldrex.proxy.api.App;
import ir.mineheaven.caldrex.proxy.api.user.User;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Publishes the proxy's cached profiles, database lookups, and profile commands through the public API. */
final class VelocityApp implements App {
    private final CaldrexVelocity plugin;
    private final ForceLoginCommand forceLogin;
    private final ForceRegisterCommand forceRegister;
    private final ForceUnregisterCommand forceUnregister;
    private final ForceChangePasswordCommand forceChangePassword;
    private final ForceCreatePasswordCommand forceCreatePassword;
    private final ForcePremiumCommand forcePremium;
    private final ForceCrackedCommand forceCracked;
    private final ForceStartSessionCommand forceStartSession;
    private final ForceDestroySessionCommand forceDestroySession;
    private final ForceChangeEmailAddressCommand forceChangeEmailAddress;
    private final ForcePurgeUserProfileCommand forcePurgeUserProfile;

    VelocityApp(CaldrexVelocity plugin) {
        this.plugin = plugin;
        this.forceLogin = new ForceLoginCommand(plugin);
        this.forceRegister = new ForceRegisterCommand(plugin);
        this.forceUnregister = new ForceUnregisterCommand(plugin);
        this.forceChangePassword = new ForceChangePasswordCommand(plugin);
        this.forceCreatePassword = new ForceCreatePasswordCommand(plugin);
        this.forcePremium = new ForcePremiumCommand(plugin);
        this.forceCracked = new ForceCrackedCommand(plugin);
        this.forceStartSession = new ForceStartSessionCommand(plugin);
        this.forceDestroySession = new ForceDestroySessionCommand(plugin);
        this.forceChangeEmailAddress = new ForceChangeEmailAddressCommand(plugin);
        this.forcePurgeUserProfile = new ForcePurgeUserProfileCommand(plugin);
    }

    @Override
    public Set<? extends User> getUserProfiles() {
        return Set.copyOf(SessionCache.getConnectedProfiles());
    }

    @Override
    public Optional<? extends User> getUserProfileByUniqueId(UUID uniqueId) {
        return SessionCache.fromUUID(Objects.requireNonNull(uniqueId, "uniqueId"));
    }

    @Override
    public Optional<? extends User> getUserProfileByPremiumId(UUID premiumId) {
        Objects.requireNonNull(premiumId, "premiumId");
        return SessionCache.getConnectedProfiles().stream().filter(user -> premiumId.equals(user.getPremiumId())).findFirst();
    }

    @Override
    public Optional<? extends User> getUserProfileByNickname(String nickname) {
        return SessionCache.fromUsername(Objects.requireNonNull(nickname, "nickname"));
    }

    @Override
    public Optional<? extends User> fetchUserProfileByUniqueId(UUID uniqueId) {
        return plugin.getDatabase().fetchUserProfileByUniqueId(Objects.requireNonNull(uniqueId, "uniqueId"));
    }

    @Override
    public Optional<? extends User> fetchUserProfileByPremiumId(UUID premiumId) {
        return plugin.getDatabase().fetchUserProfileByPremiumId(Objects.requireNonNull(premiumId, "premiumId"));
    }

    @Override
    public Optional<? extends User> fetchUserProfileByNickname(String nickname) {
        return plugin.getDatabase().fetchUserProfileByNickname(Objects.requireNonNull(nickname, "nickname"));
    }

    @Override
    public void forceLogin(User user) {
        this.forceLogin.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceRegister(User user, String password) {
        this.forceRegister.executeForProfile((CaldrexUserImpl) user, password);
    }

    @Override
    public void forceUnregister(User user) {
        this.forceUnregister.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceChangePassword(User user, String password) {
        this.forceChangePassword.executeForProfile((CaldrexUserImpl) user, password);
    }

    @Override
    public void forceCreatePassword(User user, String password) {
        this.forceCreatePassword.executeForProfile((CaldrexUserImpl) user, password);
    }

    @Override
    public void forcePremium(User user) {
        this.forcePremium.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceCracked(User user) {
        this.forceCracked.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceStartSession(User user) {
        this.forceStartSession.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceDestroySession(User user) {
        this.forceDestroySession.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    public void forceChangeEmailAddress(User user, String emailAddress) {
        this.forceChangeEmailAddress.executeForProfile((CaldrexUserImpl) user, emailAddress);
    }

    @Override
    public void forcePurgeUserProfile(User user) {
        this.forcePurgeUserProfile.executeForProfile((CaldrexUserImpl) user);
    }

    @Override
    @Deprecated
    public void forceRecoveryPassword(User user) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean validatePassword(User user, String password) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(password, "password");
        if (!user.hasHashedPassword()) {
            throw new IllegalStateException("This user does not have a password!");
        }
        return PasswordHashing.check(password, user.getHashedPassword());
    }

    @Override
    public boolean validateSecondFactorCode(User user, int code) {
        Objects.requireNonNull(user, "user");
        if (!user.hasVerificationToken()) {
            throw new IllegalStateException("This user does not have a second factor secret!");
        }
        return plugin.getGoogleAuthenticator().authorize(user.getVerificationToken(), code);
    }
}
