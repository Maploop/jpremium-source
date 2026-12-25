package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.velocity.VelocityConfiguration;
import ir.mineheaven.caldrex.common.DatabaseDAO;
import ir.mineheaven.caldrex.common.PlayerTaskQueue;
import ir.mineheaven.caldrex.proxy.api.resolver.Resolver;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import ir.mineheaven.caldrex.velocity.MessageHandler;
import ir.mineheaven.caldrex.velocity.ServerRedirectHandler;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import net.kyori.adventure.identity.Identity;

public abstract class AbstractVelocityCommand implements SimpleCommand {
    /** Shared by every command, so /login and /register of one player also queue behind each other. */
    private static final PlayerTaskQueue COMMAND_QUEUE = new PlayerTaskQueue();
    private static final Object CONSOLE_LANE = new Object();

    protected final CaldrexVelocity plugin;
    protected final ProxyServer proxyServer;
    protected final VelocityConfiguration configuration;
    protected final DatabaseDAO database;
    protected final MessageHandler messageHandler;
    protected final ServerRedirectHandler redirectHandler;
    protected final Resolver resolver;
    protected final String commandName;
    protected final String permission;

    protected AbstractVelocityCommand(CaldrexVelocity plugin, String commandName, String permission) {
        this.plugin = plugin;
        this.proxyServer = plugin.getProxyServer();
        this.configuration = plugin.getConfiguration();
        this.database = plugin.getDatabase();
        this.messageHandler = plugin.getMessageHandler();
        this.redirectHandler = plugin.getRedirectHandler();
        this.resolver = plugin.getResolver();
        this.commandName = commandName;
        this.permission = permission;
    }

    public String getCommandName() {
        return this.commandName;
    }

    public String getPermission() {
        return this.permission;
    }

    public void register() {
        this.proxyServer.getCommandManager().register(this.commandName, this, this.plugin.getCommandAliases(this.commandName));
    }

    public void execute(Invocation invocation) {
        CommandSource source = invocation.source();
        // One lane per player: commands of the same player run strictly one after another
        // (a spammed /login can no longer run in parallel and skip the attempt limit).
        Object laneKey = source instanceof Player player ? player.getUniqueId() : CONSOLE_LANE;

        boolean accepted = COMMAND_QUEUE.submit(laneKey, this.plugin::runAsync, () -> {
            try {
                this.executeCommand(source, invocation.arguments());
            } catch (Throwable exception) {
                this.plugin.getLogger().severe("An error occurred during processing %s command for %s"
                        .formatted(this.commandName, source.get(Identity.NAME)));
                exception.printStackTrace();
            }
        });

        if (!accepted) {
            this.plugin.getLogger().warning("Dropped %s command of %s: too many commands waiting"
                    .formatted(this.commandName, source.get(Identity.NAME)));
        }
    }

    public boolean hasPermission(Invocation invocation) {
        return this.permission == null || invocation.source().hasPermission(this.permission);
    }

    public abstract void executeCommand(CommandSource source, String[] arguments);
}
