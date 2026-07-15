package com.d4nger.lavarise.listener;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.event.EventState;
import com.d4nger.lavarise.loot.CustomItemManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/listener/CustomItemListener.class */
public class CustomItemListener implements Listener {
    private final DGLavaRise plugin;
    private static final NamespacedKey GRAPPLE_USES_KEY = new NamespacedKey("lavarise", "grapple_uses");
    private static final int GRAPPLE_MAX_USES = 5;
    private static final long GRAPPLE_TRACK_MS = 12000;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Map<UUID, Long> grappleCooldown = new HashMap();
    private final Map<UUID, Long> speedCooldown = new HashMap();
    private final Map<UUID, Long> clutchCooldown = new HashMap();
    private final Map<UUID, Double> grappleLaunchY = new HashMap();
    private final Map<UUID, Long> grappleLaunchTime = new HashMap();

    public CustomItemListener(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            CommandSender player = event.getPlayer();
            ItemStack item = event.getItem();
            if (item == null) {
                return;
            }
            EventState state = this.plugin.getEventManager().getState();
            if ((state == EventState.RUNNING || state == EventState.PAUSED) && this.plugin.getPlayerTracker().isAlive(player.getUniqueId())) {
                if (CustomItemManager.isBridge(this.plugin, item)) {
                    event.setCancelled(true);
                    if (!isUsable("bridge")) {
                        this.plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
                        return;
                    } else {
                        placeBridgeAnimated(player, item);
                        return;
                    }
                }
                if (CustomItemManager.isPlatform(this.plugin, item)) {
                    event.setCancelled(true);
                    if (!isUsable("platform")) {
                        this.plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
                        return;
                    } else {
                        placePlatformAnimated(player, item);
                        return;
                    }
                }
                if (CustomItemManager.isGrapple(this.plugin, item)) {
                    event.setCancelled(true);
                    if (!isUsable("grapple")) {
                        this.plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
                        return;
                    } else {
                        useGrapple(player, item);
                        return;
                    }
                }
                if (CustomItemManager.isSpeedBoost(this.plugin, item)) {
                    event.setCancelled(true);
                    if (!isUsable("speedboost")) {
                        this.plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
                        return;
                    } else {
                        useSpeedBoost(player, item);
                        return;
                    }
                }
                if (CustomItemManager.isClutchTotem(this.plugin, item)) {
                    event.setCancelled(true);
                    if (!isUsable("clutchtotem")) {
                        this.plugin.getMessageManager().sendRaw(player, "<red>This item is disabled!</red>");
                    } else {
                        useClutchTotem(player, item);
                    }
                }
            }
        }
    }

    private void placeBridgeAnimated(Player player, ItemStack item) {
        Location loc = player.getLocation();
        Vector dir = loc.getDirection().setY(0).normalize();
        int baseY = (int) Math.floor(loc.getY());
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        int maxHeight = world.getMaxHeight() - 3;
        if (baseY >= maxHeight) {
            this.plugin.getMessageManager().sendRaw(player, "<red>⚠ Cannot place bridge here! Too high (max: " + maxHeight + ")</red>");
            return;
        }
        List<Block> toPlace = new ArrayList<>();
        for (int i = 1; i <= 16; i++) {
            Location blockLoc = loc.clone().add(dir.clone().multiply(i));
            blockLoc.setY(baseY);
            Block block = blockLoc.getBlock();
            if (!block.getType().isSolid()) {
                toPlace.add(block);
            }
        }
        if (toPlace.isEmpty()) {
            this.plugin.getMessageManager().sendRaw(player, "<gray>No space to place bridge!</gray>");
            return;
        }
        consumeItem(player, item);
        int i2 = 0;
        while (i2 < toPlace.size()) {
            Block block2 = toPlace.get(i2);
            boolean isLast = i2 == toPlace.size() - 1;
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                if (block2.getType().isSolid()) {
                    return;
                }
                block2.setType(Material.AMETHYST_BLOCK, false);
                Location center = block2.getLocation().add(0.5d, 1.0d, 0.5d);
                block2.getWorld().spawnParticle(Particle.END_ROD, center, 6, 0.2d, 0.2d, 0.2d, 0.05d);
                block2.getWorld().spawnParticle(Particle.WITCH, center, 4, 0.2d, 0.2d, 0.2d, 0.0d);
                block2.getWorld().playSound(center, Sound.BLOCK_AMETHYST_BLOCK_PLACE, 0.6f, 1.1f);
                if (isLast) {
                    player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.3f);
                    this.plugin.getMessageManager().sendRaw(player, "<gradient:#AA00FF:#FF55FF><b>⚡ Bridge deployed!</b></gradient> <gray>" + toPlace.size() + " blocks placed ahead.</gray>");
                }
            }, ((long) i2) * 3);
            i2++;
        }
    }

    private void placePlatformAnimated(Player player, ItemStack item) {
        Location loc = player.getLocation();
        int cx = (int) Math.floor(loc.getX());
        int y = ((int) Math.floor(loc.getY())) - 1;
        int cz = (int) Math.floor(loc.getZ());
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        int maxHeight = world.getMaxHeight() - 3;
        if (y >= maxHeight) {
            this.plugin.getMessageManager().sendRaw(player, "<red>⚠ Cannot place platform here! Too high (max: " + maxHeight + ")</red>");
            return;
        }
        List<int[]> order = new ArrayList<>();
        order.add(new int[]{0, 0});
        for (int r = 1; r <= 2; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) == r || Math.abs(dz) == r) {
                        order.add(new int[]{dx, dz});
                    }
                }
            }
        }
        List<int[]> toPlace = new ArrayList<>();
        for (int[] off : order) {
            Block b = world.getBlockAt(cx + off[0], y, cz + off[1]);
            if (!b.getType().isSolid()) {
                toPlace.add(new int[]{cx + off[0], cz + off[1]});
            }
        }
        if (toPlace.isEmpty()) {
            this.plugin.getMessageManager().sendRaw(player, "<gray>No space to place platform!</gray>");
            return;
        }
        consumeItem(player, item);
        int i = 0;
        while (i < toPlace.size()) {
            int[] pos = toPlace.get(i);
            boolean isLast = i == toPlace.size() - 1;
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                Block block = world.getBlockAt(pos[0], y, pos[1]);
                if (block.getType().isSolid()) {
                    return;
                }
                block.setType(Material.OBSIDIAN, false);
                Location center = block.getLocation().add(0.5d, 1.0d, 0.5d);
                world.spawnParticle(Particle.LAVA, center, 3, 0.2d, 0.1d, 0.2d, 0.0d);
                world.spawnParticle(Particle.SMOKE, center, 4, 0.2d, 0.1d, 0.2d, 0.02d);
                world.playSound(center, Sound.BLOCK_STONE_PLACE, 0.5f, 0.8f);
                if (isLast) {
                    world.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.4f, 1.5f);
                    world.spawnParticle(Particle.EXPLOSION, player.getLocation().add(0.0d, 1.0d, 0.0d), 1, 0.0d, 0.0d, 0.0d, 0.0d);
                    this.plugin.getMessageManager().sendRaw(player, "<gradient:#330033:#AA00FF><b>🛡 Lava platform deployed!</b></gradient> <gray>5x5 obsidian below you.</gray>");
                }
            }, ((long) i) * 2);
            i++;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:7:0x0017, code lost:
    
        r0 = r0;
     */
    @org.bukkit.event.EventHandler(priority = org.bukkit.event.EventPriority.HIGH, ignoreCancelled = true)
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onFallDamage(org.bukkit.event.entity.EntityDamageEvent r7) {
        /*
            r6 = this;
            r0 = r7
            org.bukkit.event.entity.EntityDamageEvent$DamageCause r0 = r0.getCause()
            org.bukkit.event.entity.EntityDamageEvent$DamageCause r1 = org.bukkit.event.entity.EntityDamageEvent.DamageCause.FALL
            if (r0 == r1) goto Lb
            return
        Lb:
            r0 = r7
            org.bukkit.entity.Entity r0 = r0.getEntity()
            r9 = r0
            r0 = r9
            boolean r0 = r0 instanceof org.bukkit.entity.Player
            if (r0 == 0) goto L1f
            r0 = r9
            org.bukkit.entity.Player r0 = (org.bukkit.entity.Player) r0
            r8 = r0
            goto L20
        L1f:
            return
        L20:
            r0 = r8
            java.util.UUID r0 = r0.getUniqueId()
            r9 = r0
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Double> r0 = r0.grappleLaunchY
            r1 = r9
            java.lang.Object r0 = r0.get(r1)
            java.lang.Double r0 = (java.lang.Double) r0
            r10 = r0
            r0 = r10
            if (r0 != 0) goto L3c
            return
        L3c:
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Long> r0 = r0.grappleLaunchTime
            r1 = r9
            java.lang.Object r0 = r0.get(r1)
            java.lang.Long r0 = (java.lang.Long) r0
            r11 = r0
            r0 = r11
            if (r0 == 0) goto L60
            long r0 = java.lang.System.currentTimeMillis()
            r1 = r11
            long r1 = r1.longValue()
            long r0 = r0 - r1
            r1 = 12000(0x2ee0, double:5.929E-320)
            int r0 = (r0 > r1 ? 1 : (r0 == r1 ? 0 : -1))
            if (r0 <= 0) goto L77
        L60:
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Double> r0 = r0.grappleLaunchY
            r1 = r9
            java.lang.Object r0 = r0.remove(r1)
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Long> r0 = r0.grappleLaunchTime
            r1 = r9
            java.lang.Object r0 = r0.remove(r1)
            return
        L77:
            r0 = r8
            org.bukkit.Location r0 = r0.getLocation()
            double r0 = r0.getY()
            r12 = r0
            r0 = r10
            double r0 = r0.doubleValue()
            r1 = r12
            double r0 = r0 - r1
            r14 = r0
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Double> r0 = r0.grappleLaunchY
            r1 = r9
            java.lang.Object r0 = r0.remove(r1)
            r0 = r6
            java.util.Map<java.util.UUID, java.lang.Long> r0 = r0.grappleLaunchTime
            r1 = r9
            java.lang.Object r0 = r0.remove(r1)
            r0 = r14
            r1 = 4613937818241073152(0x4008000000000000, double:3.0)
            int r0 = (r0 > r1 ? 1 : (r0 == r1 ? 0 : -1))
            if (r0 > 0) goto Lb3
            r0 = r7
            r1 = 1
            r0.setCancelled(r1)
            goto Lbf
        Lb3:
            r0 = r7
            r1 = r7
            double r1 = r1.getDamage()
            r2 = 4599075939470750515(0x3fd3333333333333, double:0.3)
            double r1 = r1 * r2
            r0.setDamage(r1)
        Lbf:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.d4nger.lavarise.listener.CustomItemListener.onFallDamage(org.bukkit.event.entity.EntityDamageEvent):void");
    }

    private void useGrapple(Player player, ItemStack item) {
        long now = System.currentTimeMillis();
        Long expire = this.grappleCooldown.get(player.getUniqueId());
        if (expire != null && now < expire.longValue()) {
            long left = ((expire.longValue() - now) / 1000) + 1;
            this.plugin.getMessageManager().sendRaw(player, "<gradient:#FF6600:#FFAA00><b>⏳ Grapple cooldown:</b></gradient> <yellow>" + left + "s</yellow>");
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        int usesLeft = ((Integer) meta.getPersistentDataContainer().getOrDefault(GRAPPLE_USES_KEY, PersistentDataType.INTEGER, Integer.valueOf(GRAPPLE_MAX_USES))).intValue();
        if (usesLeft <= 0) {
            this.plugin.getMessageManager().sendRaw(player, "<red>Grapple hook is broken!</red>");
            consumeItem(player, item);
            return;
        }
        this.grappleCooldown.put(player.getUniqueId(), Long.valueOf(now + 3000));
        int usesLeft2 = usesLeft - 1;
        meta.getPersistentDataContainer().set(GRAPPLE_USES_KEY, PersistentDataType.INTEGER, Integer.valueOf(usesLeft2));
        List<Component> lore = new ArrayList<>();
        lore.add(this.mm.deserialize("<!italic><gold>▸ <gray>Right-click to launch yourself</gray>"));
        lore.add(this.mm.deserialize("<!italic>  <yellow>in your look direction</yellow>"));
        lore.add(this.mm.deserialize("<!italic><gold>▸ <yellow>3s cooldown</yellow>"));
        lore.add(this.mm.deserialize("<!italic>"));
        String usesColor = usesLeft2 > 2 ? "<green>" : usesLeft2 > 0 ? "<yellow>" : "<red>";
        String usesEnd = usesLeft2 > 2 ? "green" : usesLeft2 > 0 ? "yellow" : "red";
        lore.add(this.mm.deserialize("<!italic><gray>Uses: " + usesColor + usesLeft2 + "</" + usesEnd + ">/<white>5</white>"));
        lore.add(this.mm.deserialize("<!italic><dark_gray>custom lava rise item</dark_gray>"));
        meta.lore(lore);
        item.setItemMeta(meta);
        double launchY = player.getLocation().getY();
        this.grappleLaunchY.put(player.getUniqueId(), Double.valueOf(launchY));
        this.grappleLaunchTime.put(player.getUniqueId(), Long.valueOf(System.currentTimeMillis()));
        player.setFallDistance(0.0f);
        Vector vel = player.getLocation().getDirection().multiply(2.2d).setY(Math.max(player.getLocation().getDirection().getY() * 2.2d, 0.6d));
        player.setVelocity(vel);
        Location from = player.getLocation().add(0.0d, 1.0d, 0.0d);
        player.getWorld().spawnParticle(Particle.FIREWORK, from, 20, 0.3d, 0.3d, 0.3d, 0.1d);
        player.getWorld().spawnParticle(Particle.END_ROD, from, 8, 0.1d, 0.1d, 0.1d, 0.2d);
        player.playSound(from, Sound.ENTITY_FISHING_BOBBER_THROW, 1.0f, 0.6f);
        player.playSound(from, Sound.ENTITY_ARROW_SHOOT, 0.6f, 1.4f);
        int[] trailTick = {0};
        Bukkit.getScheduler().runTaskTimer(this.plugin, trailTask -> {
            trailTick[0] = trailTick[0] + 1;
            if (trailTick[0] > 30 || !player.isOnline()) {
                trailTask.cancel();
                return;
            }
            Location pLoc = player.getLocation().add(0.0d, 1.0d, 0.0d);
            player.getWorld().spawnParticle(Particle.END_ROD, pLoc, 3, 0.05d, 0.05d, 0.05d, 0.0d);
            player.getWorld().spawnParticle(Particle.FLAME, pLoc, 2, 0.1d, 0.1d, 0.1d, 0.01d);
        }, 1L, 1L);
        if (usesLeft2 == 0) {
            this.plugin.getMessageManager().sendRaw(player, "<gradient:#FF6600:#FFAA00><b>🪝 Grapple launched!</b></gradient> <red><b>Last use! Item will break.</b></red>");
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                consumeItem(player, item);
            }, 1L);
        } else {
            this.plugin.getMessageManager().sendRaw(player, "<gradient:#FF6600:#FFAA00><b>🪝 Grapple launched!</b></gradient> <gray>Uses left: <yellow>" + usesLeft2 + "</yellow></gray>");
        }
    }

    private void useSpeedBoost(Player player, ItemStack item) {
        long now = System.currentTimeMillis();
        Long expire = this.speedCooldown.get(player.getUniqueId());
        if (expire != null && now < expire.longValue()) {
            long left = ((expire.longValue() - now) / 1000) + 1;
            this.plugin.getMessageManager().sendRaw(player, "<gradient:#55FFAA:#AAFF55><b>⏳ Jump cooldown:</b></gradient> <yellow>" + left + "s</yellow>");
            return;
        }
        this.speedCooldown.put(player.getUniqueId(), Long.valueOf(now + 15000));
        consumeItem(player, item);
        player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 300, 2, false, true, true));
        Location loc = player.getLocation().add(0.0d, 1.0d, 0.0d);
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, loc, 20, 0.4d, 0.5d, 0.4d, 0.0d);
        player.getWorld().spawnParticle(Particle.END_ROD, loc, 10, 0.3d, 0.3d, 0.3d, 0.05d);
        player.getWorld().spawnParticle(Particle.CLOUD, loc, 8, 0.2d, 0.2d, 0.2d, 0.02d);
        player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.8f);
        this.plugin.getMessageManager().sendRaw(player, "<gradient:#55FFAA:#AAFF55><b>⤴ Jump Boost!</b></gradient> <gray>Jump Boost III for 15 seconds!</gray>");
    }

    private void useClutchTotem(Player player, ItemStack item) {
        long now = System.currentTimeMillis();
        Long expire = this.clutchCooldown.get(player.getUniqueId());
        if (expire != null && now < expire.longValue()) {
            long left = ((expire.longValue() - now) / 1000) + 1;
            this.plugin.getMessageManager().sendRaw(player, "<gradient:#00E5FF:#00FFA2><b>⏳ Clutch cooldown:</b></gradient> <yellow>" + left + "s</yellow>");
            return;
        }
        this.clutchCooldown.put(player.getUniqueId(), Long.valueOf(now + 20000));
        consumeItem(player, item);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 160, 0, false, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 160, 0, false, true, true));
        player.setFireTicks(0);
        player.setFallDistance(0.0f);
        Location loc = player.getLocation().add(0.0d, 1.0d, 0.0d);
        World world = player.getWorld();
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, loc, 1, 0.2d, 0.4d, 0.2d, 0.0d);
        world.spawnParticle(Particle.END_ROD, loc, 18, 0.35d, 0.5d, 0.35d, 0.03d);
        world.spawnParticle(Particle.CLOUD, loc, 12, 0.3d, 0.2d, 0.3d, 0.02d);
        player.playSound(loc, Sound.ITEM_TOTEM_USE, 0.8f, 1.2f);
        this.plugin.getMessageManager().sendRaw(player, "<gradient:#00E5FF:#00FFA2><b>🪂 Clutch Totem!</b></gradient> <gray>Slow Falling + Resistance for 8 seconds!</gray>");
    }

    private boolean isUsable(String key) {
        String state = this.plugin.getLootConfig().getString("custom-items." + key + ".state", "enabled");
        return "enabled".equalsIgnoreCase(state);
    }

    private void consumeItem(Player player, ItemStack item) {
        if (item.getAmount() <= 1) {
            player.getInventory().setItemInMainHand((ItemStack) null);
        } else {
            item.setAmount(item.getAmount() - 1);
        }
    }
}
