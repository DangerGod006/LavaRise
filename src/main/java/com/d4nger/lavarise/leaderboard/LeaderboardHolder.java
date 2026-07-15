package com.d4nger.lavarise.leaderboard;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.runtime.ObjectMethods;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.Nullable;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/leaderboard/LeaderboardHolder.class */
public final class LeaderboardHolder extends Record implements InventoryHolder {
    private final int currentPage;
    private final int totalPages;

    public LeaderboardHolder(int currentPage, int totalPages) {
        this.currentPage = currentPage;
        this.totalPages = totalPages;
    }

    @Override // java.lang.Record
    public final String toString() {
        return (String) ObjectMethods.bootstrap(MethodHandles.lookup(), "toString", MethodType.methodType(String.class, LeaderboardHolder.class), LeaderboardHolder.class, "currentPage;totalPages", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->currentPage:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->totalPages:I").dynamicInvoker().invoke(this) /* invoke-custom */;
    }

    @Override // java.lang.Record
    public final int hashCode() {
        return (int) ObjectMethods.bootstrap(MethodHandles.lookup(), "hashCode", MethodType.methodType(Integer.TYPE, LeaderboardHolder.class), LeaderboardHolder.class, "currentPage;totalPages", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->currentPage:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->totalPages:I").dynamicInvoker().invoke(this) /* invoke-custom */;
    }

    @Override // java.lang.Record
    public final boolean equals(Object o) {
        return (boolean) ObjectMethods.bootstrap(MethodHandles.lookup(), "equals", MethodType.methodType(Boolean.TYPE, LeaderboardHolder.class, Object.class), LeaderboardHolder.class, "currentPage;totalPages", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->currentPage:I", "FIELD:Lcom/d4nger/lavarise/leaderboard/LeaderboardHolder;->totalPages:I").dynamicInvoker().invoke(this, o) /* invoke-custom */;
    }

    public int currentPage() {
        return this.currentPage;
    }

    public int totalPages() {
        return this.totalPages;
    }

    @Nullable
    public Inventory getInventory() {
        return null;
    }
}
