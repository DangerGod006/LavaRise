package com.d4nger.lavarise.loot;

import java.net.MalformedURLException;
import java.net.URI;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/loot/CustomItemManager.class */
public class CustomItemManager {
    public static final String BRIDGE_KEY = "lr_bridge";
    public static final String PLATFORM_KEY = "lr_platform";
    public static final String GRAPPLE_KEY = "lr_grapple";
    public static final String SPEEDBOOST_KEY = "lr_speedboost";
    public static final String CLUTCH_KEY = "lr_clutchtotem";
    private static final MiniMessage mm = MiniMessage.miniMessage();
    private static final String BRIDGE_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTM2NWYzNzBhMTJkMDU4YzFmZmJlZTkwMmNlNjQwMTRhMmI4NThlNDA0ZmYzMDJlNjJmYjNkYmFmZWYzMjAwNCJ9fX0=";
    private static final String PLATFORM_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDE5MjZiZmE5Y2FmOGJjYTkwNjkyNzgwOTc4YjVjNzRkNzEzZTg2NWY1YmRkMzc5MjA5N2IxODc5OTk3ZTU1NyJ9fX0=";
    private static final String SPEEDBOOST_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZjFmOTA5Y2MxYzMyZGEzYjExNjAzOTQ0ZDRmNzMxZDYzYmFhOWFkZTFlMTIxMWRkZjlmMDE1NTA5MWM1Yzk0YiJ9fX0=";
    private static final String GRAPPLE_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzk2MGRhMjYxMjZiYzAyYWU4ODIzMTAxMDVjNzY1ZTEwNjk0NzkyZTY3NzE2ZGQ1MGJhZmVjMTkwZmViZWNmMyJ9fX0=";
    private static final String CLUTCH_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYTA5Y2M1N2IzOTg3ZGI4YmUzYmM4ZDU5ZTFkOWI2ZjE3NzA5YjdlNTMzNWFkYTU3Y2U3ZGUwYjUxYzg1YmUifX19";

