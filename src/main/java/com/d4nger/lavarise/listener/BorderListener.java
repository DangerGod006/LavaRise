package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.BorderSelection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/BorderListener.class */
public class BorderListener implements Listener {
    private final DGLavaRise plugin;
    private final Set<UUID> tpCooldown = new HashSet();

    public BorderListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to;
        if (this.plugin.getEventManager().isRunning()) {
            BorderSelection bs = this.plugin.getBorderSelection();
            if (bs.isEnabled()) {
                CommandSender player = event.getPlayer();
                if (player.hasPermission("lavarise.admin") || !this.plugin.getPlayerTracker().isAlive(player.getUniqueId()) || (to = event.getTo()) == null) {
                    return;
                }
                Location from = event.getFrom();
                if ((((int) from.getX()) == ((int) to.getX()) && ((int) from.getZ()) == ((int) to.getZ())) || bs.isInsideBorder(to) || this.tpCooldown.contains(player.getUniqueId())) {
                    return;
                }
                this.tpCooldown.add(player.getUniqueId());
                int lavaY = this.plugin.getEventManager().getCurrentLavaY();
                double cx = ((double) (bs.getBorderMinX() + bs.getBorderMaxX())) / 2.0d;
                double cz = ((double) (bs.getBorderMinZ() + bs.getBorderMaxZ())) / 2.0d;
                double safeY = Math.max(lavaY + 5, to.getY());
                Location center = new Location(to.getWorld(), cx + 0.5d, safeY, cz + 0.5d, player.getLocation().getYaw(), player.getLocation().getPitch());
                player.teleport(center);
                this.plugin.getMessageManager().sendRaw(player, "<gradient:#FF6600:#FFAA00><b>⚠ ʙᴏʀᴅᴇʀ!</b></gradient> <gray>Teleported to center.</gray>");
                Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                    this.tpCooldown.remove(player.getUniqueId());
                }, 40L);
            }
        }
    }
}
