package ir.mineheaven.caldrex.backend.listener;

import ir.mineheaven.caldrex.backend.PluginConfiguration;
import ir.mineheaven.caldrex.backend.SessionManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent.Result;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;

import java.util.Objects;
import java.util.Optional;

public class PlayerSessionListener implements Listener {
    private final SessionManager sessionManager;
    private final PluginConfiguration configuration;
    private final ItemStack captchaItem;

    public PlayerSessionListener(SessionManager sessionManager, PluginConfiguration configuration, ItemStack captchaItem) {
        this.sessionManager = sessionManager;
        this.configuration = configuration;
        this.captchaItem = captchaItem;
    }

    @EventHandler(
            priority = EventPriority.LOWEST
    )
    public void createSessionOnLogin(PlayerLoginEvent event) {
        this.sessionManager.add(SessionManager.PlayerSessionData.forPlayer(event.getPlayer()));
    }

    @EventHandler(
            priority = EventPriority.MONITOR
    )
    public void removeSessionOnDeniedLogin(PlayerLoginEvent event) {
        if (!event.getResult().equals(Result.ALLOWED)) {
            Optional<SessionManager.PlayerSessionData> session = this.sessionManager.find(event.getPlayer().getUniqueId());
            session.ifPresent(this.sessionManager::remove);
        }

    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        String[] spawn = this.configuration.getSpawnLocation().split("/");
        if (Objects.equals(spawn.length, 6)) {
            event.getPlayer().teleport(new Location(Bukkit.getWorld(spawn[0]), Double.parseDouble(spawn[1]), Double.parseDouble(spawn[2]), Double.parseDouble(spawn[3]), Float.parseFloat(spawn[4]), Float.parseFloat(spawn[5])));
        }

    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        this.restoreMovementSpeed(player);
        this.removeBlindness(player);
        this.removeCaptchaItem(player);
        Optional<SessionManager.PlayerSessionData> session = this.sessionManager.find(player.getUniqueId());
        session.ifPresent(this.sessionManager::remove);
    }

    private void restoreMovementSpeed(Player player) {
        if (this.configuration.isMovementRestricted()) {
            player.setWalkSpeed(0.2F);
            player.setFlySpeed(0.1F);
        }

    }

    private void removeBlindness(Player player) {
        if (this.configuration.isBlindnessEnabled()) {
            player.removePotionEffect(PotionEffectType.BLINDNESS);
        }

    }

    private void removeCaptchaItem(Player player) {
        int slot = this.configuration.getCaptchaMapSlot();
        if (slot >= 0) {
            PlayerInventory inventory = player.getInventory();
            ItemStack item = inventory.getItem(slot);
            if (item != null && item.equals(this.captchaItem)) {
                inventory.setItem(slot, new ItemStack(Material.AIR));
            }
        }

    }
}
