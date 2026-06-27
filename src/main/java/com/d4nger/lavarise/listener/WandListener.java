package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.arena.ArenaSelection;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * @author DANGERxDEV
 */
public class WandListener implements Listener {

    private final DGLavaRise plugin;

    public WandListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (!player.hasPermission("lavarise.admin")) {
            return;
        }

        ArenaSelection selection = plugin.getArenaSelection();
        if (!selection.isWand(event.getItem())) {
            return;
        }

        event.setCancelled(true);

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        Location loc = block.getLocation();

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            selection.setPos1(player.getUniqueId(), loc);

            plugin.getMessageManager().sendRaw(player,
                    plugin.getMessageManager().getRaw("pos1-set")
                            .replace("{x}", String.valueOf(loc.getBlockX()))
                            .replace("{y}", String.valueOf(loc.getBlockY()))
                            .replace("{z}", String.valueOf(loc.getBlockZ())));

            plugin.getSoundManager().play(player, "wand-select");

            // If both positions set, save arena
            checkAutoSave(player);

        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            selection.setPos2(player.getUniqueId(), loc);

            plugin.getMessageManager().sendRaw(player,
                    plugin.getMessageManager().getRaw("pos2-set")
                            .replace("{x}", String.valueOf(loc.getBlockX()))
                            .replace("{y}", String.valueOf(loc.getBlockY()))
                            .replace("{z}", String.valueOf(loc.getBlockZ())));

            plugin.getSoundManager().play(player, "wand-select");

            checkAutoSave(player);
        }
    }

    private void checkAutoSave(Player player) {
        ArenaSelection selection = plugin.getArenaSelection();
        if (selection.hasBothPositions(player.getUniqueId())) {
            Arena arena = selection.createArena(player.getUniqueId());
            if (arena != null) {
                plugin.getArenaManager().setArena(arena);
                plugin.getMessageManager().sendRaw(player,
                        "<green>Arena saved! Region: <yellow>" +
                                arena.getMinX() + "," + arena.getMinY() + "," + arena.getMinZ() +
                                "</yellow> to <yellow>" +
                                arena.getMaxX() + "," + arena.getMaxY() + "," + arena.getMaxZ() +
                                "</yellow></green>");
            }
        }
    }
}