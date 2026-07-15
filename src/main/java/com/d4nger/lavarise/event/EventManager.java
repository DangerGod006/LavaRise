package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.player.PlayerTracker;
import com.d4nger.lavarise.util.TimeUtil;
import java.time.Duration;
import java.util.List;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/event/EventManager.class */
public class EventManager {
    private final DGLavaRise plugin;
    private long durationTicks;
    private int currentLavaY;
    private LavaTask lavaTask;
    private ProximityWarningTask proximityTask;
    private BukkitTask countdownTask;
    private int countdownSeconds;
    private int totalCountdownSeconds;
    private BossBar countdownBossBar;
    private BukkitTask fastUpTimerTask;
    private BossBar fastUpBossBar;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private EventState state = EventState.IDLE;
    private double multiplier = 1.0d;
    private long elapsedTicks = 0;
    private double previousMultiplier = 1.0d;

    public EventManager(DGLavaRise plugin) {
        this.plugin = plugin;
        String defaultDuration = plugin.getConfig().getString("event.default-duration", "5m");
        this.durationTicks = TimeUtil.parseToTicks(defaultDuration);
    }

    public boolean isRunning() {
        return this.state == EventState.RUNNING || this.state == EventState.PAUSED;
    }

    public boolean isPaused() {
        return this.state == EventState.PAUSED;
    }

    public boolean isIdle() {
        return this.state == EventState.IDLE;
    }

    public boolean isCountingDown() {
        return this.state == EventState.COUNTDOWN;
    }

    public EventState getState() {
        return this.state;
    }

    public void start() {
        Arena arena = this.plugin.getArenaManager().getArena();
        boolean hasMapWorld = this.plugin.getMapManager().hasActiveMap() && this.plugin.getBorderSelection().isEnabled();
        if (arena != null || hasMapWorld) {
            if (this.state == EventState.PAUSED) {
                unpause();
                return;
            }
            if (this.state == EventState.COUNTDOWN || this.state == EventState.RUNNING) {
                return;
            }
            if (this.plugin.getConfig().getBoolean("performance.snapshot-enabled", true) && !this.plugin.getMapSnapshot().hasSnapshot()) {
                this.plugin.getMessageManager().broadcastRaw("<red><b>⚠ Cannot start!</b></red> <gray>No arena snapshot found. Run <yellow>/lr arena snapshot</yellow> first.</gray>");
                return;
            }
            startLobbyGlowEffect();
            int configCountdown = this.plugin.getConfig().getInt("event.countdown-seconds", 30);
            startCountdown(configCountdown);
        }
    }

    public void forceStart() {
        Arena arena = this.plugin.getArenaManager().getArena();
        boolean hasMapWorld = this.plugin.getMapManager().hasActiveMap() && this.plugin.getBorderSelection().isEnabled();
        if ((arena != null || hasMapWorld) && this.state != EventState.RUNNING) {
            if (this.state == EventState.COUNTDOWN) {
                cancelCountdown();
            }
            if (this.plugin.getConfig().getBoolean("performance.snapshot-enabled", true) && !this.plugin.getMapSnapshot().hasSnapshot()) {
                this.plugin.getMessageManager().broadcastRaw("<red><b>⚠ Cannot start!</b></red> <gray>No arena snapshot found. Run <yellow>/lr arena snapshot</yellow> first.</gray>");
                return;
            }
            startLobbyGlowEffect();
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            this.plugin.getMessageManager().broadcastRaw("  <b><gradient:#FF6600:#FFD700>⚡ ᴄᴏᴜɴᴛᴅᴏᴡɴ ꜱᴋɪᴘᴘᴇᴅ! ⚡</gradient></b>");
            this.plugin.getMessageManager().broadcastRaw("  <gradient:#FFAA00:#FFD700>🚀 ᴀᴅᴍɪɴ ꜰᴏʀᴄᴇᴅ ᴀ ꜰᴀꜱᴛ ꜱᴛᴀʀᴛ! 🚀</gradient>");
            this.plugin.getMessageManager().broadcastRaw("  <gray>⏰ ɴᴇᴡ ᴄᴏᴜɴᴛᴅᴏᴡɴ: <b><gradient:#FF0000:#FF6600>5 ꜱᴇᴄᴏɴᴅꜱ</gradient></b></gray>");
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            startCountdown(5);
        }
    }

    public void setMatchStartTime(String timeStr) {
        long ticks = TimeUtil.parseToTicks(timeStr);
        if (ticks <= 0) {
            return;
        }
        int seconds = (int) (ticks / 20);
        int minSeconds = this.plugin.getConfig().getInt("event.countdown-min-seconds", 30);
        int maxSeconds = this.plugin.getConfig().getInt("event.countdown-max-seconds", 300);
        int seconds2 = Math.max(minSeconds, Math.min(maxSeconds, seconds));
        this.plugin.getConfig().set("event.countdown-seconds", Integer.valueOf(seconds2));
        this.plugin.saveConfig();
        this.plugin.getMessageManager().broadcastRaw("<green>Match start countdown set to <yellow>" + formatCountdown(seconds2) + "</yellow>!</green>");
    }

