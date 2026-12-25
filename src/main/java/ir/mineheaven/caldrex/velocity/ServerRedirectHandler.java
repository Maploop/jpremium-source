package ir.mineheaven.caldrex.velocity;

import ir.mineheaven.caldrex.common.DatabaseDAO;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.text.Component;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.List;
import java.util.Objects;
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

    /** Sends the session state to the backend using the JAR's four-field wire format. */
    public void sendBackendData(CaldrexUserImpl profile, Player player) {
        ServerConnection backend = player.getCurrentServer().orElse(null);
        if (backend == null) {
            this.plugin.getLogger().warning(
                    "Could not send data to a back-end server for player %s because the player isn't connected to any server!"
                            .formatted(profile.getLastNickname()));
            return;
        }

        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        DataOutputStream fields = new DataOutputStream(payload);
        String loginState = profile.getLoginState().name();
        String captchaCode = profile.getCaptchaCode();
        String accessToken = this.config.getString("accessToken");
        String profileJson = CaldrexUtils.toBackendJson(profile);

        try {
            fields.writeUTF(Objects.requireNonNull(accessToken, "accessToken"));
            fields.writeUTF(Objects.requireNonNull(loginState, "state"));
            fields.writeUTF(Objects.requireNonNull(captchaCode, "captchaCode"));
            fields.writeUTF(Objects.requireNonNull(profileJson, "extraData"));
            backend.sendPluginMessage(CaldrexVelocity.STATE_CHANNEL, payload.toByteArray());
        } catch (Throwable exception) {
            player.disconnect(Component.text("Could not send data to a Spigot server!"));
            exception.printStackTrace();
        }
    }
}
