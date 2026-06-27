package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.event.EventState;
import com.d4nger.lavarise.leaderboard.LeaderboardGUI;
import com.d4nger.lavarise.util.TimeUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * @author WAHAJ
 */
public class LavaRiseCommand implements CommandExecutor {

    private final DGLavaRise plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public LavaRiseCommand(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "wand" -> handleWand(sender);
            case "borderselection" -> handleBorderSelection(sender, args);
            case "info" -> handleInfo(sender);
            case "start" -> handleStart(sender);
            case "forcestart" -> handleForceStart(sender);
            case "stop" -> handleStop(sender);
            case "pause" -> handlePause(sender);
            case "unpause" -> handleUnpause(sender);
            case "glow" -> handleGlow(sender, args);
            case "lobbyglow" -> handleLobbyGlow(sender, args);
            case "settime" -> handleSetTime(sender, args);
            case "setmatchstart" -> handleSetMatchStart(sender, args);
            case "fastup" -> handleFastUp(sender, args);
            case "lobby" -> handleLobby(sender, args);
            case "gui" -> handleGui(sender);
            case "reload" -> handleReload(sender);
            case "eliminate" -> handleEliminate(sender, args);
            case "spectator" -> handleSpectator(sender, args);
            case "reset" -> handleReset(sender);
            case "resetsystem" -> handleResetSystem(sender, args);
            case "winner" -> handleWinner(sender, args);
            case "forcejoin" -> handleForceJoin(sender, args);
            case "revive" -> handleRevive(sender, args);
            case "cleartop" -> handleClearTop(sender);
            case "ban" -> handleBan(sender, args);
            case "randomloot" -> handleRandomLoot(sender, args);
            case "mapcreate" -> handleMapCreate(sender, args);
            case "mapdelete" -> handleMapDelete(sender);
            case "mapmerge" -> handleMapMerge(sender);
            case "tp" -> handleTp(sender, args);
            case "newjoinmatch" -> handleNewJoinMatch(sender, args);
            case "apples" -> handleApples(sender, args);
            case "custom" -> handleCustomItems(sender);
            case "arena"     -> handleArena(sender, args);
            case "testing" -> handleTesting(sender, args);
            case "setcenter" -> handleSetCenter(sender);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void saveLootConfig() {
        try {
            ((org.bukkit.configuration.file.YamlConfiguration) plugin.getLootConfig())
                .save(new java.io.File(plugin.getDataFolder(), "loot.yml"));
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Failed to save loot.yml: " + e.getMessage());
        }
    }

    // ==================== BORDER SELECTION ====================

    private void handleBorderSelection(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        var bs = plugin.getBorderSelection();

        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#00FFFF:#0088FF><b>Border Selection:</b></gradient> " +
                            (bs.isEnabled() ? "<green>ON</green>" : "<red>OFF</red>"));
            if (bs.isEnabled()) {
                plugin.getMessageManager().sendRaw(sender,
                        "<gray>World Border: <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() +
                                "</yellow> | Min: <yellow>" + bs.getBorderMinX() + "," + bs.getBorderMinZ() +
                                "</yellow> Max: <yellow>" + bs.getBorderMaxX() + "," + bs.getBorderMaxZ() + "</yellow></gray>");
            }
            double liveSize = bs.getLiveWorldBorderSize();
            if (liveSize > 0) {
                plugin.getMessageManager().sendRaw(sender,
                        "<gray>Current World Border Size: <yellow>" + (int) liveSize + "</yellow> (max allowed: <yellow>" + BorderSelection.MAX_BORDER_SIZE + "</yellow>)</gray>");
            }
            return;
        }

