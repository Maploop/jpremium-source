package ir.mineheaven.caldrex.common;

import ir.mineheaven.caldrex.Dependencies;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class JarRelocatorWrapper {
    public static final Set<Dependencies> REQUIRED_DEPENDENCIES;
    private static final String RELOCATOR_CLASS = "me.lucko.jarrelocator.JarRelocator";
    private static final String RUN_METHOD = "run";

    static {
        REQUIRED_DEPENDENCIES = EnumSet.of(Dependencies.ASM, Dependencies.ASM_COMMONS, Dependencies.JAR_RELOCATOR);
    }

    private final Constructor<?> relocatorConstructor;
    private final Method runMethod;

    public JarRelocatorWrapper(DependencyManager dependencyManager) {
        IsolatedClassLoader isolatedClassLoader = null;

        try {
            isolatedClassLoader = dependencyManager.createClassLoader(REQUIRED_DEPENDENCIES);
            Class type = isolatedClassLoader.loadClass("me.lucko.jarrelocator.JarRelocator");
            this.relocatorConstructor = type.getDeclaredConstructor(File.class, File.class, Map.class);
            this.relocatorConstructor.setAccessible(true);
            this.runMethod = type.getDeclaredMethod("run");
            this.runMethod.setAccessible(true);
        } catch (Exception exception) {
            try {
                if (isolatedClassLoader != null) {
                    isolatedClassLoader.close();
                }
            } catch (IOException iOException) {
                exception.addSuppressed(iOException);
            }

            throw new RuntimeException(exception);
        }
    }

    public void relocate(Path sourcePath, Path targetPath, Set<Dependencies.Relocation> set) {
        HashMap relocationMap = new HashMap();

        for (Dependencies.Relocation item : set) {
            relocationMap.put(item.originalPackage(), item.relocatedPackage());
        }

        try {
            Object relocator = this.relocatorConstructor.newInstance(sourcePath.toFile(), targetPath.toFile(), relocationMap);
            this.runMethod.invoke(relocator);
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new RuntimeException("Failed to invoke jar relocator", reflectiveOperationException);
        }
    }
}
