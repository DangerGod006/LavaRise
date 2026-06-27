package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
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

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;

public class LavaTask {

    private final DGLavaRise plugin;
    private final EventManager eventManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private static final int TICK_INTERVAL = 4;

    private BukkitTask task;
    private boolean paused = false;
    private boolean borderPaused = false;

    private int lastPlacedY;

    private final Deque<ChunkJob> pendingJobs = new ArrayDeque<>();
    private int chunksPerTick = 4;
    private int cachedMinX, cachedMaxX, cachedMinZ, cachedMaxZ;

    public LavaTask(DGLavaRise plugin, EventManager eventManager) {
        this.plugin = plugin;
        this.eventManager = eventManager;
    }

    public void start() {
        Arena arena = plugin.getArenaManager().getArena();
        if (arena == null) return;
        lastPlacedY = arena.getMinY() - 1;
        eventManager.setCurrentLavaY(arena.getMinY());
        pendingJobs.clear();
        chunksPerTick = plugin.getConfig().getInt("performance.chunks-per-tick", 4);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 0L, TICK_INTERVAL);
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
        pendingJobs.clear();
    }

    public void pause() { paused = true; }
    public void resume() { paused = false; }

    private void tick() {
        if (!paused && !borderPaused) {
            // Multiply elapsed by multiplier so lava rises faster with fastup
            eventManager.incrementElapsedTicks((long)(TICK_INTERVAL * eventManager.getMultiplier()));
        }

        if (!pendingJobs.isEmpty()) {
            drainJobs();
            return;
        }

        if (paused) return;

        Arena arena = plugin.getArenaManager().getArena();
        if (arena == null) { stop(); return; }

        // ─── Border live update ────────────────────────────────────
        var bs = plugin.getBorderSelection();
        if (bs.isEnabled()) {
            boolean shrinking = bs.tickUpdate();
            if (shrinking) {
                if (!borderPaused) {
                    borderPaused = true;
                    double curSize = bs.getCurrentSize();
                    Component title = mm.deserialize("<b><gradient:#00FFFF:#0088FF>\u26a0 BORDER SHRINKING \u26a0</gradient></b>");
                    Component subtitle = mm.deserialize("<gray>Size: <yellow>" + (int) curSize
                            + "</yellow> | <red>Lava paused!</red></gray>");
                    Title t = Title.title(title, subtitle, Title.Times.times(
                            Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(500)));
                    for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
                    plugin.getSoundManager().playGlobal("border-shrink-start");
                }
                // Actionbar every tick
                double curSize = bs.getCurrentSize();
                double shrunk = bs.getShrunkAmount();
                long elapsed = bs.getShrinkElapsedSeconds();
                String ab = "<b><gradient:#00FFFF:#0088FF>\u26a0 BORDER SHRINKING</gradient></b>"
                        + " <gray>Size: <yellow>" + (int) curSize + "</yellow>"
                        + (shrunk > 0.5 ? " <dark_gray>(-" + (int) shrunk + ")</dark_gray>" : "")
                        + (elapsed > 0 ? " <dark_gray>|</dark_gray> <aqua>" + formatTime(elapsed) + "</aqua>" : "")
                        + " <dark_gray>|</dark_gray> <red>Lava paused</red></gray>";
                for (Player p : Bukkit.getOnlinePlayers()) p.sendActionBar(mm.deserialize(ab));
                return;
            } else if (borderPaused) {
                borderPaused = false;
                Component title = mm.deserialize("<b><gradient:#FF4400:#FF0000>BORDER STABLE</gradient></b>");
                Component subtitle = mm.deserialize("<gray>New size: <yellow>" + (int) bs.getCurrentSize()
                        + "</yellow> | <red>Lava rising again!</red></gray>");
                Title t = Title.title(title, subtitle, Title.Times.times(
                        Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500)));
                for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
                plugin.getSoundManager().playGlobal("border-shrink-end");
            }
        }

        long durationTicks = eventManager.getDurationTicks();
        int totalLayers = arena.getHeight();
        if (totalLayers <= 0 || durationTicks <= 0) { stop(); return; }

        // targetY is purely based on time progress - multiplier already affects elapsedTicks
        double progress = Math.min(1.0, (double) eventManager.getElapsedTicks() / (double) durationTicks);
        int targetY = arena.getMinY() + (int) Math.floor(progress * totalLayers);
        targetY = Math.min(targetY, arena.getMaxY());

        if (targetY > lastPlacedY) {
            cachedMinX = bs.clampMinX(arena.getMinX());
            cachedMaxX = bs.clampMaxX(arena.getMaxX());
            cachedMinZ = bs.clampMinZ(arena.getMinZ());
            cachedMaxZ = bs.clampMaxZ(arena.getMaxZ());

            if (cachedMinX <= cachedMaxX && cachedMinZ <= cachedMaxZ) {
                enqueueLavaJobs(arena.getWorld(), lastPlacedY + 1, targetY);
            }
            lastPlacedY = targetY;
            eventManager.setCurrentLavaY(targetY);
        }

        checkTimeWarnings();

        if (targetY >= arena.getMaxY() || eventManager.getElapsedTicks() >= durationTicks) {
            if (pendingJobs.isEmpty()) {
                // Timer over: stop lava but DO NOT end match — wait for last player standing
                stop();
                // Just notify players lava has reached the top
                plugin.getMessageManager().broadcastRaw(
                        "<b><gradient:#FF4400:#FF0000>🔥 Lava has reached the top!</gradient></b> " +
                        "<gray>Last one standing wins!</gray>");
            }
            return;
        }

        eventManager.checkWinner();
    }

    private void enqueueLavaJobs(World world, int fromY, int toY) {
        if (world == null) return;
        for (int cx = cachedMinX >> 4; cx <= cachedMaxX >> 4; cx++)
            for (int cz = cachedMinZ >> 4; cz <= cachedMaxZ >> 4; cz++)
                pendingJobs.add(new ChunkJob(world, cx, cz, fromY, toY));
    }

    private void drainJobs() {
        int processed = 0;
        while (!pendingJobs.isEmpty() && processed < chunksPerTick) {
            processChunkJob(pendingJobs.poll());
            processed++;
        }
    }

    // Blocks that players use to survive in lava — replace with lava
    private static final java.util.Set<Material> SURVIVAL_BLOCKS = java.util.Set.of(
            Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.NETHERITE_BLOCK,
            Material.ANCIENT_DEBRIS, Material.BARRIER,
            Material.OAK_DOOR, Material.SPRUCE_DOOR, Material.BIRCH_DOOR,
            Material.JUNGLE_DOOR, Material.ACACIA_DOOR, Material.DARK_OAK_DOOR,
            Material.MANGROVE_DOOR, Material.CHERRY_DOOR, Material.BAMBOO_DOOR,
            Material.IRON_DOOR, Material.COPPER_DOOR,
            Material.OAK_TRAPDOOR, Material.SPRUCE_TRAPDOOR, Material.BIRCH_TRAPDOOR,
            Material.JUNGLE_TRAPDOOR, Material.ACACIA_TRAPDOOR, Material.DARK_OAK_TRAPDOOR,
            Material.MANGROVE_TRAPDOOR, Material.CHERRY_TRAPDOOR, Material.BAMBOO_TRAPDOOR,
            Material.IRON_TRAPDOOR, Material.COPPER_TRAPDOOR,
            Material.SCAFFOLDING, Material.LADDER,
            Material.OAK_SLAB, Material.SPRUCE_SLAB, Material.BIRCH_SLAB,
            Material.JUNGLE_SLAB, Material.ACACIA_SLAB, Material.DARK_OAK_SLAB,
            Material.STONE_SLAB, Material.COBBLESTONE_SLAB, Material.BRICK_SLAB,
            Material.STONE_BRICK_SLAB, Material.NETHER_BRICK_SLAB, Material.QUARTZ_SLAB,
            Material.COBWEB, Material.STRING
    );

    private void processChunkJob(ChunkJob job) {
        World world = job.world;
        if (world == null) return;
        if (!world.isChunkLoaded(job.chunkX, job.chunkZ)) {
            world.loadChunk(job.chunkX, job.chunkZ, false);
            if (!world.isChunkLoaded(job.chunkX, job.chunkZ)) return;
        }
        int bx0 = Math.max(job.chunkX << 4, cachedMinX), bx1 = Math.min((job.chunkX << 4) + 15, cachedMaxX);
        int bz0 = Math.max(job.chunkZ << 4, cachedMinZ), bz1 = Math.min((job.chunkZ << 4) + 15, cachedMaxZ);
        if (bx0 > bx1 || bz0 > bz1) return;
        Chunk chunk = world.getChunkAt(job.chunkX, job.chunkZ);
        for (int y = job.fromY; y <= job.toY; y++)
            for (int x = bx0; x <= bx1; x++)
                for (int z = bz0; z <= bz1; z++) {
                    Block block = chunk.getBlock(x & 15, y, z & 15);
                    Material type = block.getType();
                    // Replace with lava: air/non-solid AND survival exploit blocks
                    if (type != Material.LAVA) {
                        if (type == Material.AIR || type == Material.CAVE_AIR
                                || type == Material.VOID_AIR
                                || !type.isSolid()
                                || SURVIVAL_BLOCKS.contains(type)) {
                            block.setType(Material.LAVA, false);
                        }
                    }
                }
    }

    private void checkTimeWarnings() {
        long remaining = eventManager.getRemainingTicks();
        long remainingSec = remaining / 20;
        if ((eventManager.getElapsedTicks() % 20) < TICK_INTERVAL) {
            if (remainingSec == 60 || remainingSec == 30 || remainingSec == 10 || remainingSec == 5) {
                String time = eventManager.getRemainingTimeFormatted();
                plugin.getMessageManager().broadcastRaw(
                        plugin.getMessageManager().getRaw("time-warning-title").replace("{time}", time));
                for (var player : Bukkit.getOnlinePlayers()) {
                    var title = plugin.getMessageManager().parse(plugin.getMessageManager().getRaw("time-warning-title"));
                    var subtitle = plugin.getMessageManager().parse(
                            plugin.getMessageManager().getRaw("time-warning-subtitle").replace("{time}", time));
                    player.showTitle(Title.title(title, subtitle, Title.Times.times(
                            Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(200))));
                }
                plugin.getSoundManager().playGlobal("time-warning");
            }
        }
    }

    private String formatTime(long seconds) {
        if (seconds >= 3600) return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m";
        if (seconds >= 60) { long s = seconds % 60; return (seconds / 60) + "m" + (s > 0 ? " " + s + "s" : ""); }
        return seconds + "s";
    }

    private record ChunkJob(World world, int chunkX, int chunkZ, int fromY, int toY) {}
}
