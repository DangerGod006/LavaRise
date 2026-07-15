package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/LavaProtectionListener.class */
public class LavaProtectionListener implements Listener {
    private final DGLavaRise plugin;

    public LavaProtectionListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    private boolean isMatchRunning() {
        EventState state = this.plugin.getEventManager().getState();
        return state == EventState.RUNNING || state == EventState.PAUSED;
    }

    private boolean isFireResistanceBlocked() {
        return this.plugin.getConfig().getBoolean("lava.block-fire-resistance", true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLavaDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = (Player) entity;
            if (isMatchRunning() && this.plugin.getPlayerTracker().isAlive(player.getUniqueId())) {
                EntityDamageEvent.DamageCause cause = event.getCause();
                if (cause == EntityDamageEvent.DamageCause.LAVA) {
                    event.setDamage(event.getDamage() * 2.0d);
                    if (isFireResistanceBlocked()) {
                        removeFireResistance(player);
                        return;
                    }
                    return;
                }
                boolean isOtherFire = cause == EntityDamageEvent.DamageCause.FIRE || cause == EntityDamageEvent.DamageCause.FIRE_TICK || cause == EntityDamageEvent.DamageCause.HOT_FLOOR;
                if (isOtherFire && isFireResistanceBlocked()) {
                    removeFireResistance(player);
                }
            }
        }
    }

    /* JADX WARN: Type inference failed for: r0v16, types: [com.d4nger.lavarise.listener.LavaProtectionListener$1] */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemConsume(PlayerItemConsumeEvent event) {
        if (isMatchRunning() && isFireResistanceBlocked()) {
            final CommandSender player = event.getPlayer();
            if (this.plugin.getPlayerTracker().isAlive(player.getUniqueId())) {
                ItemStack item = event.getItem();
                Material type = item.getType();
                if (type == Material.ENCHANTED_GOLDEN_APPLE) {
                    event.setCancelled(true);
                    this.plugin.getMessageManager().sendRaw(player, "<red><b>Enchanted Golden Apples are banned!</b></red> <gray>Fire resistance is not allowed in Lava Rise!</gray>");
                } else if (type == Material.GOLDEN_APPLE) {
                    new BukkitRunnable(this) { // from class: com.d4nger.lavarise.listener.LavaProtectionListener.1
                        final /* synthetic */ LavaProtectionListener this$0;

                        {
                            this.this$0 = this;
                        }

                        public void run() {
                            if (player.isOnline()) {
                                this.this$0.removeFireResistance(player);
                            }
                        }
                    }.runTaskLater(this.plugin, 1L);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionEffect(EntityPotionEffectEvent event) {
        CommandSender entity = event.getEntity();
        if (entity instanceof Player) {
            CommandSender commandSender = (Player) entity;
            if (isMatchRunning() && isFireResistanceBlocked() && this.plugin.getPlayerTracker().isAlive(commandSender.getUniqueId()) && event.getNewEffect() != null && event.getNewEffect().getType().equals(PotionEffectType.FIRE_RESISTANCE)) {
                event.setCancelled(true);
                this.plugin.getMessageManager().sendRaw(commandSender, "<red>Fire Resistance is blocked during Lava Rise!</red>");
            }
        }
    }

    private void removeFireResistance(Player player) {
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityCombustByEntity(EntityCombustByEntityEvent event) {
        if ((event.getEntity() instanceof Player) && isMatchRunning() && event.getDuration() > 4.0f) {
            event.setDuration(4);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityCombustByBlock(EntityCombustByBlockEvent event) {
        if ((event.getEntity() instanceof Player) && isMatchRunning() && event.getDuration() > 4.0f) {
            event.setDuration(4);
        }
    }
}
