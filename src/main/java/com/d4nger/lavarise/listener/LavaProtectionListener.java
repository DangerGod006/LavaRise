package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class LavaProtectionListener implements Listener {

    private final DGLavaRise plugin;

    public LavaProtectionListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    private boolean isMatchRunning() {
        EventState state = plugin.getEventManager().getState();
        return state == EventState.RUNNING || state == EventState.PAUSED;
    }

    private boolean isFireResistanceBlocked() {
        return plugin.getConfig().getBoolean("lava.block-fire-resistance", true);
    }

    // ─── Extra lava damage + fire resistance removal ───────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLavaDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!isMatchRunning()) return;
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        EntityDamageEvent.DamageCause cause = event.getCause();

        // 2x damage ONLY from actual lava contact (rising lava)
        if (cause == EntityDamageEvent.DamageCause.LAVA) {
            event.setDamage(event.getDamage() * 2.0);
            if (isFireResistanceBlocked()) removeFireResistance(player);
            return;
        }

        // FIRE / FIRE_TICK / HOT_FLOOR — normal vanilla damage (player-set fire, fire spread)
        // Just remove fire resistance if blocked, no damage multiplier
        boolean isOtherFire = cause == EntityDamageEvent.DamageCause.FIRE
                || cause == EntityDamageEvent.DamageCause.FIRE_TICK
                || cause == EntityDamageEvent.DamageCause.HOT_FLOOR;
        if (!isOtherFire) return;

        if (isFireResistanceBlocked()) removeFireResistance(player);
    }

    // ─── Block fire resistance from potions/items ──────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onItemConsume(PlayerItemConsumeEvent event) {
        if (!isMatchRunning()) return;
        if (!isFireResistanceBlocked()) return;
        Player player = event.getPlayer();
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        ItemStack item = event.getItem();
        Material type = item.getType();

        if (type == Material.ENCHANTED_GOLDEN_APPLE) {
            event.setCancelled(true);
            plugin.getMessageManager().sendRaw(player,
                    "<red><b>Enchanted Golden Apples are banned!</b></red> <gray>Fire resistance is not allowed in Lava Rise!</gray>");
            return;
        }

        if (type == Material.GOLDEN_APPLE) {
            new BukkitRunnable() {
                @Override public void run() {
                    if (player.isOnline()) removeFireResistance(player);
                }
            }.runTaskLater(plugin, 1L);
        }
    }

    // ─── Remove fire resistance from potions ──────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotionEffect(org.bukkit.event.entity.EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!isMatchRunning()) return;
        if (!isFireResistanceBlocked()) return;
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        if (event.getNewEffect() == null) return;
        if (event.getNewEffect().getType().equals(PotionEffectType.FIRE_RESISTANCE)) {
            event.setCancelled(true);
            plugin.getMessageManager().sendRaw(player,
                    "<red>Fire Resistance is blocked during Lava Rise!</red>");
        }
    }

    private void removeFireResistance(Player player) {
        player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
    }

    // ─── Player-caused fire: cap burn time so it's not permanent ──────
    // Flint&steel, fire charge, lava bucket fire — cap at 4 seconds max

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityCombustByEntity(EntityCombustByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!isMatchRunning()) return;
        if (event.getDuration() > 4) event.setDuration(4);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityCombustByBlock(EntityCombustByBlockEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!isMatchRunning()) return;
        if (event.getDuration() > 4) event.setDuration(4);
    }
}
