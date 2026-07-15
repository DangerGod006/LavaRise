package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.loot.CustomItemManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/InventoryClickListener.class */
public class InventoryClickListener implements Listener {
    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public InventoryClickListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        int hotbarSlot;
        ItemStack hotbarItem;
        CommandSender whoClicked = event.getWhoClicked();
        if (whoClicked instanceof Player) {
            CommandSender commandSender = (Player) whoClicked;
            ItemStack cursor = event.getCursor();
            ItemStack currentItem = event.getCurrentItem();
            InventoryType.SlotType slotType = event.getSlotType();
            boolean isArmorSlot = slotType == InventoryType.SlotType.ARMOR;
            int rawSlot = event.getRawSlot();
            boolean isHelmetSlot = false;
            if (event.getInventory().getType() == InventoryType.CRAFTING) {
                isHelmetSlot = rawSlot == 5;
            } else if (event.getInventory().getType() == InventoryType.PLAYER) {
                isHelmetSlot = rawSlot == 39;
            }
            if ((isArmorSlot || isHelmetSlot) && cursor != null && isCustomItem(cursor)) {
                event.setCancelled(true);
                this.plugin.getMessageManager().sendRaw(commandSender, "<red>❌ Custom items cannot be equipped as armor!</red>");
                commandSender.playSound(commandSender.getLocation(), Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
                return;
            }
            if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && currentItem != null && isCustomItem(currentItem)) {
                event.setCancelled(true);
                this.plugin.getMessageManager().sendRaw(commandSender, "<red>❌ Custom items cannot be equipped as armor!</red>");
                commandSender.playSound(commandSender.getLocation(), Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
            }
            if (event.getClick() == ClickType.NUMBER_KEY && (hotbarSlot = event.getHotbarButton()) >= 0 && hotbarSlot <= 8 && (hotbarItem = commandSender.getInventory().getItem(hotbarSlot)) != null && isCustomItem(hotbarItem) && isHelmetSlot) {
                event.setCancelled(true);
                this.plugin.getMessageManager().sendRaw(commandSender, "<red>❌ Custom items cannot be equipped as armor!</red>");
                commandSender.playSound(commandSender.getLocation(), Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
            }
            if ((event.getAction() == InventoryAction.PLACE_ALL || event.getAction() == InventoryAction.PLACE_ONE || event.getAction() == InventoryAction.PLACE_SOME) && cursor != null && isCustomItem(cursor) && isHelmetSlot) {
                event.setCancelled(true);
                this.plugin.getMessageManager().sendRaw(commandSender, "<red>❌ Custom items cannot be equipped as armor!</red>");
                commandSender.playSound(commandSender.getLocation(), Sound.BLOCK_METAL_PLACE, 1.0f, 0.5f);
            }
        }
    }

    private boolean isCustomItem(ItemStack item) {
        return CustomItemManager.isBridge(this.plugin, item) || CustomItemManager.isPlatform(this.plugin, item) || CustomItemManager.isGrapple(this.plugin, item) || CustomItemManager.isSpeedBoost(this.plugin, item) || CustomItemManager.isClutchTotem(this.plugin, item);
    }
}
