package com.d4nger.lavarise.lobby;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * @author DANGERxDEV
 */
public class LobbyPosition {

    private final int number;
    private final String worldName;
    private final double x, y, z;
    private final float yaw, pitch;
    private final Set<UUID> currentPlayers = new HashSet<>();

    public LobbyPosition(int number, String worldName, double x, double y, double z, float yaw, float pitch) {
        this.number = number;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public int getNumber() { return number; }

    public boolean isOccupied() {
        return !currentPlayers.isEmpty();
    }

    public int getPlayerCount() {
        return currentPlayers.size();
    }

    public void addPlayer(UUID uuid) {
        currentPlayers.add(uuid);
    }

    public void removePlayer(UUID uuid) {
        currentPlayers.remove(uuid);
    }

    public void clearPlayers() {
        currentPlayers.clear();
    }

    /**
     * Returns an unmodifiable view of all UUIDs currently on this platform.
     * Used by PlatformGlowManager to determine which players to glow.
     */
    public Set<UUID> getPlayers() {
        return Collections.unmodifiableSet(currentPlayers);
    }

    public Location toLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        return new Location(world, x, y, z, yaw, pitch);
    }

    public String getWorldName() { return worldName; }
    public double getX()        { return x; }
    public double getY()        { return y; }
    public double getZ()        { return z; }
    public float  getYaw()      { return yaw; }
    public float  getPitch()    { return pitch; }
}