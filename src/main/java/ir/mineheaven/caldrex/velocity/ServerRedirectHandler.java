package ir.mineheaven.caldrex.velocity;

import ir.mineheaven.caldrex.common.DatabaseDAO;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ServerRedirectHandler {
    private final CaldrexVelocity plugin;
    private final ProxyServer proxyServer;
    private final VelocityConfiguration config;
    private final DatabaseDAO database;
    private final MessageHandler messages;

    public ServerRedirectHandler(CaldrexVelocity plugin) {
        this.proxyServer = plugin.getProxyServer();
        this.config = plugin.getConfiguration();
        this.database = plugin.getDatabase();
        this.messages = plugin.getMessageHandler();
        this.plugin = plugin;
    }

    public RegisteredServer getRandomServer(List<String> serverNames) {
        if (serverNames.isEmpty()) {
            return null;
        } else {
            RegisteredServer selected = null;

            while (selected == null && !serverNames.isEmpty()) {
                int index = ThreadLocalRandom.current().nextInt(serverNames.size());
                selected = this.proxyServer.getServer(serverNames.get(index)).orElse(null);
                serverNames.remove(index);
            }

            return selected;
        }
    }

    public void redirectToMainServer(CaldrexUserImpl user) {
        Player online = this.plugin.findPlayer(user);
        if (online == null) {
            return;
        }

        if (user.hasLastServer() && this.config.getBoolean("lastServerRedirection")) {
            RegisteredServer lastServer = this.proxyServer.getServer(user.getLastServer()).orElse(null);
            user.setLastServer(null);
            if (lastServer != null) {
                user.setRedirectingToLastServer(true);
                online.createConnectionRequest(lastServer).fireAndForget();
                return;
            }
        }

        List mainServers = this.config.getStringList("mainServerNames");
        if (!mainServers.isEmpty()) {
            if (online != null && online.getCurrentServer().map(connection -> !mainServers.contains(connection.getServerInfo().getName())).orElse(false)) {
                RegisteredServer target = this.getRandomServer(mainServers);
                if (target != null) {
                    online.createConnectionRequest(target).fireAndForget();
                }
            }
        }

    }

    public RegisteredServer determineInitialServer(CaldrexUserImpl user) {
        List limboServers = this.config.getStringList("limboServerNames");
        List mainServers = this.config.getStringList("mainServerNames");
        if (user.isLogged()) {
            if (user.hasLastServer() && this.config.getBoolean("lastServerRedirection")) {
                RegisteredServer lastServer = this.proxyServer.getServer(user.getLastServer()).orElse(null);
                user.setLastServer(null);
                this.plugin.runAsync(() -> this.database.updateUser(user));
                if (lastServer != null) {
                    user.setRedirectingToLastServer(true);
                    return lastServer;
                }
            }

            return mainServers.isEmpty() ? null : this.getRandomServer(mainServers);
        } else {
            return limboServers.isEmpty() ? null : this.getRandomServer(limboServers);
        }
    }
}
