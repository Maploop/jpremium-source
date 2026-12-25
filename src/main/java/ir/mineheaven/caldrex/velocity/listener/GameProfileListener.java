package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.common.PlayerUUIDType;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.GameProfileRequestEvent;

import java.time.Instant;
import java.util.UUID;

/** Applies the configured UUID policy when Velocity constructs a player's game profile. */
public final class GameProfileListener {
    private final CaldrexVelocity plugin;

    public GameProfileListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    @Subscribe
    public void onGameProfileRequest(GameProfileRequestEvent event) {
        if (plugin.getConfiguration().getBoolean("floodgateSupport") && event.getGameProfile().getId().getMostSignificantBits() == 0L) {
            return;
        }

        String nickname = event.getUsername();
        String address = event.getConnection().getRemoteAddress().getAddress().getHostAddress();
        if (PreLoginHandler.consumeSecondLogin(nickname + address)) {
            UUID premiumId = event.getOriginalProfile().getId();
            PlayerUUIDType uuidType = plugin.getConfiguration().getEnum(PlayerUUIDType.class, "uniqueIdsType");
            UUID uniqueId = switch (uuidType) {
                case FIXED -> UUID.randomUUID();
                case OFFLINE -> CaldrexUtils.generateOfflineModeUUID(nickname);
                case REAL -> premiumId;
            };
            CaldrexUserImpl profile = new CaldrexUserImpl(uniqueId);
            profile.setPremiumId(premiumId);
            profile.setLastNickname(nickname);
            profile.setFirstAddress(address);
            profile.setFirstSeen(Instant.now());
            event.setGameProfile(event.getGameProfile().withId(uniqueId));
            // Insert before the login goes on: PostLogin updates this row, so an async insert could run too late.
            plugin.getDatabase().insertUser(profile);
            SessionCache.putConnectedProfile(uniqueId, profile);
            plugin.fireEventAsync(new UserEvent.Register(profile, null));
        }

        SessionCache.PendingPremium pending = SessionCache.takePendingPremium(nickname + address);
        if (pending != null) {
            CaldrexUserImpl profile = pending.profile();
            if (pending.isNew()) {
                plugin.getDatabase().insertUser(profile);
                plugin.fireEventAsync(new UserEvent.Register(profile, null));
            }
            SessionCache.putConnectedProfileUnlessLogged(profile.getUniqueId(), profile);
            event.setGameProfile(event.getGameProfile().withId(profile.getUniqueId()));
            return;
        }

        SessionCache.fromUsername(nickname).ifPresent(profile ->
                event.setGameProfile(event.getGameProfile().withId(profile.getUniqueId())));
    }
}
