package com.d4nger.lavarise.lobby;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/lobby/LobbyPosition.class */
public class LobbyPosition {
    private final int number;
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final Set<UUID> currentPlayers = new HashSet();

    public LobbyPosition(int number, String worldName, double x, double y, double z, float yaw, float pitch) {
        this.number = number;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public int getNumber() {
        return this.number;
    }

    public boolean isOccupied() {
        return !this.currentPlayers.isEmpty();
    }

    public int getPlayerCount() {
        return this.currentPlayers.size();
    }

    public void addPlayer(UUID uuid) {
        this.currentPlayers.add(uuid);
    }

    public void removePlayer(UUID uuid) {
        this.currentPlayers.remove(uuid);
    }

    public void clearPlayers() {
        this.currentPlayers.clear();
    }

    public Set<UUID> getPlayers() {
        return Collections.unmodifiableSet(this.currentPlayers);
    }

    public Location toLocation() {
        World world = Bukkit.getWorld(this.worldName);
        if (world == null) {
            return null;
        }
        return new Location(world, this.x, this.y, this.z, this.yaw, this.pitch);
    }

    public String getWorldName() {
        return this.worldName;
    }

    public double getX() {
        return this.x;
    }

    public double getY() {
        return this.y;
    }

    public double getZ() {
        return this.z;
    }

    public float getYaw() {
        return this.yaw;
    }

    public float getPitch() {
        return this.pitch;
    }
}
