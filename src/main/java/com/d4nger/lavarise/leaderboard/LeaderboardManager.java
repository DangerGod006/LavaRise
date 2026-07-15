package com.d4nger.lavarise.leaderboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/leaderboard/LeaderboardManager.class */
public class LeaderboardManager {
    private final DGLavaRise plugin;
    private final File dataFile;
    private FileConfiguration data;
    private final List<LeaderboardEntry> allPlayers = new ArrayList();

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry.class */
    public static final class LeaderboardEntry extends Record {
        private final String name;
        private final int kills;
        private final int money;
        private final long survivalTime;

        public LeaderboardEntry(String name, int kills, int money, long survivalTime) {
            this.name = name;
            this.kills = kills;
            this.money = money;
            this.survivalTime = survivalTime;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, LeaderboardEntry.class), LeaderboardEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->survivalTime:J").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, LeaderboardEntry.class), LeaderboardEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->survivalTime:J").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, LeaderboardEntry.class, Object.class), LeaderboardEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardManager$LeaderboardEntry;->survivalTime:J").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public String name() {
            return this.name;
        }

        public int kills() {
            return this.kills;
        }

        public int money() {
            return this.money;
        }

        public long survivalTime() {
            return this.survivalTime;
        }
    }

    public LeaderboardManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "leaderboard.yml");
        loadData();
    }

    public void loadData() {
        ConfigurationSection section;
        if (!this.dataFile.exists()) {
            this.data = new YamlConfiguration();
            return;
        }
        this.data = YamlConfiguration.loadConfiguration(this.dataFile);
        this.allPlayers.clear();
        if (!this.data.contains("players") || (section = this.data.getConfigurationSection("players")) == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            String name = this.data.getString("players." + key + ".name", key);
            int kills = this.data.getInt("players." + key + ".kills", 0);
            int money = this.data.getInt("players." + key + ".money", 0);
            long survival = this.data.getLong("players." + key + ".survivalTime", 0L);
            this.allPlayers.add(new LeaderboardEntry(name, kills, money, survival));
        }
        sortPlayers();
    }

    public void saveData() {
        this.data = new YamlConfiguration();
        for (LeaderboardEntry entry : this.allPlayers) {
            String key = "players." + sanitizeKey(entry.name());
            this.data.set(key + ".name", entry.name());
            this.data.set(key + ".kills", Integer.valueOf(entry.kills()));
            this.data.set(key + ".money", Integer.valueOf(entry.money()));
            this.data.set(key + ".survivalTime", Long.valueOf(entry.survivalTime()));
        }
        try {
            this.data.save(this.dataFile);
        } catch (IOException e) {
            this.plugin.getLogger().severe("Failed to save leaderboard: " + e.getMessage());
        }
    }

    public void updateFromTracker(PlayerTracker tracker) {
        tracker.getTop3();
        Map<UUID, PlayerData> allMatch = tracker.getAllPlayers();
        for (PlayerData entry : allMatch.values()) {
            String name = entry.getName();
            int newKills = entry.getKills();
            int newMoney = entry.getMoney();
            long newSurvival = entry.getSurvivalTicks();
            LeaderboardEntry existing = findByName(name);
            if (existing != null) {
                this.allPlayers.remove(existing);
                this.allPlayers.add(new LeaderboardEntry(name, existing.kills() + newKills, existing.money() + newMoney, Math.max(existing.survivalTime(), newSurvival)));
            } else {
                this.allPlayers.add(new LeaderboardEntry(name, newKills, newMoney, newSurvival));
            }
        }
        sortPlayers();
    }

    private void sortPlayers() {
        this.allPlayers.sort((a, b) -> {
            if (b.kills() != a.kills()) {
                return Integer.compare(b.kills(), a.kills());
            }
            return Long.compare(b.survivalTime(), a.survivalTime());
        });
    }

    private LeaderboardEntry findByName(String name) {
        for (LeaderboardEntry entry : this.allPlayers) {
            if (entry.name().equalsIgnoreCase(name)) {
                return entry;
            }
        }
        return null;
    }

    public List<LeaderboardEntry> getTopPlayers() {
        return new ArrayList(this.allPlayers);
    }

    public List<LeaderboardEntry> getTopPlayers(int count) {
        return (List) this.allPlayers.stream().limit(count).collect(Collectors.toList());
    }

    public int getTotalPlayers() {
        return this.allPlayers.size();
    }

    public void clearTop() {
        this.allPlayers.clear();
        saveData();
    }

    private String sanitizeKey(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9_]", "_");
    }
}
