package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

/**
 * Manages the plugin "lobby/center" location.
 * Used for: spectator TP, revive spawn, stuck detection center.
 * Saved to arena.yml under "center.*"
 */
public class CenterManager {

    private final DGLavaRise plugin;
    private final File arenaFile;
    private Location center = null;

    public CenterManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.arenaFile = new File(plugin.getDataFolder(), "arena.yml");
        load();
    }

    public boolean hasCenter() { return center != null; }

    public Location getCenter() { return center != null ? center.clone() : null; }

    public void setCenter(Location loc) {
        this.center = loc.clone();
        save();
    }

    /**
     * Returns the safe center location for spectators/revive.
     * Y is adjusted: if lava has reached default Y (80), returns lavaY + 10, else default Y.
     */
    public Location getSafeCenter() {
        Location base = getCenter();
        if (base == null) base = getFallbackCenter();
        if (base == null) return null;

        int lavaY = plugin.getEventManager().getCurrentLavaY();
        int defaultY = (int) base.getY();
        int safeY = lavaY >= defaultY ? lavaY + 10 : defaultY;

        // Clamp to arena max if available
        var arena = plugin.getArenaManager().getArena();
        if (arena != null) safeY = Math.min(safeY, arena.getMaxY() - 2);

        base.setY(safeY);
        return base;
    }

    /** Fallback: border center or arena center at Y=80 */
    private Location getFallbackCenter() {
        var bs = plugin.getBorderSelection();
        if (bs.isEnabled() && bs.getBorderWorld() != null) {
            var world = Bukkit.getWorld(bs.getBorderWorld());
            if (world != null) {
                double cx = (bs.getBorderMinX() + bs.getBorderMaxX()) / 2.0;
                double cz = (bs.getBorderMinZ() + bs.getBorderMaxZ()) / 2.0;
                return new Location(world, cx, 80, cz);
            }
        }
        var arena = plugin.getArenaManager().getArena();
        if (arena != null && arena.getWorld() != null) {
            return new Location(arena.getWorld(),
                    (arena.getMinX() + arena.getMaxX()) / 2.0,
                    80,
                    (arena.getMinZ() + arena.getMaxZ()) / 2.0);
        }
        return null;
    }

    private void save() {
        try {
            YamlConfiguration cfg = arenaFile.exists()
                    ? YamlConfiguration.loadConfiguration(arenaFile)
                    : new YamlConfiguration();
            cfg.set("center.world", center.getWorld() != null ? center.getWorld().getName() : null);
            cfg.set("center.x", center.getX());
            cfg.set("center.y", center.getY());
            cfg.set("center.z", center.getZ());
            cfg.set("center.yaw",   center.getYaw());
            cfg.set("center.pitch", center.getPitch());
            cfg.save(arenaFile);
        } catch (IOException e) {
            plugin.getLogger().warning("[CenterManager] Failed to save center: " + e.getMessage());
        }
    }

    private void load() {
        if (!arenaFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(arenaFile);
        if (!cfg.contains("center.world")) return;
        String worldName = cfg.getString("center.world");
        if (worldName == null) return;
        var world = Bukkit.getWorld(worldName);
        // World may not be loaded yet on startup — store raw and re-resolve on use
        double x = cfg.getDouble("center.x");
        double y = cfg.getDouble("center.y");
        double z = cfg.getDouble("center.z");
        float yaw   = (float) cfg.getDouble("center.yaw", 0);
        float pitch = (float) cfg.getDouble("center.pitch", 0);
        if (world != null) {
            center = new Location(world, x, y, z, yaw, pitch);
        } else {
            // Defer world resolution — store as deferred
            this.center = null;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                var w = Bukkit.getWorld(worldName);
                if (w != null) center = new Location(w, x, y, z, yaw, pitch);
            }, 20L);
        }
    }
}
