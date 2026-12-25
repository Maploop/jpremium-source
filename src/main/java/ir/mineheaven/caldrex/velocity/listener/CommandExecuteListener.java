package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.velocity.VelocityConfiguration;
import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.command.CommandExecuteEvent.CommandResult;
import com.velocitypowered.api.proxy.Player;

import java.util.List;

public class CommandExecuteListener {
    private final VelocityConfiguration configuration;

    public CommandExecuteListener(CaldrexVelocity plugin) {
        this.configuration = plugin.getConfiguration();
    }

    @Subscribe
    public void onCommandExecute(CommandExecuteEvent event) {
        if (event.getCommandSource() instanceof Player player) {
            CaldrexUserImpl profile = SessionCache.fromUUID(player.getUniqueId()).orElse(null);
            if (profile == null) {
                event.setResult(CommandResult.denied());
            } else if (!profile.isLogged()) {
                List<String> allowedCommands = configuration.getStringList("logoutUserCommands");
                String command = event.getCommand().split(" ")[0];
                if (allowedCommands.stream().noneMatch(command::equalsIgnoreCase)) {
                    event.setResult(CommandResult.denied());
                }
            }
        }
    }
}
