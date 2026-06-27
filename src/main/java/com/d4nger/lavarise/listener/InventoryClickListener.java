package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.loot.CustomItemManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/**
 * Prevents custom items from being equipped in armor slots.
 * Custom items (Bridge, Platform, Grapple, SpeedBoost) are player heads
 * but should NOT be wearable as helmets.
 */
public class InventoryClickListener implements Listener {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public InventoryClickListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        // Only handle player inventory clicks
        if (!(event.getWhoClicked() instanceof org.bukkit.entity.Player player)) return;

        ItemStack cursor = event.getCursor();
        ItemStack currentItem = event.getCurrentItem();

        // Check if clicking on armor slot (helmet slot = slot 39 in inventory)
        InventoryType.SlotType slotType = event.getSlotType();
        boolean isArmorSlot = slotType == InventoryType.SlotType.ARMOR;

        // Check if it's the helmet slot specifically (slot 5 in crafting view, 39 in inventory)
        int rawSlot = event.getRawSlot();
        boolean isHelmetSlot = false;
        
        if (event.getInventory().getType() == InventoryType.CRAFTING) {
            // In player inventory, helmet is at slot 5 (0-3 hotbar, 5-8 armor)
            isHelmetSlot = (rawSlot == 5);
        } else if (event.getInventory().getType() == InventoryType.PLAYER) {
            // In full player inventory view, helmet is at slot 39
            isHelmetSlot = (rawSlot == 39);
        }

        // If clicking on armor slot with custom item, prevent it
        if (isArmorSlot || isHelmetSlot) {
            // Check cursor item (item being dragged/placed)
            if (cursor != null && isCustomItem(cursor)) {
                event.setCancelled(true);
                plugin.getMessageManager().sendRaw(player, 
                    "<red>❌ Custom items cannot be equipped as armor!</red>");
                player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
                return;
            }
        }

        // Check shift-clicking items into armor slots
        if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            if (currentItem != null && isCustomItem(currentItem)) {
                // Check if shift-clicking would go to armor slot
                // When shift-clicking from inventory, helmets go to armor if available
                event.setCancelled(true);
                plugin.getMessageManager().sendRaw(player, 
                    "<red>❌ Custom items cannot be equipped as armor!</red>");
                player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
            }
        }

        // Prevent number key swapping to helmet slot
        if (event.getClick() == ClickType.NUMBER_KEY) {
            int hotbarSlot = event.getHotbarButton();
            if (hotbarSlot >= 0 && hotbarSlot <= 8) {
                ItemStack hotbarItem = player.getInventory().getItem(hotbarSlot);
                if (hotbarItem != null && isCustomItem(hotbarItem)) {
                    // Check if currently hovering over helmet slot
                    if (isHelmetSlot) {
                        event.setCancelled(true);
                        plugin.getMessageManager().sendRaw(player, 
                            "<red>❌ Custom items cannot be equipped as armor!</red>");
                        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
                    }
                }
            }
        }

        // Prevent drag-clicking custom items into helmet slot
        if (event.getAction() == InventoryAction.PLACE_ALL || 
            event.getAction() == InventoryAction.PLACE_ONE ||
            event.getAction() == InventoryAction.PLACE_SOME) {
            if (cursor != null && isCustomItem(cursor) && isHelmetSlot) {
                event.setCancelled(true);
                plugin.getMessageManager().sendRaw(player, 
                    "<red>❌ Custom items cannot be equipped as armor!</red>");
                player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
            }
        }
    }

    /**
     * Check if an item is a custom LavaRise item
     */
    private boolean isCustomItem(ItemStack item) {
        return CustomItemManager.isBridge(plugin, item) ||
               CustomItemManager.isPlatform(plugin, item) ||
               CustomItemManager.isGrapple(plugin, item) ||
               CustomItemManager.isSpeedBoost(plugin, item);
    }
}