    private void startCountdown(int seconds) {
        int seconds2 = Math.max(30, seconds);
        this.state = EventState.COUNTDOWN;
        this.countdownSeconds = seconds2;
        this.totalCountdownSeconds = seconds2;
        BossBar.Color[] RAINBOW = {BossBar.Color.RED, BossBar.Color.YELLOW, BossBar.Color.GREEN, BossBar.Color.BLUE, BossBar.Color.PURPLE, BossBar.Color.WHITE};
        int[] colorIdx = {0};
        this.countdownBossBar = BossBar.bossBar(buildCountdownBossBarName(this.countdownSeconds), 1.0f, BossBar.Color.GREEN, BossBar.Overlay.NOTCHED_20);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(this.countdownBossBar);
        }
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        this.plugin.getMessageManager().broadcastRaw("  <b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ⚡</gradient></b>");
        this.plugin.getMessageManager().broadcastRaw("  <gradient:#FFAA00:#FFD700:#FFFF00>🔥 ᴛʜᴇ ᴄᴏᴜɴᴛᴅᴏᴡɴ ʜᴀꜱ ʙᴇɢᴜɴ! 🔥</gradient>");
        this.plugin.getMessageManager().broadcastRaw("  <gray>⏰ ꜱᴛᴀʀᴛɪɴɢ ɪɴ: <b><gradient:#FF6600:#FFD700>" + formatCountdown(seconds2) + "</gradient></b></gray>");
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        stopLobbyGlowEffect();
        startCountdownGlowEffect();
        if (this.plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
            spawnCountdownFireworks();
        }
        this.countdownTask = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
            Component title;
            Component subtitle;
            Title.Times times;
            if (this.state != EventState.COUNTDOWN) {
                cancelCountdown();
                return;
            }
            if (this.countdownSeconds <= 0) {
                cancelCountdownTask();
                actualStart();
                return;
            }
            float progress = this.countdownSeconds / this.totalCountdownSeconds;
            this.countdownBossBar.progress(Math.max(0.0f, Math.min(1.0f, progress)));
            this.countdownBossBar.name(buildCountdownBossBarName(this.countdownSeconds));
            if (this.countdownSeconds <= 5) {
                colorIdx[0] = (colorIdx[0] + 1) % RAINBOW.length;
                this.countdownBossBar.color(RAINBOW[colorIdx[0]]);
            } else if (this.countdownSeconds <= 10) {
                this.countdownBossBar.color(BossBar.Color.RED);
            } else if (this.countdownSeconds <= 20) {
                this.countdownBossBar.color(BossBar.Color.YELLOW);
            } else {
                this.countdownBossBar.color(BossBar.Color.GREEN);
            }
            boolean showTitle = this.countdownSeconds <= 10 || this.countdownSeconds == 15 || this.countdownSeconds == 20 || this.countdownSeconds == 30 || this.countdownSeconds == 60 || this.countdownSeconds == this.totalCountdownSeconds;
            if (showTitle) {
                if (this.countdownSeconds <= 3) {
                    title = this.miniMessage.deserialize("<b><gradient:#FF0000:#FF6600:#FF0000>" + this.countdownSeconds + "</gradient></b>");
                    subtitle = this.miniMessage.deserialize("<gradient:#FF4400:#FF8800>⚠ ʟᴀᴠᴀ ɪꜱ ᴄᴏᴍɪɴɢ ⚠</gradient>");
                    applyRainbowGlowToPlayers();
                } else if (this.countdownSeconds <= 10) {
                    title = this.miniMessage.deserialize("<b><gradient:#FF2200:#FF6600>" + this.countdownSeconds + "</gradient></b>");
                    subtitle = this.miniMessage.deserialize("<gradient:#FF6600:#FFAA00>🔥 ɢᴇᴛ ʀᴇᴀᴅʏ ᴛᴏ ꜱᴜʀᴠɪᴠᴇ! 🔥</gradient>");
                } else {
                    title = this.miniMessage.deserialize("<b><gradient:#FF4400:#FF0000>" + formatCountdown(this.countdownSeconds) + "</gradient></b>");
                    subtitle = this.miniMessage.deserialize("<gradient:#FF8800:#FFAA00>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ꜱᴛᴀʀᴛɪɴɢ ꜱᴏᴏɴ... ⚡</gradient>");
                }
                if (this.countdownSeconds <= 3) {
                    times = Title.Times.times(Duration.ZERO, Duration.ofMillis(900L), Duration.ofMillis(100L));
                } else {
                    times = Title.Times.times(Duration.ZERO, Duration.ofMillis(1100L), Duration.ofMillis(200L));
                }
                Title.Times times2 = times;
                Title t = Title.title(title, subtitle, times2);
                for (Player p2 : Bukkit.getOnlinePlayers()) {
                    p2.showTitle(t);
                }
            }
            Component actionBar = this.miniMessage.deserialize(buildCountdownActionBar(this.countdownSeconds));
            for (Player p3 : Bukkit.getOnlinePlayers()) {
                p3.sendActionBar(actionBar);
            }
            if (this.countdownSeconds <= 5) {
                this.plugin.getSoundManager().playGlobal("countdown-5");
                if (this.countdownSeconds % 2 == 0 && this.plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else if (this.countdownSeconds == 10) {
                this.plugin.getSoundManager().playGlobal("countdown-10");
                if (this.plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else if (this.countdownSeconds == 30 || this.countdownSeconds == 60) {
                this.plugin.getSoundManager().playGlobal("countdown-milestone");
                if (this.plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
                    spawnCountdownFireworks();
                }
            } else {
                this.plugin.getSoundManager().playGlobal("countdown-tick");
            }
            if (this.countdownSeconds == 15) {
                this.plugin.getMessageManager().broadcastRaw("<b><gradient:#FF6600:#FFD700>⚡ 15 ꜱᴇᴄᴏɴᴅꜱ ʀᴇᴍᴀɪɴɪɴɢ! ⚡</gradient></b>");
            } else if (this.countdownSeconds == 5) {
                this.plugin.getMessageManager().broadcastRaw("<b><gradient:#FF0000:#FF4400>🔥 ʟᴀꜱᴛ 5 ꜱᴇᴄᴏɴᴅꜱ! 🔥</gradient></b>");
            }
            this.countdownSeconds--;
        }, 0L, 20L);
    }

    private Component buildCountdownBossBarName(int seconds) {
        String gradient;
        String icon;
        String bar = buildProgressBar(seconds, this.totalCountdownSeconds);
        String timeStr = formatCountdown(seconds);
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
        return this.miniMessage.deserialize(gradient + "<b>" + icon + " ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ " + icon + "</b></gradient> <dark_gray>◆</dark_gray> <white><b>" + timeStr + "</b></white> <dark_gray>◆</dark_gray> " + bar);
    }

    private String buildProgressBar(int current, int total) {
        String str;
        int filled = total > 0 ? (int) Math.round((20.0d * ((double) current)) / ((double) total)) : 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            if (i < filled) {
                str = "<green>■</green>";
            } else {
                str = "<dark_gray>□</dark_gray>";
            }
            sb.append(str);
        }
        return sb.toString();
    }

