package com.d4nger.lavarise.event;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ProximityWarningTask {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private BukkitTask task;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public ProximityWarningTask(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("proximity-warning.enabled", true)) return;
        stop();
        int interval = plugin.getConfig().getInt("proximity-warning.check-interval-ticks", 10);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::checkAll, 20L, interval);
    }

    public void stop() {
        if (task != null) { task.cancel(); task = null; }
        cooldowns.clear();
    }

    public void pause() { if (task != null) { task.cancel(); task = null; } }

    public void resume() { start(); }

    private void checkAll() {
        if (!plugin.getEventManager().isRunning()) return;
        if (plugin.getEventManager().isPaused()) return;

        int currentLavaY = plugin.getEventManager().getCurrentLavaY();
        int warningDistance = plugin.getConfig().getInt("proximity-warning.distance", 5);
        int veryCloseDistance = plugin.getConfig().getInt("proximity-warning.very-close-distance", 2);
        long cooldownMillis = plugin.getConfig().getLong("proximity-warning.cooldown-ticks", 20) * 50L;
        long now = System.currentTimeMillis();

        for (Player player : plugin.getPlayerTracker().getAlivePlayers()) {
            if (player == null || !player.isOnline()) continue;

            int distanceAboveLava = player.getLocation().getBlockY() - currentLavaY;
            if (distanceAboveLava < 0 || distanceAboveLava > warningDistance) continue;

            UUID uuid = player.getUniqueId();
            Long lastWarning = cooldowns.get(uuid);
            if (lastWarning != null && (now - lastWarning) < cooldownMillis) continue;

            cooldowns.put(uuid, now);

            if (distanceAboveLava <= veryCloseDistance) sendVeryCloseWarning(player);
            else sendCloseWarning(player);
        }

        cooldowns.entrySet().removeIf(e -> {
            Player p = Bukkit.getPlayer(e.getKey());
            return p == null || !p.isOnline();
        });
    }

    private void sendCloseWarning(Player player) {
        String msgRaw = plugin.getConfig().getString("proximity-warning.actionbar-message",
                "<b><gradient:#FF0000:#FF4400>⚠ WARNING: LAVA IS CLOSE! ⚠</gradient></b>");
        player.sendActionBar(mm.deserialize(msgRaw));
        playWarningSound(player, false);
    }

    private void sendVeryCloseWarning(Player player) {
        String msgRaw = plugin.getConfig().getString("proximity-warning.actionbar-very-close",
                "<b><gradient:#FF0000:#CC0000>⚠ LAVA RIGHT BELOW YOU! MOVE UP! ⚠</gradient></b>");
        player.sendActionBar(mm.deserialize(msgRaw));
        playWarningSound(player, true);
    }

    private void playWarningSound(Player player, boolean veryClose) {
        try {
            String soundKey = veryClose ? "proximity-warning.very-close-sound" : "proximity-warning.sound";
            String volumeKey = veryClose ? "proximity-warning.very-close-sound-volume" : "proximity-warning.sound-volume";
            String pitchKey = veryClose ? "proximity-warning.very-close-sound-pitch" : "proximity-warning.sound-pitch";

            Sound sound = Sound.valueOf(plugin.getConfig().getString(soundKey, "BLOCK_NOTE_BLOCK_PLING").toUpperCase());
            float volume = (float) plugin.getConfig().getDouble(volumeKey, 0.8);
            float pitch = (float) plugin.getConfig().getDouble(pitchKey, veryClose ? 0.5 : 2.0);
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Proximity] Invalid warning sound in config");
        }
    }
}
