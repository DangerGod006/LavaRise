package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import com.d4nger.lavarise.arena.Arena;
import com.d4nger.lavarise.arena.ArenaManager;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.event.EventState;
import com.d4nger.lavarise.leaderboard.LeaderboardGUI;
import com.d4nger.lavarise.lobby.LobbyManager;
import com.d4nger.lavarise.loot.CustomItemsGUI;
import com.d4nger.lavarise.loot.LootManager;
import com.d4nger.lavarise.message.MessageManager;
import com.d4nger.lavarise.player.PlayerData;
import com.d4nger.lavarise.player.PlayerTracker;
import com.d4nger.lavarise.util.TimeUtil;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.BanEntry;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.profile.PlayerProfile;
import org.jetbrains.annotations.NotNull;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/command/LavaRiseCommand.class */
public class LavaRiseCommand implements CommandExecutor {
    private final DGLavaRise plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public LavaRiseCommand(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        if (args.length >= 2 && "save".equalsIgnoreCase(args[1])) {
            String[] remapped = {"save", args[0]};
            handleSaveProfile(sender, remapped);
            return true;
        }
        String sub = args[0].toLowerCase();
        switch (sub) {
            case "wand":
                handleWand(sender);
                break;
            case "borderselection":
                handleBorderSelection(sender, args);
                break;
            case "info":
                handleInfo(sender);
                break;
            case "start":
                handleStart(sender);
                break;
            case "forcestart":
                handleForceStart(sender);
                break;
            case "stop":
                handleStop(sender);
                break;
            case "pause":
                handlePause(sender);
                break;
            case "unpause":
                handleUnpause(sender);
                break;
            case "glow":
                handleGlow(sender, args);
                break;
            case "lobbyglow":
                handleLobbyGlow(sender, args);
                break;
            case "settime":
                handleSetTime(sender, args);
                break;
            case "setmatchstart":
                handleSetMatchStart(sender, args);
                break;
            case "fastup":
                handleFastUp(sender, args);
                break;
            case "lobby":
                handleLobby(sender, args);
                break;
            case "gui":
                handleGui(sender);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "eliminate":
                handleEliminate(sender, args);
                break;
            case "spectator":
                handleSpectator(sender, args);
                break;
            case "reset":
                handleReset(sender);
                break;
            case "resetsystem":
                handleResetSystem(sender, args);
                break;
            case "winner":
                handleWinner(sender, args);
                break;
            case "forcejoin":
                handleForceJoin(sender, args);
                break;
            case "revive":
                handleRevive(sender, args);
                break;
            case "cleartop":
                handleClearTop(sender);
                break;
            case "ban":
                handleBan(sender, args);
                break;
            case "unbanall":
                handleUnbanAll(sender);
                break;
            case "randomloot":
                handleRandomLoot(sender, args);
                break;
            case "mapcreate":
                handleMapCreate(sender, args);
                break;
            case "mapdelete":
                handleMapDelete(sender);
                break;
            case "mapmerge":
                handleMapMerge(sender);
                break;
            case "tp":
                handleTp(sender, args);
                break;
            case "save":
                handleSaveProfile(sender, args);
                break;
            case "newjoinmatch":
                handleNewJoinMatch(sender, args);
                break;
            case "apples":
                handleApples(sender, args);
                break;
            case "custom":
                handleCustomItems(sender);
                break;
            case "arena":
                handleArena(sender, args);
                break;
            case "testing":
                handleTesting(sender, args);
                break;
            case "setcenter":
                handleSetCenter(sender);
                break;
            default:
                sendHelp(sender);
                break;
        }
        return true;
    }

    private void saveLootConfig() {
        try {
            this.plugin.getLootConfig().save(new File(this.plugin.getDataFolder(), "loot.yml"));
        } catch (IOException e) {
            this.plugin.getLogger().warning("Failed to save loot.yml: " + e.getMessage());
        }
    }

