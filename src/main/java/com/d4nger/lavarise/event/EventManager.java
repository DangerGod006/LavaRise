package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.util.TimeUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;

public class EventManager {

    private final DGLavaRise plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private EventState state = EventState.IDLE;
    private long durationTicks;
    private double multiplier = 1.0;
    private int currentLavaY;
    private long elapsedTicks = 0;
    private LavaTask lavaTask;
    private ProximityWarningTask proximityTask;

    private BukkitTask countdownTask;
    private int countdownSeconds;
    private int totalCountdownSeconds;
    private BossBar countdownBossBar;

    // FastUp timer
    private BukkitTask fastUpTimerTask;
    private BossBar fastUpBossBar;
    private double previousMultiplier = 1.0;

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor
    // ─────────────────────────────────────────────────────────────────────────

    public EventManager(DGLavaRise plugin) {
        this.plugin = plugin;
        String defaultDuration = plugin.getConfig().getString("event.default-duration", "5m");
        this.durationTicks = TimeUtil.parseToTicks(defaultDuration);
        // NOTE: glowSwitchInterval is now managed by PlatformGlowManager — removed from here
    }

    // ─────────────────────────────────────────────────────────────────────────
    // State checks
    // ─────────────────────────────────────────────────────────────────────────

    public boolean isRunning() {
        return state == EventState.RUNNING || state == EventState.PAUSED;
    }

    public boolean isPaused() {
        return state == EventState.PAUSED;
    }

    public boolean isIdle() {
        return state == EventState.IDLE;
    }

    public boolean isCountingDown() {
        return state == EventState.COUNTDOWN;
    }

