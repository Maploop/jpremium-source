package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.PlayerUUIDType;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.proxy.api.resolver.Profile;
import ir.mineheaven.caldrex.proxy.api.resolver.ResolverException;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import java.time.Instant;
import java.util.UUID;

/** Resolves a premium identity and attaches it to the selected profile. */
public class ForcePremiumCommand extends AbstractVelocityForceCommand {

    public ForcePremiumCommand(CaldrexVelocity plugin) {
        super(plugin, "forcePremium");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        PlayerUUIDType uuidType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");

        if (!uuidType.supportsAccountTypeChanges()) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorFeatureDisabled");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorUserAlreadyPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorUserNotRegistered");
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(sender, "forcePremiumErrorSecondFactorActivated");
        } else {
            String nickname = user.getLastNickname();

            UUID uuid;

            try {
                uuid = this.resolver.fetchProfile(nickname).map(Profile::id).orElse(null);
            } catch (ResolverException resolverexception) {
                this.messageHandler.sendMessage(sender, "forcePremiumErrorServersDown");
                return;
            }

            if (uuid == null) {
                this.messageHandler.sendMessage(sender, "forcePremiumErrorUserNotPremium");
            } else {
                CaldrexUserImpl target = this.database.fetchUserProfileByPremiumId(uuid).orElse(null);

                if (target != null) {
                    this.messageHandler.sendMessage(sender, "forcePremiumErrorUserAlreadyExists");
                } else {
                    user.setPremiumId(uuid);
                    user.setVerificationToken(null);
                    user.setSessionExpires(null);
                    this.messageHandler.sendMessage(sender, "forcePremiumSuccessPremiumTurnedOn");
                    this.messageHandler.disconnect(user, "premiumSuccessPremiumTurnedOn");
                    this.database.updateUser(user);
                    this.plugin.fireEventAsync(new UserEvent.Premium(user, sender));
                }
            }
        }
    }
}
