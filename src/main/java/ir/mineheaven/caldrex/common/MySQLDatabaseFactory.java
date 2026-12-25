package ir.mineheaven.caldrex.common;

import com.zaxxer.hikari.HikariConfig;

public class MySQLDatabaseFactory extends HikariDatabaseFactory {
    public MySQLDatabaseFactory(HikariConfiguration hikariConfiguration) {
        super(hikariConfiguration);
    }

    protected void configureJdbcDriver(HikariConfiguration hikariConfiguration, HikariConfig hikariConfig) {
        hikariConfig.setDriverClassName("ir.mineheaven.caldrex.library.com.mysql.cj.jdbc.Driver");
        hikariConfig.setJdbcUrl(String.format("jdbc:mysql://%s/%s", hikariConfiguration.getHostAndPort(), hikariConfiguration.getDatabaseName()));
        hikariConfig.addDataSourceProperty("cachePrepStmts", "true");
        hikariConfig.addDataSourceProperty("prepStmtCacheSize", "250");
        hikariConfig.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        hikariConfig.addDataSourceProperty("useServerPrepStmts", "true");
        hikariConfig.addDataSourceProperty("useLocalSessionState", "true");
        hikariConfig.addDataSourceProperty("rewriteBatchedStatements", "true");
        hikariConfig.addDataSourceProperty("cacheResultSetMetadata", "true");
        hikariConfig.addDataSourceProperty("cacheServerConfiguration", "true");
        hikariConfig.addDataSourceProperty("elideSetAutoCommits", "true");
        hikariConfig.addDataSourceProperty("maintainTimeStats", "false");
    }
}
