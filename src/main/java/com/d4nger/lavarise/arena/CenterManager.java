package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/CenterManager.class */
public class CenterManager {
    private final DGLavaRise plugin;
    private final File arenaFile;
    private Location center = null;

    public CenterManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.arenaFile = new File(plugin.getDataFolder(), "arena.yml");
        load();
    }

    public boolean hasCenter() {
        return this.center != null;
    }

    public Location getCenter() {
        if (this.center != null) {
            return this.center.clone();
        }
        return null;
    }

    public void setCenter(Location loc) {
        this.center = loc.clone();
        save();
    }

    public Location getSafeCenter() {
        Location base = getCenter();
        if (base == null) {
            base = getFallbackCenter();
        }
        if (base == null) {
            return null;
        }
        int lavaY = this.plugin.getEventManager().getCurrentLavaY();
        int defaultY = (int) base.getY();
        int safeY = lavaY >= defaultY ? lavaY + 10 : defaultY;
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena != null) {
            safeY = Math.min(safeY, arena.getMaxY() - 2);
        }
        base.setY(safeY);
        return base;
    }

    private Location getFallbackCenter() {
        World world;
        BorderSelection bs = this.plugin.getBorderSelection();
        if (bs.isEnabled() && bs.getBorderWorld() != null && (world = Bukkit.getWorld(bs.getBorderWorld())) != null) {
            double cx = ((double) (bs.getBorderMinX() + bs.getBorderMaxX())) / 2.0d;
            double cz = ((double) (bs.getBorderMinZ() + bs.getBorderMaxZ())) / 2.0d;
            return new Location(world, cx, 80.0d, cz);
        }
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena != null && arena.getWorld() != null) {
            return new Location(arena.getWorld(), ((double) (arena.getMinX() + arena.getMaxX())) / 2.0d, 80.0d, ((double) (arena.getMinZ() + arena.getMaxZ())) / 2.0d);
        }
        return null;
    }

    private void save() {
        YamlConfiguration yamlConfiguration;
        try {
            if (this.arenaFile.exists()) {
                yamlConfiguration = YamlConfiguration.loadConfiguration(this.arenaFile);
            } else {
                yamlConfiguration = new YamlConfiguration();
            }
            YamlConfiguration cfg = yamlConfiguration;
            cfg.set("center.world", this.center.getWorld() != null ? this.center.getWorld().getName() : null);
            cfg.set("center.x", Double.valueOf(this.center.getX()));
            cfg.set("center.y", Double.valueOf(this.center.getY()));
            cfg.set("center.z", Double.valueOf(this.center.getZ()));
            cfg.set("center.yaw", Float.valueOf(this.center.getYaw()));
            cfg.set("center.pitch", Float.valueOf(this.center.getPitch()));
            cfg.save(this.arenaFile);
        } catch (IOException e) {
            this.plugin.getLogger().warning("[CenterManager] Failed to save center: " + e.getMessage());
        }
    }

    private void load() {
        String worldName;
        if (this.arenaFile.exists()) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(this.arenaFile);
            if (cfg.contains("center.world") && (worldName = cfg.getString("center.world")) != null) {
                World world = Bukkit.getWorld(worldName);
                double x = cfg.getDouble("center.x");
                double y = cfg.getDouble("center.y");
                double z = cfg.getDouble("center.z");
                float yaw = (float) cfg.getDouble("center.yaw", 0.0d);
                float pitch = (float) cfg.getDouble("center.pitch", 0.0d);
                if (world != null) {
                    this.center = new Location(world, x, y, z, yaw, pitch);
                } else {
                    this.center = null;
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                        World w = Bukkit.getWorld(worldName);
                        if (w != null) {
                            this.center = new Location(w, x, y, z, yaw, pitch);
                        }
                    }, 20L);
                }
            }
        }
    }
}
