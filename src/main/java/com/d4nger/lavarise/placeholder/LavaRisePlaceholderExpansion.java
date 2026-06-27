package com.d4nger.lavarise.placeholder;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * PlaceholderAPI expansion for DG_LavaRise
 * Provides placeholders for TAB plugin and other plugins
 * All placeholders start with %lavarise_%
 */
public class LavaRisePlaceholderExpansion extends PlaceholderExpansion {

    private final DGLavaRise plugin;

    public LavaRisePlaceholderExpansion(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "lavarise";
    }

    @Override
    public @NotNull String getAuthor() {
        return "D4NGER";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true; // Keep this expansion registered across reloads
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        EventManager eventManager = plugin.getEventManager();
        PlayerTracker playerTracker = plugin.getPlayerTracker();

        // Player info
        switch (params.toLowerCase()) {
            case "player_name":
                return player.getName();
            
            case "player_displayname":
                return player.getDisplayName();

            // Event status
            case "event_running":
                return String.valueOf(eventManager.isRunning());
            
            case "event_paused":
                return String.valueOf(eventManager.isPaused());
            
            case "event_state":
                if (!eventManager.isRunning()) return "Not Started";
                if (eventManager.isPaused()) return "Paused";
                return "Running";

            // Lava information
            case "lava_y":
                return String.valueOf(eventManager.getCurrentLavaY());
            
            case "lava_level":
                return String.valueOf(eventManager.getCurrentLavaY());
            
            case "lava_speed":
                return String.format("%.1f", eventManager.getMultiplier());
            
            case "lava_speed_formatted":
                return String.format("%.1fx", eventManager.getMultiplier());

            // Time information
            case "time_remaining":
                return eventManager.getRemainingTimeFormatted();
            
            case "time_remaining_ticks":
                return String.valueOf(eventManager.getRemainingTicks());
            
            case "time_elapsed":
                long elapsedSeconds = eventManager.getElapsedTicks() / 20;
                long elapsedMin = elapsedSeconds / 60;
                long elapsedSec = elapsedSeconds % 60;
                return elapsedMin + "m " + elapsedSec + "s";
            
            case "time_elapsed_ticks":
                return String.valueOf(eventManager.getElapsedTicks());

            // Player statistics
            case "alive_count":
            case "alive_players":
                return String.valueOf(playerTracker.getAliveOnlineCount());
            
            case "spectator_count":
                return String.valueOf(playerTracker.getSpectators().size());
            
            case "total_players":
            case "total_tracked":
                return String.valueOf(playerTracker.getTotalTrackedCount());
            
            case "player_kills":
                com.d4nger.lavarise.player.PlayerData data = playerTracker.getData(player.getUniqueId());
                return data != null ? String.valueOf(data.getKills()) : "0";
            
            case "player_deaths":
                return "0"; // Deaths not tracked in current system
            
            case "player_survival_time":
                com.d4nger.lavarise.player.PlayerData data3 = playerTracker.getData(player.getUniqueId());
                if (data3 != null) {
                    long ticks = data3.getSurvivalTicks();
                    long seconds = ticks / 20;
                    return (seconds / 60) + "m " + (seconds % 60) + "s";
                }
                return "0s";
            
            case "player_rank":
                // Calculate player rank based on kills
                var topKillers = playerTracker.getTopKillers(playerTracker.getTotalTrackedCount());
                int rank = 1;
                for (var pd : topKillers) {
                    if (pd.getUuid().equals(player.getUniqueId())) {
                        return String.valueOf(rank);
                    }
                    rank++;
                }
                return "N/A";

            // Top killers leaderboard
            case "top1_name":
            case "rank1_name":
                return getTopPlayerName(0);
            
            case "top1_kills":
            case "rank1_kills":
                return getTopPlayerKills(0);
            
            case "top2_name":
            case "rank2_name":
                return getTopPlayerName(1);
            
            case "top2_kills":
            case "rank2_kills":
                return getTopPlayerKills(1);
            
            case "top3_name":
            case "rank3_name":
                return getTopPlayerName(2);
            
            case "top3_kills":
            case "rank3_kills":
                return getTopPlayerKills(2);

            // Loot information
            case "loot_next":
            case "next_loot":
                return plugin.getLootManager() != null ? 
                    plugin.getLootManager().getNextLootFormatted() : "N/A";
            
            case "loot_next_ticks":
            case "next_loot_ticks":
                return plugin.getLootManager() != null ? 
                    String.valueOf(plugin.getLootManager().getTicksUntilNext()) : "N/A";

            // Arena information
            case "arena_name":
                return plugin.getArenaManager() != null && plugin.getArenaManager().getArena() != null ? 
                    plugin.getArenaManager().getArena().getWorldName() : "None";
            
            case "border_size":
                if (plugin.getArenaManager() != null && plugin.getArenaManager().getArena() != null) {
                    var arena = plugin.getArenaManager().getArena();
                    double width = arena.getMaxX() - arena.getMinX();
                    return String.valueOf((int) width);
                }
                return "N/A";

            default:
                return null; // Placeholder not found
        }
    }

    private String getTopPlayerName(int index) {
        List<PlayerData> top = plugin.getPlayerTracker().getTopKillers(3);
        if (index < top.size()) {
            return top.get(index).getName();
        }
        return "---";
    }

    private String getTopPlayerKills(int index) {
        List<PlayerData> top = plugin.getPlayerTracker().getTopKillers(3);
        if (index < top.size()) {
            return String.valueOf(top.get(index).getKills());
        }
        return "0";
    }
}
