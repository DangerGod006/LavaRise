package com.d4nger.lavarise.util;

import com.d4nger.lavarise.DGLavaRise;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/util/ActionBarUtil.class */
public class ActionBarUtil {
    private static final Map<UUID, BukkitTask> activeActionBars = new HashMap();

    public static void showTemporary(DGLavaRise plugin, final Player player, final Component message, final int durationTicks) {
        final UUID uuid = player.getUniqueId();
        BukkitTask existing = activeActionBars.remove(uuid);
        if (existing != null) {
            existing.cancel();
        }
        player.sendActionBar(message);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() { // from class: com.d4nger.lavarise.util.ActionBarUtil.1
            private int ticks = 0;

            @Override // java.lang.Runnable
            public void run() {
                this.ticks += 10;
                if (this.ticks >= durationTicks || !player.isOnline()) {
                    BukkitTask t = ActionBarUtil.activeActionBars.remove(uuid);
                    if (t != null) {
                        t.cancel();
                        return;
                    }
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
        activeActionBars.values().forEach((v0) -> {
            v0.cancel();
        });
        activeActionBars.clear();
    }
}