    public static ItemStack createBridge(JavaPlugin plugin, int amount) {
        ItemStack item = createSkull(BRIDGE_TEXTURE, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("<gradient:#AA00FF:#FF55FF>⚡ ʙʀɪᴅɢᴇ</gradient>"));
        meta.lore(lore("<dark_purple>▸ <gray>Right-click to build a</gray>", "  <light_purple>16-ʙʟᴏᴄᴋ ʙʀɪᴅɢᴇ</light_purple> <gray>forward</gray>", "<dark_purple>▸ <gray>Animated with particles</gray>", "", "<dark_gray>ᴄᴜꜱᴛᴏᴍ ʟᴀᴠᴀ ʀɪꜱᴇ ɪᴛᴇᴍ</dark_gray>"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, BRIDGE_KEY), PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createPlatform(JavaPlugin plugin, int amount) {
        ItemStack item = createSkull(PLATFORM_TEXTURE, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("<gradient:#330033:#AA00FF>🛡 ʟᴀᴠᴀ ᴘʟᴀᴛꜰᴏʀᴍ</gradient>"));
        meta.lore(lore("<dark_purple>▸ <gray>Right-click to place a</gray>", "  <dark_purple>5×5 ᴏʙꜱɪᴅɪᴀɴ</dark_purple> <gray>platform below</gray>", "<dark_purple>▸ <gray>Spiral animation with lava particles</gray>", "", "<dark_gray>ᴄᴜꜱᴛᴏᴍ ʟᴀᴠᴀ ʀɪꜱᴇ ɪᴛᴇᴍ</dark_gray>"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, PLATFORM_KEY), PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createGrapple(JavaPlugin plugin, int amount) {
        ItemStack item = createSkull(GRAPPLE_TEXTURE, 1);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("<gradient:#FF6600:#FFAA00>🪝 ɢʀᴀᴘᴘʟᴇ ʜᴏᴏᴋ</gradient>"));
        meta.lore(lore("<gold>▸ <gray>Right-click to launch yourself</gray>", "  <yellow>in your look direction</yellow>", "<gold>▸ <yellow>3ꜱ ᴄᴏᴏʟᴅᴏᴡɴ</yellow>", "", "<gray>Uses: <green>5</green>/<white>5</white>", "<dark_gray>ᴄᴜꜱᴛᴏᴍ ʟᴀᴠᴀ ʀɪꜱᴇ ɪᴛᴇᴍ</dark_gray>"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, GRAPPLE_KEY), PersistentDataType.BOOLEAN, true);
        meta.getPersistentDataContainer().set(new NamespacedKey("lavarise", "grapple_uses"), PersistentDataType.INTEGER, 5);
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "unique_id"), PersistentDataType.STRING, UUID.randomUUID().toString());
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createSpeedBoost(JavaPlugin plugin, int amount) {
        ItemStack item = createSkull(SPEEDBOOST_TEXTURE, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("<gradient:#55FFAA:#AAFF55>⤴ ᴊᴜᴍᴘ ʙᴏᴏꜱᴛ</gradient>"));
        meta.lore(lore("<green>▸ <gray>Right-click for</gray> <green>ᴊᴜᴍᴘ ʙᴏᴏꜱᴛ ɪɪɪ</green>", "  <gray>for</gray> <yellow>15 ꜱᴇᴄᴏɴᴅꜱ</yellow>", "<green>▸ <yellow>15ꜱ ᴄᴏᴏʟᴅᴏᴡɴ</yellow>", "", "<dark_gray>ᴄᴜꜱᴛᴏᴍ ʟᴀᴠᴀ ʀɪꜱᴇ ɪᴛᴇᴍ</dark_gray>"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, SPEEDBOOST_KEY), PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack createClutchTotem(JavaPlugin plugin, int amount) {
        ItemStack item = createSkull(CLUTCH_TEXTURE, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name("<gradient:#00E5FF:#00FFA2>🪂 ᴄʟᴜᴛᴄʜ ᴛᴏᴛᴇᴍ</gradient>"));
        meta.lore(lore("<aqua>▸ <gray>Right-click to gain</gray> <aqua>ꜱʟᴏᴡ ꜰᴀʟʟɪɴɢ</aqua>", "  <gray>and</gray> <green>ʀᴇꜱɪꜱᴛᴀɴᴄᴇ</green> <gray>for</gray> <yellow>8 ꜱᴇᴄᴏɴᴅꜱ</yellow>", "<aqua>▸ <gray>Perfect for clutch escapes</gray>", "<aqua>▸ <yellow>20ꜱ ᴄᴏᴏʟᴅᴏᴡɴ</yellow>", "", "<dark_gray>ᴄᴜꜱᴛᴏᴍ ʟᴀᴠᴀ ʀɪꜱᴇ ɪᴛᴇᴍ</dark_gray>"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, CLUTCH_KEY), PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createSkull(String base64, int amount) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD, amount);
        SkullMeta meta = item.getItemMeta();
        try {
            String decoded = new String(Base64.getDecoder().decode(base64));
            int urlStart = decoded.indexOf("\"url\":\"") + 7;
            int urlEnd = decoded.indexOf("\"", urlStart);
            String url = decoded.substring(urlStart, urlEnd);
            PlayerProfile profile = Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(base64.getBytes()), "LavaRise");
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(URI.create(url).toURL());
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        } catch (IllegalArgumentException | MalformedURLException e) {
        }
        item.setItemMeta(meta);
        return item;
    }

    private static Component name(String miniMsg) {
        return mm.deserialize("<!italic>" + miniMsg);
    }

    private static List<Component> lore(String... lines) {
        return Arrays.stream(lines).map(l -> {
            return mm.deserialize("<!italic><gray>" + l + "</gray>").decoration(TextDecoration.ITALIC, false);
        }).toList();
    }

    public static boolean isBridge(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin, BRIDGE_KEY), PersistentDataType.BOOLEAN);
    }

    public static boolean isPlatform(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin, PLATFORM_KEY), PersistentDataType.BOOLEAN);
    }

    public static boolean isGrapple(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin, GRAPPLE_KEY), PersistentDataType.BOOLEAN);
    }

    public static boolean isSpeedBoost(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin, SPEEDBOOST_KEY), PersistentDataType.BOOLEAN);
    }

    public static boolean isClutchTotem(JavaPlugin plugin, ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey(plugin, CLUTCH_KEY), PersistentDataType.BOOLEAN);
    }
}
