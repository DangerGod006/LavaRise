package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.leaderboard.LeaderboardGUI;
import com.d4nger.lavarise.leaderboard.LeaderboardHolder;
import com.d4nger.lavarise.loot.CustomItemManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

public class ProtectionListener implements Listener {

    private final DGLavaRise plugin;

    public ProtectionListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        ItemStack cursor  = event.getCursor();
        ItemStack current = event.getCurrentItem();

        // Block custom items from HELMET slot (slot 39) only.
        // All other inventory movement (shift-click to other slots, container, etc.) is freely allowed.
        if (event.getSlotType() == InventoryType.SlotType.ARMOR && event.getSlot() == 39) {
            ItemStack moving = null;
            ClickType click  = event.getClick();
            if (click == ClickType.LEFT || click == ClickType.RIGHT || click == ClickType.MIDDLE) {
                moving = (cursor != null && cursor.getType() != Material.AIR) ? cursor : null;
            } else if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
                moving = (current != null && current.getType() != Material.AIR) ? current : null;
            }
            if (moving != null && isCustomItem(moving)) {
                event.setCancelled(true);
                player.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                        .deserialize("<red>Custom items cannot be worn!</red>"));
                return;
            }
        }

        // Leaderboard GUI handling
        if (!(event.getInventory().getHolder() instanceof LeaderboardHolder)) return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        LeaderboardGUI gui = new LeaderboardGUI(plugin);

        if (gui.isGlassPane(clicked))  { gui.playGuiSound(player, "glass-click"); return; }
        if (gui.isPlayerHead(clicked)) { gui.playGuiSound(player, "head-click");  return; }
        if (gui.isStatsItem(clicked))  { gui.playGuiSound(player, "stats-click"); return; }
        if (gui.isPageInfo(clicked))   { gui.playGuiSound(player, "glass-click"); return; }

        if (gui.isCloseButton(clicked)) {
            gui.playGuiSound(player, "close-click");
            player.closeInventory();
            return;
        }

        if (gui.isNavButton(clicked)) {
            int targetPage = gui.getTargetPage(clicked);
            if (targetPage > 0) {
                gui.playGuiSound(player, "page-turn");
                player.closeInventory();
                org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) gui.open(player, targetPage);
                }, 1L);
            }
            return;
        }

        gui.playGuiSound(player, "glass-click");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getInventory().getHolder() instanceof LeaderboardHolder)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        if (!plugin.getEventManager().isRunning()) return;
        Player player = event.getPlayer();
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        int lavaY = plugin.getEventManager().getCurrentLavaY();
        org.bukkit.block.Block placed = event.getBlock();

        if (placed.getY() <= lavaY) {
            event.setCancelled(true);
            plugin.getMessageManager().sendRaw(player, "<red>You cannot place blocks in the lava zone!</red>");
            return;
        }

        if (placed.getY() <= lavaY + 2) {
            int[][] neighbors = {{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{0,-1,0}};
            for (int[] d : neighbors) {
                org.bukkit.block.Block neighbor = placed.getRelative(d[0], d[1], d[2]);
                if (neighbor.getType() == Material.LAVA) {
                    event.setCancelled(true);
                    plugin.getMessageManager().sendRaw(player, "<red>You cannot place blocks next to lava!</red>");
                    return;
                }
            }
        }
    }

    private boolean isCustomItem(ItemStack item) {
        return CustomItemManager.isBridge(plugin, item)
                || CustomItemManager.isPlatform(plugin, item)
                || CustomItemManager.isGrapple(plugin, item)
                || CustomItemManager.isSpeedBoost(plugin, item);
    }
}
