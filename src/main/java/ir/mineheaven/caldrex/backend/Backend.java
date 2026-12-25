package ir.mineheaven.caldrex.backend;

import ir.mineheaven.caldrex.backend.listener.*;
import ir.mineheaven.caldrex.common.Base64Util;
import org.bukkit.Server;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;

import java.util.logging.Logger;

/** Bukkit entry point for applying proxy session state on the backend. */
public class Backend extends JavaPlugin {
    private Logger logger;
    private Server server;
    private Messenger messenger;
    private PluginManager pluginManager;
    private SessionManager sessionManager;
    private PluginConfiguration configuration;

    public void onLoad() {
        this.logger = this.getLogger();
        this.server = this.getServer();
        this.messenger = this.getServer().getMessenger();
        this.pluginManager = this.getServer().getPluginManager();
    }

    public void onEnable() {
        try {
            this.sessionManager = new SessionManager();
            this.configuration = new PluginConfiguration();
            this.registerHandshakeListener();
            this.registerInteractionListeners();
            this.registerSessionChannel();
            PlaceholderHookRegistrar.registerIfAvailable(this, this.sessionManager);
        } catch (Exception exception) {
            exception.printStackTrace();
        }

    }

    private void registerHandshakeListener() {
        if (this.usesVelocityModernForwarding()) {
            this.logger.info("The Velocity modern mode detected! Caldrex won't register any handshake listeners!");
        } else if (this.pluginManager.isPluginEnabled("BungeeGuard")) {
            this.logger.info("BungeeGuard detected! Caldrex won't register any handshake listeners!");
        } else if (this.configuration.isAccessTokenDisabled()) {
            this.logger.info("The 'accessTokenDisabled' option is enabled! Caldrex won't register any handshake listeners!");
        } else if (this.isPaperHandshakeListener()) {
            PaperHandshakeListener.register(this, this.logger, this.configuration);
            this.logger.info("Caldrex will use Paper's handshake listener!");
        } else if (this.isProtocolLibrary()) {
            ProtocolLibHandshakeListener.register(this, this.logger, this.configuration);
            this.logger.info("Caldrex will use use ProtocolLib's handshake listener!");
        } else {
            this.logger.severe("Your server does not support any player's handshake listeners! The server will shut down now!");
            this.logger.severe("If your server is using version 1.9.4 or newer, please upgrade to PaperSpigot - https://papermc.io");
            this.logger.severe("If your server is using version 1.9.2 or older, please install ProtocolLib - https://www.spigotmc.org/resources/1997/");
            this.server.shutdown();
        }

    }

    private void registerInteractionListeners() {
        if (this.configuration.isMovementRestricted()) {
            this.pluginManager.registerEvents(new MovementListener(this.sessionManager), this);
        }

        if (this.configuration.areInteractionsRestricted()) {
            this.pluginManager.registerEvents(new InteractionRestrictor.GeneralInteraction(this.sessionManager), this);
            if (this.isBukkitSwapHandItems()) {
                this.pluginManager.registerEvents(new InteractionRestrictor.ItemSwap(this.sessionManager), this);
            }
        }

    }

    private void registerSessionChannel() {
        CaldrexMap captchaMap = new CaldrexMap(this.sessionManager, this.configuration);
        BackendPluginMessageListener messageListener = new BackendPluginMessageListener(this.logger, this.sessionManager, this.configuration, captchaMap.getCaptchaItem());
        PlayerSessionListener sessionListener = new PlayerSessionListener(this.sessionManager, this.configuration, captchaMap.getCaptchaItem());
        this.pluginManager.registerEvents(sessionListener, this);
        this.messenger.registerIncomingPluginChannel(this, "caldrex:state", messageListener);
        // A negative slot disables the captcha map.
        if (this.configuration.getCaptchaMapSlot() >= 0) {
            captchaMap.registerRenderer();
        }

    }

    private boolean usesVelocityModernForwarding() {
        try {
            return this.getServer().spigot().getPaperConfig().getBoolean("proxies.velocity.enabled");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isPaperHandshakeListener() {
        return Base64Util.isClassAvailable("com.destroystokyo.paper.event.player.PlayerHandshakeEvent");
    }

    private boolean isProtocolLibrary() {
        return Base64Util.isClassAvailable("com.comphenix.protocol.ProtocolLibrary");
    }

    public boolean isBukkitSwapHandItems() {
        return Base64Util.isClassAvailable("org.bukkit.event.player.PlayerSwapHandItemsEvent");
    }
}
