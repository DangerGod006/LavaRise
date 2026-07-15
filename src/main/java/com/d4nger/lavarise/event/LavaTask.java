package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.arena.BorderSelection;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/event/LavaTask.class */
public class LavaTask {
    private final DGLavaRise plugin;
    private final EventManager eventManager;
    private static final int TICK_INTERVAL = 4;
    private BukkitTask task;
    private int lastPlacedY;
    private int cachedMinX;
    private int cachedMaxX;
    private int cachedMinZ;
    private int cachedMaxZ;
    private static final Set<Material> SURVIVAL_BLOCKS = Set.of((Object[]) new Material[]{Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.NETHERITE_BLOCK, Material.ANCIENT_DEBRIS, Material.BARRIER, Material.OAK_DOOR, Material.SPRUCE_DOOR, Material.BIRCH_DOOR, Material.JUNGLE_DOOR, Material.ACACIA_DOOR, Material.DARK_OAK_DOOR, Material.MANGROVE_DOOR, Material.CHERRY_DOOR, Material.BAMBOO_DOOR, Material.IRON_DOOR, Material.COPPER_DOOR, Material.OAK_TRAPDOOR, Material.SPRUCE_TRAPDOOR, Material.BIRCH_TRAPDOOR, Material.JUNGLE_TRAPDOOR, Material.ACACIA_TRAPDOOR, Material.DARK_OAK_TRAPDOOR, Material.MANGROVE_TRAPDOOR, Material.CHERRY_TRAPDOOR, Material.BAMBOO_TRAPDOOR, Material.IRON_TRAPDOOR, Material.COPPER_TRAPDOOR, Material.SCAFFOLDING, Material.LADDER, Material.OAK_SLAB, Material.SPRUCE_SLAB, Material.BIRCH_SLAB, Material.JUNGLE_SLAB, Material.ACACIA_SLAB, Material.DARK_OAK_SLAB, Material.STONE_SLAB, Material.COBBLESTONE_SLAB, Material.BRICK_SLAB, Material.STONE_BRICK_SLAB, Material.NETHER_BRICK_SLAB, Material.QUARTZ_SLAB, Material.COBWEB, Material.STRING});
    private final MiniMessage mm = MiniMessage.miniMessage();
    private boolean paused = false;
    private boolean borderPaused = false;
    private final Deque<ChunkJob> pendingJobs = new ArrayDeque();
    private int chunksPerTick = TICK_INTERVAL;

    public LavaTask(DGLavaRise plugin, EventManager eventManager) {
        this.plugin = plugin;
        this.eventManager = eventManager;
    }

