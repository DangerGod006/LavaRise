package com.d4nger.lavarise.player;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * @author WAHAJ
 */
public class PlayerTracker {

    private final DGLavaRise plugin;
    private final Map<UUID, PlayerData> players = new ConcurrentHashMap<>();
    private final Set<UUID> spectators = ConcurrentHashMap.newKeySet();
    private boolean matchActive = false;

    public PlayerTracker(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    /**
     * Full reset - clears everything
     */
    public void reset() {
        for (var task : disconnectTimers.values()) {
            task.cancel();
        }
        disconnectTimers.clear();
        players.clear();
        spectators.clear();
        matchActive = false;
    }

    /**
     * Set match active state - when true, new joiners auto-tracked
     */
    public void setMatchActive(boolean active) {
        this.matchActive = active;
    }

    public boolean isMatchActive() {
        return matchActive;
    }

    /**
     * Snapshot all current valid players into tracker
     * Called when match actually starts (after countdown)
     */
    public void snapshotPlayers() {
        players.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (shouldTrack(player)) {
                PlayerData data = new PlayerData(player.getUniqueId(), player.getName());
                data.setJoinTimeTicks(System.currentTimeMillis());
                players.put(player.getUniqueId(), data);
            }
        }
        matchActive = true;
    }

    /**
     * Check if player should be tracked
     * OP = not tracked (admin)
     * Spectator mode = not tracked
     * Manually added spectator = not tracked
     * Vanished = not tracked
     */
    public boolean shouldTrack(Player player) {
        if (player == null) {
            return false;
        }
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }
        if (spectators.contains(player.getUniqueId())) {
            return false;
        }
        if (player.hasMetadata("vanished")) {
            return false;
        }
        return true;
    }

    /**
     * Add player mid-match (new joiner or force join)
     * Called when matchActive = true and a new player joins server
     */
    public void addPlayer(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();

        if (players.containsKey(uuid)) {
            return;
        }
        if (spectators.contains(uuid)) {
            return;
        }

        PlayerData data = new PlayerData(uuid, player.getName());
        data.setJoinTimeTicks(System.currentTimeMillis());
        players.put(uuid, data);
    }

    /**
     * Add player only if match is active and player should be tracked
     * Returns true if player was added
     */
    public boolean tryAutoAdd(Player player) {
        if (!matchActive) {
            return false;
        }
        if (!shouldTrack(player)) return false;
        if (players.containsKey(player.getUniqueId())) return false;

        addPlayer(player);
        return true;
    }

    /**
     * Eliminate player - mark as dead, record survival time
     */
    public void eliminatePlayer(UUID uuid) {
        PlayerData data = players.get(uuid);
        if (data != null && data.isAlive()) {
            data.setAlive(false);
        }
    }

    /**
     * Add player as spectator - removes from tracked players
     */
    public void addSpectator(UUID uuid) {
        spectators.add(uuid);
        players.remove(uuid);
    }

    /**
     * Remove from spectator list
     */
    public void removeSpectator(UUID uuid) {
        spectators.remove(uuid);
    }

    /**
     * Check if UUID is marked spectator
     */
    public boolean isSpectator(UUID uuid) {
        return spectators.contains(uuid);
    }

    /**
     * Check if player is being tracked in this match
     */
    public boolean isTracked(UUID uuid) {
        return players.containsKey(uuid);
    }

    /**
     * Check if tracked player is still alive
     */
    public boolean isAlive(UUID uuid) {
        PlayerData data = players.get(uuid);
        return data != null && data.isAlive();
    }

    /**
     * Get player data by UUID
     */
    public PlayerData getData(UUID uuid) {
        return players.get(uuid);
    }

    /**
     * Count alive tracked players
     */
    public int getAliveCount() {
        int count = 0;
        for (PlayerData data : players.values()) {
            if (data.isAlive()) {
                // Also verify player is online
                Player p = Bukkit.getPlayer(data.getUuid());
                if (p != null && p.isOnline()) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count total tracked players (alive + dead)
     */
    public int getTotalTrackedCount() {
        return players.size();
    }

    public int getAliveOnlineCount() {
        return getAliveCount();
    }

    /**
     * Get the last alive player (for winner detection)
     */
    public Player getLastAlive() {
        Player lastAlive = null;
        int aliveCount = 0;

        for (PlayerData data : players.values()) {
            if (data.isAlive()) {
                Player p = Bukkit.getPlayer(data.getUuid());
                if (p != null && p.isOnline()) {
                    lastAlive = p;
                    aliveCount++;
                }
            }
        }

        // Only return if exactly 1 alive
        if (aliveCount == 1) {
            return lastAlive;
        }
        return null;
    }

    /**
     * Get all alive players as list
     */
    public List<Player> getAlivePlayers() {
        List<Player> alive = new ArrayList<>();
        for (PlayerData data : players.values()) {
            if (data.isAlive()) {
                Player p = Bukkit.getPlayer(data.getUuid());
                if (p != null && p.isOnline()) {
                    alive.add(p);
                }
            }
        }
        return alive;
    }

    /**
     * Get top killers sorted by kills, then by survival time
     */
    public List<PlayerData> getTopKillers(int count) {
        return players.values().stream()
                .sorted((a, b) -> {
                    // Sort by kills descending
                    if (b.getKills() != a.getKills()) {
                        return Integer.compare(b.getKills(), a.getKills());
                    }
                    // If kills equal, longer survival = higher rank
                    return Long.compare(b.getSurvivalTicks(), a.getSurvivalTicks());
                })
                .limit(count)
                .collect(Collectors.toList());
    }

    /**
     * Record for top 3 announcement data
     */
    public record TopEntry(String name, int kills, int money, long survivalTime) {}

    /**
     * Get top 3 for announcements
     */
    public List<TopEntry> getTop3() {
        return getTopKillers(3).stream()
                .map(d -> new TopEntry(d.getName(), d.getKills(), d.getMoney(), d.getSurvivalTicks()))
                .collect(Collectors.toList());
    }

    /**
     * Finalize results - snapshot survival times for still alive players
     */
    public void finalizeResults() {
        long now = System.currentTimeMillis();
        for (PlayerData data : players.values()) {
            if (data.isAlive()) {
                // Record final survival time without changing alive status
                data.finalizeSurvivalTime(now);
            }
        }
    }

    /**
     * Handle player disconnect during match
     * Eliminates them from tracking
     */
    // Disconnect timers - UUID -> scheduled task id
    private final Map<UUID, org.bukkit.scheduler.BukkitTask> disconnectTimers = new ConcurrentHashMap<>();
    private static final long DISCONNECT_ELIMINATE_TICKS = 20L * 60 * 3; // 3 minutes

    public void handleDisconnect(UUID uuid) {
        if (!matchActive) return;
        PlayerData data = players.get(uuid);
        if (data == null || !data.isAlive()) return;

        // Start 3-minute elimination timer
        org.bukkit.scheduler.BukkitTask task = org.bukkit.Bukkit.getScheduler().runTaskLater(
                plugin, () -> {
                    disconnectTimers.remove(uuid);
                    PlayerData d = players.get(uuid);
                    if (d == null || !d.isAlive()) return;
                    // Still offline after 3 mins - eliminate
                    org.bukkit.entity.Player online = org.bukkit.Bukkit.getPlayer(uuid);
                    if (online != null && online.isOnline()) return; // came back
                    d.setAlive(false);
                    plugin.getMessageManager().broadcastRaw(
                            "<gradient:#FF4444:#FF0000>" + d.getName() + "</gradient> " +
                            "<gray>was eliminated for being offline too long.</gray>");
                    plugin.getEventManager().checkWinner();
                }, DISCONNECT_ELIMINATE_TICKS);

        disconnectTimers.put(uuid, task);
    }

    public void cancelDisconnectTimer(UUID uuid) {
        org.bukkit.scheduler.BukkitTask task = disconnectTimers.remove(uuid);
        if (task != null) task.cancel();
    }

    /**
     * Get all player data (read-only)
     */
    public Map<UUID, PlayerData> getAllPlayers() {
        return Collections.unmodifiableMap(players);
    }

    /**
     * Get spectator set (read-only)
     */
    public Set<UUID> getSpectators() {
        return Collections.unmodifiableSet(spectators);
    }

    /**
     * Get all tracked UUIDs who are alive
     */
    public Set<UUID> getAliveUUIDs() {
        Set<UUID> alive = new HashSet<>();
        for (Map.Entry<UUID, PlayerData> entry : players.entrySet()) {
            if (entry.getValue().isAlive()) {
                alive.add(entry.getKey());
            }
        }
        return alive;
    }

    /**
     * Check if any players are still being tracked
     */
    public boolean hasTrackedPlayers() {
        return !players.isEmpty();
    }

    /**
     * Force remove player entirely from tracking
     */
    public void removePlayer(UUID uuid) {
        players.remove(uuid);
        spectators.remove(uuid);
    }
}