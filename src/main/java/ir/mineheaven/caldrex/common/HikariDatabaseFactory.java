package ir.mineheaven.caldrex.common;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;

public class HikariDatabaseFactory implements IDatabaseHolder {
    private final HikariConfiguration config;
    private final HikariDataSource dataSource = new HikariDataSource();

    public HikariDatabaseFactory() {
        this.config = null;
    }

    public HikariDatabaseFactory(HikariConfiguration hikariConfiguration) {
        this.config = Objects.requireNonNull(hikariConfiguration, "configuration");
    }

    protected void configureJdbcDriver(HikariConfiguration hikariConfiguration, HikariConfig hikariConfig) {
    }

    public void configureHikari() {
        if (this.config != null) {
            this.dataSource.setPoolName("Caldrex-Hikari");
            this.dataSource.setUsername(this.config.getUsername());
            this.dataSource.setPassword(this.config.getPassword());
            this.dataSource.setMinimumIdle(this.config.getMinIdle());
            this.dataSource.setMaxLifetime(this.config.getMaxLifetime());
            this.dataSource.setMaximumPoolSize(this.config.getMaxPoolSize());
            this.dataSource.setConnectionTimeout(this.config.getConnectionTimeout());
            this.dataSource.setKeepaliveTime(this.config.getKeepaliveTime());
            Map<String, String> map = this.config.getDataSourceProperties();
            HikariDataSource hikariDataSource = this.dataSource;
            Objects.requireNonNull(hikariDataSource);
            Objects.requireNonNull(hikariDataSource);
            map.forEach(hikariDataSource::addDataSourceProperty);
            this.configureJdbcDriver(this.config, this.dataSource);
        }
    }

    public void close() {
        this.dataSource.close();
    }

    public Connection getConnection() {
        try {
            return this.dataSource.getConnection();
        } catch (SQLException sQLException) {
            throw new RuntimeException(sQLException);
        }
    }
}
