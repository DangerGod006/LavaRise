package com.d4nger.lavarise.player;

import com.d4nger.lavarise.DGLavaRise;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/player/PlayerTracker.class */
public class PlayerTracker {
    private final DGLavaRise plugin;
    private final Map<UUID, PlayerData> players = new ConcurrentHashMap();
    private final Set<UUID> spectators = ConcurrentHashMap.newKeySet();
    private boolean matchActive = false;
    private final Map<UUID, BukkitTask> disconnectTimers = new ConcurrentHashMap();
    private static final long DISCONNECT_ELIMINATE_TICKS = 3600;

    public PlayerTracker(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void reset() {
        for (BukkitTask task : this.disconnectTimers.values()) {
            task.cancel();
        }
        this.disconnectTimers.clear();
        this.players.clear();
        this.spectators.clear();
        this.matchActive = false;
    }

    public void setMatchActive(boolean active) {
        this.matchActive = active;
    }

    public boolean isMatchActive() {
        return this.matchActive;
    }

    public void snapshotPlayers() {
        this.players.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (shouldTrack(player)) {
                PlayerData data = new PlayerData(player.getUniqueId(), player.getName());
                data.setJoinTimeTicks(System.currentTimeMillis());
                this.players.put(player.getUniqueId(), data);
            }
        }
        this.matchActive = true;
    }

    public boolean shouldTrack(Player player) {
        if (player == null || player.getGameMode() == GameMode.SPECTATOR || this.spectators.contains(player.getUniqueId()) || player.hasMetadata("vanished")) {
            return false;
        }
        return true;
    }

    public void addPlayer(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (this.players.containsKey(uuid) || this.spectators.contains(uuid)) {
            return;
        }
        PlayerData data = new PlayerData(uuid, player.getName());
        data.setJoinTimeTicks(System.currentTimeMillis());
        this.players.put(uuid, data);
    }

    public boolean tryAutoAdd(Player player) {
        if (!this.matchActive || !shouldTrack(player) || this.players.containsKey(player.getUniqueId())) {
            return false;
        }
        addPlayer(player);
        return true;
    }

    public void eliminatePlayer(UUID uuid) {
        PlayerData data = this.players.get(uuid);
        if (data != null && data.isAlive()) {
            data.setAlive(false);
        }
    }

    public void addSpectator(UUID uuid) {
        this.spectators.add(uuid);
        this.players.remove(uuid);
    }

    public void removeSpectator(UUID uuid) {
        this.spectators.remove(uuid);
    }

    public boolean isSpectator(UUID uuid) {
        return this.spectators.contains(uuid);
    }

    public boolean isTracked(UUID uuid) {
        return this.players.containsKey(uuid);
    }

    public boolean isAlive(UUID uuid) {
        PlayerData data = this.players.get(uuid);
        return data != null && data.isAlive();
    }

    public PlayerData getData(UUID uuid) {
        return this.players.get(uuid);
    }

    public int getAliveCount() {
        Player p;
        int count = 0;
        for (PlayerData data : this.players.values()) {
            if (data.isAlive() && (p = Bukkit.getPlayer(data.getUuid())) != null && p.isOnline()) {
                count++;
            }
        }
        return count;
    }

    public int getTotalTrackedCount() {
        return this.players.size();
    }

    public int getAliveOnlineCount() {
        return getAliveCount();
    }

    public Player getLastAlive() {
        Player p;
        Player lastAlive = null;
        int aliveCount = 0;
        for (PlayerData data : this.players.values()) {
            if (data.isAlive() && (p = Bukkit.getPlayer(data.getUuid())) != null && p.isOnline()) {
                lastAlive = p;
                aliveCount++;
            }
        }
        if (aliveCount == 1) {
            return lastAlive;
        }
        return null;
    }

    public List<Player> getAlivePlayers() {
        Player p;
        List<Player> alive = new ArrayList<>();
        for (PlayerData data : this.players.values()) {
            if (data.isAlive() && (p = Bukkit.getPlayer(data.getUuid())) != null && p.isOnline()) {
                alive.add(p);
            }
        }
        return alive;
    }

    public List<PlayerData> getTopKillers(int count) {
        return (List) this.players.values().stream().sorted((a, b) -> {
            if (b.getKills() != a.getKills()) {
                return Integer.compare(b.getKills(), a.getKills());
            }
            return Long.compare(b.getSurvivalTicks(), a.getSurvivalTicks());
        }).limit(count).collect(Collectors.toList());
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/player/PlayerTracker$TopEntry.class */
    public static final class TopEntry extends Record {
        private final String name;
        private final int kills;
        private final int money;
        private final long survivalTime;

        public TopEntry(String name, int kills, int money, long survivalTime) {
            this.name = name;
            this.kills = kills;
            this.money = money;
            this.survivalTime = survivalTime;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, TopEntry.class), TopEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->survivalTime:J").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, TopEntry.class), TopEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->survivalTime:J").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, TopEntry.class, Object.class), TopEntry.class, "name;kills;money;survivalTime", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->name:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->kills:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->money:I", "FIELD:Lcom/d4nger/lavarise/player/PlayerTracker$TopEntry;->survivalTime:J").dynamicInvoker().invoke(this, o) /* invoke-custom */;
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

    public List<TopEntry> getTop3() {
        return (List) getTopKillers(3).stream().map(d -> {
            return new TopEntry(d.getName(), d.getKills(), d.getMoney(), d.getSurvivalTicks());
        }).collect(Collectors.toList());
    }

    public void finalizeResults() {
        long now = System.currentTimeMillis();
        for (PlayerData data : this.players.values()) {
            if (data.isAlive()) {
                data.finalizeSurvivalTime(now);
            }
        }
    }

    public void handleDisconnect(UUID uuid) {
        PlayerData data;
        if (this.matchActive && (data = this.players.get(uuid)) != null && data.isAlive()) {
            BukkitTask task = Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                this.disconnectTimers.remove(uuid);
                PlayerData d = this.players.get(uuid);
                if (d == null || !d.isAlive()) {
                    return;
                }
                Player online = Bukkit.getPlayer(uuid);
                if (online == null || !online.isOnline()) {
                    d.setAlive(false);
                    this.plugin.getMessageManager().broadcastRaw("<gradient:#FF4444:#FF0000>" + d.getName() + "</gradient> <gray>was eliminated for being offline too long.</gray>");
                    this.plugin.getEventManager().checkWinner();
                }
            }, DISCONNECT_ELIMINATE_TICKS);
            this.disconnectTimers.put(uuid, task);
        }
    }

    public void cancelDisconnectTimer(UUID uuid) {
        BukkitTask task = this.disconnectTimers.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    public Map<UUID, PlayerData> getAllPlayers() {
        return Collections.unmodifiableMap(this.players);
    }

    public Set<UUID> getSpectators() {
        return Collections.unmodifiableSet(this.spectators);
    }

    public Set<UUID> getAliveUUIDs() {
        Set<UUID> alive = new HashSet<>();
        for (Map.Entry<UUID, PlayerData> entry : this.players.entrySet()) {
            if (entry.getValue().isAlive()) {
                alive.add(entry.getKey());
            }
        }
        return alive;
    }

    public boolean hasTrackedPlayers() {
        return !this.players.isEmpty();
    }

    public void removePlayer(UUID uuid) {
        this.players.remove(uuid);
        this.spectators.remove(uuid);
    }
}
