package com.d4nger.lavarise.leaderboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerTracker;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author WAHAJ
 */
public class LeaderboardManager {

    private final DGLavaRise plugin;
    private final File dataFile;
    private FileConfiguration data;

    public record LeaderboardEntry(String name, int kills, int money, long survivalTime) {}

    private final List<LeaderboardEntry> allPlayers = new ArrayList<>();

    public LeaderboardManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "leaderboard.yml");
        loadData();
    }

    public void loadData() {
        if (!dataFile.exists()) {
            data = new YamlConfiguration();
            return;
        }
        data = YamlConfiguration.loadConfiguration(dataFile);

        allPlayers.clear();

        if (!data.contains("players")) {
            return;
        }

        var section = data.getConfigurationSection("players");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            String name = data.getString("players." + key + ".name", key);
            int kills = data.getInt("players." + key + ".kills", 0);
            int money = data.getInt("players." + key + ".money", 0);
            long survival = data.getLong("players." + key + ".survivalTime", 0);

            allPlayers.add(new LeaderboardEntry(name, kills, money, survival));
        }

        // Sort after loading
        sortPlayers();
    }

    public void saveData() {
        data = new YamlConfiguration();

        for (LeaderboardEntry entry : allPlayers) {
            String key = "players." + sanitizeKey(entry.name());
            data.set(key + ".name", entry.name());
            data.set(key + ".kills", entry.kills());
            data.set(key + ".money", entry.money());
            data.set(key + ".survivalTime", entry.survivalTime());
        }

        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save leaderboard: " + e.getMessage());
        }
    }

    /**
     * Update leaderboard with all tracked players from current match
     * Merges with existing data (adds kills/money, keeps best survival)
     */
    public void updateFromTracker(PlayerTracker tracker) {
        var matchTop = tracker.getTop3();
        var allMatch = tracker.getAllPlayers();

        // Process ALL match players
        for (var entry : allMatch.values()) {
            String name = entry.getName();
            int newKills = entry.getKills();
            int newMoney = entry.getMoney();
            long newSurvival = entry.getSurvivalTicks();

            // Find existing entry
            LeaderboardEntry existing = findByName(name);

            if (existing != null) {
                // Merge: accumulate kills and money, keep best survival
                allPlayers.remove(existing);
                allPlayers.add(new LeaderboardEntry(
                        name,
                        existing.kills() + newKills,
                        existing.money() + newMoney,
                        Math.max(existing.survivalTime(), newSurvival)
                ));
            } else {
                // New entry
                allPlayers.add(new LeaderboardEntry(name, newKills, newMoney, newSurvival));
            }
        }

        sortPlayers();
    }

    /**
     * Sort by kills descending, then survival time descending
     */
    private void sortPlayers() {
        allPlayers.sort((a, b) -> {
            if (b.kills() != a.kills()) {
                return Integer.compare(b.kills(), a.kills());
            }
            return Long.compare(b.survivalTime(), a.survivalTime());
        });
    }

    /**
     * Find entry by player name
     */
    private LeaderboardEntry findByName(String name) {
        for (LeaderboardEntry entry : allPlayers) {
            if (entry.name().equalsIgnoreCase(name)) {
                return entry;
            }
        }
        return null;
    }

    /**
     * Get ALL players sorted by rank
     */
    public List<LeaderboardEntry> getTopPlayers() {
        return new ArrayList<>(allPlayers);
    }

    /**
     * Get top N players
     */
    public List<LeaderboardEntry> getTopPlayers(int count) {
        return allPlayers.stream().limit(count).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Get total player count
     */
    public int getTotalPlayers() {
        return allPlayers.size();
    }

    /**
     * Clear all leaderboard data
     */
    public void clearTop() {
        allPlayers.clear();
        saveData();
    }

    /**
     * Sanitize player name for YAML key
     */
    private String sanitizeKey(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9_]", "_");
    }
}