package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/command/LavaRiseTabCompleter.class */
public class LavaRiseTabCompleter implements TabCompleter {
    private final DGLavaRise plugin;
    private static final List<String> MAIN_SUBS = Arrays.asList("wand", "borderselection", "info", "start", "forcestart", "stop", "pause", "unpause", "glow", "lobbyglow", "settime", "setmatchstart", "fastup", "lobby", "gui", "reload", "eliminate", "spectator", "reset", "resetsystem", "winner", "forcejoin", "revive", "cleartop", "ban", "unbanall", "randomloot", "mapcreate", "mapdelete", "mapmerge", "tp", "save", "newjoinmatch", "apples", "custom", "testing", "arena", "setcenter");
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

    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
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
            switch (args[0].toLowerCase()) {
                case "settime":
                case "setmatchstart":
                    return filter(TIME_EXAMPLES, args[1]);
                case "fastup":
                    return filter(SPEED_EXAMPLES, args[1]);
                case "glow":
                    return filter(GLOW_SUBS, args[1]);
                case "lobbyglow":
                case "resetsystem":
                    return filter(Arrays.asList("on", "off"), args[1]);
                case "lobby":
                    return filter(LOBBY_SUBS, args[1]);
                case "spectator":
                    return filter(SPECTATOR_SUBS, args[1]);
                case "ban":
                    return filter(BAN_SUBS, args[1]);
                case "borderselection":
                    return filter(BORDER_SUBS, args[1]);
                case "randomloot":
                    return filter(LOOT_SUBS, args[1]);
                case "tp":
                    return filter(List.of("map", "overworld"), args[1]);
                case "newjoinmatch":
                case "apples":
                case "testing":
                    return filter(List.of("on", "off"), args[1]);
                case "arena":
                    return filter(List.of("snapshot"), args[1]);
                case "save":
                    return filter(List.of("world", "lr_map"), args[1]);
                case "eliminate":
                case "winner":
                case "forcejoin":
                case "revive":
                    return getPlayerNames(args[1]);
                default:
                    return List.of();
            }
        }
        if (args.length == 3) {
            if ("randomloot".equalsIgnoreCase(args[0]) && "timer".equalsIgnoreCase(args[1])) {
                return filter(LOOT_TIMER_EXAMPLES, args[2]);
            }
            if ("fastup".equalsIgnoreCase(args[0])) {
                return filter(TIME_EXAMPLES, args[2]);
            }
            if ("glow".equalsIgnoreCase(args[0]) && "color".equalsIgnoreCase(args[1])) {
                return filter(GLOW_COLORS, args[2]);
            }
            if ("glow".equalsIgnoreCase(args[0]) && "timer".equalsIgnoreCase(args[1])) {
                return filter(Arrays.asList("0.25", "0.5", "0.75", "1", "1.5", "2", "3"), args[2]);
            }
            if ("spectator".equalsIgnoreCase(args[0])) {
                return getPlayerNames(args[2]);
            }
            if ("lobby".equalsIgnoreCase(args[0]) && "pos".equalsIgnoreCase(args[1])) {
                return filter(Arrays.asList("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"), args[2]);
            }
            if ("lobby".equalsIgnoreCase(args[0]) && "remove".equalsIgnoreCase(args[1])) {
                List<String> setPos = (List) this.plugin.getLobbyManager().getPositionNumbers().stream().map((v0) -> {
                    return String.valueOf(v0);
                }).collect(Collectors.toList());
                return filter(setPos, args[2]);
            }
            if ("lobby".equalsIgnoreCase(args[0]) && "forcejoin".equalsIgnoreCase(args[1])) {
                return getPlayerNames(args[2]);
            }
            if ("lobby".equalsIgnoreCase(args[0]) && "forceleave".equalsIgnoreCase(args[1])) {
                return getPlayerNames(args[2]);
            }
        }
        if (args.length == 4 && "lobby".equalsIgnoreCase(args[0]) && "forcejoin".equalsIgnoreCase(args[1])) {
            List<String> setPos2 = (List) this.plugin.getLobbyManager().getPositionNumbers().stream().map((v0) -> {
                return String.valueOf(v0);
            }).collect(Collectors.toList());
            return filter(setPos2, args[3]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String input) {
        return (List) options.stream().filter(s -> {
            return s.toLowerCase().startsWith(input.toLowerCase());
        }).collect(Collectors.toList());
    }

    private List<String> getPlayerNames(String input) {
        return (List) Bukkit.getOnlinePlayers().stream().map((v0) -> {
            return v0.getName();
        }).filter(n -> {
            return n.toLowerCase().startsWith(input.toLowerCase());
        }).collect(Collectors.toList());
    }
}
