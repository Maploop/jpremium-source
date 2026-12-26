package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PasswordHashing;
import me.maploop.jpremium.common.RegistrationService;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;

import java.time.Instant;

public class ForceRegisterCommand extends AbstractVelocityForceCommand {
    public ForceRegisterCommand(CaldrexVelocity plugin) {
        super(plugin, "forceRegister");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(source, "forceRegisterErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceRegisterErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(source, "forceRegisterErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceRegisterErrorUserPremium");
        } else if (user.isRegistered()) {
            this.messageHandler.sendMessage(source, "forceRegisterErrorUserAlreadyRegistered");
        } else if (this.rejectWeakPassword(source, user, arguments[1])) {
            return;
        } else {
            int automaticSessionTime = this.configuration.getInt("automaticSessionTime");
            PasswordHashing.HashAlgorithm passwordHashingAlgorithm = this.configuration.getEnum(PasswordHashing.HashAlgorithm.class, "passwordHashingAlgorithm");
            String hashedPassword = PasswordHashing.hash(passwordHashingAlgorithm, arguments[1]);
            user.setHashedPassword(hashedPassword);
            Player player = this.plugin.findPlayer(user);
            if (player != null) {
                Instant now = Instant.now();
                String remoteAddress = player.getRemoteAddress().getAddress().getHostAddress();
                RegistrationService.markRegistered(user, remoteAddress, now, automaticSessionTime, true);

                this.messageHandler.clearActionBar(user);
                this.messageHandler.removeBossBar(user);
                this.messageHandler.sendTitle(user, "registerSuccessRegistered");
                this.redirectHandler.redirectToMainServer(user);
                if (user.hasSession()) {
                    this.plugin.fireEventAsync((Object) (new UserEvent.StartSession(user, player)));
                }
            }

            this.messageHandler.sendMessage(source, "forceRegisterSuccessRegistered");
            this.database.updateUser(user);
            this.plugin.fireEventAsync((Object) (new UserEvent.Register(user, source)));
        }

    }
}
