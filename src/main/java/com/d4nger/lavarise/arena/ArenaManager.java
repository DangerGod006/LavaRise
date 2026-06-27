package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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
        if (!arenaFile.exists()) {
            arena = null;
            return;
        }
        arenaConfig = YamlConfiguration.loadConfiguration(arenaFile);
        if (!arenaConfig.contains("arena.world")) {
            arena = null;
            return;
        }

        String world = arenaConfig.getString("arena.world");
        int minX = arenaConfig.getInt("arena.min.x");
        int minY = arenaConfig.getInt("arena.min.y");
        int minZ = arenaConfig.getInt("arena.min.z");
        int maxX = arenaConfig.getInt("arena.max.x");
        int maxY = arenaConfig.getInt("arena.max.y");
        int maxZ = arenaConfig.getInt("arena.max.z");

        arena = new Arena(world, minX, minY, minZ, maxX, maxY, maxZ);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        saveArena();
    }

    public void saveArena() {
        if (arena == null) return;
        arenaConfig = new YamlConfiguration();
        arenaConfig.set("arena.world", arena.getWorldName());
        arenaConfig.set("arena.min.x", arena.getMinX());
        arenaConfig.set("arena.min.y", arena.getMinY());
        arenaConfig.set("arena.min.z", arena.getMinZ());
        arenaConfig.set("arena.max.x", arena.getMaxX());
        arenaConfig.set("arena.max.y", arena.getMaxY());
        arenaConfig.set("arena.max.z", arena.getMaxZ());

        try {
            arenaConfig.save(arenaFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save arena: " + e.getMessage());
        }
    }

    public Arena getArena() {
        return arena;
    }

    public boolean hasArena() {
        return arena != null;
    }

    public void resetArena() {
        if (arena == null) return;
        World world = arena.getWorld();
        if (world == null) return;

        // If snapshot exists, use it (handles overflow cleanup too)
        if (plugin.getMapSnapshot().hasSnapshot()) {
            plugin.getMapSnapshot().restore(null);
            return;
        }

        var bs = plugin.getBorderSelection();

        // Expand by 10 to clear lava that flowed outside
        int minX = (bs.isEnabled() ? bs.clampMinX(arena.getMinX()) : arena.getMinX()) - 10;
        int maxX = (bs.isEnabled() ? bs.clampMaxX(arena.getMaxX()) : arena.getMaxX()) + 10;
        int minY = arena.getMinY();
        int maxY = arena.getMaxY();
        int minZ = (bs.isEnabled() ? bs.clampMinZ(arena.getMinZ()) : arena.getMinZ()) - 10;
        int maxZ = (bs.isEnabled() ? bs.clampMaxZ(arena.getMaxZ()) : arena.getMaxZ()) + 10;

        if (minX > maxX || minZ > maxZ) return;

        int minCX = minX >> 4, maxCX = maxX >> 4;
        int minCZ = minZ >> 4, maxCZ = maxZ >> 4;

        List<int[]> chunks = new ArrayList<>();
        for (int cx = minCX; cx <= maxCX; cx++)
            for (int cz = minCZ; cz <= maxCZ; cz++)
                chunks.add(new int[]{cx, cz});

        final int[] index = {0};
        final int chunksPerTick = plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        final int fMinX = minX, fMaxX = maxX, fMinY = minY, fMaxY = maxY, fMinZ = minZ, fMaxZ = maxZ;

        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int[] c = chunks.get(index[0]++);
                int cx = c[0], cz = c[1];
                if (!world.isChunkLoaded(cx, cz)) { processed++; continue; }
                Chunk chunk = world.getChunkAt(cx, cz);
                int bx0 = Math.max(cx << 4, fMinX), bx1 = Math.min((cx << 4) + 15, fMaxX);
                int bz0 = Math.max(cz << 4, fMinZ), bz1 = Math.min((cz << 4) + 15, fMaxZ);
                for (int y = fMinY; y <= fMaxY; y++)
                    for (int x = bx0; x <= bx1; x++)
                        for (int z = bz0; z <= bz1; z++) {
                            Block block = chunk.getBlock(x & 15, y, z & 15);
                            Material type = block.getType();
                            if (type == Material.LAVA || type == Material.FLOWERING_AZALEA) {
                                block.setType(Material.AIR, false);
                            }
                        }
                processed++;
            }
            if (index[0] >= chunks.size()) task.cancel();
        }, 1L, 1L);
    }

    public void clearLavaAtY(int yLevel) {
        if (arena == null) return;
        World world = arena.getWorld();
        if (world == null) return;

        var bs = plugin.getBorderSelection();
        int minX = bs.isEnabled() ? bs.clampMinX(arena.getMinX()) : arena.getMinX();
        int maxX = bs.isEnabled() ? bs.clampMaxX(arena.getMaxX()) : arena.getMaxX();
        int minZ = bs.isEnabled() ? bs.clampMinZ(arena.getMinZ()) : arena.getMinZ();
        int maxZ = bs.isEnabled() ? bs.clampMaxZ(arena.getMaxZ()) : arena.getMaxZ();

        for (int x = minX; x <= maxX; x++)
            for (int z = minZ; z <= maxZ; z++) {
                Block block = world.getBlockAt(x, yLevel, z);
                if (block.getType() == Material.LAVA)
                    block.setType(Material.AIR, false);
            }
    }
}