package ir.mineheaven.caldrex.velocity;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.inject.Inject;
import ir.mineheaven.caldrex.Dependencies;
import ir.mineheaven.caldrex.LoginEventListener;
import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.*;
import ir.mineheaven.caldrex.proxy.api.CaldrexApi;
import ir.mineheaven.caldrex.proxy.api.resolver.CustomResolverProvider;
import ir.mineheaven.caldrex.proxy.api.resolver.MojangProfileResolver;
import ir.mineheaven.caldrex.proxy.api.resolver.Resolver;
import ir.mineheaven.caldrex.velocity.command.*;
import ir.mineheaven.caldrex.velocity.listener.*;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.EventManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.ChannelIdentifier;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import org.bstats.velocity.Metrics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Plugin(
        id = "caldrex",
        name = "Caldrex",
        version = "1.26.0",
        authors = {"Jakubson"},
        description = "A modern authentication plugin for Minecraft proxy servers."
)
/** Velocity entry point for loading plugin services, registering commands, and managing their lifecycle. */
public class CaldrexVelocity implements LoginEventListener {
    public static final Path DATA_FOLDER = Paths.get("plugins/caldrex");
    public static final ChannelIdentifier STATE_CHANNEL = MinecraftChannelIdentifier.create("caldrex", "state");
    private static final Path BUNDLED_RESOURCE_DIRECTORY = Paths.get("resources/proxy");
    private final Logger logger;
    private final ProxyServer proxyServer;
    private final Metrics.Factory metricsFactory;
    private final SessionCache sessionCache = new SessionCache();
    private VelocityConfiguration configuration;
    private VelocityConfiguration messages;
    private MessageHandler messageHandler;
    private ServerRedirectHandler redirectHandler;
    private Resolver resolver;
    private GoogleAuthenticator googleAuthenticator;
    private ExecutorService threadPool;
    private Set<String> blockedPasswords;
    private String recoveryEmailTemplate;
    private DependencyManager dependencyManager;
    private final org.slf4j.Logger dependencyLogger;
    private HikariConfiguration databaseConfiguration;
    private DatabaseDAO database;

    @Inject
    public CaldrexVelocity(Logger logger, org.slf4j.Logger dependencyLogger, ProxyServer server, Metrics.Factory metricsFactory) {
        this.dependencyLogger = dependencyLogger;
        this.logger = logger;
        this.proxyServer = server;
        this.metricsFactory = metricsFactory;
    }

    public VelocityConfiguration getConfiguration() {
        return this.configuration;
    }

    public VelocityConfiguration getMessages() {
        return this.messages;
    }

    public MessageHandler getMessageHandler() {
        return this.messageHandler;
    }

    public ServerRedirectHandler getRedirectHandler() {
        return this.redirectHandler;
    }

    public Resolver getResolver() {
        return this.resolver;
    }

    public GoogleAuthenticator getGoogleAuthenticator() {
        return this.googleAuthenticator;
    }

    public ProxyServer getProxyServer() {
        return this.proxyServer;
    }

    public Logger getLogger() {
        return this.logger;
    }

    public Set<String> getBlockedPasswords() {
        return this.blockedPasswords;
    }

    public String getRecoveryEmailTemplate() {
        return this.recoveryEmailTemplate;
    }

    public HikariConfiguration getDatabaseConfiguration() {
        return this.databaseConfiguration;
    }

    public DatabaseDAO getDatabase() {
        return this.database;
    }

    public SessionCache getSessionCache() {
        return this.sessionCache;
    }

    public void runAsync(Runnable task) {
        this.threadPool.execute(task);
    }

    public void scheduleRepeatingTask(Runnable task, long delay, TimeUnit unit) {
        this.proxyServer.getScheduler().buildTask(this, task).delay(delay, unit).repeat(delay, unit).schedule();
    }

    public void scheduleDelayedTask(Runnable task, long delay, TimeUnit unit) {
        this.proxyServer.getScheduler().buildTask(this, task).delay(delay, unit).schedule();
    }

