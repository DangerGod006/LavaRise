package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BorderListener implements Listener {

    private final DGLavaRise plugin;
    // Cooldown to avoid spam-teleporting every tick
    private final Set<UUID> tpCooldown = new HashSet<>();

    public BorderListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!plugin.getEventManager().isRunning()) return;

        var bs = plugin.getBorderSelection();
        if (!bs.isEnabled()) return;

        Player player = event.getPlayer();
        if (player.hasPermission("lavarise.admin")) return;
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        var to = event.getTo();
        if (to == null) return;

        // Only trigger on actual block-level movement to avoid spam
        var from = event.getFrom();
        if ((int) from.getX() == (int) to.getX() && (int) from.getZ() == (int) to.getZ()) return;

        if (!bs.isInsideBorder(to)) {
            if (tpCooldown.contains(player.getUniqueId())) return;
            tpCooldown.add(player.getUniqueId());

            // Teleport to arena center, above lava level
            int lavaY = plugin.getEventManager().getCurrentLavaY();
            double cx = (bs.getBorderMinX() + bs.getBorderMaxX()) / 2.0;
            double cz = (bs.getBorderMinZ() + bs.getBorderMaxZ()) / 2.0;
            double safeY = Math.max(lavaY + 5, to.getY());

            Location center = new Location(to.getWorld(), cx + 0.5, safeY, cz + 0.5,
                    player.getLocation().getYaw(), player.getLocation().getPitch());
            player.teleport(center);

            plugin.getMessageManager().sendRaw(player,
                    "<gradient:#FF6600:#FFAA00><b>⚠ ʙᴏʀᴅᴇʀ!</b></gradient> <gray>Teleported to center.</gray>");

            // Remove cooldown after 2 seconds
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,
                    () -> tpCooldown.remove(player.getUniqueId()), 40L);
        }
    }
}
