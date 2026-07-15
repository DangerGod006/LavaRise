package com.d4nger.lavarise.loot;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerTracker;
import com.d4nger.lavarise.util.ActionBarUtil;
import com.d4nger.lavarise.util.TimeUtil;
import java.io.File;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/loot/LootManager.class */
public class LootManager {
    private final DGLavaRise plugin;
    private BukkitTask lootTask;
    private long timerTicks;
    private long ticksUntilNext;
    private long eventStartTime;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Random random = ThreadLocalRandom.current();
    private boolean spearSupported = false;
    private final List<WeightedLoot> masterPool = new ArrayList();
    private final List<WeightedLoot> earlyPool = new ArrayList();
    private int masterTotalWeight = 0;
    private int earlyTotalWeight = 0;
    private final List<CustomLoot> customPool = new ArrayList();
    private int customTotalWeight = 0;
    private boolean enabled = cfg().getBoolean("enabled", true);

    private FileConfiguration cfg() {
        return this.plugin.getLootConfig();
    }

    public LootManager(DGLavaRise plugin) {
        this.plugin = plugin;
        String timerStr = cfg().getString("timer", "2m");
        this.timerTicks = TimeUtil.parseToTicks(timerStr);
        if (this.timerTicks <= 0) {
            this.timerTicks = 2400L;
        }
        this.ticksUntilNext = this.timerTicks;
        detectSpearSupport();
        buildPools();
    }

    private void detectSpearSupport() {
        try {
            Material.valueOf("IRON_SPEAR");
            this.spearSupported = true;
            this.plugin.getLogger().info("[Loot] Spear items detected (1.21.5+)");
        } catch (IllegalArgumentException e) {
            try {
                Material.valueOf("SPEAR");
                this.spearSupported = true;
                this.plugin.getLogger().info("[Loot] Spear items detected (SPEAR material)");
            } catch (IllegalArgumentException e2) {
                this.spearSupported = false;
                this.plugin.getLogger().info("[Loot] Spear items not available on this version - skipped");
            }
        }
    }

    private void buildPools() {
        this.masterPool.clear();
        this.earlyPool.clear();
        this.masterTotalWeight = 0;
        this.earlyTotalWeight = 0;
        loadCategoryFromConfig("basic-items", true);
        loadCategoryFromConfig("block-items", false);
        loadCategoryFromConfig("weapon-items", false);
        loadCategoryFromConfig("special-weapon-items", false);
        loadCategoryFromConfig("armor-items", false);
        loadCategoryFromConfig("ranged-items", false);
        loadCategoryFromConfig("utility-items", false);
        loadCategoryFromConfig("special-items", true);
        loadCategoryFromConfig("food-items", true);
        loadCategoryFromConfig("rare-items", false);
        loadGhastCombo();
        if (this.spearSupported && cfg().getBoolean("spear.enabled", true)) {
            loadSpears();
        }
        loadCustomItems();
        this.plugin.getLogger().info("[Loot] Built " + this.masterPool.size() + " loot entries (weight: " + this.masterTotalWeight + ")");
        this.plugin.getLogger().info("[Loot] Early pool: " + this.earlyPool.size() + " entries (weight: " + this.earlyTotalWeight + ")");
    }

