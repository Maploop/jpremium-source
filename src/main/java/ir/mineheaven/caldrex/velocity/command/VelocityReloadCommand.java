package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.RawCommand;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.io.IOException;

public class VelocityReloadCommand implements RawCommand {
    private final CaldrexVelocity plugin;

    public VelocityReloadCommand(CaldrexVelocity plugin) {
        this.plugin = plugin;
    }

    public void execute(Invocation invocation) {
        try {
            this.plugin.getConfiguration().load();
            this.plugin.getMessages().load();
            this.plugin.loadBlockedPasswords();
            this.plugin.loadRecoveryEmailTemplate();
            if (this.plugin.checkInitialConfiguration()) {
                invocation.source().sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                        "&8[&a&l»&8] &7Caldrex configuration files have been reloaded! Please notice that some features require server re-join or server restart to reload!"));
            }
        } catch (IOException exception) {
            invocation.source().sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize(
                    "&8[&c&l»&8] &7Could not reload Caldrex configuration files! Please go to the BungeeCord console for more information!"));
            exception.printStackTrace();
        }
    }

    public boolean hasPermission(Invocation invocation) {
        return invocation.source().hasPermission("caldrex.command.reload");
    }
}
