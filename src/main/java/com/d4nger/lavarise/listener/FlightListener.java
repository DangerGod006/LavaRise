package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.util.Vector;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/FlightListener.class */
public class FlightListener implements Listener {
    private final DGLavaRise plugin;
    private static final int MOUNT_CAP = 220;
    private static final int SAFE_Y = 215;
    private static final long DAMAGE_INTERVAL_MS = 1000;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Long> damageCooldown = new HashMap();
    private final Map<UUID, Double> exitY = new HashMap();

    public FlightListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to;
        if (event.getFrom().getBlockY() == event.getTo().getBlockY() && event.getFrom().getBlockX() == event.getTo().getBlockX() && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR || !this.plugin.getEventManager().isRunning() || player.getVehicle() == null || (to = event.getTo()) == null || to.getY() < 220.0d) {
            return;
        }
        long now = System.currentTimeMillis();
        long last = this.damageCooldown.getOrDefault(player.getUniqueId(), 0L).longValue();
        if (now - last < DAMAGE_INTERVAL_MS) {
            return;
        }
        this.damageCooldown.put(player.getUniqueId(), Long.valueOf(now));
        player.damage(1.0d);
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            Vector vel = vehicle.getVelocity();
            if (vel.getY() > -0.2d) {
                vehicle.setVelocity(vel.setY(-0.2d));
            }
        }
        player.sendActionBar(this.mm.deserialize("<gradient:#FF0000:#CC0000><b>☠ Too High! Damage above Y:220 — Go Down!</b></gradient>"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleExit(VehicleExitEvent event) {
        Player exited = event.getExited();
        if (exited instanceof Player) {
            Player player = exited;
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR || !this.plugin.getEventManager().isRunning()) {
                return;
            }
            double y = player.getLocation().getY();
            if (y < 215.0d) {
                return;
            }
            this.exitY.put(player.getUniqueId(), Double.valueOf(y));
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                if (!player.isOnline()) {
                    this.exitY.remove(player.getUniqueId());
                    return;
                }
                double currentY = player.getLocation().getY();
                if (currentY >= 210.0d && player.getVehicle() == null) {
                    this.exitY.remove(player.getUniqueId());
                    safetyTP(player);
                } else {
                    this.exitY.remove(player.getUniqueId());
                }
            }, 3L);
        }
    }

    private void safetyTP(Player player) {
        Location loc = player.getLocation();
        Location slimeLoc = new Location(loc.getWorld(), loc.getBlockX(), 214.0d, loc.getBlockZ());
        Location tpLoc = new Location(loc.getWorld(), loc.getX(), 215.0d, loc.getZ(), loc.getYaw(), loc.getPitch());
        slimeLoc.getBlock().setType(Material.SLIME_BLOCK, false);
        player.teleport(tpLoc);
        player.setFallDistance(0.0f);
        player.sendActionBar(this.mm.deserialize("<gradient:#55FF55:#00CC00><b>↓ Safety catch! Landed at Y:215</b></gradient>"));
    }
}