    private void handleBorderSelection(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        BorderSelection bs = this.plugin.getBorderSelection();
        if (args.length < 2) {
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#00FFFF:#0088FF><b>Border Selection:</b></gradient> " + (bs.isEnabled() ? "<green>ON</green>" : "<red>OFF</red>"));
            if (bs.isEnabled()) {
                this.plugin.getMessageManager().sendRaw(sender, "<gray>World Border: <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() + "</yellow> | Min: <yellow>" + bs.getBorderMinX() + "," + bs.getBorderMinZ() + "</yellow> Max: <yellow>" + bs.getBorderMaxX() + "," + bs.getBorderMaxZ() + "</yellow></gray>");
            }
            double liveSize = bs.getLiveWorldBorderSize();
            if (liveSize > 0.0d) {
                this.plugin.getMessageManager().sendRaw(sender, "<gray>Current World Border Size: <yellow>" + ((int) liveSize) + "</yellow> (max allowed: <yellow>1000</yellow>)</gray>");
                return;
            }
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                double liveSize2 = bs.getLiveWorldBorderSize();
                if (liveSize2 < 0.0d) {
                    this.plugin.getMessageManager().sendRaw(sender, "<red>Arena set nahi hai! Pehle arena set karo.</red>");
                    break;
                } else {
                    if (liveSize2 > 1000.0d) {
                        this.plugin.getMessageManager().sendRaw(sender, "<red><b>⚠ World border bahut bada hai!</b></red>");
                        this.plugin.getMessageManager().sendRaw(sender, "<red>Current size: <yellow>" + ((int) liveSize2) + "</yellow> | Max allowed: <yellow>1000</yellow></red>");
                        this.plugin.getMessageManager().sendRaw(sender, "<gray>Pehle world border chhota karo: <yellow>/worldborder set 1000</yellow></gray>");
                    } else {
                        boolean ok = bs.enable();
                        if (!ok) {
                            this.plugin.getMessageManager().sendRaw(sender, "<red>Border enable nahi hua. Arena ya world check karo.</red>");
                        } else {
                            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#00FFFF:#0088FF><b>Border Selection ON!</b></gradient>");
                            this.plugin.getMessageManager().sendRaw(sender, "<gray>World border auto-detected: <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() + "</yellow> | Min: <yellow>" + bs.getBorderMinX() + "," + bs.getBorderMinZ() + "</yellow> Max: <yellow>" + bs.getBorderMaxX() + "," + bs.getBorderMaxZ() + "</yellow></gray>");
                            this.plugin.getMessageManager().sendRaw(sender, "<gray>Lava ab sirf border ke andar rise hogi. Players border se bahar nahi ja sakte.</gray>");
                        }
                    }
                    break;
                }
                break;
            case "off":
                bs.disable();
                this.plugin.getMessageManager().sendRaw(sender, "<gradient:#00FFFF:#0088FF><b>Border Selection OFF.</b></gradient> <gray>Lava poore arena mein rise hogi.</gray>");
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise borderselection on/off</red>");
                break;
        }
    }

    private void handleInfo(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        EventManager em = this.plugin.getEventManager();
        ArenaManager am = this.plugin.getArenaManager();
        BorderSelection bs = this.plugin.getBorderSelection();
        LootManager lm = this.plugin.getLootManager();
        PlayerTracker pt = this.plugin.getPlayerTracker();
        LobbyManager lobby = this.plugin.getLobbyManager();
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF0000:#FF6600:#FFAA00>DG_LavaRise Info</gradient></b>");
        this.plugin.getMessageManager().sendRaw(sender, "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Event:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>State:</gray> <yellow>" + em.getState().name() + "</yellow>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Duration:</gray> <yellow>" + this.plugin.getConfig().getString("event.default-duration", "5m") + "</yellow>");
        if (em.isRunning()) {
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Time Remaining:</gray> <yellow>" + em.getRemainingTimeFormatted() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Speed Multiplier:</gray> <yellow>" + String.format("%.1f", Double.valueOf(em.getMultiplier())) + "x</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Lava Y Level:</gray> <yellow>" + em.getCurrentLavaY() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Players Alive:</gray> <yellow>" + pt.getAliveOnlineCount() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Total Tracked:</gray> <yellow>" + pt.getTotalTrackedCount() + "</yellow>");
        }
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Arena:</gradient>");
        if (am.hasArena()) {
            Arena arena = am.getArena();
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>World:</gray> <yellow>" + arena.getWorldName() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Min:</gray> <yellow>" + arena.getMinX() + ", " + arena.getMinY() + ", " + arena.getMinZ() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Max:</gray> <yellow>" + arena.getMaxX() + ", " + arena.getMaxY() + ", " + arena.getMaxZ() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Size:</gray> <yellow>" + arena.getWidthX() + "x" + arena.getHeight() + "x" + arena.getWidthZ() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Blocks/Layer:</gray> <yellow>" + arena.getBlocksPerLayer() + "</yellow>");
        } else {
            this.plugin.getMessageManager().sendRaw(sender, "  <red>No arena set!</red>");
        }
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#00FFFF:#0088FF>Border:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Status:</gray> " + (bs.isEnabled() ? "<green>ON</green>" : "<red>OFF</red>"));
        double liveSize = bs.getLiveWorldBorderSize();
        if (liveSize > 0.0d) {
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>World Border Size:</gray> <yellow>" + ((int) liveSize) + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Max Allowed:</gray> <yellow>1000</yellow>");
            boolean oversized = liveSize > 1000.0d;
            if (oversized) {
                this.plugin.getMessageManager().sendRaw(sender, "  <red>⚠ World border max size se bada hai! Border selection enable nahi hoga.</red>");
            }
        }
        if (bs.isEnabled()) {
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Active Border:</gray> <yellow>" + bs.getBorderSizeX() + "x" + bs.getBorderSizeZ() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Min X,Z:</gray> <yellow>" + bs.getBorderMinX() + ", " + bs.getBorderMinZ() + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Max X,Z:</gray> <yellow>" + bs.getBorderMaxX() + ", " + bs.getBorderMaxZ() + "</yellow>");
        }
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#55BBFF:#3399FF>Loot:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Enabled:</gray> " + (lm.isEnabled() ? "<green>YES</green>" : "<red>NO</red>"));
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Timer:</gray> <yellow>" + this.plugin.getLootConfig().getString("timer", "2m") + "</yellow>");
        if (lm.isEnabled() && em.isRunning()) {
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Next Drop:</gray> <yellow>" + lm.getNextLootFormatted() + "</yellow>");
        }
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Lobby:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Enabled:</gray> " + (lobby.isEnabled() ? "<green>YES</green>" : "<red>NO</red>"));
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FF6666:#FF3333>Death Mode Mode:</gradient>");
        boolean banOn = this.plugin.getConfig().getBoolean("death.ban-on-death", false);
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Ban on death:</gray> " + (banOn ? "<red>ON (kick)</red>" : "<green>OFF (spectator)</green>"));
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
    }