        switch (args[1].toLowerCase()) {
            case "on" -> {
                double liveSize = bs.getLiveWorldBorderSize();
                if (liveSize < 0) {
                    plugin.getMessageManager().sendRaw(sender, "<red>Arena set nahi hai! Pehle arena set karo.</red>");
                    return;
                }
                if (liveSize > BorderSelection.MAX_BORDER_SIZE) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<red><b>⚠ World border bahut bada hai!</b></red>");
                    plugin.getMessageManager().sendRaw(sender,
                            "<red>Current size: <yellow>" + (int) liveSize + "</yellow> | Max allowed: <yellow>" + BorderSelection.MAX_BORDER_SIZE + "</yellow></red>");
                    plugin.getMessageManager().sendRaw(sender,
                            "<gray>Pehle world border chhota karo: <yellow>/worldborder set " + BorderSelection.MAX_BORDER_SIZE + "</yellow></gray>");
                    return;
                }
                boolean ok = bs.enable();
                if (!ok) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<red>Border enable nahi hua. Arena ya world check karo.</red>");
                    return;
                }
                plugin.getMessageManager().sendRaw(sender,
                        "<gradient:#00FFFF:#0088FF><b>Border Selection ON!</b></gradient>");
                plugin.getMessageManager().sendRaw(sender,
                        "<gray>World border auto-detected: <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() +
                                "</yellow> | Min: <yellow>" + bs.getBorderMinX() + "," + bs.getBorderMinZ() +
                                "</yellow> Max: <yellow>" + bs.getBorderMaxX() + "," + bs.getBorderMaxZ() + "</yellow></gray>");
                plugin.getMessageManager().sendRaw(sender,
                        "<gray>Lava ab sirf border ke andar rise hogi. Players border se bahar nahi ja sakte.</gray>");
            }
            case "off" -> {
                bs.disable();
                plugin.getMessageManager().sendRaw(sender,
                        "<gradient:#00FFFF:#0088FF><b>Border Selection OFF.</b></gradient> " +
                                "<gray>Lava poore arena mein rise hogi.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lavarise borderselection on/off</red>");
        }
    }

    // ==================== INFO ====================

    private void handleInfo(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        var em = plugin.getEventManager();
        var am = plugin.getArenaManager();
        var bs = plugin.getBorderSelection();
        var lm = plugin.getLootManager();
        var pt = plugin.getPlayerTracker();
        var lobby = plugin.getLobbyManager();

        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                "<b><gradient:#FF0000:#FF6600:#FFAA00>DG_LavaRise Info</gradient></b>");
        plugin.getMessageManager().sendRaw(sender,
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

        // Event Status
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Event:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>State:</gray> <yellow>" + em.getState().name() + "</yellow>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Duration:</gray> <yellow>" + plugin.getConfig().getString("event.default-duration", "5m") + "</yellow>");
        if (em.isRunning()) {
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Time Remaining:</gray> <yellow>" + em.getRemainingTimeFormatted() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Speed Multiplier:</gray> <yellow>" + String.format("%.1f", em.getMultiplier()) + "x</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Lava Y Level:</gray> <yellow>" + em.getCurrentLavaY() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Players Alive:</gray> <yellow>" + pt.getAliveOnlineCount() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Total Tracked:</gray> <yellow>" + pt.getTotalTrackedCount() + "</yellow>");
        }

        // Arena
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Arena:</gradient>");
        if (am.hasArena()) {
            var arena = am.getArena();
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>World:</gray> <yellow>" + arena.getWorldName() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Min:</gray> <yellow>" + arena.getMinX() + ", " + arena.getMinY() + ", " + arena.getMinZ() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Max:</gray> <yellow>" + arena.getMaxX() + ", " + arena.getMaxY() + ", " + arena.getMaxZ() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Size:</gray> <yellow>" + arena.getWidthX() + "x" + arena.getHeight() + "x" + arena.getWidthZ() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Blocks/Layer:</gray> <yellow>" + arena.getBlocksPerLayer() + "</yellow>");
        } else {
            plugin.getMessageManager().sendRaw(sender, "  <red>No arena set!</red>");
        }

        // Border
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#00FFFF:#0088FF>Border:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Status:</gray> " + (bs.isEnabled() ? "<green>ON</green>" : "<red>OFF</red>"));
        double liveSize = bs.getLiveWorldBorderSize();
        if (liveSize > 0) {
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>World Border Size:</gray> <yellow>" + (int) liveSize + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Max Allowed:</gray> <yellow>" + BorderSelection.MAX_BORDER_SIZE + "</yellow>");
            boolean oversized = liveSize > BorderSelection.MAX_BORDER_SIZE;
            if (oversized) {
                plugin.getMessageManager().sendRaw(sender,
                        "  <red>⚠ World border max size se bada hai! Border selection enable nahi hoga.</red>");
            }
        }
        if (bs.isEnabled()) {
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Active Border:</gray> <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Min X,Z:</gray> <yellow>" + bs.getBorderMinX() + ", " + bs.getBorderMinZ() + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Max X,Z:</gray> <yellow>" + bs.getBorderMaxX() + ", " + bs.getBorderMaxZ() + "</yellow>");
        }

        // Loot
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#55BBFF:#3399FF>Loot:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Enabled:</gray> " + (lm.isEnabled() ? "<green>YES</green>" : "<red>NO</red>"));
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Timer:</gray> <yellow>" + plugin.getLootConfig().getString("timer", "2m") + "</yellow>");
        if (lm.isEnabled() && em.isRunning()) {
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Next Drop:</gray> <yellow>" + lm.getNextLootFormatted() + "</yellow>");
        }

        // Lobby
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Lobby:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Enabled:</gray> " + (lobby.isEnabled() ? "<green>YES</green>" : "<red>NO</red>"));

        // Death/Ban
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FF6666:#FF3333>Death Mode Mode:</gradient>");
        boolean banOn = plugin.getConfig().getBoolean("death.ban-on-death", false);
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Ban on death:</gray> " + (banOn ? "<red>ON (kick)</red>" : "<green>OFF (spectator)</green>"));

        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
    }

    // ==================== WAND ====================

    private void handleWand(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return;
        }
        plugin.getArenaSelection().giveWand(player);
        plugin.getMessageManager().sendPrefixed(player, "wand-given");
    }

    // ==================== FORCE START ====================

    private void handleForceStart(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        // Allow force start if arena is set OR map world is active with border selection
        boolean hasArena = plugin.getArenaManager().hasArena();
        boolean hasMapWorld = plugin.getMapManager().hasActiveMap()
                && plugin.getBorderSelection().isEnabled();

        if (!hasArena && !hasMapWorld) {
            plugin.getMessageManager().sendRaw(sender,
                    "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena, or <yellow>/lr mapcreate</yellow> to load map.</red>");
            return;
        }

        EventState state = plugin.getEventManager().getState();

        if (state == EventState.RUNNING) {
            plugin.getMessageManager().sendPrefixed(sender, "event-already-running");
            return;
        }

        plugin.getEventManager().forceStart();
        plugin.getMessageManager().sendRaw(sender,
                "<b><gradient:#FF6600:#FFD700>⚡ ᴄᴏᴜɴᴛᴅᴏᴡɴ ꜱᴋɪᴘᴘᴇᴅ! ⚡</gradient></b> <gray>Starting in 5 seconds...</gray>");
    }

    private void handleStart(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        // Allow start if arena is set OR map world is active with border selection
        boolean hasArena = plugin.getArenaManager().hasArena();
        boolean hasMapWorld = plugin.getMapManager().hasActiveMap()
                && plugin.getBorderSelection().isEnabled();

        if (!hasArena && !hasMapWorld) {
            plugin.getMessageManager().sendRaw(sender,
                    "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena, or <yellow>/lr mapcreate</yellow> to load map.</red>");
            return;
        }

        EventState state = plugin.getEventManager().getState();

        if (state == EventState.PAUSED) {
            plugin.getEventManager().unpause();
            return;
        }

        if (state == EventState.RUNNING) {
            plugin.getMessageManager().sendPrefixed(sender, "event-already-running");
            return;
        }

        if (state == EventState.COUNTDOWN) {
            plugin.getMessageManager().sendPrefixed(sender, "countdown-already-running");
            return;
        }

        plugin.getEventManager().start();
    }

    // ==================== STOP ====================

    private void handleStop(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        EventState state = plugin.getEventManager().getState();
        if (state == EventState.IDLE) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }

        plugin.getEventManager().stop();
    }

    // ==================== PAUSE ====================

    private void handlePause(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        if (plugin.getEventManager().getState() != EventState.RUNNING) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }

        plugin.getEventManager().pause();
    }

    // ==================== UNPAUSE ====================

    private void handleUnpause(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }

        if (!plugin.getEventManager().isPaused()) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-paused");
            return;
        }

        plugin.getEventManager().unpause();
    }

    // ==================== GLOW EFFECTS ====================

    private void handleGlow(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            // Show current status
            boolean glowEnabled = plugin.getEventManager().isGlowEnabled();
            String colorMode = plugin.getEventManager().getGlowColorMode();
            
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    " <gradient:#FF6B35:#FFD700>Glow Effects Status:</gradient>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Global Glow:</gray> " + (glowEnabled ? "<green>ON</green>" : "<red>OFF</red>"));
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Color Mode:</gray> <yellow>" + colorMode + "</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Switch Timer:</gray> <yellow>" + plugin.getEventManager().getGlowSwitchSeconds() + "s</yellow>");
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise glow on/off</gold> <dark_gray>»</dark_gray> <gray>Enable/disable all glow effects</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise glow color <color></gold> <dark_gray>»</dark_gray> <gray>Set glow color</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise glow timer <ticks></gold> <dark_gray>»</dark_gray> <gray>Set color switch speed (1-200 ticks)</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Colors: rainbow, red, orange, yellow, green, cyan, blue, purple, white, black</gray>");
            plugin.getMessageManager().sendRaw(sender, "");
            return;
        }

        String subArg = args[1].toLowerCase();

        switch (subArg) {
            case "on" -> {
                plugin.getEventManager().setGlowEnabled(true);
                plugin.getMessageManager().sendRaw(sender,
                        "<b><gradient:#00FF88:#00CC66>Glow Effects ENABLED!</gradient></b> <gray>All glow effects are now active.</gray>");
            }
            case "off" -> {
                plugin.getEventManager().setGlowEnabled(false);
                plugin.getMessageManager().sendRaw(sender,
                        "<b><gradient:#FF4444:#FF0000>Glow Effects DISABLED!</gradient></b> <gray>All glow effects are now inactive.</gray>");
            }
            case "color" -> {
                if (args.length < 3) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<red>Usage: /lavarise glow color <color></red>");
                    plugin.getMessageManager().sendRaw(sender,
                            "<gray>Available colors: rainbow, red, orange, yellow, green, cyan, blue, purple, white, black</gray>");
                    return;
                }
                
                String color = args[2].toLowerCase();
                plugin.getEventManager().setGlowColor(color);
                
                if ("rainbow".equals(color)) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<b><gradient:#FF0000:#FF8800:#FFFF00:#00FF00:#00FFFF:#0088FF:#8800FF>Glow color set to RAINBOW!</gradient></b>");
                } else {
                    plugin.getMessageManager().sendRaw(sender,
                            "<b><gradient:#00FF88:#00CC66>Glow color set to " + color.toUpperCase() + "!</gradient></b>");
                }
            }
            case "timer" -> {
                if (args.length < 3) {
                    double current = plugin.getEventManager().getGlowSwitchSeconds();
                    plugin.getMessageManager().sendRaw(sender,
                            "<gradient:#FF6B35:#FFD700><b>Glow Switch Timer:</b></gradient> <yellow>" + current + "s</yellow>");
                    plugin.getMessageManager().sendRaw(sender,
                            "<gray>Usage: <yellow>/lavarise glow timer <seconds></yellow> (e.g. 0.5, 0.75, 1, 1.5, 2)</gray>");
                    return;
                }
                double seconds;
                try {
                    seconds = Double.parseDouble(args[2]);
                } catch (NumberFormatException e) {
                    plugin.getMessageManager().sendRaw(sender, "<red>Invalid value! Use seconds (e.g. 0.5, 0.75, 1, 1.5, 2)</red>");
                    return;
                }
                if (seconds < 0.05 || seconds > 10.0) {
                    plugin.getMessageManager().sendRaw(sender, "<red>Timer must be between 0.05 and 10 seconds!</red>");
                    return;
                }
                plugin.getEventManager().setGlowSwitchSeconds(seconds);
                plugin.getMessageManager().sendRaw(sender,
                        "<b><gradient:#FF6B35:#FFD700>Glow switch timer set to " + seconds + "s</gradient></b> <gray>Applied instantly.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lavarise glow on/off/color <color>/timer <ticks></red>");
        }
    }

    private void handleLobbyGlow(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            // Show current status
            boolean lobbyGlowEnabled = plugin.getEventManager().isLobbyGlowEnabled();
            
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    " <gradient:#FFD700:#FFA500>Lobby Glow Status:</gradient>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Lobby Glow:</gray> " + (lobbyGlowEnabled ? "<green>ON</green>" : "<red>OFF</red>"));
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Note:</gray> <yellow>Only works in lobby state (not countdown)</yellow>");
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise lobbyglow on/off</gold> <dark_gray>»</dark_gray> <gray>Enable/disable lobby glow effects</gray>");
            plugin.getMessageManager().sendRaw(sender, "");
            return;
        }

        String subArg = args[1].toLowerCase();

        switch (subArg) {
            case "on" -> {
                plugin.getEventManager().setLobbyGlowEnabled(true);
                plugin.getMessageManager().sendRaw(sender,
                        "<b><gradient:#00FF88:#00CC66>Lobby Glow ENABLED!</gradient></b> <gray>Glow effects will show in lobby state.</gray>");
            }
            case "off" -> {
                plugin.getEventManager().setLobbyGlowEnabled(false);
                plugin.getMessageManager().sendRaw(sender,
                        "<b><gradient:#FF4444:#FF0000>Lobby Glow DISABLED!</gradient></b> <gray>No glow effects in lobby state.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lavarise lobbyglow on/off</red>");
        }
    }

    // ==================== SET MATCH START ====================

    private void handleSetMatchStart(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            int current = plugin.getConfig().getInt("event.countdown-seconds", 30);
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FFD700:#FFA500><b>Match Start Time:</b></gradient> <yellow>" + current + "s</yellow>");
            plugin.getMessageManager().sendRaw(sender,
                    "<gray>Usage: <yellow>/lavarise setmatchstart <time></yellow> (e.g. 30s, 1m, 2m)</gray>");
            return;
        }

        long ticks = com.d4nger.lavarise.util.TimeUtil.parseToTicks(args[1]);
        if (ticks <= 0) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
            return;
        }

        plugin.getEventManager().setMatchStartTime(args[1]);
        int seconds = (int) (ticks / 20);
        plugin.getMessageManager().sendRaw(sender,
                "<gradient:#FFD700:#FFA500><b>Match start countdown set to</b></gradient> <yellow>" + seconds + "s</yellow> <gray>(" + args[1] + ")</gray>");
    }

    // ==================== SET TIME ====================

    private void handleSetTime(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
            return;
        }

        long ticks = TimeUtil.parseToTicks(args[1]);
        if (ticks <= 0) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
            return;
        }

        plugin.getEventManager().setDuration(args[1]);
        plugin.getMessageManager().sendRaw(sender,
                "<green>Duration set to <yellow>" + args[1] + "</yellow></green>");
    }

    // ==================== FASTUP ====================

    private void handleFastUp(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
            return;
        }

        String multStr = args[1].toLowerCase().replace("x", "");
        double mult;
        try {
            mult = Double.parseDouble(multStr);
        } catch (NumberFormatException e) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
            return;
        }

        if (mult < 1 || mult > 10) {
            plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
            return;
        }

        if (!plugin.getEventManager().isRunning()) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }

        // Optional timer: /lavarise fastup 2x 30s
        if (args.length >= 3) {
            long timerTicks = com.d4nger.lavarise.util.TimeUtil.parseToTicks(args[2]);
            if (timerTicks <= 0) {
                plugin.getMessageManager().sendRaw(sender,
                        "<red>Invalid timer! Use: 30s, 1m, 2m etc.</red>");
                return;
            }
            plugin.getEventManager().setMultiplierTimed(mult, timerTicks);
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FF4400:#FF0000><b>FastUp " + String.format("%.1f", mult) + "x</b></gradient> " +
                    "<gray>for <yellow>" + args[2] + "</yellow> then back to 1x.</gray>");
        } else {
            plugin.getEventManager().setMultiplier(mult);
        }
    }

    // ==================== LOBBY ====================

    private void handleLobby(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) { sendHelp(sender); return; }

        switch (args[1].toLowerCase()) {
            case "on" -> {
                plugin.getLobbyManager().setEnabled(true);
                plugin.getMessageManager().sendPrefixed(sender, "lobby-on");
            }
            case "off" -> {
                plugin.getLobbyManager().setEnabled(false);
                plugin.getLobbyManager().releaseAllPositions();
                plugin.getMessageManager().sendPrefixed(sender, "lobby-off");
            }
            case "pos" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Only players can set positions.");
                    return;
                }
                if (args.length < 3) {
                    plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                    return;
                }
                int posNum;
                try { posNum = Integer.parseInt(args[2]); }
                catch (NumberFormatException e) {
                    plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                    return;
                }
                plugin.getLobbyManager().setPosition(posNum, player.getLocation());
                plugin.getMessageManager().sendRaw(player,
                        "<green>Lobby position <yellow>#" + posNum + "</yellow> set at your location! <gray>(Green glass placed)</gray></green>");
            }
            case "remove" -> {
                // /lavarise lobby remove pos <n>  OR  /lavarise lobby remove <n>
                int posNum = -1;
                if (args.length >= 4 && "pos".equalsIgnoreCase(args[2])) {
                    try { posNum = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {}
                } else if (args.length >= 3) {
                    try { posNum = Integer.parseInt(args[2]); } catch (NumberFormatException ignored) {}
                }
                if (posNum < 0) {
                    plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                    return;
                }
                plugin.getLobbyManager().removePosition(posNum);
                plugin.getMessageManager().sendRaw(sender,
                        "<green>Lobby position <yellow>#" + posNum + "</yellow> removed!</green>");
            }
            case "forcejoin" -> {
                if (args.length < 3) {
                    plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    return;
                }
                Player target = org.bukkit.Bukkit.getPlayer(args[2]);
                if (target == null) {
                    plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    return;
                }
                int posNum = -1;
                if (args.length >= 4) {
                    try { posNum = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {}
                }
                plugin.getLobbyManager().forceJoin(target, posNum);
                plugin.getMessageManager().sendRaw(sender,
                        "<green>" + target.getName() + " force joined lobby!</green>");
                plugin.getMessageManager().sendRaw(target,
                        plugin.getMessageManager().getRaw("prefix-green") + "<green>You have been placed in the lobby!</green>");
            }
            case "forceleave" -> {
                if (args.length < 3) {
                    plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    return;
                }
                Player target = org.bukkit.Bukkit.getPlayer(args[2]);
                if (target == null) {
                    plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    return;
                }
                plugin.getLobbyManager().forceLeave(target);
                plugin.getMessageManager().sendRaw(sender,
                        "<green>" + target.getName() + " removed from lobby!</green>");
                plugin.getMessageManager().sendRaw(target,
                        plugin.getMessageManager().getRaw("prefix") + "<red>You have been removed from the lobby.</red>");
            }
            case "addall" -> {
                if (!plugin.getLobbyManager().isEnabled()) {
                    plugin.getMessageManager().sendRaw(sender, "<red>Lobby is not enabled! Use /lavarise lobby on first.</red>");
                    return;
                }
                int added = plugin.getLobbyManager().addAllPlayers();
                plugin.getMessageManager().sendRaw(sender,
                        "<green>Added <yellow>" + added + "</yellow> players to lobby with random positions!</green>");
            }
            default -> sendHelp(sender);
        }
    }

    // ==================== RANDOM LOOT ====================

    private void handleRandomLoot(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            // Show usage
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    " <gradient:#55BBFF:#3399FF>Random Loot Commands:</gradient>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise randomloot on</gold> <dark_gray>»</dark_gray> <gray>Enable loot system</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise randomloot off</gold> <dark_gray>»</dark_gray> <gray>Disable loot system</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise randomloot timer <time></gold> <dark_gray>»</dark_gray> <gray>Set loot interval</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gray>Examples: 1m, 2m, 5m, 32m, 1h</gray>");
            plugin.getMessageManager().sendRaw(sender, "");

            // Show current status
            boolean lootEnabled = plugin.getLootManager().isEnabled();
            String currentTimer = plugin.getLootConfig().getString("timer", "2m");
            plugin.getMessageManager().sendRaw(sender,
                    " <gray>Status:</gray> " + (lootEnabled ?
                            "<green>ENABLED</green>" : "<red>DISABLED</red>"));
            plugin.getMessageManager().sendRaw(sender,
                    " <gray>Timer:</gray> <yellow>" + currentTimer + "</yellow>");

            if (lootEnabled && plugin.getEventManager().isRunning()) {
                plugin.getMessageManager().sendRaw(sender,
                        " <gray>Next drop:</gray> <gradient:#55BBFF:#3399FF>" +
                                plugin.getLootManager().getNextLootFormatted() + "</gradient>");
            }
            plugin.getMessageManager().sendRaw(sender, "");
            return;
        }

        String subArg = args[1].toLowerCase();

        switch (subArg) {
            case "on" -> {
                plugin.getLootManager().setEnabled(true);
                plugin.getLootConfig().set("enabled", true);
                saveLootConfig();

                plugin.getMessageManager().sendRaw(sender,
                        plugin.getMessageManager().getRaw("prefix-green") + "<green>Random Loot system <b>ENABLED</b>!</green>");

                // If event running, start loot immediately
                if (plugin.getEventManager().isRunning() && !plugin.getEventManager().isPaused()) {
                    plugin.getLootManager().start();
                    plugin.getMessageManager().sendRaw(sender,
                            plugin.getMessageManager().getRaw("prefix-green") + "<gray>Loot timer started (event is running).</gray>");
                }
            }

            case "off" -> {
                plugin.getLootManager().setEnabled(false);
                plugin.getLootManager().stop();
                plugin.getLootConfig().set("enabled", false);
                saveLootConfig();

                plugin.getMessageManager().sendRaw(sender,
                        plugin.getMessageManager().getRaw("prefix") + "<red>Random Loot system <b>DISABLED</b>!</red>");
            }

            case "timer" -> {
                if (args.length < 3) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<red>Usage: /lavarise randomloot timer <time></red>");
                    plugin.getMessageManager().sendRaw(sender,
                            "<gray>Examples: 1m, 2m, 5m, 10m, 32m, 1h</gray>");
                    return;
                }

                String timeInput = args[2];
                long ticks = TimeUtil.parseToTicks(timeInput);

                if (ticks <= 0) {
                    plugin.getMessageManager().sendRaw(sender,
                            "<red>Invalid time format! Use: 1m, 2m, 5m, 10m, 32m, 1h</red>");
                    return;
                }

                // Update timer INSTANTLY
                plugin.getLootManager().setTimer(timeInput);

                // Save to config
                plugin.getLootConfig().set("timer", timeInput);
                saveLootConfig();

                plugin.getMessageManager().sendRaw(sender,
                        plugin.getMessageManager().getRaw("prefix-green") + "<green>Loot timer set to <yellow>" + timeInput +
                                "</yellow>! Changes applied instantly.</green>");

                // Show next drop time
                if (plugin.getLootManager().isEnabled() && plugin.getEventManager().isRunning()) {
                    plugin.getMessageManager().sendRaw(sender,
                            plugin.getMessageManager().getRaw("prefix-green") + "<gray>Next loot drop in: <gradient:#55BBFF:#3399FF>" +
                                    plugin.getLootManager().getNextLootFormatted() + "</gradient></gray>");
                }
            }

            default -> {
                plugin.getMessageManager().sendRaw(sender,
                        "<red>Unknown sub-command. Use: on, off, timer</red>");
                plugin.getMessageManager().sendRaw(sender,
                        "<gray>/lavarise randomloot on/off/timer <time></gray>");
            }
        }
    }

    // ==================== BAN SYSTEM ====================

    private void handleBan(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            boolean banOn = plugin.getConfig().getBoolean("death.ban-on-death", false);
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    " <gradient:#FF6666:#FF3333>Ban System Status:</gradient>");
            plugin.getMessageManager().sendRaw(sender,
                    " <gray>Death mode:</gray> " + (banOn ?
                            "<red>BAN (kick on death)</red>" :
                            "<green>SPECTATOR (spectate on death)</green>"));
            plugin.getMessageManager().sendRaw(sender, "");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise ban on</gold> <dark_gray>»</dark_gray> <gray>Kick players on death</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise ban off</gold> <dark_gray>»</dark_gray> <gray>Spectator on death (default)</gray>");
            plugin.getMessageManager().sendRaw(sender,
                    "  <gold>/lavarise ban spectators</gold> <dark_gray>»</dark_gray> <gray>Kick all spectators now</gray>");
            plugin.getMessageManager().sendRaw(sender, "");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "on" -> {
                plugin.getConfig().set("death.ban-on-death", true);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>Death ban mode ENABLED!</gradient> <gray>Players will be kicked on death.</gray>");
                plugin.getMessageManager().broadcastRaw(
                        plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>Death Ban Mode ACTIVATED!</gradient> <gray>Eliminated = kicked!</gray>");
            }

            case "off" -> {
                plugin.getConfig().set("death.ban-on-death", false);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        plugin.getMessageManager().getRaw("prefix-green") + "<gradient:#55FF55:#00CC00>Death ban mode DISABLED!</gradient> <gray>Spectator on death.</gray>");
            }

            case "spectators" -> handleBanSpectators(sender);

            default -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lavarise ban on/off/spectators</red>");
        }
    }

    private void handleBanSpectators(CommandSender sender) {
        var spectators = plugin.getPlayerTracker().getSpectators();

        if (spectators.isEmpty()) {
            plugin.getMessageManager().sendRaw(sender,
                    plugin.getMessageManager().getRaw("prefix") + "<yellow>No spectators to remove.</yellow>");
            return;
        }

        int kicked = 0;
        String kickMsgRaw = plugin.getConfig().getString("death.ban-kick-message",
                "<b><gradient:#FF0000:#CC0000>Eliminated from Tournament!</gradient></b>");
        net.kyori.adventure.text.Component kickMsg = miniMessage.deserialize(kickMsgRaw);

        var spectatorsCopy = new java.util.HashSet<>(spectators);

        for (java.util.UUID uuid : spectatorsCopy) {
            Player spectator = Bukkit.getPlayer(uuid);
            if (spectator == null || !spectator.isOnline()) {
                continue;
            }
            if (spectator.isOp()) {
                continue;
            }

            spectator.kick(kickMsg);
            plugin.getPlayerTracker().removeSpectator(uuid);
            kicked++;
        }

        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>" + kicked +
                        " spectator(s) have been removed!</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                plugin.getMessageManager().getRaw("prefix") + "<green>Kicked " + kicked + " spectator(s).</green>");
    }

    // ==================== GUI ====================

    private void handleGui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can open the GUI.");
            return;
        }
        new LeaderboardGUI(plugin).open(player);
    }

    // ==================== RELOAD ====================

    private void handleReload(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        plugin.reloadAllConfigs();
        plugin.getMessageManager().sendPrefixed(sender, "config-reloaded");
    }

    // ==================== ELIMINATE ====================

    private void handleEliminate(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        plugin.getPlayerTracker().eliminatePlayer(target.getUniqueId());

        boolean banOn = plugin.getConfig().getBoolean("death.ban-on-death", false);
        if (banOn) {
            String kickMsgRaw = plugin.getConfig().getString("death.ban-kick-message",
                    "<b><gradient:#FF0000:#CC0000>Eliminated!</gradient></b>");
            target.kick(miniMessage.deserialize(kickMsgRaw));
        } else {
            target.setGameMode(GameMode.SPECTATOR);
            plugin.getPlayerTracker().addSpectator(target.getUniqueId());
        }

        plugin.getMessageManager().broadcastRaw(
                plugin.getMessageManager().getRaw("player-eliminated")
                        .replace("{player}", target.getName()));

        plugin.getEventManager().checkWinner();
    }

    // ==================== SPECTATOR ====================

    private void handleSpectator(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 3) {
            sendHelp(sender);
            return;
        }

        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "add" -> {
                plugin.getPlayerTracker().addSpectator(target.getUniqueId());
                target.setGameMode(GameMode.SPECTATOR);
                plugin.getMessageManager().broadcastRaw(
                        plugin.getMessageManager().getRaw("spectator-added")
                                .replace("{player}", target.getName()));
            }
            case "remove" -> {
                plugin.getPlayerTracker().removeSpectator(target.getUniqueId());
                target.setGameMode(GameMode.SURVIVAL);
                plugin.getMessageManager().broadcastRaw(
                        plugin.getMessageManager().getRaw("spectator-removed")
                                .replace("{player}", target.getName()));
            }
            default -> sendHelp(sender);
        }
    }

    // ==================== RESET SYSTEM ====================

    private void handleResetSystem(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            boolean on = plugin.getConfig().getBoolean("performance.snapshot-enabled", true);
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FFD700:#FFA500><b>Reset System:</b></gradient> " +
                    (on ? "<green>ON</green> <gray>(map snapshot on match start)</gray>"
                        : "<red>OFF</red> <gray>(only lava cleared on reset)</gray>"));
            plugin.getMessageManager().sendRaw(sender,
                    "<gray>Usage: <yellow>/lavarise resetsystem on/off</yellow></gray>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "on" -> {
                plugin.getConfig().set("performance.snapshot-enabled", true);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<green><b>Reset System ON</b></green> <gray>- Map snapshot will be taken on match start.</gray>");
            }
            case "off" -> {
                plugin.getConfig().set("performance.snapshot-enabled", false);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<red><b>Reset System OFF</b></red> <gray>- Only lava will be cleared on reset.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lavarise resetsystem on/off</red>");
        }
    }

    // ==================== RESET ====================

    private void handleReset(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!plugin.getMapSnapshot().hasSnapshot()) {
            plugin.getArenaManager().resetArena();
            plugin.getMessageManager().sendPrefixed(sender, "arena-reset");
            return;
        }
        plugin.getMapSnapshot().restore(() ->
                plugin.getMessageManager().sendPrefixed(sender, "arena-reset"));
    }

    // ==================== WINNER ====================

    private void handleWinner(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        if (!plugin.getEventManager().isRunning()) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }

        plugin.getEventManager().forceWinner(target);
    }

    // ==================== REVIVE ====================

    private void handleRevive(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        if (!plugin.getEventManager().isRunning()) {
            plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }

        var tracker = plugin.getPlayerTracker();

        // Remove from spectators if spectating
        tracker.removeSpectator(target.getUniqueId());

        // Re-add or revive in tracker
        var data = tracker.getData(target.getUniqueId());
        if (data != null) {
            // Already tracked - revive
            data.setAlive(true);
        } else {
            // Not tracked - add fresh
            tracker.addPlayer(target);
        }

        // Set survival gamemode
        target.setGameMode(GameMode.SURVIVAL);

        // Revive location logic
        var arena = plugin.getArenaManager().getArena();
        int lavaY = plugin.getEventManager().getCurrentLavaY();
        int defaultX = plugin.getConfig().getInt("revive.default-x", 65);
        int defaultY = plugin.getConfig().getInt("revive.default-y", 73);
        int defaultZ = plugin.getConfig().getInt("revive.default-z", 97);

        org.bukkit.World reviveWorld = arena != null ? arena.getWorld() : null;
        if (reviveWorld == null && plugin.getBorderSelection().isEnabled()) {
            reviveWorld = Bukkit.getWorld(plugin.getBorderSelection().getBorderWorld());
        }

        if (reviveWorld != null) {
            org.bukkit.Location reviveLoc;
            if (lavaY < defaultY) {
                // Lava hasn't reached default Y - use default location
                reviveLoc = new org.bukkit.Location(reviveWorld, defaultX + 0.5, defaultY, defaultZ + 0.5);
            } else {
                // Lava passed default Y - place green concrete 10 above lava and TP there
                var bs = plugin.getBorderSelection();
                int minX = bs.isEnabled() && arena != null ? bs.clampMinX(arena.getMinX()) : (arena != null ? arena.getMinX() : defaultX);
                int maxX = bs.isEnabled() && arena != null ? bs.clampMaxX(arena.getMaxX()) : (arena != null ? arena.getMaxX() : defaultX);
                int minZ = bs.isEnabled() && arena != null ? bs.clampMinZ(arena.getMinZ()) : (arena != null ? arena.getMinZ() : defaultZ);
                int maxZ = bs.isEnabled() && arena != null ? bs.clampMaxZ(arena.getMaxZ()) : (arena != null ? arena.getMaxZ() : defaultZ);
                java.util.Random rng = new java.util.Random();
                int rx = minX + rng.nextInt(Math.max(1, maxX - minX));
                int rz = minZ + rng.nextInt(Math.max(1, maxZ - minZ));
                int safeY = Math.min(lavaY + 10, arena != null ? arena.getMaxY() : lavaY + 10);
                // Place green concrete platform
                reviveWorld.getBlockAt(rx, safeY - 1, rz).setType(org.bukkit.Material.GREEN_CONCRETE, false);
                reviveLoc = new org.bukkit.Location(reviveWorld, rx + 0.5, safeY, rz + 0.5);
            }
            target.teleport(reviveLoc);
        }

        // Give random loot
        if (plugin.getLootManager() != null) {
            plugin.getLootManager().giveReviveLoot(target);
        }

        plugin.getMessageManager().broadcastRaw(
                "<gradient:#00FF88:#00CC66><b>" + target.getName() + "</b></gradient> " +
                "<gray>has been <green>REVIVED</green> and is back in the match!</gray>");
        plugin.getMessageManager().sendRaw(target,
                plugin.getMessageManager().getRaw("prefix-green") + "<green><b>You have been revived!</b> Survive the lava!</green>");
    }

    // ==================== FORCE JOIN ====================

    private void handleForceJoin(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }

        if (args.length < 2) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }

        var em = plugin.getEventManager();

        if (em.isRunning()) {
            // Match running - add as alive player (works for spectators, OPs, anyone)
            var tracker = plugin.getPlayerTracker();
            tracker.removeSpectator(target.getUniqueId());

            var data = tracker.getData(target.getUniqueId());
            if (data != null) {
                data.setAlive(true);
            } else {
                tracker.addPlayer(target);
            }

            target.setGameMode(GameMode.SURVIVAL);

            // TP to center location
            org.bukkit.Location safe = plugin.getCenterManager().getSafeCenter();
            if (safe != null) target.teleport(safe);

            plugin.getMessageManager().broadcastRaw(
                    plugin.getMessageManager().getRaw("force-join")
                            .replace("{player}", target.getName()));
            plugin.getMessageManager().sendRaw(target,
                    plugin.getMessageManager().getRaw("prefix-green") + "<green>You have been added to the match!</green>");
        } else {
            // Lobby / idle - original lobby join
            plugin.getPlayerTracker().addPlayer(target);
            if (plugin.getLobbyManager().isEnabled()) {
                plugin.getLobbyManager().joinLobby(target);
            }
            plugin.getMessageManager().broadcastRaw(
                    plugin.getMessageManager().getRaw("force-join")
                            .replace("{player}", target.getName()));
        }
    }

    // ==================== CLEAR TOP ====================

    private void handleClearTop(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        plugin.getLeaderboardManager().clearTop();
        plugin.getMessageManager().sendPrefixed(sender, "top-cleared");
    }

    // ==================== APPLES ====================

    private void handleApples(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            boolean current = plugin.getConfig().getBoolean("lava.block-fire-resistance", true);
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FF6600:#FF3300><b>Fire Resistance Block:</b></gradient> " +
                    (current ? "<red>ON</red> <gray>(enchanted apples banned, fire res removed)</gray>"
                             : "<green>OFF</green> <gray>(players can use fire resistance)</gray>"));
            plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr apples on/off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on" -> {
                plugin.getConfig().set("lava.block-fire-resistance", true);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<red><b>Fire Resistance Block ON</b></red> <gray>— enchanted apples banned, fire res removed on lava damage.</gray>");
            }
            case "off" -> {
                plugin.getConfig().set("lava.block-fire-resistance", false);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<green><b>Fire Resistance Block OFF</b></green> <gray>— players can use fire resistance normally.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr apples on/off</red>");
        }
    }

    // ==================== NEW JOIN MATCH ====================

    private void handleNewJoinMatch(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            boolean current = plugin.getConfig().getBoolean("event.new-join-match", true);
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FFD700:#FFA500><b>New Join Match:</b></gradient> " +
                    (current ? "<green>ON</green> <gray>(new players join as alive)</gray>"
                             : "<red>OFF</red> <gray>(new players become spectators)</gray>"));
            plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr newjoinmatch on/off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on" -> {
                plugin.getConfig().set("event.new-join-match", true);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<green>New Join Match <b>ON</b></green> <gray>— new players will join as alive participants.</gray>");
            }
            case "off" -> {
                plugin.getConfig().set("event.new-join-match", false);
                plugin.saveConfig();
                plugin.getMessageManager().sendRaw(sender,
                        "<red>New Join Match <b>OFF</b></red> <gray>— new players will become spectators.</gray>");
            }
            default -> plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr newjoinmatch on/off</red>");
        }
    }

    // ==================== TESTING ====================

    private void handleTesting(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use testing mode.");
            return;
        }
        if (args.length < 2) {
            boolean active = plugin.getTestingManager().isActive();
            plugin.getMessageManager().sendRaw(sender,
                    "<gradient:#FF6600:#FFAA00><b>⚙ Testing Mode:</b></gradient> " +
                    (active ? "<green>ON</green>" : "<red>OFF</red>"));
            plugin.getMessageManager().sendRaw(sender,
                    "<gray>Usage: <yellow>/lr testing on</yellow> / <yellow>/lr testing off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on"  -> plugin.getTestingManager().enable(player);
            case "off" -> plugin.getTestingManager().disable(player);
            default    -> plugin.getMessageManager().sendRaw(sender,
                    "<red>Usage: /lr testing on/off</red>");
        }
    }

    // ==================== SET CENTER ====================

    private void handleSetCenter(CommandSender sender) {
        if (checkAdmin(sender)) return;
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can set center.");
            return;
        }
        plugin.getCenterManager().setCenter(player.getLocation());
        plugin.getMessageManager().sendRaw(sender,
                "<gradient:#FFD700:#FFA500><b>✔ Center location set!</b></gradient> " +
                "<gray>X:" + player.getLocation().getBlockX() + " Y:" + player.getLocation().getBlockY() + " Z:" + player.getLocation().getBlockZ() + "</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "<gray>Used for: spectator TP, revive spawn, stuck detection center.</gray>");
    }

    // ==================== ARENA SNAPSHOT ====================

    private void handleArena(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2 || !"snapshot".equalsIgnoreCase(args[1])) {
            plugin.getMessageManager().sendRaw(sender,
                    "<gray>Usage: <yellow>/lr arena snapshot</yellow> — manually take arena snapshot</gray>");
            boolean has = plugin.getMapSnapshot().hasSnapshot();
            plugin.getMessageManager().sendRaw(sender,
                    "<gray>Current snapshot: " + (has ? "<green>EXISTS</green>" : "<red>NONE</red>") + "</gray>");
            return;
        }
        if (!plugin.getArenaManager().hasArena()) {
            plugin.getMessageManager().sendRaw(sender,
                    "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena first.</red>");
            return;
        }
        plugin.getMessageManager().sendRaw(sender,
                "<gradient:#FF6600:#FFAA00><b>⚩ Taking arena snapshot...</b></gradient> <gray>This may take a moment.</gray>");
        plugin.getMapSnapshot().capture(() ->
                plugin.getMessageManager().sendRaw(sender,
                        "<green><b>✓ Arena snapshot complete!</b></green> <gray>Saved to disk. Safe to restart.</gray>"));
    }

    // ==================== CUSTOM ITEMS ====================

    private void handleCustomItems(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can open the custom items GUI.");
            return;
        }
        if (checkAdmin(sender)) {
            return;
        }
        new com.d4nger.lavarise.loot.CustomItemsGUI(plugin).open(player);
    }

    // ==================== MAP ====================

    private void handleMapCreate(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) return;
        String target = (args.length >= 2) ? args[1] : null;
        plugin.getMapManager().createMap(sender, target);
    }

    private void handleMapDelete(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        plugin.getMapManager().deleteMap(sender);
    }

    private void handleMapMerge(CommandSender sender) {
        if (checkAdmin(sender)) return;
        plugin.getMapManager().mergeMap(sender);
    }

    private void handleTp(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can teleport.");
            return;
        }
        if (args.length < 2) {
            plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr tp [map|overworld]</red>");
            return;
        }
        
        String destination = args[1].toLowerCase();
        if ("map".equalsIgnoreCase(destination)) {
            plugin.getMapManager().tpToMap(player);
        } else if ("overworld".equalsIgnoreCase(destination)) {
            plugin.getMapManager().tpToOverworld(player);
        } else {
            plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr tp [map|overworld]</red>");
        }
    }

    // ==================== HELPERS ====================

    private boolean checkAdmin(CommandSender sender) {
        if (!sender.hasPermission("lavarise.admin")) {
            plugin.getMessageManager().sendPrefixed(sender, "no-permission");
            return true;
        }
        return false;
    }

    private void sendHelp(CommandSender sender) {
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                "<b><gradient:#FF0000:#FF6600:#FFAA00>DG_LavaRise v1.0.0</gradient></b> <gray>by D4NGER</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Event
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Event Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise wand</gold> <dark_gray>»</dark_gray> <gray>Get arena wand</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise borderselection on/off</gold> <dark_gray>»</dark_gray> <gray>World border auto-detect & enforce</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise info</gold> <dark_gray>»</dark_gray> <gray>Show all plugin info</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise start</gold> <dark_gray>»</dark_gray> <gray>Start (30s countdown)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise forcestart</gold> <dark_gray>»</dark_gray> <gray>Force start (5s countdown)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise stop</gold> <dark_gray>»</dark_gray> <gray>Stop event</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise pause</gold> <dark_gray>»</dark_gray> <gray>Pause event</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise unpause</gold> <dark_gray>»</dark_gray> <gray>Resume event</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise glow on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle all glow effects</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobbyglow on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle lobby glow effects</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise glow color <color></gold> <dark_gray>»</dark_gray> <gray>Set glow color (rainbow/red/blue/etc)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise glow timer <seconds></gold> <dark_gray>»</dark_gray> <gray>Set glow switch speed (e.g. 0.5, 0.75, 1, 2)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise settime <time></gold> <dark_gray>»</dark_gray> <gray>Set duration</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise setmatchstart <time></gold> <dark_gray>»</dark_gray> <gray>Set countdown time</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise fastup <1x-10x></gold> <dark_gray>»</dark_gray> <gray>Speed up</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Lobby
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Lobby Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle lobby</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby pos <n></gold> <dark_gray>»</dark_gray> <gray>Set position at your location</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby remove <n></gold> <dark_gray>»</dark_gray> <gray>Remove position</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby forcejoin <player> [pos]</gold> <dark_gray>»</dark_gray> <gray>Force join lobby</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby forceleave <player></gold> <dark_gray>»</dark_gray> <gray>Remove from lobby</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise lobby addall</gold> <dark_gray>»</dark_gray> <gray>Add all players randomly</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Loot
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#55BBFF:#3399FF>Loot Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise randomloot on</gold> <dark_gray>»</dark_gray> <gray>Enable loot</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise randomloot off</gold> <dark_gray>»</dark_gray> <gray>Disable loot</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise randomloot timer <time></gold> <dark_gray>»</dark_gray> <gray>Set loot timer</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Ban
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FF6666:#FF3333>Ban Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise ban on</gold> <dark_gray>»</dark_gray> <gray>Kick on death</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise ban off</gold> <dark_gray>»</dark_gray> <gray>Spectator on death</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise ban spectators</gold> <dark_gray>»</dark_gray> <gray>Kick all spectators</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Admin
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FFD700:#FFA500>Admin Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise custom</gold> <dark_gray>»</dark_gray> <gray>Open custom items GUI</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise arena snapshot</gold> <dark_gray>»</dark_gray> <gray>Manually take arena snapshot (saves to disk)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise testing on/off</gold> <dark_gray>»</dark_gray> <gray>Test match without players</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise setcenter</gold> <dark_gray>»</dark_gray> <gray>Set spectator/revive center at your location</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise gui</gold> <dark_gray>»</dark_gray> <gray>Leaderboard</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise eliminate <player></gold> <dark_gray>»</dark_gray> <gray>Force eliminate</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise spectator add/remove <player></gold> <dark_gray>»</dark_gray> <gray>Spectator</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise winner <player></gold> <dark_gray>»</dark_gray> <gray>Force winner</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise forcejoin <player></gold> <dark_gray>»</dark_gray> <gray>Force join match/lobby</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise revive <player></gold> <dark_gray>»</dark_gray> <gray>Revive eliminated player</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise reset</gold> <dark_gray>»</dark_gray> <gray>Reset arena</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise resetsystem on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle map snapshot system</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise cleartop</gold> <dark_gray>»</dark_gray> <gray>Clear leaderboard</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise reload</gold> <dark_gray>»</dark_gray> <gray>Reload config</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Settings
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#FF6B35:#FFD700>Settings Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise newjoinmatch on/off</gold> <dark_gray>»</dark_gray> <gray>New players join as alive/spectator</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lavarise apples on/off</gold> <dark_gray>»</dark_gray> <gray>Block fire resistance potions</gray>");
        plugin.getMessageManager().sendRaw(sender, "");

        // Map
        plugin.getMessageManager().sendRaw(sender,
                " <gradient:#00FF88:#00CC66>Map Commands:</gradient>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lr mapcreate [name]</gold> <dark_gray>»</dark_gray> <gray>Create map (use 'world' to replace main)</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lr mapmerge</gold> <dark_gray>»</dark_gray> <gray>Replace main world with active lr_map</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lr mapdelete</gold> <dark_gray>»</dark_gray> <gray>Delete active map</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lr tp map</gold> <dark_gray>»</dark_gray> <gray>Teleport to map world</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gold>/lr tp overworld</gold> <dark_gray>»</dark_gray> <gray>Teleport to normal world</gray>");
        plugin.getMessageManager().sendRaw(sender,
                "  <gray>Upload template to: <yellow>plugins/DG_LavaRise/maps/template/</yellow></gray>");
        plugin.getMessageManager().sendRaw(sender, "");
        plugin.getMessageManager().sendRaw(sender,
                "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
    }
}
