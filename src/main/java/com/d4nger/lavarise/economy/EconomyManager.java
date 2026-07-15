package com.d4nger.lavarise.economy;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.util.ActionBarUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/economy/EconomyManager.class */
public class EconomyManager {
    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public EconomyManager(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return this.plugin.getConfig().getBoolean("economy.enabled", true);
    }

    public void giveKillReward(Player player) {
        PlayerData data;
        if (player == null || !player.isOnline() || (data = this.plugin.getPlayerTracker().getData(player.getUniqueId())) == null) {
            return;
        }
        data.addKill();
        if (!isEnabled()) {
            this.plugin.getSoundManager().play(player, "kill-reward");
            return;
        }
        int killMoney = this.plugin.getConfig().getInt("economy.kill-money", 10);
        data.addMoney(killMoney);
        String symbol = this.plugin.getConfig().getString("economy.money-symbol", "₹");
        int totalMoney = data.getMoney();
        int totalKills = data.getKills();
        String abRaw = this.plugin.getConfig().getString("economy.kill-actionbar", "<b><gradient:#55FF55:#00CC00>+{symbol}{money}</gradient></b> <gray>| Kills: <white>{kills}</white> | Total: <gold>{symbol}{total}</gold></gray>");
        Component ab = this.mm.deserialize(abRaw.replace("{symbol}", symbol).replace("{money}", String.valueOf(killMoney)).replace("{kills}", String.valueOf(totalKills)).replace("{total}", String.valueOf(totalMoney)));
        long duration = this.plugin.getConfig().getLong("economy.action-bar-duration-ticks", 40L);
        ActionBarUtil.showTemporary(this.plugin, player, ab, (int) duration);
        this.plugin.getSoundManager().play(player, "kill-reward");
    }

    public int getPlayerMoney(Player player) {
        PlayerData data;
        if (player == null || (data = this.plugin.getPlayerTracker().getData(player.getUniqueId())) == null) {
            return 0;
        }
        return data.getMoney();
    }

    public int getPlayerKills(Player player) {
        PlayerData data;
        if (player == null || (data = this.plugin.getPlayerTracker().getData(player.getUniqueId())) == null) {
            return 0;
        }
        return data.getKills();
    }
}
