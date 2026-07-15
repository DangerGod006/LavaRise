package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/lobby/LobbyManager.class */
public class LobbyManager {
    private static final Attribute MAX_HEALTH = Attribute.GENERIC_MAX_HEALTH;
    private static final int MAX_PLAYERS_PER_PLATFORM = 10;
    private final DGLavaRise plugin;
    private final File lobbyFile;
    private FileConfiguration lobbyConfig;
    private boolean enabled = false;
    private final Map<Integer, LobbyPosition> positions = new TreeMap();
    private final Map<UUID, Integer> playerPositions = new ConcurrentHashMap();
    private final Set<UUID> lobbyPlayers = ConcurrentHashMap.newKeySet();
    private final Random random = new Random();

    public LobbyManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.lobbyFile = new File(plugin.getDataFolder(), "lobby.yml");
        loadPositions();
    }

    public void loadPositions() {
        ConfigurationSection section;
        if (!this.lobbyFile.exists()) {
            return;
        }
        this.lobbyConfig = YamlConfiguration.loadConfiguration(this.lobbyFile);
        if (!this.lobbyConfig.contains("positions") || (section = this.lobbyConfig.getConfigurationSection("positions")) == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            try {
                int number = Integer.parseInt(key);
                String world = this.lobbyConfig.getString("positions." + key + ".world");
                double x = this.lobbyConfig.getDouble("positions." + key + ".x");
                double y = this.lobbyConfig.getDouble("positions." + key + ".y");
                double z = this.lobbyConfig.getDouble("positions." + key + ".z");
                float yaw = (float) this.lobbyConfig.getDouble("positions." + key + ".yaw");
                float pitch = (float) this.lobbyConfig.getDouble("positions." + key + ".pitch");
                this.positions.put(Integer.valueOf(number), new LobbyPosition(number, world, x, y, z, yaw, pitch));
            } catch (NumberFormatException e) {
                this.plugin.getLogger().warning("Invalid lobby position key: " + key);
            }
        }
    }

    public void savePositions() {
        this.lobbyConfig = new YamlConfiguration();
        for (Map.Entry<Integer, LobbyPosition> entry : this.positions.entrySet()) {
            LobbyPosition pos = entry.getValue();
            String path = "positions." + String.valueOf(entry.getKey());
            this.lobbyConfig.set(path + ".world", pos.getWorldName());
            this.lobbyConfig.set(path + ".x", Double.valueOf(pos.getX()));
            this.lobbyConfig.set(path + ".y", Double.valueOf(pos.getY()));
            this.lobbyConfig.set(path + ".z", Double.valueOf(pos.getZ()));
            this.lobbyConfig.set(path + ".yaw", Float.valueOf(pos.getYaw()));
            this.lobbyConfig.set(path + ".pitch", Float.valueOf(pos.getPitch()));
        }
        try {
            this.lobbyConfig.save(this.lobbyFile);
        } catch (IOException e) {
            this.plugin.getLogger().severe("Failed to save lobby positions: " + e.getMessage());
        }
    }

    public void setPosition(int number, Location loc) {
        if (loc.getWorld() == null) {
            return;
        }
        LobbyPosition old = this.positions.get(Integer.valueOf(number));
        if (old != null) {
            removeGlassBlock(old);
        }
        LobbyPosition pos = new LobbyPosition(number, loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
        this.positions.put(Integer.valueOf(number), pos);
        placeGlassBlock(pos);
        savePositions();
    }

    public void removePosition(int number) {
        LobbyPosition pos = this.positions.remove(Integer.valueOf(number));
        if (pos != null) {
            removeGlassBlock(pos);
        }
        savePositions();
    }

    public boolean hasPosition(int number) {
        return this.positions.containsKey(Integer.valueOf(number));
    }

    public boolean hasAnyPositions() {
        return !this.positions.isEmpty();
    }

    public Set<Integer> getPositionNumbers() {
        return this.positions.keySet();
    }

    public Set<UUID> getPlayersOnPlatform(int platformNumber) {
        LobbyPosition pos = this.positions.get(Integer.valueOf(platformNumber));
        if (pos == null) {
            return Collections.emptySet();
        }
        return pos.getPlayers();
    }

    private void placeGlassBlock(LobbyPosition pos) {
        Location loc = pos.toLocation();
        if (loc == null) {
            return;
        }
        Block below = loc.getBlock().getRelative(0, -1, 0);
        below.setType(Material.LIME_STAINED_GLASS, false);
    }

    private void removeGlassBlock(LobbyPosition pos) {
        Location loc = pos.toLocation();
        if (loc == null) {
            return;
        }
        Block below = loc.getBlock().getRelative(0, -1, 0);
        if (below.getType() == Material.LIME_STAINED_GLASS) {
            below.setType(Material.AIR, false);
        }
        Block feet = loc.getBlock();
        if (feet.getType() == Material.LIME_STAINED_GLASS) {
            feet.setType(Material.AIR, false);
        }
    }

    public void setEnabled(boolean enabled) {
        Location loc;
        this.enabled = enabled;
        if (enabled) {
            Iterator<LobbyPosition> it = this.positions.values().iterator();
            while (it.hasNext()) {
                it.next().clearPlayers();
            }
            this.playerPositions.clear();
            List<UUID> shuffled = new ArrayList<>(this.lobbyPlayers);
            Collections.shuffle(shuffled, this.random);
            for (UUID uuid : shuffled) {
                Player p = Bukkit.getPlayer(uuid);
                LobbyPosition pos = findBestPosition();
                if (pos != null) {
                    pos.addPlayer(uuid);
                    this.playerPositions.put(uuid, Integer.valueOf(pos.getNumber()));
                    if (p != null && p.isOnline() && (loc = pos.toLocation()) != null) {
                        p.teleport(loc);
                    }
                } else {
                    return;
                }
            }
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public boolean joinLobby(Player player) {
        if (!this.enabled) {
            return false;
        }
        int max = getMaxPlayers();
        if (this.lobbyPlayers.size() >= max) {
            this.plugin.getPlayerTracker().addSpectator(player.getUniqueId());
            this.plugin.getMessageManager().sendPrefixed(player, "lobby-full");
            return false;
        }
        LobbyPosition bestPos = findBestPosition();
        this.lobbyPlayers.add(player.getUniqueId());
        if (bestPos != null) {
            bestPos.addPlayer(player.getUniqueId());
            this.playerPositions.put(player.getUniqueId(), Integer.valueOf(bestPos.getNumber()));
            Location loc = bestPos.toLocation();
            if (loc != null) {
                player.teleport(loc);
            }
        }
        applyLobbyState(player);
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("lobby-join").replace("{player}", player.getName()).replace("{current}", String.valueOf(this.lobbyPlayers.size())).replace("{max}", String.valueOf(max)));
        this.plugin.getSoundManager().playGlobal("lobby-join");
        this.plugin.getMessageManager().sendPrefixed(player, "lobby-waiting");
        return true;
    }

    public void leaveLobby(Player player) {
        LobbyPosition pos;
        UUID uuid = player.getUniqueId();
        if (!this.lobbyPlayers.contains(uuid)) {
            return;
        }
        this.lobbyPlayers.remove(uuid);
        Integer posNum = this.playerPositions.remove(uuid);
        if (posNum != null && (pos = this.positions.get(posNum)) != null) {
            pos.removePlayer(uuid);
        }
        int max = getMaxPlayers();
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("lobby-leave").replace("{player}", player.getName()).replace("{current}", String.valueOf(this.lobbyPlayers.size())).replace("{max}", String.valueOf(max)));
        this.plugin.getSoundManager().playGlobal("lobby-leave");
    }

    public boolean forceJoin(Player player, int posNumber) {
        LobbyPosition target;
        LobbyPosition oldPos;
        if (this.lobbyPlayers.contains(player.getUniqueId())) {
            this.lobbyPlayers.remove(player.getUniqueId());
            Integer old = this.playerPositions.remove(player.getUniqueId());
            if (old != null && (oldPos = this.positions.get(old)) != null) {
                oldPos.removePlayer(player.getUniqueId());
            }
        }
        if (posNumber > 0 && this.positions.containsKey(Integer.valueOf(posNumber))) {
            target = this.positions.get(Integer.valueOf(posNumber));
            target.addPlayer(player.getUniqueId());
        } else {
            target = findBestPosition();
            if (target != null) {
                target.addPlayer(player.getUniqueId());
            }
        }
        this.lobbyPlayers.add(player.getUniqueId());
        if (target != null) {
            this.playerPositions.put(player.getUniqueId(), Integer.valueOf(target.getNumber()));
            Location loc = target.toLocation();
            if (loc != null) {
                player.teleport(loc);
            }
        }
        applyLobbyState(player);
        return true;
    }

    private void applyLobbyState(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        AttributeInstance attribute = player.getAttribute(MAX_HEALTH);
        if (attribute != null) {
            player.setHealth(attribute.getValue());
        }
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        player.setFireTicks(0);
        player.setFallDistance(0.0f);
        player.getActivePotionEffects().forEach(e -> {
            player.removePotionEffect(e.getType());
        });
        player.getInventory().clear();
        player.getInventory().setArmorContents((ItemStack[]) null);
        player.setExp(0.0f);
        player.setLevel(0);
    }

    public void forceLeave(Player player) {
        leaveLobby(player);
    }

    public int addAllPlayers() {
        int added = 0;
        List<Player> online = new ArrayList<>((Collection<? extends Player>) Bukkit.getOnlinePlayers());
        Collections.shuffle(online, this.random);
        for (Player p : online) {
            if (!p.isOp() && !this.lobbyPlayers.contains(p.getUniqueId())) {
                if (isFull()) {
                    break;
                }
                joinLobby(p);
                added++;
            }
        }
        return added;
    }

    public Location getPlayerLobbyLocation(UUID uuid) {
        LobbyPosition pos;
        Integer posNum = this.playerPositions.get(uuid);
        if (posNum == null || (pos = this.positions.get(posNum)) == null) {
            return null;
        }
        return pos.toLocation();
    }

    private LobbyPosition findBestPosition() {
        if (this.positions.isEmpty()) {
            return null;
        }
        List<LobbyPosition> empty = new ArrayList<>();
        for (LobbyPosition pos : this.positions.values()) {
            if (!pos.isOccupied()) {
                empty.add(pos);
            }
        }
        if (!empty.isEmpty()) {
            return empty.get(this.random.nextInt(empty.size()));
        }
        List<LobbyPosition> candidates = new ArrayList<>();
        int minCount = Integer.MAX_VALUE;
        for (LobbyPosition pos2 : this.positions.values()) {
            int count = pos2.getPlayerCount();
            if (count < MAX_PLAYERS_PER_PLATFORM) {
                if (count < minCount) {
                    minCount = count;
                    candidates.clear();
                    candidates.add(pos2);
                } else if (count == minCount) {
                    candidates.add(pos2);
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(this.random.nextInt(candidates.size()));
    }

    public boolean isFull() {
        return this.lobbyPlayers.size() >= getMaxPlayers();
    }

    public boolean isInLobby(UUID uuid) {
        return this.lobbyPlayers.contains(uuid);
    }

    public Set<UUID> getLobbyPlayers() {
        return Collections.unmodifiableSet(this.lobbyPlayers);
    }

    public int getPlayerCount() {
        return this.lobbyPlayers.size();
    }

    public int getMaxPlayers() {
        return this.positions.size() * MAX_PLAYERS_PER_PLATFORM;
    }

    public void releaseAllPositions() {
        for (LobbyPosition pos : this.positions.values()) {
            pos.clearPlayers();
        }
        this.lobbyPlayers.clear();
        this.playerPositions.clear();
    }

    public int loadPositionsFromFile(File file, String worldName) {
        YamlConfiguration yamlConfigurationLoadConfiguration = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yamlConfigurationLoadConfiguration.getConfigurationSection("positions");
        if (section == null) {
            return 0;
        }
        this.positions.clear();
        this.playerPositions.clear();
        this.lobbyPlayers.clear();
        int count = 0;
        for (String key : section.getKeys(false)) {
            try {
                int number = Integer.parseInt(key);
                double x = yamlConfigurationLoadConfiguration.getDouble("positions." + key + ".x");
                double y = yamlConfigurationLoadConfiguration.getDouble("positions." + key + ".y");
                double z = yamlConfigurationLoadConfiguration.getDouble("positions." + key + ".z");
                float yaw = (float) yamlConfigurationLoadConfiguration.getDouble("positions." + key + ".yaw");
                float pitch = (float) yamlConfigurationLoadConfiguration.getDouble("positions." + key + ".pitch");
                this.positions.put(Integer.valueOf(number), new LobbyPosition(number, worldName, x, y, z, yaw, pitch));
                count++;
            } catch (NumberFormatException e) {
            }
        }
        savePositions();
        return count;
    }

    public void remapPositionsToWorld(String worldName) {
        Map<Integer, LobbyPosition> remapped = new TreeMap<>();
        for (Map.Entry<Integer, LobbyPosition> entry : this.positions.entrySet()) {
            LobbyPosition old = entry.getValue();
            remapped.put(entry.getKey(), new LobbyPosition(old.getNumber(), worldName, old.getX(), old.getY(), old.getZ(), old.getYaw(), old.getPitch()));
        }
        this.positions.clear();
        this.positions.putAll(remapped);
        savePositions();
    }
}
