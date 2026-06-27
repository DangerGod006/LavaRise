package com.d4nger.lavarise.leaderboard;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Custom InventoryHolder to identify leaderboard GUIs
 * and track current page
 *
 * @author WAHAJ
 */
public record LeaderboardHolder(int currentPage, int totalPages) implements InventoryHolder {

    @Override
    public @Nullable Inventory getInventory() {
        // Not used - Bukkit requirement
        return null;
    }
}