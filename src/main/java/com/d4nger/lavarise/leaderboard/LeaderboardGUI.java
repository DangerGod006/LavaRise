package com.d4nger.lavarise.leaderboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.util.TimeUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author WAHAJ
 */
public class LeaderboardGUI {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    // Slots inside the border where player heads go (28 per page)
    // Row 1: 10,11,12,13,14,15,16
    // Row 2: 19,20,21,22,23,24,25
    // Row 3: 28,29,30,31,32,33,34
    // Row 4: 37,38,39,40,41,42,43
    private static final int[] HEAD_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private static final int HEADS_PER_PAGE = HEAD_SLOTS.length; // 28

    // Border slots for 6-row inventory (54 slots)
    private static final int[] BORDER_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,     // Top row
            9, 17,                            // Sides row 2
            18, 26,                           // Sides row 3
            27, 35,                           // Sides row 4
            36, 44,                           // Sides row 5
            45, 46, 47, 48, 49, 50, 51, 52, 53  // Bottom row
    };

    public LeaderboardGUI(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    /**
     * Open the leaderboard GUI for a player at page 1
     */
    public void open(Player player) {
        open(player, 1);
    }

    /**
     * Open the leaderboard GUI at specific page
     */
    public void open(Player player, int page) {
        List<LeaderboardManager.LeaderboardEntry> allEntries = plugin.getLeaderboardManager().getTopPlayers();

        int totalPages = Math.max(1, (int) Math.ceil((double) allEntries.size() / HEADS_PER_PAGE));
        page = Math.max(1, Math.min(page, totalPages));

        // GUI Title with page info
        String titleRaw = plugin.getConfig().getString("gui.leaderboard.title",
                "<b><gradient:#FFB000:#F2A619>LEADERBOARD</gradient></b>");
        Component title = mm.deserialize(titleRaw + " <dark_gray>(" + page + "/" + totalPages + ")</dark_gray>");

        int rows = plugin.getConfig().getInt("gui.leaderboard.rows", 6);
        Inventory gui = Bukkit.createInventory(new LeaderboardHolder(page, totalPages), rows * 9, title);

        // ══════ FILL BORDER ══════
        ItemStack borderGlass = createGlassPane(
                plugin.getConfig().getString("gui.leaderboard.border-glass", "BLACK_STAINED_GLASS_PANE"),
                plugin.getConfig().getString("gui.leaderboard.border-name", " "));

        for (int slot : BORDER_SLOTS) {
            if (slot < gui.getSize()) {
                gui.setItem(slot, borderGlass);
            }
        }

        // ══════ FILL EMPTY HEAD SLOTS ══════
        ItemStack fillGlass = createGlassPane(
                plugin.getConfig().getString("gui.leaderboard.fill-glass", "GRAY_STAINED_GLASS_PANE"),
                plugin.getConfig().getString("gui.leaderboard.fill-name", " "));

        for (int slot : HEAD_SLOTS) {
            if (slot < gui.getSize()) {
                gui.setItem(slot, fillGlass);
            }
        }

        // ══════ STATS ITEM (top center) ══════
        int statsSlot = plugin.getConfig().getInt("gui.leaderboard.stats-slot", 4);
        gui.setItem(statsSlot, createStatsItem(allEntries));

        // ══════ PLACE PLAYER HEADS ══════
        int startIndex = (page - 1) * HEADS_PER_PAGE;

        for (int i = 0; i < HEADS_PER_PAGE; i++) {
            int dataIndex = startIndex + i;
            if (dataIndex >= allEntries.size()) {
                break;
            }

            LeaderboardManager.LeaderboardEntry entry = allEntries.get(dataIndex);
            int rank = dataIndex + 1;

            ItemStack head = createPlayerHead(entry, rank);
            gui.setItem(HEAD_SLOTS[i], head);
        }

        // ══════ NAVIGATION BUTTONS ══════

        // Previous page button
        if (page > 1) {
            int prevSlot = plugin.getConfig().getInt("gui.leaderboard.prev-page-slot", 45);
            gui.setItem(prevSlot, createNavButton(
                    plugin.getConfig().getString("gui.leaderboard.prev-page-item", "ARROW"),
                    plugin.getConfig().getString("gui.leaderboard.prev-page-name",
                            "<gradient:#FF6666:#FF3333>← Previous Page</gradient>"),
                    page - 1, totalPages, "prev"));
        }

        // Next page button
        if (page < totalPages) {
            int nextSlot = plugin.getConfig().getInt("gui.leaderboard.next-page-slot", 53);
            gui.setItem(nextSlot, createNavButton(
                    plugin.getConfig().getString("gui.leaderboard.next-page-item", "ARROW"),
                    plugin.getConfig().getString("gui.leaderboard.next-page-name",
                            "<gradient:#66FF66:#33CC33>Next Page →</gradient>"),
                    page + 1, totalPages, "next"));
        }

        // Page info (center bottom)
        int pageInfoSlot = plugin.getConfig().getInt("gui.leaderboard.page-info-slot", 49);
        gui.setItem(pageInfoSlot, createPageInfo(page, totalPages));

        // Close button
        int closeSlot = plugin.getConfig().getInt("gui.leaderboard.close-slot", 49);
        if (closeSlot != pageInfoSlot) {
            gui.setItem(closeSlot, createCloseButton());
        }

        // ══════ OPEN ══════
        player.openInventory(gui);

        // Play open sound
        playGuiSound(player, "gui-open");
    }

    // ══════════════════════════════════════
    //   ITEM CREATION METHODS
    // ══════════════════════════════════════

    /**
     * Create a player head with full stats lore
     */
    private ItemStack createPlayerHead(LeaderboardManager.LeaderboardEntry entry, int rank) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        // Set skull owner
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(entry.name()));

        // Display name based on rank
        String nameFormat;
        if (rank == 1) {
            nameFormat = plugin.getConfig().getString("gui.leaderboard.rank-1-name",
                    "<b><gradient:#FFD700:#FFAA00:#FFD700>⭐ #{rank} {player}</gradient></b>");
        } else if (rank == 2) {
            nameFormat = plugin.getConfig().getString("gui.leaderboard.rank-2-name",
                    "<b><gradient:#C0C0C0:#E0E0E0:#C0C0C0>#{rank} {player}</gradient></b>");
        } else if (rank == 3) {
            nameFormat = plugin.getConfig().getString("gui.leaderboard.rank-3-name",
                    "<b><gradient:#CD853F:#DEB887:#CD853F>#{rank} {player}</gradient></b>");
        } else {
            nameFormat = plugin.getConfig().getString("gui.leaderboard.rank-default-name",
                    "<gradient:#AAAAAA:#CCCCCC>#{rank} {player}</gradient>");
        }

        nameFormat = nameFormat
                .replace("{rank}", String.valueOf(rank))
                .replace("{player}", entry.name());

        meta.displayName(noItalic(nameFormat));

        // Build lore from config
        List<Component> lore = new ArrayList<>();
        String symbol = plugin.getConfig().getString("economy.money-symbol", "₹");

        // Format survival time
        String survivalFormatted = TimeUtil.formatMillis(entry.survivalTime());

        List<String> loreFormat = plugin.getConfig().getStringList("gui.leaderboard.head-lore");
        if (loreFormat.isEmpty()) {
            // Default lore if config empty
            loreFormat = Arrays.asList(
                    "",
                    " <gradient:#FFD700:#FFA500>Tournament Stats</gradient>",
                    " <dark_gray>━━━━━━━━━━━━━━━━</dark_gray>",
                    "",
                    " <gradient:#FF6B35:#FF3333>■</gradient> <gray>Rank:</gray> <white>#{rank}</white>",
                    " <gradient:#FF6B35:#FF3333>■</gradient> <gray>Kills:</gray> <gradient:#FF6666:#FF3333>{kills}</gradient>",
                    " <gradient:#66FF66:#33CC33>■</gradient> <gray>Money:</gray> <gradient:#66FF66:#33CC33>{symbol}{money}</gradient>",
                    " <gradient:#55BBFF:#3399FF>■</gradient> <gray>Survived:</gray> <gradient:#55BBFF:#3399FF>{time}</gradient>",
                    "",
                    " <dark_gray>━━━━━━━━━━━━━━━━</dark_gray>",
                    ""
            );
        }

        for (String loreLine : loreFormat) {
            String processed = loreLine
                    .replace("{rank}", String.valueOf(rank))
                    .replace("{player}", entry.name())
                    .replace("{kills}", String.valueOf(entry.kills()))
                    .replace("{money}", String.valueOf(entry.money()))
                    .replace("{symbol}", symbol)
                    .replace("{time}", survivalFormatted);

            lore.add(noItalic(processed));
        }

        meta.lore(lore);

        // Custom model data to identify as leaderboard head
        meta.setCustomModelData(88881);

        head.setItemMeta(meta);
        return head;
    }

    /**
     * Create stats overview item (Nether Star)
     */
    private ItemStack createStatsItem(List<LeaderboardManager.LeaderboardEntry> allEntries) {
        String matName = plugin.getConfig().getString("gui.leaderboard.stats-item", "NETHER_STAR");
        Material mat;
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.NETHER_STAR;
        }

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();

        String nameRaw = plugin.getConfig().getString("gui.leaderboard.stats-name",
                "<b><gradient:#FFD700:#FFA500>Tournament Stats</gradient></b>");
        meta.displayName(noItalic(nameRaw));

        // Calculate totals
        int totalPlayers = allEntries.size();
        int totalKills = allEntries.stream().mapToInt(LeaderboardManager.LeaderboardEntry::kills).sum();
        int totalMoney = allEntries.stream().mapToInt(LeaderboardManager.LeaderboardEntry::money).sum();
        String symbol = plugin.getConfig().getString("economy.money-symbol", "₹");

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gradient:#FFD700:#FFA500>Overall Statistics</gradient>"));
        lore.add(noItalic(" <dark_gray>━━━━━━━━━━━━━━━━━━</dark_gray>"));
        lore.add(Component.empty());
        lore.add(noItalic(" <gradient:#55BBFF:#3399FF>■</gradient> <gray>Total Players:</gray> <white>" + totalPlayers + "</white>"));
        lore.add(noItalic(" <gradient:#FF6B35:#FF3333>■</gradient> <gray>Total Kills:</gray> <white>" + totalKills + "</white>"));
        lore.add(noItalic(" <gradient:#66FF66:#33CC33>■</gradient> <gray>Total Money:</gray> <white>" + symbol + totalMoney + "</white>"));
        lore.add(Component.empty());

        // Top 3 summary
        if (totalPlayers >= 1) {
            lore.add(noItalic(" <gradient:#FFD700:#FFA500>Top Performers</gradient>"));
            lore.add(noItalic(" <dark_gray>━━━━━━━━━━━━━━━━━━</dark_gray>"));
            for (int i = 0; i < Math.min(3, totalPlayers); i++) {
                var e = allEntries.get(i);
                String rankIcon = switch (i) {
                    case 0 -> "<gradient:#FFD700:#FFAA00>#1</gradient>";
                    case 1 -> "<gradient:#C0C0C0:#999999>#2</gradient>";
                    case 2 -> "<gradient:#CD853F:#B8860B>#3</gradient>";
                    default -> "<gray>#" + (i + 1) + "</gray>";
                };
                lore.add(noItalic(" " + rankIcon + " <white>" + e.name() + "</white> <dark_gray>-</dark_gray> <gray>" + e.kills() + " kills</gray>"));
            }
        }

        lore.add(Component.empty());
        lore.add(noItalic(" <dark_gray>━━━━━━━━━━━━━━━━━━</dark_gray>"));
        lore.add(noItalic(" <gradient:#888888:#AAAAAA>Click for details</gradient>"));
        lore.add(Component.empty());

        meta.lore(lore);
        meta.setCustomModelData(88882);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create navigation button
     */
    private ItemStack createNavButton(String materialName, String displayName,
                                      int targetPage, int totalPages, String direction) {
        Material mat;
        try {
            mat = Material.valueOf(materialName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.ARROW;
        }

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(noItalic(displayName));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gray>Go to page</gray> <white>" + targetPage + "/" + totalPages + "</white>"));
        lore.add(Component.empty());

        if ("next".equals(direction)) {
            lore.add(noItalic(" <gradient:#66FF66:#33CC33>Click to go forward →</gradient>"));
        } else {
            lore.add(noItalic(" <gradient:#FF6666:#FF3333>← Click to go back</gradient>"));
        }
        lore.add(Component.empty());

        meta.lore(lore);

        // Store target page in custom model data
        // next = 88890 + targetPage, prev = 88900 + targetPage
        if ("next".equals(direction)) {
            meta.setCustomModelData(88890 + targetPage);
        } else {
            meta.setCustomModelData(88900 + targetPage);
        }

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create page info item
     */
    private ItemStack createPageInfo(int currentPage, int totalPages) {
        String matName = plugin.getConfig().getString("gui.leaderboard.page-info-item", "BOOK");
        Material mat;
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BOOK;
        }

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();

        String nameRaw = plugin.getConfig().getString("gui.leaderboard.page-info-name",
                "<gradient:#FFD700:#FFA500>Page {current}/{total}</gradient>");
        nameRaw = nameRaw.replace("{current}", String.valueOf(currentPage))
                .replace("{total}", String.valueOf(totalPages));
        meta.displayName(noItalic(nameRaw));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gray>Viewing page</gray> <white>" + currentPage + "</white> <gray>of</gray> <white>" + totalPages + "</white>"));
        lore.add(Component.empty());
        meta.lore(lore);

        meta.setCustomModelData(88883);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create close button
     */
    private ItemStack createCloseButton() {
        String matName = plugin.getConfig().getString("gui.leaderboard.close-item", "REDSTONE_BLOCK");
        Material mat;
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BARRIER;
        }

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();

        String nameRaw = plugin.getConfig().getString("gui.leaderboard.close-name",
                "<gradient:#FF4444:#CC0000>Close</gradient>");
        meta.displayName(noItalic(nameRaw));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gradient:#FF8888:#FF4444>Click to close menu</gradient>"));
        lore.add(Component.empty());
        meta.lore(lore);

        meta.setCustomModelData(88884);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create glass pane
     */
    private ItemStack createGlassPane(String materialName, String displayName) {
        Material mat;
        try {
            mat = Material.valueOf(materialName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BLACK_STAINED_GLASS_PANE;
        }

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(noItalic(displayName));
        meta.setCustomModelData(88885);
        item.setItemMeta(meta);
        return item;
    }

    // ══════════════════════════════════════
    //   SOUND METHODS
    // ══════════════════════════════════════

    public void playGuiSound(Player player, String key) {
        String path = "gui.sounds." + key;
        String soundName = plugin.getConfig().getString(path, "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) plugin.getConfig().getDouble(path + "-volume", 0.5);
        float pitch = (float) plugin.getConfig().getDouble(path + "-pitch", 1.0);

        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid GUI sound: " + soundName);
        }
    }

    /**
     * Get target page from a nav button item
     * Returns -1 if not a nav button
     */
    public int getTargetPage(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return -1;
        }
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasCustomModelData()) {
            return -1;
        }

        int cmd = meta.getCustomModelData();

        // Next page: 88890 + page
        if (cmd > 88890 && cmd < 88900) {
            return cmd - 88890;
        }
        // Prev page: 88900 + page
        if (cmd > 88900 && cmd < 88999) {
            return cmd - 88900;
        }

        return -1;
    }

    /**
     * Check if item is a specific GUI element
     */
    public boolean isCloseButton(ItemStack item) {
        return hasModelData(item, 88884);
    }

    public boolean isPlayerHead(ItemStack item) {
        return hasModelData(item, 88881);
    }

    public boolean isStatsItem(ItemStack item) {
        return hasModelData(item, 88882);
    }

    public boolean isGlassPane(ItemStack item) {
        return hasModelData(item, 88885);
    }

    public boolean isPageInfo(ItemStack item) {
        return hasModelData(item, 88883);
    }

    public boolean isNavButton(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasCustomModelData()) {
            return false;
        }
        int cmd = meta.getCustomModelData();
        return (cmd > 88890 && cmd < 88999);
    }

    private boolean hasModelData(ItemStack item, int data) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasCustomModelData() && meta.getCustomModelData() == data;
    }

    // Wraps any MiniMessage string to disable italic
    private Component noItalic(String raw) {
        return mm.deserialize("<italic:false>" + raw);
    }

    private Component noItalic(Component component) {
        return component.decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }
}