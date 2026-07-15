package com.d4nger.lavarise.scoreboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import me.clip.placeholderapi.PlaceholderAPI;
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
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/scoreboard/ScoreboardManager.class */
public class ScoreboardManager {
    private final DGLavaRise plugin;
    private BukkitTask updateTask;
    private FileConfiguration sbConfig;
    private static final String[] ENTRIES = new String[20];
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Scoreboard> playerBoards = new ConcurrentHashMap();
    private boolean usePlaceholderAPI = false;

    static {
        String[] codes = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "a", "b", "c", "d", "e", "f"};
        for (int i = 0; i < 20; i++) {
            if (i < 16) {
                ENTRIES[i] = "§" + codes[i] + "§r";
            } else {
                int a = i - 16;
                int b = (i - 15) % 16;
                ENTRIES[i] = "§" + codes[a] + "§" + codes[b] + "§r";
            }
        }
    }

    public ScoreboardManager(DGLavaRise plugin) {
        this.plugin = plugin;
        loadConfig();
    }

    public void loadConfig() {
        File file = new File(this.plugin.getDataFolder(), "scoreboard.yml");
        if (!file.exists()) {
            this.plugin.saveResource("scoreboard.yml", false);
        }
        this.sbConfig = YamlConfiguration.loadConfiguration(file);
    }

    public void startUpdating() {
        if (!this.sbConfig.getBoolean("scoreboard.enabled", true)) {
            this.plugin.getLogger().info("Scoreboard is disabled in config");
            return;
        }
        this.usePlaceholderAPI = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        int interval = this.sbConfig.getInt("scoreboard.update-interval-ticks", 10);
        this.updateTask = Bukkit.getScheduler().runTaskTimer(this.plugin, this::updateAll, 0L, interval);
        this.plugin.getLogger().info("Scoreboard started (PlaceholderAPI: " + this.usePlaceholderAPI + ", Interval: " + interval + " ticks)");
    }

    public void stopUpdating() {
        if (this.updateTask != null) {
            this.updateTask.cancel();
            this.updateTask = null;
        }
    }

    public void removeAll() {
        for (Map.Entry<UUID, Scoreboard> entry : this.playerBoards.entrySet()) {
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p != null && p.isOnline()) {
                p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
            cleanupBoard(entry.getValue());
        }
        this.playerBoards.clear();
    }

    public void removePlayer(UUID uuid) {
        Scoreboard board = this.playerBoards.remove(uuid);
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
            if (obj != null) {
                obj.unregister();
            }
        } catch (Exception e) {
        }
        for (int i = 0; i < ENTRIES.length; i++) {
            Team t = board.getTeam("line" + i);
            if (t != null) {
                try {
                    t.unregister();
                } catch (Exception e2) {
                }
            }
        }
    }

    private void updateAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                updatePlayer(p);
            } catch (Exception e) {
                this.plugin.getLogger().log(Level.WARNING, "Scoreboard error for {0}: {1}", new Object[]{p.getName(), e.getMessage()});
            }
        }
    }

    private Scoreboard getOrCreateBoard(Player player) {
        return this.playerBoards.computeIfAbsent(player.getUniqueId(), k -> {
            return Bukkit.getScoreboardManager().getNewScoreboard();
        });
    }

    private void updatePlayer(Player player) {
        Scoreboard board = getOrCreateBoard(player);
        if (player.getScoreboard() != board) {
            player.setScoreboard(board);
        }
        String titleRaw = this.sbConfig.getString("scoreboard.title", "<b>LAVA RISE</b>");
        Component title = this.mm.deserialize(titleRaw);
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
                if (!team.prefix().equals(newPrefix)) {
                    team.prefix(newPrefix);
                }
                if (!team.suffix().equals(Component.empty())) {
                    team.suffix(Component.empty());
                }
                Score score = obj.getScore(entry);
                int targetScore = ENTRIES.length - i;
                if (score.getScore() != targetScore) {
                    score.setScore(targetScore);
                }
                score.numberFormat(NumberFormat.blank());
            } else if (!board.getScores(entry).isEmpty()) {
                board.resetScores(entry);
            }
        }
    }

    private List<Component> buildLines(Player player) {
        EventManager em = this.plugin.getEventManager();
        PlayerTracker pt = this.plugin.getPlayerTracker();
        List<PlayerData> top = pt.getTopKillers(3);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("{player}", player.getName());
        placeholders.put("{lava_y}", String.valueOf(em.getCurrentLavaY()));
        placeholders.put("{time}", em.getRemainingTimeFormatted());
        placeholders.put("{alive}", String.valueOf(pt.getAliveOnlineCount()));
        placeholders.put("{speed}", String.format("%.1f", Double.valueOf(em.getMultiplier())));
        placeholders.put("{loot_next}", this.plugin.getLootManager() != null ? this.plugin.getLootManager().getNextLootFormatted() : "N/A");
        for (int i = 0; i < 3; i++) {
            String num = String.valueOf(i + 1);
            if (i < top.size()) {
                placeholders.put("{rank" + num + "_name}", top.get(i).getName());
                placeholders.put("{rank" + num + "_kills}", String.valueOf(top.get(i).getKills()));
            } else {
                String emptyLine = this.sbConfig.getString("scoreboard.rank-empty", " <dark_gray>#{rank} ---</dark_gray>").replace("{rank}", num);
                placeholders.put("{rank" + num + "_name}", "---");
                placeholders.put("{rank" + num + "_kills}", "");
                placeholders.put("{rank" + num + "_empty}", emptyLine);
            }
        }
        List<String> rawLines = this.sbConfig.getStringList("scoreboard.lines");
        List<Component> result = new ArrayList<>();
        for (String raw : rawLines) {
            if (raw == null) {
                raw = "";
            }
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                raw = raw.replace(entry.getKey(), entry.getValue());
            }
            if (this.usePlaceholderAPI) {
                raw = replacePlaceholderAPIPlaceholders(raw, player);
            }
            result.add(this.mm.deserialize(raw));
        }
        if (em.isPaused()) {
            String pausedRaw = this.sbConfig.getString("scoreboard.paused-line", " <b><gradient:#FFFF55:#FFD700>⏸ PAUSED</gradient></b>");
            result.add(this.mm.deserialize(pausedRaw));
        }
        return result;
    }

    private String replacePlaceholderAPIPlaceholders(String text, Player player) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        if (!text.contains("%lavarise_")) {
            return text;
        }
        try {
            return PlaceholderAPI.setPlaceholders(player, text);
        } catch (Exception e) {
            this.plugin.getLogger().warning("Failed to replace PlaceholderAPI placeholders: " + e.getMessage());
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
            if (glowTeam == null) {
                glowTeam = board.registerNewTeam(teamName);
            }
            glowTeam.color(color);
            if (!glowTeam.hasEntry(player.getName())) {
                glowTeam.addEntry(player.getName());
            }
        } catch (Exception e) {
        }
    }

    public void removePlayerGlow(Player player) {
        try {
            Scoreboard board = getOrCreateBoard(player);
            for (Team t : board.getTeams()) {
                if (t.getName().startsWith("lr_pglow_")) {
                    t.removeEntry(player.getName());
                }
            }
        } catch (Exception e) {
        }
    }

    public boolean isSharedWithDGChat() {
        return false;
    }
}
