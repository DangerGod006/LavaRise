package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author WAHAJ
 */
public class LavaRiseTabCompleter implements TabCompleter {

    private final DGLavaRise plugin;

    private static final List<String> MAIN_SUBS = Arrays.asList(
            "wand", "borderselection", "info", "start", "forcestart", "stop", "pause", "unpause",
            "glow", "lobbyglow", "settime", "setmatchstart", "fastup",
            "lobby", "gui", "reload", "eliminate", "spectator", "reset", "resetsystem",
            "winner", "forcejoin", "revive", "cleartop", "ban", "randomloot",
            "mapcreate", "mapdelete", "tp", "newjoinmatch", "apples", "custom", "testing", "arena", "setcenter"
    );

    private static final List<String> LOBBY_SUBS = Arrays.asList("on", "off", "pos", "remove", "forcejoin", "forceleave", "addall");
    private static final List<String> SPECTATOR_SUBS = Arrays.asList("add", "remove");
    private static final List<String> BAN_SUBS = Arrays.asList("on", "off", "spectators");
    private static final List<String> LOOT_SUBS = Arrays.asList("on", "off", "timer");
    private static final List<String> BORDER_SUBS = Arrays.asList("on", "off");
    private static final List<String> TIME_EXAMPLES = Arrays.asList("1m", "5m", "10m", "30m", "1h");
    private static final List<String> SPEED_EXAMPLES = Arrays.asList("1x", "2x", "3x", "5x", "10x");
    private static final List<String> GLOW_SUBS = Arrays.asList("on", "off", "color", "timer");
    private static final List<String> GLOW_COLORS = Arrays.asList("rainbow", "red", "orange", "yellow", "green", "cyan", "blue", "purple", "white", "black", "gray", "dark_red", "dark_green", "dark_blue");
    private static final List<String> LOOT_TIMER_EXAMPLES = Arrays.asList("1m", "2m", "5m", "10m", "32m", "1h");

    public LavaRiseTabCompleter(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String label, @NotNull String[] args) {

        // Non-admin can only see gui
        if (!sender.hasPermission("lavarise.admin")) {
            if (args.length == 1) {
                return filter(List.of("gui"), args[0]);
            }
            return List.of();
        }

        if (args.length == 1) {
            return filter(MAIN_SUBS, args[0]);
        }

        if (args.length == 2) {
            return switch (args[0].toLowerCase()) {
                case "settime", "setmatchstart" -> filter(TIME_EXAMPLES, args[1]);
                case "fastup" -> filter(SPEED_EXAMPLES, args[1]);
                case "glow" -> filter(GLOW_SUBS, args[1]);
                case "lobbyglow", "resetsystem" -> filter(Arrays.asList("on", "off"), args[1]);
                case "lobby" -> filter(LOBBY_SUBS, args[1]);
                case "spectator" -> filter(SPECTATOR_SUBS, args[1]);
                case "ban" -> filter(BAN_SUBS, args[1]);
                case "borderselection" -> filter(BORDER_SUBS, args[1]);
                case "randomloot" -> filter(LOOT_SUBS, args[1]);
                case "tp" -> filter(List.of("map"), args[1]);
                case "newjoinmatch", "apples", "testing" -> filter(List.of("on", "off"), args[1]);
                case "arena" -> filter(List.of("snapshot"), args[1]);
                case "eliminate", "winner", "forcejoin", "revive" -> getPlayerNames(args[1]);
                default -> List.of();
            };
        }

        if (args.length == 3) {
            // /lavarise randomloot timer <time>
            if ("randomloot".equalsIgnoreCase(args[0]) && "timer".equalsIgnoreCase(args[1])) {
                return filter(LOOT_TIMER_EXAMPLES, args[2]);
            }
            // /lavarise fastup <mult> <timer>
            if ("fastup".equalsIgnoreCase(args[0])) {
                return filter(TIME_EXAMPLES, args[2]);
            }
            
            // /lavarise glow color <color>
            if ("glow".equalsIgnoreCase(args[0]) && "color".equalsIgnoreCase(args[1])) {
                return filter(GLOW_COLORS, args[2]);
            }

            // /lavarise glow timer <ticks>
            if ("glow".equalsIgnoreCase(args[0]) && "timer".equalsIgnoreCase(args[1])) {
                return filter(Arrays.asList("0.25", "0.5", "0.75", "1", "1.5", "2", "3"), args[2]);
            }

            // /lavarise spectator add/remove <player>
            if ("spectator".equalsIgnoreCase(args[0])) {
                return getPlayerNames(args[2]);
            }

            // /lavarise lobby pos <number> - suggest free numbers
            if ("lobby".equalsIgnoreCase(args[0]) && "pos".equalsIgnoreCase(args[1])) {
                return filter(Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"), args[2]);
            }

            // /lavarise lobby remove <number> - suggest set positions
            if ("lobby".equalsIgnoreCase(args[0]) && "remove".equalsIgnoreCase(args[1])) {
                List<String> setPos = plugin.getLobbyManager().getPositionNumbers()
                        .stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
                return filter(setPos, args[2]);
            }

            // /lavarise lobby forcejoin <player>
            if ("lobby".equalsIgnoreCase(args[0]) && "forcejoin".equalsIgnoreCase(args[1])) {
                return getPlayerNames(args[2]);
            }

            // /lavarise lobby forceleave <player>
            if ("lobby".equalsIgnoreCase(args[0]) && "forceleave".equalsIgnoreCase(args[1])) {
                return getPlayerNames(args[2]);
            }
        }

        if (args.length == 4) {
            // /lavarise lobby forcejoin <player> <pos> - suggest set positions
            if ("lobby".equalsIgnoreCase(args[0]) && "forcejoin".equalsIgnoreCase(args[1])) {
                List<String> setPos = plugin.getLobbyManager().getPositionNumbers()
                        .stream().map(String::valueOf).collect(java.util.stream.Collectors.toList());
                return filter(setPos, args[3]);
            }
        }

        return List.of();
    }

    private List<String> filter(List<String> options, String input) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }

    private List<String> getPlayerNames(String input) {
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(input.toLowerCase()))
                .collect(Collectors.toList());
    }
}