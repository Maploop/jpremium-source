package ir.mineheaven.caldrex.common;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface DatabaseDAO {
    Optional<CaldrexUserImpl> fetchUserProfileByUniqueId(UUID uniqueId);

    Optional<CaldrexUserImpl> fetchUserProfileByPremiumId(UUID premiumId);

    Optional<CaldrexUserImpl> fetchUserProfileByNickname(String nickname);

    Collection<CaldrexUserImpl> getUsersByIp(String address);

    void insertUser(CaldrexUserImpl profile);

    void updateUser(CaldrexUserImpl profile);

    void deleteUser(CaldrexUserImpl profile);

    /** Moves an account to another unique id in one statement, so a failure leaves it untouched. */
    void changeUniqueId(CaldrexUserImpl profile, java.util.UUID uniqueId);

    void initializeDatabase();

    void close();

    void expireAllSessions();
}
