package ir.mineheaven.caldrex.common;

import ir.mineheaven.caldrex.Dependencies;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;

public class SQLiteDatabaseFactory extends FileDatabaseFactory {
    private static final Set<Dependencies> DEPENDENCIES;

    static {
        DEPENDENCIES = EnumSet.of(Dependencies.SQLITE_DRIVER, Dependencies.SLF4J_API, Dependencies.SLF4J_SIMPLE);
    }

    public SQLiteDatabaseFactory(Path location, DependencyManager dependencies) {
        super(location, dependencies);
    }

    protected Connection openConnection(Path path, DependencyManager dependencyManager) {
        try {
            IsolatedClassLoader isolatedClassLoader = dependencyManager.createClassLoader(DEPENDENCIES);
            Class type = isolatedClassLoader.loadClass("org.sqlite.jdbc4.JDBC4Connection");
            Constructor constructor = type.getConstructor(String.class, String.class, Properties.class);
            return (Connection) constructor.newInstance(path.toString(), path.toString(), new Properties());
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }
}
