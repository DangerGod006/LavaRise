package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FlightListener implements Listener {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private static final int  MOUNT_CAP          = 220;
    private static final int  SAFE_Y             = 215;
    private static final long DAMAGE_INTERVAL_MS = 1000L;

    // last damage timestamp per player
    private final Map<UUID, Long> damageCooldown = new HashMap<>();
    // Y at time of dismount/exit, so we know if safety TP needed
    private final Map<UUID, Double> exitY        = new HashMap<>();

    public FlightListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    // ─── Mount above cap: damage + push down ─────────────────────
    // Only fires when player is ON a vehicle AND Y >= cap
    // Uses block-level check to skip pure rotation events cheaply

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {
        // Skip if no block change — cheapest possible early exit
        if (event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;

        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!plugin.getEventManager().isRunning()) return;
        if (player.getVehicle() == null) return; // on foot — no restriction

        var to = event.getTo();
        if (to == null || to.getY() < MOUNT_CAP) return;

        // Player is on mount above cap — damage every 1s
        long now  = System.currentTimeMillis();
        long last = damageCooldown.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < DAMAGE_INTERVAL_MS) return;

        damageCooldown.put(player.getUniqueId(), now);
        player.damage(1.0); // 0.5 hearts

        // Push mount downward gently
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            var vel = vehicle.getVelocity();
            if (vel.getY() > -0.2)
                vehicle.setVelocity(vel.setY(-0.2));
        }

        player.sendActionBar(mm.deserialize(
                "<gradient:#FF0000:#CC0000><b>\u2620 Too High! Damage above Y:" + MOUNT_CAP + " \u2014 Go Down!</b></gradient>"));
    }

    // ─── Dismount above safe height → safety TP ──────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onVehicleExit(VehicleExitEvent event) {
        if (!(event.getExited() instanceof Player player)) return;
        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!plugin.getEventManager().isRunning()) return;

        double y = player.getLocation().getY();
        if (y < SAFE_Y) return; // not high enough to need safety catch

        exitY.put(player.getUniqueId(), y);

        // Wait 3 ticks for dismount physics to apply, then check if still falling
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) { exitY.remove(player.getUniqueId()); return; }
            // If player is still at dangerous height and has no vehicle, safety TP
            double currentY = player.getLocation().getY();
            if (currentY >= SAFE_Y - 5 && player.getVehicle() == null) {
                exitY.remove(player.getUniqueId());
                safetyTP(player);
            } else {
                exitY.remove(player.getUniqueId());
            }
        }, 3L);
    }

    // ─── Safety TP ───────────────────────────────────────────────

    private void safetyTP(Player player) {
        Location loc = player.getLocation();
        Location slimeLoc = new Location(loc.getWorld(), loc.getBlockX(), SAFE_Y - 1, loc.getBlockZ());
        Location tpLoc    = new Location(loc.getWorld(), loc.getX(), SAFE_Y, loc.getZ(),
                loc.getYaw(), loc.getPitch());

        slimeLoc.getBlock().setType(Material.SLIME_BLOCK, false);
        player.teleport(tpLoc);
        player.setFallDistance(0f);

        player.sendActionBar(mm.deserialize(
                "<gradient:#55FF55:#00CC00><b>\u2193 Safety catch! Landed at Y:" + SAFE_Y + "</b></gradient>"));
    }
}
