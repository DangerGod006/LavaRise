package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Testing mode: runs a full match simulation (lava, loot, scoreboard, bossbar)
 * without requiring real players. Useful for admins to verify everything works.
 */
public class TestingManager {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private boolean active = false;
    private BukkitTask tickTask;
    private BossBar testingBar;

    // Simulated values
    private int fakeLavaY = 0;
    private long fakeElapsed = 0;
    private long fakeDuration = 0;
    private double fakeMultiplier = 1.0;

    public TestingManager(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean isActive() { return active; }

    public void enable(Player requester) {
        if (active) {
            plugin.getMessageManager().sendRaw(requester,
                    "<red>Testing mode is already active! Use <yellow>/lr testing off</yellow> to stop.</red>");
            return;
        }

        // Don't allow if real event is running
        if (plugin.getEventManager().isRunning() || plugin.getEventManager().isCountingDown()) {
            plugin.getMessageManager().sendRaw(requester,
                    "<red>Cannot enable testing mode while an event is running!</red>");
            return;
        }

        active = true;

        // Init fake values from config
        var arena = plugin.getArenaManager().getArena();
        fakeLavaY = arena != null ? arena.getMinY() : 60;
        fakeElapsed = 0;
        fakeDuration = com.d4nger.lavarise.util.TimeUtil.parseToTicks(
                plugin.getConfig().getString("event.default-duration", "5m"));
        if (fakeDuration <= 0) fakeDuration = 6000;
        fakeMultiplier = 1.0;

        // Force event state to RUNNING so all systems think match is live
        plugin.getEventManager().forceTestingState(fakeLavaY, fakeElapsed, fakeDuration, fakeMultiplier);

        // Start scoreboard
        plugin.getScoreboardManager().startUpdating();

        // Start loot
        if (plugin.getLootManager() != null) plugin.getLootManager().start();

        // Testing bossbar
        testingBar = BossBar.bossBar(
                mm.deserialize("<b><gradient:#FF6600:#FFAA00>⚙ ᴛᴇꜱᴛɪɴɢ ᴍᴏᴅᴇ</gradient></b> " +
                        "<gray>| Lava Y: <yellow>" + fakeLavaY + "</yellow> | " +
                        "Time: <yellow>" + formatTime(fakeDuration / 20) + "</yellow></gray>"),
                1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(testingBar);

        // Tick every second to simulate lava rising + update bossbar
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);

        plugin.getMessageManager().sendRaw(requester,
                "<gradient:#FF6600:#FFAA00><b>⚙ Testing Mode ENABLED!</b></gradient>");
        plugin.getMessageManager().sendRaw(requester,
                "<gray>Lava rising, loot dropping, scoreboard updating — all without players.</gray>");
        plugin.getMessageManager().sendRaw(requester,
                "<gray>Use <yellow>/lr testing off</yellow> to stop.</gray>");

        Bukkit.broadcast(mm.deserialize(
                "<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> " +
                "<gray>Admin started testing mode.</gray>"));
    }

    public void disable(Player requester) {
        if (!active) {
            plugin.getMessageManager().sendRaw(requester,
                    "<red>Testing mode is not active!</red>");
            return;
        }
        shutdown();
        plugin.getMessageManager().sendRaw(requester,
                "<green><b>⚙ Testing Mode DISABLED.</b></green> <gray>Everything reset to normal.</gray>");
        Bukkit.broadcast(mm.deserialize(
                "<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> " +
                "<gray>Testing mode stopped.</gray>"));
    }

    private void tick() {
        if (!active) { shutdown(); return; }

        fakeElapsed += 20;

        // Simulate lava Y progress
        var arena = plugin.getArenaManager().getArena();
        if (arena != null && fakeDuration > 0) {
            double progress = Math.min(1.0, (double) fakeElapsed / (double) fakeDuration);
            fakeLavaY = arena.getMinY() + (int) Math.floor(progress * arena.getHeight());
            fakeLavaY = Math.min(fakeLavaY, arena.getMaxY());
        } else {
            fakeLavaY++;
        }

        // Push fake values into EventManager so scoreboard/systems read them
        plugin.getEventManager().forceTestingState(fakeLavaY, fakeElapsed, fakeDuration, fakeMultiplier);

        // Update bossbar
        if (testingBar != null) {
            float progress = fakeDuration > 0 ? Math.max(0f, 1f - (float) fakeElapsed / (float) fakeDuration) : 1f;
            testingBar.progress(Math.max(0f, Math.min(1f, progress)));
            long remaining = Math.max(0, (fakeDuration - fakeElapsed) / 20);
            testingBar.name(mm.deserialize(
                    "<b><gradient:#FF6600:#FFAA00>⚙ ᴛᴇꜱᴛɪɴɢ ᴍᴏᴅᴇ</gradient></b> " +
                    "<gray>| Lava Y: <yellow>" + fakeLavaY + "</yellow> | " +
                    "Remaining: <yellow>" + formatTime(remaining) + "</yellow></gray>"));
        }

        // Auto-stop when duration ends
        if (fakeElapsed >= fakeDuration) {
            shutdown();
            Bukkit.broadcast(mm.deserialize(
                    "<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> " +
                    "<gray>Testing cycle complete. Auto-stopped.</gray>"));
        }
    }

    private void shutdown() {
        active = false;

        if (tickTask != null) { tickTask.cancel(); tickTask = null; }

        if (testingBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(testingBar);
            testingBar = null;
        }

        // Stop loot
        if (plugin.getLootManager() != null) plugin.getLootManager().stop();

        // Stop scoreboard
        plugin.getScoreboardManager().stopUpdating();
        plugin.getScoreboardManager().removeAll();

        // Reset event state back to IDLE
        plugin.getEventManager().clearTestingState();
    }

    private String formatTime(long seconds) {
        if (seconds >= 60) return (seconds / 60) + "m " + (seconds % 60) + "s";
        return seconds + "s";
    }
}
