package ir.mineheaven.caldrex.common;

import ir.mineheaven.caldrex.Dependencies;
import ir.mineheaven.caldrex.LoginEventListener;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DependencyManager {
    private static final String MAVEN_CENTRAL_URL = "https://repo.maven.apache.org/maven2/";
    private final Logger logger;
    private final Path librariesDirectory;
    private final Path relocatedDirectory;
    private final LoginEventListener libraryRegistrar;
    private final MessageDigest sha256Digest;
    private final Map<Set<Dependencies>, IsolatedClassLoader> classLoaderCache = new ConcurrentHashMap();
    private JarRelocatorWrapper jarRelocator;

    public DependencyManager(Path dataDirectory, Logger logger, LoginEventListener libraryRegistrar) {
        this.logger = logger;
        this.librariesDirectory = dataDirectory.resolve("libs");
        this.relocatedDirectory = dataDirectory.resolve("libs").resolve("relocated-caldrex");
        this.libraryRegistrar = libraryRegistrar;

        try {
            this.sha256Digest = MessageDigest.getInstance("SHA-256");
            Files.createDirectories(this.relocatedDirectory);
        } catch (Exception exception) {
            throw new RuntimeException("Failed to initialize DependencyManager", exception);
        }
    }

    public void initializeRelocator() {
        this.jarRelocator = new JarRelocatorWrapper(this);
    }

    public IsolatedClassLoader createClassLoader(Set<Dependencies> dependencies) {
        IsolatedClassLoader classLoader = this.classLoaderCache.get(dependencies);
        if (classLoader != null) {
            return classLoader;
        } else {
            ArrayList jarUrls = new ArrayList();

            try {
                for (Dependencies dependency : dependencies) {
                    jarUrls.add(this.resolveDependency(dependency).toUri().toURL());
                }
            } catch (IOException exception) {
                throw new RuntimeException("Failed to resolve dependencies", exception);
            }

            classLoader = new IsolatedClassLoader((URL[]) jarUrls.toArray((size) -> new URL[size]));
            this.classLoaderCache.put(dependencies, classLoader);
            return classLoader;
        }
    }

    public void registerDependencies(Set<Dependencies> dependencies) {
        try {
            for (Dependencies dependency : dependencies) {
                Path jarPath = this.resolveDependency(dependency);
                this.libraryRegistrar.addToPluginClasspath(jarPath);
            }

        } catch (IOException exception) {
            throw new RuntimeException("Failed to register dependencies", exception);
        }
    }

    private Path resolveDependency(Dependencies dependency) throws IOException {
        Path jarPath = this.librariesDirectory.resolve(dependency.getJarFileName());
        if (Files.notExists(jarPath)) {
            this.logger.info("Downloading: {}", dependency.getJarFileName());
            URL downloadUrl = new URL("https://repo.maven.apache.org/maven2/" + dependency.getRepositoryPath());
            URLConnection connection = downloadUrl.openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            InputStream stream = downloadUrl.openStream();

            try {
                byte[] content = stream.readAllBytes();
                byte[] actualChecksum = this.sha256Digest.digest(content);
                if (!Arrays.equals(actualChecksum, dependency.getChecksum())) {
                    String jarFileName = dependency.getJarFileName();
                    throw new IOException("Invalid checksum for " + jarFileName + " Expected: %s, Actual: %s".formatted(Base64.getEncoder().encodeToString(dependency.getChecksum()), Base64.getEncoder().encodeToString(actualChecksum)));
                }

                Files.write(jarPath, content);
            } catch (IOException exception) {
                if (stream != null) {
                    try {
                        stream.close();
                    } catch (Throwable suppressed) {
                        exception.addSuppressed(suppressed);
                    }
                }

                throw exception;
            }

            if (stream != null) {
                stream.close();
            }

            this.logger.info("Downloaded: {}", dependency.getJarFileName());
        }

        return this.relocateDependency(dependency);
    }

    private Path relocateDependency(Dependencies dependency) {
        Path originalJar = this.librariesDirectory.resolve(dependency.getJarFileName());
        Path relocatedJar = this.relocatedDirectory.resolve(dependency.getJarFileName());
        if (dependency.getRelocations().isEmpty()) {
            return originalJar;
        } else {
            if (Files.notExists(relocatedJar)) {
                this.logger.info("Relocating: {}", dependency.getJarFileName());
                this.jarRelocator.relocate(originalJar, relocatedJar, dependency.getRelocations());
                this.logger.info("Relocated: {}", dependency.getJarFileName());
            }

            return relocatedJar;
        }
    }

    public void shutdown() {
        for (IsolatedClassLoader classLoader : this.classLoaderCache.values()) {
            try {
                classLoader.close();
            } catch (IOException exception) {
                this.logger.error("An error occurred during closing an isolated class loader!", exception);
            }
        }

    }
}
