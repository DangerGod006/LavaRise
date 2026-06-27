package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/**
 * Manages persistent storage for all arena setup data.
 * Survives server restarts and handles world merge scenarios.
 */
public class PersistentDataManager {
    
    private final DGLavaRise plugin;
    private final File dataFile;
    private FileConfiguration data;
    
    public PersistentDataManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "arena_data.yml");
        loadData();
    }
    
    /**
     * Load data from disk
     */
    public void loadData() {
        if (!dataFile.exists()) {
            plugin.saveResource("arena_data.yml", false);
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
        plugin.getLogger().info("[PersistentData] Loaded arena data from disk.");
    }
    
    /**
     * Save data to disk
     */
    public void saveData() {
        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "[PersistentData] Failed to save data: " + e.getMessage(), e);
        }
    }
    
    // ═══ Arena Bounds ═══
    
    public void saveArenaBounds(String worldName, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        data.set("arena.world", worldName);
        data.set("arena.minX", minX);
        data.set("arena.maxX", maxX);
        data.set("arena.minY", minY);
        data.set("arena.maxY", maxY);
        data.set("arena.minZ", minZ);
        data.set("arena.maxZ", maxZ);
        saveData();
    }
    
    public ArenaData loadArenaBounds() {
        if (!data.contains("arena.world")) return null;
        
        String worldName = data.getString("arena.world");
        int minX = data.getInt("arena.minX");
        int maxX = data.getInt("arena.maxX");
        int minY = data.getInt("arena.minY");
        int maxY = data.getInt("arena.maxY");
        int minZ = data.getInt("arena.minZ");
        int maxZ = data.getInt("arena.maxZ");
        
        return new ArenaData(worldName, minX, maxX, minY, maxY, minZ, maxZ);
    }
    
    // ═══ Border Selection ═══
    
    public void saveBorderSelection(String worldName, int pos1X, int pos1Y, int pos1Z, 
                                     int pos2X, int pos2Y, int pos2Z) {
        data.set("border.world", worldName);
        data.set("border.pos1X", pos1X);
        data.set("border.pos1Y", pos1Y);
        data.set("border.pos1Z", pos1Z);
        data.set("border.pos2X", pos2X);
        data.set("border.pos2Y", pos2Y);
        data.set("border.pos2Z", pos2Z);
        saveData();
    }
    
    public BorderData loadBorderSelection() {
        if (!data.contains("border.world")) return null;
        
        String worldName = data.getString("border.world");
        int pos1X = data.getInt("border.pos1X");
        int pos1Y = data.getInt("border.pos1Y");
        int pos1Z = data.getInt("border.pos1Z");
        int pos2X = data.getInt("border.pos2X");
        int pos2Y = data.getInt("border.pos2Y");
        int pos2Z = data.getInt("border.pos2Z");
        
        return new BorderData(worldName, pos1X, pos1Y, pos1Z, pos2X, pos2Y, pos2Z);
    }
    
    // ═══ Lava Wand (Center Point) ═══
    
    public void saveLavaWand(String worldName, double x, double y, double z) {
        data.set("lavawand.world", worldName);
        data.set("lavawand.x", x);
        data.set("lavawand.y", y);
        data.set("lavawand.z", z);
        saveData();
    }
    
    public LavaWandData loadLavaWand() {
        if (!data.contains("lavawand.world")) return null;
        
        String worldName = data.getString("lavawand.world");
        double x = data.getDouble("lavawand.x");
        double y = data.getDouble("lavawand.y");
        double z = data.getDouble("lavawand.z");
        
        return new LavaWandData(worldName, x, y, z);
    }
    
    // ═══ Center Location ═══
    
    public void saveCenterLocation(String worldName, double x, double y, double z, float yaw, float pitch) {
        data.set("center.world", worldName);
        data.set("center.x", x);
        data.set("center.y", y);
        data.set("center.z", z);
        data.set("center.yaw", yaw);
        data.set("center.pitch", pitch);
        saveData();
    }
    
    public Location loadCenterLocation() {
        if (!data.contains("center.world")) return null;
        
        World world = Bukkit.getWorld(data.getString("center.world"));
        if (world == null) return null;
        
        double x = data.getDouble("center.x");
        double y = data.getDouble("center.y");
        double z = data.getDouble("center.z");
        float yaw = (float) data.getDouble("center.yaw");
        float pitch = (float) data.getDouble("center.pitch");
        
        return new Location(world, x, y, z, yaw, pitch);
    }
    
    // ═══ World Merge Settings ═══
    
    public void saveMergedWorld(String mainWorldName, String mergedWorldName) {
        data.set("merge.mainWorld", mainWorldName);
        data.set("merge.mergedWorld", mergedWorldName);
        saveData();
    }
    
    public MergeData loadMergedWorld() {
        if (!data.contains("merge.mainWorld")) return null;
        
        String mainWorld = data.getString("merge.mainWorld");
        String mergedWorld = data.getString("merge.mergedWorld");
        
        return new MergeData(mainWorld, mergedWorld);
    }
    
    // ═══ Data Records ═══
    
    public record ArenaData(String worldName, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {}
    
    public record BorderData(String worldName, int pos1X, int pos1Y, int pos1Z, 
                             int pos2X, int pos2Y, int pos2Z) {}
    
    public record LavaWandData(String worldName, double x, double y, double z) {}
    
    public record MergeData(String mainWorld, String mergedWorld) {}
}
