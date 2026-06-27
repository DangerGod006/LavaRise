package com.d4nger.lavarise.util;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ActionBarUtil {

    private static final Map<UUID, BukkitTask> activeActionBars = new HashMap<>();

    /**
     * Show action bar temporarily, respecting priority (event messages take priority)
     */
    public static void showTemporary(DGLavaRise plugin, Player player, Component message, int durationTicks) {
        UUID uuid = player.getUniqueId();

        // Cancel existing
        BukkitTask existing = activeActionBars.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }

        // Show immediately
        player.sendActionBar(message);

        // Schedule repeat for duration
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            private int ticks = 0;

            @Override
            public void run() {
                ticks += 10;
                if (ticks >= durationTicks || !player.isOnline()) {
                    BukkitTask t = activeActionBars.remove(uuid);
                    if (t != null) t.cancel();
                    return;
                }
                player.sendActionBar(message);
            }
        }, 10L, 10L);

        activeActionBars.put(uuid, task);
    }

    public static boolean hasActive(UUID uuid) {
        return activeActionBars.containsKey(uuid);
    }

    public static void clearAll() {
        activeActionBars.values().forEach(BukkitTask::cancel);
        activeActionBars.clear();
    }
}