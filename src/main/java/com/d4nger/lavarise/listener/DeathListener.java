package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.profile.PlayerProfile;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/DeathListener.class */
public class DeathListener implements Listener {
    private final DGLavaRise plugin;
    private static final String[] LAVA_DEATH_MESSAGES = {"{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was consumed by the rising lava!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>has been eliminated from the Tournament!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>couldn't outrun the rising flames!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>met their fiery demise!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>failed to survive the Lava Rise!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was swallowed by the molten tide!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>burned in the inferno below!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was claimed by the volcanic fury!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>couldn't escape the scorching heat!</gray>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>has fallen to the Lava Rise!</gray>"};
    private static final String[] PVP_DEATH_MESSAGES = {"{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was slain by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was eliminated by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>", "{prefix}<gradient:#FF4444:#FF0000>{player}</gradient> <gray>was knocked out by</gray> <gradient:#55FF55:#00CC00>{killer}</gradient>"};
    private static final String[] DEATH_TITLES = {"<b><gradient:#FF0000:#FF4400:#FF0000>ELIMINATED</gradient></b>", "<b><gradient:#FF0000:#CC0000:#FF0000>YOU DIED</gradient></b>", "<b><gradient:#FF4444:#FF0000:#CC0000>BURNED</gradient></b>"};
    private static final String[] DEATH_SUBTITLES = {"<gray>You have been eliminated from the tournament</gray>", "<gray>The lava has claimed you</gray>", "<gray>Better luck next time</gray>", "<gray>You fought bravely but fell</gray>"};
    private static final long KNOCKBACK_KILL_WINDOW_MS = 5000;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, UUID> lastAttacker = new ConcurrentHashMap();
    private final Map<UUID, Long> lastAttackTime = new ConcurrentHashMap();

