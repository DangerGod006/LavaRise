package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.leaderboard.LeaderboardGUI;
import com.d4nger.lavarise.leaderboard.LeaderboardHolder;
import com.d4nger.lavarise.loot.CustomItemManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/ProtectionListener.class */
public class ProtectionListener implements Listener {
    private final DGLavaRise plugin;

    public ProtectionListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        Player whoClicked = event.getWhoClicked();
        if (whoClicked instanceof Player) {
            Player player = whoClicked;
            ItemStack cursor = event.getCursor();
            ItemStack current = event.getCurrentItem();
            if (event.getSlotType() == InventoryType.SlotType.ARMOR && event.getSlot() == 39) {
                ItemStack moving = null;
                ClickType click = event.getClick();
                if (click == ClickType.LEFT || click == ClickType.RIGHT || click == ClickType.MIDDLE) {
                    moving = (cursor == null || cursor.getType() == Material.AIR) ? null : cursor;
                } else if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
                    moving = (current == null || current.getType() == Material.AIR) ? null : current;
                }
                if (moving != null && isCustomItem(moving)) {
                    event.setCancelled(true);
                    player.sendActionBar(MiniMessage.miniMessage().deserialize("<red>Custom items cannot be worn!</red>"));
                    return;
                }
            }
            if (event.getInventory().getHolder() instanceof LeaderboardHolder) {
                event.setCancelled(true);
                ItemStack clicked = event.getCurrentItem();
                if (clicked == null || clicked.getType() == Material.AIR) {
                    return;
                }
                LeaderboardGUI gui = new LeaderboardGUI(this.plugin);
                if (gui.isGlassPane(clicked)) {
                    gui.playGuiSound(player, "glass-click");
                    return;
                }
                if (gui.isPlayerHead(clicked)) {
                    gui.playGuiSound(player, "head-click");
                    return;
                }
                if (gui.isStatsItem(clicked)) {
                    gui.playGuiSound(player, "stats-click");
                    return;
                }
                if (gui.isPageInfo(clicked)) {
                    gui.playGuiSound(player, "glass-click");
                    return;
                }
                if (gui.isCloseButton(clicked)) {
                    gui.playGuiSound(player, "close-click");
                    player.closeInventory();
                } else {
                    if (gui.isNavButton(clicked)) {
                        int targetPage = gui.getTargetPage(clicked);
                        if (targetPage > 0) {
                            gui.playGuiSound(player, "page-turn");
                            player.closeInventory();
                            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                                if (player.isOnline()) {
                                    gui.open(player, targetPage);
                                }
                            }, 1L);
                            return;
                        }
                        return;
                    }
                    gui.playGuiSound(player, "glass-click");
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if ((event.getWhoClicked() instanceof Player) && (event.getInventory().getHolder() instanceof LeaderboardHolder)) {
            event.setCancelled(true);
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (this.plugin.getEventManager().isRunning()) {
            CommandSender player = event.getPlayer();
            if (this.plugin.getPlayerTracker().isAlive(player.getUniqueId())) {
                int lavaY = this.plugin.getEventManager().getCurrentLavaY();
                Block placed = event.getBlock();
                if (placed.getY() <= lavaY) {
                    event.setCancelled(true);
                    this.plugin.getMessageManager().sendRaw(player, "<red>You cannot place blocks in the lava zone!</red>");
                    return;
                }
                if (placed.getY() <= lavaY + 2) {
                    for (Object[] objArr : new int[]{new int[]{1, 0, 0}, new int[]{-1, 0, 0}, new int[]{0, 0, 1}, new int[]{0, 0, -1}, new int[]{0, -1, 0}}) {
                        Block neighbor = placed.getRelative(objArr[0], objArr[1], objArr[2]);
                        if (neighbor.getType() == Material.LAVA) {
                            event.setCancelled(true);
                            this.plugin.getMessageManager().sendRaw(player, "<red>You cannot place blocks next to lava!</red>");
                            return;
                        }
                    }
                }
            }
        }
    }

    private boolean isCustomItem(ItemStack item) {
        return CustomItemManager.isBridge(this.plugin, item) || CustomItemManager.isPlatform(this.plugin, item) || CustomItemManager.isGrapple(this.plugin, item) || CustomItemManager.isSpeedBoost(this.plugin, item);
    }
}
