package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/lobby/UniversalGlowManager.class */
public class UniversalGlowManager {
    private final DGLavaRise plugin;
    private Scoreboard mainScoreboard;
    private final Map<UUID, String> playerGlowTeams = new HashMap();
    private static final Map<String, ChatColor> COLOR_MAP = new HashMap();

    static {
        COLOR_MAP.put("red", ChatColor.RED);
        COLOR_MAP.put("blue", ChatColor.BLUE);
        COLOR_MAP.put("green", ChatColor.GREEN);
        COLOR_MAP.put("yellow", ChatColor.YELLOW);
        COLOR_MAP.put("aqua", ChatColor.AQUA);
        COLOR_MAP.put("gold", ChatColor.GOLD);
        COLOR_MAP.put("dark_purple", ChatColor.DARK_PURPLE);
        COLOR_MAP.put("light_purple", ChatColor.LIGHT_PURPLE);
        COLOR_MAP.put("white", ChatColor.WHITE);
        COLOR_MAP.put("gray", ChatColor.GRAY);
        COLOR_MAP.put("dark_gray", ChatColor.DARK_GRAY);
        COLOR_MAP.put("black", ChatColor.BLACK);
        COLOR_MAP.put("dark_blue", ChatColor.DARK_BLUE);
        COLOR_MAP.put("dark_green", ChatColor.DARK_GREEN);
        COLOR_MAP.put("dark_red", ChatColor.DARK_RED);
        COLOR_MAP.put("dark_aqua", ChatColor.DARK_AQUA);
    }

    public UniversalGlowManager(DGLavaRise plugin) {
        this.plugin = plugin;
        initMainScoreboard();
    }

    private void initMainScoreboard() {
        try {
            if (Bukkit.getScoreboardManager() != null) {
                this.mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            }
        } catch (Exception e) {
            this.plugin.getLogger().warning("[UniversalGlow] Failed to get main scoreboard: " + e.getMessage());
        }
    }

