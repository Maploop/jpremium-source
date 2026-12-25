package ir.mineheaven.caldrex.common;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

public abstract class FileDatabaseFactory implements IDatabaseHolder {
    private final Path location;
    private final DependencyManager dependencyManager;
    private SQLConnectionImpl connection;

    public FileDatabaseFactory(Path path, DependencyManager dependencyManager) {
        this.location = Objects.requireNonNull(path, "location");
        this.dependencyManager = Objects.requireNonNull(dependencyManager, "repository");
    }

    protected abstract Connection openConnection(Path path, DependencyManager dependencyManager);

    public void configureHikari() {
        this.connection = new SQLConnectionImpl(this.openConnection(this.location, this.dependencyManager));
    }

    public void close() {
        try {
            this.connection.close0();
        } catch (SQLException sQLException) {
            throw new RuntimeException(sQLException);
        }
    }

    public Connection getConnection() {
        return this.connection;
    }
}
