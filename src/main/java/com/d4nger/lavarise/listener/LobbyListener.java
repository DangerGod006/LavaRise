package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.event.EventState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.entity.Item;
import org.bukkit.Particle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/**
 * @author WAHAJ
 */
public class LobbyListener implements Listener {

    private final DGLavaRise plugin;

    public LobbyListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        EventState state = plugin.getEventManager().getState();

        // Lobby is open - join lobby
        if (plugin.getLobbyManager().isEnabled()) {
            plugin.getLobbyManager().joinLobby(player);
            // Apply lobby protections and setup
            setupLobbyPlayer(player);
            return;
        }

        // Match running - rejoin or auto add
        if (state == EventState.RUNNING || state == EventState.PAUSED) {
            var tracker = plugin.getPlayerTracker();
            UUID uuid = player.getUniqueId();

            if (tracker.isTracked(uuid)) {
                // Cancel disconnect timer
                tracker.cancelDisconnectTimer(uuid);
                // Was in match before - restore alive status
                var data = tracker.getData(uuid);
                if (data != null && !data.isAlive()) {
                    data.setAlive(true);
                }
                tracker.removeSpectator(uuid);
                player.setGameMode(org.bukkit.GameMode.SURVIVAL);
                // Give some loot on rejoin
                if (plugin.getLootManager() != null) {
                    plugin.getLootManager().giveReviveLoot(player);
                }
                plugin.getMessageManager().broadcastRaw(
                        plugin.getMessageManager().getRaw("match-player-joined")
                                .replace("{player}", player.getName())
                                .replace("{alive}", String.valueOf(tracker.getAliveOnlineCount())));
                plugin.getMessageManager().sendRaw(player,
                        plugin.getMessageManager().getRaw("match-join-self"));
            } else {
                // New player joining mid-match
                boolean newJoinMatch = plugin.getConfig().getBoolean("event.new-join-match", true);
                if (newJoinMatch) {
                    boolean added = tracker.tryAutoAdd(player);
                    if (added) {
                        // TP to center location
                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            Location safe = plugin.getCenterManager().getSafeCenter();
                            if (safe != null) player.teleport(safe);
                        }, 2L);
                        plugin.getMessageManager().broadcastRaw(
                                plugin.getMessageManager().getRaw("match-player-joined")
                                        .replace("{player}", player.getName())
                                        .replace("{alive}", String.valueOf(tracker.getAliveOnlineCount())));
                        plugin.getMessageManager().sendRaw(player,
                                plugin.getMessageManager().getRaw("match-join-self"));
                    }
                } else {
                    tracker.addSpectator(player.getUniqueId());
                    player.setGameMode(org.bukkit.GameMode.SPECTATOR);
                    // TP to center location
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        Location safe = plugin.getCenterManager().getSafeCenter();
                        if (safe != null) player.teleport(safe);
                    }, 2L);
                    plugin.getMessageManager().sendRaw(player,
                            "<gray>The match is already running. You are now spectating.</gray>");
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        plugin.getScoreboardManager().removePlayer(uuid);

        if (plugin.getLobbyManager().isInLobby(uuid)) {
            plugin.getLobbyManager().leaveLobby(player);
        }

        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) {
            if (plugin.getPlayerTracker().isTracked(uuid) && plugin.getPlayerTracker().isAlive(uuid)) {
                plugin.getPlayerTracker().handleDisconnect(uuid);
                plugin.getMessageManager().broadcastRaw(
                        "<gray>" + player.getName() + " left the match (data saved).</gray>");
                // Don't checkWinner - player may rejoin
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!plugin.getLobbyManager().isEnabled()) {
            return;
        }
        if (!plugin.getLobbyManager().isInLobby(uuid)) {
            return;
        }

        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) {
            return;
        }

        Location to = event.getTo();
        if (to == null) {
            return;
        }

        // ─── 3x3 Movement Area Check ───
        Location assigned = plugin.getLobbyManager().getPlayerLobbyLocation(uuid);
        if (assigned == null) {
            freezeXZ(event);
            return;
        }

        double dx = Math.abs(to.getX() - assigned.getX());
        double dz = Math.abs(to.getZ() - assigned.getZ());
        double dy = Math.abs(to.getY() - assigned.getY());

        // Allow 1.5 blocks from center (total 3x3 width)
        if (dx > 1.5 || dz > 1.5 || dy > 1.5) {
            Location from = event.getFrom();
            // Preserve head rotation
            Location fixed = from.clone();
            fixed.setYaw(to.getYaw());
            fixed.setPitch(to.getPitch());
            
            // If they are completely out of bounds (teleported or similar), snap to center
            if (dx > 5 || dz > 5) {
                event.setTo(assigned);
            } else {
                event.setTo(fixed);
            }
            
            player.sendActionBar(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                .deserialize("<red><b>⚠ Stay on your platform! (3x3 area)</b></red>"));
        }
    }

    private void freezeXZ(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        boolean xMoved = from.getBlockX() != to.getBlockX();
        boolean zMoved = from.getBlockZ() != to.getBlockZ();
        if (xMoved || zMoved) {
            Location fixed = from.clone();
            fixed.setY(to.getY());
            fixed.setYaw(to.getYaw());
            fixed.setPitch(to.getPitch());
            event.setTo(fixed);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!plugin.getLobbyManager().isEnabled()) return;
        if (!plugin.getLobbyManager().isInLobby(event.getPlayer().getUniqueId())) return;
        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!plugin.getLobbyManager().isEnabled()) return;
        if (!plugin.getLobbyManager().isInLobby(event.getPlayer().getUniqueId())) return;
        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPvP(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player damager)) {
            return;
        }
        if (!(event.getEntity() instanceof Player)) return;
        if (!plugin.getLobbyManager().isEnabled()) {
            return;
        }
        if (!plugin.getLobbyManager().isInLobby(damager.getUniqueId())) return;
        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) return;
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (plugin.getLobbyManager().isEnabled() && plugin.getLobbyManager().isInLobby(player.getUniqueId())) {
            event.setFoodLevel(20);
            event.setCancelled(true);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lobby Protection Handlers - Damage Prevention
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.getLobbyManager().isEnabled()) return;
        if (!plugin.getLobbyManager().isInLobby(player.getUniqueId())) return;

        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) return;

        // Block all damage types in lobby (fall, fire, lava, mobs, suffocation, etc.)
        event.setCancelled(true);
        player.setHealth(Math.max(player.getHealth(), 20.0));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (!plugin.getLobbyManager().isEnabled()) return;
        Item item = event.getEntity();
        Location loc = item.getLocation();

        // Check if item spawned in a lobby position area
        for (UUID uuid : plugin.getLobbyManager().getLobbyPlayers()) {
            Location playerLoc = plugin.getLobbyManager().getPlayerLobbyLocation(uuid);
            if (playerLoc != null && loc.getWorld() != null && playerLoc.getWorld() != null
                    && loc.getWorld().equals(playerLoc.getWorld())
                    && loc.distance(playerLoc) < 5.0) {
                // Cancel item spawn if near lobby position
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.getLobbyManager().isEnabled()) return;
        if (!plugin.getLobbyManager().isInLobby(player.getUniqueId())) return;

        EventState state = plugin.getEventManager().getState();
        if (state == EventState.RUNNING || state == EventState.PAUSED) return;

        // Prevent picking up items in lobby
        event.setCancelled(true);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Lobby Setup Method
    // ─────────────────────────────────────────────────────────────────────────

    private void setupLobbyPlayer(Player player) {
        // Set survival gamemode
        player.setGameMode(GameMode.SURVIVAL);

        // Clear inventory
        player.getInventory().clear();
        player.getInventory().setArmorContents(null);
        player.setCustomName(null);

        // Full health and saturation
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20.0f);

        // Clear potion effects
        for (var effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }

        // Reset fall distance to prevent any lingering damage
        player.setFallDistance(0);

        // Set experience to zero
        player.setExp(0);
        player.setLevel(0);

        // Allow flying for lobby interactions (optional - remove if not desired)
        player.setAllowFlight(false);
        player.setFlying(false);

        // Fire visual particle effect when joining
        if (plugin.getConfig().getBoolean("lobby.join-particle-effect", true)) {
            player.spawnParticle(Particle.PORTAL, player.getEyeLocation(), 30, 0.5, 0.5, 0.5, 1);
        }
    }
}
