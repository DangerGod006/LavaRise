package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/LobbyListener.class */
public class LobbyListener implements Listener {
    private final DGLavaRise plugin;

    public LobbyListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        EventState state = this.plugin.getEventManager().getState();
        if (this.plugin.getLobbyManager().isEnabled()) {
            this.plugin.getLobbyManager().joinLobby(player);
            setupLobbyPlayer(player);
            return;
        }
        if (state == EventState.RUNNING || state == EventState.PAUSED) {
            PlayerTracker tracker = this.plugin.getPlayerTracker();
            UUID uuid = player.getUniqueId();
            if (tracker.isTracked(uuid)) {
                tracker.cancelDisconnectTimer(uuid);
                PlayerData data = tracker.getData(uuid);
                if (data != null && !data.isAlive()) {
                    data.setAlive(true);
                }
                tracker.removeSpectator(uuid);
                player.setGameMode(GameMode.SURVIVAL);
                if (this.plugin.getLootManager() != null) {
                    this.plugin.getLootManager().giveReviveLoot(player);
                }
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("match-player-joined").replace("{player}", player.getName()).replace("{alive}", String.valueOf(tracker.getAliveOnlineCount())));
                this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("match-join-self"));
                return;
            }
            boolean newJoinMatch = this.plugin.getConfig().getBoolean("event.new-join-match", true);
            if (newJoinMatch) {
                boolean added = tracker.tryAutoAdd(player);
                if (added) {
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                        Location safe = this.plugin.getCenterManager().getSafeCenter();
                        if (safe != null) {
                            player.teleport(safe);
                        }
                    }, 2L);
                    this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("match-player-joined").replace("{player}", player.getName()).replace("{alive}", String.valueOf(tracker.getAliveOnlineCount())));
                    this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("match-join-self"));
                    return;
                }
                return;
            }
            tracker.addSpectator(player.getUniqueId());
            player.setGameMode(GameMode.SPECTATOR);
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                Location safe = this.plugin.getCenterManager().getSafeCenter();
                if (safe != null) {
                    player.teleport(safe);
                }
            }, 2L);
            this.plugin.getMessageManager().sendRaw(player, "<gray>The match is already running. You are now spectating.</gray>");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        this.plugin.getScoreboardManager().removePlayer(uuid);
        if (this.plugin.getLobbyManager().isInLobby(uuid)) {
            this.plugin.getLobbyManager().leaveLobby(player);
        }
        EventState state = this.plugin.getEventManager().getState();
        if ((state == EventState.RUNNING || state == EventState.PAUSED) && this.plugin.getPlayerTracker().isTracked(uuid) && this.plugin.getPlayerTracker().isAlive(uuid)) {
            this.plugin.getPlayerTracker().handleDisconnect(uuid);
            this.plugin.getMessageManager().broadcastRaw("<gray>" + player.getName() + " left the match (data saved).</gray>");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerMove(PlayerMoveEvent event) {
        EventState state;
        Location to;
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!this.plugin.getLobbyManager().isEnabled() || !this.plugin.getLobbyManager().isInLobby(uuid) || (state = this.plugin.getEventManager().getState()) == EventState.RUNNING || state == EventState.PAUSED || (to = event.getTo()) == null) {
            return;
        }
        Location assigned = this.plugin.getLobbyManager().getPlayerLobbyLocation(uuid);
        if (assigned == null) {
            freezeXZ(event);
            return;
        }
        double dx = Math.abs(to.getX() - assigned.getX());
        double dz = Math.abs(to.getZ() - assigned.getZ());
        double dy = Math.abs(to.getY() - assigned.getY());
        if (dx > 1.5d || dz > 1.5d || dy > 1.5d) {
            Location from = event.getFrom();
            Location fixed = from.clone();
            fixed.setYaw(to.getYaw());
            fixed.setPitch(to.getPitch());
            if (dx > 5.0d || dz > 5.0d) {
                event.setTo(assigned);
            } else {
                event.setTo(fixed);
            }
            player.sendActionBar(MiniMessage.miniMessage().deserialize("<red><b>⚠ Stay on your platform! (3x3 area)</b></red>"));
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
        EventState state;
        if (this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(event.getPlayer().getUniqueId()) && (state = this.plugin.getEventManager().getState()) != EventState.RUNNING && state != EventState.PAUSED) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        EventState state;
        if (this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(event.getPlayer().getUniqueId()) && (state = this.plugin.getEventManager().getState()) != EventState.RUNNING && state != EventState.PAUSED) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPvP(EntityDamageByEntityEvent event) {
        EventState state;
        Player damager = event.getDamager();
        if (!(damager instanceof Player)) {
            return;
        }
        Player damager2 = damager;
        if ((event.getEntity() instanceof Player) && this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(damager2.getUniqueId()) && (state = this.plugin.getEventManager().getState()) != EventState.RUNNING && state != EventState.PAUSED) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFoodChange(FoodLevelChangeEvent event) {
        Player entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = entity;
            if (this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(player.getUniqueId())) {
                event.setFoodLevel(20);
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDamage(EntityDamageEvent event) {
        EventState state;
        Player entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = entity;
            if (this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(player.getUniqueId()) && (state = this.plugin.getEventManager().getState()) != EventState.RUNNING && state != EventState.PAUSED) {
                event.setCancelled(true);
                player.setHealth(Math.max(player.getHealth(), 20.0d));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (this.plugin.getLobbyManager().isEnabled()) {
            Item item = event.getEntity();
            Location loc = item.getLocation();
            for (UUID uuid : this.plugin.getLobbyManager().getLobbyPlayers()) {
                Location playerLoc = this.plugin.getLobbyManager().getPlayerLobbyLocation(uuid);
                if (playerLoc != null && loc.getWorld() != null && playerLoc.getWorld() != null && loc.getWorld().equals(playerLoc.getWorld()) && loc.distance(playerLoc) < 5.0d) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        EventState state;
        Player entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = entity;
            if (this.plugin.getLobbyManager().isEnabled() && this.plugin.getLobbyManager().isInLobby(player.getUniqueId()) && (state = this.plugin.getEventManager().getState()) != EventState.RUNNING && state != EventState.PAUSED) {
                event.setCancelled(true);
            }
        }
    }

    private void setupLobbyPlayer(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.getInventory().clear();
        player.getInventory().setArmorContents((ItemStack[]) null);
        player.setCustomName((String) null);
        player.setHealth(20.0d);
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        player.setFallDistance(0.0f);
        player.setExp(0.0f);
        player.setLevel(0);
        player.setAllowFlight(false);
        player.setFlying(false);
        if (this.plugin.getConfig().getBoolean("lobby.join-particle-effect", true)) {
            player.spawnParticle(Particle.PORTAL, player.getEyeLocation(), 30, 0.5d, 0.5d, 0.5d, 1.0d);
        }
    }
}
