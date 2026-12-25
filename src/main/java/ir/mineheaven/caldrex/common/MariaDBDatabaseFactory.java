package ir.mineheaven.caldrex.common;

import com.zaxxer.hikari.HikariConfig;

public class MariaDBDatabaseFactory extends HikariDatabaseFactory {
    public MariaDBDatabaseFactory(HikariConfiguration hikariConfiguration) {
        super(hikariConfiguration);
    }

    protected void configureJdbcDriver(HikariConfiguration hikariConfiguration, HikariConfig hikariConfig) {
        hikariConfig.setDriverClassName("ir.mineheaven.caldrex.library.org.mariadb.jdbc.Driver");
        hikariConfig.setJdbcUrl(String.format("jdbc:mariadb://%s/%s", hikariConfiguration.getHostAndPort(), hikariConfiguration.getDatabaseName()));
    }
}
