package me.maploop.jpremium.velocity.listener;

import me.maploop.jpremium.velocity.VelocityConfiguration;
import me.maploop.jpremium.common.SessionCache;
import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.velocity.CaldrexVelocity;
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
