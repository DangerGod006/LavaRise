package com.d4nger.lavarise.economy;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.player.PlayerData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

/**
 * @author WAHAJ
 */
public class EconomyManager {

    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public EconomyManager(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("economy.enabled", true);
    }

    public void giveKillReward(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        PlayerData data = plugin.getPlayerTracker().getData(player.getUniqueId());
        if (data == null) {
            return;
        }

        data.addKill();

        if (!isEnabled()) {
            plugin.getSoundManager().play(player, "kill-reward");
            return;
        }

        int killMoney = plugin.getConfig().getInt("economy.kill-money", 10);
        data.addMoney(killMoney);

        String symbol = plugin.getConfig().getString("economy.money-symbol", "₹");
        int totalMoney = data.getMoney();
        int totalKills = data.getKills();

        // Actionbar: kills + money
        String abRaw = plugin.getConfig().getString("economy.kill-actionbar",
                "<b><gradient:#55FF55:#00CC00>+{symbol}{money}</gradient></b> <gray>| Kills: <white>{kills}</white> | Total: <gold>{symbol}{total}</gold></gray>");
        Component ab = mm.deserialize(abRaw
                .replace("{symbol}", symbol)
                .replace("{money}", String.valueOf(killMoney))
                .replace("{kills}", String.valueOf(totalKills))
                .replace("{total}", String.valueOf(totalMoney)));

        long duration = plugin.getConfig().getLong("economy.action-bar-duration-ticks", 40L);
        com.d4nger.lavarise.util.ActionBarUtil.showTemporary(plugin, player, ab, (int) duration);

        plugin.getSoundManager().play(player, "kill-reward");
    }

    public int getPlayerMoney(Player player) {
        if (player == null) {
            return 0;
        }
        PlayerData data = plugin.getPlayerTracker().getData(player.getUniqueId());
        return data != null ? data.getMoney() : 0;
    }

    public int getPlayerKills(Player player) {
        if (player == null) {
            return 0;
        }
        PlayerData data = plugin.getPlayerTracker().getData(player.getUniqueId());
        return data != null ? data.getKills() : 0;
    }
}
