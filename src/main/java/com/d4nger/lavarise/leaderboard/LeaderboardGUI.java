package com.d4nger.lavarise.leaderboard;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.leaderboard.LeaderboardManager;
import com.d4nger.lavarise.util.TimeUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/leaderboard/LeaderboardGUI.class */
public class LeaderboardGUI {
    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private static final int[] HEAD_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
    private static final int HEADS_PER_PAGE = HEAD_SLOTS.length;
    private static final int[] BORDER_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 17, 18, 26, 27, 35, 36, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53};

    public LeaderboardGUI(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        open(player, 1);
    }

    public void open(Player player, int page) {
        int dataIndex;
        List<LeaderboardManager.LeaderboardEntry> allEntries = this.plugin.getLeaderboardManager().getTopPlayers();
        int totalPages = Math.max(1, (int) Math.ceil(((double) allEntries.size()) / ((double) HEADS_PER_PAGE)));
        int page2 = Math.max(1, Math.min(page, totalPages));
        String titleRaw = this.plugin.getConfig().getString("gui.leaderboard.title", "<b><gradient:#FFB000:#F2A619>LEADERBOARD</gradient></b>");
        Component title = this.mm.deserialize(titleRaw + " <dark_gray>(" + page2 + "/" + totalPages + ")</dark_gray>");
        int rows = this.plugin.getConfig().getInt("gui.leaderboard.rows", 6);
        Inventory gui = Bukkit.createInventory(new LeaderboardHolder(page2, totalPages), rows * 9, title);
        ItemStack borderGlass = createGlassPane(this.plugin.getConfig().getString("gui.leaderboard.border-glass", "BLACK_STAINED_GLASS_PANE"), this.plugin.getConfig().getString("gui.leaderboard.border-name", " "));
        for (int slot : BORDER_SLOTS) {
            if (slot < gui.getSize()) {
                gui.setItem(slot, borderGlass);
            }
        }
        ItemStack fillGlass = createGlassPane(this.plugin.getConfig().getString("gui.leaderboard.fill-glass", "GRAY_STAINED_GLASS_PANE"), this.plugin.getConfig().getString("gui.leaderboard.fill-name", " "));
        for (int slot2 : HEAD_SLOTS) {
            if (slot2 < gui.getSize()) {
                gui.setItem(slot2, fillGlass);
            }
        }
        int statsSlot = this.plugin.getConfig().getInt("gui.leaderboard.stats-slot", 4);
        gui.setItem(statsSlot, createStatsItem(allEntries));
        int startIndex = (page2 - 1) * HEADS_PER_PAGE;
        for (int i = 0; i < HEADS_PER_PAGE && (dataIndex = startIndex + i) < allEntries.size(); i++) {
            LeaderboardManager.LeaderboardEntry entry = allEntries.get(dataIndex);
            int rank = dataIndex + 1;
            ItemStack head = createPlayerHead(entry, rank);
            gui.setItem(HEAD_SLOTS[i], head);
        }
        if (page2 > 1) {
            int prevSlot = this.plugin.getConfig().getInt("gui.leaderboard.prev-page-slot", 45);
            gui.setItem(prevSlot, createNavButton(this.plugin.getConfig().getString("gui.leaderboard.prev-page-item", "ARROW"), this.plugin.getConfig().getString("gui.leaderboard.prev-page-name", "<gradient:#FF6666:#FF3333>← Previous Page</gradient>"), page2 - 1, totalPages, "prev"));
        }
        if (page2 < totalPages) {
            int nextSlot = this.plugin.getConfig().getInt("gui.leaderboard.next-page-slot", 53);
            gui.setItem(nextSlot, createNavButton(this.plugin.getConfig().getString("gui.leaderboard.next-page-item", "ARROW"), this.plugin.getConfig().getString("gui.leaderboard.next-page-name", "<gradient:#66FF66:#33CC33>Next Page →</gradient>"), page2 + 1, totalPages, "next"));
        }
        int pageInfoSlot = this.plugin.getConfig().getInt("gui.leaderboard.page-info-slot", 49);
        gui.setItem(pageInfoSlot, createPageInfo(page2, totalPages));
        int closeSlot = this.plugin.getConfig().getInt("gui.leaderboard.close-slot", 49);
        if (closeSlot != pageInfoSlot) {
            gui.setItem(closeSlot, createCloseButton());
        }
        player.openInventory(gui);
        playGuiSound(player, "gui-open");
    }

    private ItemStack createPlayerHead(LeaderboardManager.LeaderboardEntry entry, int rank) {
        String nameFormat;
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = head.getItemMeta();
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(entry.name()));
        if (rank == 1) {
            nameFormat = this.plugin.getConfig().getString("gui.leaderboard.rank-1-name", "<b><gradient:#FFD700:#FFAA00:#FFD700>⭐ #{rank} {player}</gradient></b>");
        } else if (rank == 2) {
            nameFormat = this.plugin.getConfig().getString("gui.leaderboard.rank-2-name", "<b><gradient:#C0C0C0:#E0E0E0:#C0C0C0>#{rank} {player}</gradient></b>");
        } else if (rank == 3) {
            nameFormat = this.plugin.getConfig().getString("gui.leaderboard.rank-3-name", "<b><gradient:#CD853F:#DEB887:#CD853F>#{rank} {player}</gradient></b>");
        } else {
            nameFormat = this.plugin.getConfig().getString("gui.leaderboard.rank-default-name", "<gradient:#AAAAAA:#CCCCCC>#{rank} {player}</gradient>");
        }
        meta.displayName(noItalic(nameFormat.replace("{rank}", String.valueOf(rank)).replace("{player}", entry.name())));
        List<Component> lore = new ArrayList<>();
        String symbol = this.plugin.getConfig().getString("economy.money-symbol", "₹");
        String survivalFormatted = TimeUtil.formatMillis(entry.survivalTime());
        List<String> loreFormat = this.plugin.getConfig().getStringList("gui.leaderboard.head-lore");
        if (loreFormat.isEmpty()) {
            loreFormat = Arrays.asList("", " <gradient:#FFD700:#FFA500>Tournament Stats</gradient>", " <dark_gray>━━━━━━━━━━━━━━━━</dark_gray>", "", " <gradient:#FF6B35:#FF3333>■</gradient> <gray>Rank:</gray> <white>#{rank}</white>", " <gradient:#FF6B35:#FF3333>■</gradient> <gray>Kills:</gray> <gradient:#FF6666:#FF3333>{kills}</gradient>", " <gradient:#66FF66:#33CC33>■</gradient> <gray>Money:</gray> <gradient:#66FF66:#33CC33>{symbol}{money}</gradient>", " <gradient:#55BBFF:#3399FF>■</gradient> <gray>Survived:</gray> <gradient:#55BBFF:#3399FF>{time}</gradient>", "", " <dark_gray>━━━━━━━━━━━━━━━━</dark_gray>", "");
        }
        for (String loreLine : loreFormat) {
            String processed = loreLine.replace("{rank}", String.valueOf(rank)).replace("{player}", entry.name()).replace("{kills}", String.valueOf(entry.kills())).replace("{money}", String.valueOf(entry.money())).replace("{symbol}", symbol).replace("{time}", survivalFormatted);
            lore.add(noItalic(processed));
        }
        meta.lore(lore);
        meta.setCustomModelData(88881);
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createStatsItem(List<LeaderboardManager.LeaderboardEntry> allEntries) {
        Material mat;
        String str;
        String matName = this.plugin.getConfig().getString("gui.leaderboard.stats-item", "NETHER_STAR");
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.NETHER_STAR;
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        String nameRaw = this.plugin.getConfig().getString("gui.leaderboard.stats-name", "<b><gradient:#FFD700:#FFA500>Tournament Stats</gradient></b>");
        meta.displayName(noItalic(nameRaw));
        int totalPlayers = allEntries.size();
        int totalKills = allEntries.stream().mapToInt((v0) -> {
            return v0.kills();
        }).sum();
        int totalMoney = allEntries.stream().mapToInt((v0) -> {
            return v0.money();
        }).sum();
        String symbol = this.plugin.getConfig().getString("economy.money-symbol", "₹");
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gradient:#FFD700:#FFA500>Overall Statistics</gradient>"));
        lore.add(noItalic(" <dark_gray>━━━━━━━━━━━━━━━━━━</dark_gray>"));
        lore.add(Component.empty());
        lore.add(noItalic(" <gradient:#55BBFF:#3399FF>■</gradient> <gray>Total Players:</gray> <white>" + totalPlayers + "</white>"));
        lore.add(noItalic(" <gradient:#FF6B35:#FF3333>■</gradient> <gray>Total Kills:</gray> <white>" + totalKills + "</white>"));
        lore.add(noItalic(" <gradient:#66FF66:#33CC33>■</gradient> <gray>Total Money:</gray> <white>" + symbol + totalMoney + "</white>"));
        lore.add(Component.empty());
        if (totalPlayers >= 1) {
            lore.add(noItalic(" <gradient:#FFD700:#FFA500>Top Performers</gradient>"));
            lore.add(noItalic(" <dark_gray>━━━━━━━━━━━━━━━━━━</dark_gray>"));
            for (int i = 0; i < Math.min(3, totalPlayers); i++) {
                LeaderboardManager.LeaderboardEntry e2 = allEntries.get(i);
                switch (i) {
                    case 0:
                        str = "<gradient:#FFD700:#FFAA00>#1</gradient>";
                        break;
                    case 1:
                        str = "<gradient:#C0C0C0:#999999>#2</gradient>";
                        break;
                    case 2:
                        str = "<gradient:#CD853F:#B8860B>#3</gradient>";
                        break;
                    default:
                        str = "<gray>#" + (i + 1) + "</gray>";
                        break;
                }
                String rankIcon = str;
                lore.add(noItalic(" " + rankIcon + " <white>" + e2.name() + "</white> <dark_gray>-</dark_gray> <gray>" + e2.kills() + " kills</gray>"));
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

    private ItemStack createNavButton(String materialName, String displayName, int targetPage, int totalPages, String direction) {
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
        if ("next".equals(direction)) {
            meta.setCustomModelData(Integer.valueOf(88890 + targetPage));
        } else {
            meta.setCustomModelData(Integer.valueOf(88900 + targetPage));
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPageInfo(int currentPage, int totalPages) {
        Material mat;
        String matName = this.plugin.getConfig().getString("gui.leaderboard.page-info-item", "BOOK");
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BOOK;
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        String nameRaw = this.plugin.getConfig().getString("gui.leaderboard.page-info-name", "<gradient:#FFD700:#FFA500>Page {current}/{total}</gradient>");
        meta.displayName(noItalic(nameRaw.replace("{current}", String.valueOf(currentPage)).replace("{total}", String.valueOf(totalPages))));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(noItalic(" <gray>Viewing page</gray> <white>" + currentPage + "</white> <gray>of</gray> <white>" + totalPages + "</white>"));
        lore.add(Component.empty());
        meta.lore(lore);
        meta.setCustomModelData(88883);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCloseButton() {
        Material mat;
        String matName = this.plugin.getConfig().getString("gui.leaderboard.close-item", "REDSTONE_BLOCK");
        try {
            mat = Material.valueOf(matName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BARRIER;
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        String nameRaw = this.plugin.getConfig().getString("gui.leaderboard.close-name", "<gradient:#FF4444:#CC0000>Close</gradient>");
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

    public void playGuiSound(Player player, String key) {
        String path = "gui.sounds." + key;
        String soundName = this.plugin.getConfig().getString(path, "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) this.plugin.getConfig().getDouble(path + "-volume", 0.5d);
        float pitch = (float) this.plugin.getConfig().getDouble(path + "-pitch", 1.0d);
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("Invalid GUI sound: " + soundName);
        }
    }

    public int getTargetPage(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return -1;
        }
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasCustomModelData()) {
            return -1;
        }
        int cmd = meta.getCustomModelData();
        if (cmd > 88890 && cmd < 88900) {
            return cmd - 88890;
        }
        if (cmd > 88900 && cmd < 88999) {
            return cmd - 88900;
        }
        return -1;
    }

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
        int cmd;
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasCustomModelData() && (cmd = meta.getCustomModelData()) > 88890 && cmd < 88999;
    }

    private boolean hasModelData(ItemStack item, int data) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasCustomModelData() && meta.getCustomModelData() == data;
    }

    private Component noItalic(String raw) {
        return this.mm.deserialize("<italic:false>" + raw);
    }

    private Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }
}
