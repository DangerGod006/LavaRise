package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ArenaSelection {

    private final DGLavaRise plugin;
    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ArenaSelection(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void giveWand(Player player) {
        String wandItemName = plugin.getConfig().getString("arena.wand-item", "BLAZE_ROD");
        String wandDisplayName = plugin.getConfig().getString("arena.wand-name",
                "<b><gradient:#FF6600:#FF3300>Arena Wand</gradient></b>");

        Material mat;
        try {
            mat = Material.valueOf(wandItemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BLAZE_ROD;
        }

        ItemStack wand = new ItemStack(mat);
        ItemMeta meta = wand.getItemMeta();
        meta.displayName(miniMessage.deserialize(wandDisplayName));
        meta.setCustomModelData(77777);
        wand.setItemMeta(meta);

        player.getInventory().addItem(wand);
    }

    public boolean isWand(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta.hasCustomModelData() && meta.getCustomModelData() == 77777;
    }

    public void setPos1(UUID uuid, Location loc) {
        pos1Map.put(uuid, loc.clone());
    }

    public void setPos2(UUID uuid, Location loc) {
        pos2Map.put(uuid, loc.clone());
    }

    public Location getPos1(UUID uuid) {
        return pos1Map.get(uuid);
    }

    public Location getPos2(UUID uuid) {
        return pos2Map.get(uuid);
    }

    public boolean hasBothPositions(UUID uuid) {
        return pos1Map.containsKey(uuid) && pos2Map.containsKey(uuid);
    }

    public Arena createArena(UUID uuid) {
        Location p1 = pos1Map.get(uuid);
        Location p2 = pos2Map.get(uuid);
        if (p1 == null || p2 == null) return null;
        if (p1.getWorld() == null) return null;

        return new Arena(
                p1.getWorld().getName(),
                p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(),
                p2.getBlockX(), p2.getBlockY(), p2.getBlockZ()
        );
    }

    public void clearSelections(UUID uuid) {
        pos1Map.remove(uuid);
        pos2Map.remove(uuid);
    }
}