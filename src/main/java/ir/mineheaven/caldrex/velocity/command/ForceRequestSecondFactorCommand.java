package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.ClickEvent.Action;

/** Creates credentials for the existing second-factor enrollment flow. */
public class ForceRequestSecondFactorCommand extends AbstractVelocityForceCommand {

    public ForceRequestSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "forceRequestSecondFactor");
    }

    public void executeForTarget(CommandSource sender, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 1) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUserNotExist");
        } else if (user.isBedrock()) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUserNotRegistered");
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorErrorUserHasAlreadySecondFactor");
        } else {
            GoogleAuthenticatorKey credentials = this.plugin.getGoogleAuthenticator().createCredentials();

            user.setPendingSecondFactorSecret(credentials.getKey());
            String serverName = this.configuration.getString("serverName");
            String enrollmentUri = ir.mineheaven.caldrex.common.SecondFactorUri.build(serverName, user.getLastNickname(), credentials.getKey());
            Player player = this.plugin.findPlayer(user);

            if (player != null) {
                // Unless disabled in configuration.yml, the QR code is rendered by an external service (the URI is sent there).
                if (!this.configuration.getBoolean("secondFactorDisableQrCodeLink")) {
                    String qrCodeUrl = ir.mineheaven.caldrex.common.SecondFactorUri.qrCodeUrl(enrollmentUri);
                    Component enrollmentMessage = this.messageHandler.buildComponent("requestSecondFactorSuccessSecondFactorRequested", "").clickEvent(ClickEvent.clickEvent(Action.OPEN_URL, qrCodeUrl));

                    player.sendMessage(enrollmentMessage);
                }

                Component manualSecretMessage = this.messageHandler.buildManualSecretComponent(credentials.getKey());
                if (manualSecretMessage != null) {
                    player.sendMessage(manualSecretMessage);
                }
            }

            this.messageHandler.sendMessage(sender, "forceRequestSecondFactorSuccessSecondFactorRequested");
            this.plugin.fireEventAsync(new UserEvent.RequestSecondFactor(user, sender));
        }
    }
}