    private void loadCategoryFromConfig(String path, boolean isEarlyBoostCategory) {
        ConfigurationSection section = cfg().getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            String itemPath = path + "." + key;
            try {
                Material mat = Material.valueOf(key.toUpperCase());
                int chance = cfg().getInt(itemPath + ".chance", 10);
                List<Integer> amounts = cfg().getIntegerList(itemPath + ".amounts");
                if (amounts == null || amounts.isEmpty()) {
                    amounts = new ArrayList<>();
                    amounts.add(1);
                }
                Map<Enchantment, List<Integer>> enchants = null;
                if (cfg().contains(itemPath + ".enchantments")) {
                    enchants = loadEnchantments(itemPath + ".enchantments");
                }
                Map<Enchantment, List<Integer>> altEnchants = null;
                if (cfg().contains(itemPath + ".alternate-enchantments")) {
                    altEnchants = loadEnchantments(itemPath + ".alternate-enchantments");
                }
                String customName = cfg().contains(itemPath + ".name") ? cfg().getString(itemPath + ".name") : null;
                boolean bonusOnly = cfg().getBoolean(itemPath + ".bonus-only", false);
                boolean isEarlyItem = cfg().getBoolean(itemPath + ".early-boost", isEarlyBoostCategory);
                WeightedLoot entry = new WeightedLoot(mat, chance, new ArrayList(amounts), enchants, altEnchants, customName, bonusOnly, false, null);
                this.masterPool.add(entry);
                this.masterTotalWeight += chance;
                if (isEarlyItem) {
                    this.earlyPool.add(entry);
                    this.earlyTotalWeight += chance;
                }
            } catch (IllegalArgumentException e) {
                this.plugin.getLogger().warning("[Loot] Unknown material: " + key + " in " + path);
            }
        }
    }

    private Map<Enchantment, List<Integer>> loadEnchantments(String path) {
        Map<Enchantment, List<Integer>> result = new HashMap<>();
        ConfigurationSection section = cfg().getConfigurationSection(path);
        if (section == null) {
            return result;
        }
        for (String enchantKey : section.getKeys(false)) {
            List<Integer> levels = cfg().getIntegerList(path + "." + enchantKey);
            if (levels != null && !levels.isEmpty()) {
                Enchantment enchant = findEnchantment(enchantKey);
                if (enchant != null) {
                    result.put(enchant, new ArrayList<>(levels));
                } else {
                    this.plugin.getLogger().warning("[Loot] Unknown enchantment: " + enchantKey);
                }
            }
        }
        return result;
    }

    private Enchantment findEnchantment(String name) {
        Enchantment enchant = null;
        try {
            enchant = Enchantment.getByName(name.toUpperCase());
        } catch (Throwable th) {
        }
        if (enchant == null) {
            try {
                enchant = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name.toLowerCase()));
            } catch (Throwable th2) {
            }
        }
        return enchant;
    }

    private void loadGhastCombo() {
        if (cfg().contains("ultra-rare-items.ghast-combo")) {
            int chance = cfg().getInt("ultra-rare-items.ghast-combo.chance", 1);
            List<String> itemNames = cfg().getStringList("ultra-rare-items.ghast-combo.items");
            if (itemNames == null || itemNames.isEmpty()) {
                return;
            }
            List<Material> comboMaterials = new ArrayList<>();
            for (String matName : itemNames) {
                try {
                    comboMaterials.add(Material.valueOf(matName.toUpperCase()));
                } catch (IllegalArgumentException e) {
                    this.plugin.getLogger().warning("[Loot] Ghast combo material not found: " + matName);
                }
            }
            if (comboMaterials.isEmpty()) {
                return;
            }
            this.masterPool.add(new WeightedLoot(comboMaterials.get(0), chance, List.of(1), null, null, null, false, true, comboMaterials));
            this.masterTotalWeight += chance;
            this.plugin.getLogger().info("[Loot] Ghast combo loaded (" + comboMaterials.size() + " items)");
        }
    }

    private void loadSpears() {
        String enchantName = cfg().getString("spear.enchant-name", "LUNGE");
        List<Integer> enchantLevels = cfg().getIntegerList("spear.enchant-levels");
        if (enchantLevels == null || enchantLevels.isEmpty()) {
            enchantLevels = List.of(1, 2, 3);
        }
        Enchantment lungeEnchant = findEnchantment(enchantName);
        if (lungeEnchant == null) {
            lungeEnchant = findEnchantment("lunge");
        }
        if (lungeEnchant == null) {
            lungeEnchant = findEnchantment("minecraft:lunge");
        }
        Map<Enchantment, List<Integer>> spearEnchants = null;
        if (lungeEnchant != null) {
            spearEnchants = new HashMap<>();
            spearEnchants.put(lungeEnchant, new ArrayList<>(enchantLevels));
            this.plugin.getLogger().info("[Loot] Lunge enchantment found: " + String.valueOf(lungeEnchant.getKey()));
        } else {
            this.plugin.getLogger().warning("[Loot] Lunge enchantment not found — spears will drop without enchantment");
        }
        for (String matName : new String[]{"IRON_SPEAR", "SPEAR"}) {
            try {
                Material ironSpear = Material.valueOf(matName);
                int ironChance = cfg().getInt("spear.iron-chance", 8);
                this.masterPool.add(new WeightedLoot(ironSpear, ironChance, List.of(1), spearEnchants, null, null, false, false, null));
                this.masterTotalWeight += ironChance;
                this.plugin.getLogger().info("[Loot] Iron Spear (" + matName + ") added to pool");
                break;
            } catch (IllegalArgumentException e) {
            }
        }
        for (String str : new String[]{"DIAMOND_SPEAR"}) {
            try {
                Material diamondSpear = Material.valueOf(str);
                int diamondChance = cfg().getInt("spear.diamond-chance", 3);
                this.masterPool.add(new WeightedLoot(diamondSpear, diamondChance, List.of(1), spearEnchants, null, null, false, false, null));
                this.masterTotalWeight += diamondChance;
                this.plugin.getLogger().info("[Loot] Diamond Spear added to pool");
                return;
            } catch (IllegalArgumentException e2) {
            }
        }
    }

    public void giveReviveLoot(Player player) {
        boolean earlyGame = isEarlyGamePhase();
        for (int i = 0; i < 3; i++) {
            giveRandomItem(player, earlyGame);
        }
    }

    public void start() {
        if (this.enabled) {
            stop();
            this.eventStartTime = System.currentTimeMillis();
            this.ticksUntilNext = this.timerTicks;
            this.lootTask = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
                if (this.enabled) {
                    this.ticksUntilNext -= 20;
                    if (this.ticksUntilNext <= 0) {
                        distributeLoot();
                        this.ticksUntilNext = this.timerTicks;
                    }
                }
            }, 20L, 20L);
            this.plugin.getLogger().info("[Loot] Loot timer started (" + TimeUtil.formatTicks(this.timerTicks) + " interval)");
        }
    }

    public void stop() {
        if (this.lootTask != null) {
            this.lootTask.cancel();
            this.lootTask = null;
        }
    }

    public void pause() {
        if (this.lootTask != null) {
            this.lootTask.cancel();
            this.lootTask = null;
        }
    }

    public void resume() {
        if (this.enabled && this.lootTask == null) {
            this.lootTask = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
                if (this.enabled) {
                    this.ticksUntilNext -= 20;
                    if (this.ticksUntilNext <= 0) {
                        distributeLoot();
                        this.ticksUntilNext = this.timerTicks;
                    }
                }
            }, 20L, 20L);
        }
    }

    public void setTimer(String timeStr) {
        long newTicks = TimeUtil.parseToTicks(timeStr);
        if (newTicks <= 0) {
            return;
        }
        long oldTimer = this.timerTicks;
        this.timerTicks = newTicks;
        if (this.ticksUntilNext > this.timerTicks) {
            this.ticksUntilNext = this.timerTicks;
        }
        this.plugin.getLogger().info("[Loot] Timer changed: " + TimeUtil.formatTicks(oldTimer) + " → " + TimeUtil.formatTicks(newTicks));
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            stop();
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public String getNextLootFormatted() {
        if (!this.enabled) {
            return "OFF";
        }
        long seconds = Math.max(0L, this.ticksUntilNext / 20);
        long minutes = seconds / 60;
        long secs = seconds % 60;
        if (minutes > 0) {
            return minutes + "m " + minutes + "s";
        }
        return secs + "s";
    }

    public long getTicksUntilNext() {
        return this.ticksUntilNext;
    }

    private void distributeLoot() {
        PlayerTracker tracker = this.plugin.getPlayerTracker();
        List<Player> recipients = new ArrayList<>();
        for (Player player : tracker.getAlivePlayers()) {
            if (player != null && player.isOnline()) {
                recipients.add(player);
            }
        }
        if (recipients.isEmpty()) {
            return;
        }
        boolean isEarlyGame = isEarlyGamePhase();
        int bonusChance = cfg().getInt("bonus-chance", 15);
        String broadcastMsg = cfg().getString("loot-broadcast", "{prefix-green}<gradient:#55BBFF:#3399FF>Random Loot</gradient> <gray>has been distributed!</gray>");
        this.plugin.getMessageManager().broadcastRaw(broadcastMsg);
        for (Player player2 : recipients) {
            giveRandomItem(player2, isEarlyGame);
            if (this.random.nextInt(100) < bonusChance) {
                giveRandomItem(player2, isEarlyGame);
                String bonusMsg = cfg().getString("loot-bonus", "{prefix-green}<b><gradient:#FFD700:#FFA500>BONUS!</gradient></b> <white>Extra item!</white>");
                this.plugin.getMessageManager().sendRaw(player2, bonusMsg);
            }
        }
    }

    private boolean isEarlyGamePhase() {
        int earlyMinutes = cfg().getInt("early-boost-minutes", 10);
        long elapsedMillis = System.currentTimeMillis() - this.eventStartTime;
        return elapsedMillis < (((long) earlyMinutes) * 60) * 1000;
    }

    private void giveRandomItem(Player player, boolean earlyGame) {
        WeightedLoot selected;
        String materialName;
        int totalWeight = this.masterTotalWeight;
        if (totalWeight <= 0) {
            return;
        }
        int roll = this.random.nextInt(totalWeight);
        int masterOnlyWeight = this.masterTotalWeight - this.customTotalWeight;
        if (roll >= masterOnlyWeight && !this.customPool.isEmpty()) {
            int customRoll = roll - masterOnlyWeight;
            int cumulative = 0;
            for (CustomLoot cl : this.customPool) {
                cumulative += cl.weight();
                if (customRoll < cumulative) {
                    int amount = cl.amounts().get(this.random.nextInt(cl.amounts().size())).intValue();
                    ItemStack customItem = cl.item().clone();
                    customItem.setAmount(amount);
                    giveOrDrop(player, customItem);
                    if (customItem.hasItemMeta() && customItem.getItemMeta().hasDisplayName()) {
                        materialName = (String) this.mm.serialize(customItem.getItemMeta().displayName());
                    } else {
                        materialName = formatMaterialName(customItem.getType());
                    }
                    String displayName = materialName;
                    String msg = cfg().getString("loot-received", "{prefix-green}<white>You received</white> <gradient:#55BBFF:#3399FF>{amount}x {item}</gradient><white>!</white>");
                    this.plugin.getMessageManager().sendRaw(player, msg.replace("{amount}", String.valueOf(amount)).replace("{item}", displayName));
                    playLootSound(player);
                    return;
                }
            }
        }
        if (earlyGame && !this.earlyPool.isEmpty() && this.earlyTotalWeight > 0) {
            int earlyChance = cfg().getInt("early-boost-chance", 65);
            if (this.random.nextInt(100) < earlyChance) {
                selected = pickWeightedRandom(this.earlyPool, this.earlyTotalWeight);
            } else {
                selected = pickWeightedRandom(this.masterPool, masterOnlyWeight);
            }
        } else {
            selected = pickWeightedRandom(this.masterPool, masterOnlyWeight);
        }
        if (selected == null) {
            return;
        }
        if (selected.isCombo && selected.comboMaterials != null && !selected.comboMaterials.isEmpty()) {
            for (Material mat : selected.comboMaterials) {
                ItemStack comboItem = new ItemStack(mat, 1);
                giveOrDrop(player, comboItem);
                sendLootReceivedMessage(player, comboItem);
            }
            playLootSound(player);
            return;
        }
        ItemStack item = buildItemStack(selected);
        if (item == null) {
            return;
        }
        giveOrDrop(player, item);
        sendLootReceivedMessage(player, item);
        playLootSound(player);
        boolean isSpear = item.getType().name().contains("SPEAR");
        if (isSpear) {
            int arrowAmt = 16 + this.random.nextInt(17);
            ItemStack arrows = new ItemStack(Material.ARROW, arrowAmt);
            giveOrDrop(player, arrows);
            sendLootReceivedMessage(player, arrows);
            ItemStack food = new ItemStack(Material.BREAD, 8 + this.random.nextInt(9));
            giveOrDrop(player, food);
            sendLootReceivedMessage(player, food);
        }
    }

    private WeightedLoot pickWeightedRandom(List<WeightedLoot> pool, int totalWeight) {
        if (pool.isEmpty() || totalWeight <= 0) {
            return null;
        }
        int roll = this.random.nextInt(totalWeight);
        int cumulative = 0;
        for (WeightedLoot entry : pool) {
            cumulative += entry.weight;
            if (roll < cumulative && !entry.bonusOnly) {
                return entry;
            }
        }
        for (int i = pool.size() - 1; i >= 0; i--) {
            if (!pool.get(i).bonusOnly) {
                return pool.get(i);
            }
        }
        return pool.get(0);
    }

    private ItemStack buildItemStack(WeightedLoot loot) {
        if (loot.material == null) {
            return null;
        }
        int amount = 1;
        if (loot.amounts != null && !loot.amounts.isEmpty()) {
            amount = loot.amounts.get(this.random.nextInt(loot.amounts.size())).intValue();
        }
        ItemStack item = new ItemStack(loot.material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        Map<Enchantment, List<Integer>> enchantsToApply = loot.enchantments;
        if (loot.altEnchantments != null && !loot.altEnchantments.isEmpty() && this.random.nextBoolean()) {
            enchantsToApply = loot.altEnchantments;
        }
        if (enchantsToApply != null && !enchantsToApply.isEmpty()) {
            for (Map.Entry<Enchantment, List<Integer>> enchantEntry : enchantsToApply.entrySet()) {
                Enchantment enchant = enchantEntry.getKey();
                List<Integer> levels = enchantEntry.getValue();
                if (enchant != null && levels != null && !levels.isEmpty()) {
                    int level = levels.get(this.random.nextInt(levels.size())).intValue();
                    meta.addEnchant(enchant, level, true);
                }
            }
        }
        if (loot.customName != null && !loot.customName.isEmpty()) {
            meta.displayName(this.mm.deserialize(loot.customName));
        }
        item.setItemMeta(meta);
        return item;
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack[]{item.clone()});
        if (!overflow.isEmpty()) {
            for (ItemStack dropItem : overflow.values()) {
                Item droppedEntity = player.getWorld().dropItemNaturally(player.getLocation(), dropItem);
                droppedEntity.setPickupDelay(0);
                droppedEntity.setOwner(player.getUniqueId());
            }
            String itemName = formatMaterialName(item.getType());
            String dropMsg = cfg().getString("loot-dropped", "{prefix}<red>Your {item} dropped on the ground!</red>");
            this.plugin.getMessageManager().sendRaw(player, dropMsg.replace("{item}", itemName));
            playInventoryFullSound(player);
        }
    }

    private void sendLootReceivedMessage(Player player, ItemStack item) {
        String itemName = formatMaterialName(item.getType());
        int amount = item.getAmount();
        String msg = cfg().getString("loot-received", "{prefix-green}<white>You received</white> <gradient:#55BBFF:#3399FF>{amount}x {item}</gradient><white>!</white>");
        this.plugin.getMessageManager().sendRaw(player, msg.replace("{amount}", String.valueOf(amount)).replace("{item}", itemName));
        String abMsg = "<b><gradient:#55BBFF:#3399FF>+" + amount + "x " + itemName + "</gradient></b>";
        Component abComp = this.mm.deserialize(abMsg);
        ActionBarUtil.showTemporary(this.plugin, player, abComp, 40);
    }

    private void playLootSound(Player player) {
        try {
            String soundName = cfg().getString("loot-receive-sound", "ENTITY_PLAYER_LEVELUP");
            float volume = (float) cfg().getDouble("loot-receive-sound-volume", 0.7d);
            float pitch = (float) cfg().getDouble("loot-receive-sound-pitch", 1.5d);
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("[Loot] Invalid loot receive sound in config");
        }
    }

    private void playInventoryFullSound(Player player) {
        try {
            String soundName = cfg().getString("inventory-full-sound", "ENTITY_ITEM_PICKUP");
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, 1.0f, 0.5f);
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("[Loot] Invalid inventory full sound in config");
        }
    }

    private String formatMaterialName(Material mat) {
        String name = mat.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    sb.append(word.substring(1));
                }
                sb.append(" ");
            }
        }
        return sb.toString().trim();
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/loot/LootManager$CustomLoot.class */
    private static final class CustomLoot extends Record {
        private final ItemStack item;
        private final int weight;
        private final List<Integer> amounts;
        private final String state;

        private CustomLoot(ItemStack item, int weight, List<Integer> amounts, String state) {
            this.item = item;
            this.weight = weight;
            this.amounts = amounts;
            this.state = state;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, CustomLoot.class), CustomLoot.class, "item;weight;amounts;state", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->item:Lorg/bukkit/inventory/ItemStack;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->state:Ljava/lang/String;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, CustomLoot.class), CustomLoot.class, "item;weight;amounts;state", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->item:Lorg/bukkit/inventory/ItemStack;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->state:Ljava/lang/String;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, CustomLoot.class, Object.class), CustomLoot.class, "item;weight;amounts;state", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->item:Lorg/bukkit/inventory/ItemStack;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$CustomLoot;->state:Ljava/lang/String;").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public ItemStack item() {
            return this.item;
        }

        public int weight() {
            return this.weight;
        }

        public List<Integer> amounts() {
            return this.amounts;
        }

        public String state() {
            return this.state;
        }
    }

    private void loadCustomItems() {
        this.customPool.clear();
        this.customTotalWeight = 0;
        addCustomIfEnabled("bridge", () -> {
            return CustomItemManager.createBridge(this.plugin, 1);
        }, 12, List.of(1, 3, 5));
        addCustomIfEnabled("platform", () -> {
            return CustomItemManager.createPlatform(this.plugin, 1);
        }, 8, List.of(1, 2, 3));
        addCustomIfEnabled("grapple", () -> {
            return CustomItemManager.createGrapple(this.plugin, 1);
        }, 10, List.of(1));
        addCustomIfEnabled("speedboost", () -> {
            return CustomItemManager.createSpeedBoost(this.plugin, 1);
        }, 8, List.of(1, 2, 3));
        addCustomIfEnabled("clutchtotem", () -> {
            return CustomItemManager.createClutchTotem(this.plugin, 1);
        }, 7, List.of(1, 2));
        this.plugin.getLogger().info("[Loot] Custom items loaded into pool: " + this.customPool.size() + " items");
    }

    private void addCustomIfEnabled(String key, Supplier<ItemStack> creator, int defaultChance, List<Integer> defaultAmounts) {
        String state = cfg().getString("custom-items." + key + ".state", "enabled");
        if ("disabled".equalsIgnoreCase(state)) {
            return;
        }
        int chance = cfg().getInt("custom-items." + key + ".chance", defaultChance);
        List<Integer> amounts = cfg().getIntegerList("custom-items." + key + ".amounts");
        if (amounts.isEmpty()) {
            amounts = defaultAmounts;
        }
        this.customPool.add(new CustomLoot(creator.get(), chance, amounts, state));
        this.customTotalWeight += chance;
        this.masterTotalWeight += chance;
    }

    public String getCustomItemState(String key) {
        return cfg().getString("custom-items." + key + ".state", "enabled");
    }

    public void setCustomItemState(String key, String state) {
        cfg().set("custom-items." + key + ".state", state);
        try {
            cfg().save(new File(this.plugin.getDataFolder(), "loot.yml"));
        } catch (IOException e) {
            this.plugin.getLogger().warning("[Loot] Failed to save loot.yml: " + e.getMessage());
        }
        buildPools();
    }

    /* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/loot/LootManager$WeightedLoot.class */
    private static final class WeightedLoot extends Record {
        private final Material material;
        private final int weight;
        private final List<Integer> amounts;
        private final Map<Enchantment, List<Integer>> enchantments;
        private final Map<Enchantment, List<Integer>> altEnchantments;
        private final String customName;
        private final boolean bonusOnly;
        private final boolean isCombo;
        private final List<Material> comboMaterials;

        private WeightedLoot(Material material, int weight, List<Integer> amounts, Map<Enchantment, List<Integer>> enchantments, Map<Enchantment, List<Integer>> altEnchantments, String customName, boolean bonusOnly, boolean isCombo, List<Material> comboMaterials) {
            this.material = material;
            this.weight = weight;
            this.amounts = amounts;
            this.enchantments = enchantments;
            this.altEnchantments = altEnchantments;
            this.customName = customName;
            this.bonusOnly = bonusOnly;
            this.isCombo = isCombo;
            this.comboMaterials = comboMaterials;
        }

        @Override // java.lang.Record
        public final String toString() {
            return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, WeightedLoot.class), WeightedLoot.class, "material;weight;amounts;enchantments;altEnchantments;customName;bonusOnly;isCombo;comboMaterials", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->material:Lorg/bukkit/Material;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->enchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->altEnchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->customName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->bonusOnly:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->isCombo:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->comboMaterials:Ljava/util/List;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final int hashCode() {
            return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, WeightedLoot.class), WeightedLoot.class, "material;weight;amounts;enchantments;altEnchantments;customName;bonusOnly;isCombo;comboMaterials", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->material:Lorg/bukkit/Material;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->enchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->altEnchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->customName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->bonusOnly:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->isCombo:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->comboMaterials:Ljava/util/List;").dynamicInvoker().invoke(this) /* invoke-custom */;
        }

        @Override // java.lang.Record
        public final boolean equals(Object o) {
            return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, WeightedLoot.class, Object.class), WeightedLoot.class, "material;weight;amounts;enchantments;altEnchantments;customName;bonusOnly;isCombo;comboMaterials", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->material:Lorg/bukkit/Material;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->weight:I", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->amounts:Ljava/util/List;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->enchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->altEnchantments:Ljava/util/Map;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->customName:Ljava/lang/String;", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->bonusOnly:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->isCombo:Z", "FIELD:Lcom/d4nger/lavarise/loot/LootManager$WeightedLoot;->comboMaterials:Ljava/util/List;").dynamicInvoker().invoke(this, o) /* invoke-custom */;
        }

        public Material material() {
            return this.material;
        }

        public int weight() {
            return this.weight;
        }

        public List<Integer> amounts() {
            return this.amounts;
        }

        public Map<Enchantment, List<Integer>> enchantments() {
            return this.enchantments;
        }

        public Map<Enchantment, List<Integer>> altEnchantments() {
            return this.altEnchantments;
        }

        public String customName() {
            return this.customName;
        }

        public boolean bonusOnly() {
            return this.bonusOnly;
        }

        public boolean isCombo() {
            return this.isCombo;
        }

        public List<Material> comboMaterials() {
            return this.comboMaterials;
        }
    }
}
