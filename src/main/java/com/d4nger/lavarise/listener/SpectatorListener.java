package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SpectatorListener implements Listener {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    /** Players with this permission bypass border enforcement */
    public static final String BYPASS_PERM = "lavarise.spectator.bypass";

    private final Map<UUID, UUID> watchingTarget = new ConcurrentHashMap<>();

    public SpectatorListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void startPovTracker() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            EventState state = plugin.getEventManager().getState();
            if (state != EventState.RUNNING && state != EventState.PAUSED) return;

            for (Player spectator : Bukkit.getOnlinePlayers()) {
                if (spectator.getGameMode() != GameMode.SPECTATOR) continue;
                if (!plugin.getPlayerTracker().isSpectator(spectator.getUniqueId())) continue;

                Entity target = spectator.getSpectatorTarget();
                if (target instanceof Player watched) {
                    UUID prev = watchingTarget.get(spectator.getUniqueId());
                    if (prev == null || !prev.equals(watched.getUniqueId())) {
                        watchingTarget.put(spectator.getUniqueId(), watched.getUniqueId());
                        showPovTitle(spectator, watched.getName());
                    }
                } else {
                    watchingTarget.remove(spectator.getUniqueId());
                }
            }
        }, 5L, 5L);
    }

    private void showPovTitle(Player spectator, String name) {
        Component title    = mm.deserialize("<b><gradient:#AAAAAA:#FFFFFF>\uD83D\uDC41 SPECTATING</gradient></b>");
        Component subtitle = mm.deserialize("<gray>Watching <white><b>" + name + "</b></white>'s POV</gray>");
        spectator.showTitle(Title.title(title, subtitle,
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        spectator.playSound(spectator.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }

    // ─── Border exit enforcement ──────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onSpectatorMove(PlayerMoveEvent event) {
        // Only act when block changes (not just head rotation)
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;

        Player player = event.getPlayer();
        if (!isActiveSpectator(player)) return;
        if (player.hasPermission(BYPASS_PERM)) return;

        Location to = event.getTo();
        if (to == null) return;

        var bs = plugin.getBorderSelection();
        if (bs.isEnabled() && !bs.isInsideBorder(to)) {
            teleportToSafeCenter(player, true);
        }
    }

    // ─── Wrong world enforcement ──────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (!isActiveSpectator(player)) return;
        if (player.hasPermission(BYPASS_PERM)) return;

        // If spectator left the arena world, bring them back
        String arenaWorld = getArenaWorldName();
        if (arenaWorld == null) return;
        if (!player.getWorld().getName().equals(arenaWorld)) {
            Bukkit.getScheduler().runTask(plugin, () -> teleportToSafeCenter(player, true));
        }
    }

    // ─── Public TP helper ─────────────────────────────────────────

    public void teleportToSafeCenter(Player player, boolean showMessage) {
        Location safe = plugin.getCenterManager().getSafeCenter();
        if (safe == null) return;
        player.teleport(safe);
        if (showMessage) {
            player.sendActionBar(mm.deserialize(
                    "<gradient:#AAAAAA:#CCCCCC>\u21A9 Teleported to center.</gradient>"));
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private boolean isActiveSpectator(Player player) {
        if (player.getGameMode() != GameMode.SPECTATOR) return false;
        if (!plugin.getPlayerTracker().isSpectator(player.getUniqueId())) return false;
        EventState state = plugin.getEventManager().getState();
        return state == EventState.RUNNING || state == EventState.PAUSED;
    }

    private String getArenaWorldName() {
        var arena = plugin.getArenaManager().getArena();
        if (arena != null) return arena.getWorldName();
        var bs = plugin.getBorderSelection();
        if (bs.isEnabled() && bs.getBorderWorld() != null) return bs.getBorderWorld();
        return null;
    }

    // ─── Cleanup ──────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpectatorQuit(PlayerQuitEvent event) {
        cleanup(event.getPlayer().getUniqueId());
    }

    public void cleanup(UUID uuid) {
        watchingTarget.remove(uuid);
    }

    public void cleanupAll() {
        watchingTarget.clear();
    }
}
