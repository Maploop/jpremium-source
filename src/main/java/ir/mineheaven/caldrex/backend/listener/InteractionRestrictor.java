package ir.mineheaven.caldrex.backend.listener;

import ir.mineheaven.caldrex.backend.SessionManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.*;

public class InteractionRestrictor {
    private InteractionRestrictor() {
        throw new AssertionError();
    }

    public static class GeneralInteraction extends AbstractInteractionRestrictor {
        public GeneralInteraction(SessionManager sessionManager) {
            super(sessionManager);
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onBlockBreak(BlockBreakEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onBlockPlace(BlockPlaceEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onEntityDamage(EntityDamageEvent event) {
            this.cancelIfRestricted(event, event.getEntity());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
            this.cancelIfRestricted(event, event.getDamager());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onEntityTargetLivingEntity(EntityTargetLivingEntityEvent event) {
            this.cancelIfRestricted(event, event.getTarget());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onFoodLevelChange(FoodLevelChangeEvent event) {
            this.cancelIfRestricted(event, event.getEntity());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onInventoryOpen(InventoryOpenEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onInventoryClick(InventoryClickEvent event) {
            this.cancelIfRestricted(event, event.getWhoClicked());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerInteract(PlayerInteractEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerItemHeld(PlayerItemHeldEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerDropItem(PlayerDropItemEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerPickupItem(PlayerPickupItemEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }
    }

    public static class ItemSwap extends AbstractInteractionRestrictor {
        public ItemSwap(SessionManager sessionManager) {
            super(sessionManager);
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
            this.cancelIfRestricted(event, event.getPlayer());
        }

        @EventHandler(
                priority = EventPriority.HIGH,
                ignoreCancelled = true
        )
        public void onEntityToggleGlide(EntityToggleGlideEvent event) {
            this.cancelIfRestricted(event, event.getEntity());
        }
    }
}
