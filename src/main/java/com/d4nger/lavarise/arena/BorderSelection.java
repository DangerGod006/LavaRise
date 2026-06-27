package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.World;
import org.bukkit.WorldBorder;

/**
 * @author WAHAJ
 */
public class BorderSelection {

    private final DGLavaRise plugin;

    private boolean borderModeEnabled = false;
    private String borderWorld;

    private int borderMinX, borderMinZ, borderMaxX, borderMaxZ;

    // Shrink detection
    private double lastKnownSize = -1;
    private boolean isShrinking = false;
    private int shrinkStableTickCount = 0;
    private static final int SHRINK_STABLE_TICKS = 40;

    // Shrink info tracked manually
    private double shrinkStartSize = 0;
    private double shrinkCurrentSize = 0;
    private long shrinkStartMs = 0;

    public static final int MAX_BORDER_SIZE = 1000;

    public BorderSelection(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    // ─── Enable / Disable ──────────────────────────────────────────

    public boolean enable() {
        if (!plugin.getArenaManager().hasArena()) {
            return false;
        }
        World world = plugin.getArenaManager().getArena().getWorld();
        if (world == null) {
            return false;
        }

        WorldBorder wb = world.getWorldBorder();
        double size = wb.getSize();
        if (size > MAX_BORDER_SIZE) {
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

    /**
     * Enable border selection directly on a specific world (used after map creation)
     */
    public void enableForWorld(World world) {
        if (world == null) {
            return;
        }
        WorldBorder wb = world.getWorldBorder();
        double size = wb.getSize();
        if (size > MAX_BORDER_SIZE) {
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
        borderModeEnabled = false;
        isShrinking = false;
        lastKnownSize = -1;
    }

    public boolean isEnabled() { return borderModeEnabled; }

    // ─── Live Update ───────────────────────────────────────────────

    public boolean tickUpdate() {
        if (!borderModeEnabled) {
            return false;
        }
        World world = getWorld();
        if (world == null) {
            return false;
        }

        WorldBorder wb = world.getWorldBorder();
        double currentSize = wb.getSize();

        if (lastKnownSize > 0 && currentSize < lastKnownSize - 0.01) {
            if (!isShrinking) {
                shrinkStartSize = lastKnownSize;
                shrinkStartMs = System.currentTimeMillis();
            }
            isShrinking = true;
            shrinkCurrentSize = currentSize;
            shrinkStableTickCount = 0;
        } else if (isShrinking) {
            shrinkStableTickCount++;
            if (shrinkStableTickCount >= SHRINK_STABLE_TICKS) {
                isShrinking = false;
                shrinkStableTickCount = 0;
            }
        }

        lastKnownSize = currentSize;
        updateBoundsFromLive(wb);
        return isShrinking;
    }

    private void updateBoundsFromLive(WorldBorder wb) {
        double size = wb.getSize();
        double half = size / 2.0;
        double cx = wb.getCenter().getX();
        double cz = wb.getCenter().getZ();
        borderMinX = (int) Math.ceil(cx - half);
        borderMaxX = (int) Math.floor(cx + half);
        borderMinZ = (int) Math.ceil(cz - half);
        borderMaxZ = (int) Math.floor(cz + half);
    }

    private World getWorld() {
        if (borderWorld == null) {
            return null;
        }
        return org.bukkit.Bukkit.getWorld(borderWorld);
    }

    // ─── Shrink Info ───────────────────────────────────────────────

    public boolean isShrinking() { return isShrinking; }

    /** How many blocks shrunk so far in this shrink event */
    public double getShrunkAmount() {
        return isShrinking ? shrinkStartSize - shrinkCurrentSize : 0;
    }

    /** How many seconds since shrink started */
    public long getShrinkElapsedSeconds() {
        if (!isShrinking || shrinkStartMs == 0) {
            return 0;
        }
        return (System.currentTimeMillis() - shrinkStartMs) / 1000;
    }

    /** Current live border size */
    public double getCurrentSize() { return lastKnownSize; }

    // ─── Getters ───────────────────────────────────────────────────

    public int getBorderMinX() { return borderMinX; }
    public int getBorderMinZ() { return borderMinZ; }
    public int getBorderMaxX() { return borderMaxX; }
    public int getBorderMaxZ() { return borderMaxZ; }
    public String getBorderWorld() { return borderWorld; }
    public int getBorderSizeX() { return borderMaxX - borderMinX; }
    public int getBorderSizeZ() { return borderMaxZ - borderMinZ; }

    public double getLiveWorldBorderSize() {
        World world = getWorld();
        if (world == null) {
            if (!plugin.getArenaManager().hasArena()) {
                return -1;
            }
            world = plugin.getArenaManager().getArena().getWorld();
            if (world == null) {
                return -1;
            }
        }
        return world.getWorldBorder().getSize();
    }

    public boolean isInsideBorder(org.bukkit.Location loc) {
        if (!borderModeEnabled) {
            return true;
        }
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(borderWorld)) {
            return false;
        }
        int x = loc.getBlockX(), z = loc.getBlockZ();
        return x >= borderMinX && x <= borderMaxX && z >= borderMinZ && z <= borderMaxZ;
    }

    public int clampMinX(int arenaMinX) { return borderModeEnabled ? Math.max(arenaMinX, borderMinX) : arenaMinX; }
    public int clampMaxX(int arenaMaxX) { return borderModeEnabled ? Math.min(arenaMaxX, borderMaxX) : arenaMaxX; }
    public int clampMinZ(int arenaMinZ) { return borderModeEnabled ? Math.max(arenaMinZ, borderMinZ) : arenaMinZ; }
    public int clampMaxZ(int arenaMaxZ) { return borderModeEnabled ? Math.min(arenaMaxZ, borderMaxZ) : arenaMaxZ; }

    public double getShrinkTargetSize() {
        return 0;
    }

    public long getShrinkRemainingSeconds() {
        return 0;
    }
}
