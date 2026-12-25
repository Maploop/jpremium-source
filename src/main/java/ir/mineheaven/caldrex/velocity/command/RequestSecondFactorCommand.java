package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.ClickEvent.Action;

/** Creates credentials for the existing second-factor enrollment flow. */
public class RequestSecondFactorCommand extends AbstractVelocityPlayerCommand {

    public RequestSecondFactorCommand(CaldrexVelocity plugin) {
        super(plugin, "requestSecondFactor");
    }

    public void executeForPlayer(Player player, CaldrexUserImpl user, String[] arguments) {
        if (user.isBedrock()) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUserBedrock");
        } else if (user.isPremium()) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUserPremium");
        } else if (!user.isRegistered()) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUserNotRegistered");
        } else if (!user.isLogged()) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUserNotLogged");
        } else if (user.hasVerificationToken()) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUserHasAlreadySecondFactor");
        } else if (arguments.length != 0) {
            this.messageHandler.sendMessage(user, "requestSecondFactorErrorUsage");
        } else {
            GoogleAuthenticatorKey credentials = this.plugin.getGoogleAuthenticator().createCredentials();

            user.setPendingSecondFactorSecret(credentials.getKey());
            String serverName = this.configuration.getString("serverName");
            String enrollmentUri = ir.mineheaven.caldrex.common.SecondFactorUri.build(serverName, player.getUsername(), credentials.getKey());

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

            this.plugin.fireEventAsync(new UserEvent.RequestSecondFactor(user, player));
        }
    }
}
