package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.velocity.VelocityConfiguration;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.*;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.proxy.api.resolver.Profile;
import ir.mineheaven.caldrex.proxy.api.resolver.Resolver;
import ir.mineheaven.caldrex.proxy.api.resolver.ResolverException;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import ir.mineheaven.caldrex.velocity.MessageHandler;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent.PreLoginComponentResult;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.proxy.InboundConnection;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;

import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class PreLoginHandler implements Runnable {
    private static final Cache<String, Boolean> secondLoginCache;

    static {
        secondLoginCache = CacheBuilder.newBuilder().expireAfterWrite(5L, TimeUnit.MINUTES).build();
    }

    private final CaldrexVelocity plugin;
    private final ProxyServer proxyServer;
    private final VelocityConfiguration configuration;
    private final DatabaseDAO database;
    private final MessageHandler messages;
    private final Resolver resolver;
    private final PreLoginEvent event;
    private final InboundConnection connection;
    private final String nickname;
    private UUID premiumId;

    public PreLoginHandler(CaldrexVelocity plugin, PreLoginEvent event) {
        this.plugin = plugin;
        this.proxyServer = plugin.getProxyServer();
        this.configuration = plugin.getConfiguration();
        this.database = plugin.getDatabase();
        this.messages = plugin.getMessageHandler();
        this.resolver = plugin.getResolver();
        this.event = event;
        this.connection = event.getConnection();
        this.nickname = event.getUsername();
    }

    public void run() {
        try {
            this.validateNicknameAndConnection();
            if (!this.handleExistingOfflineProfile() && !this.handleExistingPremiumProfile()) {
                this.handleNewProfile();
            }
        } catch (UserAbortException abort) {
            Component deniedMessage = this.messages.buildComponent(abort.getMessageKey(), abort.getMessageNickname());
            this.event.setResult(PreLoginComponentResult.denied(deniedMessage));
        } catch (Throwable error) {
            if (error.getCause() != null && error.getCause().getCause() instanceof SQLIntegrityConstraintViolationException) {
                Component collisionMessage = this.messages.buildComponent("preLoginErrorUniqueIdCollision", this.nickname);
                this.event.setResult(PreLoginComponentResult.denied(collisionMessage));
                Logger logger = this.plugin.getLogger();
                String playerName = this.nickname;
                logger.warning("Could not create a user for " + playerName + " due to UUID collision with an another player! Details: " + error.getMessage());
                return;
            }

            Component failureMessage = this.messages.buildComponent("preLoginErrorUserCannotBeLoaded", this.nickname);
            this.event.setResult(PreLoginComponentResult.denied(failureMessage));
            error.printStackTrace();
        }

    }

    private void validateNicknameAndConnection() throws UserAbortException {
        if (!CaldrexUtils.compileUsernamePattern(this.configuration.getString("allowedUsernamePattern")).matcher(this.nickname).matches()) {
            throw new UserAbortException("preLoginErrorInvalidNickname");
        } else {
            Player onlinePlayer = this.proxyServer.getPlayer(this.nickname).orElse(null);
            if (onlinePlayer != null && onlinePlayer.isActive()) {
                throw new UserAbortException("preLoginErrorAlreadyOnline");
            }
        }
    }

    private boolean handleExistingOfflineProfile() throws UserAbortException {
        long now = System.currentTimeMillis();
        int automaticUnregisterDays = this.configuration.getInt("automaticUnregisterTime");
        CaldrexUserImpl profile = this.database.fetchUserProfileByNickname(this.nickname).orElse(null);
        if (profile != null && !profile.isPremium()) {
            if (profile.isBedrock()) {
                throw new UserAbortException("preLoginErrorBedrockUser");
            } else {
                String lastNickname = profile.getLastNickname();
                Timestamp lastSeen = CaldrexUtils.toTimestamp(profile.getLastSeen());
                Timestamp unregisterThreshold = new Timestamp(now - (long) automaticUnregisterDays * 86400000L);
                if (this.nickname.equals(lastNickname)) {
                    UUID offlineUuid = CaldrexUtils.generateOfflineModeUUID(this.nickname);
                    if (automaticUnregisterDays > 0 && profile.isRegistered() && profile.hasLastSeen() && !unregisterThreshold.before(lastSeen)) {
                        this.clearRegistration(profile);
                        this.event.setResult(PreLoginComponentResult.forceOfflineMode());
                        this.database.updateUser(profile);
                        this.plugin.fireEventAsync((Object) (new UserEvent.Unregister(profile, null)));
                        if (!offlineUuid.equals(profile.getUniqueId())) {
                            this.database.changeUniqueId(profile, offlineUuid);
                        }

                        this.cacheExistingProfile(offlineUuid, profile);
                        return true;
                    } else {
                        this.event.setResult(PreLoginComponentResult.forceOfflineMode());
                        if (!offlineUuid.equals(profile.getUniqueId())) {
                            this.database.changeUniqueId(profile, offlineUuid);
                        }

                        this.cacheExistingProfile(offlineUuid, profile);
                        return true;
                    }
                } else {
                    throw new UserAbortException("preLoginErrorInvalidNicknameCases", lastNickname);
                }
            }
        }
        return false;
    }

    private boolean handleExistingPremiumProfile() throws UserAbortException {
        try {
            this.premiumId = this.resolver.fetchProfile(this.nickname).map(Profile::id).orElse(null);
        } catch (ResolverException resolverError) {
            this.handleResolverOutage();
            return true;
        }

        CaldrexUserImpl nicknameProfile = this.database.fetchUserProfileByNickname(this.nickname).orElse(null);
        CaldrexUserImpl premiumProfile = this.premiumId != null ? this.database.fetchUserProfileByPremiumId(this.premiumId).orElse(null) : null;
        if (nicknameProfile != null && nicknameProfile.isPremium() && (premiumProfile == null || !nicknameProfile.getUniqueId().equals(premiumProfile.getUniqueId()))) {
            nicknameProfile.setLastNickname(null);
            this.database.updateUser(nicknameProfile);
        }

        if (premiumProfile != null) {
            String storedNickname = premiumProfile.getLastNickname();
            if (this.nickname.equals(storedNickname)) {
                this.event.setResult(PreLoginComponentResult.forceOnlineMode());
                this.awaitPremiumAuthentication(premiumProfile);
                return true;
            } else {
                if (storedNickname != null) {
                    Player onlinePlayer = this.plugin.getProxyServer().getPlayer(storedNickname).orElse(null);
                    if (onlinePlayer != null && onlinePlayer.isActive()) {
                        throw new UserAbortException("preLoginErrorAlreadyOnline");
                    }
                }

                premiumProfile.setLastNickname(this.nickname);
                this.database.updateUser(premiumProfile);
                this.event.setResult(PreLoginComponentResult.forceOnlineMode());
                this.awaitPremiumAuthentication(premiumProfile);
                return true;
            }
        }
        return false;
    }

    /** Mojang cannot be asked: optionally let a name that is not a known premium account join as cracked. */
    private void handleResolverOutage() throws UserAbortException {
        if (!this.configuration.getBoolean("allowCrackedWhenMojangDown")) {
            throw new UserAbortException("preLoginErrorServersDown");
        }
        CaldrexUserImpl stored = this.database.fetchUserProfileByNickname(this.nickname).orElse(null);
        if (stored != null && stored.isPremium()) {
            throw new UserAbortException("preLoginErrorServersDown");
        }
        if (this.configuration.getBoolean("registerOnWebsite")) {
            throw new UserAbortException("preLoginErrorRegisterAtWebsite");
        }
        PlayerUUIDType uuidType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");
        UUID uniqueId = uuidType.equals(PlayerUUIDType.FIXED) ? UUID.randomUUID() : CaldrexUtils.generateOfflineModeUUID(this.nickname);
        this.createOfflineProfile(uniqueId);
        this.plugin.getLogger().warning("Mojang was unreachable: created cracked account " + this.nickname + " (" + uniqueId + ") from "
                + this.connection.getRemoteAddress().getAddress().getHostAddress());
    }

    private void handleNewProfile() throws UserAbortException {
        boolean registerOnWebsite = this.configuration.getBoolean("registerOnWebsite");
        boolean registerPremiumUsers = this.configuration.getBoolean("registerPremiumUsers");
        boolean secondLoginCracked = this.configuration.getBoolean("secondLoginCracked");
        boolean detectPremiumIds = this.configuration.getBoolean("detectPremiumUniqueIdsInHandshake");
        PlayerUUIDType uuidType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");
        UUID premiumUuid = uuidType.equals(PlayerUUIDType.FIXED) ? UUID.randomUUID() : (uuidType.equals(PlayerUUIDType.OFFLINE) ? CaldrexUtils.generateOfflineModeUUID(this.nickname) : this.premiumId);
        UUID offlineUuid = uuidType.equals(PlayerUUIDType.FIXED) ? UUID.randomUUID() : CaldrexUtils.generateOfflineModeUUID(this.nickname);
        String address = this.connection.getRemoteAddress().getAddress().getHostAddress();
        if (detectPremiumIds && this.matchesPremiumHandshakeId()) {
            this.createPremiumProfile(premiumUuid, address);
            return;
        } else {
            this.premiumId = registerPremiumUsers ? this.premiumId : null;
            if (registerOnWebsite) {
                if (this.premiumId != null) {
                    this.createPremiumProfile(premiumUuid, address);
                    return;
                } else {
                    throw new UserAbortException("preLoginErrorRegisterAtWebsite");
                }
            } else if (this.premiumId != null) {
                if (secondLoginCracked) {
                    this.handleSecondLogin(offlineUuid, address);

                    return;
                } else {
                    this.createPremiumProfile(premiumUuid, address);
                    return;
                }
            } else {
                this.createOfflineProfile(offlineUuid);
                return;
            }
        }
    }

    private void clearRegistration(CaldrexUserImpl profile) {
        profile.setHashedPassword(null);
        profile.setEmailAddress(null);
        profile.setVerificationToken(null);
        profile.setLastServer(null);
        profile.setSessionExpires(null);
        profile.setLastAddress(null);
        profile.setLastSeen(null);
        profile.setFirstAddress(null);
        profile.setFirstSeen(null);
    }

    private void handleSecondLogin(UUID offlineUuid, String address) {
        String key = this.nickname + address;
        if (secondLoginCache.getIfPresent(key) != null) {
            secondLoginCache.invalidate(key);
            this.createOfflineProfile(offlineUuid);
        } else {
            secondLoginCache.put(key, Boolean.TRUE);
            this.event.setResult(PreLoginComponentResult.forceOnlineMode());
        }
    }

    static boolean consumeSecondLogin(String connectionKey) {
        return secondLoginCache.asMap().remove(connectionKey) != null;
    }

    /** Caches the profile of an existing account unless the same account is already logged in (a second connection must not overwrite that state). */
    private void cacheExistingProfile(UUID uniqueId, CaldrexUserImpl profile) throws UserAbortException {
        if (!SessionCache.putConnectedProfileUnlessLogged(uniqueId, profile)) {
            throw new UserAbortException("preLoginErrorAlreadyOnline");
        }
    }

    /** The profile goes online only after Mojang confirms the connection (see GameProfileListener). */
    private void awaitPremiumAuthentication(CaldrexUserImpl profile) throws UserAbortException {
        if (SessionCache.fromUUID(profile.getUniqueId()).map(CaldrexUserImpl::isLogged).orElse(false)) {
            throw new UserAbortException("preLoginErrorAlreadyOnline");
        }
        SessionCache.putPendingPremium(this.nickname + this.connection.getRemoteAddress().getAddress().getHostAddress(), profile, false);
    }

    private boolean matchesPremiumHandshakeId() {
        return this.event.getConnection().getProtocolVersion().noLessThan(ProtocolVersion.MINECRAFT_1_19_1) && this.event.getUniqueId() != null && this.event.getUniqueId().equals(this.premiumId);
    }

    private void createPremiumProfile(UUID uniqueId, String address) {
        CaldrexUserImpl profile = new CaldrexUserImpl(uniqueId);
        profile.setPremiumId(this.premiumId);
        profile.setLastNickname(this.nickname);
        profile.setFirstAddress(address);
        profile.setFirstSeen(Instant.now());
        this.event.setResult(PreLoginComponentResult.forceOnlineMode());
        SessionCache.putPendingPremium(this.nickname + address, profile, true);
    }

    private void createOfflineProfile(UUID uniqueId) {
        CaldrexUserImpl profile = new CaldrexUserImpl(uniqueId);
        profile.setLastNickname(this.nickname);
        this.event.setResult(PreLoginComponentResult.forceOfflineMode());
        this.database.insertUser(profile);
        SessionCache.putConnectedProfile(uniqueId, profile);
    }
}