    private String buildCountdownActionBar(int seconds) {
        if (seconds <= 5) {
            String pulse = seconds % 2 == 0 ? "⚡" : "🔥";
            return "<b><gradient:#FF0000:#FF4400:#FF0000>" + pulse + " ʟᴀᴠᴀ ɪꜱ ᴄᴏᴍɪɴɢ ɪɴ " + seconds + "ꜱ! " + pulse + "</gradient></b>";
        }
        if (seconds <= 15) {
            return "<b><gradient:#FF4400:#FF8800>⏰ " + seconds + "ꜱ</gradient></b> <dark_gray>◆</dark_gray> <gradient:#FF8800:#FFAA00>🔥 ʟᴀᴠᴀ ʀɪꜱᴇ ꜱᴛᴀʀᴛɪɴɢ ꜱᴏᴏɴ 🔥</gradient>";
        }
        return "<gradient:#FFAA00:#FFD700><b>⚡ ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ɪɴ " + formatCountdown(seconds) + " ⚡</b></gradient>";
    }

    private String formatCountdown(int seconds) {
        if (seconds >= 3600) {
            int h = seconds / 3600;
            return h + "h " + ((seconds % 3600) / 60) + "m " + (seconds % 60) + "s";
        }
        if (seconds >= 60) {
            int m = seconds / 60;
            int s = seconds % 60;
            return s > 0 ? m + "m " + s + "s" : m + "m";
        }
        return seconds + "s";
    }

    private String formatCountdownSmallCaps(int seconds) {
        String[] n = {"⁰", "¹", "²", "³", "⁴", "⁵", "⁶", "⁷", "⁸", "⁹"};
        if (seconds >= 60) {
            return toSmallCapsNum(seconds / 60, n) + "ᵐ " + toSmallCapsNum(seconds % 60, n) + "ˢ";
        }
        return toSmallCapsNum(seconds, n) + "ˢ";
    }

