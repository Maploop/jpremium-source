package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

public abstract class AbstractVelocityPlayerCommand extends AbstractVelocityCommand {
    private final Component playerOnlyMessage;

    protected AbstractVelocityPlayerCommand(CaldrexVelocity plugin, String commandName) {
        super(plugin, commandName, null);
        this.playerOnlyMessage = LegacyComponentSerializer.legacyAmpersand().deserialize("&cThat command can be only executed by a player! Alternative command: /force" + this.commandName.toLowerCase(Locale.ROOT));
    }

    public void executeCommand(CommandSource source, String[] arguments) {
        if (source instanceof Player player) {
            UUID playerUuid = player.getUniqueId();
            this.plugin.getSessionCache();
            Optional<CaldrexUserImpl> result = SessionCache.fromUUID(playerUuid);
            if (result.isEmpty()) {
                this.plugin.getSessionCache();
                result = SessionCache.fromUsername(player.getUsername());
            }

            if (result.isEmpty()) {
                Logger logger = this.plugin.getLogger();
                String commandName = this.getCommandName();
                logger.warning("[CmdPlayer] Could not execute command " + commandName + " for player " + player.getUsername() + " UUID=" + playerUuid + " due to missing user in SessionCache!");
                return;
            }

            Logger logger = this.plugin.getLogger();
            String commandName = this.getCommandName();
            logger.info("[CmdPlayer] Executing " + commandName + " for " + player.getUsername() + " UUID=" + playerUuid + " state=" + result.get().getLoginState());
            this.executeForPlayer(player, result.get(), arguments);
        } else {
            source.sendMessage(this.playerOnlyMessage);
        }

    }

    /**
     * Checks the current password under the same per-address limit as /login.
     *
     * @return true when the command must stop (wrong password, or the address has no attempts left)
     */
    protected boolean rejectPassword(Player player, CaldrexUserImpl user, String password, String wrongPasswordKey) {
        int maxTries = this.configuration.getInt("maximumLoginTriesBeforeDisconnection");
        String address = player.getRemoteAddress().getAddress().getHostAddress();
        if (maxTries > 0 && !ir.mineheaven.caldrex.common.SessionCache.tryReserveAddressAttempt(address, maxTries)) {
            this.messageHandler.disconnect(user, "loginErrorAddressBanned");
            return true;
        }

        Boolean valid = null;
        try {
            valid = ir.mineheaven.caldrex.common.PasswordHashing.check(password, user.getHashedPassword());
        } finally {
            if (maxTries > 0) {
                if (valid != null && !valid) {
                    ir.mineheaven.caldrex.common.SessionCache.commitAddressAttempt(address);
                } else {
                    ir.mineheaven.caldrex.common.SessionCache.releaseAddressAttempt(address);
                }
            }
        }

        if (!valid) {
            this.messageHandler.sendMessage(user, wrongPasswordKey);
        }
        return !valid;
    }

    protected void runWithConfirmation(CaldrexUserImpl user, String messageKey, Runnable task) {
        if (this.configuration.getBoolean("riskyCommandsConfirmation")) {
            this.messageHandler.sendMessage(user, messageKey);
            user.setPendingConfirmation(task);
        } else {
            task.run();
        }

    }

    public abstract void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments);
}
