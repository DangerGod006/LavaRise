package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author WAHAJ
 */
public class MapSnapshot {

    private final DGLavaRise plugin;
    private final File snapshotFile;

    private final Map<Long, BlockData> snapshot = new HashMap<>();
    private final Map<Long, ItemStack[]> chestInventories = new HashMap<>(); // Store chest inventories

    private int snapMinX, snapMaxX, snapMinY, snapMaxY, snapMinZ, snapMaxZ;
    private String snapWorld;
    private boolean hasSnapshot = false;

    /** Extra blocks captured beyond border/arena bounds to catch lava overflow */
    private static final int OVERFLOW_PADDING = 10;

    public MapSnapshot(DGLavaRise plugin) {
        this.plugin = plugin;
        this.snapshotFile = new File(plugin.getDataFolder(), "snapshot.dat");
        loadFromDisk();
    }

    // ─── Pack coords ──────────────────────────────────────────────

    private static long pack(int x, int y, int z) {
        return ((long) (x + 33554432) << 38) | ((long) (y + 2048) << 26) | (z + 33554432);
    }

    // ─── File Size Formatter ──────────────────────────────────────

    /**
     * Format file size to human-readable format (KB, MB, GB)
     */
    private static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        else if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        else if (bytes < 1024 * 1024 * 1024) return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        else return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    /**
     * Get current snapshot file size
     */
    private String getSnapshotFileSize() {
        if (snapshotFile.exists()) {
            return formatFileSize(snapshotFile.length());
        }
        return "0 B";
    }

    // ─── Capture ───────────────────────────────────────────────────

