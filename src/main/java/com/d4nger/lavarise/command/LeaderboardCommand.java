package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.leaderboard.LeaderboardGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/command/LeaderboardCommand.class */
public class LeaderboardCommand implements CommandExecutor {
    private final DGLavaRise plugin;

    public LeaderboardCommand(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can open the leaderboard.");
            return true;
        }
        Player player = (Player) sender;
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
            }
        }
        new LeaderboardGUI(this.plugin).open(player, page);
        return true;
    }
}
