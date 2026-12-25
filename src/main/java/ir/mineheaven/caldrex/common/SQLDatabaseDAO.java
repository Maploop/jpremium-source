package ir.mineheaven.caldrex.common;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SQLDatabaseDAO implements DatabaseDAO {
    private static final String SELECT_BY_UNIQUE_ID = "SELECT * FROM user_profiles WHERE uniqueId = ?";
    private static final String SELECT_BY_PREMIUM_ID = "SELECT * FROM user_profiles WHERE premiumId = ?";
    private static final String SELECT_BY_LAST_NICKNAME = "SELECT * FROM user_profiles WHERE lastNickname = ?";
    // PostgreSQL compares VARCHAR case-sensitively, unlike MySQL/MariaDB (collation) and SQLite (NOCASE).
    private static final String SELECT_BY_LAST_NICKNAME_POSTGRESQL = "SELECT * FROM user_profiles WHERE LOWER(lastNickname) = LOWER(?)";
    private static final String CREATE_NICKNAME_INDEX_POSTGRESQL = "CREATE UNIQUE INDEX IF NOT EXISTS user_profiles_lastnickname_lower ON user_profiles (LOWER(lastNickname))";
    private static final String SELECT_BY_IP_ADDRESS = "SELECT * FROM user_profiles WHERE lastAddress = ? OR firstAddress = ?";
    private static final String DELETE_BY_UNIQUE_ID = "DELETE FROM user_profiles WHERE uniqueId = ?";
    private static final String INSERT_USER_PROFILE = "INSERT INTO user_profiles (lastNickname, mailAddress, hashedPassword, verificationToken, lastServer, lastAddress, firstAddress, sessionExpire, lastSeen, firstSeen, premiumId, uniqueId) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_USER_PROFILE = "UPDATE user_profiles SET lastNickname = ?, mailAddress = ?, hashedPassword = ?, verificationToken = ?, lastServer = ?, lastAddress = ?, firstAddress = ?, sessionExpire = ?, lastSeen = ?, firstSeen = ?, premiumId = ? WHERE uniqueId = ?";
    private static final Map<Class<?>, String> CREATE_TABLE_STATEMENTS = Map.of(SQLiteDatabaseFactory.class, "CREATE TABLE IF NOT EXISTS user_profiles(uniqueId TEXT NOT NULL, premiumId TEXT, lastNickname TEXT COLLATE NOCASE, hashedPassword TEXT, verificationToken TEXT, mailAddress TEXT, sessionExpire DATETIME, lastServer TEXT, lastAddress TEXT, lastSeen DATETIME, firstAddress TEXT, firstSeen DATETIME, PRIMARY KEY (uniqueId), UNIQUE (premiumId), UNIQUE(lastNickname));", MySQLDatabaseFactory.class, "CREATE TABLE IF NOT EXISTS user_profiles(uniqueId VARCHAR(32) NOT NULL, premiumId VARCHAR(32), lastNickname VARCHAR(16), hashedPassword VARCHAR(256), verificationToken VARCHAR(32), mailAddress VARCHAR(128), sessionExpire TIMESTAMP NULL DEFAULT NULL, lastServer VARCHAR(32), lastAddress VARCHAR(40), lastSeen TIMESTAMP NULL DEFAULT NULL, firstAddress VARCHAR(40), firstSeen TIMESTAMP NULL DEFAULT NULL, PRIMARY KEY (uniqueId), UNIQUE (premiumId), UNIQUE(lastNickname))", MariaDBDatabaseFactory.class, "CREATE TABLE IF NOT EXISTS user_profiles(uniqueId VARCHAR(32) NOT NULL, premiumId VARCHAR(32), lastNickname VARCHAR(16), hashedPassword VARCHAR(256), verificationToken VARCHAR(32), mailAddress VARCHAR(128), sessionExpire TIMESTAMP NULL DEFAULT NULL, lastServer VARCHAR(32), lastAddress VARCHAR(40), lastSeen TIMESTAMP NULL DEFAULT NULL, firstAddress VARCHAR(40), firstSeen TIMESTAMP NULL DEFAULT NULL, PRIMARY KEY (uniqueId), UNIQUE (premiumId), UNIQUE(lastNickname))", PostgreSQLDatabaseFactory.class, "CREATE TABLE IF NOT EXISTS user_profiles(uniqueId VARCHAR(32) NOT NULL, premiumId VARCHAR(32), lastNickname VARCHAR(16), hashedPassword VARCHAR(256), verificationToken VARCHAR(32), mailAddress VARCHAR(128), sessionExpire TIMESTAMP NULL DEFAULT NULL, lastServer VARCHAR(32), lastAddress VARCHAR(40), lastSeen TIMESTAMP NULL DEFAULT NULL, firstAddress VARCHAR(40), firstSeen TIMESTAMP NULL DEFAULT NULL, PRIMARY KEY (uniqueId), UNIQUE (premiumId), UNIQUE(lastNickname))");
    private final IDatabaseHolder dataSource;

    public SQLDatabaseDAO(IDatabaseHolder iDatabaseHolder) {
        this.dataSource = Objects.requireNonNull(iDatabaseHolder, "connectionFactory");
    }

    public Optional<CaldrexUserImpl> fetchUserProfileByUniqueId(UUID uuid) {
        return this.fetchUser(SELECT_BY_UNIQUE_ID, CaldrexUtils.getTrimmedUUID(uuid));
    }

    public Optional<CaldrexUserImpl> fetchUserProfileByPremiumId(UUID uuid) {
        return this.fetchUser(SELECT_BY_PREMIUM_ID, CaldrexUtils.getTrimmedUUID(uuid));
    }

    public Optional<CaldrexUserImpl> fetchUserProfileByNickname(String nickname) {
        return this.fetchUser(this.isPostgreSQL() ? SELECT_BY_LAST_NICKNAME_POSTGRESQL : SELECT_BY_LAST_NICKNAME, nickname);
    }

    private Optional<CaldrexUserImpl> fetchUser(String query, String value) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query))
        {
            statement.setString(1, value);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(this.readUser(rs));
                }

                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private CaldrexUserImpl readUser(ResultSet resultSet) throws SQLException {
        CaldrexUserImpl user = new CaldrexUserImpl();

        user.setUniqueId(CaldrexUtils.parseTrimmedUUID(resultSet.getString("uniqueId")));
        user.setPremiumId(CaldrexUtils.parseTrimmedUUID(resultSet.getString("premiumId")));

        user.setLastNickname(resultSet.getString("lastNickname"));
        user.setEmailAddress(resultSet.getString("mailAddress"));
        user.setHashedPassword(resultSet.getString("hashedPassword"));
        user.setVerificationToken(resultSet.getString("verificationToken"));

        user.setSessionExpires(readInstant(resultSet, "sessionExpire"));

        user.setLastServer(resultSet.getString("lastServer"));
        user.setLastAddress(resultSet.getString("lastAddress"));
        user.setLastSeen(readInstant(resultSet, "lastSeen"));

        user.setFirstAddress(resultSet.getString("firstAddress"));
        user.setFirstSeen(readInstant(resultSet, "firstSeen"));

        return user;
    }

    private Instant readInstant(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        if (value == null) {
            return null;
        } else {
            try {
                return Timestamp.valueOf(value).toInstant();
            } catch (IllegalArgumentException illegalArgumentException) {
                try {
                    return Instant.ofEpochMilli(Long.parseLong(value));
                } catch (NumberFormatException numberFormatException) {
                    return null;
                }
            }
        }
    }

    public Collection<CaldrexUserImpl> getUsersByIp(String ip) {
        try (
                Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(SELECT_BY_IP_ADDRESS)
        ) {
            statement.setString(1, ip);
            statement.setString(2, ip);

            try (ResultSet rs = statement.executeQuery()) {

                List<CaldrexUserImpl> users = new LinkedList<>();

                while (rs.next()) {
                    users.add(readUser(rs));
                }

                return Collections.unmodifiableCollection(users);
            }

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void insertUser(CaldrexUserImpl caldrexUserImpl) {
        this.updateUser(INSERT_USER_PROFILE, caldrexUserImpl);
    }

    public void updateUser(CaldrexUserImpl caldrexUserImpl) {
        this.updateUser(UPDATE_USER_PROFILE, caldrexUserImpl);
    }

    public void updateUser(String query, CaldrexUserImpl user) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, user.getLastNickname());
            statement.setString(2, user.getEmailAddress());
            statement.setString(3, user.getHashedPassword());
            statement.setString(4, user.getVerificationToken());
            statement.setString(5, user.getLastServer());
            statement.setString(6, user.getLastAddress());
            statement.setString(7, user.getFirstAddress());
            statement.setTimestamp(8, CaldrexUtils.toSqlTimestamp(user.getSessionExpires()));
            statement.setTimestamp(9, CaldrexUtils.toSqlTimestamp(user.getLastSeen()));
            statement.setTimestamp(10, CaldrexUtils.toSqlTimestamp(user.getFirstSeen()));
            statement.setString(11, CaldrexUtils.getTrimmedUUID(user.getPremiumId()));
            statement.setString(12, CaldrexUtils.getTrimmedUUID(user.getUniqueId()));
            statement.executeUpdate();

        } catch (SQLException sQLException) {
            throw new RuntimeException(sQLException);
        }
    }

    public void deleteUser(CaldrexUserImpl user) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_BY_UNIQUE_ID)) {
            statement.setString(1, CaldrexUtils.getTrimmedUUID(user.getUniqueId()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void changeUniqueId(CaldrexUserImpl user, java.util.UUID uniqueId) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE user_profiles SET uniqueId = ? WHERE uniqueId = ?")) {
            statement.setString(1, CaldrexUtils.getTrimmedUUID(uniqueId));
            statement.setString(2, CaldrexUtils.getTrimmedUUID(user.getUniqueId()));
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        user.setUniqueId(uniqueId);
    }

    public void initializeDatabase() {
        try {
            dataSource.configureHikari();

            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {

                String createTableSql =
                        CREATE_TABLE_STATEMENTS.get(dataSource.getClass());

                statement.executeUpdate(createTableSql);

                if (this.isPostgreSQL()) {
                    this.createNicknameIndex(statement);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean isPostgreSQL() {
        return this.dataSource instanceof PostgreSQLDatabaseFactory;
    }

    // A table made by hand may already hold names that differ only by case: warn instead of stopping startup.
    private void createNicknameIndex(Statement statement) {
        try {
            statement.executeUpdate(CREATE_NICKNAME_INDEX_POSTGRESQL);
        } catch (SQLException exception) {
            Logger.getLogger("Caldrex").log(Level.WARNING, "Could not create the case-insensitive nickname index; check user_profiles for names that differ only by case.", exception);
        }
    }

    public void close() {
        this.dataSource.close();
    }

    public void expireAllSessions() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE user_profiles SET sessionExpire = NULL");
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
