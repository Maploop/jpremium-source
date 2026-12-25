package ir.mineheaven.caldrex.common;

import com.zaxxer.hikari.HikariConfig;

public class PostgreSQLDatabaseFactory extends HikariDatabaseFactory {
    public PostgreSQLDatabaseFactory(HikariConfiguration hikariConfiguration) {
        super(hikariConfiguration);
    }

    protected void configureJdbcDriver(HikariConfiguration hikariConfiguration, HikariConfig hikariConfig) {
        hikariConfig.setDriverClassName("ir.mineheaven.caldrex.library.org.postgresql.Driver");
        hikariConfig.setJdbcUrl(String.format("jdbc:postgresql://%s/%s", hikariConfiguration.getHostAndPort(), hikariConfiguration.getDatabaseName()));
    }
}
