package com.d4nger.lavarise.placeholder;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import java.util.List;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/placeholder/LavaRisePlaceholderExpansion.class */
public class LavaRisePlaceholderExpansion extends PlaceholderExpansion {
    private final DGLavaRise plugin;

    public LavaRisePlaceholderExpansion(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "lavarise";
    }

    @NotNull
    public String getAuthor() {
        return "D4NGER";
    }

    @NotNull
    public String getVersion() {
        return this.plugin.getDescription().getVersion();
    }

    public boolean persist() {
        return true;
    }

    @Nullable
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        EventManager eventManager;
        PlayerTracker playerTracker;
        if (player == null) {
            return "";
        }
        eventManager = this.plugin.getEventManager();
        playerTracker = this.plugin.getPlayerTracker();
        switch (params.toLowerCase()) {
            case "player_name":
                return player.getName();
            case "player_displayname":
                return player.getDisplayName();
            case "event_running":
                return String.valueOf(eventManager.isRunning());
            case "event_paused":
                return String.valueOf(eventManager.isPaused());
            case "event_state":
                return !eventManager.isRunning() ? "Not Started" : eventManager.isPaused() ? "Paused" : "Running";
            case "lava_y":
                return String.valueOf(eventManager.getCurrentLavaY());
            case "lava_level":
                return String.valueOf(eventManager.getCurrentLavaY());
            case "lava_speed":
                return String.format("%.1f", Double.valueOf(eventManager.getMultiplier()));
            case "lava_speed_formatted":
                return String.format("%.1fx", Double.valueOf(eventManager.getMultiplier()));
            case "time_remaining":
                return eventManager.getRemainingTimeFormatted();
            case "time_remaining_ticks":
                return String.valueOf(eventManager.getRemainingTicks());
            case "time_elapsed":
                long elapsedSeconds = eventManager.getElapsedTicks() / 20;
                long elapsedMin = elapsedSeconds / 60;
                long j = elapsedSeconds % 60;
                return elapsedMin + "m " + elapsedMin + "s";
            case "time_elapsed_ticks":
                return String.valueOf(eventManager.getElapsedTicks());
            case "alive_count":
            case "alive_players":
                return String.valueOf(playerTracker.getAliveOnlineCount());
            case "spectator_count":
                return String.valueOf(playerTracker.getSpectators().size());
            case "total_players":
            case "total_tracked":
                return String.valueOf(playerTracker.getTotalTrackedCount());
            case "player_kills":
                PlayerData data = playerTracker.getData(player.getUniqueId());
                return data != null ? String.valueOf(data.getKills()) : "0";
            case "player_deaths":
                return "0";
            case "player_survival_time":
                PlayerData data3 = playerTracker.getData(player.getUniqueId());
                if (data3 != null) {
                    long ticks = data3.getSurvivalTicks();
                    long seconds = ticks / 20;
                    long j2 = seconds / 60;
                    long j3 = seconds % 60;
                    return j2 + "m " + j2 + "s";
                }
                return "0s";
            case "player_rank":
                List<PlayerData> topKillers = playerTracker.getTopKillers(playerTracker.getTotalTrackedCount());
                int rank = 1;
                for (PlayerData pd : topKillers) {
                    if (pd.getUuid().equals(player.getUniqueId())) {
                        return String.valueOf(rank);
                    }
                    rank++;
                }
                return "N/A";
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
            case "loot_next":
            case "next_loot":
                return this.plugin.getLootManager() != null ? this.plugin.getLootManager().getNextLootFormatted() : "N/A";
            case "loot_next_ticks":
            case "next_loot_ticks":
                return this.plugin.getLootManager() != null ? String.valueOf(this.plugin.getLootManager().getTicksUntilNext()) : "N/A";
            case "arena_name":
                return (this.plugin.getArenaManager() == null || this.plugin.getArenaManager().getArena() == null) ? "None" : this.plugin.getArenaManager().getArena().getWorldName();
            case "border_size":
                if (this.plugin.getArenaManager() != null && this.plugin.getArenaManager().getArena() != null) {
                    Arena arena = this.plugin.getArenaManager().getArena();
                    double width = arena.getMaxX() - arena.getMinX();
                    return String.valueOf((int) width);
                }
                return "N/A";
            default:
                return null;
        }
    }

    private String getTopPlayerName(int index) {
        List<PlayerData> top = this.plugin.getPlayerTracker().getTopKillers(3);
        if (index < top.size()) {
            return top.get(index).getName();
        }
        return "---";
    }

    private String getTopPlayerKills(int index) {
        List<PlayerData> top = this.plugin.getPlayerTracker().getTopKillers(3);
        if (index < top.size()) {
            return String.valueOf(top.get(index).getKills());
        }
        return "0";
    }
}