    public void start() {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            return;
        }
        this.lastPlacedY = arena.getMinY() - 1;
        this.eventManager.setCurrentLavaY(arena.getMinY());
        this.pendingJobs.clear();
        this.chunksPerTick = this.plugin.getConfig().getInt("performance.chunks-per-tick", TICK_INTERVAL);
        this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this::tick, 0L, 4L);
    }

    public void stop() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
        this.pendingJobs.clear();
    }

    public void pause() {
        this.paused = true;
    }

    public void resume() {
        this.paused = false;
    }

    private void tick() {
        if (!this.paused && !this.borderPaused) {
            this.eventManager.incrementElapsedTicks((long) (4.0d * this.eventManager.getMultiplier()));
        }
        if (!this.pendingJobs.isEmpty()) {
            drainJobs();
            return;
        }
        if (this.paused) {
            return;
        }
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            stop();
            return;
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        if (bs.isEnabled()) {
            boolean shrinking = bs.tickUpdate();
            if (shrinking) {
                if (!this.borderPaused) {
                    this.borderPaused = true;
                    double curSize = bs.getCurrentSize();
                    Component title = this.mm.deserialize("<b><gradient:#00FFFF:#0088FF>⚠ BORDER SHRINKING ⚠</gradient></b>");
                    Component subtitle = this.mm.deserialize("<gray>Size: <yellow>" + ((int) curSize) + "</yellow> | <red>Lava paused!</red></gray>");
                    Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(300L), Duration.ofSeconds(3L), Duration.ofMillis(500L)));
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.showTitle(t);
                    }
                    this.plugin.getSoundManager().playGlobal("border-shrink-start");
                }
                double curSize2 = bs.getCurrentSize();
                double shrunk = bs.getShrunkAmount();
                long elapsed = bs.getShrinkElapsedSeconds();
                String ab = "<b><gradient:#00FFFF:#0088FF>⚠ BORDER SHRINKING</gradient></b> <gray>Size: <yellow>" + ((int) curSize2) + "</yellow>" + (shrunk > 0.5d ? " <dark_gray>(-" + ((int) shrunk) + ")</dark_gray>" : "") + (elapsed > 0 ? " <dark_gray>|</dark_gray> <aqua>" + formatTime(elapsed) + "</aqua>" : "") + " <dark_gray>|</dark_gray> <red>Lava paused</red></gray>";
                for (Player p2 : Bukkit.getOnlinePlayers()) {
                    p2.sendActionBar(this.mm.deserialize(ab));
                }
                return;
            }
            if (this.borderPaused) {
                this.borderPaused = false;
                Component title2 = this.mm.deserialize("<b><gradient:#FF4400:#FF0000>BORDER STABLE</gradient></b>");
                Component subtitle2 = this.mm.deserialize("<gray>New size: <yellow>" + ((int) bs.getCurrentSize()) + "</yellow> | <red>Lava rising again!</red></gray>");
                Title t2 = Title.title(title2, subtitle2, Title.Times.times(Duration.ofMillis(300L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
                for (Player p3 : Bukkit.getOnlinePlayers()) {
                    p3.showTitle(t2);
                }
                this.plugin.getSoundManager().playGlobal("border-shrink-end");
            }
        }
        long durationTicks = this.eventManager.getDurationTicks();
        int totalLayers = arena.getHeight();
        if (totalLayers <= 0 || durationTicks <= 0) {
            stop();
            return;
        }
        double progress = Math.min(1.0d, this.eventManager.getElapsedTicks() / durationTicks);
        int targetY = Math.min(arena.getMinY() + ((int) Math.floor(progress * ((double) totalLayers))), arena.getMaxY());
        if (targetY > this.lastPlacedY) {
            this.cachedMinX = bs.clampMinX(arena.getMinX());
            this.cachedMaxX = bs.clampMaxX(arena.getMaxX());
            this.cachedMinZ = bs.clampMinZ(arena.getMinZ());
            this.cachedMaxZ = bs.clampMaxZ(arena.getMaxZ());
            if (this.cachedMinX <= this.cachedMaxX && this.cachedMinZ <= this.cachedMaxZ) {
                enqueueLavaJobs(arena.getWorld(), this.lastPlacedY + 1, targetY);
            }
            this.lastPlacedY = targetY;
            this.eventManager.setCurrentLavaY(targetY);
        }
        checkTimeWarnings();
        if (targetY >= arena.getMaxY() || this.eventManager.getElapsedTicks() >= durationTicks) {
            if (this.pendingJobs.isEmpty()) {
                stop();
                this.plugin.getMessageManager().broadcastRaw("<b><gradient:#FF4400:#FF0000>🔥 Lava has reached the top!</gradient></b> <gray>Last one standing wins!</gray>");
                return;
            }
            return;
        }
        this.eventManager.checkWinner();
    }

    private void enqueueLavaJobs(World world, int fromY, int toY) {
        if (world == null) {
            return;
        }
        for (int cx = this.cachedMinX >> TICK_INTERVAL; cx <= (this.cachedMaxX >> TICK_INTERVAL); cx++) {
            for (int cz = this.cachedMinZ >> TICK_INTERVAL; cz <= (this.cachedMaxZ >> TICK_INTERVAL); cz++) {
                this.pendingJobs.add(new ChunkJob(world, cx, cz, fromY, toY));
            }
        }
    }

    private void drainJobs() {
        for (int processed = 0; !this.pendingJobs.isEmpty() && processed < this.chunksPerTick; processed++) {
            processChunkJob(this.pendingJobs.poll());
        }
    }

    private void processChunkJob(ChunkJob job) {
        World world = job.world;
        if (world == null) {
            return;
        }
        if (!world.isChunkLoaded(job.chunkX, job.chunkZ)) {
            world.loadChunk(job.chunkX, job.chunkZ, false);
            if (!world.isChunkLoaded(job.chunkX, job.chunkZ)) {
                return;
            }
        }
        int bx0 = Math.max(job.chunkX << TICK_INTERVAL, this.cachedMinX);
        int bx1 = Math.min((job.chunkX << TICK_INTERVAL) + 15, this.cachedMaxX);
        int bz0 = Math.max(job.chunkZ << TICK_INTERVAL, this.cachedMinZ);
        int bz1 = Math.min((job.chunkZ << TICK_INTERVAL) + 15, this.cachedMaxZ);
        if (bx0 > bx1 || bz0 > bz1) {
            return;
        }
        Chunk chunk = world.getChunkAt(job.chunkX, job.chunkZ);
        for (int y = job.fromY; y <= job.toY; y++) {
            for (int x = bx0; x <= bx1; x++) {
                for (int z = bz0; z <= bz1; z++) {
                    Block block = chunk.getBlock(x & 15, y, z & 15);
                    Material type = block.getType();
                    if (type != Material.LAVA && (type == Material.AIR || type == Material.CAVE_AIR || type == Material.VOID_AIR || !type.isSolid() || SURVIVAL_BLOCKS.contains(type))) {
                        block.setType(Material.LAVA, false);
                    }
                }
            }
        }
    }

    private void checkTimeWarnings() {
        long remaining = this.eventManager.getRemainingTicks();
        long remainingSec = remaining / 20;
        if (this.eventManager.getElapsedTicks() % 20 < 4) {
            if (remainingSec == 60 || remainingSec == 30 || remainingSec == 10 || remainingSec == 5) {
                String time = this.eventManager.getRemainingTimeFormatted();
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("time-warning-title").replace("{time}", time));
                for (Player player : Bukkit.getOnlinePlayers()) {
                    Component title = this.plugin.getMessageManager().parse(this.plugin.getMessageManager().getRaw("time-warning-title"));
                    Component subtitle = this.plugin.getMessageManager().parse(this.plugin.getMessageManager().getRaw("time-warning-subtitle").replace("{time}", time));
                    player.showTitle(Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(200L), Duration.ofSeconds(2L), Duration.ofMillis(200L))));
                }
                this.plugin.getSoundManager().playGlobal("time-warning");
            }
        }
    }

    private String formatTime(long seconds) {
        if (seconds >= 3600) {
            long j = seconds / 3600;
            long j2 = (seconds % 3600) / 60;
            return j + "h " + j + "m";
        }
        if (seconds < 60) {
            return seconds + "s";
        }
        long s = seconds % 60;
        long j3 = seconds / 60;
        if (s > 0) {
            String str = " " + s + "s";
        }
        return j3 + "m" + j3;
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/event/LavaTask$ChunkJob.class */
    private static final class ChunkJob extends Record {
        private final World world;
        private final int chunkX;
        private final int chunkZ;
        private final int fromY;
        private final int toY;

        private ChunkJob(World world, int chunkX, int chunkZ, int fromY, int toY) {
            this.world = world;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.fromY = fromY;
            this.toY = toY;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, ChunkJob.class), ChunkJob.class, "world;chunkX;chunkZ;fromY;toY", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->world:Lorg/bukkit/World;", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkX:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkZ:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->fromY:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->toY:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, ChunkJob.class), ChunkJob.class, "world;chunkX;chunkZ;fromY;toY", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->world:Lorg/bukkit/World;", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkX:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkZ:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->fromY:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->toY:I").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, ChunkJob.class, Object.class), ChunkJob.class, "world;chunkX;chunkZ;fromY;toY", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->world:Lorg/bukkit/World;", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkX:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->chunkZ:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->fromY:I", "FIELD:Lcom/d4nger/lavarise/event/LavaTask$ChunkJob;->toY:I").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public World world() {
            return this.world;
        }

        public int chunkX() {
            return this.chunkX;
        }

        public int chunkZ() {
            return this.chunkZ;
        }

        public int fromY() {
            return this.fromY;
        }

        public int toY() {
            return this.toY;
        }
    }
}