    public EventState getState() {
        return state;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Start / ForceStart
    // ─────────────────────────────────────────────────────────────────────────

    public void start() {
        Arena arena = plugin.getArenaManager().getArena();
        boolean hasMapWorld = plugin.getMapManager().hasActiveMap()
                && plugin.getBorderSelection().isEnabled();
        if (arena == null && !hasMapWorld) return;

        if (state == EventState.PAUSED) { unpause(); return; }
        if (state == EventState.COUNTDOWN || state == EventState.RUNNING) return;

        if (plugin.getConfig().getBoolean("performance.snapshot-enabled", true)
                && !plugin.getMapSnapshot().hasSnapshot()) {
            plugin.getMessageManager().broadcastRaw(
                    "<red><b>⚠ Cannot start!</b></red> <gray>No arena snapshot found. "
                            + "Run <yellow>/lr arena snapshot</yellow> first.</gray>");
            return;
        }

        startLobbyGlowEffect();
        int configCountdown = plugin.getConfig().getInt("event.countdown-seconds", 30);
        startCountdown(configCountdown);
    }

    public void forceStart() {
        Arena arena = plugin.getArenaManager().getArena();
        boolean hasMapWorld = plugin.getMapManager().hasActiveMap()
                && plugin.getBorderSelection().isEnabled();
        if (arena == null && !hasMapWorld) return;

        if (state == EventState.RUNNING) return;

        if (state == EventState.COUNTDOWN) {
            cancelCountdown();
        }

        if (plugin.getConfig().getBoolean("performance.snapshot-enabled", true)
                && !plugin.getMapSnapshot().hasSnapshot()) {
            plugin.getMessageManager().broadcastRaw(
                    "<red><b>⚠ Cannot start!</b></red> <gray>No arena snapshot found. "
                            + "Run <yellow>/lr arena snapshot</yellow> first.</gray>");
            return;
        }

        startLobbyGlowEffect();

        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        plugin.getMessageManager().broadcastRaw(
                "  <b><gradient:#FF6600:#FFD700>⚡ ᴄᴏᴜɴᴛᴅᴏᴡɴ ꜱᴋɪᴘᴘᴇᴅ! ⚡</gradient></b>");
        plugin.getMessageManager().broadcastRaw(
                "  <gradient:#FFAA00:#FFD700>🚀 ᴀᴅᴍɪɴ ꜰᴏʀᴄᴇᴅ ᴀ ꜰᴀꜱᴛ ꜱᴛᴀʀᴛ! 🚀</gradient>");
        plugin.getMessageManager().broadcastRaw(
                "  <gray>⏰ ɴᴇᴡ ᴄᴏᴜɴᴛᴅᴏᴡɴ: <b><gradient:#FF0000:#FF6600>5 ꜱᴇᴄᴏɴᴅꜱ</gradient></b></gray>");
        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

        startCountdown(5);
    }

    public void setMatchStartTime(String timeStr) {
        long ticks = TimeUtil.parseToTicks(timeStr);
        if (ticks <= 0) return;
        int seconds = (int) (ticks / 20);

        int minSeconds = plugin.getConfig().getInt("event.countdown-min-seconds", 30);
        int maxSeconds = plugin.getConfig().getInt("event.countdown-max-seconds", 300);
        seconds = Math.max(minSeconds, Math.min(maxSeconds, seconds));

        plugin.getConfig().set("event.countdown-seconds", seconds);
        plugin.saveConfig();

        plugin.getMessageManager().broadcastRaw(
                "<green>Match start countdown set to <yellow>"
                        + formatCountdown(seconds) + "</yellow>!</green>");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Countdown
    // ─────────────────────────────────────────────────────────────────────────

    private void startCountdown(int seconds) {
        seconds = Math.max(30, seconds);
        state = EventState.COUNTDOWN;
        countdownSeconds = seconds;
        totalCountdownSeconds = seconds;

        final BossBar.Color[] RAINBOW = {
                BossBar.Color.RED, BossBar.Color.YELLOW, BossBar.Color.GREEN,
                BossBar.Color.BLUE, BossBar.Color.PURPLE, BossBar.Color.WHITE
        };
        final int[] colorIdx = {0};

        countdownBossBar = BossBar.bossBar(
                buildCountdownBossBarName(countdownSeconds),
                1.0f, BossBar.Color.GREEN, BossBar.Overlay.NOTCHED_20);
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(countdownBossBar);

        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        plugin.getMessageManager().broadcastRaw(
                "  <b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ⚡</gradient></b>");
        plugin.getMessageManager().broadcastRaw(
                "  <gradient:#FFAA00:#FFD700:#FFFF00>🔥 ᴛʜᴇ ᴄᴏᴜɴᴛᴅᴏᴡɴ ʜᴀꜱ ʙᴇɢᴜɴ! 🔥</gradient>");
        plugin.getMessageManager().broadcastRaw(
                "  <gray>⏰ ꜱᴛᴀʀᴛɪɴɢ ɪɴ: <b><gradient:#FF6600:#FFD700>"
                        + formatCountdown(seconds) + "</gradient></b></gray>");
        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

        // Switch from lobby glow → countdown glow (same PlatformGlowManager, just keep running)
        stopLobbyGlowEffect();
        startCountdownGlowEffect();

        if (plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
            spawnCountdownFireworks();
        }

        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (state != EventState.COUNTDOWN) { cancelCountdown(); return; }
            if (countdownSeconds <= 0)          { cancelCountdownTask(); actualStart(); return; }

            // ── Bossbar ──
            float progress = (float) countdownSeconds / (float) totalCountdownSeconds;
            countdownBossBar.progress(Math.max(0f, Math.min(1f, progress)));
            countdownBossBar.name(buildCountdownBossBarName(countdownSeconds));

            if (countdownSeconds <= 5) {
                colorIdx[0] = (colorIdx[0] + 1) % RAINBOW.length;
                countdownBossBar.color(RAINBOW[colorIdx[0]]);
            } else if (countdownSeconds <= 10) {
                countdownBossBar.color(BossBar.Color.RED);
            } else if (countdownSeconds <= 20) {
                countdownBossBar.color(BossBar.Color.YELLOW);
            } else {
                countdownBossBar.color(BossBar.Color.GREEN);
            }

            // ── Titles ──
            boolean showTitle = countdownSeconds <= 10
                    || countdownSeconds == 15 || countdownSeconds == 20
                    || countdownSeconds == 30 || countdownSeconds == 60
                    || countdownSeconds == totalCountdownSeconds;

            if (showTitle) {
                Component title;
                Component subtitle;

                if (countdownSeconds <= 3) {
                    title = miniMessage.deserialize(
                            "<b><gradient:#FF0000:#FF6600:#FF0000>"
                                    + countdownSeconds + "</gradient></b>");
                    subtitle = miniMessage.deserialize(
                            "<gradient:#FF4400:#FF8800>⚠ ʟᴀᴠᴀ ɪꜱ ᴄᴏᴍɪɴɢ ⚠</gradient>");
                    applyRainbowGlowToPlayers();
                } else if (countdownSeconds <= 10) {
                    title = miniMessage.deserialize(
                            "<b><gradient:#FF2200:#FF6600>"
                                    + countdownSeconds + "</gradient></b>");
                    subtitle = miniMessage.deserialize(
                            "<gradient:#FF6600:#FFAA00>🔥 ɢᴇᴛ ʀᴇᴀᴅʏ ᴛᴏ ꜱᴜʀᴠɪᴠᴇ! 🔥</gradient>");
                } else {
                    title = miniMessage.deserialize(
                            "<b><gradient:#FF4400:#FF0000>"
                                    + formatCountdown(countdownSeconds) + "</gradient></b>");
                    subtitle = miniMessage.deserialize(
                            "<gradient:#FF8800:#FFAA00>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ꜱᴛᴀʀᴛɪɴɢ ꜱᴏᴏɴ... ⚡</gradient>");
                }

                Title.Times times = countdownSeconds <= 3
                        ? Title.Times.times(Duration.ZERO,
                        Duration.ofMillis(900), Duration.ofMillis(100))
                        : Title.Times.times(Duration.ZERO,
                        Duration.ofMillis(1100), Duration.ofMillis(200));
                Title t = Title.title(title, subtitle, times);
                for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
            }

            // ── Actionbar ──
            Component actionBar = miniMessage.deserialize(
                    buildCountdownActionBar(countdownSeconds));
            for (Player p : Bukkit.getOnlinePlayers()) p.sendActionBar(actionBar);

            // ── Sounds & fireworks ──
            if (countdownSeconds <= 5) {
                plugin.getSoundManager().playGlobal("countdown-5");
                if (countdownSeconds % 2 == 0
                        && plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else if (countdownSeconds == 10) {
                plugin.getSoundManager().playGlobal("countdown-10");
                if (plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else if (countdownSeconds == 30 || countdownSeconds == 60) {
                plugin.getSoundManager().playGlobal("countdown-milestone");
                if (plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else {
                plugin.getSoundManager().playGlobal("countdown-tick");
            }

            if (countdownSeconds == 15) {
                plugin.getMessageManager().broadcastRaw(
                        "<b><gradient:#FF6600:#FFD700>⚡ 15 ꜱᴇᴄᴏɴᴅꜱ ʀᴇᴍᴀɪɴɪɴɢ! ⚡</gradient></b>");
            } else if (countdownSeconds == 5) {
                plugin.getMessageManager().broadcastRaw(
                        "<b><gradient:#FF0000:#FF4400>🔥 ʟᴀꜱᴛ 5 ꜱᴇᴄᴏɴᴅꜱ! 🔥</gradient></b>");
            }

            countdownSeconds--;
        }, 0L, 20L);
    }

    private Component buildCountdownBossBarName(int seconds) {
        String bar = buildProgressBar(seconds, totalCountdownSeconds);
        String timeStr = formatCountdown(seconds);
        String gradient;
        String icon;

        if (seconds <= 5) {
            gradient = "<gradient:#FF0000:#FF4400>";
            icon = seconds % 2 == 0 ? "🔥" : "⚡";
        } else if (seconds <= 15) {
            gradient = "<gradient:#FF4400:#FFAA00>";
            icon = "⚠";
        } else {
            gradient = "<gradient:#FFAA00:#FFD700>";
            icon = "⏰";
        }

        return miniMessage.deserialize(
                gradient + "<b>" + icon + " ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ " + icon
                        + "</b></gradient> <dark_gray>◆</dark_gray> "
                        + "<white><b>" + timeStr + "</b></white> "
                        + "<dark_gray>◆</dark_gray> " + bar);
    }

    private String buildProgressBar(int current, int total) {
        int filled = total > 0 ? (int) Math.round(20.0 * current / total) : 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            sb.append(i < filled
                    ? "<green>\u25a0</green>"
                    : "<dark_gray>\u25a1</dark_gray>");
        }
        return sb.toString();
    }

    private String buildCountdownActionBar(int seconds) {
        if (seconds <= 5) {
            String pulse = seconds % 2 == 0 ? "⚡" : "🔥";
            return "<b><gradient:#FF0000:#FF4400:#FF0000>"
                    + pulse + " ʟᴀᴠᴀ ɪꜱ ᴄᴏᴍɪɴɢ ɪɴ " + seconds + "ꜱ! "
                    + pulse + "</gradient></b>";
        } else if (seconds <= 15) {
            return "<b><gradient:#FF4400:#FF8800>⏰ " + seconds + "ꜱ</gradient></b> "
                    + "<dark_gray>◆</dark_gray> "
                    + "<gradient:#FF8800:#FFAA00>🔥 ʟᴀᴠᴀ ʀɪꜱᴇ ꜱᴛᴀʀᴛɪɴɢ ꜱᴏᴏɴ 🔥</gradient>";
        } else {
            return "<gradient:#FFAA00:#FFD700><b>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ɪɴ "
                    + formatCountdown(seconds) + " ⚡</b></gradient>";
        }
    }

    private String formatCountdown(int seconds) {
        if (seconds >= 3600) {
            int h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
            return h + "h " + m + "m " + s + "s";
        } else if (seconds >= 60) {
            int m = seconds / 60, s = seconds % 60;
            return s > 0 ? m + "m " + s + "s" : m + "m";
        }
        return seconds + "s";
    }

    // unused but kept for potential future use
    @SuppressWarnings("unused")
    private String formatCountdownSmallCaps(int seconds) {
        String[] n = {"⁰","¹","²","³","⁴","⁵","⁶","⁷","⁸","⁹"};
        if (seconds >= 60) {
            return toSmallCapsNum(seconds / 60, n) + "ᵐ "
                    + toSmallCapsNum(seconds % 60, n) + "ˢ";
        }
        return toSmallCapsNum(seconds, n) + "ˢ";
    }

    private String toSmallCapsNum(int n, String[] map) {
        if (n == 0) return map[0];
        StringBuilder sb = new StringBuilder();
        while (n > 0) { sb.insert(0, map[n % 10]); n /= 10; }
        return sb.toString();
    }

    private void cancelCountdown() {
        cancelCountdownTask();
        removeCountdownBossBar();
        state = EventState.IDLE;
    }

    private void cancelCountdownTask() {
        if (countdownTask != null) { countdownTask.cancel(); countdownTask = null; }
    }

    public void cancelCountdownPublic() {
        if (state == EventState.COUNTDOWN) {
            cancelCountdown();
            broadcastMessage("countdown-cancelled");
        }
    }

    private void removeCountdownBossBar() {
        if (countdownBossBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(countdownBossBar);
            countdownBossBar = null;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Actual match start
    // ─────────────────────────────────────────────────────────────────────────

    private void actualStart() {
        Arena arena = plugin.getArenaManager().getArena();

        if (arena == null) {
            var bs = plugin.getBorderSelection();
            String mapWorld = plugin.getMapManager().getActiveMapWorldName();
            if (!bs.isEnabled() || mapWorld == null) { state = EventState.IDLE; return; }
            org.bukkit.World world = Bukkit.getWorld(mapWorld);
            if (world == null) { state = EventState.IDLE; return; }
            int minY = world.getMinHeight();
            arena = new Arena(mapWorld,
                    bs.getBorderMinX(), minY, bs.getBorderMinZ(),
                    bs.getBorderMaxX(), 150, bs.getBorderMaxZ());
            plugin.getArenaManager().setArena(arena);
        }

        removeCountdownBossBar();
        stopCountdownGlowEffect(); // PlatformGlowManager.stop() — match begins

        final Arena finalArena = arena;

        // Phase 1 — GO title
        Component goTitle = miniMessage.deserialize(
                "<b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>🔥 ʟᴀᴠᴀ ʀɪꜱᴇ 🔥</gradient></b>");
        Component goSub = miniMessage.deserialize(
                "<gradient:#FF6600:#FFAA00:#FFD700>⚡ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ʜᴀꜱ ʙᴇɢᴜɴ! ⚡</gradient>");
        Title goT = Title.title(goTitle, goSub,
                Title.Times.times(Duration.ZERO, Duration.ofSeconds(3), Duration.ofMillis(600)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(goT);
        plugin.getSoundManager().playGlobal("countdown-final");

        if (plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
            spawnStartFireworksDisplay();
        }

        // Phase 2 — actionbar pulse (1s)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Component ab = miniMessage.deserialize(
                    "<b><gradient:#FF0000:#FF6600:#FF0000>"
                            + "⚡ ʟᴀᴠᴀ ɪꜱ ʀɪꜱɪɴɢ! ɢᴇᴛ ʀᴇᴀᴅʏ! ⚡</gradient></b>");
            for (Player p : Bukkit.getOnlinePlayers()) p.sendActionBar(ab);
        }, 20L);

        // Phase 3 — speed/glow boost (2s)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                Component ab2 = miniMessage.deserialize(
                        "<b><gradient:#FF4400:#FF0000>"
                                + "☠ ꜱᴜʀᴠɪᴠᴇ ᴏʀ ᴅɪᴇ! ᴄʟɪᴍʙ ʜɪɢʜᴇʀ! ☠</gradient></b>");
                p.sendActionBar(ab2);
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.SPEED, 200, 1, false, false));
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(
                        org.bukkit.potion.PotionEffectType.GLOWING, 100, 0, false, false));
            }
        }, 40L);