    public <T> void fireEventAsync(T event) {
        this.runAsync(() -> this.proxyServer.getEventManager().fireAndForget(event));
    }

    public String[] getCommandAliases(String command) {
        return this.configuration.getStringList(command.concat("CommandAliases")).toArray(new String[0]);
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        this.threadPool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors() + 1, (new ThreadFactoryBuilder()).setNameFormat("Caldrex Async Task Executor #%d").build());
        this.logger.info("Caldrex is enabling...");

        try {
            this.dependencyManager = new DependencyManager(DATA_FOLDER, this.dependencyLogger, this);
            this.dependencyManager.initializeRelocator();
            this.dependencyManager.registerDependencies(EnumSet.of(Dependencies.JAKARTA_MAIL, Dependencies.JAKARTA_ACTIVATION, Dependencies.CAFFEINE_CACHE));
            this.configuration = new VelocityConfiguration(this, "configuration.yml");
            this.messages = new VelocityConfiguration(this, "messages.yml");
            this.configuration.load();
            this.messages.load();
            if (!this.checkInitialConfiguration()) {
                return;
            }

            this.databaseConfiguration = this.readDatabaseConfiguration(this.configuration);
            this.database = this.openDatabase(this.configuration, this.databaseConfiguration);
            SessionCache.initializeExpiringCaches(this.configuration.getInt("recoveringPasswordDelay"), this.configuration.getInt("addressBanDuration"));
            if (this.configuration.getBoolean("useLegacyResolver") && this.configuration.getBoolean("useBackupServer")) {
                if (this.configuration.getBoolean("useBackupServer-IKnowWhatIamDoing")) {
                    this.logger.warning("YOU ENABLED useBackupServer AND useBackupServer-IKnowWhatIamDoing OPTIONS, BUT THE BACKUP SERVER IS DEPRECATED!");
                    this.logger.warning("YOU ENABLED IT AT YOUR OWN RISK! PREMIUM PLAYERS MAY BE DUPLICATED!");
                } else {
                    this.logger.warning("* * * * * * * * * * * * * * * * * * *");
                    this.logger.warning(" ");
                    this.logger.warning(" YOU ENABLED useBackupServer OPTION, BUT IT'S DEPRECATED!");
                    this.logger.warning(" IT IS HIGHLY RECOMMENDED TO DISABLE IT!");
                    this.logger.warning(" IT WILL NOT WORK UNLESS YOU ADD A NEW OPTION (useBackupServer-IKnowWhatIamDoing: true) TO THE CALDREX CONFIGURATION");
                    this.logger.warning(" ");
                    this.logger.warning("* * * * * * * * * * * * * * * * * * *");
                }
            }

            if (this.configuration.getStringList("limboServerNames").isEmpty()) {
                this.logger.warning("limboServerNames is empty in configuration.yml: players who are not logged in have no limbo server.");
            }

            this.loadBlockedPasswords();
            this.loadRecoveryEmailTemplate();
            this.messageHandler = new MessageHandler(this);
            this.redirectHandler = new ServerRedirectHandler(this);
            this.resolver = CustomResolverProvider.getResolver().orElseGet(() -> {
                this.logger.info("Using the default resolver for fetching premium profiles.");
                return new MojangProfileResolver(CaldrexUtils.GSON);
            });
            this.googleAuthenticator = new GoogleAuthenticator();
            CaldrexApi.setApp(new VelocityApp(this));
        } catch (Throwable exception) {
            this.logger.severe("Could not load Caldrex assets!");
            exception.printStackTrace();
            this.proxyServer.shutdown();
            return;
        }

