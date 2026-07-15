package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/MapSnapshot.class */
public class MapSnapshot {
    private final DGLavaRise plugin;
    private final File snapshotFile;
    private int snapMinX;
    private int snapMaxX;
    private int snapMinY;
    private int snapMaxY;
    private int snapMinZ;
    private int snapMaxZ;
    private String snapWorld;
    private static final int OVERFLOW_PADDING = 10;
    private final Map<Long, BlockData> snapshot = new HashMap();
    private final Map<Long, ItemStack[]> chestInventories = new HashMap();
    private boolean hasSnapshot = false;

    public MapSnapshot(DGLavaRise plugin) {
        this.plugin = plugin;
        this.snapshotFile = new File(plugin.getDataFolder(), "snapshot.dat");
        loadFromDisk();
    }

    private static long pack(int x, int y, int z) {
        return (((long) (x + 33554432)) << 38) | (((long) (y + 2048)) << 26) | ((long) (z + 33554432));
    }

    private static String formatFileSize(long bytes) {
        return bytes < 1024 ? bytes + " B" : bytes < 1048576 ? String.format("%.2f KB", Double.valueOf(bytes / 1024.0d)) : bytes < 1073741824 ? String.format("%.2f MB", Double.valueOf(bytes / 1048576.0d)) : String.format("%.2f GB", Double.valueOf(bytes / 1.073741824E9d));
    }

    private String getSnapshotFileSize() {
        if (this.snapshotFile.exists()) {
            return formatFileSize(this.snapshotFile.length());
        }
        return "0 B";
    }