        // Phase 4 — actually start (3s)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getLobbyManager().setEnabled(false);
            plugin.getLobbyManager().releaseAllPositions();

            state = EventState.RUNNING;
            currentLavaY = finalArena.getMinY();
            elapsedTicks = 0;
            multiplier = 1.0;

            plugin.getPlayerTracker().reset();
            plugin.getPlayerTracker().snapshotPlayers();
            plugin.getScoreboardManager().startUpdating();

            plugin.getMessageManager().broadcastRaw(
                    "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            plugin.getMessageManager().broadcastRaw(
                    "  <b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>"
                            + "🔥 ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ɪꜱ ɴᴏᴡ ᴀᴄᴛɪᴠᴇ! 🔥</gradient></b>");
            plugin.getMessageManager().broadcastRaw(
                    "  <gradient:#FFD700:#FFFF00>"
                            + "⚡ ɢᴏᴏᴅ ʟᴜᴄᴋ ᴀɴᴅ ᴍᴀʏ ᴛʜᴇ ʙᴇꜱᴛ ꜱᴜʀᴠɪᴠᴇ! ⚡</gradient>");
            plugin.getMessageManager().broadcastRaw(
                    "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

            plugin.getSoundManager().playGlobal("event-start");

            if (plugin.getLootManager() != null) plugin.getLootManager().start();

            lavaTask = new LavaTask(plugin, this);
            lavaTask.start();

            proximityTask = new ProximityWarningTask(plugin);
            proximityTask.start();
        }, 60L);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Stop
    // ─────────────────────────────────────────────────────────────────────────

    public void stop() {
        if (state == EventState.IDLE) return;

        if (state == EventState.COUNTDOWN) {
            cancelCountdown();
            stopLobbyGlowEffect();

            plugin.getMessageManager().broadcastRaw(
                    "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            plugin.getMessageManager().broadcastRaw(
                    "  <b><gradient:#FF4444:#FF0000>⚠ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴘᴀᴜꜱᴇᴅ! ⚠</gradient></b>");
            plugin.getMessageManager().broadcastRaw(
                    "  <gradient:#FF6600:#FF4400>🚫 ᴀᴅᴍɪɴ ꜱᴛᴏᴘᴘᴇᴅ ᴛʜᴇ ᴄᴏᴜɴᴛᴅᴏᴡɴ 🚫</gradient>");
            plugin.getMessageManager().broadcastRaw(
                    "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

            Component title = miniMessage.deserialize(
                    "<b><gradient:#FF4444:#FF0000>⚠ ᴘᴀᴜꜱᴇᴅ ⚠</gradient></b>");
            Component subtitle = miniMessage.deserialize(
                    "<gradient:#FF6600:#FF4400>ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴄᴀɴᴄᴇʟʟᴇᴅ</gradient>");
            Title t = Title.title(title, subtitle, Title.Times.times(
                    Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1)));
            for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);

            plugin.getSoundManager().playGlobal("event-stop");
            return;
        }

        state = EventState.STOPPING;
        stopLobbyGlowEffect(); // safety — ensures PlatformGlowManager is stopped

        if (lavaTask != null)     { lavaTask.stop();     lavaTask = null; }
        if (proximityTask != null) { proximityTask.stop(); proximityTask = null; }
        if (plugin.getLootManager() != null) plugin.getLootManager().stop();

        cancelFastUpTimer();
        plugin.getPlayerTracker().finalizeResults();
        announceTop3();
        plugin.getLeaderboardManager().updateFromTracker(plugin.getPlayerTracker());
        plugin.getLeaderboardManager().saveData();
        plugin.getMapSnapshot().restore(null);
        plugin.getScoreboardManager().stopUpdating();
        plugin.getScoreboardManager().removeAll();

        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        plugin.getMessageManager().broadcastRaw(
                "  <b><gradient:#FF6600:#FF0000>🏁 ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴇɴᴅᴇᴅ! 🏁</gradient></b>");
        plugin.getMessageManager().broadcastRaw(
                "  <gradient:#FFD700:#FFA500>✨ ᴛʜᴀɴᴋ ʏᴏᴜ ᴀʟʟ ᴀɴᴅ ɢɢ! ✨</gradient>");
        plugin.getMessageManager().broadcastRaw(
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

        Component title = miniMessage.deserialize(
                "<b><gradient:#FF6600:#FF0000>🏁 ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴇɴᴅᴇᴅ 🏁</gradient></b>");
        Component subtitle = miniMessage.deserialize(
                "<gradient:#FFD700:#FFA500>✨ ᴛʜᴀɴᴋ ʏᴏᴜ ᴀʟʟ! ✨</gradient>");
        Title t = Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofSeconds(1)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);

        plugin.getSoundManager().playGlobal("event-stop");
        plugin.getPlayerTracker().setMatchActive(false);

        boolean autoReset = plugin.getConfig().getBoolean("event.auto-reset", true);
        Arena arena = plugin.getArenaManager().getArena();

        if (arena != null) {
            if (autoReset) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    plugin.getArenaManager().resetArena();

                    double centerX = (arena.getMinX() + arena.getMaxX()) / 2.0;
                    double centerZ = (arena.getMinZ() + arena.getMaxZ()) / 2.0;
                    int centerY   = Math.max(arena.getMinY() + 10, currentLavaY + 15);

                    org.bukkit.World world = arena.getWorld();
                    if (world != null) {
                        Location centerLoc = new Location(world, centerX, centerY, centerZ);
                        for (Player p : Bukkit.getOnlinePlayers()) {
                            if (p.getWorld().equals(world)) p.teleport(centerLoc);
                        }
                    }
                }, 40L);
            } else {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (plugin.getPlayerTracker().isTracked(p.getUniqueId())
                            || plugin.getPlayerTracker().isSpectator(p.getUniqueId())) {
                        p.setGameMode(org.bukkit.GameMode.SPECTATOR);
                    }
                }
            }
        }

        elapsedTicks = 0;
        multiplier   = 1.0;
        state        = EventState.IDLE;
    }

    public void forceStop() {
        if (state == EventState.COUNTDOWN) cancelCountdown();
        if (lavaTask != null)     { lavaTask.stop();     lavaTask = null; }
        if (proximityTask != null) { proximityTask.stop(); proximityTask = null; }
        if (plugin.getLootManager() != null) plugin.getLootManager().stop();
        cancelFastUpTimer();
        stopLobbyGlowEffect();     // PlatformGlowManager.stop()
        stopCountdownGlowEffect(); // PlatformGlowManager.stop() (idempotent)
        plugin.getMapSnapshot().restore(null);
        plugin.getScoreboardManager().stopUpdating();
        plugin.getScoreboardManager().removeAll();
        removeCountdownBossBar();
        plugin.getPlayerTracker().setMatchActive(false);
        state = EventState.IDLE;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Pause / Unpause
    // ─────────────────────────────────────────────────────────────────────────

    public void pause() {
        if (state != EventState.RUNNING) return;
        state = EventState.PAUSED;
        if (lavaTask != null)     lavaTask.pause();
        if (proximityTask != null) proximityTask.stop();
        if (plugin.getLootManager() != null) plugin.getLootManager().pause();
        broadcastMessage("event-pause-broadcast");
        broadcastTitle("event-pause-title", "event-pause-subtitle");
        plugin.getSoundManager().playGlobal("event-pause");
    }

    public void unpause() {
        if (state != EventState.PAUSED) return;
        state = EventState.RUNNING;
        if (lavaTask != null) lavaTask.resume();
        if (proximityTask == null) proximityTask = new ProximityWarningTask(plugin);
        proximityTask.start();
        if (plugin.getLootManager() != null) plugin.getLootManager().resume();
        broadcastMessage("event-unpause-broadcast");
        broadcastTitle("event-unpause-title", "event-unpause-subtitle");
        plugin.getSoundManager().playGlobal("event-unpause");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Duration / Multiplier
    // ─────────────────────────────────────────────────────────────────────────

    public void setDuration(String timeStr) {
        long ticks = TimeUtil.parseToTicks(timeStr);
        if (ticks > 0) this.durationTicks = ticks;
    }

    public void setMultiplier(double mult) {
        cancelFastUpTimer();
        applyMultiplier(mult);
    }

    public void setMultiplierTimed(double mult, long durationTicks) {
        cancelFastUpTimer();
        applyMultiplier(mult);
        previousMultiplier = 1.0;

        String multStr = String.format("%.1f", mult);
        final long[] remaining = {durationTicks};
        final long total = durationTicks;

        fastUpBossBar = BossBar.bossBar(
                miniMessage.deserialize(
                        "<b><gradient:#FF4400:#FF0000>⚡ FAST UP " + multStr + "x</gradient></b> "
                                + "<gray>| </gray><yellow>"
                                + formatCountdown((int)(remaining[0] / 20)) + "</yellow>"),
                1.0f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(fastUpBossBar);

        fastUpTimerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            remaining[0] -= 20;

            if (remaining[0] <= 0 || state == EventState.IDLE) {
                cancelFastUpTimer();
                applyMultiplier(1.0);
                plugin.getMessageManager().broadcastRaw(
                        "<gradient:#55FF55:#00CC00><b>FastUp ended!</b></gradient> "
                                + "<gray>Lava speed back to <yellow>1x</yellow>.</gray>");
                return;
            }

            float progress = (float) remaining[0] / (float) total;
            fastUpBossBar.progress(Math.max(0f, Math.min(1f, progress)));
            fastUpBossBar.color(progress <= 0.25f ? BossBar.Color.RED
                    : progress <= 0.5f ? BossBar.Color.YELLOW : BossBar.Color.RED);
            fastUpBossBar.name(miniMessage.deserialize(
                    "<b><gradient:#FF4400:#FF0000>⚡ FAST UP " + multStr + "x</gradient></b> "
                            + "<gray>| </gray><yellow>"
                            + formatCountdown((int)(remaining[0] / 20)) + "</yellow>"));
        }, 20L, 20L);
    }

    private void applyMultiplier(double mult) {
        this.multiplier = Math.max(1.0, Math.min(10.0, mult));
        String multStr = String.format("%.1f", multiplier);

        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("speed-broadcast")
                        .replace("{multiplier}", multStr));
        Component title = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("speed-title")
                        .replace("{multiplier}", multStr));
        Component subtitle = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("speed-subtitle")
                        .replace("{multiplier}", multStr));
        Title t = Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
        plugin.getSoundManager().playGlobal("speed-up");
    }

    private void cancelFastUpTimer() {
        if (fastUpTimerTask != null) { fastUpTimerTask.cancel(); fastUpTimerTask = null; }
        if (fastUpBossBar   != null) {
            for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(fastUpBossBar);
            fastUpBossBar = null;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Getters / Setters
    // ─────────────────────────────────────────────────────────────────────────

    public double getMultiplier()                       { return multiplier; }
    public int    getCurrentLavaY()                     { return currentLavaY; }
    public void   setCurrentLavaY(int y)                { this.currentLavaY = y; }
    public long   getDurationTicks()                    { return durationTicks; }
    public long   getElapsedTicks()                     { return elapsedTicks; }
    public void   setElapsedTicks(long ticks)           { this.elapsedTicks = ticks; }
    public void   incrementElapsedTicks(long amount)    { this.elapsedTicks += amount; }

    public long getRemainingTicks() {
        return Math.max(0, durationTicks - elapsedTicks);
    }

    public String getRemainingTimeFormatted() {
        long realSeconds = (long)(getRemainingTicks() / (20.0 * multiplier));
        return TimeUtil.formatSeconds(realSeconds);
    }

    /** TestingManager — inject fake running state */
    public void forceTestingState(int lavaY, long elapsed, long duration, double mult) {
        this.state        = EventState.RUNNING;
        this.currentLavaY = lavaY;
        this.elapsedTicks = elapsed;
        this.durationTicks = duration;
        this.multiplier   = mult;
    }

    /** TestingManager — reset everything */
    public void clearTestingState() {
        this.state        = EventState.IDLE;
        this.currentLavaY = 0;
        this.elapsedTicks = 0;
        this.multiplier   = 1.0;
        this.durationTicks = TimeUtil.parseToTicks(
                plugin.getConfig().getString("event.default-duration", "5m"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Winner logic
    // ─────────────────────────────────────────────────────────────────────────

    public void checkWinner() {
        if (state != EventState.RUNNING) return;
        int alive = plugin.getPlayerTracker().getAliveOnlineCount();
        if (alive <= 1) {
            Player winner = plugin.getPlayerTracker().getLastAlive();
            if (winner != null) announceWinner(winner);
            else if (alive == 0) stop();
        }
    }

    public void declareWinner(Player winner) {
        String name = winner.getName();
        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("winner-broadcast")
                        .replace("{player}", name));
        Component title = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("winner-title"));
        Component subtitle = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("winner-subtitle")
                        .replace("{player}", name));
        Title t = Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(500), Duration.ofSeconds(5), Duration.ofSeconds(2)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
        plugin.getSoundManager().playGlobal("winner");
        if (plugin.getConfig().getBoolean("winner.fireworks", true))
            spawnWinnerFireworks(winner);
        Bukkit.getScheduler().runTaskLater(plugin, this::stop, 160L);
    }

    public void forceWinner(Player winner) {
        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("force-winner")
                        .replace("{player}", winner.getName()));
        announceWinner(winner);
    }

    public void onEventComplete() {
        if (state != EventState.RUNNING) return;
        Player winner = plugin.getPlayerTracker().getLastAlive();
        if (winner != null) {
            announceWinner(winner);
        } else {
            plugin.getMessageManager().broadcastRaw(
                    "<b><gradient:#FF0000:#FF6600>No survivors!</gradient></b> "
                            + "<gray>The lava consumed everyone!</gray>");
            plugin.getSoundManager().playGlobal("event-stop");
            Bukkit.getScheduler().runTaskLater(plugin, this::stop, 100L);
        }
    }

    private void announceWinner(Player winner) {
        if (state != EventState.RUNNING) return;
        state = EventState.STOPPING;

        if (lavaTask != null)     { lavaTask.stop();     lavaTask = null; }
        if (proximityTask != null) { proximityTask.stop(); proximityTask = null; }
        if (plugin.getLootManager() != null) plugin.getLootManager().stop();
        cancelFastUpTimer();

        String name = winner.getName();
        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("winner-broadcast")
                        .replace("{player}", name));

        Component title = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("winner-title"));
        Component subtitle = miniMessage.deserialize(
                plugin.getMessageManager().getRaw("winner-subtitle")
                        .replace("{player}", name));
        Title winTitle = Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(500), Duration.ofSeconds(5), Duration.ofSeconds(2)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(winTitle);

        plugin.getSoundManager().playGlobal("winner");
        if (plugin.getConfig().getBoolean("winner.fireworks", true))
            spawnWinnerFireworks(winner);
        
        // Make all non-winners spectators immediately
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!p.getUniqueId().equals(winner.getUniqueId())) {
                    // Not the winner - make them spectator
                    p.setGameMode(org.bukkit.GameMode.SPECTATOR);
                    plugin.getMessageManager().sendRaw(p, 
                        "<gray>You are now in spectator mode. Winner: <yellow>" + name + "</yellow></gray>");
                } else {
                    // Winner stays in survival/adventure to celebrate
                    plugin.getMessageManager().sendRaw(p, 
                        "<gradient:#FFD700:#FFA500><b>🏆 You won! Congratulations!</b></gradient>");
                }
            }
        }, 20L); // After 1 second

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getPlayerTracker().finalizeResults();
            announceTop3();
            plugin.getLeaderboardManager().updateFromTracker(plugin.getPlayerTracker());
            plugin.getLeaderboardManager().saveData();
        }, 60L);

        Bukkit.getScheduler().runTaskLater(plugin, this::stop, 160L);
    }

    private void announceTop3() {
        if (!plugin.getEconomyManager().isEnabled()) return;

        var top    = plugin.getPlayerTracker().getTop3();
        String sym = plugin.getConfig().getString("economy.money-symbol", "₹");
        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("top3-header"));

        String[] ranks = {"top3-first","top3-second","top3-third"};
        String[] details = {"top3-first-detail","top3-second-detail","top3-third-detail"};

        for (int i = 0; i < Math.min(3, top.size()); i++) {
            var e = top.get(i);
            plugin.getMessageManager().broadcastRaw(
                    plugin.getMessageManager().getRaw(ranks[i])
                            .replace("{player}", e.name())
                            .replace("{kills}",  String.valueOf(e.kills()))
                            .replace("{symbol}", sym)
                            .replace("{money}",  String.valueOf(e.money())));
            plugin.getMessageManager().broadcastRaw(
                    plugin.getMessageManager().getRaw(details[i])
                            .replace("{player}", e.name()));
        }
    }

    private void spawnWinnerFireworks(Player player) {
        int count = plugin.getConfig().getInt("winner.firework-count", 5);
        Location loc = player.getLocation();
        for (int i = 0; i < count; i++) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                Firework fw = loc.getWorld().spawn(
                        loc.clone().add(
                                (Math.random() - 0.5) * 4, 1,
                                (Math.random() - 0.5) * 4),
                        Firework.class);
                FireworkMeta meta = fw.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder()
                        .withColor(Color.YELLOW, Color.ORANGE, Color.RED)
                        .with(FireworkEffect.Type.BALL_LARGE)
                        .withFlicker().withTrail().build());
                meta.setPower(1);
                fw.setFireworkMeta(meta);
            }, i * 10L);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Broadcast helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void broadcastMessage(String key) {
        plugin.getMessageManager().broadcastPrefixed(key);
    }

    private void broadcastTitle(String titleKey, String subtitleKey) {
        String ms = String.format("%.1f", multiplier);
        Component title = miniMessage.deserialize(
                plugin.getMessageManager().getRaw(titleKey).replace("{multiplier}", ms));
        Component subtitle = miniMessage.deserialize(
                plugin.getMessageManager().getRaw(subtitleKey).replace("{multiplier}", ms));
        Title t = Title.title(title, subtitle, Title.Times.times(
                Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(t);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Platform Glow — delegates entirely to PlatformGlowManager
    // ═════════════════════════════════════════════════════════════════════════

    private void startLobbyGlowEffect() {
        if (!plugin.getConfig().getBoolean("glow.enabled", true)) return;
        plugin.getPlatformGlowManager().start();
    }

    private void stopLobbyGlowEffect() {
        plugin.getPlatformGlowManager().stop();
    }

    private void startCountdownGlowEffect() {
        if (!plugin.getConfig().getBoolean("glow.enabled", true)) return;
        // Reuse the same manager — it keeps cycling platforms during countdown too
        if (!plugin.getPlatformGlowManager().isRunning()) {
            plugin.getPlatformGlowManager().start();
        }
    }

    private void stopCountdownGlowEffect() {
        plugin.getPlatformGlowManager().stop();
    }

    // ── Public glow controls (used by commands) ───────────────────────────────

    public void setGlowEnabled(boolean enabled) {
        plugin.getPlatformGlowManager().setEnabled(enabled);
        if (!enabled) plugin.getPlatformGlowManager().stop();
    }

    public void setLobbyGlowEnabled(boolean enabled) {
        plugin.getPlatformGlowManager().setEnabled(enabled);
        if (enabled && state == EventState.IDLE) {
            plugin.getPlatformGlowManager().start();
        } else if (!enabled) {
            plugin.getPlatformGlowManager().stop();
        }
    }

    public void setGlowColor(String colorName) {
        if (colorName.equalsIgnoreCase("rainbow")) {
            plugin.getPlatformGlowManager().setColorMode("rainbow");
        } else {
            plugin.getPlatformGlowManager().setColorMode("fixed");
            plugin.getPlatformGlowManager().setFixedColor(parseGlowColor(colorName));
        }
    }

    public void setGlowSwitchSeconds(double seconds) {
        plugin.getPlatformGlowManager().setSwitchIntervalSeconds(seconds);
    }

    public boolean isGlowEnabled()        { return plugin.getPlatformGlowManager().isEnabled(); }
    public boolean isLobbyGlowEnabled()   { return plugin.getPlatformGlowManager().isEnabled(); }
    public String  getGlowColorMode()     { return plugin.getPlatformGlowManager().getColorMode(); }
    public double  getGlowSwitchSeconds() { return plugin.getPlatformGlowManager().getSwitchSeconds(); }

    private org.bukkit.Color parseGlowColor(String colorName) {
        switch (colorName.toLowerCase()) {
            case "red":                  return org.bukkit.Color.RED;
            case "orange":               return org.bukkit.Color.ORANGE;
            case "yellow":               return org.bukkit.Color.YELLOW;
            case "lime": case "green":   return org.bukkit.Color.LIME;
            case "cyan": case "aqua":    return org.bukkit.Color.AQUA;
            case "blue":                 return org.bukkit.Color.BLUE;
            case "purple":               return org.bukkit.Color.PURPLE;
            case "magenta": case "pink":
            case "fuchsia":              return org.bukkit.Color.FUCHSIA;
            case "white":                return org.bukkit.Color.WHITE;
            case "black":                return org.bukkit.Color.BLACK;
            case "gray": case "grey":    return org.bukkit.Color.GRAY;
            default:                     return org.bukkit.Color.AQUA;
        }
    }

    // ── Last-3-seconds rainbow burst (countdown only, NOT platform cycling) ──

    private void applyRainbowGlowToPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isOnline()) continue;
            player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.GLOWING, 60, 0, false, false));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                org.bukkit.Location loc = player.getLocation();
                if (loc.getWorld() == null) return;
                for (int i = 0; i < 10; i++) {
                    loc.getWorld().spawnParticle(
                            org.bukkit.Particle.DUST,
                            loc.clone().add(
                                    (Math.random() - 0.5) * 2,
                                    Math.random() * 2,
                                    (Math.random() - 0.5) * 2),
                            1, 0, 0, 0, 0,
                            new org.bukkit.Particle.DustOptions(
                                    org.bukkit.Color.fromRGB(
                                            (int)(Math.random() * 255),
                                            (int)(Math.random() * 255),
                                            (int)(Math.random() * 255)),
                                    1.0f));
                }
            }, 0L);
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Fireworks
    // ═════════════════════════════════════════════════════════════════════════

    private void spawnCountdownFireworks() {
        Arena arena = plugin.getArenaManager().getArena();
        if (arena == null) return;

        double centerX = (arena.getMinX() + arena.getMaxX()) / 2.0;
        double centerZ = (arena.getMinZ() + arena.getMaxZ()) / 2.0;
        double centerY = arena.getMaxY() - 10;

        org.bukkit.World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) return;

        Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW,
                Color.LIME, Color.BLUE, Color.PURPLE, Color.WHITE};
        FireworkEffect.Type[] types = {FireworkEffect.Type.BALL, FireworkEffect.Type.BALL_LARGE,
                FireworkEffect.Type.STAR,  FireworkEffect.Type.BURST};

        for (int i = 0; i < 3; i++) {
            double angle = (2 * Math.PI * i) / 3;
            Location loc = new Location(world,
                    centerX + 15.0 * Math.cos(angle), centerY,
                    centerZ + 15.0 * Math.sin(angle));

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Firework fw = world.spawn(loc, Firework.class);
                FireworkMeta meta = fw.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder()
                        .withColor(colors[(int)(Math.random() * colors.length)],
                                colors[(int)(Math.random() * colors.length)])
                        .with(types[(int)(Math.random() * types.length)])
                        .withFlicker().withTrail().build());
                meta.setPower(1);
                fw.setFireworkMeta(meta);
            }, i * 5L);
        }
    }

    private void spawnStartFireworksDisplay() {
        Arena arena = plugin.getArenaManager().getArena();
        if (arena == null) return;

        double centerX = (arena.getMinX() + arena.getMaxX()) / 2.0;
        double centerZ = (arena.getMinZ() + arena.getMaxZ()) / 2.0;
        double centerY = arena.getMaxY() - 5;

        org.bukkit.World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) return;

        // Circle of 4
        for (int i = 0; i < 4; i++) {
            double angle = (2 * Math.PI * i) / 4;
            spawnDelayedFirework(world,
                    centerX + 20 * Math.cos(angle), centerY,
                    centerZ + 20 * Math.sin(angle), i * 3L);
        }
        // Cross
        spawnDelayedFirework(world, centerX + 15, centerY + 5, centerZ,      12L);
        spawnDelayedFirework(world, centerX - 15, centerY + 5, centerZ,      15L);
        spawnDelayedFirework(world, centerX,      centerY + 5, centerZ + 15, 18L);
        spawnDelayedFirework(world, centerX,      centerY + 5, centerZ - 15, 21L);
    }

    private void spawnDelayedFirework(org.bukkit.World world,
                                      double x, double y, double z, long delay) {
        Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME,
                Color.AQUA, Color.BLUE, Color.PURPLE, Color.FUCHSIA, Color.WHITE};
        FireworkEffect.Type[] types = {FireworkEffect.Type.BALL_LARGE,
                FireworkEffect.Type.STAR, FireworkEffect.Type.BURST};

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Location loc = new Location(world, x, y, z);
            Firework fw = world.spawn(loc, Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .withColor(colors[(int)(Math.random() * colors.length)],
                            colors[(int)(Math.random() * colors.length)])
                    .withFade(colors[(int)(Math.random() * colors.length)])
                    .with(types[(int)(Math.random() * types.length)])
                    .withFlicker().withTrail().build());
            meta.setPower(2);
            fw.setFireworkMeta(meta);
        }, delay);
    }
}