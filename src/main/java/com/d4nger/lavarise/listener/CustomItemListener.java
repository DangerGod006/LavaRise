package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import com.d4nger.lavarise.loot.CustomItemManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

public class CustomItemListener implements Listener {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    private final Map<UUID, Long> grappleCooldown = new HashMap<>();
    private final Map<UUID, Long> speedCooldown   = new HashMap<>();

    private static final org.bukkit.NamespacedKey GRAPPLE_USES_KEY =
            new org.bukkit.NamespacedKey("lavarise", "grapple_uses");
    private static final int GRAPPLE_MAX_USES = 5;

    // Wind-charge style fall damage: track launch Y + launch timestamp for timeout
    private final Map<UUID, Double> grappleLaunchY    = new HashMap<>();
    private final Map<UUID, Long>   grappleLaunchTime = new HashMap<>();
    private static final long GRAPPLE_TRACK_MS = 12000L; // clear after 12s max

    public CustomItemListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) return;

        EventState state = plugin.getEventManager().getState();
        if (state != EventState.RUNNING && state != EventState.PAUSED) return;
        if (!plugin.getPlayerTracker().isAlive(player.getUniqueId())) return;

        if (CustomItemManager.isBridge(plugin, item)) {
            event.setCancelled(true);
            if (isUsable("bridge")) placeBridgeAnimated(player, item);
            else plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
        } else if (CustomItemManager.isPlatform(plugin, item)) {
            event.setCancelled(true);
            if (isUsable("platform")) placePlatformAnimated(player, item);
            else plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
        } else if (CustomItemManager.isGrapple(plugin, item)) {
            event.setCancelled(true);
            if (isUsable("grapple")) useGrapple(player, item);
            else plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
        } else if (CustomItemManager.isSpeedBoost(plugin, item)) {
            event.setCancelled(true);
            if (isUsable("speedboost")) useSpeedBoost(player, item);
            else plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
        }
    }

    // ─── Bridge ───────────────────────────────────────────────────

    private void placeBridgeAnimated(Player player, ItemStack item) {
        Location loc = player.getLocation();
        Vector dir = loc.getDirection().setY(0).normalize();
        int baseY = (int) Math.floor(loc.getY());
        
        // Check build height limit (world max - 3)
        World world = loc.getWorld();
        if (world == null) return;
        int maxHeight = world.getMaxHeight() - 3;
        if (baseY >= maxHeight) {
            plugin.getMessageManager().sendRaw(player, "<red>⚠ Cannot place bridge here! Too high (max: " + maxHeight + ")</red>");
            return;
        }

        List<Block> toPlace = new ArrayList<>();
        for (int i = 1; i <= 16; i++) {
            Location blockLoc = loc.clone().add(dir.clone().multiply(i));
            blockLoc.setY(baseY);
            Block block = blockLoc.getBlock();
            if (!block.getType().isSolid()) toPlace.add(block);
        }

        if (toPlace.isEmpty()) {
            plugin.getMessageManager().sendRaw(player, "<gray>No space to place bridge!</gray>");
            return;
        }

        consumeItem(player, item);

        for (int i = 0; i < toPlace.size(); i++) {
            final Block block = toPlace.get(i);
            final boolean isLast = (i == toPlace.size() - 1);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (block.getType().isSolid()) return;
                block.setType(Material.AMETHYST_BLOCK, false);
                Location center = block.getLocation().add(0.5, 1.0, 0.5);
                block.getWorld().spawnParticle(Particle.END_ROD, center, 6, 0.2, 0.2, 0.2, 0.05);
                block.getWorld().spawnParticle(Particle.WITCH, center, 4, 0.2, 0.2, 0.2, 0);
                block.getWorld().playSound(center, Sound.BLOCK_AMETHYST_BLOCK_PLACE, 0.6f, 1.1f);
                if (isLast) {
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.3f);
                    plugin.getMessageManager().sendRaw(player,
                            "<gradient:#AA00FF:#FF55FF><b>\u26a1 \u0299\u0280\u026a\u1d05\u0262\u1d07 \u1d05\u1d07\u1d18\u029f\u1d0f\u028f\u1d07\u1d05!</b></gradient> " +
                            "<gray>" + toPlace.size() + " blocks placed ahead.</gray>");
                }
            }, (long) i * 3L);
        }
    }

    // ─── Platform ─────────────────────────────────────────────────

    private void placePlatformAnimated(Player player, ItemStack item) {
        Location loc = player.getLocation();
        int cx = (int) Math.floor(loc.getX());
        int y  = (int) Math.floor(loc.getY()) - 1;
        int cz = (int) Math.floor(loc.getZ());
        World world = loc.getWorld();
        
        if (world == null) return;
        
        // Check build height limit (world max - 3)
        int maxHeight = world.getMaxHeight() - 3;
        if (y >= maxHeight) {
            plugin.getMessageManager().sendRaw(player, "<red>⚠ Cannot place platform here! Too high (max: " + maxHeight + ")</red>");
            return;
        }

        List<int[]> order = new ArrayList<>();
        order.add(new int[]{0, 0});
        for (int r = 1; r <= 2; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r || Math.abs(dz) == r)
                        order.add(new int[]{dx, dz});
                }
            }
        }

        List<int[]> toPlace = new ArrayList<>();
        for (int[] off : order) {
            Block b = world.getBlockAt(cx + off[0], y, cz + off[1]);
            if (!b.getType().isSolid()) toPlace.add(new int[]{cx + off[0], cz + off[1]});
        }

        if (toPlace.isEmpty()) {
            plugin.getMessageManager().sendRaw(player, "<gray>No space to place platform!</gray>");
            return;
        }

        consumeItem(player, item);

        for (int i = 0; i < toPlace.size(); i++) {
            final int[] pos = toPlace.get(i);
            final boolean isLast = (i == toPlace.size() - 1);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Block block = world.getBlockAt(pos[0], y, pos[1]);
                if (block.getType().isSolid()) return;
                block.setType(Material.OBSIDIAN, false);
                Location center = block.getLocation().add(0.5, 1.0, 0.5);
                world.spawnParticle(Particle.LAVA, center, 3, 0.2, 0.1, 0.2, 0);
                world.spawnParticle(Particle.SMOKE, center, 4, 0.2, 0.1, 0.2, 0.02);
                world.playSound(center, Sound.BLOCK_STONE_PLACE, 0.5f, 0.8f);
                if (isLast) {
                    world.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.4f, 1.5f);
                    world.spawnParticle(Particle.EXPLOSION, player.getLocation().add(0, 1, 0), 1, 0, 0, 0, 0);
                    plugin.getMessageManager().sendRaw(player,
                            "<gradient:#330033:#AA00FF><b>\uD83D\uDEE1 \u029f\u1d00\u1d20\u1d00 \u1d18\u029f\u1d00\u1d1b\u1d0f\u0280\u1d0d \u1d05\u1d07\u1d18\u029f\u1d0f\u028f\u1d07\u1d05!</b></gradient> " +
                            "<gray>5x5 obsidian below you.</gray>");
                }
            }, (long) i * 2L);
        }
    }

    // ─── Grapple fall damage (wind-charge style) ──────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (!(event.getEntity() instanceof Player player)) return;

        UUID uid = player.getUniqueId();
        Double launchY = grappleLaunchY.get(uid);
        if (launchY == null) return;

        // Timeout: if 8s passed since launch, treat as normal fall
        Long launchTime = grappleLaunchTime.get(uid);
        if (launchTime == null || System.currentTimeMillis() - launchTime > GRAPPLE_TRACK_MS) {
            grappleLaunchY.remove(uid);
            grappleLaunchTime.remove(uid);
            return; // normal fall damage
        }

        double currentY = player.getLocation().getY();
        double fallBelow = launchY - currentY; // positive = below launch, negative/0 = at/above

        // Always clear after landing regardless of result
        grappleLaunchY.remove(uid);
        grappleLaunchTime.remove(uid);

        if (fallBelow <= 3.0) {
            // At/above launch point OR within 3 blocks below — no damage
            event.setCancelled(true);
        } else {
            // More than 3 blocks below launch — 70% reduced damage
            event.setDamage(event.getDamage() * 0.30);
        }
    }

    // ─── Grapple Hook ─────────────────────────────────────────────

    private void useGrapple(Player player, ItemStack item) {
        long now = System.currentTimeMillis();
        Long expire = grappleCooldown.get(player.getUniqueId());
        if (expire != null && now < expire) {
            long left = (expire - now) / 1000 + 1;
            plugin.getMessageManager().sendRaw(player,
                    "<gradient:#FF6600:#FFAA00><b>\u23f3 \u0262\u0280\u1d00\u1d18\u1d18\u029f\u1d07 \u1d04\u1d0f\u1d0f\u029f\u1d05\u1d0f\u1d21\u0274:</b></gradient> <yellow>" + left + "s</yellow>");
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        int usesLeft = meta.getPersistentDataContainer()
                .getOrDefault(GRAPPLE_USES_KEY, org.bukkit.persistence.PersistentDataType.INTEGER, GRAPPLE_MAX_USES);

        if (usesLeft <= 0) {
            plugin.getMessageManager().sendRaw(player, "<red>Grapple hook is broken!</red>");
            consumeItem(player, item);
            return;
        }

        grappleCooldown.put(player.getUniqueId(), now + 3000L);
        usesLeft--;
        meta.getPersistentDataContainer().set(GRAPPLE_USES_KEY,
                org.bukkit.persistence.PersistentDataType.INTEGER, usesLeft);

        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(mm.deserialize("<!italic><gold>\u25b8 <gray>Right-click to launch yourself</gray>"));
        lore.add(mm.deserialize("<!italic>  <yellow>in your look direction</yellow>"));
        lore.add(mm.deserialize("<!italic><gold>\u25b8 <yellow>3s cooldown</yellow>"));
        lore.add(mm.deserialize("<!italic>"));
        String usesColor = usesLeft > 2 ? "<green>" : usesLeft > 0 ? "<yellow>" : "<red>";
        String usesEnd   = usesLeft > 2 ? "green"   : usesLeft > 0 ? "yellow"   : "red";
        lore.add(mm.deserialize("<!italic><gray>Uses: " + usesColor + usesLeft + "</" + usesEnd + ">/<white>" + GRAPPLE_MAX_USES + "</white>"));
        lore.add(mm.deserialize("<!italic><dark_gray>\u1d04\u1d1c\ua731\u1d1b\u1d0f\u1d0d \u029f\u1d00\u1d21\u1d00 \u0280\u026a\ua731\u1d07 \u026a\u1d1b\u1d07\u1d0d"));
        meta.lore(lore);
        item.setItemMeta(meta);

        // Store launch Y + time — wind charge style fall damage
        double launchY = player.getLocation().getY();
        grappleLaunchY.put(player.getUniqueId(), launchY);
        grappleLaunchTime.put(player.getUniqueId(), System.currentTimeMillis());
        player.setFallDistance(0f);

        Vector vel = player.getLocation().getDirection().multiply(2.2).setY(
                Math.max(player.getLocation().getDirection().getY() * 2.2, 0.6));
        player.setVelocity(vel);

        Location from = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.FIREWORK, from, 20, 0.3, 0.3, 0.3, 0.1);
        player.getWorld().spawnParticle(Particle.END_ROD, from, 8, 0.1, 0.1, 0.1, 0.2);
        player.playSound(from, Sound.ENTITY_FISHING_BOBBER_THROW, 1.0f, 0.6f);
        player.playSound(from, Sound.ENTITY_ARROW_SHOOT, 0.6f, 1.4f);

        // Spiderman trail
        final int[] trailTick = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, trailTask -> {
            trailTick[0]++;
            if (trailTick[0] > 30 || !player.isOnline()) { trailTask.cancel(); return; }
            Location pLoc = player.getLocation().add(0, 1, 0);
            player.getWorld().spawnParticle(Particle.END_ROD, pLoc, 3, 0.05, 0.05, 0.05, 0.0);
            player.getWorld().spawnParticle(Particle.FLAME, pLoc, 2, 0.1, 0.1, 0.1, 0.01);
        }, 1L, 1L);

        if (usesLeft == 0) {
            plugin.getMessageManager().sendRaw(player,
                    "<gradient:#FF6600:#FFAA00><b>\uD83E\uDE9D \u0262\u0280\u1d00\u1d18\u1d18\u029f\u1d07 \u029f\u1d00\u1d1c\u0274\u1d04\u029c\u1d07\u1d05!</b></gradient> " +
                    "<red><b>Last use! Item will break.</b></red>");
            Bukkit.getScheduler().runTaskLater(plugin, () -> consumeItem(player, item), 1L);
        } else {
            plugin.getMessageManager().sendRaw(player,
                    "<gradient:#FF6600:#FFAA00><b>\uD83E\uDE9D \u0262\u0280\u1d00\u1d18\u1d18\u029f\u1d07 \u029f\u1d00\u1d1c\u0274\u1d04\u029c\u1d07\u1d05!</b></gradient> " +
                    "<gray>Uses left: <yellow>" + usesLeft + "</yellow></gray>");
        }
    }

    // ─── Speed Boost ──────────────────────────────────────────────

    private void useSpeedBoost(Player player, ItemStack item) {
        long now = System.currentTimeMillis();
        Long expire = speedCooldown.get(player.getUniqueId());
        if (expire != null && now < expire) {
            long left = (expire - now) / 1000 + 1;
            plugin.getMessageManager().sendRaw(player,
                    "<gradient:#00FFAA:#00FF55><b>\u23f3 \ua731\u1d18\u1d07\u1d07\u1d05 \u1d04\u1d0f\u1d0f\u029f\u1d05\u1d0f\u1d21\u0274:</b></gradient> <yellow>" + left + "s</yellow>");
            return;
        }

        speedCooldown.put(player.getUniqueId(), now + 15000L);
        consumeItem(player, item);

        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1, false, true, true));

        Location loc = player.getLocation().add(0, 1, 0);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 20, 0.4, 0.5, 0.4, 0);
        player.getWorld().spawnParticle(Particle.END_ROD, loc, 10, 0.3, 0.3, 0.3, 0.05);
        player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.8f);

        plugin.getMessageManager().sendRaw(player,
                "<gradient:#00FFAA:#00FF55><b>\u26a1 \ua731\u1d18\u1d07\u1d07\u1d05 \u0299\u1d0f\u1d0f\ua731\u1d1b!</b></gradient> " +
                "<gray>Speed II for 10 seconds!</gray>");
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private boolean isUsable(String key) {
        String state = plugin.getLootConfig().getString("custom-items." + key + ".state", "enabled");
        return "enabled".equalsIgnoreCase(state);
    }

    private void consumeItem(Player player, ItemStack item) {
        if (item.getAmount() > 1) item.setAmount(item.getAmount() - 1);
        else player.getInventory().setItemInMainHand(null);
    }
}
