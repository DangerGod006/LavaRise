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

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/WandListener.class */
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
        ArenaSelection selection = this.plugin.getArenaSelection();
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
            this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("pos1-set").replace("{x}", String.valueOf(loc.getBlockX())).replace("{y}", String.valueOf(loc.getBlockY())).replace("{z}", String.valueOf(loc.getBlockZ())));
            this.plugin.getSoundManager().play(player, "wand-select");
            checkAutoSave(player);
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            selection.setPos2(player.getUniqueId(), loc);
            this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("pos2-set").replace("{x}", String.valueOf(loc.getBlockX())).replace("{y}", String.valueOf(loc.getBlockY())).replace("{z}", String.valueOf(loc.getBlockZ())));
            this.plugin.getSoundManager().play(player, "wand-select");
            checkAutoSave(player);
        }
    }

    private void checkAutoSave(Player player) {
        Arena arena;
        ArenaSelection selection = this.plugin.getArenaSelection();
        if (selection.hasBothPositions(player.getUniqueId()) && (arena = selection.createArena(player.getUniqueId())) != null) {
            this.plugin.getArenaManager().setArena(arena);
            this.plugin.getMessageManager().sendRaw(player, "<green>Arena saved! Region: <yellow>" + arena.getMinX() + "," + arena.getMinY() + "," + arena.getMinZ() + "</yellow> to <yellow>" + arena.getMaxX() + "," + arena.getMaxY() + "," + arena.getMaxZ() + "</yellow></green>");
        }
    }
}
