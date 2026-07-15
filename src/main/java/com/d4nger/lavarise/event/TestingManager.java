package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.util.TimeUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/event/TestingManager.class */
public class TestingManager {
    private final DGLavaRise plugin;
    private BukkitTask tickTask;
    private BossBar testingBar;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private boolean active = false;
    private int fakeLavaY = 0;
    private long fakeElapsed = 0;
    private long fakeDuration = 0;
    private double fakeMultiplier = 1.0d;

    public TestingManager(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean isActive() {
        return this.active;
    }

    public void enable(Player requester) {
        if (this.active) {
            this.plugin.getMessageManager().sendRaw(requester, "<red>Testing mode is already active! Use <yellow>/lr testing off</yellow> to stop.</red>");
            return;
        }
        if (this.plugin.getEventManager().isRunning() || this.plugin.getEventManager().isCountingDown()) {
            this.plugin.getMessageManager().sendRaw(requester, "<red>Cannot enable testing mode while an event is running!</red>");
            return;
        }
        this.active = true;
        Arena arena = this.plugin.getArenaManager().getArena();
        this.fakeLavaY = arena != null ? arena.getMinY() : 60;
        this.fakeElapsed = 0L;
        this.fakeDuration = TimeUtil.parseToTicks(this.plugin.getConfig().getString("event.default-duration", "5m"));
        if (this.fakeDuration <= 0) {
            this.fakeDuration = 6000L;
        }
        this.fakeMultiplier = 1.0d;
        this.plugin.getEventManager().forceTestingState(this.fakeLavaY, this.fakeElapsed, this.fakeDuration, this.fakeMultiplier);
        this.plugin.getScoreboardManager().startUpdating();
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().start();
        }
        this.testingBar = BossBar.bossBar(this.mm.deserialize("<b><gradient:#FF6600:#FFAA00>⚙ ᴛᴇꜱᴛɪɴɢ ᴍᴏᴅᴇ</gradient></b> <gray>| Lava Y: <yellow>" + this.fakeLavaY + "</yellow> | Time: <yellow>" + formatTime(this.fakeDuration / 20) + "</yellow></gray>"), 1.0f, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(this.testingBar);
        }
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this.plugin, this::tick, 20L, 20L);
        this.plugin.getMessageManager().sendRaw(requester, "<gradient:#FF6600:#FFAA00><b>⚙ Testing Mode ENABLED!</b></gradient>");
        this.plugin.getMessageManager().sendRaw(requester, "<gray>Lava rising, loot dropping, scoreboard updating — all without players.</gray>");
        this.plugin.getMessageManager().sendRaw(requester, "<gray>Use <yellow>/lr testing off</yellow> to stop.</gray>");
        Bukkit.broadcast(this.mm.deserialize("<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> <gray>Admin started testing mode.</gray>"));
    }

    public void disable(Player requester) {
        if (!this.active) {
            this.plugin.getMessageManager().sendRaw(requester, "<red>Testing mode is not active!</red>");
            return;
        }
        shutdown();
        this.plugin.getMessageManager().sendRaw(requester, "<green><b>⚙ Testing Mode DISABLED.</b></green> <gray>Everything reset to normal.</gray>");
        Bukkit.broadcast(this.mm.deserialize("<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> <gray>Testing mode stopped.</gray>"));
    }

    private void tick() {
        if (!this.active) {
            shutdown();
            return;
        }
        this.fakeElapsed += 20;
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena != null && this.fakeDuration > 0) {
            double progress = Math.min(1.0d, this.fakeElapsed / this.fakeDuration);
            this.fakeLavaY = arena.getMinY() + ((int) Math.floor(progress * ((double) arena.getHeight())));
            this.fakeLavaY = Math.min(this.fakeLavaY, arena.getMaxY());
        } else {
            this.fakeLavaY++;
        }
        this.plugin.getEventManager().forceTestingState(this.fakeLavaY, this.fakeElapsed, this.fakeDuration, this.fakeMultiplier);
        if (this.testingBar != null) {
            float progress2 = this.fakeDuration > 0 ? Math.max(0.0f, 1.0f - (this.fakeElapsed / this.fakeDuration)) : 1.0f;
            this.testingBar.progress(Math.max(0.0f, Math.min(1.0f, progress2)));
            long remaining = Math.max(0L, (this.fakeDuration - this.fakeElapsed) / 20);
            this.testingBar.name(this.mm.deserialize("<b><gradient:#FF6600:#FFAA00>⚙ ᴛᴇꜱᴛɪɴɢ ᴍᴏᴅᴇ</gradient></b> <gray>| Lava Y: <yellow>" + this.fakeLavaY + "</yellow> | Remaining: <yellow>" + formatTime(remaining) + "</yellow></gray>"));
        }
        if (this.fakeElapsed >= this.fakeDuration) {
            shutdown();
            Bukkit.broadcast(this.mm.deserialize("<dark_gray>[</dark_gray><gradient:#FF6600:#FFAA00>Testing</gradient><dark_gray>]</dark_gray> <gray>Testing cycle complete. Auto-stopped.</gray>"));
        }
    }

    private void shutdown() {
        this.active = false;
        if (this.tickTask != null) {
            this.tickTask.cancel();
            this.tickTask = null;
        }
        if (this.testingBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(this.testingBar);
            }
            this.testingBar = null;
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().stop();
        }
        this.plugin.getScoreboardManager().stopUpdating();
        this.plugin.getScoreboardManager().removeAll();
        this.plugin.getEventManager().clearTestingState();
    }

    private String formatTime(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }
        long j = seconds / 60;
        long j2 = seconds % 60;
        return j + "m " + j + "s";
    }
}