    public DeathListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Player entity = event.getEntity();
        if (entity instanceof Player) {
            Player victim = entity;
            Player damager = event.getDamager();
            if (damager instanceof Player) {
                Player attacker = damager;
                if (this.plugin.getEventManager().isRunning() && this.plugin.getPlayerTracker().isTracked(victim.getUniqueId())) {
                    this.lastAttacker.put(victim.getUniqueId(), attacker.getUniqueId());
                    this.lastAttackTime.put(victim.getUniqueId(), Long.valueOf(System.currentTimeMillis()));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        EntityDamageByEntityEvent lastDamageCause;
        Player hitter;
        Player damager;
        Player victim = event.getEntity();
        if (this.plugin.getEventManager().isRunning() && this.plugin.getEventManager().getState() == EventState.RUNNING && !this.plugin.getPlayerTracker().isSpectator(victim.getUniqueId())) {
            if (!this.plugin.getPlayerTracker().isTracked(victim.getUniqueId())) {
                this.plugin.getPlayerTracker().addPlayer(victim);
            }
            if (this.plugin.getPlayerTracker().isAlive(victim.getUniqueId()) && (lastDamageCause = victim.getLastDamageCause()) != null) {
                EntityDamageEvent.DamageCause cause = lastDamageCause.getCause();
                boolean isLavaDeath = cause == EntityDamageEvent.DamageCause.LAVA || cause == EntityDamageEvent.DamageCause.FIRE || cause == EntityDamageEvent.DamageCause.FIRE_TICK || cause == EntityDamageEvent.DamageCause.HOT_FLOOR;
                boolean isPvPDeath = false;
                Player killer = victim.getKiller();
                if (killer != null && killer != victim) {
                    isPvPDeath = true;
                }
                if (!isPvPDeath && (lastDamageCause instanceof EntityDamageByEntityEvent)) {
                    EntityDamageByEntityEvent entityDamage = lastDamageCause;
                    Entity damager2 = entityDamage.getDamager();
                    if ((damager2 instanceof Player) && (damager = (Player) damager2) != victim) {
                        killer = damager;
                        isPvPDeath = true;
                    }
                }
                if (!isPvPDeath && !isLavaDeath) {
                    UUID lastHitter = this.lastAttacker.get(victim.getUniqueId());
                    Long hitTime = this.lastAttackTime.get(victim.getUniqueId());
                    if (lastHitter != null && hitTime != null && System.currentTimeMillis() - hitTime.longValue() <= KNOCKBACK_KILL_WINDOW_MS && (hitter = Bukkit.getPlayer(lastHitter)) != null && hitter.isOnline() && this.plugin.getPlayerTracker().isTracked(lastHitter) && this.plugin.getPlayerTracker().isAlive(lastHitter)) {
                        killer = hitter;
                        isPvPDeath = true;
                    }
                }
                this.lastAttacker.remove(victim.getUniqueId());
                this.lastAttackTime.remove(victim.getUniqueId());
                event.deathMessage((Component) null);
                this.plugin.getPlayerTracker().eliminatePlayer(victim.getUniqueId());
                if (isPvPDeath && killer != null) {
                    String deathMsg = getRandomPvPMessage(victim.getName(), killer.getName());
                    this.plugin.getMessageManager().broadcastRaw(deathMsg);
                } else {
                    String deathMsg2 = getRandomLavaMessage(victim.getName());
                    this.plugin.getMessageManager().broadcastRaw(deathMsg2);
                }
                this.plugin.getSoundManager().playGlobal("death");
                if (killer != null && killer != victim && this.plugin.getPlayerTracker().isTracked(killer.getUniqueId()) && this.plugin.getPlayerTracker().isAlive(killer.getUniqueId())) {
                    this.plugin.getEconomyManager().giveKillReward(killer);
                }
                int remaining = this.plugin.getPlayerTracker().getAliveOnlineCount();
                this.plugin.getMessageManager().broadcastRaw("{prefix}<gray>Players remaining:</gray> <white>" + remaining + "</white>");
                Location deathLocation = victim.getLocation().clone();
                Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                    if (victim.isOnline()) {
                        boolean banOnDeath = this.plugin.getConfig().getBoolean("death.ban-on-death", false);
                        if (banOnDeath) {
                            if (victim.isOp()) {
                                victim.setGameMode(GameMode.SPECTATOR);
                                this.plugin.getPlayerTracker().addSpectator(victim.getUniqueId());
                                Location spectatorLoc = deathLocation.clone().add(0.0d, 1.5d, 0.0d);
                                victim.teleport(spectatorLoc);
                                showDeathTitle(victim);
                                this.plugin.getMessageManager().sendRaw(victim, "<yellow>Ban-on-death is enabled, but OP players are moved to spectator instead.</yellow>");
                                return;
                            }
                            String banMessage = this.plugin.getConfig().getString("death.ban-kick-message", "<b><gradient:#FF0000:#CC0000>Eliminated from the Lava Rise Tournament!</gradient></b>");
                            String reason = ChatColor.stripColor(PlainTextComponentSerializer.plainText().serialize(this.mm.deserialize(banMessage)));
                            BanList<PlayerProfile> banList = Bukkit.getBanList(BanList.Type.PROFILE);
                            banList.addBan(victim.getPlayerProfile(), reason, (Date) null, "DG_LavaRise");
                            Component banComp = this.mm.deserialize(banMessage);
                            victim.kick(banComp);
                            return;
                        }
                        victim.setGameMode(GameMode.SPECTATOR);
                        this.plugin.getPlayerTracker().addSpectator(victim.getUniqueId());
                        Location spectatorLoc2 = deathLocation.clone().add(0.0d, 1.5d, 0.0d);
                        victim.teleport(spectatorLoc2);
                        showDeathTitle(victim);
                        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                            if (victim.isOnline()) {
                                this.plugin.getMessageManager().sendRaw(victim, "<gradient:#AAAAAA:#666666>You are now spectating the tournament.</gradient>");
                                this.plugin.getMessageManager().sendRaw(victim, "<gradient:#AAAAAA:#666666>Scroll wheel to switch between players.</gradient>");
                            }
                        }, 40L);
                    }
                }, 3L);
                this.plugin.getEventManager().checkWinner();
            }
        }
    }

    private String getRandomLavaMessage(String playerName) {
        int idx = ThreadLocalRandom.current().nextInt(LAVA_DEATH_MESSAGES.length);
        return LAVA_DEATH_MESSAGES[idx].replace("{player}", playerName);
    }

    private String getRandomPvPMessage(String victimName, String killerName) {
        int idx = ThreadLocalRandom.current().nextInt(PVP_DEATH_MESSAGES.length);
        return PVP_DEATH_MESSAGES[idx].replace("{player}", victimName).replace("{killer}", killerName);
    }

    private void showDeathTitle(Player player) {
        int titleIdx = ThreadLocalRandom.current().nextInt(DEATH_TITLES.length);
        int subIdx = ThreadLocalRandom.current().nextInt(DEATH_SUBTITLES.length);
        Component title = this.mm.deserialize(DEATH_TITLES[titleIdx]);
        Component subtitle = this.mm.deserialize(DEATH_SUBTITLES[subIdx]);
        Title deathTitle = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(300L), Duration.ofSeconds(3L), Duration.ofMillis(1000L)));
        player.showTitle(deathTitle);
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (player.isOnline()) {
                Component specTitle = this.mm.deserialize("<gradient:#AAAAAA:#CCCCCC:#AAAAAA>SPECTATOR MODE</gradient>");
                Component specSubtitle = this.mm.deserialize("<gradient:#888888:#AAAAAA>Watching the tournament...</gradient>");
                Title specTitleObj = Title.title(specTitle, specSubtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
                player.showTitle(specTitleObj);
            }
        }, 80L);
    }
}