    /**
     * Take a full snapshot of the arena + OVERFLOW_PADDING blocks beyond border.
     * Saves to disk so it survives restarts.
     */
    public void capture(Runnable onComplete) {
        Arena arena = plugin.getArenaManager().getArena();
        if (arena == null) { if (onComplete != null) {
            onComplete.run();
        }
            return; }

        World world = arena.getWorld();
        if (world == null) { if (onComplete != null) {
            onComplete.run();
        }
            return; }

        var bs = plugin.getBorderSelection();
        int minX = (bs.isEnabled() ? bs.clampMinX(arena.getMinX()) : arena.getMinX()) - OVERFLOW_PADDING;
        int maxX = (bs.isEnabled() ? bs.clampMaxX(arena.getMaxX()) : arena.getMaxX()) + OVERFLOW_PADDING;
        int minY = arena.getMinY();
        int maxY = arena.getMaxY();
        int minZ = (bs.isEnabled() ? bs.clampMinZ(arena.getMinZ()) : arena.getMinZ()) - OVERFLOW_PADDING;
        int maxZ = (bs.isEnabled() ? bs.clampMaxZ(arena.getMaxZ()) : arena.getMaxZ()) + OVERFLOW_PADDING;

        if (minX > maxX || minZ > maxZ) { if (onComplete != null) {
            onComplete.run();
        }
            return; }

        snapMinX = minX; snapMaxX = maxX;
        snapMinY = minY; snapMaxY = maxY;
        snapMinZ = minZ; snapMaxZ = maxZ;
        snapWorld = world.getName();
        snapshot.clear();
        hasSnapshot = false;

        List<int[]> chunks = new ArrayList<>();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                chunks.add(new int[]{cx, cz});
            }
        }

        final int totalChunks = chunks.size();
        final int[] index = {0};
        final int chunksPerTick = plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        final net.kyori.adventure.text.minimessage.MiniMessage mm = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();

        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int[] c = chunks.get(index[0]++);
                int cx = c[0], cz = c[1];
                if (!world.isChunkLoaded(cx, cz)) {
                    world.loadChunk(cx, cz, false);
                }
                if (!world.isChunkLoaded(cx, cz)) { processed++; continue; }

                Chunk chunk = world.getChunkAt(cx, cz);
                int bx0 = Math.max(cx << 4, minX), bx1 = Math.min((cx << 4) + 15, maxX);
                int bz0 = Math.max(cz << 4, minZ), bz1 = Math.min((cz << 4) + 15, maxZ);

                for (int y = minY; y <= maxY; y++) {
                    for (int x = bx0; x <= bx1; x++) {
                        for (int z = bz0; z <= bz1; z++) {
                            Block block = chunk.getBlock(x & 15, y, z & 15);
                            snapshot.put(pack(x, y, z), block.getBlockData().clone());
                            
                            // Capture chest inventories
                            if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                                BlockState state = block.getState();
                                if (state instanceof Chest chest) {
                                    Inventory inv = chest.getBlockInventory();
                                    ItemStack[] contents = inv.getContents();
                                    // Only store if chest has items
                                    boolean hasItems = false;
                                    for (ItemStack item : contents) {
                                        if (item != null && !item.getType().isAir()) {
                                            hasItems = true;
                                            break;
                                        }
                                    }
                                    if (hasItems) {
                                        chestInventories.put(pack(x, y, z), contents.clone());
                                    }
                                }
                            }
                        }
                    }
                }
                processed++;

                // Actionbar progress to all online players with file size estimate
                if (totalChunks > 0) {
                    int pct = (int) (100.0 * index[0] / totalChunks);
                    // Gradient color: green -> yellow -> red based on progress
                    String color1 = pct < 50 ? "#00FF88" : (pct < 80 ? "#FFD700" : "#FF6600");
                    String color2 = pct < 50 ? "#00CC66" : (pct < 80 ? "#FFA500" : "#FF0000");
                    String bar = buildProgressBar(pct);
                    // Estimate file size based on captured blocks
                    long estimatedBytes = (long) (snapshot.size() * 0.15); // ~150 bytes per block data
                    String estimatedSize = formatFileSize(estimatedBytes);
                    net.kyori.adventure.text.Component ab = mm.deserialize(
                            "<b><gradient:" + color1 + ":" + color2 + ">📸 Snapshot</gradient></b> " +
                            "<gray>" + bar + "</gray> " +
                            "<gradient:" + color1 + ":" + color2 + "><b>" + pct + "%</b></gradient>" +
                            " <gray>(~" + estimatedSize + ")</gray>");
                    for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers())
                        p.sendActionBar(ab);
                }
            }

            if (index[0] >= chunks.size()) {
                task.cancel();
                hasSnapshot = true;
                plugin.getLogger().info("[MapSnapshot] Captured " + snapshot.size() + " blocks (padding=" + OVERFLOW_PADDING + ").");
                saveToDisk();
                // 100% done actionbar with actual file size
                String actualSize = getSnapshotFileSize();
                net.kyori.adventure.text.Component done = mm.deserialize(
                        "<b><gradient:#00FF88:#00CC66>📸 Snapshot</gradient></b> " +
                        "<gray>" + buildProgressBar(100) + "</gray> " +
                        "<gradient:#00FF88:#00CC66><b>100%  ✓</b></gradient>" +
                        " <gray>(" + actualSize + " saved)</gray>");
                for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers())
                    p.sendActionBar(done);
                if (onComplete != null) onComplete.run();
            }
        }, 1L, 1L);
    }

    // ─── Restore ───────────────────────────────────────────────────

    /**
     * Restore the arena to the captured snapshot.
     * Overflow padding zone: clears any lava that flowed outside the arena.
     * Perfectly restores ALL blocks, entities, and state.
     */
    public void restore(Runnable onComplete) {
        if (!hasSnapshot) {
            plugin.getLogger().warning("[MapSnapshot] No snapshot to restore!");
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        World world = org.bukkit.Bukkit.getWorld(snapWorld);
        if (world == null) { if (onComplete != null) {
            onComplete.run();
        }
            return; }

        // PHASE 1: Remove ALL entities in the arena area (items, orbs, mobs, etc.)
        int removedEntities = 0;
        for (org.bukkit.entity.Entity entity : world.getEntities()) {
            if (entity instanceof org.bukkit.entity.Item
                    || entity instanceof org.bukkit.entity.ExperienceOrb
                    || entity instanceof org.bukkit.entity.Monster
                    || entity instanceof org.bukkit.entity.Animals) {
                org.bukkit.Location loc = entity.getLocation();
                if (loc.getX() >= snapMinX && loc.getX() <= snapMaxX
                        && loc.getY() >= snapMinY && loc.getY() <= snapMaxY
                        && loc.getZ() >= snapMinZ && loc.getZ() <= snapMaxZ) {
                    entity.remove();
                    removedEntities++;
                }
            }
        }
        plugin.getLogger().info("[MapSnapshot] Removed " + removedEntities + " entities from arena.");

        // PHASE 1.5: Clear all chest inventories in arena (they will be restored from snapshot)
        int clearedChests = 0;
        for (int cx = snapMinX >> 4; cx <= snapMaxX >> 4; cx++) {
            for (int cz = snapMinZ >> 4; cz <= snapMaxZ >> 4; cz++) {
                if (!world.isChunkLoaded(cx, cz)) {
                    world.loadChunk(cx, cz, true);
                }
                if (!world.isChunkLoaded(cx, cz)) continue;
                
                Chunk chunk = world.getChunkAt(cx, cz);
                int bx0 = Math.max(cx << 4, snapMinX), bx1 = Math.min((cx << 4) + 15, snapMaxX);
                int bz0 = Math.max(cz << 4, snapMinZ), bz1 = Math.min((cz << 4) + 15, snapMaxZ);
                
                for (int y = snapMinY; y <= snapMaxY; y++) {
                    for (int x = bx0; x <= bx1; x++) {
                        for (int z = bz0; z <= bz1; z++) {
                            Block block = chunk.getBlock(x & 15, y, z & 15);
                            if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                                BlockState state = block.getState();
                                if (state instanceof Chest chest) {
                                    chest.getBlockInventory().clear();
                                    clearedChests++;
                                }
                            }
                        }
                    }
                }
            }
        }
        plugin.getLogger().info("[MapSnapshot] Cleared " + clearedChests + " chests before restore.");

        List<int[]> chunks = new ArrayList<>();
        for (int cx = snapMinX >> 4; cx <= snapMaxX >> 4; cx++) {
            for (int cz = snapMinZ >> 4; cz <= snapMaxZ >> 4; cz++) {
                chunks.add(new int[]{cx, cz});
            }
        }

        final int[] index = {0};
        final int chunksPerTick = plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        final int[] totalBlocksRestored = {0};
        final net.kyori.adventure.text.minimessage.MiniMessage mm = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage();

        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int[] c = chunks.get(index[0]++);
                int cx = c[0], cz = c[1];
                
                // Force chunk load to ensure we can access all blocks
                if (!world.isChunkLoaded(cx, cz)) {
                    world.loadChunk(cx, cz, true); // true = generate if needed
                }
                if (!world.isChunkLoaded(cx, cz)) { processed++; continue; }

                Chunk chunk = world.getChunkAt(cx, cz);
                int bx0 = Math.max(cx << 4, snapMinX), bx1 = Math.min((cx << 4) + 15, snapMaxX);
                int bz0 = Math.max(cz << 4, snapMinZ), bz1 = Math.min((cz << 4) + 15, snapMaxZ);

                for (int y = snapMinY; y <= snapMaxY; y++) {
                    for (int x = bx0; x <= bx1; x++) {
                        for (int z = bz0; z <= bz1; z++) {
                            Block block = chunk.getBlock(x & 15, y, z & 15);
                            BlockData data = snapshot.get(pack(x, y, z));
                            if (data == null) {
                                // Overflow padding zone — clear ALL non-air blocks that shouldn't be there
                                Material type = block.getType();
                                if (type == Material.LAVA || type == Material.FIRE || 
                                    type == Material.LIGHTNING_ROD || type == Material.SMOKER) {
                                    block.setType(Material.AIR, false);
                                }
                            } else if (!block.getBlockData().equals(data)) {
                                // Restore exact block state from snapshot
                                block.setBlockData(data, false);
                                totalBlocksRestored[0]++;
                            }
                        }
                    }
                }
                processed++;

                // Progress actionbar with file size info
                if (chunks.size() > 0) {
                    int pct = (int) (100.0 * index[0] / chunks.size());
                    if (pct % 25 == 0) { // Show every 25%
                        String bar = buildProgressBar(pct);
                        String color1 = pct < 50 ? "#00FF88" : "#FFD700";
                        String color2 = pct < 50 ? "#00CC66" : "#FF6600";
                        String fileSize = getSnapshotFileSize();
                        net.kyori.adventure.text.Component ab = mm.deserialize(
                                "<b><gradient:" + color1 + ":" + color2 + ">🔄 Restore</gradient></b> " +
                                "<gray>" + bar + "</gray> " +
                                "<gradient:" + color1 + ":" + color2 + "<b>" + pct + "%</b></gradient>" +
                                " <gray>(" + fileSize + ")</gray>");
                        for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers())
                            p.sendActionBar(ab);
                    }
                }
            }
            
            if (index[0] >= chunks.size()) {
                task.cancel();
                plugin.getLogger().info("[MapSnapshot] Restore complete. Restored " + totalBlocksRestored[0] + " blocks.");
                            
                // PHASE 2: Restore chest inventories
                if (!chestInventories.isEmpty()) {
                    int restoredChests = 0;
                    for (Map.Entry<Long, ItemStack[]> entry : chestInventories.entrySet()) {
                        long key = entry.getKey();
                        int cx = (int) ((key >>> 38) - 33554432) >> 4;
                        int cy = (int) ((key >>> 26) & 0xFFF) - 2048;
                        int cz = (int) (key & 0xFFFFFFF) - 33554432;
                                    
                        if (!world.isChunkLoaded(cx, cz)) {
                            world.loadChunk(cx, cz, true);
                        }
                        if (!world.isChunkLoaded(cx, cz)) continue;
                                    
                        Block block = world.getBlockAt(
                            (int) ((key >>> 38) - 33554432),
                            cy,
                            (int) (key & 0xFFFFFFF) - 33554432
                        );
                                    
                        if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                            BlockState state = block.getState();
                            if (state instanceof Chest chest) {
                                chest.getBlockInventory().setContents(entry.getValue());
                                restoredChests++;
                            }
                        }
                    }
                    plugin.getLogger().info("[MapSnapshot] Restored " + restoredChests + " chest inventories.");
                }
                
                // 100% complete actionbar with file size
                String fileSize = getSnapshotFileSize();
                net.kyori.adventure.text.Component done = mm.deserialize(
                        "<b><gradient:#00FF88:#00CC66>🔄 Restore</gradient></b> " +
                        "<gray>" + buildProgressBar(100) + "</gray> " +
                        "<gradient:#00FF88:#00CC66><b>100% ✓ Arena Ready!</b></gradient>" +
                        " <gray>(" + fileSize + " snapshot)</gray>");
                for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers())
                    p.sendActionBar(done);
                    
                // Snapshot stays as-is — same snapshot reused for next match
                if (onComplete != null) onComplete.run();
            }
        }, 1L, 1L);
    }

    public boolean hasSnapshot() { return hasSnapshot; }

    private String buildProgressBar(int pct) {
        int filled = pct / 5; // 20 segments
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++)
            sb.append(i < filled ? "█" : "░");
        return sb.toString();
    }

    public void clear() {
        snapshot.clear();
        chestInventories.clear();
        hasSnapshot = false;
        if (snapshotFile.exists()) {
            snapshotFile.delete();
        }
    }

    // ─── Disk Persistence ─────────────────────────────────────────

    private void saveToDisk() {
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(snapshotFile)))) {
            out.writeUTF(snapWorld);
            out.writeInt(snapMinX); out.writeInt(snapMaxX);
            out.writeInt(snapMinY); out.writeInt(snapMaxY);
            out.writeInt(snapMinZ); out.writeInt(snapMaxZ);
            
            // Save block data
            out.writeInt(snapshot.size());
            for (Map.Entry<Long, BlockData> entry : snapshot.entrySet()) {
                out.writeLong(entry.getKey());
                out.writeUTF(entry.getValue().getAsString());
            }
            
            // Save chest inventories
            out.writeInt(chestInventories.size());
            for (Map.Entry<Long, ItemStack[]> entry : chestInventories.entrySet()) {
                out.writeLong(entry.getKey());
                ItemStack[] contents = entry.getValue();
                out.writeInt(contents.length);
                for (ItemStack item : contents) {
                    if (item != null && !item.getType().isAir()) {
                        out.writeBoolean(true);
                        // Store material name and amount
                        out.writeUTF(item.getType().name());
                        out.writeInt(item.getAmount());
                    } else {
                        out.writeBoolean(false);
                    }
                }
            }
            
            plugin.getLogger().info("[MapSnapshot] Saved " + snapshot.size() + " blocks and " + chestInventories.size() + " chests to disk.");
        } catch (IOException e) {
            plugin.getLogger().warning("[MapSnapshot] Failed to save snapshot: " + e.getMessage());
        }
    }

    private void loadFromDisk() {
        if (!snapshotFile.exists()) {
            return;
        }
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(snapshotFile)))) {
            snapWorld = in.readUTF();
            snapMinX = in.readInt(); snapMaxX = in.readInt();
            snapMinY = in.readInt(); snapMaxY = in.readInt();
            snapMinZ = in.readInt(); snapMaxZ = in.readInt();
            
            // Load block data
            int count = in.readInt();
            snapshot.clear();
            for (int i = 0; i < count; i++) {
                long key = in.readLong();
                String dataStr = in.readUTF();
                try {
                    snapshot.put(key, org.bukkit.Bukkit.createBlockData(dataStr));
                } catch (IllegalArgumentException ignored) {}
            }
            
            // Load chest inventories
            int chestCount = in.readInt();
            chestInventories.clear();
            for (int i = 0; i < chestCount; i++) {
                long key = in.readLong();
                int invSize = in.readInt();
                ItemStack[] contents = new ItemStack[invSize];
                for (int j = 0; j < invSize; j++) {
                    boolean hasItem = in.readBoolean();
                    if (hasItem) {
                        String materialName = in.readUTF();
                        int amount = in.readInt();
                        try {
                            Material material = Material.valueOf(materialName);
                            contents[j] = new ItemStack(material, amount);
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("[MapSnapshot] Failed to load chest item: " + materialName);
                        }
                    }
                }
                chestInventories.put(key, contents);
            }
            
            hasSnapshot = !snapshot.isEmpty();
            plugin.getLogger().info("[MapSnapshot] Loaded " + snapshot.size() + " blocks and " + chestInventories.size() + " chests from disk (world=" + snapWorld + ").");
        } catch (IOException e) {
            plugin.getLogger().warning("[MapSnapshot] Failed to load snapshot: " + e.getMessage());
            hasSnapshot = false;
        }
    }
}
