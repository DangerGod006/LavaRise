package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.event.EventState;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/SpectatorListener.class */
public class SpectatorListener implements Listener {
    private final DGLavaRise plugin;
    public static final String BYPASS_PERM = "lavarise.spectator.bypass";
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, UUID> watchingTarget = new ConcurrentHashMap();

    public SpectatorListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void startPovTracker() {
        Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
            EventState state = this.plugin.getEventManager().getState();
            if (state == EventState.RUNNING || state == EventState.PAUSED) {
                for (Player spectator : Bukkit.getOnlinePlayers()) {
                    if (spectator.getGameMode() == GameMode.SPECTATOR && this.plugin.getPlayerTracker().isSpectator(spectator.getUniqueId())) {
                        Player spectatorTarget = spectator.getSpectatorTarget();
                        if (spectatorTarget instanceof Player) {
                            Player watched = spectatorTarget;
                            UUID prev = this.watchingTarget.get(spectator.getUniqueId());
                            if (prev == null || !prev.equals(watched.getUniqueId())) {
                                this.watchingTarget.put(spectator.getUniqueId(), watched.getUniqueId());
                                showPovTitle(spectator, watched.getName());
                            }
                        } else {
                            this.watchingTarget.remove(spectator.getUniqueId());
                        }
                    }
                }
            }
        }, 5L, 5L);
    }

    private void showPovTitle(Player spectator, String name) {
        Component title = this.mm.deserialize("<b><gradient:#AAAAAA:#FFFFFF>👁 SPECTATING</gradient></b>");
        Component subtitle = this.mm.deserialize("<gray>Watching <white><b>" + name + "</b></white>'s POV</gray>");
        spectator.showTitle(Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(300L), Duration.ofSeconds(2L), Duration.ofMillis(500L))));
        spectator.playSound(spectator.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSpectatorMove(PlayerMoveEvent event) {
        Location to;
        if (event.getFrom().getBlockX() == event.getTo().getBlockX() && event.getFrom().getBlockY() == event.getTo().getBlockY() && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        if (!isActiveSpectator(player) || player.hasPermission(BYPASS_PERM) || (to = event.getTo()) == null) {
            return;
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        if (bs.isEnabled() && !bs.isInsideBorder(to)) {
            teleportToSafeCenter(player, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        String arenaWorld;
        Player player = event.getPlayer();
        if (isActiveSpectator(player) && !player.hasPermission(BYPASS_PERM) && (arenaWorld = getArenaWorldName()) != null && !player.getWorld().getName().equals(arenaWorld)) {
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                teleportToSafeCenter(player, true);
            });
        }
    }

    public void teleportToSafeCenter(Player player, boolean showMessage) {
        Location safe = this.plugin.getCenterManager().getSafeCenter();
        if (safe == null) {
            return;
        }
        player.teleport(safe);
        if (showMessage) {
            player.sendActionBar(this.mm.deserialize("<gradient:#AAAAAA:#CCCCCC>↩ Teleported to center.</gradient>"));
        }
    }

    private boolean isActiveSpectator(Player player) {
        if (player.getGameMode() != GameMode.SPECTATOR || !this.plugin.getPlayerTracker().isSpectator(player.getUniqueId())) {
            return false;
        }
        EventState state = this.plugin.getEventManager().getState();
        return state == EventState.RUNNING || state == EventState.PAUSED;
    }

    private String getArenaWorldName() {
        Arena arena = this.plugin.getArenaManager().getArena();
        if (arena != null) {
            return arena.getWorldName();
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        if (!bs.isEnabled() || bs.getBorderWorld() == null) {
            return null;
        }
        return bs.getBorderWorld();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpectatorQuit(PlayerQuitEvent event) {
        cleanup(event.getPlayer().getUniqueId());
    }

    public void cleanup(UUID uuid) {
        this.watchingTarget.remove(uuid);
    }

    public void cleanupAll() {
        this.watchingTarget.clear();
    }
}
