package com.d4nger.lavarise.scoreboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerData;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class ScoreboardManager {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private BukkitTask updateTask;
    private final Map<UUID, Scoreboard> playerBoards = new ConcurrentHashMap<>();
    private FileConfiguration sbConfig;
    private boolean usePlaceholderAPI = false;

    private static final String[] ENTRIES = new String[20];
    static {
        String[] codes = {"0","1","2","3","4","5","6","7","8","9","a","b","c","d","e","f"};
        for (int i = 0; i < 20; i++) {
            if (i < 16) {
                ENTRIES[i] = "\u00a7" + codes[i] + "\u00a7r";
            } else {
                int a = i - 16, b = (i - 15) % 16;
                ENTRIES[i] = "\u00a7" + codes[a] + "\u00a7" + codes[b] + "\u00a7r";
            }
        }
    }

    public ScoreboardManager(DGLavaRise plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        File file = new File(plugin.getDataFolder(), "scoreboard.yml");
        if (!file.exists()) plugin.saveResource("scoreboard.yml", false);
        sbConfig = YamlConfiguration.loadConfiguration(file);
        // PlaceholderAPI is always enabled - will auto-detect if plugin exists
    }

    public void startUpdating() {
        if (!sbConfig.getBoolean("scoreboard.enabled", true)) {
            plugin.getLogger().info("Scoreboard is disabled in config");
            return;
        }
        
        // Auto-detect PlaceholderAPI
        usePlaceholderAPI = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        
        int interval = sbConfig.getInt("scoreboard.update-interval-ticks", 10);
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateAll, 0L, interval);
        plugin.getLogger().info("Scoreboard started (PlaceholderAPI: " + usePlaceholderAPI + ", Interval: " + interval + " ticks)");
    }

    public void stopUpdating() {
        if (updateTask != null) { updateTask.cancel(); updateTask = null; }
    }

    public void removeAll() {
        for (Map.Entry<UUID, Scoreboard> entry : playerBoards.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null && p.isOnline()) {
                p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
            cleanupBoard(entry.getValue());
        }
        playerBoards.clear();
    }

    public void removePlayer(UUID uuid) {
        Scoreboard board = playerBoards.remove(uuid);
        if (board != null) {
            cleanupBoard(board);
            Player p = Bukkit.getPlayer(uuid);
            if (p != null && p.isOnline()) {
                p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
        }
    }

    private void cleanupBoard(Scoreboard board) {
        try {
            Objective obj = board.getObjective("lr");
            if (obj != null) obj.unregister();
        } catch (Exception ignored) {}
        for (int i = 0; i < ENTRIES.length; i++) {
            Team t = board.getTeam("line" + i);
            if (t != null) try { t.unregister(); } catch (Exception ignored) {}
        }
    }

    private void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            try { updatePlayer(p); }
            catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Scoreboard error for {0}: {1}", new Object[]{p.getName(), e.getMessage()});
            }
        }
    }

    private Scoreboard getOrCreateBoard(Player player) {
        return playerBoards.computeIfAbsent(player.getUniqueId(), k -> Bukkit.getScoreboardManager().getNewScoreboard());
    }

    private void updatePlayer(Player player) {
        Scoreboard board = getOrCreateBoard(player);
        if (player.getScoreboard() != board) {
            player.setScoreboard(board);
        }

        String titleRaw = sbConfig.getString("scoreboard.title", "<b>LAVA RISE</b>");
        Component title = mm.deserialize(titleRaw);

        Objective obj = board.getObjective("lr");
        if (obj == null) {
            obj = board.registerNewObjective("lr", Criteria.DUMMY, title);
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else if (!obj.displayName().equals(title)) {
            obj.displayName(title);
        }
        obj.numberFormat(NumberFormat.blank());

        List<Component> lines = buildLines(player);
        int lineCount = Math.min(lines.size(), ENTRIES.length);

        for (int i = 0; i < ENTRIES.length; i++) {
            String entry = ENTRIES[i];
            if (i < lineCount) {
                Team team = board.getTeam("line" + i);
                if (team == null) {
                    team = board.registerNewTeam("line" + i);
                    team.addEntry(entry);
                }
                Component newPrefix = lines.get(i);
                if (!team.prefix().equals(newPrefix)) team.prefix(newPrefix);
                if (!team.suffix().equals(Component.empty())) team.suffix(Component.empty());

                var score = obj.getScore(entry);
                int targetScore = ENTRIES.length - i;
                if (score.getScore() != targetScore) score.setScore(targetScore);
                score.numberFormat(NumberFormat.blank());
            } else {
                if (!board.getScores(entry).isEmpty()) board.resetScores(entry);
            }
        }
    }

    private List<Component> buildLines(Player player) {
        var em = plugin.getEventManager();
        var pt = plugin.getPlayerTracker();
        List<PlayerData> top = pt.getTopKillers(3);

        Map<String, String> placeholders = new HashMap<>();
        
        // Built-in placeholders
        placeholders.put("{player}", player.getName());
        placeholders.put("{lava_y}", String.valueOf(em.getCurrentLavaY()));
        placeholders.put("{time}", em.getRemainingTimeFormatted());
        placeholders.put("{alive}", String.valueOf(pt.getAliveOnlineCount()));
        placeholders.put("{speed}", String.format("%.1f", em.getMultiplier()));
        placeholders.put("{loot_next}", plugin.getLootManager() != null ? plugin.getLootManager().getNextLootFormatted() : "N/A");

        for (int i = 0; i < 3; i++) {
            String num = String.valueOf(i + 1);
            if (i < top.size()) {
                placeholders.put("{rank" + num + "_name}", top.get(i).getName());
                placeholders.put("{rank" + num + "_kills}", String.valueOf(top.get(i).getKills()));
            } else {
                String emptyLine = sbConfig.getString("scoreboard.rank-empty", " <dark_gray>#{rank} ---</dark_gray>")
                        .replace("{rank}", num);
                placeholders.put("{rank" + num + "_name}", "---");
                placeholders.put("{rank" + num + "_kills}", "");
                placeholders.put("{rank" + num + "_empty}", emptyLine);
            }
        }

        List<String> rawLines = sbConfig.getStringList("scoreboard.lines");
        java.util.List<Component> result = new java.util.ArrayList<>();

        for (String raw : rawLines) {
            if (raw == null) raw = "";
            
            // Replace built-in placeholders first
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                raw = raw.replace(entry.getKey(), entry.getValue());
            }
            
            // Replace PlaceholderAPI placeholders if enabled
            if (usePlaceholderAPI) {
                raw = replacePlaceholderAPIPlaceholders(raw, player);
            }
            
            result.add(mm.deserialize(raw));
        }

        if (em.isPaused()) {
            String pausedRaw = sbConfig.getString("scoreboard.paused-line", " <b><gradient:#FFFF55:#FFD700>⏸ PAUSED</gradient></b>");
            result.add(mm.deserialize(pausedRaw));
        }

        return result;
    }
    
    private String replacePlaceholderAPIPlaceholders(String text, Player player) {
        if (text == null || text.isEmpty()) return text;
        
        // Check if text contains any PlaceholderAPI placeholders
        if (!text.contains("%lavarise_")) return text;
        
        try {
            // Use PlaceholderAPI to replace placeholders
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to replace PlaceholderAPI placeholders: " + e.getMessage());
            return text;
        }
    }

    public void setPlayerGlowColor(Player player, String teamName, NamedTextColor color) {
        try {
            Scoreboard board = getOrCreateBoard(player);
            for (Team t : board.getTeams()) {
                if (t.getName().startsWith("lr_pglow_")) {
                    t.removeEntry(player.getName());
                }
            }
            Team glowTeam = board.getTeam(teamName);
            if (glowTeam == null) glowTeam = board.registerNewTeam(teamName);
            glowTeam.color(color);
            if (!glowTeam.hasEntry(player.getName())) glowTeam.addEntry(player.getName());
        } catch (Exception ignored) {}
    }

    public void removePlayerGlow(Player player) {
        try {
            Scoreboard board = getOrCreateBoard(player);
            for (Team t : board.getTeams()) {
                if (t.getName().startsWith("lr_pglow_")) {
                    t.removeEntry(player.getName());
                }
            }
        } catch (Exception ignored) {}
    }

    public boolean isSharedWithDGChat() {
        return false;
    }
}
