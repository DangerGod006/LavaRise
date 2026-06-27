package com.d4nger.lavarise.loot;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.util.ActionBarUtil;
import com.d4nger.lavarise.util.TimeUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class LootManager {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Random random = ThreadLocalRandom.current();

    private BukkitTask lootTask;
    private boolean enabled;
    private long timerTicks;
    private long ticksUntilNext;
    private long eventStartTime;
    private boolean spearSupported = false;

    // Master weighted pool
    private final List<WeightedLoot> masterPool = new ArrayList<>();
    private final List<WeightedLoot> earlyPool = new ArrayList<>();
    private int masterTotalWeight = 0;
    private int earlyTotalWeight = 0;

    // Helper: always read from loot.yml
    private org.bukkit.configuration.file.FileConfiguration cfg() {
        return plugin.getLootConfig();
    }

    // ==================== CONSTRUCTOR ====================

    public LootManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.enabled = cfg().getBoolean("enabled", true);

        String timerStr = cfg().getString("timer", "2m");
        this.timerTicks = TimeUtil.parseToTicks(timerStr);
        if (this.timerTicks <= 0) this.timerTicks = 2400;

        this.ticksUntilNext = this.timerTicks;

        detectSpearSupport();
        buildPools();
    }

    // ==================== SPEAR DETECTION ====================

    private void detectSpearSupport() {
        try {
            Material.valueOf("IRON_SPEAR");
            spearSupported = true;
            plugin.getLogger().info("[Loot] Spear items detected (1.21.5+)");
        } catch (IllegalArgumentException e) {
            // Also try SPEAR as some builds use different name
            try {
                Material.valueOf("SPEAR");
                spearSupported = true;
                plugin.getLogger().info("[Loot] Spear items detected (SPEAR material)");
            } catch (IllegalArgumentException e2) {
                spearSupported = false;
                plugin.getLogger().info("[Loot] Spear items not available on this version - skipped");
            }
        }
    }

    // ==================== POOL BUILDING ====================

    private void buildPools() {
        masterPool.clear();
        earlyPool.clear();
        masterTotalWeight = 0;
        earlyTotalWeight = 0;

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

        if (spearSupported && cfg().getBoolean("spear.enabled", true)) {
            loadSpears();
        }

        loadCustomItems();

        plugin.getLogger().info("[Loot] Built " + masterPool.size() +
                " loot entries (weight: " + masterTotalWeight + ")");
        plugin.getLogger().info("[Loot] Early pool: " + earlyPool.size() +
                " entries (weight: " + earlyTotalWeight + ")");
    }

    /**
     * Load all items from a config section into the master pool
     */
    private void loadCategoryFromConfig(String path, boolean isEarlyBoostCategory) {
        var section = cfg().getConfigurationSection(path);
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            String itemPath = path + "." + key;

            Material mat;
            try {
                mat = Material.valueOf(key.toUpperCase());
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("[Loot] Unknown material: " + key + " in " + path);
                continue;
            }

            int chance = cfg().getInt(itemPath + ".chance", 10);

            List<Integer> amounts = cfg().getIntegerList(itemPath + ".amounts");
            if (amounts == null || amounts.isEmpty()) { amounts = new ArrayList<>(); amounts.add(1); }

            Map<Enchantment, List<Integer>> enchants = null;
            if (cfg().contains(itemPath + ".enchantments"))
                enchants = loadEnchantments(itemPath + ".enchantments");

            Map<Enchantment, List<Integer>> altEnchants = null;
            if (cfg().contains(itemPath + ".alternate-enchantments"))
                altEnchants = loadEnchantments(itemPath + ".alternate-enchantments");

            String customName = cfg().contains(itemPath + ".name") ? cfg().getString(itemPath + ".name") : null;
            boolean bonusOnly = cfg().getBoolean(itemPath + ".bonus-only", false);
            boolean isEarlyItem = cfg().getBoolean(itemPath + ".early-boost", isEarlyBoostCategory);

            WeightedLoot entry = new WeightedLoot(mat, chance, new ArrayList<>(amounts),
                    enchants, altEnchants, customName, bonusOnly, false, null);

            masterPool.add(entry);
            masterTotalWeight += chance;

            if (isEarlyItem) {
                earlyPool.add(entry);
                earlyTotalWeight += chance;
            }
        }
    }

    /**
     * Load enchantments from config path
     */
    private Map<Enchantment, List<Integer>> loadEnchantments(String path) {
        Map<Enchantment, List<Integer>> result = new HashMap<>();
        var section = cfg().getConfigurationSection(path);
        if (section == null) return result;
        for (String enchantKey : section.getKeys(false)) {
            List<Integer> levels = cfg().getIntegerList(path + "." + enchantKey);
            if (levels == null || levels.isEmpty()) continue;
            Enchantment enchant = findEnchantment(enchantKey);
            if (enchant != null) result.put(enchant, new ArrayList<>(levels));
            else plugin.getLogger().warning("[Loot] Unknown enchantment: " + enchantKey);
        }
        return result;
    }

    /**
     * Find enchantment by name (supports both legacy and modern registry)
     */
    @SuppressWarnings("deprecation")
    private Enchantment findEnchantment(String name) {
        // Try legacy name first
        Enchantment enchant = null;
        try {
            enchant = Enchantment.getByName(name.toUpperCase());
        } catch (Throwable ignored) {
        }

        // Try registry key
        if (enchant == null) {
            try {
                enchant = org.bukkit.Registry.ENCHANTMENT.get(
                        org.bukkit.NamespacedKey.minecraft(name.toLowerCase()));
            } catch (Throwable ignored) {
            }
        }

        return enchant;
    }

    /**
     * Load ghast egg + saddle combo from config
     */
    private void loadGhastCombo() {
        if (!cfg().contains("ultra-rare-items.ghast-combo")) return;
        int chance = cfg().getInt("ultra-rare-items.ghast-combo.chance", 1);
        List<String> itemNames = cfg().getStringList("ultra-rare-items.ghast-combo.items");
        if (itemNames == null || itemNames.isEmpty()) return;
        List<Material> comboMaterials = new ArrayList<>();
        for (String matName : itemNames) {
            try { comboMaterials.add(Material.valueOf(matName.toUpperCase())); }
            catch (IllegalArgumentException e) { plugin.getLogger().warning("[Loot] Ghast combo material not found: " + matName); }
        }
        if (comboMaterials.isEmpty()) return;
        masterPool.add(new WeightedLoot(comboMaterials.get(0), chance, List.of(1), null, null, null, false, true, comboMaterials));
        masterTotalWeight += chance;
        plugin.getLogger().info("[Loot] Ghast combo loaded (" + comboMaterials.size() + " items)");
    }

    /**
     * Load spear items into pool
     */
    private void loadSpears() {
        String enchantName = cfg().getString("spear.enchant-name", "LUNGE");
        List<Integer> enchantLevels = cfg().getIntegerList("spear.enchant-levels");
        if (enchantLevels == null || enchantLevels.isEmpty()) enchantLevels = List.of(1, 2, 3);

        Enchantment lungeEnchant = findEnchantment(enchantName);
        if (lungeEnchant == null) lungeEnchant = findEnchantment("lunge");
        if (lungeEnchant == null) lungeEnchant = findEnchantment("minecraft:lunge");

        Map<Enchantment, List<Integer>> spearEnchants = null;
        if (lungeEnchant != null) {
            spearEnchants = new HashMap<>();
            spearEnchants.put(lungeEnchant, new ArrayList<>(enchantLevels));
            plugin.getLogger().info("[Loot] Lunge enchantment found: " + lungeEnchant.getKey());
        } else {
            plugin.getLogger().warning("[Loot] Lunge enchantment not found — spears will drop without enchantment");
        }

        for (String matName : new String[]{"IRON_SPEAR", "SPEAR"}) {
            try {
                Material ironSpear = Material.valueOf(matName);
                int ironChance = cfg().getInt("spear.iron-chance", 8);
                masterPool.add(new WeightedLoot(ironSpear, ironChance, List.of(1), spearEnchants, null, null, false, false, null));
                masterTotalWeight += ironChance;
                plugin.getLogger().info("[Loot] Iron Spear (" + matName + ") added to pool");
                break;
            } catch (IllegalArgumentException ignored) {}
        }

        for (String matName : new String[]{"DIAMOND_SPEAR"}) {
            try {
                Material diamondSpear = Material.valueOf(matName);
                int diamondChance = cfg().getInt("spear.diamond-chance", 3);
                masterPool.add(new WeightedLoot(diamondSpear, diamondChance, List.of(1), spearEnchants, null, null, false, false, null));
                masterTotalWeight += diamondChance;
                plugin.getLogger().info("[Loot] Diamond Spear added to pool");
                break;
            } catch (IllegalArgumentException ignored) {}
        }
    }

    // ==================== REVIVE LOOT ====================

    public void giveReviveLoot(Player player) {
        boolean earlyGame = isEarlyGamePhase();
        // Give 3 random items on revive
        for (int i = 0; i < 3; i++) {
            giveRandomItem(player, earlyGame);
        }
    }

    // ==================== TASK CONTROL ====================

    /**
     * Start the loot distribution timer
     * Called when event starts
     */
    public void start() {
        if (!enabled) return;
        stop(); // Cancel any existing task

        eventStartTime = System.currentTimeMillis();
        ticksUntilNext = timerTicks;

        // Run every second (20 ticks)
        lootTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!enabled) return;

            ticksUntilNext -= 20; // Subtract 1 second worth of ticks

            if (ticksUntilNext <= 0) {
                // Time to distribute loot
                distributeLoot();
                ticksUntilNext = timerTicks; // Reset timer
            }
        }, 20L, 20L);

        plugin.getLogger().info("[Loot] Loot timer started (" +
                TimeUtil.formatTicks(timerTicks) + " interval)");
    }

    /**
     * Stop the loot timer completely
     */
    public void stop() {
        if (lootTask != null) {
            lootTask.cancel();
            lootTask = null;
        }
    }

    /**
     * Pause loot timer (preserves remaining time)
     */
    public void pause() {
        if (lootTask != null) {
            lootTask.cancel();
            lootTask = null;
        }
        // ticksUntilNext is preserved
    }

    /**
     * Resume loot timer from where it paused
     */
    public void resume() {
        if (!enabled) return;
        if (lootTask != null) return; // Already running

        lootTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!enabled) return;

            ticksUntilNext -= 20;

            if (ticksUntilNext <= 0) {
                distributeLoot();
                ticksUntilNext = timerTicks;
            }
        }, 20L, 20L);
    }

    // ==================== TIMER CONTROL ====================

    /**
     * Set new timer duration
     * Updates INSTANTLY even if event is running
     */
    public void setTimer(String timeStr) {
        long newTicks = TimeUtil.parseToTicks(timeStr);
        if (newTicks <= 0) return;

        long oldTimer = this.timerTicks;
        this.timerTicks = newTicks;

        // If remaining time is more than new timer, reset to new timer
        if (ticksUntilNext > timerTicks) {
            ticksUntilNext = timerTicks;
        }

        plugin.getLogger().info("[Loot] Timer changed: " +
                TimeUtil.formatTicks(oldTimer) + " → " + TimeUtil.formatTicks(newTicks));
    }

    /**
     * Enable or disable the loot system
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            stop();
        }
    }

    /**
     * Check if loot system is enabled
     */
    public boolean isEnabled() {
        return enabled;
    }

    // ==================== FORMATTED TIME ====================

    /**
     * Get formatted time until next loot drop
     * Used by scoreboard
     */
    public String getNextLootFormatted() {
        if (!enabled) return "OFF";

        long seconds = Math.max(0, ticksUntilNext / 20);
        long minutes = seconds / 60;
        long secs = seconds % 60;

        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        } else {
            return secs + "s";
        }
    }

    /**
     * Get raw ticks until next loot
     */
    public long getTicksUntilNext() {
        return ticksUntilNext;
    }

    // ==================== LOOT DISTRIBUTION ====================

    /**
     * Distribute random loot to ALL alive non-OP players
     */
    private void distributeLoot() {
        var tracker = plugin.getPlayerTracker();

        List<Player> recipients = new ArrayList<>();
        for (Player player : tracker.getAlivePlayers()) {
            if (player == null || !player.isOnline()) continue;
            recipients.add(player);
        }

        if (recipients.isEmpty()) return;

        // Determine game phase
        boolean isEarlyGame = isEarlyGamePhase();
        int bonusChance = cfg().getInt("bonus-chance", 15);

        String broadcastMsg = cfg().getString("loot-broadcast",
                "{prefix-green}<gradient:#55BBFF:#3399FF>Random Loot</gradient> <gray>has been distributed!</gray>");
        plugin.getMessageManager().broadcastRaw(broadcastMsg);

        for (Player player : recipients) {
            giveRandomItem(player, isEarlyGame);

            if (random.nextInt(100) < bonusChance) {
                giveRandomItem(player, isEarlyGame);
                String bonusMsg = cfg().getString("loot-bonus",
                        "{prefix-green}<b><gradient:#FFD700:#FFA500>BONUS!</gradient></b> <white>Extra item!</white>");
                plugin.getMessageManager().sendRaw(player, bonusMsg);
            }
        }
    }

    /**
     * Check if we are still in early game phase
     */
    private boolean isEarlyGamePhase() {
        int earlyMinutes = cfg().getInt("early-boost-minutes", 10);
        long elapsedMillis = System.currentTimeMillis() - eventStartTime;
        return elapsedMillis < earlyMinutes * 60L * 1000L;
    }

    /**
     * Give one random item to a player
     */
    private void giveRandomItem(Player player, boolean earlyGame) {
        // Roll across master pool + custom pool combined
        int totalWeight = masterTotalWeight; // custom weights already added to masterTotalWeight
        if (totalWeight <= 0) return;

        int roll = random.nextInt(totalWeight);

        // Check if roll lands in custom items range
        // Custom items are at the end of the weight range
        int masterOnlyWeight = masterTotalWeight - customTotalWeight;
        if (roll >= masterOnlyWeight && !customPool.isEmpty()) {
            int customRoll = roll - masterOnlyWeight;
            int cumulative = 0;
            for (CustomLoot cl : customPool) {
                cumulative += cl.weight();
                if (customRoll < cumulative) {
                    int amount = cl.amounts().get(random.nextInt(cl.amounts().size()));
                    ItemStack customItem = cl.item().clone();
                    customItem.setAmount(amount);
                    giveOrDrop(player, customItem);
                    // Use display name for custom items
                    String displayName = customItem.hasItemMeta() && customItem.getItemMeta().hasDisplayName()
                            ? mm.serialize(customItem.getItemMeta().displayName())
                            : formatMaterialName(customItem.getType());
                    String msg = cfg().getString("loot-received",
                            "{prefix-green}<white>You received</white> <gradient:#55BBFF:#3399FF>{amount}x {item}</gradient><white>!</white>");
                    msg = msg.replace("{amount}", String.valueOf(amount)).replace("{item}", displayName);
                    plugin.getMessageManager().sendRaw(player, msg);
                    playLootSound(player);
                    return;
                }
            }
        }

        // Normal weighted pick from master pool
        WeightedLoot selected;
        if (earlyGame && !earlyPool.isEmpty() && earlyTotalWeight > 0) {
            int earlyChance = cfg().getInt("early-boost-chance", 65);
            if (random.nextInt(100) < earlyChance) {
                selected = pickWeightedRandom(earlyPool, earlyTotalWeight);
            } else {
                selected = pickWeightedRandom(masterPool, masterOnlyWeight);
            }
        } else {
            selected = pickWeightedRandom(masterPool, masterOnlyWeight);
        }

        if (selected == null) return;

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
        if (item == null) return;

        giveOrDrop(player, item);
        sendLootReceivedMessage(player, item);
        playLootSound(player);

        boolean isSpear = item.getType().name().contains("SPEAR");
        if (isSpear) {
            int arrowAmt = 16 + random.nextInt(17);
            ItemStack arrows = new ItemStack(Material.ARROW, arrowAmt);
            giveOrDrop(player, arrows);
            sendLootReceivedMessage(player, arrows);
            ItemStack food = new ItemStack(Material.BREAD, 8 + random.nextInt(9));
            giveOrDrop(player, food);
            sendLootReceivedMessage(player, food);
        }
    }

    /**
     * Pick a random entry from weighted pool
     */
    private WeightedLoot pickWeightedRandom(List<WeightedLoot> pool, int totalWeight) {
        if (pool.isEmpty() || totalWeight <= 0) return null;

        int roll = random.nextInt(totalWeight);
        int cumulative = 0;

        for (WeightedLoot entry : pool) {
            cumulative += entry.weight;
            if (roll < cumulative) {
                // Skip bonus-only items in normal rolls
                if (entry.bonusOnly) continue;
                return entry;
            }
        }

        // Fallback to last non-bonus item
        for (int i = pool.size() - 1; i >= 0; i--) {
            if (!pool.get(i).bonusOnly) {
                return pool.get(i);
            }
        }

        return pool.get(0);
    }

    // ==================== ITEM BUILDING ====================

    /**
     * Build an ItemStack from a WeightedLoot definition
     */
    private ItemStack buildItemStack(WeightedLoot loot) {
        if (loot.material == null) return null;

        // Pick random amount
        int amount = 1;
        if (loot.amounts != null && !loot.amounts.isEmpty()) {
            amount = loot.amounts.get(random.nextInt(loot.amounts.size()));
        }

        ItemStack item = new ItemStack(loot.material, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        // Apply enchantments
        Map<Enchantment, List<Integer>> enchantsToApply = loot.enchantments;

        // 50% chance to use alternate enchantments if available
        if (loot.altEnchantments != null && !loot.altEnchantments.isEmpty()) {
            if (random.nextBoolean()) {
                enchantsToApply = loot.altEnchantments;
            }
        }

        if (enchantsToApply != null && !enchantsToApply.isEmpty()) {
            for (Map.Entry<Enchantment, List<Integer>> enchantEntry : enchantsToApply.entrySet()) {
                Enchantment enchant = enchantEntry.getKey();
                List<Integer> levels = enchantEntry.getValue();

                if (enchant == null || levels == null || levels.isEmpty()) continue;

                int level = levels.get(random.nextInt(levels.size()));
                meta.addEnchant(enchant, level, true);
            }
        }

        // Apply custom display name
        if (loot.customName != null && !loot.customName.isEmpty()) {
            meta.displayName(mm.deserialize(loot.customName));
        }

        item.setItemMeta(meta);
        return item;
    }

    // ==================== GIVE OR DROP ====================

    /**
     * Try to add item to player inventory
     * If full, drop on ground with message
     */
    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.clone());

        if (!overflow.isEmpty()) {
            // Inventory full - drop items on ground
            for (ItemStack dropItem : overflow.values()) {
                Item droppedEntity = player.getWorld().dropItemNaturally(
                        player.getLocation(), dropItem);
                droppedEntity.setPickupDelay(0); // Instant pickup
                droppedEntity.setOwner(player.getUniqueId());
            }

            // Send inventory full message
            String itemName = formatMaterialName(item.getType());
            String dropMsg = cfg().getString("loot-dropped",
                    "{prefix}<red>Your {item} dropped on the ground!</red>");
            dropMsg = dropMsg.replace("{item}", itemName);
            plugin.getMessageManager().sendRaw(player, dropMsg);

            // Play inventory full sound
            playInventoryFullSound(player);
        }
    }

    // ==================== MESSAGES & SOUNDS ====================

    /**
     * Send loot received message to player
     */
    private void sendLootReceivedMessage(Player player, ItemStack item) {
        String itemName = formatMaterialName(item.getType());
        int amount = item.getAmount();

        String msg = cfg().getString("loot-received",
                "{prefix-green}<white>You received</white> <gradient:#55BBFF:#3399FF>{amount}x {item}</gradient><white>!</white>");
        msg = msg.replace("{amount}", String.valueOf(amount)).replace("{item}", itemName);
        plugin.getMessageManager().sendRaw(player, msg);

        // Actionbar notification
        String abMsg = "<b><gradient:#55BBFF:#3399FF>+" + amount + "x " + itemName + "</gradient></b>";
        Component abComp = mm.deserialize(abMsg);
        ActionBarUtil.showTemporary(plugin, player, abComp, 40);
    }

    /**
     * Play loot receive sound
     */
    private void playLootSound(Player player) {
        try {
            String soundName = cfg().getString("loot-receive-sound", "ENTITY_PLAYER_LEVELUP");
            float volume = (float) cfg().getDouble("loot-receive-sound-volume", 0.7);
            float pitch = (float) cfg().getDouble("loot-receive-sound-pitch", 1.5);

            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Loot] Invalid loot receive sound in config");
        }
    }

    /**
     * Play inventory full sound
     */
    private void playInventoryFullSound(Player player) {
        try {
            String soundName = cfg().getString("inventory-full-sound", "ENTITY_ITEM_PICKUP");
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, 1.0f, 0.5f);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("[Loot] Invalid inventory full sound in config");
        }
    }

    /**
     * Format material name to readable string
     * Example: DIAMOND_SWORD → Diamond Sword
     */
    private String formatMaterialName(Material mat) {
        String name = mat.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder sb = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;
            sb.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1) {
                sb.append(word.substring(1));
            }
            sb.append(" ");
        }

        return sb.toString().trim();
    }

    // ==================== CUSTOM ITEMS ====================

    // Custom items pool: list of (ItemStack, weight)
    private final List<CustomLoot> customPool = new ArrayList<>();
    private int customTotalWeight = 0;

    private record CustomLoot(ItemStack item, int weight, List<Integer> amounts, String state) {}

    private void loadCustomItems() {
        customPool.clear();
        customTotalWeight = 0;

        addCustomIfEnabled("bridge",      () -> CustomItemManager.createBridge(plugin, 1),      12, List.of(1, 3, 5));
        addCustomIfEnabled("platform",    () -> CustomItemManager.createPlatform(plugin, 1),    8,  List.of(1, 2, 3));
        addCustomIfEnabled("grapple",     () -> CustomItemManager.createGrapple(plugin, 1),     10, List.of(1));
        addCustomIfEnabled("speedboost",  () -> CustomItemManager.createSpeedBoost(plugin, 1),  8,  List.of(1, 2, 3));

        plugin.getLogger().info("[Loot] Custom items loaded into pool: " + customPool.size() + " items");
    }

    private void addCustomIfEnabled(String key, java.util.function.Supplier<ItemStack> creator,
                                    int defaultChance, List<Integer> defaultAmounts) {
        // "disabled" = off completely, "loot-only" = only in loot (not usable), "enabled" = both
        String state = cfg().getString("custom-items." + key + ".state", "enabled");
        if ("disabled".equalsIgnoreCase(state)) return;

        int chance = cfg().getInt("custom-items." + key + ".chance", defaultChance);
        List<Integer> amounts = cfg().getIntegerList("custom-items." + key + ".amounts");
        if (amounts.isEmpty()) amounts = defaultAmounts;

        customPool.add(new CustomLoot(creator.get(), chance, amounts, state));
        customTotalWeight += chance;
        masterTotalWeight += chance;
    }

    /** Returns the state of a custom item: "enabled", "loot-only", or "disabled" */
    public String getCustomItemState(String key) {
        return cfg().getString("custom-items." + key + ".state", "enabled");
    }

    /** Sets the state of a custom item and rebuilds pools */
    public void setCustomItemState(String key, String state) {
        cfg().set("custom-items." + key + ".state", state);
        // Save loot.yml
        try {
            ((org.bukkit.configuration.file.YamlConfiguration) cfg())
                .save(new java.io.File(plugin.getDataFolder(), "loot.yml"));
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("[Loot] Failed to save loot.yml: " + e.getMessage());
        }
        buildPools();
    }

    // ==================== DATA CLASS ====================

    /**
     * Represents one possible loot drop with weight and properties
     *
     * @param material         The item material
     * @param weight           Chance weight (higher = more common)
     * @param amounts          Possible stack sizes to pick from
     * @param enchantments     Primary enchantments with level options
     * @param altEnchantments  Alternate enchantments (50% chance to use instead)
     * @param customName       Custom display name (MiniMessage format)
     * @param bonusOnly        If true, only given as bonus item
     * @param isCombo          If true, gives multiple items together
     * @param comboMaterials   List of materials for combo drops
     */
    private record WeightedLoot(
            Material material,
            int weight,
            List<Integer> amounts,
            Map<Enchantment, List<Integer>> enchantments,
            Map<Enchantment, List<Integer>> altEnchantments,
            String customName,
            boolean bonusOnly,
            boolean isCombo,
            List<Material> comboMaterials
    ) {}
}