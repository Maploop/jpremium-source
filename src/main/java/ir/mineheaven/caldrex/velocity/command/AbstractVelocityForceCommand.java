package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ConsoleCommandSource;
import com.velocitypowered.api.proxy.Player;

import java.util.Optional;
import java.util.UUID;

public abstract class AbstractVelocityForceCommand extends AbstractVelocityCommand {
    protected AbstractVelocityForceCommand(CaldrexVelocity plugin, String commandName) {
        super(plugin, commandName, "caldrex.command." + commandName);
    }

    public void executeCommand(CommandSource source, String[] arguments) {
        if (arguments.length < 1) {
            this.executeForTarget(source, null, arguments);
        } else {
            try {
                String target = arguments[0];
                Optional<UUID> targetUuid = CaldrexUtils.trimmedToUuidOptional(target);
                Optional<CaldrexUserImpl> result;
                if (targetUuid.isPresent()) {
                    Optional<Player> onlinePlayer = this.proxyServer.getPlayer(targetUuid.get());
                    Optional<CaldrexUserImpl> profile;
                    if (onlinePlayer.isEmpty()) {
                        profile = this.database.fetchUserProfileByUniqueId(targetUuid.get());
                    } else {
                        this.plugin.getSessionCache();
                        profile = SessionCache.fromUUID(targetUuid.get());
                    }

                    result = profile;
                } else {
                    Optional<Player> onlinePlayer = this.proxyServer.getPlayer(target);
                    Optional<CaldrexUserImpl> profile;
                    if (onlinePlayer.isEmpty()) {
                        profile = this.database.fetchUserProfileByNickname(target);
                    } else {
                        this.plugin.getSessionCache();
                        profile = SessionCache.fromUUID(onlinePlayer.get().getUniqueId());
                    }

                    result = profile;
                }

                if (result.isPresent() && this.isNonConsoleSource(source) && this.isProtectedAccount(result.get())) {
                    this.messageHandler.sendMessage(source, "forceForbiddenProtectedAccount");
                    return;
                }

                this.executeForTarget(source, result.orElse(null), arguments);
            } catch (Throwable throwable) {
                throwable.printStackTrace();
            }
        }

    }

    protected boolean isNonConsoleSource(CommandSource source) {
        return !(source instanceof ConsoleCommandSource);
    }

    protected boolean isProtectedAccount(CaldrexUserImpl user) {
        return this.configuration.getStringList("protectedAccounts").contains(user.getUniqueId().toString());
    }

    /** Runs this operation for a profile through the plugin API, with no command sender. */
    public void executeForProfile(CaldrexUserImpl profile, String... arguments) {
        this.executeForTarget(null, profile, CaldrexUtils.prependArgument(arguments, profile.getLastNickname()));
    }

    public abstract void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments);

    /** Applies the player password rules to a password set by an administrator; tells the sender why it was refused. */
    protected boolean rejectWeakPassword(CommandSource sender, ir.mineheaven.caldrex.common.CaldrexUserImpl user, String password) {
        ir.mineheaven.caldrex.common.PasswordPolicy.Violation violation = ir.mineheaven.caldrex.common.PasswordPolicy.validate(
                password, this.configuration.getString("safePasswordPattern"), user.getLastNickname(), this.plugin.getBlockedPasswords());
        if (violation == null) {
            return false;
        }
        this.messageHandler.sendMessage(sender, switch (violation) {
            case UNSAFE_PATTERN -> "forcePasswordErrorUnsafePassword";
            case CONTAINS_NICKNAME -> "forcePasswordErrorContainsNickname";
            case BLOCKED -> "forcePasswordErrorTooWeak";
        });
        return true;
    }
}
