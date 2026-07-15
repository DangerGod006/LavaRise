package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/ArenaManager.class */
public class ArenaManager {
    private final DGLavaRise plugin;
    private final File arenaFile;
    private FileConfiguration arenaConfig;
    private Arena arena;

    public ArenaManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.arenaFile = new File(plugin.getDataFolder(), "arena.yml");
        loadArena();
    }

    public void loadArena() {
        if (!this.arenaFile.exists()) {
            this.arena = null;
            return;
        }
        this.arenaConfig = YamlConfiguration.loadConfiguration(this.arenaFile);
        if (!this.arenaConfig.contains("arena.world")) {
            this.arena = null;
            return;
        }
        String world = this.arenaConfig.getString("arena.world");
        int minX = this.arenaConfig.getInt("arena.min.x");
        int minY = this.arenaConfig.getInt("arena.min.y");
        int minZ = this.arenaConfig.getInt("arena.min.z");
        int maxX = this.arenaConfig.getInt("arena.max.x");
        int maxY = this.arenaConfig.getInt("arena.max.y");
        int maxZ = this.arenaConfig.getInt("arena.max.z");
        this.arena = new Arena(world, minX, minY, minZ, maxX, maxY, maxZ);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        saveArena();
    }

    public void saveArena() {
        if (this.arena == null) {
            return;
        }
        this.arenaConfig = new YamlConfiguration();
        this.arenaConfig.set("arena.world", this.arena.getWorldName());
        this.arenaConfig.set("arena.min.x", Integer.valueOf(this.arena.getMinX()));
        this.arenaConfig.set("arena.min.y", Integer.valueOf(this.arena.getMinY()));
        this.arenaConfig.set("arena.min.z", Integer.valueOf(this.arena.getMinZ()));
        this.arenaConfig.set("arena.max.x", Integer.valueOf(this.arena.getMaxX()));
        this.arenaConfig.set("arena.max.y", Integer.valueOf(this.arena.getMaxY()));
        this.arenaConfig.set("arena.max.z", Integer.valueOf(this.arena.getMaxZ()));
        try {
            this.arenaConfig.save(this.arenaFile);
        } catch (IOException e) {
            this.plugin.getLogger().severe("Failed to save arena: " + e.getMessage());
        }
    }

    public Arena getArena() {
        return this.arena;
    }

    public boolean hasArena() {
        return this.arena != null;
    }

    public void resetArena() {
        World world;
        if (this.arena == null || (world = this.arena.getWorld()) == null) {
            return;
        }
        if (this.plugin.getMapSnapshot().hasSnapshot()) {
            this.plugin.getMapSnapshot().restore(null);
            return;
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        int minX = (bs.isEnabled() ? bs.clampMinX(this.arena.getMinX()) : this.arena.getMinX()) - 10;
        int maxX = (bs.isEnabled() ? bs.clampMaxX(this.arena.getMaxX()) : this.arena.getMaxX()) + 10;
        int minY = this.arena.getMinY();
        int maxY = this.arena.getMaxY();
        int minZ = (bs.isEnabled() ? bs.clampMinZ(this.arena.getMinZ()) : this.arena.getMinZ()) - 10;
        int maxZ = (bs.isEnabled() ? bs.clampMaxZ(this.arena.getMaxZ()) : this.arena.getMaxZ()) + 10;
        if (minX > maxX || minZ > maxZ) {
            return;
        }
        int minCX = minX >> 4;
        int maxCX = maxX >> 4;
        int minCZ = minZ >> 4;
        int maxCZ = maxZ >> 4;
        List<int[]> chunks = new ArrayList<>();
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                chunks.add(new int[]{cx, cz});
            }
        }
        int[] index = {0};
        int chunksPerTick = this.plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int i = index[0];
                index[0] = i + 1;
                int[] c = (int[]) chunks.get(i);
                int cx2 = c[0];
                int cz2 = c[1];
                if (world.isChunkLoaded(cx2, cz2)) {
                    Chunk chunk = world.getChunkAt(cx2, cz2);
                    int bx0 = Math.max(cx2 << 4, minX);
                    int bx1 = Math.min((cx2 << 4) + 15, maxX);
                    int bz0 = Math.max(cz2 << 4, minZ);
                    int bz1 = Math.min((cz2 << 4) + 15, maxZ);
                    for (int y = minY; y <= maxY; y++) {
                        for (int x = bx0; x <= bx1; x++) {
                            for (int z = bz0; z <= bz1; z++) {
                                Block block = chunk.getBlock(x & 15, y, z & 15);
                                Material type = block.getType();
                                if (type == Material.LAVA || type == Material.FLOWERING_AZALEA) {
                                    block.setType(Material.AIR, false);
                                }
                            }
                        }
                    }
                    processed++;
                } else {
                    processed++;
                }
            }
            if (index[0] >= chunks.size()) {
                task.cancel();
            }
        }, 1L, 1L);
    }

    public void clearLavaAtY(int yLevel) {
        World world;
        if (this.arena == null || (world = this.arena.getWorld()) == null) {
            return;
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        int minX = bs.isEnabled() ? bs.clampMinX(this.arena.getMinX()) : this.arena.getMinX();
        int maxX = bs.isEnabled() ? bs.clampMaxX(this.arena.getMaxX()) : this.arena.getMaxX();
        int minZ = bs.isEnabled() ? bs.clampMinZ(this.arena.getMinZ()) : this.arena.getMinZ();
        int maxZ = bs.isEnabled() ? bs.clampMaxZ(this.arena.getMaxZ()) : this.arena.getMaxZ();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                Block block = world.getBlockAt(x, yLevel, z);
                if (block.getType() == Material.LAVA) {
                    block.setType(Material.AIR, false);
                }
            }
        }
    }
}
