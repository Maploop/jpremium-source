package ir.mineheaven.caldrex.backend.listener;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Handshake.Client;
import com.comphenix.protocol.PacketType.Login.Server;
import com.comphenix.protocol.PacketType.Protocol;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.injector.temporary.TemporaryPlayerFactory;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import ir.mineheaven.caldrex.backend.HandshakeData;
import ir.mineheaven.caldrex.backend.PluginConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.logging.Logger;

public class ProtocolLibHandshakeListener extends PacketAdapter {
    private final Logger logger;
    private final PluginConfiguration config;
    private final HandshakeData handshakeData;

    private ProtocolLibHandshakeListener(Plugin plugin, Logger logger, PluginConfiguration config) {
        super(plugin, ListenerPriority.LOW, Client.SET_PROTOCOL);
        this.logger = logger;
        this.config = config;
        this.handshakeData = new HandshakeData(logger, config);
    }

    public static void register(Plugin plugin, Logger logger, PluginConfiguration config) {
        ProtocolLibrary.getProtocolManager().addPacketListener(new ProtocolLibHandshakeListener(plugin, logger, config));
    }

    public void onPacketReceiving(PacketEvent event) {
        PacketContainer packet = event.getPacket();
        Protocol protocol = packet.getProtocols().read(0);
        String handshake = packet.getStrings().read(0);
        if (protocol == Protocol.LOGIN) {
            HandshakeData.Result result = this.handshakeData.decode(handshake);
            if (result.isValid()) {
                packet.getStrings().write(0, result.toForwardedHostname());
            } else {
                packet.getStrings().write(0, "null");
                this.disconnectDuringHandshake(event.getPlayer());
            }
        }

    }

    private void disconnectDuringHandshake(Player player) {
        PacketContainer packet = new PacketContainer(Server.DISCONNECT);
        WrappedChatComponent message = WrappedChatComponent.fromText(this.config.getDisconnectionMessage());
        packet.getModifier().writeDefaults();
        packet.getChatComponents().write(0, message);
        ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);

        try {
            TemporaryPlayerFactory.getInjectorFromPlayer(player).disconnect(this.config.getDisconnectionMessage());
        } catch (NoClassDefFoundError error) {
            this.logger.severe("Your server probably uses an old version of ProtocolLib. Please update your ProtocolLib to version 5.0.0 or higher!");
            throw error;
        }
    }
}
