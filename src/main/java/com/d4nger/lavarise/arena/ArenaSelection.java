package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/ArenaSelection.class */
public class ArenaSelection {
    private final DGLavaRise plugin;
    private final Map<UUID, Location> pos1Map = new HashMap();
    private final Map<UUID, Location> pos2Map = new HashMap();
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ArenaSelection(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public void giveWand(Player player) {
        Material mat;
        String wandItemName = this.plugin.getConfig().getString("arena.wand-item", "BLAZE_ROD");
        String wandDisplayName = this.plugin.getConfig().getString("arena.wand-name", "<b><gradient:#FF6600:#FF3300>Arena Wand</gradient></b>");
        try {
            mat = Material.valueOf(wandItemName.toUpperCase());
        } catch (IllegalArgumentException e) {
            mat = Material.BLAZE_ROD;
        }
        ItemStack wand = new ItemStack(mat);
        ItemMeta meta = wand.getItemMeta();
        meta.displayName(this.miniMessage.deserialize(wandDisplayName));
        meta.setCustomModelData(77777);
        wand.setItemMeta(meta);
        player.getInventory().addItem(new ItemStack[]{wand});
    }

    public boolean isWand(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.hasCustomModelData() && meta.getCustomModelData() == 77777;
    }

    public void setPos1(UUID uuid, Location loc) {
        this.pos1Map.put(uuid, loc.clone());
    }

    public void setPos2(UUID uuid, Location loc) {
        this.pos2Map.put(uuid, loc.clone());
    }

    public Location getPos1(UUID uuid) {
        return this.pos1Map.get(uuid);
    }

    public Location getPos2(UUID uuid) {
        return this.pos2Map.get(uuid);
    }

    public boolean hasBothPositions(UUID uuid) {
        return this.pos1Map.containsKey(uuid) && this.pos2Map.containsKey(uuid);
    }

    public Arena createArena(UUID uuid) {
        Location p1 = this.pos1Map.get(uuid);
        Location p2 = this.pos2Map.get(uuid);
        if (p1 == null || p2 == null || p1.getWorld() == null) {
            return null;
        }
        return new Arena(p1.getWorld().getName(), p1.getBlockX(), p1.getBlockY(), p1.getBlockZ(), p2.getBlockX(), p2.getBlockY(), p2.getBlockZ());
    }

    public void clearSelections(UUID uuid) {
        this.pos1Map.remove(uuid);
        this.pos2Map.remove(uuid);
    }
}