        EventManager eventManager = this.proxyServer.getEventManager();
        CommandManager commandManager = this.proxyServer.getCommandManager();
        eventManager.register(this, new PreLoginListener(this));
        eventManager.register(this, new LoginListener(this));
        eventManager.register(this, new ir.mineheaven.caldrex.velocity.listener.PostLoginListener(this));
        eventManager.register(this, new GameProfileListener(this));
        eventManager.register(this, new ChatListener());
        eventManager.register(this, new DisconnectListener(this));
        eventManager.register(this, new CommandExecuteListener(this));
        eventManager.register(this, new InitialServerListener(this));
        eventManager.register(this, new ServerPreConnectListener(this));
        eventManager.register(this, new ServerPostConnectListener(this));
        eventManager.register(this, new KickRedirectListener(this));
        eventManager.register(this, new ir.mineheaven.caldrex.velocity.listener.StateChannelGuard());
        this.proxyServer.getChannelRegistrar().register(com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier.from("caldrex:state"));
        new LoginCommand(this).register();
        new RegisterCommand(this).register();
        new UnregisterCommand(this).register();
        new PremiumCommand(this).register();
        new CrackedCommand(this).register();
        new StartSessionCommand(this).register();
        new DestroySessionCommand(this).register();
        new ChangePasswordCommand(this).register();
        new CreatePasswordCommand(this).register();
        new ChangeEmailAddressCommand(this).register();
        new ActivateSecondFactorCommand(this).register();
        new DeactivateSecondFactorCommand(this).register();
        new RequestPasswordRecoveryCommand(this).register();
        new ConfirmPasswordRecoveryCommand(this).register();
        new RequestSecondFactorCommand(this).register();
        if (this.configuration.getBoolean("riskyCommandsConfirmation")) {
            new ConfirmCommand(this).register();
        }

        new ForceLoginCommand(this).register();
        new ForceRegisterCommand(this).register();
        new ForceUnregisterCommand(this).register();
        new ForcePremiumCommand(this).register();
        new ForceCrackedCommand(this).register();
        new ForceStartSessionCommand(this).register();
        new ForceDestroySessionCommand(this).register();
        new ForceChangePasswordCommand(this).register();
        new ForceCreatePasswordCommand(this).register();
        new ForceChangeEmailAddressCommand(this).register();
        new ForceActivateSecondFactorCommand(this).register();
        new ForceDeactivateSecondFactorCommand(this).register();
        new ForceRequestPasswordRecoveryCommand(this).register();
        new ForceConfirmPasswordRecoveryCommand(this).register();
        new ForceRequestSecondFactorCommand(this).register();
        new ForceViewUserProfileCommand(this).register();
        new ForceViewUserProfilesCommand(this).register();
        new ForcePurgeUserProfileCommand(this).register();
        new ForceMergePremiumUserProfileCommand(this).register();
        commandManager.register("jreload", new VelocityReloadCommand(this));
        commandManager.register("caldrex", new VelocityVersionCommand(this), "jvelocity");
        this.proxyServer.getChannelRegistrar().register(STATE_CHANNEL);
        this.metricsFactory.make(this, 24702);
        this.logger.info("Caldrex has been enabled!");
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        this.logger.info("Caldrex is disabling...");
        if (this.database != null) {
            this.database.close();
        }

        this.threadPool.shutdown();

        try {
            if (!this.threadPool.awaitTermination(800L, TimeUnit.MILLISECONDS)) {
                this.threadPool.shutdownNow();
            }
        } catch (InterruptedException exception) {
            this.threadPool.shutdownNow();
        }