    private String toSmallCapsNum(int n, String[] map) {
        if (n == 0) {
            return map[0];
        }
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            sb.insert(0, map[n % 10]);
            n /= 10;
        }
        return sb.toString();
    }

    private void cancelCountdown() {
        cancelCountdownTask();
        removeCountdownBossBar();
        this.state = EventState.IDLE;
    }

    private void cancelCountdownTask() {
        if (this.countdownTask != null) {
            this.countdownTask.cancel();
            this.countdownTask = null;
        }
    }

    public void cancelCountdownPublic() {
        if (this.state == EventState.COUNTDOWN) {
            cancelCountdown();
            broadcastMessage("countdown-cancelled");
        }
    }

    private void removeCountdownBossBar() {
        if (this.countdownBossBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(this.countdownBossBar);
            }
            this.countdownBossBar = null;
        }
    }

    private void actualStart() {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            BorderSelection bs = this.plugin.getBorderSelection();
            String mapWorld = this.plugin.getMapManager().getActiveMapWorldName();
            if (!bs.isEnabled() || mapWorld == null) {
                this.state = EventState.IDLE;
                return;
            }
            World world = Bukkit.getWorld(mapWorld);
            if (world == null) {
                this.state = EventState.IDLE;
                return;
            } else {
                int minY = world.getMinHeight();
                arena = new Arena(mapWorld, bs.getBorderMinX(), minY, bs.getBorderMinZ(), bs.getBorderMaxX(), 150, bs.getBorderMaxZ());
                this.plugin.getArenaManager().setArena(arena);
            }
        }
        removeCountdownBossBar();
        stopCountdownGlowEffect();
        Arena finalArena = arena;
        Component goTitle = this.miniMessage.deserialize("<b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>🔥 ʟᴀᴠᴀ ʀɪꜱᴇ 🔥</gradient></b>");
        Component goSub = this.miniMessage.deserialize("<gradient:#FF6600:#FFAA00:#FFD700>⚡ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ʜᴀꜱ ʙᴇɢᴜɴ! ⚡</gradient>");
        Title goT = Title.title(goTitle, goSub, Title.Times.times(Duration.ZERO, Duration.ofSeconds(3L), Duration.ofMillis(600L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(goT);
        }
        this.plugin.getSoundManager().playGlobal("countdown-final");
        if (this.plugin.getConfig().getBoolean("event.fireworks-enabled", true)) {
            spawnStartFireworksDisplay();
        }
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            Component ab = this.miniMessage.deserialize("<b><gradient:#FF0000:#FF6600:#FF0000>⚡ ʟᴀᴠᴀ ɪꜱ ʀɪꜱɪɴɢ! ɢᴇᴛ ʀᴇᴀᴅʏ! ⚡</gradient></b>");
            for (Player p2 : Bukkit.getOnlinePlayers()) {
                p2.sendActionBar(ab);
            }
        }, 20L);
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            for (Player p2 : Bukkit.getOnlinePlayers()) {
                Component ab2 = this.miniMessage.deserialize("<b><gradient:#FF4400:#FF0000>☠ ꜱᴜʀᴠɪᴠᴇ ᴏʀ ᴅɪᴇ! ᴄʟɪᴍʙ ʜɪɢʜᴇʀ! ☠</gradient></b>");
                p2.sendActionBar(ab2);
                p2.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1, false, false));
                p2.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0, false, false));
            }
        }, 40L);
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            this.plugin.getLobbyManager().setEnabled(false);
            this.plugin.getLobbyManager().releaseAllPositions();
            this.state = EventState.RUNNING;
            this.currentLavaY = finalArena.getMinY();
            this.elapsedTicks = 0L;
            this.multiplier = 1.0d;
            this.plugin.getPlayerTracker().reset();
            this.plugin.getPlayerTracker().snapshotPlayers();
            this.plugin.getScoreboardManager().startUpdating();
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            this.plugin.getMessageManager().broadcastRaw("  <b><gradient:#FF0000:#FF4400:#FF8800:#FFD700>🔥 ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ɪꜱ ɴᴏᴡ ᴀᴄᴛɪᴠᴇ! 🔥</gradient></b>");
            this.plugin.getMessageManager().broadcastRaw("  <gradient:#FFD700:#FFFF00>⚡ ɢᴏᴏᴅ ʟᴜᴄᴋ ᴀɴᴅ ᴍᴀʏ ᴛʜᴇ ʙᴇꜱᴛ ꜱᴜʀᴠɪᴠᴇ! ⚡</gradient>");
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            this.plugin.getSoundManager().playGlobal("event-start");
            if (this.plugin.getLootManager() != null) {
                this.plugin.getLootManager().start();
            }
            this.lavaTask = new LavaTask(this.plugin, this);
            this.lavaTask.start();
            this.proximityTask = new ProximityWarningTask(this.plugin);
            this.proximityTask.start();
        }, 60L);
    }

    public void stop() {
        if (this.state == EventState.IDLE) {
            return;
        }
        if (this.state == EventState.COUNTDOWN) {
            cancelCountdown();
            stopLobbyGlowEffect();
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            this.plugin.getMessageManager().broadcastRaw("  <b><gradient:#FF4444:#FF0000>⚠ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴘᴀᴜꜱᴇᴅ! ⚠</gradient></b>");
            this.plugin.getMessageManager().broadcastRaw("  <gradient:#FF6600:#FF4400>🚫 ᴀᴅᴍɪɴ ꜱᴛᴏᴘᴘᴇᴅ ᴛʜᴇ ᴄᴏᴜɴᴛᴅᴏᴡɴ 🚫</gradient>");
            this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
            Component title = this.miniMessage.deserialize("<b><gradient:#FF4444:#FF0000>⚠ ᴘᴀᴜꜱᴇᴅ ⚠</gradient></b>");
            Component subtitle = this.miniMessage.deserialize("<gradient:#FF6600:#FF4400>ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴄᴀɴᴄᴇʟʟᴇᴅ</gradient>");
            Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(3L), Duration.ofSeconds(1L)));
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showTitle(t);
            }
            this.plugin.getSoundManager().playGlobal("event-stop");
            return;
        }
        this.state = EventState.STOPPING;
        stopLobbyGlowEffect();
        if (this.lavaTask != null) {
            this.lavaTask.stop();
            this.lavaTask = null;
        }
        if (this.proximityTask != null) {
            this.proximityTask.stop();
            this.proximityTask = null;
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().stop();
        }
        cancelFastUpTimer();
        this.plugin.getPlayerTracker().finalizeResults();
        announceTop3();
        this.plugin.getLeaderboardManager().updateFromTracker(this.plugin.getPlayerTracker());
        this.plugin.getLeaderboardManager().saveData();
        this.plugin.getScoreboardManager().stopUpdating();
        this.plugin.getScoreboardManager().removeAll();
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        this.plugin.getMessageManager().broadcastRaw("  <b><gradient:#FF6600:#FF0000>🏁 ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴇɴᴅᴇᴅ! 🏁</gradient></b>");
        this.plugin.getMessageManager().broadcastRaw("  <gradient:#FFD700:#FFA500>✨ ᴛʜᴀɴᴋ ʏᴏᴜ ᴀʟʟ ᴀɴᴅ ɢɢ! ✨</gradient>");
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        Component title2 = this.miniMessage.deserialize("<b><gradient:#FF6600:#FF0000>🏁 ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ᴇɴᴅᴇᴅ 🏁</gradient></b>");
        Component subtitle2 = this.miniMessage.deserialize("<gradient:#FFD700:#FFA500>✨ ᴛʜᴀɴᴋ ʏᴏᴜ ᴀʟʟ! ✨</gradient>");
        Title t2 = Title.title(title2, subtitle2, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(3L), Duration.ofSeconds(1L)));
        for (Player p2 : Bukkit.getOnlinePlayers()) {
            p2.showTitle(t2);
        }
        this.plugin.getSoundManager().playGlobal("event-stop");
        this.plugin.getPlayerTracker().setMatchActive(false);
        boolean autoReset = this.plugin.getConfig().getBoolean("event.auto-reset", true);
        if (autoReset && this.plugin.getMapSnapshot().hasSnapshot()) {
            evacuatePlayersForRestoreAndRun(this::finishPostMatchSpectatorState);
        } else {
            finishPostMatchSpectatorState();
        }
    }

    private void finishPostMatchSpectatorState() {
        Player winner = this.plugin.getPlayerTracker().getLastAlive();
        Location winnerLocation = winner != null ? winner.getLocation().clone() : null;
        for (CommandSender commandSender : Bukkit.getOnlinePlayers()) {
            if (winner != null && commandSender.getUniqueId().equals(winner.getUniqueId())) {
                this.plugin.getPlayerTracker().addSpectator(commandSender.getUniqueId());
                commandSender.setGameMode(GameMode.SPECTATOR);
                if (winnerLocation != null) {
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                        if (commandSender.isOnline()) {
                            commandSender.teleport(winnerLocation);
                            commandSender.setSpectatorTarget(winner);
                        }
                    }, 2L);
                }
                this.plugin.getMessageManager().sendRaw(commandSender, "<gradient:#FFD700:#FFA500><b>🏆 Match ended. You are now spectator.</b></gradient>");
            } else if (this.plugin.getPlayerTracker().isTracked(commandSender.getUniqueId()) || this.plugin.getPlayerTracker().isSpectator(commandSender.getUniqueId())) {
                this.plugin.getPlayerTracker().addSpectator(commandSender.getUniqueId());
                commandSender.setGameMode(GameMode.SPECTATOR);
                if (winner != null && winner.isOnline()) {
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                        if (commandSender.isOnline()) {
                            if (winnerLocation != null) {
                                commandSender.teleport(winnerLocation);
                            }
                            commandSender.setSpectatorTarget(winner);
                        }
                    }, 2L);
                } else if (this.plugin.getSpectatorListener() != null) {
                    this.plugin.getSpectatorListener().teleportToSafeCenter(commandSender, false);
                }
            }
        }
        this.elapsedTicks = 0L;
        this.multiplier = 1.0d;
        this.state = EventState.IDLE;
    }

    public void forceStop() {
        if (this.state == EventState.COUNTDOWN) {
            cancelCountdown();
        }
        if (this.lavaTask != null) {
            this.lavaTask.stop();
            this.lavaTask = null;
        }
        if (this.proximityTask != null) {
            this.proximityTask.stop();
            this.proximityTask = null;
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().stop();
        }
        cancelFastUpTimer();
        stopLobbyGlowEffect();
        stopCountdownGlowEffect();
        this.plugin.getScoreboardManager().stopUpdating();
        this.plugin.getScoreboardManager().removeAll();
        removeCountdownBossBar();
        this.plugin.getPlayerTracker().setMatchActive(false);
        if (this.plugin.getMapSnapshot().hasSnapshot()) {
            evacuatePlayersForRestoreAndRun(() -> {
                this.state = EventState.IDLE;
            });
        } else {
            this.state = EventState.IDLE;
        }
    }

    public void pause() {
        if (this.state != EventState.RUNNING) {
            return;
        }
        this.state = EventState.PAUSED;
        if (this.lavaTask != null) {
            this.lavaTask.pause();
        }
        if (this.proximityTask != null) {
            this.proximityTask.stop();
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().pause();
        }
        broadcastMessage("event-pause-broadcast");
        broadcastTitle("event-pause-title", "event-pause-subtitle");
        this.plugin.getSoundManager().playGlobal("event-pause");
    }

    public void unpause() {
        if (this.state != EventState.PAUSED) {
            return;
        }
        this.state = EventState.RUNNING;
        if (this.lavaTask != null) {
            this.lavaTask.resume();
        }
        if (this.proximityTask == null) {
            this.proximityTask = new ProximityWarningTask(this.plugin);
        }
        this.proximityTask.start();
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().resume();
        }
        broadcastMessage("event-unpause-broadcast");
        broadcastTitle("event-unpause-title", "event-unpause-subtitle");
        this.plugin.getSoundManager().playGlobal("event-unpause");
    }

    public void setDuration(String timeStr) {
        long ticks = TimeUtil.parseToTicks(timeStr);
        if (ticks > 0) {
            this.durationTicks = ticks;
        }
    }

    public void setMultiplier(double mult) {
        cancelFastUpTimer();
        applyMultiplier(mult);
    }

    public void setMultiplierTimed(double mult, long durationTicks) {
        cancelFastUpTimer();
        applyMultiplier(mult);
        this.previousMultiplier = 1.0d;
        String multStr = String.format("%.1f", Double.valueOf(mult));
        long[] remaining = {durationTicks};
        this.fastUpBossBar = BossBar.bossBar(this.miniMessage.deserialize("<b><gradient:#FF4400:#FF0000>⚡ FAST UP " + multStr + "x</gradient></b> <gray>| </gray><yellow>" + formatCountdown((int) (remaining[0] / 20)) + "</yellow>"), 1.0f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showBossBar(this.fastUpBossBar);
        }
        this.fastUpTimerTask = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
            remaining[0] = remaining[0] - 20;
            if (remaining[0] <= 0 || this.state == EventState.IDLE) {
                cancelFastUpTimer();
                applyMultiplier(1.0d);
                this.plugin.getMessageManager().broadcastRaw("<gradient:#55FF55:#00CC00><b>FastUp ended!</b></gradient> <gray>Lava speed back to <yellow>1x</yellow>.</gray>");
            } else {
                float progress = remaining[0] / durationTicks;
                this.fastUpBossBar.progress(Math.max(0.0f, Math.min(1.0f, progress)));
                BossBar bossBar = this.fastUpBossBar;
                BossBar.Color color = (progress > 0.25f && progress <= 0.5f) ? BossBar.Color.YELLOW : BossBar.Color.RED;
                bossBar.color(color);
                this.fastUpBossBar.name(this.miniMessage.deserialize("<b><gradient:#FF4400:#FF0000>⚡ FAST UP " + multStr + "x</gradient></b> <gray>| </gray><yellow>" + formatCountdown((int) (remaining[0] / 20)) + "</yellow>"));
            }
        }, 20L, 20L);
    }

    private void applyMultiplier(double mult) {
        this.multiplier = Math.max(1.0d, Math.min(10.0d, mult));
        String multStr = String.format("%.1f", Double.valueOf(this.multiplier));
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("speed-broadcast").replace("{multiplier}", multStr));
        Component title = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("speed-title").replace("{multiplier}", multStr));
        Component subtitle = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("speed-subtitle").replace("{multiplier}", multStr));
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(t);
        }
        this.plugin.getSoundManager().playGlobal("speed-up");
    }

    private void cancelFastUpTimer() {
        if (this.fastUpTimerTask != null) {
            this.fastUpTimerTask.cancel();
            this.fastUpTimerTask = null;
        }
        if (this.fastUpBossBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(this.fastUpBossBar);
            }
            this.fastUpBossBar = null;
        }
    }

    public double getMultiplier() {
        return this.multiplier;
    }

    public int getCurrentLavaY() {
        return this.currentLavaY;
    }

    public void setCurrentLavaY(int y) {
        this.currentLavaY = y;
    }

    public long getDurationTicks() {
        return this.durationTicks;
    }

    public long getElapsedTicks() {
        return this.elapsedTicks;
    }

    public void setElapsedTicks(long ticks) {
        this.elapsedTicks = ticks;
    }

    public void incrementElapsedTicks(long amount) {
        this.elapsedTicks += amount;
    }

    public long getRemainingTicks() {
        return Math.max(0L, this.durationTicks - this.elapsedTicks);
    }

    public String getRemainingTimeFormatted() {
        long realSeconds = (long) (getRemainingTicks() / (20.0d * this.multiplier));
        return TimeUtil.formatSeconds(realSeconds);
    }

    public void forceTestingState(int lavaY, long elapsed, long duration, double mult) {
        this.state = EventState.RUNNING;
        this.currentLavaY = lavaY;
        this.elapsedTicks = elapsed;
        this.durationTicks = duration;
        this.multiplier = mult;
    }

    public void clearTestingState() {
        this.state = EventState.IDLE;
        this.currentLavaY = 0;
        this.elapsedTicks = 0L;
        this.multiplier = 1.0d;
        this.durationTicks = TimeUtil.parseToTicks(this.plugin.getConfig().getString("event.default-duration", "5m"));
    }

    public void checkWinner() {
        int alive;
        if (this.state == EventState.RUNNING && (alive = this.plugin.getPlayerTracker().getAliveOnlineCount()) <= 1) {
            Player winner = this.plugin.getPlayerTracker().getLastAlive();
            if (winner == null) {
                if (alive == 0) {
                    stop();
                    return;
                }
                return;
            }
            announceWinner(winner);
        }
    }

    public void declareWinner(Player winner) {
        String name = winner.getName();
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("winner-broadcast").replace("{player}", name));
        Component title = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("winner-title"));
        Component subtitle = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("winner-subtitle").replace("{player}", name));
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(5L), Duration.ofSeconds(2L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(t);
        }
        this.plugin.getSoundManager().playGlobal("winner");
        if (this.plugin.getConfig().getBoolean("winner.fireworks", true)) {
            spawnWinnerFireworks(winner);
        }
        Bukkit.getScheduler().runTaskLater(this.plugin, this::stop, 160L);
    }

    public void forceWinner(Player winner) {
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("force-winner").replace("{player}", winner.getName()));
        announceWinner(winner);
    }

    public void onEventComplete() {
        if (this.state != EventState.RUNNING) {
            return;
        }
        Player winner = this.plugin.getPlayerTracker().getLastAlive();
        if (winner != null) {
            announceWinner(winner);
            return;
        }
        this.plugin.getMessageManager().broadcastRaw("<b><gradient:#FF0000:#FF6600>No survivors!</gradient></b> <gray>The lava consumed everyone!</gray>");
        this.plugin.getSoundManager().playGlobal("event-stop");
        Bukkit.getScheduler().runTaskLater(this.plugin, this::stop, 100L);
    }

    private void announceWinner(Player winner) {
        if (this.state != EventState.RUNNING) {
            return;
        }
        this.state = EventState.STOPPING;
        if (this.lavaTask != null) {
            this.lavaTask.stop();
            this.lavaTask = null;
        }
        if (this.proximityTask != null) {
            this.proximityTask.stop();
            this.proximityTask = null;
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().stop();
        }
        cancelFastUpTimer();
        String name = winner.getName();
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("winner-broadcast").replace("{player}", name));
        Component title = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("winner-title"));
        Component subtitle = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw("winner-subtitle").replace("{player}", name));
        Title winTitle = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(5L), Duration.ofSeconds(2L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(winTitle);
        }
        this.plugin.getSoundManager().playGlobal("winner");
        if (this.plugin.getConfig().getBoolean("winner.fireworks", true)) {
            spawnWinnerFireworks(winner);
        }
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            for (CommandSender commandSender : Bukkit.getOnlinePlayers()) {
                if (commandSender.isOnline()) {
                    if (!commandSender.getUniqueId().equals(winner.getUniqueId())) {
                        this.plugin.getPlayerTracker().addSpectator(commandSender.getUniqueId());
                        commandSender.setGameMode(GameMode.SPECTATOR);
                        commandSender.teleport(winner.getLocation());
                        commandSender.setSpectatorTarget(winner);
                        this.plugin.getMessageManager().sendRaw(commandSender, "<gray>You are now spectating the winner: <yellow>" + name + "</yellow></gray>");
                    } else {
                        this.plugin.getMessageManager().sendRaw(commandSender, "<gradient:#FFD700:#FFA500><b>🏆 You won! Congratulations!</b></gradient>");
                    }
                }
            }
        }, 20L);
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            this.plugin.getPlayerTracker().finalizeResults();
            announceTop3();
            this.plugin.getLeaderboardManager().updateFromTracker(this.plugin.getPlayerTracker());
            this.plugin.getLeaderboardManager().saveData();
        }, 60L);
        Bukkit.getScheduler().runTaskLater(this.plugin, this::stop, 160L);
    }

    private void announceTop3() {
        if (this.plugin.getEconomyManager().isEnabled()) {
            List<PlayerTracker.TopEntry> top = this.plugin.getPlayerTracker().getTop3();
            String sym = this.plugin.getConfig().getString("economy.money-symbol", "₹");
            this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("top3-header"));
            String[] ranks = {"top3-first", "top3-second", "top3-third"};
            String[] details = {"top3-first-detail", "top3-second-detail", "top3-third-detail"};
            for (int i = 0; i < Math.min(3, top.size()); i++) {
                PlayerTracker.TopEntry e = top.get(i);
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw(ranks[i]).replace("{player}", e.name()).replace("{kills}", String.valueOf(e.kills())).replace("{symbol}", sym).replace("{money}", String.valueOf(e.money())));
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw(details[i]).replace("{player}", e.name()));
            }
        }
    }

    private void spawnWinnerFireworks(Player player) {
        int count = this.plugin.getConfig().getInt("winner.firework-count", 5);
        Location loc = player.getLocation();
        for (int i = 0; i < count; i++) {
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                if (player.isOnline()) {
                    Firework fw = loc.getWorld().spawn(loc.clone().add((Math.random() - 0.5d) * 4.0d, 1.0d, (Math.random() - 0.5d) * 4.0d), Firework.class);
                    FireworkMeta meta = fw.getFireworkMeta();
                    meta.addEffect(FireworkEffect.builder().withColor(new Color[]{Color.YELLOW, Color.ORANGE, Color.RED}).with(FireworkEffect.Type.BALL_LARGE).withFlicker().withTrail().build());
                    meta.setPower(1);
                    fw.setFireworkMeta(meta);
                }
            }, ((long) i) * 10);
        }
    }

    private void evacuatePlayersForRestoreAndRun(Runnable afterRestore) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p != null && p.isOnline() && (this.plugin.getPlayerTracker().isTracked(p.getUniqueId()) || this.plugin.getPlayerTracker().isSpectator(p.getUniqueId()))) {
                this.plugin.getPlayerTracker().addSpectator(p.getUniqueId());
                p.setGameMode(GameMode.SPECTATOR);
                p.setSpectatorTarget((Entity) null);
            }
        }
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            this.plugin.getMapSnapshot().restore(afterRestore);
        }, 40L);
    }

    private void broadcastMessage(String key) {
        this.plugin.getMessageManager().broadcastPrefixed(key);
    }

    private void broadcastTitle(String titleKey, String subtitleKey) {
        String ms = String.format("%.1f", Double.valueOf(this.multiplier));
        Component title = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw(titleKey).replace("{multiplier}", ms));
        Component subtitle = this.miniMessage.deserialize(this.plugin.getMessageManager().getRaw(subtitleKey).replace("{multiplier}", ms));
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(t);
        }
    }

    private void startLobbyGlowEffect() {
        if (this.plugin.getConfig().getBoolean("glow.enabled", true)) {
            this.plugin.getPlatformGlowManager().start();
        }
    }

    private void stopLobbyGlowEffect() {
        this.plugin.getPlatformGlowManager().stop();
    }

    private void startCountdownGlowEffect() {
        if (this.plugin.getConfig().getBoolean("glow.enabled", true) && !this.plugin.getPlatformGlowManager().isRunning()) {
            this.plugin.getPlatformGlowManager().start();
        }
    }

    private void stopCountdownGlowEffect() {
        this.plugin.getPlatformGlowManager().stop();
    }

    public void setGlowEnabled(boolean enabled) {
        this.plugin.getPlatformGlowManager().setEnabled(enabled);
        if (!enabled) {
            this.plugin.getPlatformGlowManager().stop();
        }
    }

    public void setLobbyGlowEnabled(boolean enabled) {
        this.plugin.getPlatformGlowManager().setEnabled(enabled);
        if (enabled && this.state == EventState.IDLE) {
            this.plugin.getPlatformGlowManager().start();
        } else if (!enabled) {
            this.plugin.getPlatformGlowManager().stop();
        }
    }

    public void setGlowColor(String colorName) {
        if (colorName.equalsIgnoreCase("rainbow")) {
            this.plugin.getPlatformGlowManager().setColorMode("rainbow");
        } else {
            this.plugin.getPlatformGlowManager().setColorMode("fixed");
            this.plugin.getPlatformGlowManager().setFixedColor(parseGlowColor(colorName));
        }
    }

    public void setGlowSwitchSeconds(double seconds) {
        this.plugin.getPlatformGlowManager().setSwitchIntervalSeconds(seconds);
    }

    public boolean isGlowEnabled() {
        return this.plugin.getPlatformGlowManager().isEnabled();
    }

    public boolean isLobbyGlowEnabled() {
        return this.plugin.getPlatformGlowManager().isEnabled();
    }

    public String getGlowColorMode() {
        return this.plugin.getPlatformGlowManager().getColorMode();
    }

    public double getGlowSwitchSeconds() {
        return this.plugin.getPlatformGlowManager().getSwitchSeconds();
    }

    private Color parseGlowColor(String colorName) {
        switch (colorName.toLowerCase()) {
            case "red":
                return Color.RED;
            case "orange":
                return Color.ORANGE;
            case "yellow":
                return Color.YELLOW;
            case "lime":
            case "green":
                return Color.LIME;
            case "cyan":
            case "aqua":
                return Color.AQUA;
            case "blue":
                return Color.BLUE;
            case "purple":
                return Color.PURPLE;
            case "magenta":
            case "pink":
            case "fuchsia":
                return Color.FUCHSIA;
            case "white":
                return Color.WHITE;
            case "black":
                return Color.BLACK;
            case "gray":
            case "grey":
                return Color.GRAY;
            default:
                return Color.AQUA;
        }
    }

    private void applyRainbowGlowToPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isOnline()) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 60, 0, false, false));
                Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                    if (player.isOnline()) {
                        Location loc = player.getLocation();
                        if (loc.getWorld() == null) {
                            return;
                        }
                        for (int i = 0; i < 10; i++) {
                            loc.getWorld().spawnParticle(Particle.DUST, loc.clone().add((Math.random() - 0.5d) * 2.0d, Math.random() * 2.0d, (Math.random() - 0.5d) * 2.0d), 1, 0.0d, 0.0d, 0.0d, 0.0d, new Particle.DustOptions(Color.fromRGB((int) (Math.random() * 255.0d), (int) (Math.random() * 255.0d), (int) (Math.random() * 255.0d)), 1.0f));
                        }
                    }
                }, 0L);
            }
        }
    }

    private void spawnCountdownFireworks() {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            return;
        }
        double centerX = ((double) (arena.getMinX() + arena.getMaxX())) / 2.0d;
        double centerZ = ((double) (arena.getMinZ() + arena.getMaxZ())) / 2.0d;
        double centerY = arena.getMaxY() - 10;
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) {
            return;
        }
        Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.BLUE, Color.PURPLE, Color.WHITE};
        FireworkEffect.Type[] types = {FireworkEffect.Type.BALL, FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR, FireworkEffect.Type.BURST};
        for (int i = 0; i < 3; i++) {
            double angle = (6.283185307179586d * ((double) i)) / 3.0d;
            Location loc = new Location(world, centerX + (15.0d * Math.cos(angle)), centerY, centerZ + (15.0d * Math.sin(angle)));
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                Firework fw = world.spawn(loc, Firework.class);
                FireworkMeta meta = fw.getFireworkMeta();
                meta.addEffect(FireworkEffect.builder().withColor(new Color[]{colors[(int) (Math.random() * ((double) colors.length))], colors[(int) (Math.random() * ((double) colors.length))]}).with(types[(int) (Math.random() * ((double) types.length))]).withFlicker().withTrail().build());
                meta.setPower(1);
                fw.setFireworkMeta(meta);
            }, ((long) i) * 5);
        }
    }

    private void spawnStartFireworksDisplay() {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena == null) {
            return;
        }
        double centerX = ((double) (arena.getMinX() + arena.getMaxX())) / 2.0d;
        double centerZ = ((double) (arena.getMinZ() + arena.getMaxZ())) / 2.0d;
        double centerY = arena.getMaxY() - 5;
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            double angle = (6.283185307179586d * ((double) i)) / 4.0d;
            spawnDelayedFirework(world, centerX + (20.0d * Math.cos(angle)), centerY, centerZ + (20.0d * Math.sin(angle)), ((long) i) * 3);
        }
        spawnDelayedFirework(world, centerX + 15.0d, centerY + 5.0d, centerZ, 12L);
        spawnDelayedFirework(world, centerX - 15.0d, centerY + 5.0d, centerZ, 15L);
        spawnDelayedFirework(world, centerX, centerY + 5.0d, centerZ + 15.0d, 18L);
        spawnDelayedFirework(world, centerX, centerY + 5.0d, centerZ - 15.0d, 21L);
    }

    private void spawnDelayedFirework(World world, double x, double y, double z, long delay) {
        Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW, Color.LIME, Color.AQUA, Color.BLUE, Color.PURPLE, Color.FUCHSIA, Color.WHITE};
        FireworkEffect.Type[] types = {FireworkEffect.Type.BALL_LARGE, FireworkEffect.Type.STAR, FireworkEffect.Type.BURST};
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            Location loc = new Location(world, x, y, z);
            Firework fw = world.spawn(loc, Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder().withColor(new Color[]{colors[(int) (Math.random() * ((double) colors.length))], colors[(int) (Math.random() * ((double) colors.length))]}).withFade(colors[(int) (Math.random() * ((double) colors.length))]).with(types[(int) (Math.random() * ((double) types.length))]).withFlicker().withTrail().build());
            meta.setPower(2);
            fw.setFireworkMeta(meta);
        }, delay);
    }
}