    public void capture(Runnable onComplete) {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            if (onComplete != null) {
                onComplete.run();
                return;
            }
            return;
        }
        World world = arena.getWorld();
        if (world == null) {
            if (onComplete != null) {
                onComplete.run();
                return;
            }
            return;
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        int minX = (bs.isEnabled() ? bs.clampMinX(arena.getMinX()) : arena.getMinX()) - OVERFLOW_PADDING;
        int maxX = (bs.isEnabled() ? bs.clampMaxX(arena.getMaxX()) : arena.getMaxX()) + OVERFLOW_PADDING;
        int minY = arena.getMinY();
        int maxY = arena.getMaxY();
        int minZ = (bs.isEnabled() ? bs.clampMinZ(arena.getMinZ()) : arena.getMinZ()) - OVERFLOW_PADDING;
        int maxZ = (bs.isEnabled() ? bs.clampMaxZ(arena.getMaxZ()) : arena.getMaxZ()) + OVERFLOW_PADDING;
        if (minX > maxX || minZ > maxZ) {
            if (onComplete != null) {
                onComplete.run();
                return;
            }
            return;
        }
        this.snapMinX = minX;
        this.snapMaxX = maxX;
        this.snapMinY = minY;
        this.snapMaxY = maxY;
        this.snapMinZ = minZ;
        this.snapMaxZ = maxZ;
        this.snapWorld = world.getName();
        this.snapshot.clear();
        this.hasSnapshot = false;
        List<int[]> chunks = new ArrayList<>();
        for (int cx = minX >> 4; cx <= (maxX >> 4); cx++) {
            for (int cz = minZ >> 4; cz <= (maxZ >> 4); cz++) {
                chunks.add(new int[]{cx, cz});
            }
        }
        int totalChunks = chunks.size();
        int[] index = {0};
        int chunksPerTick = this.plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        MiniMessage mm = MiniMessage.miniMessage();
        this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int i = index[0];
                index[0] = i + 1;
                int[] c = (int[]) chunks.get(i);
                int cx2 = c[0];
                int cz2 = c[1];
                if (!world.isChunkLoaded(cx2, cz2)) {
                    world.loadChunk(cx2, cz2, false);
                }
                if (world.isChunkLoaded(cx2, cz2)) {
                    Chunk chunk = world.getChunkAt(cx2, cz2);
                    int bx0 = Math.max(cx2 << 4, minX);
                    int bx1 = Math.min((cx2 << 4) + 15, maxX);
                    int bz0 = Math.max(cz2 << 4, minZ);
                    int bz1 = Math.min((cz2 << 4) + 15, maxZ);
                    for (int y = minY; y <= maxY; y++) {
                        for (int x = bx0; x <= bx1; x++) {
                            for (int z = bz0; z <= bz1; z++) {
                                Block block = chunk.getBlock(x & 15, y, z & 15);
                                this.snapshot.put(Long.valueOf(pack(x, y, z)), block.getBlockData().clone());
                                if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                                    Chest state = block.getState();
                                    if (state instanceof Chest) {
                                        Chest chest = state;
                                        Inventory inv = chest.getBlockInventory();
                                        ItemStack[] contents = inv.getContents();
                                        boolean hasItems = false;
                                        int len$ = contents.length;
                                        int i$ = 0;
                                        while (true) {
                                            if (i$ >= len$) {
                                                break;
                                            }
                                            ItemStack item = contents[i$];
                                            if (item == null || item.getType().isAir()) {
                                                i$++;
                                            } else {
                                                hasItems = true;
                                                break;
                                            }
                                        }
                                        if (hasItems) {
                                            this.chestInventories.put(Long.valueOf(pack(x, y, z)), (ItemStack[]) contents.clone());
                                        }
                                    }
                                }
                            }
                        }
                    }
                    processed++;
                    if (totalChunks > 0) {
                        int pct = (int) ((100.0d * ((double) index[0])) / ((double) totalChunks));
                        String color1 = pct < 50 ? "#00FF88" : pct < 80 ? "#FFD700" : "#FF6600";
                        String color2 = pct < 50 ? "#00CC66" : pct < 80 ? "#FFA500" : "#FF0000";
                        String bar = buildProgressBar(pct);
                        long estimatedBytes = (long) (((double) this.snapshot.size()) * 0.15d);
                        String estimatedSize = formatFileSize(estimatedBytes);
                        Component ab = mm.deserialize("<b><gradient:" + color1 + ":" + color2 + ">📸 Snapshot</gradient></b> <gray>" + bar + "</gray> <gradient:" + color1 + ":" + color2 + "><b>" + pct + "%</b></gradient> <gray>(~" + estimatedSize + ")</gray>");
                        for (Player p : Bukkit.getOnlinePlayers()) {
                            p.sendActionBar(ab);
                        }
                    }
                } else {
                    processed++;
                }
            }
            if (index[0] >= chunks.size()) {
                task.cancel();
                this.hasSnapshot = true;
                this.plugin.getLogger().info("[MapSnapshot] Captured " + this.snapshot.size() + " blocks (padding=10).");
                saveToDisk();
                String actualSize = getSnapshotFileSize();
                Component done = mm.deserialize("<b><gradient:#00FF88:#00CC66>📸 Snapshot</gradient></b> <gray>" + buildProgressBar(100) + "</gray> <gradient:#00FF88:#00CC66><b>100%  ✓</b></gradient> <gray>(" + actualSize + " saved)</gray>");
                for (Player p2 : Bukkit.getOnlinePlayers()) {
                    p2.sendActionBar(done);
                }
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        }, 1L, 1L);
    }

    public void restore(Runnable onComplete) {
        if (!this.hasSnapshot) {
            this.plugin.getLogger().warning("[MapSnapshot] No snapshot to restore!");
            if (onComplete != null) {
                onComplete.run();
                return;
            }
            return;
        }
        World world = Bukkit.getWorld(this.snapWorld);
        if (world == null) {
            if (onComplete != null) {
                onComplete.run();
                return;
            }
            return;
        }
        int removedEntities = 0;
        for (Entity entity : world.getEntities()) {
            if ((entity instanceof Item) || (entity instanceof ExperienceOrb) || (entity instanceof Monster) || (entity instanceof Animals)) {
                Location loc = entity.getLocation();
                if (loc.getX() >= this.snapMinX && loc.getX() <= this.snapMaxX && loc.getY() >= this.snapMinY && loc.getY() <= this.snapMaxY && loc.getZ() >= this.snapMinZ && loc.getZ() <= this.snapMaxZ) {
                    entity.remove();
                    removedEntities++;
                }
            }
        }
        this.plugin.getLogger().info("[MapSnapshot] Removed " + removedEntities + " entities from arena.");
        int clearedChests = 0;
        for (int cx = this.snapMinX >> 4; cx <= (this.snapMaxX >> 4); cx++) {
            for (int cz = this.snapMinZ >> 4; cz <= (this.snapMaxZ >> 4); cz++) {
                if (!world.isChunkLoaded(cx, cz)) {
                    world.loadChunk(cx, cz, true);
                }
                if (world.isChunkLoaded(cx, cz)) {
                    Chunk chunk = world.getChunkAt(cx, cz);
                    int bx0 = Math.max(cx << 4, this.snapMinX);
                    int bx1 = Math.min((cx << 4) + 15, this.snapMaxX);
                    int bz0 = Math.max(cz << 4, this.snapMinZ);
                    int bz1 = Math.min((cz << 4) + 15, this.snapMaxZ);
                    for (int y = this.snapMinY; y <= this.snapMaxY; y++) {
                        for (int x = bx0; x <= bx1; x++) {
                            for (int z = bz0; z <= bz1; z++) {
                                Block block = chunk.getBlock(x & 15, y, z & 15);
                                if (block.getType() == Material.CHEST || block.getType() == Material.TRAPPED_CHEST) {
                                    Chest state = block.getState();
                                    if (state instanceof Chest) {
                                        Chest chest = state;
                                        chest.getBlockInventory().clear();
                                        clearedChests++;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        this.plugin.getLogger().info("[MapSnapshot] Cleared " + clearedChests + " chests before restore.");
        List<int[]> chunks = new ArrayList<>();
        for (int cx2 = this.snapMinX >> 4; cx2 <= (this.snapMaxX >> 4); cx2++) {
            for (int cz2 = this.snapMinZ >> 4; cz2 <= (this.snapMaxZ >> 4); cz2++) {
                chunks.add(new int[]{cx2, cz2});
            }
        }
        int[] index = {0};
        int chunksPerTick = this.plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        int[] totalBlocksRestored = {0};
        MiniMessage mm = MiniMessage.miniMessage();
        this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, task -> {
            int processed = 0;
            while (index[0] < chunks.size() && processed < chunksPerTick) {
                int i = index[0];
                index[0] = i + 1;
                int[] c = (int[]) chunks.get(i);
                int cx3 = c[0];
                int cz3 = c[1];
                if (!world.isChunkLoaded(cx3, cz3)) {
                    world.loadChunk(cx3, cz3, true);
                }
                if (world.isChunkLoaded(cx3, cz3)) {
                    Chunk chunk2 = world.getChunkAt(cx3, cz3);
                    int bx02 = Math.max(cx3 << 4, this.snapMinX);
                    int bx12 = Math.min((cx3 << 4) + 15, this.snapMaxX);
                    int bz02 = Math.max(cz3 << 4, this.snapMinZ);
                    int bz12 = Math.min((cz3 << 4) + 15, this.snapMaxZ);
                    for (int y2 = this.snapMinY; y2 <= this.snapMaxY; y2++) {
                        for (int x2 = bx02; x2 <= bx12; x2++) {
                            for (int z2 = bz02; z2 <= bz12; z2++) {
                                Block block2 = chunk2.getBlock(x2 & 15, y2, z2 & 15);
                                BlockData data = this.snapshot.get(Long.valueOf(pack(x2, y2, z2)));
                                if (data == null) {
                                    Material type = block2.getType();
                                    if (type == Material.LAVA || type == Material.FIRE || type == Material.LIGHTNING_ROD || type == Material.SMOKER) {
                                        block2.setType(Material.AIR, false);
                                    }
                                } else if (!block2.getBlockData().equals(data)) {
                                    block2.setBlockData(data, false);
                                    totalBlocksRestored[0] = totalBlocksRestored[0] + 1;
                                }
                            }
                        }
                    }
                    processed++;
                    if (chunks.size() > 0) {
                        int pct = (int) ((100.0d * ((double) index[0])) / ((double) chunks.size()));
                        if (pct % 25 == 0) {
                            String bar = buildProgressBar(pct);
                            String color1 = pct < 50 ? "#00FF88" : "#FFD700";
                            String color2 = pct < 50 ? "#00CC66" : "#FF6600";
                            String fileSize = getSnapshotFileSize();
                            Component ab = mm.deserialize("<b><gradient:" + color1 + ":" + color2 + ">🔄 Restore</gradient></b> <gray>" + bar + "</gray> <gradient:" + color1 + ":" + color2 + "><b>" + pct + "%</b></gradient> <gray>(" + fileSize + ")</gray>");
                            for (Player p : Bukkit.getOnlinePlayers()) {
                                p.sendActionBar(ab);
                            }
                        }
                    }
                } else {
                    processed++;
                }
            }
            if (index[0] >= chunks.size()) {
                task.cancel();
                this.plugin.getLogger().info("[MapSnapshot] Restore complete. Restored " + totalBlocksRestored[0] + " blocks.");
                if (!this.chestInventories.isEmpty()) {
                    int restoredChests = 0;
                    for (Map.Entry<Long, ItemStack[]> entry : this.chestInventories.entrySet()) {
                        long key = entry.getKey().longValue();
                        int cx4 = ((int) ((key >>> 38) - 33554432)) >> 4;
                        int cy = ((int) ((key >>> 26) & 4095)) - 2048;
                        int cz4 = ((int) (key & 268435455)) - 33554432;
                        if (!world.isChunkLoaded(cx4, cz4)) {
                            world.loadChunk(cx4, cz4, true);
                        }
                        if (world.isChunkLoaded(cx4, cz4)) {
                            Block block3 = world.getBlockAt((int) ((key >>> 38) - 33554432), cy, ((int) (key & 268435455)) - 33554432);
                            if (block3.getType() == Material.CHEST || block3.getType() == Material.TRAPPED_CHEST) {
                                Chest state2 = block3.getState();
                                if (state2 instanceof Chest) {
                                    Chest chest2 = state2;
                                    chest2.getBlockInventory().setContents(entry.getValue());
                                    restoredChests++;
                                }
                            }
                        }
                    }
                    this.plugin.getLogger().info("[MapSnapshot] Restored " + restoredChests + " chest inventories.");
                }
                String fileSize2 = getSnapshotFileSize();
                Component done = mm.deserialize("<b><gradient:#00FF88:#00CC66>🔄 Restore</gradient></b> <gray>" + buildProgressBar(100) + "</gray> <gradient:#00FF88:#00CC66><b>100% ✓ Arena Ready!</b></gradient> <gray>(" + fileSize2 + " snapshot)</gray>");
                for (Player p2 : Bukkit.getOnlinePlayers()) {
                    p2.sendActionBar(done);
                }
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        }, 1L, 1L);
    }

    public boolean hasSnapshot() {
        return this.hasSnapshot;
    }

    private String buildProgressBar(int pct) {
        int filled = pct / 5;
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < 20) {
            sb.append(i < filled ? "█" : "░");
            i++;
        }
        return sb.toString();
    }

    public void clear() {
        this.snapshot.clear();
        this.chestInventories.clear();
        this.hasSnapshot = false;
        if (this.snapshotFile.exists()) {
            this.snapshotFile.delete();
        }
    }

    private void saveToDisk() {
        try {
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(this.snapshotFile)));
            try {
                out.writeUTF(this.snapWorld);
                out.writeInt(this.snapMinX);
                out.writeInt(this.snapMaxX);
                out.writeInt(this.snapMinY);
                out.writeInt(this.snapMaxY);
                out.writeInt(this.snapMinZ);
                out.writeInt(this.snapMaxZ);
                out.writeInt(this.snapshot.size());
                for (Map.Entry<Long, BlockData> entry : this.snapshot.entrySet()) {
                    out.writeLong(entry.getKey().longValue());
                    out.writeUTF(entry.getValue().getAsString());
                }
                out.writeInt(this.chestInventories.size());
                for (Map.Entry<Long, ItemStack[]> entry2 : this.chestInventories.entrySet()) {
                    out.writeLong(entry2.getKey().longValue());
                    ItemStack[] contents = entry2.getValue();
                    out.writeInt(contents.length);
                    for (ItemStack item : contents) {
                        if (item != null && !item.getType().isAir()) {
                            out.writeBoolean(true);
                            out.writeUTF(item.getType().name());
                            out.writeInt(item.getAmount());
                        } else {
                            out.writeBoolean(false);
                        }
                    }
                }
                this.plugin.getLogger().info("[MapSnapshot] Saved " + this.snapshot.size() + " blocks and " + this.chestInventories.size() + " chests to disk.");
                out.close();
            } finally {
            }
        } catch (IOException e) {
            this.plugin.getLogger().warning("[MapSnapshot] Failed to save snapshot: " + e.getMessage());
        }
    }

    private void loadFromDisk() {
        if (!this.snapshotFile.exists()) {
            return;
        }
        try {
            DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(this.snapshotFile)));
            try {
                this.snapWorld = in.readUTF();
                this.snapMinX = in.readInt();
                this.snapMaxX = in.readInt();
                this.snapMinY = in.readInt();
                this.snapMaxY = in.readInt();
                this.snapMinZ = in.readInt();
                this.snapMaxZ = in.readInt();
                int count = in.readInt();
                this.snapshot.clear();
                for (int i = 0; i < count; i++) {
                    long key = in.readLong();
                    String dataStr = in.readUTF();
                    try {
                        this.snapshot.put(Long.valueOf(key), Bukkit.createBlockData(dataStr));
                    } catch (IllegalArgumentException e) {
                    }
                }
                int chestCount = in.readInt();
                this.chestInventories.clear();
                for (int i2 = 0; i2 < chestCount; i2++) {
                    long key2 = in.readLong();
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
                            } catch (IllegalArgumentException e2) {
                                this.plugin.getLogger().warning("[MapSnapshot] Failed to load chest item: " + materialName);
                            }
                        }
                    }
                    this.chestInventories.put(Long.valueOf(key2), contents);
                }
                this.hasSnapshot = !this.snapshot.isEmpty();
                this.plugin.getLogger().info("[MapSnapshot] Loaded " + this.snapshot.size() + " blocks and " + this.chestInventories.size() + " chests from disk (world=" + this.snapWorld + ").");
                in.close();
            } finally {
            }
        } catch (IOException e3) {
            this.plugin.getLogger().warning("[MapSnapshot] Failed to load snapshot: " + e3.getMessage());
            this.hasSnapshot = false;
        }
    }
}