        this.dependencyManager.shutdown();
        this.logger.info("Caldrex has been disabled!");
    }

    public boolean checkInitialConfiguration() throws IOException {
        String accessToken = this.configuration.getString("accessToken");
        if (accessToken.equals("{{ACCESS_TOKEN}}")) {
            String generatedToken = CaldrexUtils.generateRandomString(32);
            Path configurationFile = DATA_FOLDER.resolve("configuration.yml");

            String contents = Files.readString(configurationFile);
            Files.writeString(configurationFile, contents.replace("{{ACCESS_TOKEN}}", generatedToken));

            this.configuration.load();
            this.logger.severe("* * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * *");
            this.logger.severe("It seems it is your first time you have used Caldrex and you have not configured it yet!");
            this.logger.severe("You need to install Caldrex correctly so that your server can run!");
            this.logger.severe("If you have troubles with installation, you can contact with the author: https://www.spigotmc.org/conversations/add?to=Jakubson");
            this.logger.severe("* * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * * *");
            this.proxyServer.shutdown();
            return false;
        } else {
            return true;
        }
    }

    public void loadBlockedPasswords() throws IOException {
        this.blockedPasswords = Set.copyOf(Files.readAllLines(this.getOrCopyBundledFile("passwords.txt")));
    }

    public void loadRecoveryEmailTemplate() throws IOException {
        this.recoveryEmailTemplate = Files.readString(this.getOrCopyBundledFile("recovery.html"));
    }

    /** Copies a default from the JAR when the corresponding data file is absent. */
    public Path getOrCopyBundledFile(String fileName) throws IOException {
        Path resourcePath = BUNDLED_RESOURCE_DIRECTORY.resolve(fileName);
        Path dataFile = DATA_FOLDER.resolve(fileName);

        if (Files.notExists(dataFile)) {
            Files.createDirectories(dataFile.getParent());
            try (InputStream bundledResource = this.getClass().getClassLoader()
                    .getResourceAsStream(resourcePath.toString().replace('\\', '/'))) {
                if (bundledResource == null) {
                    throw new IOException(fileName + " does not exists!");
                }

                Files.copy(bundledResource, dataFile);
            }
        }

        return dataFile;
    }

    public Player findPlayer(CaldrexUserImpl profile) {
        return this.getProxyServer().getPlayer(profile.getUniqueId()).orElse(null);
    }

    private HikariConfiguration readDatabaseConfiguration(VelocityConfiguration settings) {
        HikariConfiguration databaseSettings = new HikariConfiguration();
        databaseSettings.setHostAndPort("%s:%d".formatted(settings.getString("storageHost"), settings.getInt("storagePort")));
        databaseSettings.setUsername(settings.getString("storageUser"));
        databaseSettings.setPassword(settings.getString("storagePassword"));
        databaseSettings.setDatabaseName(settings.getString("storageDatabase"));
        databaseSettings.setMaxPoolSize(settings.getInt("connectionPoolSize"));
        databaseSettings.setMinIdle(settings.getInt("connectionPoolIdle"));
        databaseSettings.setConnectionTimeout(settings.getInt("connectionPoolTimeout"));
        databaseSettings.setMaxLifetime(settings.getInt("connectionPoolLifetime"));
        databaseSettings.setKeepaliveTime(settings.getInt("connectionKeepAliveTime"));
        databaseSettings.setDataSourceProperties(ir.mineheaven.caldrex.common.CaldrexUtils.parseProperties(settings.getStringList("storageProperties")));
        return databaseSettings;
    }

    private DatabaseDAO openDatabase(VelocityConfiguration settings, HikariConfiguration databaseSettings) {
        DatabaseType databaseType = settings.getEnum(DatabaseType.class, "storageType", DatabaseType.MYSQL);
        SQLDatabaseDAO database;
        switch (databaseType) {
            case SQLITE:
                database = new SQLDatabaseDAO(new SQLiteDatabaseFactory(DATA_FOLDER.resolve("database.db"), this.dependencyManager));
                break;
            case MYSQL:
                this.dependencyManager.registerDependencies(Set.of(Dependencies.HIKARI_CP, Dependencies.MYSQL_DRIVER));
                database = new SQLDatabaseDAO(new MySQLDatabaseFactory(databaseSettings));
                break;
            case MARIADB:
                this.dependencyManager.registerDependencies(Set.of(Dependencies.HIKARI_CP, Dependencies.MARIADB_DRIVER));
                database = new SQLDatabaseDAO(new MariaDBDatabaseFactory(databaseSettings));
                break;
            case POSTGRESQL:
                this.dependencyManager.registerDependencies(Set.of(Dependencies.HIKARI_CP, Dependencies.POSTGRESQL_DRIVER));
                database = new SQLDatabaseDAO(new PostgreSQLDatabaseFactory(databaseSettings));
                break;
            default:
                throw new IncompatibleClassChangeError();
        }

        database.initializeDatabase();
        return database;
    }

    public void addToPluginClasspath(Path path) {
        this.proxyServer.getPluginManager().addToClasspath(this, path);
    }
}
