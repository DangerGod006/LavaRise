package com.d4nger.lavarise.lobby;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import org.bukkit.attribute.Attribute;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author DANGERxDEV
 */
public class LobbyManager {

    private static final Attribute MAX_HEALTH = Attribute.GENERIC_MAX_HEALTH;
    // Change this constant (line ~18)
    private static final int MAX_PLAYERS_PER_PLATFORM = 10; // increased from 6

    private final DGLavaRise plugin;
    private final File lobbyFile;
    private FileConfiguration lobbyConfig;

    private boolean enabled = false;
    private final Map<Integer, LobbyPosition> positions = new TreeMap<>();
    private final Map<UUID, Integer> playerPositions = new ConcurrentHashMap<>();
    private final Set<UUID> lobbyPlayers = ConcurrentHashMap.newKeySet();
    private final Random random = new Random();

    public LobbyManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.lobbyFile = new File(plugin.getDataFolder(), "lobby.yml");
        loadPositions();
    }

    // ─── Persistence ───────────────────────────────────────────────

    public void loadPositions() {
        if (!lobbyFile.exists()) {
            return;
        }
        lobbyConfig = YamlConfiguration.loadConfiguration(lobbyFile);
        if (!lobbyConfig.contains("positions")) {
            return;
        }
        ConfigurationSection section = lobbyConfig.getConfigurationSection("positions");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            try {
                int number = Integer.parseInt(key);
                String world = lobbyConfig.getString("positions." + key + ".world");
                double x = lobbyConfig.getDouble("positions." + key + ".x");
                double y = lobbyConfig.getDouble("positions." + key + ".y");
                double z = lobbyConfig.getDouble("positions." + key + ".z");
                float yaw = (float) lobbyConfig.getDouble("positions." + key + ".yaw");
                float pitch = (float) lobbyConfig.getDouble("positions." + key + ".pitch");
                positions.put(number, new LobbyPosition(number, world, x, y, z, yaw, pitch));
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Invalid lobby position key: " + key);
            }
        }
    }

    public void savePositions() {
        lobbyConfig = new YamlConfiguration();
        for (Map.Entry<Integer, LobbyPosition> entry : positions.entrySet()) {
            LobbyPosition pos = entry.getValue();
            String path = "positions." + entry.getKey();
            lobbyConfig.set(path + ".world", pos.getWorldName());
            lobbyConfig.set(path + ".x", pos.getX());
            lobbyConfig.set(path + ".y", pos.getY());
            lobbyConfig.set(path + ".z", pos.getZ());
            lobbyConfig.set(path + ".yaw", pos.getYaw());
            lobbyConfig.set(path + ".pitch", pos.getPitch());
        }
        try {
            lobbyConfig.save(lobbyFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save lobby positions: " + e.getMessage());
        }
    }

    // ─── Position Management ───────────────────────────────────────

    public void setPosition(int number, Location loc) {
        if (loc.getWorld() == null) {
            return;
        }

        // Remove old glass block if exists
        LobbyPosition old = positions.get(number);
        if (old != null) {
            removeGlassBlock(old);
        }

        LobbyPosition pos = new LobbyPosition(number,
                loc.getWorld().getName(),
                loc.getX(), loc.getY(), loc.getZ(),
                loc.getYaw(), loc.getPitch());
        positions.put(number, pos);
        placeGlassBlock(pos);
        savePositions();
    }

    public void removePosition(int number) {
        LobbyPosition pos = positions.remove(number);
        if (pos != null) {
            removeGlassBlock(pos);
        }
        savePositions();
    }

    public boolean hasPosition(int number) { return positions.containsKey(number); }
    public boolean hasAnyPositions() { return !positions.isEmpty(); }
    public Set<Integer> getPositionNumbers() { return positions.keySet(); }

    /**
     * Returns the set of UUIDs currently assigned to a specific platform number.
     * Used by PlatformGlowManager to know which players to glow per platform.
     */
    public Set<UUID> getPlayersOnPlatform(int platformNumber) {
        LobbyPosition pos = positions.get(platformNumber);
        if (pos == null) {
            return Collections.emptySet();
        }
        return pos.getPlayers(); // returns unmodifiable view
    }

    // ─── Glass Block Markers ───────────────────────────────────────

    private void placeGlassBlock(LobbyPosition pos) {
        Location loc = pos.toLocation();
        if (loc == null) {
            return;
        }
        // Always place glass one block below player feet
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
        // Also check feet level in case it was placed there before
        Block feet = loc.getBlock();
        if (feet.getType() == Material.LIME_STAINED_GLASS) {
            feet.setType(Material.AIR, false);
        }
    }

    // ─── Enable / Disable ──────────────────────────────────────────

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (enabled) {
            // Release all positions first, then randomly reassign
            for (LobbyPosition pos : positions.values()) {
                pos.clearPlayers();
            }
            playerPositions.clear();

            // Shuffle lobby players for random assignment
            List<UUID> shuffled = new ArrayList<>(lobbyPlayers);
            Collections.shuffle(shuffled, random);

            for (UUID uuid : shuffled) {
                Player p = org.bukkit.Bukkit.getPlayer(uuid);
                LobbyPosition pos = findBestPosition();
                if (pos == null) {
                    break;
                }
                pos.addPlayer(uuid);
                playerPositions.put(uuid, pos.getNumber());
                if (p != null && p.isOnline()) {
                    Location loc = pos.toLocation();
                    if (loc != null) {
                        p.teleport(loc);
                    }
                }
            }
        }
    }

    public boolean isEnabled() { return enabled; }

    // ─── Join / Leave ──────────────────────────────────────────────

    public boolean joinLobby(Player player) {
        if (!enabled) {
            return false;
        }
        int max = getMaxPlayers();

        if (lobbyPlayers.size() >= max) {
            plugin.getPlayerTracker().addSpectator(player.getUniqueId());
            plugin.getMessageManager().sendPrefixed(player, "lobby-full");
            return false;
        }

        // Find free position
        LobbyPosition bestPos = findBestPosition();

        lobbyPlayers.add(player.getUniqueId());

        if (bestPos != null) {
            bestPos.addPlayer(player.getUniqueId());
            playerPositions.put(player.getUniqueId(), bestPos.getNumber());
            Location loc = bestPos.toLocation();
            if (loc != null) {
                player.teleport(loc);
            }
        }

        applyLobbyState(player);

        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("lobby-join")
                        .replace("{player}", player.getName())
                        .replace("{current}", String.valueOf(lobbyPlayers.size()))
                        .replace("{max}", String.valueOf(max)));
        plugin.getSoundManager().playGlobal("lobby-join");
        plugin.getMessageManager().sendPrefixed(player, "lobby-waiting");
        return true;
    }

    public void leaveLobby(Player player) {
        UUID uuid = player.getUniqueId();
        if (!lobbyPlayers.contains(uuid)) {
            return;
        }

        lobbyPlayers.remove(uuid);
        Integer posNum = playerPositions.remove(uuid);
        if (posNum != null) {
            LobbyPosition pos = positions.get(posNum);
            if (pos != null) {
                pos.removePlayer(uuid);
            }
        }

        int max = getMaxPlayers();
        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("lobby-leave")
                        .replace("{player}", player.getName())
                        .replace("{current}", String.valueOf(lobbyPlayers.size()))
                        .replace("{max}", String.valueOf(max)));
        plugin.getSoundManager().playGlobal("lobby-leave");
    }

    // ─── Force Join / Leave ────────────────────────────────────────

    /**
     * Force join player to a specific position number (or random free if -1)
     */
    public boolean forceJoin(Player player, int posNumber) {
        // Remove from lobby first if already in
        if (lobbyPlayers.contains(player.getUniqueId())) {
            lobbyPlayers.remove(player.getUniqueId());
            Integer old = playerPositions.remove(player.getUniqueId());
            if (old != null) {
                LobbyPosition oldPos = positions.get(old);
                if (oldPos != null) {
                    oldPos.removePlayer(player.getUniqueId());
                }
            }
        }

        LobbyPosition target;
        if (posNumber > 0 && positions.containsKey(posNumber)) {
            target = positions.get(posNumber);
            target.addPlayer(player.getUniqueId());
        } else {
            target = findBestPosition();
            if (target != null) {
                target.addPlayer(player.getUniqueId());
            }
        }

        lobbyPlayers.add(player.getUniqueId());

        if (target != null) {
            playerPositions.put(player.getUniqueId(), target.getNumber());
            Location loc = target.toLocation();
            if (loc != null) {
                player.teleport(loc);
            }
        }

        applyLobbyState(player);
        return true;
    }

    private void applyLobbyState(Player player) {
        player.setGameMode(org.bukkit.GameMode.SURVIVAL);
        var attribute = player.getAttribute(MAX_HEALTH);
        if (attribute != null) {
            player.setHealth(attribute.getValue());
        }
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
        player.getActivePotionEffects().forEach(e -> player.removePotionEffect(e.getType()));
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setExp(0f);
        player.setLevel(0);
    }

    public void forceLeave(Player player) {
        leaveLobby(player);
    }

    /**
     * Add all online non-OP players to lobby with random positions
     */
    public int addAllPlayers() {
        int added = 0;
        List<Player> online = new ArrayList<>(org.bukkit.Bukkit.getOnlinePlayers());
        Collections.shuffle(online, random);
        for (Player p : online) {
            if (p.isOp()) {
                continue;
            }
            if (lobbyPlayers.contains(p.getUniqueId())) {
                continue;
            }
            if (isFull()) {
                break;
            }
            joinLobby(p);
            added++;
        }
        return added;
    }

    // ─── Trap (keep player on position) ───────────────────────────

    /**
     * Returns the assigned position location for a player (for trap enforcement)
     */
    public Location getPlayerLobbyLocation(UUID uuid) {
        Integer posNum = playerPositions.get(uuid);
        if (posNum == null) {
            return null;
        }
        LobbyPosition pos = positions.get(posNum);
        if (pos == null) {
            return null;
        }
        return pos.toLocation();
    }

    // ─── Helpers ───────────────────────────────────────────────────

    private LobbyPosition findBestPosition() {
        if (positions.isEmpty()) return null;

        // 1. Try to find a completely empty position first
        List<LobbyPosition> empty = new ArrayList<>();
        for (LobbyPosition pos : positions.values()) {
            if (!pos.isOccupied()) {
                empty.add(pos);
            }
        }
        if (!empty.isEmpty()) {
            return empty.get(random.nextInt(empty.size()));
        }

        // 2. If no empty positions, find positions with fewest players (up to cap)
        List<LobbyPosition> candidates = new ArrayList<>();
        int minCount = Integer.MAX_VALUE;

        for (LobbyPosition pos : positions.values()) {
            int count = pos.getPlayerCount();
            if (count < MAX_PLAYERS_PER_PLATFORM) {
                if (count < minCount) {
                    minCount = count;
                    candidates.clear();
                    candidates.add(pos);
                } else if (count == minCount) {
                    candidates.add(pos);
                }
            }
        }

        if (candidates.isEmpty()) return null;
        return candidates.get(random.nextInt(candidates.size()));
    }

    public boolean isFull() {
        return lobbyPlayers.size() >= getMaxPlayers();
    }

    public boolean isInLobby(UUID uuid) { return lobbyPlayers.contains(uuid); }
    public Set<UUID> getLobbyPlayers() { return Collections.unmodifiableSet(lobbyPlayers); }
    public int getPlayerCount() { return lobbyPlayers.size(); }
    public int getMaxPlayers() { 
        return positions.size() * MAX_PLAYERS_PER_PLATFORM;
    }

    public void releaseAllPositions() {
        for (LobbyPosition pos : positions.values()) {
            pos.clearPlayers();
        }
        lobbyPlayers.clear();
        playerPositions.clear();
    }

    /**
     * Loads positions from a given file (e.g. template/positions.yml) into this manager,
     * overriding the world name with the provided one.
     */
    public int loadPositionsFromFile(File file, String worldName) {
        org.bukkit.configuration.file.FileConfiguration cfg =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = cfg.getConfigurationSection("positions");
        if (section == null) {
            return 0;
        }

        positions.clear();
        playerPositions.clear();
        lobbyPlayers.clear();

        int count = 0;
        for (String key : section.getKeys(false)) {
            try {
                int number = Integer.parseInt(key);
                double x = cfg.getDouble("positions." + key + ".x");
                double y = cfg.getDouble("positions." + key + ".y");
                double z = cfg.getDouble("positions." + key + ".z");
                float yaw = (float) cfg.getDouble("positions." + key + ".yaw");
                float pitch = (float) cfg.getDouble("positions." + key + ".pitch");
                positions.put(number, new LobbyPosition(number, worldName, x, y, z, yaw, pitch));
                count++;
            } catch (NumberFormatException ignored) {}
        }
        savePositions();
        return count;
    }

    /**
     * Remaps all lobby positions to use the given world name.
     * Used when a map world is created so positions auto-point to it.
     */
    public void remapPositionsToWorld(String worldName) {
        Map<Integer, LobbyPosition> remapped = new TreeMap<>();
        for (Map.Entry<Integer, LobbyPosition> entry : positions.entrySet()) {
            LobbyPosition old = entry.getValue();
            remapped.put(entry.getKey(), new LobbyPosition(
                    old.getNumber(), worldName,
                    old.getX(), old.getY(), old.getZ(),
                    old.getYaw(), old.getPitch()));
        }
        positions.clear();
        positions.putAll(remapped);
        savePositions();
    }
}
