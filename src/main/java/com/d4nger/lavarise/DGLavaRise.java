package com.d4nger.lavarise;

import com.d4nger.lavarise.arena.ArenaManager;
import com.d4nger.lavarise.arena.ArenaSelection;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.arena.CenterManager;
import com.d4nger.lavarise.arena.MapManager;
import com.d4nger.lavarise.arena.MapSnapshot;
import com.d4nger.lavarise.arena.PersistentDataManager;
import com.d4nger.lavarise.command.HelpCommand;
import com.d4nger.lavarise.command.LavaRiseCommand;
import com.d4nger.lavarise.command.LavaRiseTabCompleter;
import com.d4nger.lavarise.command.LeaderboardCommand;
import com.d4nger.lavarise.economy.EconomyManager;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.event.TestingManager;
import com.d4nger.lavarise.leaderboard.LeaderboardManager;
import com.d4nger.lavarise.listener.CustomItemListener;
import com.d4nger.lavarise.listener.BorderListener;
import com.d4nger.lavarise.listener.DeathListener;
import com.d4nger.lavarise.listener.FlightListener;
import com.d4nger.lavarise.listener.InventoryClickListener;
import com.d4nger.lavarise.listener.LavaProtectionListener;
import com.d4nger.lavarise.listener.LobbyListener;
import com.d4nger.lavarise.listener.ProtectionListener;
import com.d4nger.lavarise.listener.SpectatorListener;
import com.d4nger.lavarise.listener.WandListener;
import com.d4nger.lavarise.lobby.LobbyManager;
import com.d4nger.lavarise.lobby.PlatformGlowManager;  // ← NAYA IMPORT
import com.d4nger.lavarise.loot.CustomItemsGUI;
import com.d4nger.lavarise.loot.LootManager;
import com.d4nger.lavarise.message.MessageManager;
import com.d4nger.lavarise.player.PlayerTracker;
import com.d4nger.lavarise.placeholder.LavaRisePlaceholderExpansion;
import com.d4nger.lavarise.scoreboard.ScoreboardManager;
import com.d4nger.lavarise.sound.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

/**
 * @author DANGERxDEV
 */
public final class DGLavaRise extends JavaPlugin {

    private static DGLavaRise instance;

    // ── ANSI Color codes ─────────────────────────────────────────────────────
    private static final String R  = "\u001B[0m";
    private static final String RE = "\u001B[31m";
    private static final String GR = "\u001B[32m";
    private static final String YE = "\u001B[33m";
    private static final String CY = "\u001B[36m";
    private static final String WH = "\u001B[37m";
    private static final String BO = "\u001B[1m";
    private static final String GY = "\u001B[90m";
    private static final String BR = "\u001B[91m";
    private static final String BG = "\u001B[92m";
    private static final String BC = "\u001B[96m";
    private static final String BW = "\u001B[97m";

    private static final int W = 52;

    // ── Managers ─────────────────────────────────────────────────────────────
    private MessageManager     messageManager;
    private SoundManager       soundManager;
    private ArenaManager       arenaManager;
    private ArenaSelection     arenaSelection;
    private EventManager       eventManager;
    private PlayerTracker      playerTracker;
    private ScoreboardManager  scoreboardManager;
    private LobbyManager       lobbyManager;
    private PlatformGlowManager platformGlowManager; // ← NAYA FIELD
    private EconomyManager     economyManager;
    private LeaderboardManager leaderboardManager;
    private LootManager        lootManager;
    private BorderSelection    borderSelection;
    private MapSnapshot        mapSnapshot;
    private MapManager         mapManager;
    private SpectatorListener  spectatorListener;
    private TestingManager     testingManager;
    private CenterManager      centerManager;
    private PersistentDataManager persistentDataManager;

    private org.bukkit.configuration.file.FileConfiguration lootConfig;
    private java.io.File lootConfigFile;

