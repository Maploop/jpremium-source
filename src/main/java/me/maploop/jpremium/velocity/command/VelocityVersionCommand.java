package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.RawCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class VelocityVersionCommand implements RawCommand {
    private final Component versionMessage;

    public VelocityVersionCommand(CaldrexVelocity plugin) {
        String version = plugin.getProxyServer().getPluginManager().getPlugin("caldrex").orElseThrow().getDescription().getVersion().orElse("<unknown>");
        String message = String.format("&8[&a&l»&8] &7Caldrex &a%s &7by &aMohammadFd", version);
        this.versionMessage = LegacyComponentSerializer.legacyAmpersand().deserialize(message);
    }

    public void execute(Invocation invocation) {
        invocation.source().sendMessage(this.versionMessage);
    }
}
