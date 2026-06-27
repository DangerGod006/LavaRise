package com.d4nger.lavarise.loot;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class CustomItemsGUI implements InventoryHolder, Listener {

    // ── Single shared MiniMessage instance ───────────────────────────────────
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final String[] KEYS   = {"bridge", "platform", "grapple", "speedboost"};
    private static final String[] STATES = {"enabled", "loot-only", "disabled"};

    private final DGLavaRise plugin;
    private Inventory inv;

    public CustomItemsGUI(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Open
    // ─────────────────────────────────────────────────────────────────────────

    public void open(Player player) {
        inv = buildInventory();
        player.openInventory(inv);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Build inventory
    // ─────────────────────────────────────────────────────────────────────────

    private Inventory buildInventory() {
        Inventory gui = Bukkit.createInventory(this, 54,
                n("<dark_gray>◆ </dark_gray>"
                        + "<gradient:#FF6600:#FF0000><b>ᴄᴜꜱᴛᴏᴍ ɪᴛᴇᴍꜱ ᴍᴀɴᴀɢᴇʀ</b></gradient>"
                        + "<dark_gray> ◆</dark_gray>"));

        // Full border — black glass
        ItemStack border = glass(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) gui.setItem(i, border);

        // Inner fill — gray glass
        ItemStack fill = glass(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int row = 1; row <= 4; row++)
            for (int col = 1; col <= 7; col++)
                gui.setItem(row * 9 + col, fill);

        // Slot layout per item:  display | give | toggle
        int[] itemSlots   = {11, 20, 29, 38};
        int[] giveSlots   = {13, 22, 31, 40};
        int[] toggleSlots = {15, 24, 33, 42};

        for (int i = 0; i < KEYS.length; i++) {
            String key   = KEYS[i];
            String state = plugin.getLootManager().getCustomItemState(key);
            gui.setItem(itemSlots[i],   getDisplayItem(key));
            gui.setItem(giveSlots[i],   makeGiveButton(key));
            gui.setItem(toggleSlots[i], makeToggleButton(key, state));
        }

        return gui;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Display item (actual custom item)
    // ─────────────────────────────────────────────────────────────────────────

    private ItemStack getDisplayItem(String key) {
        return switch (key) {
            case "bridge"     -> CustomItemManager.createBridge(plugin, 1);
            case "platform"   -> CustomItemManager.createPlatform(plugin, 1);
            case "grapple"    -> CustomItemManager.createGrapple(plugin, 1);
            case "speedboost" -> CustomItemManager.createSpeedBoost(plugin, 1);
            default           -> new ItemStack(Material.BARRIER);
        };
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Give button
    // ─────────────────────────────────────────────────────────────────────────

    private ItemStack makeGiveButton(String key) {
        return makeItem(
                Material.LIME_CONCRETE,
                n("<green><b>▶ ɢɪᴠᴇ ɪᴛᴇᴍ</b></green>"),
                nl(
                        "<gray>Click to receive</gray>",
                        "<green>" + getSmallCapsLabel(key) + "</green>",
                        "",
                        "<dark_gray>Works regardless of state</dark_gray>"
                ));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Toggle button
    // ─────────────────────────────────────────────────────────────────────────

    private ItemStack makeToggleButton(String key, String state) {
        Material mat;
        String stateLabel;
        String stateColor;
        String nextLabel;

        switch (state) {
            case "enabled" -> {
                mat        = Material.GREEN_CONCRETE;
                stateLabel = "ᴇɴᴀʙʟᴇᴅ";
                stateColor = "<green>";
                nextLabel  = "<yellow>ʟᴏᴏᴛ-ᴏɴʟʏ</yellow>";
            }
            case "loot-only" -> {
                mat        = Material.YELLOW_CONCRETE;
                stateLabel = "ʟᴏᴏᴛ ᴏɴʟʏ";
                stateColor = "<yellow>";
                nextLabel  = "<red>ᴅɪꜱᴀʙʟᴇᴅ</red>";
            }
            default -> {
                mat        = Material.RED_CONCRETE;
                stateLabel = "ᴅɪꜱᴀʙʟᴇᴅ";
                stateColor = "<red>";
                nextLabel  = "<green>ᴇɴᴀʙʟᴇᴅ</green>";
            }
        }

        return makeItem(
                mat,
                n(stateColor + "<b>◈ " + stateLabel + "</b>"),
                nl(
                        "",
                        "<gray>ꜱᴛᴀᴛᴜꜱ: " + stateColor + stateLabel + "</gray>",
                        "",
                        "<green>ᴇɴᴀʙʟᴇᴅ</green>   <dark_gray>→</dark_gray> <gray>ɪɴ ʟᴏᴏᴛ + ᴜꜱᴀʙʟᴇ</gray>",
                        "<yellow>ʟᴏᴏᴛ ᴏɴʟʏ</yellow> <dark_gray>→</dark_gray> <gray>ɪɴ ʟᴏᴏᴛ, ɴᴏᴛ ᴜꜱᴀʙʟᴇ</gray>",
                        "<red>ᴅɪꜱᴀʙʟᴇᴅ</red>   <dark_gray>→</dark_gray> <gray>ʀᴇᴍᴏᴠᴇᴅ ᴄᴏᴍᴘʟᴇᴛᴇʟʏ</gray>",
                        "",
                        "<gray>ᴄʟɪᴄᴋ → " + nextLabel + "</gray>"
                ));
    }

    private String nextState(String current) {
        for (int i = 0; i < STATES.length; i++)
            if (STATES[i].equals(current))
                return STATES[(i + 1) % STATES.length];
        return "enabled";
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Click handler
    // ─────────────────────────────────────────────────────────────────────────

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomItemsGUI)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        int[] giveSlots   = {13, 22, 31, 40};
        int[] toggleSlots = {15, 24, 33, 42};

        for (int i = 0; i < KEYS.length; i++) {
            if (slot == giveSlots[i])   { handleGive(player, KEYS[i]);                        return; }
            if (slot == toggleSlots[i]) { handleToggle(player, KEYS[i], event.getInventory()); return; }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Give handler
    // ─────────────────────────────────────────────────────────────────────────

    private void handleGive(Player player, String key) {
        ItemStack item = getDisplayItem(key);

        // Give to player, drop overflow on ground
        var leftover = player.getInventory().addItem(item);
        if (!leftover.isEmpty()) {
            for (ItemStack leftoverItem : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftoverItem);
            }
        }

        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.4f);

        // Get display name safely via MM serialize
        String itemName = getSmallCapsLabel(key);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            itemName = MM.serialize(meta.displayName());
        }

        plugin.getMessageManager().sendRaw(player,
                "<gray>Received </gray>" + itemName + "<gray>!</gray>");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Toggle handler
    // ─────────────────────────────────────────────────────────────────────────

    private void handleToggle(Player player, String key, Inventory inventory) {
        String current = plugin.getLootManager().getCustomItemState(key);
        String next    = nextState(current);
        plugin.getLootManager().setCustomItemState(key, next);

        // Refresh toggle button in GUI
        int[] toggleSlots = {15, 24, 33, 42};
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) {
                inventory.setItem(toggleSlots[i], makeToggleButton(key, next));
                break;
            }
        }

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);

        String stateMsg = switch (next) {
            case "enabled"   ->
                    "<green>ᴇɴᴀʙʟᴇᴅ</green> <gray>(ɪɴ ʟᴏᴏᴛ + ᴜꜱᴀʙʟᴇ)</gray>";
            case "loot-only" ->
                    "<yellow>ʟᴏᴏᴛ ᴏɴʟʏ</yellow> <gray>(ɪɴ ʟᴏᴏᴛ, ɴᴏᴛ ᴜꜱᴀʙʟᴇ)</gray>";
            default          ->
                    "<red>ᴅɪꜱᴀʙʟᴇᴅ</red> <gray>(ʀᴇᴍᴏᴠᴇᴅ ᴄᴏᴍᴘʟᴇᴛᴇʟʏ)</gray>";
        };

        plugin.getMessageManager().sendRaw(player,
                "<white>" + getSmallCapsLabel(key) + "</white>"
                        + " <dark_gray>→</dark_gray> " + stateMsg);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private String getSmallCapsLabel(String key) {
        return switch (key) {
            case "bridge"     -> "⚡ ʙʀɪᴅɢᴇ";
            case "platform"   -> "🛡 ʟᴀᴠᴀ ᴘʟᴀᴛꜰᴏʀᴍ";
            case "grapple"    -> "🪝 ɢʀᴀᴘᴘʟᴇ ʜᴏᴏᴋ";
            case "speedboost" -> "⚡ ꜱᴘᴇᴇᴅ ʙᴏᴏꜱᴛ";
            default           -> key;
        };
    }

    /**
     * Deserialize a MiniMessage string into a non-italic Component.
     * Uses the class-level MM constant — no local variable needed.
     */
    private Component n(String miniMsg) {
        return MM.deserialize("<!italic>" + miniMsg)
                .decoration(TextDecoration.ITALIC, false);
    }

    /**
     * Build a non-italic lore list from MiniMessage strings.
     */
    private List<Component> nl(String... lines) {
        return Arrays.stream(lines)
                .map(l -> MM.deserialize("<!italic>" + l)
                        .decoration(TextDecoration.ITALIC, false))
                .toList();
    }

    /** Plain glass pane with a name. */
    private ItemStack glass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(n(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    /** Generic item builder with name + lore. */
    private ItemStack makeItem(Material mat, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv != null ? inv : Bukkit.createInventory(this, 54);
    }
}