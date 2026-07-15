package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/event/ProximityWarningTask.class */
public class ProximityWarningTask {
    private final DGLavaRise plugin;
    private BukkitTask task;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Long> cooldowns = new HashMap();

    public ProximityWarningTask(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (this.plugin.getConfig().getBoolean("proximity-warning.enabled", true)) {
            stop();
            int interval = this.plugin.getConfig().getInt("proximity-warning.check-interval-ticks", 10);
            this.task = Bukkit.getScheduler().runTaskTimer(this.plugin, this::checkAll, 20L, interval);
        }
    }

    public void stop() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
        this.cooldowns.clear();
    }

    public void pause() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }

    public void resume() {
        start();
    }

    private void checkAll() {
        int distanceAboveLava;
        UUID uuid;
        Long lastWarning;
        if (this.plugin.getEventManager().isRunning() && !this.plugin.getEventManager().isPaused()) {
            int currentLavaY = this.plugin.getEventManager().getCurrentLavaY();
            int warningDistance = this.plugin.getConfig().getInt("proximity-warning.distance", 5);
            int veryCloseDistance = this.plugin.getConfig().getInt("proximity-warning.very-close-distance", 2);
            long cooldownMillis = this.plugin.getConfig().getLong("proximity-warning.cooldown-ticks", 20L) * 50;
            long now = System.currentTimeMillis();
            for (Player player : this.plugin.getPlayerTracker().getAlivePlayers()) {
                if (player != null && player.isOnline() && (distanceAboveLava = player.getLocation().getBlockY() - currentLavaY) >= 0 && distanceAboveLava <= warningDistance && ((lastWarning = this.cooldowns.get((uuid = player.getUniqueId()))) == null || now - lastWarning.longValue() >= cooldownMillis)) {
                    this.cooldowns.put(uuid, Long.valueOf(now));
                    if (distanceAboveLava <= veryCloseDistance) {
                        sendVeryCloseWarning(player);
                    } else {
                        sendCloseWarning(player);
                    }
                }
            }
            this.cooldowns.entrySet().removeIf(e -> {
                Player p = Bukkit.getPlayer((UUID) e.getKey());
                return p == null || !p.isOnline();
            });
        }
    }

    private void sendCloseWarning(Player player) {
        String msgRaw = this.plugin.getConfig().getString("proximity-warning.actionbar-message", "<b><gradient:#FF0000:#FF4400>⚠ WARNING: LAVA IS CLOSE! ⚠</gradient></b>");
        player.sendActionBar(this.mm.deserialize(msgRaw));
        playWarningSound(player, false);
    }

    private void sendVeryCloseWarning(Player player) {
        String msgRaw = this.plugin.getConfig().getString("proximity-warning.actionbar-very-close", "<b><gradient:#FF0000:#CC0000>⚠ LAVA RIGHT BELOW YOU! MOVE UP! ⚠</gradient></b>");
        player.sendActionBar(this.mm.deserialize(msgRaw));
        playWarningSound(player, true);
    }

    private void playWarningSound(Player player, boolean veryClose) {
        String soundKey = veryClose ? "proximity-warning.very-close-sound" : "proximity-warning.sound";
        String volumeKey = veryClose ? "proximity-warning.very-close-sound-volume" : "proximity-warning.sound-volume";
        try {
            String pitchKey = veryClose ? "proximity-warning.very-close-sound-pitch" : "proximity-warning.sound-pitch";
            Sound sound = Sound.valueOf(this.plugin.getConfig().getString(soundKey, "BLOCK_NOTE_BLOCK_PLING").toUpperCase());
            float volume = (float) this.plugin.getConfig().getDouble(volumeKey, 0.8d);
            float pitch = (float) this.plugin.getConfig().getDouble(pitchKey, veryClose ? 0.5d : 2.0d);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("[Proximity] Invalid warning sound in config");
        }
    }
}
