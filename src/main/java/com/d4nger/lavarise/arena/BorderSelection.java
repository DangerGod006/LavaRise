package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/BorderSelection.class */
public class BorderSelection {
    private final DGLavaRise plugin;
    private String borderWorld;
    private int borderMinX;
    private int borderMinZ;
    private int borderMaxX;
    private int borderMaxZ;
    private static final int SHRINK_STABLE_TICKS = 40;
    public static final int MAX_BORDER_SIZE = 1000;
    private boolean borderModeEnabled = false;
    private double lastKnownSize = -1.0d;
    private boolean isShrinking = false;
    private int shrinkStableTickCount = 0;
    private double shrinkStartSize = 0.0d;
    private double shrinkCurrentSize = 0.0d;
    private long shrinkStartMs = 0;

    public BorderSelection(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean enable() {
        World world;
        if (!this.plugin.getArenaManager().hasArena() || (world = this.plugin.getArenaManager().getArena().getWorld()) == null) {
            return false;
        }
        WorldBorder wb = world.getWorldBorder();
        double size = wb.getSize();
        if (size > 1000.0d) {
            return false;
        }
        this.borderWorld = world.getName();
        this.lastKnownSize = size;
        this.isShrinking = false;
        this.shrinkStableTickCount = 0;
        updateBoundsFromLive(wb);
        this.borderModeEnabled = true;
        return true;
    }

    public void enableForWorld(World world) {
        if (world == null) {
            return;
        }
        WorldBorder wb = world.getWorldBorder();
        double size = wb.getSize();
        if (size > 1000.0d) {
            return;
        }
        this.borderWorld = world.getName();
        this.lastKnownSize = size;
        this.isShrinking = false;
        this.shrinkStableTickCount = 0;
        updateBoundsFromLive(wb);
        this.borderModeEnabled = true;
    }

    public void disable() {
        this.borderModeEnabled = false;
        this.isShrinking = false;
        this.lastKnownSize = -1.0d;
    }

    public boolean isEnabled() {
        return this.borderModeEnabled;
    }

    public boolean tickUpdate() {
        World world;
        if (!this.borderModeEnabled || (world = getWorld()) == null) {
            return false;
        }
        WorldBorder wb = world.getWorldBorder();
        double currentSize = wb.getSize();
        if (this.lastKnownSize > 0.0d && currentSize < this.lastKnownSize - 0.01d) {
            if (!this.isShrinking) {
                this.shrinkStartSize = this.lastKnownSize;
                this.shrinkStartMs = System.currentTimeMillis();
            }
            this.isShrinking = true;
            this.shrinkCurrentSize = currentSize;
            this.shrinkStableTickCount = 0;
        } else if (this.isShrinking) {
            this.shrinkStableTickCount++;
            if (this.shrinkStableTickCount >= SHRINK_STABLE_TICKS) {
                this.isShrinking = false;
                this.shrinkStableTickCount = 0;
            }
        }
        this.lastKnownSize = currentSize;
        updateBoundsFromLive(wb);
        return this.isShrinking;
    }

    private void updateBoundsFromLive(WorldBorder wb) {
        double size = wb.getSize();
        double half = size / 2.0d;
        double cx = wb.getCenter().getX();
        double cz = wb.getCenter().getZ();
        this.borderMinX = (int) Math.ceil(cx - half);
        this.borderMaxX = (int) Math.floor(cx + half);
        this.borderMinZ = (int) Math.ceil(cz - half);
        this.borderMaxZ = (int) Math.floor(cz + half);
    }

    private World getWorld() {
        if (this.borderWorld == null) {
            return null;
        }
        return Bukkit.getWorld(this.borderWorld);
    }

    public boolean isShrinking() {
        return this.isShrinking;
    }

    public double getShrunkAmount() {
        if (this.isShrinking) {
            return this.shrinkStartSize - this.shrinkCurrentSize;
        }
        return 0.0d;
    }

    public long getShrinkElapsedSeconds() {
        if (!this.isShrinking || this.shrinkStartMs == 0) {
            return 0L;
        }
        return (System.currentTimeMillis() - this.shrinkStartMs) / 1000;
    }

    public double getCurrentSize() {
        return this.lastKnownSize;
    }

    public int getBorderMinX() {
        return this.borderMinX;
    }

    public int getBorderMinZ() {
        return this.borderMinZ;
    }

    public int getBorderMaxX() {
        return this.borderMaxX;
    }

    public int getBorderMaxZ() {
        return this.borderMaxZ;
    }

    public String getBorderWorld() {
        return this.borderWorld;
    }

    public int getBorderSizeX() {
        return this.borderMaxX - this.borderMinX;
    }

    public int getBorderSizeZ() {
        return this.borderMaxZ - this.borderMinZ;
    }

    public double getLiveWorldBorderSize() {
        World world = getWorld();
        if (world == null) {
            if (!this.plugin.getArenaManager().hasArena()) {
                return -1.0d;
            }
            world = this.plugin.getArenaManager().getArena().getWorld();
            if (world == null) {
                return -1.0d;
            }
        }
        return world.getWorldBorder().getSize();
    }

    public boolean isInsideBorder(Location loc) {
        if (!this.borderModeEnabled) {
            return true;
        }
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(this.borderWorld)) {
            return false;
        }
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        return x >= this.borderMinX && x <= this.borderMaxX && z >= this.borderMinZ && z <= this.borderMaxZ;
    }

    public int clampMinX(int arenaMinX) {
        return this.borderModeEnabled ? Math.max(arenaMinX, this.borderMinX) : arenaMinX;
    }

    public int clampMaxX(int arenaMaxX) {
        return this.borderModeEnabled ? Math.min(arenaMaxX, this.borderMaxX) : arenaMaxX;
    }

    public int clampMinZ(int arenaMinZ) {
        return this.borderModeEnabled ? Math.max(arenaMinZ, this.borderMinZ) : arenaMinZ;
    }

    public int clampMaxZ(int arenaMaxZ) {
        return this.borderModeEnabled ? Math.min(arenaMaxZ, this.borderMaxZ) : arenaMaxZ;
    }

    public double getShrinkTargetSize() {
        return 0.0d;
    }

    public long getShrinkRemainingSeconds() {
        return 0L;
    }
}
