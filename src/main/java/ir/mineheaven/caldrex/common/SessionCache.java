package ir.mineheaven.caldrex.common;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

import java.util.Collection;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Stores connected profiles and separately expires recovery codes and address counters. */
public class SessionCache {
    private static Cache<UUID, String> recoveryCodes;
    private static Cache<String, AtomicInteger> addressAttempts;
    private static final int MAX_RECOVERY_ATTEMPTS = 5;
    /** Premium logins waiting for Mojang to confirm them; failed ones simply expire. */
    private static final Cache<String, PendingPremium> pendingPremium = CacheBuilder.newBuilder().expireAfterWrite(2, TimeUnit.MINUTES).build();

    public record PendingPremium(CaldrexUserImpl profile, boolean isNew) {
    }

    public static void putPendingPremium(String connectionKey, CaldrexUserImpl profile, boolean isNew) {
        pendingPremium.put(connectionKey, new PendingPremium(profile, isNew));
    }

    public static PendingPremium takePendingPremium(String connectionKey) {
        return pendingPremium.asMap().remove(connectionKey);
    }
    private static final Map<UUID, Integer> recoveryFailures = new ConcurrentHashMap<>();
    private static final Map<UUID, CaldrexUserImpl> connectedProfiles = new ConcurrentHashMap<>();

    public static void initializeExpiringCaches(long recoveryCodeMinutes, long addressBanMinutes) {
        recoveryCodes = CacheBuilder.newBuilder().expireAfterWrite(Math.max(recoveryCodeMinutes, 1L), TimeUnit.MINUTES).build();
        addressAttempts = CacheBuilder.newBuilder().expireAfterWrite(Math.max(addressBanMinutes, 1L), TimeUnit.MINUTES).build();
    }

    public static Optional<String> getRecoveryCode(UUID uuid) {
        return Optional.ofNullable(recoveryCodes.getIfPresent(uuid));
    }

    public static void storeRecoveryCode(UUID uuid, String code) {
        recoveryFailures.remove(uuid);
        recoveryCodes.put(uuid, code);
    }

    public static void removeRecoveryCode(UUID uuid) {
        recoveryCodes.invalidate(uuid);
        recoveryFailures.remove(uuid);
    }

    /** Single use; the code is voided after too many wrong guesses. */
    public static synchronized boolean consumeRecoveryCode(UUID uniqueId, String guess) {
        String code = recoveryCodes.getIfPresent(uniqueId);
        if (code == null) {
            return false;
        }

        boolean matches = code.equals(guess);
        if (matches || recoveryFailures.merge(uniqueId, 1, Integer::sum) >= MAX_RECOVERY_ATTEMPTS) {
            removeRecoveryCode(uniqueId);
        }

        return matches;
    }

    public static int getAddressAttempts(String address) {
        AtomicInteger counter = addressAttempts.getIfPresent(address);
        return counter != null ? counter.get() : 0;
    }

    /**
     * Atomically takes one attempt slot for this address. Returns false (and takes nothing) when the address already
     * used up {@code maximum} slots. A concurrent burst can therefore never get past the cap, unlike a separate
     * read-then-increment. The caller must settle the slot: {@link #commitAddressAttempt} for a failed attempt,
     * {@link #releaseAddressAttempt} for a successful one (or when the attempt could not be judged).
     */
    public static boolean tryReserveAddressAttempt(String address, int maximum) {
        AtomicInteger counter = addressAttempts.asMap().computeIfAbsent(address, key -> new AtomicInteger());
        while (true) {
            int current = counter.get();
            if (current >= maximum) {
                return false;
            }

            if (counter.compareAndSet(current, current + 1)) {
                return true;
            }
        }
    }

    /** Keeps a reserved slot as a failed attempt and restarts the expiry of the counter, as the old put() did. */
    public static void commitAddressAttempt(String address) {
        addressAttempts.asMap().compute(address, (key, counter) -> counter != null ? counter : new AtomicInteger(1));
    }

    /** Gives a reserved slot back (successful login); does not touch the expiry. */
    public static void releaseAddressAttempt(String address) {
        AtomicInteger counter = addressAttempts.getIfPresent(address);
        if (counter != null) {
            counter.updateAndGet(value -> Math.max(value - 1, 0));
        }
    }

    public static void recordAddressAttempt(String address) {
        addressAttempts.asMap().compute(address, (key, counter) -> {
            if (counter == null) {
                return new AtomicInteger(1);
            }

            counter.incrementAndGet();
            return counter;
        });
    }

    public static Optional<CaldrexUserImpl> fromUUID(UUID uuid) {
        CaldrexUserImpl result = connectedProfiles.get(uuid);
        return Optional.ofNullable(result);
    }

    public static void putConnectedProfile(UUID uuid, CaldrexUserImpl caldrexUserImpl) {
        connectedProfiles.put(uuid, caldrexUserImpl);
    }

    /**
     * Caches a profile for a connection that is still logging in, without replacing the state of a player who is
     * already logged in under the same unique id (a second connection must not overwrite it).
     *
     * @return false when a logged-in profile already owns this unique id and nothing was stored
     */
    public static boolean putConnectedProfileUnlessLogged(UUID uniqueId, CaldrexUserImpl profile) {
        boolean[] stored = {true};
        connectedProfiles.compute(uniqueId, (key, existing) -> {
            if (existing != null && existing != profile && existing.isLogged()) {
                stored[0] = false;
                return existing;
            }
            return profile;
        });
        return stored[0];
    }

    public static void removeConnectedProfile(CaldrexUserImpl caldrexUserImpl) {
        if (caldrexUserImpl != null) {
            connectedProfiles.remove(caldrexUserImpl.getUniqueId());
        }

    }

    /** Removes the cached profile only while it is still this very instance (a newer connection may own the slot now). */
    public static void removeConnectedProfileIfSame(CaldrexUserImpl profile) {
        if (profile != null) {
            connectedProfiles.remove(profile.getUniqueId(), profile);
        }
    }

    public static Collection<CaldrexUserImpl> getConnectedProfiles() {
        return Set.copyOf(connectedProfiles.values());
    }

    public static Optional<CaldrexUserImpl> fromUsername(String username) {
        return connectedProfiles.values().stream().filter((u) -> username.equalsIgnoreCase(u.getLastNickname())).findFirst();
    }
}
