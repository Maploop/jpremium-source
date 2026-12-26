package me.maploop.jpremium.velocity.command;

import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.common.PlayerUUIDType;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import me.maploop.jpremium.proxy.api.resolver.Profile;
import me.maploop.jpremium.proxy.api.resolver.ResolverException;
import me.maploop.jpremium.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;

import java.util.UUID;

public class PremiumCommand extends AbstractVelocityPlayerCommand {
    public PremiumCommand(CaldrexVelocity plugin) {
        super(plugin, "premium");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        PlayerUUIDType uniqueIdsType = this.configuration.getEnum(PlayerUUIDType.class, "uniqueIdsType");
        if (!uniqueIdsType.supportsAccountTypeChanges()) {
            this.messageHandler.sendMessage(user, "premiumErrorFeatureDisabled");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "premiumErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "premiumErrorUserAlreadyPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "premiumErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "premiumErrorUserNotLogged");
        } else if (arguments.length != 1) {
            this.messageHandler.sendMessage(user, "premiumErrorUsage");
        } else if (this.rejectPassword(player, user, arguments[0], "premiumErrorWrongPassword")) {
            return;
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "premiumErrorSecondFactorActivated");
        } else {
            UUID uniqueId;
            try {
                uniqueId = this.resolver.fetchProfile(player.getUsername()).map(Profile::id).orElse(null);
            } catch (ResolverException exception) {
                this.messageHandler.sendMessage(user, "premiumErrorServersDown");
                return;
            }

            if (uniqueId == null) {
                this.messageHandler.sendMessage(user, "premiumErrorUserNotPremium");
            } else {
                CaldrexUserImpl existingUser = this.database.fetchUserProfileByPremiumId(uniqueId).orElse(null);
                if (existingUser != null) {
                    this.messageHandler.sendMessage(user, "premiumErrorUserAlreadyExists");
                } else {
                    this.runWithConfirmation(user, "premiumConfirmation", () -> {
                        // Another profile may have taken this premium id while the confirmation was pending.
                        if (this.database.fetchUserProfileByPremiumId(uniqueId).isPresent()) {
                            this.messageHandler.sendMessage(user, "premiumErrorUserAlreadyExists");
                            return;
                        }
                        user.setPremiumId(uniqueId);
                        user.setVerificationToken(null);
                        user.setSessionExpires(null);
                        this.messageHandler.disconnect(user, "premiumSuccessPremiumTurnedOn");
                        this.database.updateUser(user);
                        this.plugin.fireEventAsync((Object) (new UserEvent.Premium(user, player)));
                    });
                }
            }
        }

    }
}