    private void handleWand(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return;
        }
        Player player = (Player) sender;
        this.plugin.getArenaSelection().giveWand(player);
        this.plugin.getMessageManager().sendPrefixed(player, "wand-given");
    }

    private void handleForceStart(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        boolean hasArena = this.plugin.getArenaManager().hasArena();
        boolean hasMapWorld = this.plugin.getMapManager().hasActiveMap() && this.plugin.getBorderSelection().isEnabled();
        if (!hasArena && !hasMapWorld) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena, or <yellow>/lr mapcreate</yellow> to load map.</red>");
            return;
        }
        EventState state = this.plugin.getEventManager().getState();
        if (state == EventState.RUNNING) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-already-running");
        } else {
            this.plugin.getEventManager().forceStart();
            this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF6600:#FFD700>⚡ ᴄᴏᴜɴᴛᴅᴏᴡɴ ꜱᴋɪᴘᴘᴇᴅ! ⚡</gradient></b> <gray>Starting in 5 seconds...</gray>");
        }
    }

    private void handleStart(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        boolean hasArena = this.plugin.getArenaManager().hasArena();
        boolean hasMapWorld = this.plugin.getMapManager().hasActiveMap() && this.plugin.getBorderSelection().isEnabled();
        if (!hasArena && !hasMapWorld) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena, or <yellow>/lr mapcreate</yellow> to load map.</red>");
            return;
        }
        EventState state = this.plugin.getEventManager().getState();
        if (state == EventState.PAUSED) {
            this.plugin.getEventManager().unpause();
            return;
        }
        if (state == EventState.RUNNING) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-already-running");
        } else if (state == EventState.COUNTDOWN) {
            this.plugin.getMessageManager().sendPrefixed(sender, "countdown-already-running");
        } else {
            this.plugin.getEventManager().start();
        }
    }

    private void handleStop(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        EventState state = this.plugin.getEventManager().getState();
        if (state == EventState.IDLE) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
        } else {
            this.plugin.getEventManager().stop();
        }
    }

    private void handlePause(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (this.plugin.getEventManager().getState() != EventState.RUNNING) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
        } else {
            this.plugin.getEventManager().pause();
        }
    }

    private void handleUnpause(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!this.plugin.getEventManager().isPaused()) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-not-paused");
        } else {
            this.plugin.getEventManager().unpause();
        }
    }

    private void handleGlow(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean glowEnabled = this.plugin.getEventManager().isGlowEnabled();
            String colorMode = this.plugin.getEventManager().getGlowColorMode();
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FF6B35:#FFD700>Glow Effects Status:</gradient>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Global Glow:</gray> " + (glowEnabled ? "<green>ON</green>" : "<red>OFF</red>"));
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Color Mode:</gray> <yellow>" + colorMode + "</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Switch Timer:</gray> <yellow>" + this.plugin.getEventManager().getGlowSwitchSeconds() + "s</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow on/off</gold> <dark_gray>»</dark_gray> <gray>Enable/disable all glow effects</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow color <color></gold> <dark_gray>»</dark_gray> <gray>Set glow color</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow timer <ticks></gold> <dark_gray>»</dark_gray> <gray>Set color switch speed (1-200 ticks)</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Colors: rainbow, red, orange, yellow, green, cyan, blue, purple, white, black</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            return;
        }
        String subArg = args[1].toLowerCase();
        switch (subArg) {
            case "on":
                this.plugin.getEventManager().setGlowEnabled(true);
                this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#00FF88:#00CC66>Glow Effects ENABLED!</gradient></b> <gray>All glow effects are now active.</gray>");
                break;
            case "off":
                this.plugin.getEventManager().setGlowEnabled(false);
                this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF4444:#FF0000>Glow Effects DISABLED!</gradient></b> <gray>All glow effects are now inactive.</gray>");
                break;
            case "color":
                if (args.length < 3) {
                    this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise glow color <color></red>");
                    this.plugin.getMessageManager().sendRaw(sender, "<gray>Available colors: rainbow, red, orange, yellow, green, cyan, blue, purple, white, black</gray>");
                    break;
                } else {
                    String color = args[2].toLowerCase();
                    this.plugin.getEventManager().setGlowColor(color);
                    if ("rainbow".equals(color)) {
                        this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF0000:#FF8800:#FFFF00:#00FF00:#00FFFF:#0088FF:#8800FF>Glow color set to RAINBOW!</gradient></b>");
                    } else {
                        this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#00FF88:#00CC66>Glow color set to " + color.toUpperCase() + "!</gradient></b>");
                    }
                    break;
                }
                break;
            case "timer":
                if (args.length < 3) {
                    double current = this.plugin.getEventManager().getGlowSwitchSeconds();
                    this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FF6B35:#FFD700><b>Glow Switch Timer:</b></gradient> <yellow>" + current + "s</yellow>");
                    this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lavarise glow timer <seconds></yellow> (e.g. 0.5, 0.75, 1, 1.5, 2)</gray>");
                    break;
                } else {
                    try {
                        double seconds = Double.parseDouble(args[2]);
                        if (seconds < 0.05d || seconds > 10.0d) {
                            this.plugin.getMessageManager().sendRaw(sender, "<red>Timer must be between 0.05 and 10 seconds!</red>");
                        } else {
                            this.plugin.getEventManager().setGlowSwitchSeconds(seconds);
                            this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF6B35:#FFD700>Glow switch timer set to " + seconds + "s</gradient></b> <gray>Applied instantly.</gray>");
                        }
                    } catch (NumberFormatException e) {
                        this.plugin.getMessageManager().sendRaw(sender, "<red>Invalid value! Use seconds (e.g. 0.5, 0.75, 1, 1.5, 2)</red>");
                        return;
                    }
                    break;
                }
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise glow on/off/color <color>/timer <ticks></red>");
                break;
        }
    }

    private void handleLobbyGlow(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean lobbyGlowEnabled = this.plugin.getEventManager().isLobbyGlowEnabled();
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Lobby Glow Status:</gradient>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Lobby Glow:</gray> " + (lobbyGlowEnabled ? "<green>ON</green>" : "<red>OFF</red>"));
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Note:</gray> <yellow>Only works in lobby state (not countdown)</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobbyglow on/off</gold> <dark_gray>»</dark_gray> <gray>Enable/disable lobby glow effects</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            return;
        }
        String subArg = args[1].toLowerCase();
        switch (subArg) {
            case "on":
                this.plugin.getEventManager().setLobbyGlowEnabled(true);
                this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#00FF88:#00CC66>Lobby Glow ENABLED!</gradient></b> <gray>Glow effects will show in lobby state.</gray>");
                break;
            case "off":
                this.plugin.getEventManager().setLobbyGlowEnabled(false);
                this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF4444:#FF0000>Lobby Glow DISABLED!</gradient></b> <gray>No glow effects in lobby state.</gray>");
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise lobbyglow on/off</red>");
                break;
        }
    }

    private void handleSetMatchStart(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            int current = this.plugin.getConfig().getInt("event.countdown-seconds", 30);
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FFD700:#FFA500><b>Match Start Time:</b></gradient> <yellow>" + current + "s</yellow>");
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lavarise setmatchstart <time></yellow> (e.g. 30s, 1m, 2m)</gray>");
            return;
        }
        long ticks = TimeUtil.parseToTicks(args[1]);
        if (ticks <= 0) {
            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
            return;
        }
        this.plugin.getEventManager().setMatchStartTime(args[1]);
        int seconds = (int) (ticks / 20);
        this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FFD700:#FFA500><b>Match start countdown set to</b></gradient> <yellow>" + seconds + "s</yellow> <gray>(" + args[1] + ")</gray>");
    }

    private void handleSetTime(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
            return;
        }
        long ticks = TimeUtil.parseToTicks(args[1]);
        if (ticks <= 0) {
            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-time");
        } else {
            this.plugin.getEventManager().setDuration(args[1]);
            this.plugin.getMessageManager().sendRaw(sender, "<green>Duration set to <yellow>" + args[1] + "</yellow></green>");
        }
    }

    private void handleFastUp(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
            return;
        }
        String multStr = args[1].toLowerCase().replace("x", "");
        try {
            double mult = Double.parseDouble(multStr);
            if (mult < 1.0d || mult > 10.0d) {
                this.plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
                return;
            }
            if (!this.plugin.getEventManager().isRunning()) {
                this.plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
                return;
            }
            if (args.length >= 3) {
                long timerTicks = TimeUtil.parseToTicks(args[2]);
                if (timerTicks <= 0) {
                    this.plugin.getMessageManager().sendRaw(sender, "<red>Invalid timer! Use: 30s, 1m, 2m etc.</red>");
                    return;
                } else {
                    this.plugin.getEventManager().setMultiplierTimed(mult, timerTicks);
                    this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FF4400:#FF0000><b>FastUp " + String.format("%.1f", Double.valueOf(mult)) + "x</b></gradient> <gray>for <yellow>" + args[2] + "</yellow> then back to 1x.</gray>");
                    return;
                }
            }
            this.plugin.getEventManager().setMultiplier(mult);
        } catch (NumberFormatException e) {
            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-multiplier");
        }
    }

    private void handleLobby(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            sendHelp(sender);
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getLobbyManager().setEnabled(true);
                this.plugin.getMessageManager().sendPrefixed(sender, "lobby-on");
                break;
            case "off":
                this.plugin.getLobbyManager().setEnabled(false);
                this.plugin.getLobbyManager().releaseAllPositions();
                this.plugin.getMessageManager().sendPrefixed(sender, "lobby-off");
                break;
            case "pos":
                if (!(sender instanceof Player)) {
                    sender.sendMessage("Only players can set positions.");
                    break;
                } else {
                    CommandSender commandSender = (Player) sender;
                    if (args.length < 3) {
                        this.plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                    } else {
                        try {
                            int posNum = Integer.parseInt(args[2]);
                            this.plugin.getLobbyManager().setPosition(posNum, commandSender.getLocation());
                            this.plugin.getMessageManager().sendRaw(commandSender, "<green>Lobby position <yellow>#" + posNum + "</yellow> set at your location! <gray>(Green glass placed)</gray></green>");
                        } catch (NumberFormatException e) {
                            this.plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                            return;
                        }
                    }
                    break;
                }
                break;
            case "remove":
                int posNum2 = -1;
                if (args.length >= 4 && "pos".equalsIgnoreCase(args[2])) {
                    try {
                        posNum2 = Integer.parseInt(args[3]);
                        break;
                    } catch (NumberFormatException e2) {
                    }
                } else if (args.length >= 3) {
                    try {
                        posNum2 = Integer.parseInt(args[2]);
                        break;
                    } catch (NumberFormatException e3) {
                    }
                }
                if (posNum2 < 0) {
                    this.plugin.getMessageManager().sendPrefixed(sender, "invalid-position");
                    break;
                } else {
                    this.plugin.getLobbyManager().removePosition(posNum2);
                    this.plugin.getMessageManager().sendRaw(sender, "<green>Lobby position <yellow>#" + posNum2 + "</yellow> removed!</green>");
                    break;
                }
                break;
            case "forcejoin":
                if (args.length < 3) {
                    this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    break;
                } else {
                    CommandSender player = Bukkit.getPlayer(args[2]);
                    if (player == null) {
                        this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    } else {
                        int posNum3 = -1;
                        if (args.length >= 4) {
                            try {
                                posNum3 = Integer.parseInt(args[3]);
                                break;
                            } catch (NumberFormatException e4) {
                            }
                        }
                        this.plugin.getLobbyManager().forceJoin(player, posNum3);
                        this.plugin.getMessageManager().sendRaw(sender, "<green>" + player.getName() + " force joined lobby!</green>");
                        this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("prefix-green") + "<green>You have been placed in the lobby!</green>");
                    }
                    break;
                }
                break;
            case "forceleave":
                if (args.length < 3) {
                    this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    break;
                } else {
                    CommandSender player2 = Bukkit.getPlayer(args[2]);
                    if (player2 == null) {
                        this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
                    } else {
                        this.plugin.getLobbyManager().forceLeave(player2);
                        this.plugin.getMessageManager().sendRaw(sender, "<green>" + player2.getName() + " removed from lobby!</green>");
                        this.plugin.getMessageManager().sendRaw(player2, this.plugin.getMessageManager().getRaw("prefix") + "<red>You have been removed from the lobby.</red>");
                    }
                    break;
                }
                break;
            case "addall":
                if (!this.plugin.getLobbyManager().isEnabled()) {
                    this.plugin.getMessageManager().sendRaw(sender, "<red>Lobby is not enabled! Use /lavarise lobby on first.</red>");
                    break;
                } else {
                    int added = this.plugin.getLobbyManager().addAllPlayers();
                    this.plugin.getMessageManager().sendRaw(sender, "<green>Added <yellow>" + added + "</yellow> players to lobby with random positions!</green>");
                    break;
                }
                break;
            default:
                sendHelp(sender);
                break;
        }
    }

    private void handleRandomLoot(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, " <gradient:#55BBFF:#3399FF>Random Loot Commands:</gradient>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot on</gold> <dark_gray>»</dark_gray> <gray>Enable loot system</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot off</gold> <dark_gray>»</dark_gray> <gray>Disable loot system</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot timer <time></gold> <dark_gray>»</dark_gray> <gray>Set loot interval</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gray>Examples: 1m, 2m, 5m, 32m, 1h</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            boolean lootEnabled = this.plugin.getLootManager().isEnabled();
            String currentTimer = this.plugin.getLootConfig().getString("timer", "2m");
            this.plugin.getMessageManager().sendRaw(sender, " <gray>Status:</gray> " + (lootEnabled ? "<green>ENABLED</green>" : "<red>DISABLED</red>"));
            this.plugin.getMessageManager().sendRaw(sender, " <gray>Timer:</gray> <yellow>" + currentTimer + "</yellow>");
            if (lootEnabled && this.plugin.getEventManager().isRunning()) {
                this.plugin.getMessageManager().sendRaw(sender, " <gray>Next drop:</gray> <gradient:#55BBFF:#3399FF>" + this.plugin.getLootManager().getNextLootFormatted() + "</gradient>");
            }
            this.plugin.getMessageManager().sendRaw(sender, "");
            return;
        }
        String subArg = args[1].toLowerCase();
        switch (subArg) {
            case "on":
                this.plugin.getLootManager().setEnabled(true);
                this.plugin.getLootConfig().set("enabled", true);
                saveLootConfig();
                this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<green>Random Loot system <b>ENABLED</b>!</green>");
                if (this.plugin.getEventManager().isRunning() && !this.plugin.getEventManager().isPaused()) {
                    this.plugin.getLootManager().start();
                    this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<gray>Loot timer started (event is running).</gray>");
                    break;
                }
                break;
            case "off":
                this.plugin.getLootManager().setEnabled(false);
                this.plugin.getLootManager().stop();
                this.plugin.getLootConfig().set("enabled", false);
                saveLootConfig();
                this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix") + "<red>Random Loot system <b>DISABLED</b>!</red>");
                break;
            case "timer":
                if (args.length < 3) {
                    this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise randomloot timer <time></red>");
                    this.plugin.getMessageManager().sendRaw(sender, "<gray>Examples: 1m, 2m, 5m, 10m, 32m, 1h</gray>");
                    break;
                } else {
                    String timeInput = args[2];
                    long ticks = TimeUtil.parseToTicks(timeInput);
                    if (ticks <= 0) {
                        this.plugin.getMessageManager().sendRaw(sender, "<red>Invalid time format! Use: 1m, 2m, 5m, 10m, 32m, 1h</red>");
                        break;
                    } else {
                        this.plugin.getLootManager().setTimer(timeInput);
                        this.plugin.getLootConfig().set("timer", timeInput);
                        saveLootConfig();
                        this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<green>Loot timer set to <yellow>" + timeInput + "</yellow>! Changes applied instantly.</green>");
                        if (this.plugin.getLootManager().isEnabled() && this.plugin.getEventManager().isRunning()) {
                            this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<gray>Next loot drop in: <gradient:#55BBFF:#3399FF>" + this.plugin.getLootManager().getNextLootFormatted() + "</gradient></gray>");
                            break;
                        }
                    }
                }
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Unknown sub-command. Use: on, off, timer</red>");
                this.plugin.getMessageManager().sendRaw(sender, "<gray>/lavarise randomloot on/off/timer <time></gray>");
                break;
        }
    }

    private void handleBan(CommandSender sender, String[] args) {
        String str;
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean banOn = this.plugin.getConfig().getBoolean("death.ban-on-death", false);
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FF6666:#FF3333>Ban System Status:</gradient>");
            MessageManager messageManager = this.plugin.getMessageManager();
            if (banOn) {
                str = "<red>BAN (kick on death)</red>";
            } else {
                str = "<green>SPECTATOR (spectate on death)</green>";
            }
            messageManager.sendRaw(sender, " <gray>Death mode:</gray> " + str);
            this.plugin.getMessageManager().sendRaw(sender, "");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban on</gold> <dark_gray>»</dark_gray> <gray>Kick players on death</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban off</gold> <dark_gray>»</dark_gray> <gray>Spectator on death (default)</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban spectators</gold> <dark_gray>»</dark_gray> <gray>Ban all spectators now</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise unbanall</gold> <dark_gray>»</dark_gray> <gray>Unban all banned players</gray>");
            this.plugin.getMessageManager().sendRaw(sender, "");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getConfig().set("death.ban-on-death", true);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>Death ban mode ENABLED!</gradient> <gray>Players will be kicked on death.</gray>");
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>Death Ban Mode ACTIVATED!</gradient> <gray>Eliminated = kicked!</gray>");
                break;
            case "off":
                this.plugin.getConfig().set("death.ban-on-death", false);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<gradient:#55FF55:#00CC00>Death ban mode DISABLED!</gradient> <gray>Spectator on death.</gray>");
                break;
            case "spectators":
                handleBanSpectators(sender);
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise ban on/off/spectators</red>");
                break;
        }
    }

    private void handleBanSpectators(CommandSender sender) {
        Set<UUID> spectators = this.plugin.getPlayerTracker().getSpectators();
        if (spectators.isEmpty()) {
            this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix") + "<yellow>No spectators to remove.</yellow>");
            return;
        }
        int banned = 0;
        String banMessageRaw = this.plugin.getConfig().getString("death.ban-kick-message", "<b><gradient:#FF0000:#CC0000>Eliminated from Tournament!</gradient></b>");
        Component kickMsg = this.miniMessage.deserialize(banMessageRaw);
        String reason = ChatColor.stripColor(PlainTextComponentSerializer.plainText().serialize(kickMsg));
        BanList<PlayerProfile> banList = Bukkit.getBanList(BanList.Type.PROFILE);
        HashSet<UUID> spectatorsCopy = new HashSet<>(spectators);
        for (UUID uuid : spectatorsCopy) {
            Player spectator = Bukkit.getPlayer(uuid);
            if (spectator != null && spectator.isOnline()) {
                if (spectator.isOp()) {
                    spectator.setGameMode(GameMode.SPECTATOR);
                } else {
                    banList.addBan(spectator.getPlayerProfile(), reason, (Duration) null, "DG_LavaRise");
                    spectator.kick(kickMsg);
                    this.plugin.getPlayerTracker().removeSpectator(uuid);
                    banned++;
                }
            }
        }
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("prefix") + "<gradient:#FF4444:#FF0000>" + banned + " spectator(s) have been banned!</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix") + "<green>Banned " + banned + " spectator(s).</green>");
    }

    private void handleUnbanAll(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        BanList<PlayerProfile> banList = Bukkit.getBanList(BanList.Type.PROFILE);
        Set<BanEntry<PlayerProfile>> entries = new HashSet<>(banList.getEntries());
        int count = 0;
        for (BanEntry<PlayerProfile> entry : entries) {
            if (entry != null && entry.getTarget() != null) {
                banList.pardon(entry.getTarget());
                count++;
            }
        }
        this.plugin.getMessageManager().sendRaw(sender, this.plugin.getMessageManager().getRaw("prefix-green") + "<green>Unbanned <yellow>" + count + "</yellow> player(s).</green>");
    }

    private void handleGui(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can open the GUI.");
        } else {
            Player player = (Player) sender;
            new LeaderboardGUI(this.plugin).open(player);
        }
    }

    private void handleReload(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        this.plugin.reloadAllConfigs();
        this.plugin.getMessageManager().sendPrefixed(sender, "config-reloaded");
    }

    private void handleEliminate(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        this.plugin.getPlayerTracker().eliminatePlayer(target.getUniqueId());
        boolean banOn = this.plugin.getConfig().getBoolean("death.ban-on-death", false);
        if (banOn) {
            String kickMsgRaw = this.plugin.getConfig().getString("death.ban-kick-message", "<b><gradient:#FF0000:#CC0000>Eliminated!</gradient></b>");
            target.kick(this.miniMessage.deserialize(kickMsgRaw));
        } else {
            target.setGameMode(GameMode.SPECTATOR);
            this.plugin.getPlayerTracker().addSpectator(target.getUniqueId());
        }
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("player-eliminated").replace("{player}", target.getName()));
        this.plugin.getEventManager().checkWinner();
    }

    private void handleSpectator(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 3) {
            sendHelp(sender);
            return;
        }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "add":
                this.plugin.getPlayerTracker().addSpectator(target.getUniqueId());
                target.setGameMode(GameMode.SPECTATOR);
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("spectator-added").replace("{player}", target.getName()));
                break;
            case "remove":
                this.plugin.getPlayerTracker().removeSpectator(target.getUniqueId());
                target.setGameMode(GameMode.SURVIVAL);
                this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("spectator-removed").replace("{player}", target.getName()));
                break;
            default:
                sendHelp(sender);
                break;
        }
    }

    private void handleResetSystem(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean on = this.plugin.getConfig().getBoolean("performance.snapshot-enabled", true);
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FFD700:#FFA500><b>Reset System:</b></gradient> " + (on ? "<green>ON</green> <gray>(map snapshot on match start)</gray>" : "<red>OFF</red> <gray>(only lava cleared on reset)</gray>"));
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lavarise resetsystem on/off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getConfig().set("performance.snapshot-enabled", true);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<green><b>Reset System ON</b></green> <gray>- Map snapshot will be taken on match start.</gray>");
                break;
            case "off":
                this.plugin.getConfig().set("performance.snapshot-enabled", false);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<red><b>Reset System OFF</b></red> <gray>- Only lava will be cleared on reset.</gray>");
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lavarise resetsystem on/off</red>");
                break;
        }
    }

    private void handleReset(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!this.plugin.getMapSnapshot().hasSnapshot()) {
            this.plugin.getArenaManager().resetArena();
            this.plugin.getMessageManager().sendPrefixed(sender, "arena-reset");
        } else {
            this.plugin.getMapSnapshot().restore(() -> {
                this.plugin.getMessageManager().sendPrefixed(sender, "arena-reset");
            });
        }
    }

    private void handleWinner(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
        } else if (!this.plugin.getEventManager().isRunning()) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
        } else {
            this.plugin.getEventManager().forceWinner(target);
        }
    }

    private void handleRevive(CommandSender sender, String[] args) {
        Location reviveLoc;
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        if (!this.plugin.getEventManager().isRunning()) {
            this.plugin.getMessageManager().sendPrefixed(sender, "event-not-running");
            return;
        }
        PlayerTracker tracker = this.plugin.getPlayerTracker();
        tracker.removeSpectator(target.getUniqueId());
        PlayerData data = tracker.getData(target.getUniqueId());
        if (data != null) {
            data.setAlive(true);
        } else {
            tracker.addPlayer(target);
        }
        target.setGameMode(GameMode.SURVIVAL);
        Arena arena = this.plugin.getArenaManager().getArena();
        int lavaY = this.plugin.getEventManager().getCurrentLavaY();
        int defaultX = this.plugin.getConfig().getInt("revive.default-x", 65);
        int defaultY = this.plugin.getConfig().getInt("revive.default-y", 73);
        int defaultZ = this.plugin.getConfig().getInt("revive.default-z", 97);
        World reviveWorld = arena != null ? arena.getWorld() : null;
        if (reviveWorld == null && this.plugin.getBorderSelection().isEnabled()) {
            reviveWorld = Bukkit.getWorld(this.plugin.getBorderSelection().getBorderWorld());
        }
        if (reviveWorld != null) {
            if (lavaY < defaultY) {
                reviveLoc = new Location(reviveWorld, ((double) defaultX) + 0.5d, defaultY, ((double) defaultZ) + 0.5d);
            } else {
                BorderSelection bs = this.plugin.getBorderSelection();
                int minX = (!bs.isEnabled() || arena == null) ? arena != null ? arena.getMinX() : defaultX : bs.clampMinX(arena.getMinX());
                int maxX = (!bs.isEnabled() || arena == null) ? arena != null ? arena.getMaxX() : defaultX : bs.clampMaxX(arena.getMaxX());
                int minZ = (!bs.isEnabled() || arena == null) ? arena != null ? arena.getMinZ() : defaultZ : bs.clampMinZ(arena.getMinZ());
                int maxZ = (!bs.isEnabled() || arena == null) ? arena != null ? arena.getMaxZ() : defaultZ : bs.clampMaxZ(arena.getMaxZ());
                Random rng = new Random();
                int rx = minX + rng.nextInt(Math.max(1, maxX - minX));
                int rz = minZ + rng.nextInt(Math.max(1, maxZ - minZ));
                int safeY = Math.min(lavaY + 10, arena != null ? arena.getMaxY() : lavaY + 10);
                reviveWorld.getBlockAt(rx, safeY - 1, rz).setType(Material.GREEN_CONCRETE, false);
                reviveLoc = new Location(reviveWorld, ((double) rx) + 0.5d, safeY, ((double) rz) + 0.5d);
            }
            target.teleport(reviveLoc);
        }
        if (this.plugin.getLootManager() != null) {
            this.plugin.getLootManager().giveReviveLoot(target);
        }
        this.plugin.getMessageManager().broadcastRaw("<gradient:#00FF88:#00CC66><b>" + target.getName() + "</b></gradient> <gray>has been <green>REVIVED</green> and is back in the match!</gray>");
        this.plugin.getMessageManager().sendRaw(target, this.plugin.getMessageManager().getRaw("prefix-green") + "<green><b>You have been revived!</b> Survive the lava!</green>");
    }

    private void handleForceJoin(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        CommandSender player = Bukkit.getPlayer(args[1]);
        if (player == null) {
            this.plugin.getMessageManager().sendPrefixed(sender, "player-not-found");
            return;
        }
        EventManager em = this.plugin.getEventManager();
        if (em.isRunning()) {
            PlayerTracker tracker = this.plugin.getPlayerTracker();
            tracker.removeSpectator(player.getUniqueId());
            PlayerData data = tracker.getData(player.getUniqueId());
            if (data != null) {
                data.setAlive(true);
            } else {
                tracker.addPlayer(player);
            }
            player.setGameMode(GameMode.SURVIVAL);
            Location safe = this.plugin.getCenterManager().getSafeCenter();
            if (safe != null) {
                player.teleport(safe);
            }
            this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("force-join").replace("{player}", player.getName()));
            this.plugin.getMessageManager().sendRaw(player, this.plugin.getMessageManager().getRaw("prefix-green") + "<green>You have been added to the match!</green>");
            return;
        }
        this.plugin.getPlayerTracker().addPlayer(player);
        if (this.plugin.getLobbyManager().isEnabled()) {
            this.plugin.getLobbyManager().joinLobby(player);
        }
        this.plugin.getMessageManager().broadcastRaw(this.plugin.getMessageManager().getRaw("force-join").replace("{player}", player.getName()));
    }

    private void handleClearTop(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        this.plugin.getLeaderboardManager().clearTop();
        this.plugin.getMessageManager().sendPrefixed(sender, "top-cleared");
    }

    private void handleApples(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean current = this.plugin.getConfig().getBoolean("lava.block-fire-resistance", true);
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FF6600:#FF3300><b>Fire Resistance Block:</b></gradient> " + (current ? "<red>ON</red> <gray>(enchanted apples banned, fire res removed)</gray>" : "<green>OFF</green> <gray>(players can use fire resistance)</gray>"));
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr apples on/off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getConfig().set("lava.block-fire-resistance", true);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<red><b>Fire Resistance Block ON</b></red> <gray>— enchanted apples banned, fire res removed on lava damage.</gray>");
                break;
            case "off":
                this.plugin.getConfig().set("lava.block-fire-resistance", false);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<green><b>Fire Resistance Block OFF</b></green> <gray>— players can use fire resistance normally.</gray>");
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr apples on/off</red>");
                break;
        }
    }

    private void handleNewJoinMatch(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (args.length < 2) {
            boolean current = this.plugin.getConfig().getBoolean("event.new-join-match", true);
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FFD700:#FFA500><b>New Join Match:</b></gradient> " + (current ? "<green>ON</green> <gray>(new players join as alive)</gray>" : "<red>OFF</red> <gray>(new players become spectators)</gray>"));
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr newjoinmatch on/off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getConfig().set("event.new-join-match", true);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<green>New Join Match <b>ON</b></green> <gray>— new players will join as alive participants.</gray>");
                break;
            case "off":
                this.plugin.getConfig().set("event.new-join-match", false);
                this.plugin.saveConfig();
                this.plugin.getMessageManager().sendRaw(sender, "<red>New Join Match <b>OFF</b></red> <gray>— new players will become spectators.</gray>");
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr newjoinmatch on/off</red>");
                break;
        }
    }

    private void handleTesting(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use testing mode.");
            return;
        }
        Player player = (Player) sender;
        if (args.length < 2) {
            boolean active = this.plugin.getTestingManager().isActive();
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FF6600:#FFAA00><b>⚙ Testing Mode:</b></gradient> " + (active ? "<green>ON</green>" : "<red>OFF</red>"));
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr testing on</yellow> / <yellow>/lr testing off</yellow></gray>");
            return;
        }
        switch (args[1].toLowerCase()) {
            case "on":
                this.plugin.getTestingManager().enable(player);
                break;
            case "off":
                this.plugin.getTestingManager().disable(player);
                break;
            default:
                this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr testing on/off</red>");
                break;
        }
    }

    private void handleSetCenter(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can set center.");
            return;
        }
        Player player = (Player) sender;
        this.plugin.getCenterManager().setCenter(player.getLocation());
        this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FFD700:#FFA500><b>✔ Center location set!</b></gradient> <gray>X:" + player.getLocation().getBlockX() + " Y:" + player.getLocation().getBlockY() + " Z:" + player.getLocation().getBlockZ() + "</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "<gray>Used for: spectator TP, revive spawn, stuck detection center.</gray>");
    }

    private void handleArena(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length < 2 || !"snapshot".equalsIgnoreCase(args[1])) {
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Usage: <yellow>/lr arena snapshot</yellow> — manually take arena snapshot</gray>");
            boolean has = this.plugin.getMapSnapshot().hasSnapshot();
            this.plugin.getMessageManager().sendRaw(sender, "<gray>Current snapshot: " + (has ? "<green>EXISTS</green>" : "<red>NONE</red>") + "</gray>");
        } else if (!this.plugin.getArenaManager().hasArena()) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>No arena set! Use <yellow>/lr wand</yellow> to select arena first.</red>");
        } else {
            this.plugin.getMessageManager().sendRaw(sender, "<gradient:#FF6600:#FFAA00><b>⚩ Taking arena snapshot...</b></gradient> <gray>This may take a moment.</gray>");
            this.plugin.getMapSnapshot().capture(() -> {
                this.plugin.getMessageManager().sendRaw(sender, "<green><b>✓ Arena snapshot complete!</b></green> <gray>Saved to disk. Safe to restart.</gray>");
            });
        }
    }

    private void handleCustomItems(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can open the custom items GUI.");
            return;
        }
        Player player = (Player) sender;
        if (checkAdmin(sender)) {
            return;
        }
        new CustomItemsGUI(this.plugin).open(player);
    }

    private void handleMapCreate(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        String target = args.length >= 2 ? args[1] : null;
        this.plugin.getMapManager().createMap(sender, target);
    }

    private void handleMapDelete(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        this.plugin.getMapManager().deleteMap(sender);
    }

    private void handleMapMerge(CommandSender sender) {
        if (checkAdmin(sender)) {
            return;
        }
        this.plugin.getMapManager().mergeMap(sender);
    }

    private void handleTp(CommandSender sender, String[] args) {
        if (checkAdmin(sender)) {
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can teleport.");
            return;
        }
        Player player = (Player) sender;
        if (args.length < 2) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr tp [map|overworld]</red>");
            return;
        }
        String destination = args[1].toLowerCase();
        if ("map".equalsIgnoreCase(destination)) {
            this.plugin.getMapManager().tpToMap(player);
        } else if ("overworld".equalsIgnoreCase(destination)) {
            this.plugin.getMapManager().tpToOverworld(player);
        } else {
            this.plugin.getMessageManager().sendRaw(sender, "<red>Usage: /lr tp [map|overworld]</red>");
        }
    }

    private void handleSaveProfile(CommandSender sender, String[] args) {
        String profileName;
        if (checkAdmin(sender)) {
            return;
        }
        if (args.length >= 2) {
            profileName = args[1];
        } else {
            profileName = this.plugin.getSetupProfileManager().detectCurrentWorldName();
        }
        try {
            this.plugin.getArenaManager().saveArena();
            this.plugin.getLobbyManager().savePositions();
            this.plugin.saveConfig();
            String worldName = this.plugin.getSetupProfileManager().detectCurrentWorldName();
            this.plugin.getSetupProfileManager().saveProfile(profileName, worldName);
            this.plugin.getMessageManager().sendRaw(sender, "{prefix-green}<green><b>Setup saved!</b></green> <gray>Profile:</gray> <yellow>" + profileName + "</yellow> <dark_gray>•</dark_gray> <gray>World:</gray> <yellow>" + worldName + "</yellow>");
        } catch (Exception e) {
            this.plugin.getMessageManager().sendRaw(sender, "{prefix-red}<red>Failed to save setup profile:</red> <gray>" + e.getMessage() + "</gray>");
        }
    }

    private boolean checkAdmin(CommandSender sender) {
        if (!sender.hasPermission("lavarise.admin")) {
            this.plugin.getMessageManager().sendPrefixed(sender, "no-permission");
            return true;
        }
        return false;
    }

    private void sendHelp(CommandSender sender) {
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, "<b><gradient:#FF0000:#FF6600:#FFAA00>DG_LavaRise v1.0.0</gradient></b> <gray>by D4NGER</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Event Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise wand</gold> <dark_gray>»</dark_gray> <gray>Get arena wand</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise borderselection on/off</gold> <dark_gray>»</dark_gray> <gray>World border auto-detect & enforce</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise info</gold> <dark_gray>»</dark_gray> <gray>Show all plugin info</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise start</gold> <dark_gray>»</dark_gray> <gray>Start (30s countdown)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise forcestart</gold> <dark_gray>»</dark_gray> <gray>Force start (5s countdown)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise stop</gold> <dark_gray>»</dark_gray> <gray>Stop event</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise pause</gold> <dark_gray>»</dark_gray> <gray>Pause event</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise unpause</gold> <dark_gray>»</dark_gray> <gray>Resume event</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle all glow effects</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobbyglow on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle lobby glow effects</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow color <color></gold> <dark_gray>»</dark_gray> <gray>Set glow color (rainbow/red/blue/etc)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise glow timer <seconds></gold> <dark_gray>»</dark_gray> <gray>Set glow switch speed (e.g. 0.5, 0.75, 1, 2)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise settime <time></gold> <dark_gray>»</dark_gray> <gray>Set duration</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise setmatchstart <time></gold> <dark_gray>»</dark_gray> <gray>Set countdown time</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise fastup <1x-10x></gold> <dark_gray>»</dark_gray> <gray>Speed up</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Lobby Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle lobby</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby pos <n></gold> <dark_gray>»</dark_gray> <gray>Set position at your location</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby remove <n></gold> <dark_gray>»</dark_gray> <gray>Remove position</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby forcejoin <player> [pos]</gold> <dark_gray>»</dark_gray> <gray>Force join lobby</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby forceleave <player></gold> <dark_gray>»</dark_gray> <gray>Remove from lobby</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise lobby addall</gold> <dark_gray>»</dark_gray> <gray>Add all players randomly</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#55BBFF:#3399FF>Loot Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot on</gold> <dark_gray>»</dark_gray> <gray>Enable loot</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot off</gold> <dark_gray>»</dark_gray> <gray>Disable loot</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise randomloot timer <time></gold> <dark_gray>»</dark_gray> <gray>Set loot timer</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FF6666:#FF3333>Ban Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban on</gold> <dark_gray>»</dark_gray> <gray>Ban on death</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban off</gold> <dark_gray>»</dark_gray> <gray>Spectator on death</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise ban spectators</gold> <dark_gray>»</dark_gray> <gray>Ban all spectators</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise unbanall</gold> <dark_gray>»</dark_gray> <gray>Unban all banned players</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FFD700:#FFA500>Admin Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise custom</gold> <dark_gray>»</dark_gray> <gray>Open custom items GUI</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise arena snapshot</gold> <dark_gray>»</dark_gray> <gray>Manually take arena snapshot (saves to disk)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise testing on/off</gold> <dark_gray>»</dark_gray> <gray>Test match without players</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise setcenter</gold> <dark_gray>»</dark_gray> <gray>Set spectator/revive center at your location</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise gui</gold> <dark_gray>»</dark_gray> <gray>Leaderboard</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise eliminate <player></gold> <dark_gray>»</dark_gray> <gray>Force eliminate</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise spectator add/remove <player></gold> <dark_gray>»</dark_gray> <gray>Spectator</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise winner <player></gold> <dark_gray>»</dark_gray> <gray>Force winner</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise forcejoin <player></gold> <dark_gray>»</dark_gray> <gray>Force join match/lobby</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise revive <player></gold> <dark_gray>»</dark_gray> <gray>Revive eliminated player</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise reset</gold> <dark_gray>»</dark_gray> <gray>Reset arena</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise resetsystem on/off</gold> <dark_gray>»</dark_gray> <gray>Toggle map snapshot system</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise cleartop</gold> <dark_gray>»</dark_gray> <gray>Clear leaderboard</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise reload</gold> <dark_gray>»</dark_gray> <gray>Reload config</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#FF6B35:#FFD700>Settings Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise newjoinmatch on/off</gold> <dark_gray>»</dark_gray> <gray>New players join as alive/spectator</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lavarise apples on/off</gold> <dark_gray>»</dark_gray> <gray>Block fire resistance potions</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, " <gradient:#00FF88:#00CC66>Map Commands:</gradient>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lr mapcreate [name]</gold> <dark_gray>»</dark_gray> <gray>Create map (use 'world' to replace main)</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lr mapmerge</gold> <dark_gray>»</dark_gray> <gray>Replace main world with active lr_map</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lr mapdelete</gold> <dark_gray>»</dark_gray> <gray>Delete active map</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lr tp map</gold> <dark_gray>»</dark_gray> <gray>Teleport to map world</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gold>/lr tp overworld</gold> <dark_gray>»</dark_gray> <gray>Teleport to normal world</gray>");
        this.plugin.getMessageManager().sendRaw(sender, "  <gray>Upload template to: <yellow>plugins/DG_LavaRise/maps/template/</yellow></gray>");
        this.plugin.getMessageManager().sendRaw(sender, "");
        this.plugin.getMessageManager().sendRaw(sender, "<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
    }
}
