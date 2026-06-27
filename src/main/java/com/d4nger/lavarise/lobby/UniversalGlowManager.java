package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Universal glow system that works with TAB plugin and all other plugins.
 * Uses the MAIN scoreboard instead of per-player scoreboards to avoid conflicts.
 * Based on xGlow plugin architecture for maximum compatibility.
 */
public class UniversalGlowManager {
    
    private final DGLavaRise plugin;
    private Scoreboard mainScoreboard;
    private final Map<UUID, String> playerGlowTeams = new HashMap<>();
    
    // Color name to ChatColor mapping for glow teams
    private static final Map<String, ChatColor> COLOR_MAP = new HashMap<>();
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
    
    /**
     * Initialize main scoreboard reference
     */
    private void initMainScoreboard() {
        try {
            mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        } catch (Exception e) {
            plugin.getLogger().warning("[UniversalGlow] Failed to get main scoreboard: " + e.getMessage());
        }
    }
    
    /**
     * Apply glow effect to a player with specific color
     * This works with TAB plugin and all other scoreboard-based plugins
     * 
     * @param player Player to apply glow to
     * @param colorName Color name (red, blue, green, yellow, aqua, gold, etc.)
     */
    public void applyGlow(Player player, String colorName) {
        if (player == null || !player.isOnline()) return;
        
        initMainScoreboard();
        if (mainScoreboard == null) {
            plugin.getLogger().warning("[UniversalGlow] Main scoreboard is null!");
            return;
        }
        
        // Remove existing glow first
        removeGlow(player);
        
        // Get ChatColor from name
        ChatColor chatColor = COLOR_MAP.getOrDefault(colorName.toLowerCase(), ChatColor.WHITE);
        
        // Create or get team on MAIN scoreboard
        String teamName = "lr_glow_" + colorName.toLowerCase();
        Team team = mainScoreboard.getTeam(teamName);
        
        if (team == null) {
            try {
                team = mainScoreboard.registerNewTeam(teamName);
                team.setColor(chatColor);
                team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
            } catch (Exception e) {
                plugin.getLogger().warning("[UniversalGlow] Failed to create team " + teamName + ": " + e.getMessage());
                return;
            }
        }
        
        // Add player to team
        try {
            team.addEntry(player.getName());
            playerGlowTeams.put(player.getUniqueId(), teamName);
            
            // Set player glowing (this is client-side and works with any scoreboard)
            player.setGlowing(true);
            
            plugin.getLogger().info("[UniversalGlow] Applied " + colorName + " glow to " + player.getName());
        } catch (Exception e) {
            plugin.getLogger().warning("[UniversalGlow] Failed to add " + player.getName() + " to team: " + e.getMessage());
        }
    }
    
    /**
     * Apply glow with ChatColor directly
     */
    public void applyGlow(Player player, ChatColor color) {
        if (player == null || !player.isOnline()) return;
        
        // Find color name from ChatColor
        for (Map.Entry<String, ChatColor> entry : COLOR_MAP.entrySet()) {
            if (entry.getValue() == color) {
                applyGlow(player, entry.getKey());
                return;
            }
        }
        
        // Fallback to white if not found
        applyGlow(player, "white");
    }
    
    /**
     * Remove glow effect from player
     */
    public void removeGlow(Player player) {
        if (player == null) return;
        
        initMainScoreboard();
        if (mainScoreboard == null) return;
        
        UUID playerId = player.getUniqueId();
        String teamName = playerGlowTeams.remove(playerId);
        
        // Remove from current glow team
        if (teamName != null) {
            Team team = mainScoreboard.getTeam(teamName);
            if (team != null) {
                try {
                    team.removeEntry(player.getName());
                } catch (Exception e) {
                    plugin.getLogger().warning("[UniversalGlow] Failed to remove " + player.getName() + " from team: " + e.getMessage());
                }
            }
        }
        
        // Also check if player is on any lr_glow_ team (safety cleanup)
        Team currentTeam = mainScoreboard.getEntryTeam(player.getName());
        if (currentTeam != null && currentTeam.getName().startsWith("lr_glow_")) {
            try {
                currentTeam.removeEntry(player.getName());
            } catch (Exception ignored) {}
        }
        
        // Stop glowing
        try {
            player.setGlowing(false);
        } catch (Exception ignored) {}
    }
    
    /**
     * Remove all glow effects from all players
     * Call this when plugin disables
     */
    public void removeAllGlowEffects() {
        for (UUID uuid : playerGlowTeams.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                removeGlow(player);
            }
        }
        playerGlowTeams.clear();
    }
    
    /**
     * Check if player has active glow
     */
    public boolean hasGlow(Player player) {
        if (player == null) return false;
        return playerGlowTeams.containsKey(player.getUniqueId());
    }
    
    /**
     * Get player's current glow color name
     */
    public String getGlowColor(Player player) {
        if (player == null) return null;
        String teamName = playerGlowTeams.get(player.getUniqueId());
        if (teamName == null) return null;
        return teamName.replace("lr_glow_", "");
    }
    
    /**
     * Convert Bukkit Color to ChatColor (approximate)
     */
    public static ChatColor colorToChatColor(Color color) {
        ChatColor closest = ChatColor.WHITE;
        double minDistance = Double.MAX_VALUE;
        
        // Standard Minecraft color RGB values
        int[][] colorRGB = {
            {0, 0, 0},       // BLACK
            {0, 0, 170},     // DARK_BLUE
            {0, 170, 0},     // DARK_GREEN
            {0, 170, 170},   // DARK_AQUA
            {170, 0, 0},     // DARK_RED
            {170, 0, 170},   // DARK_PURPLE
            {255, 170, 0},   // GOLD
            {170, 170, 170}, // GRAY
            {85, 85, 85},    // DARK_GRAY
            {85, 85, 255},   // BLUE
            {85, 255, 85},   // GREEN
            {85, 255, 255},  // AQUA
            {255, 85, 85},   // RED
            {255, 85, 255},  // LIGHT_PURPLE
            {255, 255, 85},  // YELLOW
            {255, 255, 255}  // WHITE
        };
        
        ChatColor[] chatColors = {
            ChatColor.BLACK, ChatColor.DARK_BLUE, ChatColor.DARK_GREEN, ChatColor.DARK_AQUA,
            ChatColor.DARK_RED, ChatColor.DARK_PURPLE, ChatColor.GOLD, ChatColor.GRAY,
            ChatColor.DARK_GRAY, ChatColor.BLUE, ChatColor.GREEN, ChatColor.AQUA,
            ChatColor.RED, ChatColor.LIGHT_PURPLE, ChatColor.YELLOW, ChatColor.WHITE
        };
        
        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
        
        for (int i = 0; i < colorRGB.length; i++) {
            double dr = colorRGB[i][0] - r;
            double dg = colorRGB[i][1] - g;
            double db = colorRGB[i][2] - b;
            double distance = Math.sqrt(dr * dr + dg * dg + db * db);
            
            if (distance < minDistance) {
                minDistance = distance;
                closest = chatColors[i];
            }
        }
        
        return closest;
    }
}
