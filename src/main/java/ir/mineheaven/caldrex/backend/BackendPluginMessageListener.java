package ir.mineheaven.caldrex.backend;

import ir.mineheaven.caldrex.common.Base64Util;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.logging.Logger;

/** Applies a proxy session update received on the backend plugin channel. */
public class BackendPluginMessageListener implements PluginMessageListener {
    private static final String MSG_UNEXPECTED_ERROR = "An unexpected error occurred! Please join to the server again! If the error still occur, please contact with the staff!";
    private static final String LOG_DECODE_EXCEPTION = "An unexpected exception occurred during decoding the plugin channel message from %s connection!";
    private static final String LOG_INVALID_TOKEN = "The server received an incorrect access token (%s) from %s connection!";
    private final Logger logger;
    private final SessionManager sessions;
    private final PluginConfiguration configuration;
    private final ItemStack captchaMap;

    public BackendPluginMessageListener(Logger logger, SessionManager sessions, PluginConfiguration configuration, ItemStack captchaMap) {
        this.logger = logger;
        this.sessions = sessions;
        this.configuration = configuration;
        this.captchaMap = captchaMap;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] payload) {
        try {
            applySessionUpdate(player, payload);
        } catch (Throwable exception) {
            kickAndWarn(player, LOG_DECODE_EXCEPTION, player.getName());
            exception.printStackTrace();
        }
    }

    private void applySessionUpdate(Player player, byte[] payload) throws IOException {
        DataInputStream update = new DataInputStream(new ByteArrayInputStream(payload));

        // The wire format is four consecutive UTF fields in proxy serialization order.
        String expectedAccessToken = this.configuration.getAccessToken();
        String accessToken = update.readUTF();
        String loginState = update.readUTF();
        String captchaCode = update.readUTF();
        String profileJson = update.readUTF();

        if (!expectedAccessToken.equals(accessToken)) {
            kickAndWarn(player, LOG_INVALID_TOKEN, Base64Util.encodeUtf8(accessToken), player.getName());
            return;
        }

        SessionManager.PlayerSessionData session = this.sessions.find(player.getUniqueId())
                .orElseThrow(() -> new NullPointerException("A user object is not exist!"));
        session.setLoginState(CaldrexUserImpl.LoginState.valueOf(loginState));
        session.setCaptchaCode(captchaCode);
        session.setProfileJson(profileJson);
        applyMovementRestrictions(player, session.getLoginState());
        applyBlindnessEffect(player, session.getLoginState());
        updateRegistrationItem(player, session.getLoginState());
    }

    private void kickAndWarn(Player player, String format, Object... arguments) {
        player.kickPlayer(MSG_UNEXPECTED_ERROR);
        this.logger.warning(String.format(format, arguments));
        this.sessions.find(player.getUniqueId()).ifPresent(this.sessions::remove);
    }

    private void applyMovementRestrictions(Player player, CaldrexUserImpl.LoginState loginState) {
        if (this.configuration.isMovementRestricted()) {
            player.setWalkSpeed(loginState.isAuthenticated() ? 0.2F : 0.0F);
            player.setFlySpeed(loginState.isAuthenticated() ? 0.1F : 0.0F);
        }

    }

    private void applyBlindnessEffect(Player player, CaldrexUserImpl.LoginState loginState) {
        if (this.configuration.isBlindnessEnabled()) {
            if (loginState.isAuthenticated()) {
                player.removePotionEffect(PotionEffectType.BLINDNESS);
            } else {
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 50000, 1));
            }
        }

    }

    private void updateRegistrationItem(Player player, CaldrexUserImpl.LoginState loginState) {
        int captchaMapSlot = this.configuration.getCaptchaMapSlot();
        if (captchaMapSlot >= 0) {
            PlayerInventory inventory = player.getInventory();
            ItemStack currentItem = inventory.getItem(captchaMapSlot);
            if (loginState.equals(CaldrexUserImpl.LoginState.UNREGISTERED)) {
                inventory.setItem(captchaMapSlot, this.captchaMap);
                inventory.setHeldItemSlot(captchaMapSlot);
            } else if (currentItem != null && currentItem.equals(this.captchaMap)) {
                inventory.setItem(captchaMapSlot, new ItemStack(Material.AIR));
            }
        }

    }
}
