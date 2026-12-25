package ir.mineheaven.caldrex.common;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import ir.mineheaven.caldrex.proxy.api.user.User;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class CaldrexUserImpl implements User {
    @Expose
    @SerializedName("uniqueId")
    private UUID uniqueId;
    @Expose
    @SerializedName("premiumId")
    private UUID premiumId;
    @Expose
    @SerializedName("lastNickname")
    private String lastNickname;
    @Expose
    @SerializedName("emailAddress")
    private String emailAddress;
    @Expose
    @SerializedName("hashedPassword")
    private String hashedPassword;
    @Expose
    @SerializedName("verificationToken")
    private String verificationToken;
    @Expose
    @SerializedName("sessionExpires")
    private Instant sessionExpires;
    @Expose
    @SerializedName("lastServer")
    private String lastServer;
    @Expose
    @SerializedName("lastSeen")
    private Instant lastSeen;
    @Expose
    @SerializedName("lastAddress")
    private String lastAddress;
    @Expose
    @SerializedName("firstSeen")
    private Instant firstSeen;
    @Expose
    @SerializedName("firstAddress")
    private String firstAddress;
    private long authenticationDeadline;
    private boolean logged;
    private boolean redirectingToLastServer;
    private String captchaCode;
    private String pendingSecondFactorSecret;
    private Runnable pendingConfirmation;
    private long pendingConfirmationExpires;
    private String forcedHostTarget;

    public CaldrexUserImpl() {
        this.captchaCode = "";
    }

    public CaldrexUserImpl(UUID uniqueId) {
        this.uniqueId = uniqueId;
        this.captchaCode = "";
    }

    public UUID getUniqueId() {
        return this.uniqueId;
    }

    public void setUniqueId(UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    public UUID getPremiumId() {
        return this.premiumId;
    }

    public void setPremiumId(UUID premiumId) {
        this.premiumId = premiumId;
    }

    public String getLastNickname() {
        return this.lastNickname;
    }

    public void setLastNickname(String lastNickname) {
        this.lastNickname = lastNickname;
    }

    public String getEmailAddress() {
        return this.emailAddress;
    }

    public void setEmailAddress(String emailAddress) {
        this.emailAddress = emailAddress;
    }

    public String getHashedPassword() {
        return this.hashedPassword;
    }

    public void setHashedPassword(String hashedPassword) {
        this.hashedPassword = hashedPassword;
    }

    public String getVerificationToken() {
        return this.verificationToken;
    }

    public void setVerificationToken(String verificationToken) {
        this.verificationToken = verificationToken;
    }

    public Instant getSessionExpires() {
        return this.sessionExpires;
    }

    public void setSessionExpires(Instant sessionExpires) {
        this.sessionExpires = sessionExpires;
    }

    public String getLastServer() {
        return this.lastServer;
    }

    public void setLastServer(String lastServer) {
        this.lastServer = lastServer;
    }

    public Instant getLastSeen() {
        return this.lastSeen;
    }

    public void setLastSeen(Instant lastSeen) {
        this.lastSeen = lastSeen;
    }

    public String getLastAddress() {
        return this.lastAddress;
    }

    public void setLastAddress(String lastAddress) {
        this.lastAddress = lastAddress;
    }

    public Instant getFirstSeen() {
        return this.firstSeen;
    }

    public void setFirstSeen(Instant firstSeen) {
        this.firstSeen = firstSeen;
    }

    public String getFirstAddress() {
        return this.firstAddress;
    }

    public void setFirstAddress(String firstAddress) {
        this.firstAddress = firstAddress;
    }

    public String getForcedHostTarget() {
        return this.forcedHostTarget;
    }

    public void setForcedHostTarget(String forcedHostTarget) {
        this.forcedHostTarget = forcedHostTarget;
    }

    public boolean hasPendingConfirmation() {
        return this.pendingConfirmation != null && this.pendingConfirmationExpires > System.currentTimeMillis();
    }

    public void setPendingConfirmation(Runnable confirmableCommand) {
        Objects.requireNonNull(confirmableCommand, "confirmableCommand");
        this.pendingConfirmation = confirmableCommand;
        this.pendingConfirmationExpires = System.currentTimeMillis() + Duration.ofMinutes(2L).toMillis();
    }

    public void runPendingConfirmation() {
        Objects.requireNonNull(this.pendingConfirmation, "confirmableCommand");
        this.pendingConfirmation.run();
        this.pendingConfirmation = null;
        this.pendingConfirmationExpires = 0L;
    }

    public void clearPendingConfirmation() {
        this.pendingConfirmation = null;
        this.pendingConfirmationExpires = 0L;
    }

    public String toString() {
        return String.format("User[uniqueId=%s, username=%s, premiumId=%s]", this.uniqueId, this.lastNickname, this.premiumId);
    }

    public boolean hasLastNickname() {
        return this.lastNickname != null;
    }

    public boolean hasHashedPassword() {
        return this.hashedPassword != null;
    }

    public boolean hasVerificationToken() {
        return this.verificationToken != null && !this.verificationToken.isEmpty();
    }

    public boolean hasEmailAddress() {
        return this.emailAddress != null;
    }

    public boolean hasSession() {
        return this.sessionExpires != null;
    }

    public boolean hasLastServer() {
        return this.lastServer != null;
    }

    public boolean hasLastAddress() {
        return this.lastAddress != null;
    }

    public boolean hasLastSeen() {
        return this.lastSeen != null;
    }

    public boolean hasFirstAddress() {
        return this.firstAddress != null;
    }

    public boolean hasFirstSeen() {
        return this.firstSeen != null;
    }

    public boolean isBedrock() {
        return this.uniqueId.getMostSignificantBits() == 0L;
    }

    public boolean isPremium() {
        return this.premiumId != null;
    }

    public boolean isRegistered() {
        return this.isBedrock() || this.isPremium() || this.hasHashedPassword();
    }

    public boolean isLogged() {
        return this.logged;
    }

    public long getAuthenticationDeadline() {
        return this.authenticationDeadline;
    }

    public boolean isRedirectingToLastServer() {
        return this.redirectingToLastServer;
    }

    public boolean hasPendingSecondFactorSecret() {
        return this.pendingSecondFactorSecret != null;
    }

    public boolean hasRecoveryCode() {
        return this.getRecoveryCode() != null;
    }

    public LoginState getLoginState() {
        if (this.isPremium()) {
            return LoginState.PREMIUM;
        } else if (this.isLogged()) {
            return LoginState.LOGGED;
        } else {
            return this.isRegistered() ? LoginState.REGISTERED : LoginState.UNREGISTERED;
        }
    }

    public String getCaptchaCode() {
        return this.captchaCode;
    }

    public String getRecoveryCode() {
        return SessionCache.getRecoveryCode(this.uniqueId).orElse(null);
    }

    public String getPendingSecondFactorSecret() {
        return this.pendingSecondFactorSecret;
    }

    public void setLogged(boolean logged) {
        this.logged = logged;
    }

    public void setRedirectingToLastServer(boolean redirectingToLastServer) {
        this.redirectingToLastServer = redirectingToLastServer;
    }

    public void setAuthenticationDeadline(long authenticationDeadline) {
        this.authenticationDeadline = authenticationDeadline;
    }

    public void setCaptchaCode(String captchaCode) {
        this.captchaCode = captchaCode;
    }

    public void setRecoveryCode(String recoveryCode) {
        if (recoveryCode != null) {
            SessionCache.storeRecoveryCode(this.uniqueId, recoveryCode);
        } else {
            SessionCache.removeRecoveryCode(this.uniqueId);
        }

    }

    public void setPendingSecondFactorSecret(String pendingSecondFactorSecret) {
        this.pendingSecondFactorSecret = pendingSecondFactorSecret;
    }

    public enum LoginState {
        PREMIUM,
        LOGGED,
        REGISTERED,
        UNREGISTERED,
        UNKNOWN;

        public boolean isAuthenticated() {
            return this.equals(PREMIUM) || this.equals(LOGGED);
        }
    }
}
