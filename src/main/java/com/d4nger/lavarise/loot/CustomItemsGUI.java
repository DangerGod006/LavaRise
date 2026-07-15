package com.d4nger.lavarise.loot;

import com.d4nger.lavarise.DGLavaRise;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/loot/CustomItemsGUI.class */
public class CustomItemsGUI implements InventoryHolder, Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String[] KEYS = {"bridge", "platform", "grapple", "speedboost", "clutchtotem"};
    private static final String[] STATES = {"enabled", "loot-only", "disabled"};
    private static final int[] DISPLAY_SLOTS = {10, 12, 14, 28, 30};
    private static final int[] GIVE_SLOTS = {19, 21, 23, 37, 39};
    private static final int[] TOGGLE_SLOTS = {20, 22, 24, 38, 40};
    private final DGLavaRise plugin;
    private Inventory inv;

    public CustomItemsGUI(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        this.inv = buildInventory();
        player.openInventory(this.inv);
    }

    private Inventory buildInventory() {
        Inventory gui = Bukkit.createInventory(this, 54, n("<dark_gray>◆ </dark_gray><gradient:#FF6600:#FF0000><b>ᴄᴜꜱᴛᴏᴍ ɪᴛᴇᴍꜱ ᴍᴀɴᴀɢᴇʀ</b></gradient><dark_gray> ◆</dark_gray>"));
        ItemStack border = glass(Material.BLACK_STAINED_GLASS_PANE, " ");
        ItemStack fill = glass(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            gui.setItem(i, border);
        }
        for (int row = 1; row <= 4; row++) {
            for (int col = 1; col <= 7; col++) {
                gui.setItem((row * 9) + col, fill);
            }
        }
        gui.setItem(4, makeHeaderItem());
        gui.setItem(49, makeInfoItem());
        for (int i2 = 0; i2 < KEYS.length; i2++) {
            String key = KEYS[i2];
            String state = this.plugin.getLootManager().getCustomItemState(key);
            gui.setItem(DISPLAY_SLOTS[i2], getDisplayItem(key));
            gui.setItem(GIVE_SLOTS[i2], makeGiveButton(key));
            gui.setItem(TOGGLE_SLOTS[i2], makeToggleButton(key, state));
        }
        return gui;
    }

    private ItemStack makeHeaderItem() {
        return makeItem(Material.NETHER_STAR, n("<gradient:#FFD700:#FFA500><b>✦ ᴄᴜꜱᴛᴏᴍ ɪᴛᴇᴍꜱ</b></gradient>"), nl("<gray>Manage LavaRise custom loot items</gray>", "<gray>Give items or change their state</gray>"));
    }

    private ItemStack makeInfoItem() {
        return makeItem(Material.BOOK, n("<gradient:#55BBFF:#3399FF><b>ɪɴꜰᴏ</b></gradient>"), nl("<green>Enabled</green> <dark_gray>→</dark_gray> <gray>loot + usable</gray>", "<yellow>Loot Only</yellow> <dark_gray>→</dark_gray> <gray>drops but cannot be used</gray>", "<red>Disabled</red> <dark_gray>→</dark_gray> <gray>removed completely</gray>"));
    }

    private ItemStack getDisplayItem(String key) {
        switch (key) {
            case "bridge":
                return CustomItemManager.createBridge(this.plugin, 1);
            case "platform":
                return CustomItemManager.createPlatform(this.plugin, 1);
            case "grapple":
                return CustomItemManager.createGrapple(this.plugin, 1);
            case "speedboost":
                return CustomItemManager.createSpeedBoost(this.plugin, 1);
            case "clutchtotem":
                return CustomItemManager.createClutchTotem(this.plugin, 1);
            default:
                return new ItemStack(Material.BARRIER);
        }
    }

    private ItemStack makeGiveButton(String key) {
        return makeItem(Material.LIME_CONCRETE, n("<green><b>▶ ɢɪᴠᴇ ɪᴛᴇᴍ</b></green>"), nl("<gray>Click to receive</gray>", "<green>" + getSmallCapsLabel(key) + "</green>", "", "<dark_gray>Works regardless of state</dark_gray>"));
    }

    private ItemStack makeToggleButton(String key, String state) {
        Material mat;
        String stateLabel;
        String stateColor;
        String nextLabel;
        switch (state) {
            case "enabled":
                mat = Material.GREEN_CONCRETE;
                stateLabel = "ᴇɴᴀʙʟᴇᴅ";
                stateColor = "<green>";
                nextLabel = "<yellow>ʟᴏᴏᴛ-ᴏɴʟʏ</yellow>";
                break;
            case "loot-only":
                mat = Material.YELLOW_CONCRETE;
                stateLabel = "ʟᴏᴏᴛ ᴏɴʟʏ";
                stateColor = "<yellow>";
                nextLabel = "<red>ᴅɪꜱᴀʙʟᴇᴅ</red>";
                break;
            default:
                mat = Material.RED_CONCRETE;
                stateLabel = "ᴅɪꜱᴀʙʟᴇᴅ";
                stateColor = "<red>";
                nextLabel = "<green>ᴇɴᴀʙʟᴇᴅ</green>";
                break;
        }
        return makeItem(mat, n(stateColor + "<b>◈ " + stateLabel + "</b>"), nl("<gray>Item:</gray> <white>" + getSmallCapsLabel(key) + "</white>", "<gray>Status:</gray> " + stateColor + stateLabel, "", "<gray>Click to switch → " + nextLabel + "</gray>"));
    }

    private String nextState(String current) {
        for (int i = 0; i < STATES.length; i++) {
            if (STATES[i].equals(current)) {
                return STATES[(i + 1) % STATES.length];
            }
        }
        return "enabled";
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof CustomItemsGUI) {
            event.setCancelled(true);
            HumanEntity whoClicked = event.getWhoClicked();
            if (whoClicked instanceof Player) {
                Player player = (Player) whoClicked;
                int slot = event.getRawSlot();
                if (slot < 0 || slot >= 54) {
                    return;
                }
                for (int i = 0; i < KEYS.length; i++) {
                    if (slot == GIVE_SLOTS[i]) {
                        handleGive(player, KEYS[i]);
                        return;
                    } else {
                        if (slot == TOGGLE_SLOTS[i]) {
                            handleToggle(player, KEYS[i], event.getInventory());
                            return;
                        }
                    }
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.35f, 1.5f);
            }
        }
    }

    private void handleGive(Player player, String key) {
        ItemStack item = getDisplayItem(key);
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(new ItemStack[]{item});
        if (!leftover.isEmpty()) {
            for (ItemStack leftoverItem : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftoverItem);
            }
        }
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.4f);
        String itemName = getSmallCapsLabel(key);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            itemName = (String) MM.serialize(meta.displayName());
        }
        this.plugin.getMessageManager().sendRaw(player, "<gray>Received </gray>" + itemName + "<gray>!</gray>");
    }

    private void handleToggle(Player player, String key, Inventory inventory) {
        String str;
        String current = this.plugin.getLootManager().getCustomItemState(key);
        String next = nextState(current);
        this.plugin.getLootManager().setCustomItemState(key, next);
        int i = 0;
        while (true) {
            if (i >= KEYS.length) {
                break;
            }
            if (!KEYS[i].equals(key)) {
                i++;
            } else {
                inventory.setItem(TOGGLE_SLOTS[i], makeToggleButton(key, next));
                break;
            }
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
        switch (next) {
            case "enabled":
                str = "<green>ᴇɴᴀʙʟᴇᴅ</green> <gray>(loot + usable)</gray>";
                break;
            case "loot-only":
                str = "<yellow>ʟᴏᴏᴛ ᴏɴʟʏ</yellow> <gray>(drops only)</gray>";
                break;
            default:
                str = "<red>ᴅɪꜱᴀʙʟᴇᴅ</red> <gray>(removed)</gray>";
                break;
        }
        String stateMsg = str;
        this.plugin.getMessageManager().sendRaw(player, "<white>" + getSmallCapsLabel(key) + "</white><dark_gray> → </dark_gray>" + stateMsg);
    }

    private String getSmallCapsLabel(String key) {
        switch (key) {
            case "bridge":
                return "⚡ ʙʀɪᴅɢᴇ";
            case "platform":
                return "🛡 ʟᴀᴠᴀ ᴘʟᴀᴛꜰᴏʀᴍ";
            case "grapple":
                return "🪝 ɢʀᴀᴘᴘʟᴇ ʜᴏᴏᴋ";
            case "speedboost":
                return "⤴ ᴊᴜᴍᴘ ʙᴏᴏꜱᴛ";
            case "clutchtotem":
                return "🪂 ᴄʟᴜᴛᴄʜ ᴛᴏᴛᴇᴍ";
            default:
                return key;
        }
    }

    private Component n(String miniMsg) {
        return MM.deserialize("<!italic>" + miniMsg).decoration(TextDecoration.ITALIC, false);
    }

    private List<Component> nl(String... lines) {
        return Arrays.stream(lines).map(l -> {
            return MM.deserialize("<!italic>" + l).decoration(TextDecoration.ITALIC, false);
        }).toList();
    }

    private ItemStack glass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(n(name));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack makeItem(Material mat, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @NotNull
    public Inventory getInventory() {
        return this.inv != null ? this.inv : Bukkit.createInventory(this, 54);
    }
}