    // ─────────────────────────────────────────────────────────────────────────
    // onEnable
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onEnable() {
        instance = this;
        final long startTime = System.currentTimeMillis();

        try {
            // Save default config files if not present
            saveDefaultConfig();
            saveResourceIfAbsent("messages.yml");
            saveResourceIfAbsent("sounds.yml");
            saveResourceIfAbsent("scoreboard.yml");
            saveResourceIfAbsent("loot.yml");

            // Initialize all managers
            initializeManagers();

            // Start scoreboard updates
            scoreboardManager.startUpdating();
            
            // Register PlaceholderAPI expansion
            registerPlaceholderExpansion();

            // Startup banner
            printStartupBanner();

            top();
            empty();
            line(YE + BO + ">> Initializing Plugin Components <<");
            empty();

            step("Registering commands...");
            registerCommands();
            done("Commands registered");

            step("Registering listeners...");
            registerListeners();
            done("Listeners registered");

            step("Plugin bridge...");
            boolean bridged = scoreboardManager.isSharedWithDGChat();
            if (bridged) done("DG_Chat scoreboard bridge ACTIVE");
            else         done("Standalone scoreboard (no DG_Chat)");

            empty();
            line(BG + BO + "✓ PLUGIN ENABLED SUCCESSFULLY!");
            line(GY + "Loaded in " + WH + (System.currentTimeMillis() - startTime) + "ms");
            empty();
            bot();

        } catch (final Exception ex) {
            printFail(ex);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // onDisable
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public void onDisable() {
        printShutdownBanner();

        top();
        empty();
        line(YE + BO + ">> Saving Data & Cleaning Up <<");
        empty();

        if (eventManager != null && eventManager.isRunning()) {
            eventManager.forceStop();
            done("Active event stopped");
        }

        // ── Stop platform glow cleanly ────────────────────────────────────
        if (platformGlowManager != null) {
            platformGlowManager.stop();
            done("Platform glow stopped");
        }

        if (lootManager != null) {
            lootManager.stop();
        }
        if (leaderboardManager != null) {
            leaderboardManager.saveData();
            done("Leaderboard data saved");
        }
        if (arenaManager != null) {
            arenaManager.saveArena();
            done("Arena data saved");
        }
        if (lobbyManager != null) {
            lobbyManager.savePositions();
            done("Lobby positions saved");
        }
        if (scoreboardManager != null) {
            scoreboardManager.stopUpdating();
            scoreboardManager.removeAll();
            done("Scoreboards removed");
        }
        
        // Unregister PlaceholderAPI expansion
        unregisterPlaceholderExpansion();

        empty();
        line(BG + BO + "✓ PLUGIN DISABLED SUCCESSFULLY!");
        line(GY + "Developed by " + BO + BC + "D4NGER");
        empty();
        bot();
        log("");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // initializeManagers — ORDER MATTERS
    // ─────────────────────────────────────────────────────────────────────────

    private void initializeManagers() {
        // 1. Core utilities first
        this.messageManager    = new MessageManager(this);
        this.soundManager      = new SoundManager(this);

        // 2. Arena / world systems
        this.arenaManager      = new ArenaManager(this);
        this.arenaSelection    = new ArenaSelection(this);
        this.borderSelection   = new BorderSelection(this);
        this.persistentDataManager = new PersistentDataManager(this);
        this.mapSnapshot       = new MapSnapshot(this);
        this.mapManager        = new MapManager(this);
        this.centerManager     = new CenterManager(this);

        // 3. Economy & tracking
        this.economyManager    = new EconomyManager(this);
        this.playerTracker     = new PlayerTracker(this);
        this.leaderboardManager = new LeaderboardManager(this);

        // 4. Scoreboard
        this.scoreboardManager = new ScoreboardManager(this);

        // 5. Lobby — MUST be before PlatformGlowManager
        this.lobbyManager      = new LobbyManager(this);

        // 6. Platform glow — depends on lobbyManager being ready
        this.platformGlowManager = new PlatformGlowManager(this);

        // 7. Event & loot — depends on everything above
        this.lootManager       = new LootManager(this);
        this.eventManager      = new EventManager(this);

        // 8. Testing — depends on eventManager
        this.testingManager    = new TestingManager(this);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Commands & Listeners
    // ─────────────────────────────────────────────────────────────────────────

    private void registerCommands() {
        LavaRiseCommand cmd = new LavaRiseCommand(this);
        LavaRiseTabCompleter tab = new LavaRiseTabCompleter(this);
        Objects.requireNonNull(getCommand("lavarise")).setExecutor(cmd);
        Objects.requireNonNull(getCommand("lavarise")).setTabCompleter(tab);

        LeaderboardCommand lbCmd = new LeaderboardCommand(this);
        Objects.requireNonNull(getCommand("leaderboard")).setExecutor(lbCmd);

        HelpCommand helpCmd = new HelpCommand(this);
        Objects.requireNonNull(getCommand("help")).setExecutor(helpCmd);
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new WandListener(this),            this);
        getServer().getPluginManager().registerEvents(new BorderListener(this),           this);
        getServer().getPluginManager().registerEvents(new DeathListener(this),            this);
        getServer().getPluginManager().registerEvents(new LobbyListener(this),            this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this),       this);
        getServer().getPluginManager().registerEvents(new FlightListener(this),           this);
        getServer().getPluginManager().registerEvents(new LavaProtectionListener(this),   this);
        getServer().getPluginManager().registerEvents(new CustomItemListener(this),       this);
        getServer().getPluginManager().registerEvents(new InventoryClickListener(this),   this);
        getServer().getPluginManager().registerEvents(new CustomItemsGUI(this),           this);

        spectatorListener = new SpectatorListener(this);
        getServer().getPluginManager().registerEvents(spectatorListener, this);
        spectatorListener.startPovTracker();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Config helpers
    // ─────────────────────────────────────────────────────────────────────────

    public void reloadAllConfigs() {
        reloadConfig();
        if (lootConfigFile == null) lootConfigFile = new java.io.File(getDataFolder(), "loot.yml");
        lootConfig = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(lootConfigFile);
        messageManager.reload();
        soundManager.reload();
        scoreboardManager.loadConfig();

        // Reload glow config so interval / color changes take effect
        if (platformGlowManager != null) {
            platformGlowManager.loadConfig();
        }
    }

    public org.bukkit.configuration.file.FileConfiguration getLootConfig() {
        if (lootConfig == null) {
            lootConfigFile = new java.io.File(getDataFolder(), "loot.yml");
            lootConfig = org.bukkit.configuration.file.YamlConfiguration
                    .loadConfiguration(lootConfigFile);
        }
        return lootConfig;
    }

    private void saveResourceIfAbsent(String name) {
        java.io.File f = new java.io.File(getDataFolder(), name);
        if (!f.exists()) saveResource(name, false);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Getters
    // ─────────────────────────────────────────────────────────────────────────

    public static DGLavaRise getInstance()              { return instance; }
    public MessageManager     getMessageManager()       { return messageManager; }
    public SoundManager       getSoundManager()         { return soundManager; }
    public ArenaManager       getArenaManager()         { return arenaManager; }
    public ArenaSelection     getArenaSelection()       { return arenaSelection; }
    public EventManager       getEventManager()         { return eventManager; }
    public PlayerTracker      getPlayerTracker()        { return playerTracker; }
    public ScoreboardManager  getScoreboardManager()    { return scoreboardManager; }
    public LobbyManager       getLobbyManager()         { return lobbyManager; }
    public PlatformGlowManager getPlatformGlowManager() { return platformGlowManager; } // ← NAYA GETTER
    public EconomyManager     getEconomyManager()       { return economyManager; }
    public LeaderboardManager getLeaderboardManager()   { return leaderboardManager; }
    public LootManager        getLootManager()          { return lootManager; }
    public BorderSelection    getBorderSelection()      { return borderSelection; }
    public MapSnapshot        getMapSnapshot()          { return mapSnapshot; }
    public MapManager         getMapManager()           { return mapManager; }
    public SpectatorListener  getSpectatorListener()    { return spectatorListener; }
    public TestingManager     getTestingManager()       { return testingManager; }
    public CenterManager      getCenterManager()        { return centerManager; }
    public PersistentDataManager getPersistentDataManager() { return persistentDataManager; }

    // ─────────────────────────────────────────────────────────────────────────
    // PlaceholderAPI Integration
    // ─────────────────────────────────────────────────────────────────────────
    
    private LavaRisePlaceholderExpansion placeholderExpansion;
    
    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().info("PlaceholderAPI not found - placeholders disabled");
            return;
        }
        
        try {
            placeholderExpansion = new LavaRisePlaceholderExpansion(this);
            placeholderExpansion.register();
            getLogger().info("PlaceholderAPI expansion registered successfully!");
            getLogger().info("Available placeholders: %lavarise_player_name%, %lavarise_lava_y%, etc.");
        } catch (Exception e) {
            getLogger().warning("Failed to register PlaceholderAPI expansion: " + e.getMessage());
        }
    }
    
    private void unregisterPlaceholderExpansion() {
        if (placeholderExpansion != null) {
            try {
                placeholderExpansion.unregister();
                getLogger().info("PlaceholderAPI expansion unregistered");
            } catch (Exception e) {
                getLogger().warning("Failed to unregister PlaceholderAPI expansion: " + e.getMessage());
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Banner & logging helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void printStartupBanner() {
        log("");
        top();
        empty();
        line(BR + BO + "      _                   ____  _                ");
        line(BR + BO + "     | |    __ ___   ____|  _ \\(_)___ ___        ");
        line(BR + BO + "     | |   / _` \\ \\ / / _| |_) | / __/ _ \\       ");
        line(BR + BO + "     | |__| (_| |\\ V / (__|  _ <| | (_  __/      ");
        line(BR + BO + "     |_____\\__,_| \\_/ \\___|_| \\_\\_|_\\___\\___|    ");
        empty();
        mid();
        empty();
        line(YE + BO + ">> Premium LavaRise Tournament System <<");
        empty();
        info("Version",  "v" + getDescription().getVersion());
        info("Author",   "D4NGER");
        info("Platform", "Paper 1.21+");
        empty();
        bot();
        log("");
    }

    private void printShutdownBanner() {
        log("");
        top();
        empty();
        line(BR + BO + "      _                   ____  _                ");
        line(BR + BO + "     | |    __ ___   ____|  _ \\(_)___ ___        ");
        line(BR + BO + "     | |   / _` \\ \\ / / _| |_) | / __/ _ \\       ");
        line(BR + BO + "     | |__| (_| |\\ V / (__|  _ <| | (_  __/      ");
        line(BR + BO + "     |_____\\__,_| \\_/ \\___|_| \\_\\_|_\\___\\___|    ");
        empty();
        mid();
        empty();
        line(RE + BO + ">> Plugin Shutting Down <<");
        empty();
        bot();
        log("");
    }

    private void printFail(final Exception ex) {
        top();
        empty();
        line(BO + BR + "✖ PLUGIN FAILED TO ENABLE!");
        empty();
        line(YE + "Error: " + WH + trunc(ex.getMessage(), 44));
        empty();
        bot();
        log("");
        getLogger().log(Level.SEVERE, "Failed to enable DG_LavaRise", ex);
    }

    private void step(final String m) { line(YE + "  .. " + GY + m); }
    private void done(final String m) { line(GR + "  OK " + WH + m); }

    private void line(final String content) {
        final String plain = strip(content);
        final int pad = W - plain.length();
        if (pad < 0) { log(content); return; }
        int leftPad  = pad / 2;
        int rightPad = pad - leftPad;
        log(RE + "    ║" + R + " ".repeat(leftPad) + content + R + " ".repeat(rightPad) + RE + "║" + R);
    }

    private void info(final String key, final String val) {
        final String k   = (key + ":         ").substring(0, 10);
        final String row = GY + k + WH + ">> " + BO + BC + val;
        line(row);
    }

    private static String strip(final String s) {
        return s.replaceAll("\u001B\\[[;\\d]*m", "");
    }

    private void top()   { log(RE + "    ╔" + "═".repeat(W) + "╗" + R); }
    private void bot()   { log(RE + "    ╚" + "═".repeat(W) + "╝" + R); }
    private void mid()   { log(RE + "    ╠" + "═".repeat(W) + "╣" + R); }
    private void empty() { log(RE + "    ║" + " ".repeat(W) + "║" + R); }
    private void log(final String m) { Bukkit.getConsoleSender().sendMessage(m); }

    private static String trunc(final String s, final int x) {
        if (s == null) return "Unknown error";
        return s.length() <= x ? s : s.substring(0, x - 3) + "...";
    }
}