package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class DeathListener implements Listener {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    // Random lava death messages
    private static final String[] LAVA_DEATH_MESSAGES = {
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was consumed by the rising lava!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>has been eliminated from the Tournament!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>couldn't outrun the rising flames!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>met their fiery demise!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>failed to survive the Lava Rise!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was swallowed by the molten tide!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>burned in the inferno below!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was claimed by the volcanic fury!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>couldn't escape the scorching heat!</gray>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>has fallen to the Lava Rise!</gray>"
    };

    // Random PvP kill messages
    private static final String[] PVP_DEATH_MESSAGES = {
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was slain by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was eliminated by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>",
            "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was knocked out by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>"
    };

    // Death titles
    private static final String[] DEATH_TITLES = {
            "<b><gradient:#FF0000:#FF4400:#FF0000>ELIMINATED</gradient></b>",
            "<b><gradient:#FF0000:#CC0000:#FF0000>YOU DIED</gradient></b>",
            "<b><gradient:#FF4444:#FF0000:#CC0000>BURNED</gradient></b>"
    };

    private static final String[] DEATH_SUBTITLES = {
            "<gray>You have been eliminated from the tournament</gray>",
            "<gray>The lava has claimed you</gray>",
            "<gray>Better luck next time</gray>",
            "<gray>You fought bravely but fell</gray>"
    };

    // Tracks last player attacker for knockback kill detection (5 second window)
    private final Map<UUID, UUID> lastAttacker = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastAttackTime = new ConcurrentHashMap<>();
    private static final long KNOCKBACK_KILL_WINDOW_MS = 5000L;

    public DeathListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!plugin.getEventManager().isRunning()) return;
        if (!plugin.getPlayerTracker().isTracked(victim.getUniqueId())) return;

        lastAttacker.put(victim.getUniqueId(), attacker.getUniqueId());
        lastAttackTime.put(victim.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        // Only process during active event
        if (!plugin.getEventManager().isRunning()) return;
        if (plugin.getEventManager().getState() != EventState.RUNNING) return;

        // Skip if already a spectator
        if (plugin.getPlayerTracker().isSpectator(victim.getUniqueId())) return;

        // If not tracked yet but event is running, auto-add them
        if (!plugin.getPlayerTracker().isTracked(victim.getUniqueId())) {
            plugin.getPlayerTracker().addPlayer(victim);
        }

        // Skip if already marked dead
        if (!plugin.getPlayerTracker().isAlive(victim.getUniqueId())) return;

        // Get damage cause
        EntityDamageEvent lastDamage = victim.getLastDamageCause();
        if (lastDamage == null) return;

        EntityDamageEvent.DamageCause cause = lastDamage.getCause();

        boolean isLavaDeath = (cause == EntityDamageEvent.DamageCause.LAVA ||
                cause == EntityDamageEvent.DamageCause.FIRE ||
                cause == EntityDamageEvent.DamageCause.FIRE_TICK ||
                cause == EntityDamageEvent.DamageCause.HOT_FLOOR);

        boolean isPvPDeath = false;
        Player killer = victim.getKiller();

        if (killer != null && killer != victim) {
            isPvPDeath = true;
        }

        if (!isPvPDeath && lastDamage instanceof EntityDamageByEntityEvent entityDamage) {
            if (entityDamage.getDamager() instanceof Player damager && damager != victim) {
                killer = damager;
                isPvPDeath = true;
            }
        }

        // Knockback kill: died from fall/void/etc but last hit was a player within window
        if (!isPvPDeath && !isLavaDeath) {
            UUID lastHitter = lastAttacker.get(victim.getUniqueId());
            Long hitTime = lastAttackTime.get(victim.getUniqueId());
            if (lastHitter != null && hitTime != null
                    && (System.currentTimeMillis() - hitTime) <= KNOCKBACK_KILL_WINDOW_MS) {
                Player hitter = Bukkit.getPlayer(lastHitter);
                if (hitter != null && hitter.isOnline()
                        && plugin.getPlayerTracker().isTracked(lastHitter)
                        && plugin.getPlayerTracker().isAlive(lastHitter)) {
                    killer = hitter;
                    isPvPDeath = true;
                }
            }
        }

        // Clean up attacker tracking
        lastAttacker.remove(victim.getUniqueId());
        lastAttackTime.remove(victim.getUniqueId());

        // ═══ SUPPRESS VANILLA DEATH MESSAGE ═══
        event.deathMessage(null);

        // ═══ ELIMINATE PLAYER ═══
        plugin.getPlayerTracker().eliminatePlayer(victim.getUniqueId());

        // ═══ BROADCAST DEATH MESSAGE ═══
        if (isPvPDeath && killer != null) {
            // PvP death message
            String deathMsg = getRandomPvPMessage(victim.getName(), killer.getName());
            plugin.getMessageManager().broadcastRaw(deathMsg);
        } else {
            // Lava death message
            String deathMsg = getRandomLavaMessage(victim.getName());
            plugin.getMessageManager().broadcastRaw(deathMsg);
        }

        // ═══ DEATH SOUND ═══
        plugin.getSoundManager().playGlobal("death");

        // ═══ GIVE KILL REWARD TO KILLER ═══
        if (killer != null && killer != victim) {
            if (plugin.getPlayerTracker().isTracked(killer.getUniqueId()) &&
                    plugin.getPlayerTracker().isAlive(killer.getUniqueId())) {
                plugin.getEconomyManager().giveKillReward(killer);
            }
        }

        // ═══ ALIVE COUNT ═══
        int remaining = plugin.getPlayerTracker().getAliveOnlineCount();
        plugin.getMessageManager().broadcastRaw(
                "{prefix}<gray>Players remaining:</gray> <white>" + remaining + "</white>");

        // ═══ POST-DEATH HANDLING ═══
        final org.bukkit.Location deathLocation = victim.getLocation().clone();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!victim.isOnline()) return;

            boolean banOnDeath = plugin.getConfig().getBoolean("death.ban-on-death", false);

            if (banOnDeath) {
                String banMessage = plugin.getConfig().getString("death.ban-kick-message",
                        "<b><gradient:#FF0000:#CC0000>Eliminated from the Lava Rise Tournament!</gradient></b>");
                Component banComp = mm.deserialize(banMessage);
                victim.kick(banComp);
            } else {
                // Set spectator FIRST, then teleport to death location in same world
                victim.setGameMode(GameMode.SPECTATOR);
                plugin.getPlayerTracker().addSpectator(victim.getUniqueId());

                // Teleport to death location (same world, slightly above to avoid suffocation)
                org.bukkit.Location spectatorLoc = deathLocation.clone().add(0, 1.5, 0);
                victim.teleport(spectatorLoc);

                showDeathTitle(victim);

                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!victim.isOnline()) return;
                    plugin.getMessageManager().sendRaw(victim,
                            "<gradient:#AAAAAA:#666666>You are now spectating the tournament.</gradient>");
                    plugin.getMessageManager().sendRaw(victim,
                            "<gradient:#AAAAAA:#666666>Scroll wheel to switch between players.</gradient>");
                }, 40L);
            }
        }, 3L);

        // ═══ CHECK WINNER ═══
        plugin.getEventManager().checkWinner();
    }

    /**
     * Get random lava death message
     */
    private String getRandomLavaMessage(String playerName) {
        int idx = ThreadLocalRandom.current().nextInt(LAVA_DEATH_MESSAGES.length);
        return LAVA_DEATH_MESSAGES[idx].replace("{player}", playerName);
    }

    /**
     * Get random PvP death message
     */
    private String getRandomPvPMessage(String victimName, String killerName) {
        int idx = ThreadLocalRandom.current().nextInt(PVP_DEATH_MESSAGES.length);
        return PVP_DEATH_MESSAGES[idx]
                .replace("{player}", victimName)
                .replace("{killer}", killerName);
    }

    /**
     * Show cinematic death title to eliminated player
     */
    private void showDeathTitle(Player player) {
        int titleIdx = ThreadLocalRandom.current().nextInt(DEATH_TITLES.length);
        int subIdx = ThreadLocalRandom.current().nextInt(DEATH_SUBTITLES.length);

        Component title = mm.deserialize(DEATH_TITLES[titleIdx]);
        Component subtitle = mm.deserialize(DEATH_SUBTITLES[subIdx]);

        Title deathTitle = Title.title(title, subtitle,
                Title.Times.times(
                        Duration.ofMillis(300),
                        Duration.ofSeconds(3),
                        Duration.ofMillis(1000)));

        player.showTitle(deathTitle);

        // Second title after 4 seconds
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            Component specTitle = mm.deserialize(
                    "<gradient:#AAAAAA:#CCCCCC:#AAAAAA>SPECTATOR MODE</gradient>");
            Component specSubtitle = mm.deserialize(
                    "<gradient:#888888:#AAAAAA>Watching the tournament...</gradient>");

            Title specTitleObj = Title.title(specTitle, specSubtitle,
                    Title.Times.times(
                            Duration.ofMillis(500),
                            Duration.ofSeconds(2),
                            Duration.ofMillis(500)));

            player.showTitle(specTitleObj);
        }, 80L);
    }
}