    public void applyGlow(Player player, String colorName) {
        if (player == null || !player.isOnline()) {
            return;
        }
        initMainScoreboard();
        if (this.mainScoreboard == null) {
            this.plugin.getLogger().warning("[UniversalGlow] Main scoreboard is null!");
            return;
        }
        ChatColor chatColor = COLOR_MAP.getOrDefault(colorName.toLowerCase(), ChatColor.WHITE);
        String teamName = buildTeamName(colorName);
        removeGlow(player);
        Team mainTeam = getOrCreateGlowTeam(this.mainScoreboard, teamName, chatColor);
        if (mainTeam == null) {
            return;
        }
        try {
            mainTeam.addEntry(player.getName());
        } catch (Exception e) {
            this.plugin.getLogger().warning("[UniversalGlow] Failed to add " + player.getName() + " to main team: " + e.getMessage());
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer != null && viewer.isOnline()) {
                try {
                    Scoreboard board = viewer.getScoreboard();
                    if (board != null) {
                        Team viewerTeam = getOrCreateGlowTeam(board, teamName, chatColor);
                        if (viewerTeam != null) {
                            viewerTeam.addEntry(player.getName());
                        }
                    }
                } catch (Exception e2) {
                    this.plugin.getLogger().fine("[UniversalGlow] Viewer scoreboard sync failed for " + viewer.getName() + ": " + e2.getMessage());
                }
            }
        }
        this.playerGlowTeams.put(player.getUniqueId(), teamName);
        try {
            player.setGlowing(true);
        } catch (Exception e3) {
        }
    }

    public void applyGlow(Player player, ChatColor color) {
        if (player == null || !player.isOnline()) {
            return;
        }
        for (Map.Entry<String, ChatColor> entry : COLOR_MAP.entrySet()) {
            if (entry.getValue() == color) {
                applyGlow(player, entry.getKey());
                return;
            }
        }
        applyGlow(player, "white");
    }

    public void removeGlow(Player player) {
        Team team;
        if (player == null) {
            return;
        }
        String teamName = this.playerGlowTeams.remove(player.getUniqueId());
        initMainScoreboard();
        if (this.mainScoreboard != null && teamName != null && (team = this.mainScoreboard.getTeam(teamName)) != null) {
            try {
                team.removeEntry(player.getName());
            } catch (Exception e) {
            }
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer != null && viewer.isOnline()) {
                try {
                    Scoreboard board = viewer.getScoreboard();
                    if (board != null) {
                        Team team2 = teamName != null ? board.getTeam(teamName) : null;
                        if (team2 != null) {
                            team2.removeEntry(player.getName());
                        }
                        Team currentTeam = board.getEntryTeam(player.getName());
                        if (currentTeam != null && currentTeam.getName().startsWith("lrg_")) {
                            currentTeam.removeEntry(player.getName());
                        }
                    }
                } catch (Exception e2) {
                }
            }
        }
        try {
            player.setGlowing(false);
        } catch (Exception e3) {
        }
    }

    public void removeAllGlowEffects() {
        for (UUID uuid : new HashMap(this.playerGlowTeams).keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                removeGlow(player);
            }
        }
        this.playerGlowTeams.clear();
    }

    public boolean hasGlow(Player player) {
        return player != null && this.playerGlowTeams.containsKey(player.getUniqueId());
    }

    public String getGlowColor(Player player) {
        String teamName;
        if (player == null || (teamName = this.playerGlowTeams.get(player.getUniqueId())) == null) {
            return null;
        }
        return teamName.substring("lrg_".length());
    }

    private String buildTeamName(String colorName) {
        String sanitized = colorName.toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (sanitized.length() > 12) {
            sanitized = sanitized.substring(0, 12);
        }
        return "lrg_" + sanitized;
    }

    private Team getOrCreateGlowTeam(Scoreboard scoreboard, String teamName, ChatColor color) {
        try {
            Team team = scoreboard.getTeam(teamName);
            if (team == null) {
                team = scoreboard.registerNewTeam(teamName);
            }
            team.setColor(color);
            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            return team;
        } catch (IllegalArgumentException ex) {
            this.plugin.getLogger().warning("[UniversalGlow] Could not create/get team '" + teamName + "': " + ex.getMessage());
            return null;
        } catch (NoClassDefFoundError err) {
            this.plugin.getLogger().warning("[UniversalGlow] Scoreboard Team options unsupported: " + err.getMessage());
            return null;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static ChatColor colorToChatColor(Color color) {
        ChatColor closest = ChatColor.WHITE;
        double minDistance = Double.MAX_VALUE;
        int[] iArr = {new int[]{0, 0, 0}, new int[]{0, 0, 170}, new int[]{0, 170, 0}, new int[]{0, 170, 170}, new int[]{170, 0, 0}, new int[]{170, 0, 170}, new int[]{255, 170, 0}, new int[]{170, 170, 170}, new int[]{85, 85, 85}, new int[]{85, 85, 255}, new int[]{85, 255, 85}, new int[]{85, 255, 255}, new int[]{255, 85, 85}, new int[]{255, 85, 255}, new int[]{255, 255, 85}, new int[]{255, 255, 255}};
        ChatColor[] chatColors = {ChatColor.BLACK, ChatColor.DARK_BLUE, ChatColor.DARK_GREEN, ChatColor.DARK_AQUA, ChatColor.DARK_RED, ChatColor.DARK_PURPLE, ChatColor.GOLD, ChatColor.GRAY, ChatColor.DARK_GRAY, ChatColor.BLUE, ChatColor.GREEN, ChatColor.AQUA, ChatColor.RED, ChatColor.LIGHT_PURPLE, ChatColor.YELLOW, ChatColor.WHITE};
        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
        for (int i = 0; i < iArr.length; i++) {
            double dr = iArr[i][0] - r;
            double dg = iArr[i][1] - g;
            double db = iArr[i][2] - b;
            double distance = Math.sqrt((dr * dr) + (dg * dg) + (db * db));
            if (distance < minDistance) {
                minDistance = distance;
                closest = chatColors[i];
            }
        }
        return closest;
    }

    public boolean isTabPresent() {
        Plugin tab = Bukkit.getPluginManager().getPlugin("TAB");
        return tab != null && tab.isEnabled();
    }
}
