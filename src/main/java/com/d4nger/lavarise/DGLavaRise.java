package com.d4nger.lavarise;

import com.d4nger.lavarise.arena.ArenaManager;
import com.d4nger.lavarise.arena.ArenaSelection;
import com.d4nger.lavarise.arena.BorderSelection;
import com.d4nger.lavarise.arena.CenterManager;
import com.d4nger.lavarise.arena.MapManager;
import com.d4nger.lavarise.arena.MapSnapshot;
import com.d4nger.lavarise.arena.PersistentDataManager;
import com.d4nger.lavarise.arena.SetupProfileManager;
import com.d4nger.lavarise.command.HelpCommand;
import com.d4nger.lavarise.command.LavaRiseCommand;
import com.d4nger.lavarise.command.LavaRiseTabCompleter;
import com.d4nger.lavarise.command.LeaderboardCommand;
import com.d4nger.lavarise.economy.EconomyManager;
import com.d4nger.lavarise.event.EventManager;
import com.d4nger.lavarise.event.TestingManager;
import com.d4nger.lavarise.leaderboard.LeaderboardManager;
import com.d4nger.lavarise.listener.BorderListener;
import com.d4nger.lavarise.listener.CustomItemListener;
import com.d4nger.lavarise.listener.DeathListener;
import com.d4nger.lavarise.listener.FlightListener;
import com.d4nger.lavarise.listener.InventoryClickListener;
import com.d4nger.lavarise.listener.LavaProtectionListener;
import com.d4nger.lavarise.listener.LobbyListener;
import com.d4nger.lavarise.listener.ProtectionListener;
import com.d4nger.lavarise.listener.SpectatorListener;
import com.d4nger.lavarise.listener.WandListener;
import com.d4nger.lavarise.lobby.LobbyManager;
import com.d4nger.lavarise.lobby.PlatformGlowManager;
import com.d4nger.lavarise.loot.CustomItemsGUI;
import com.d4nger.lavarise.loot.LootManager;
import com.d4nger.lavarise.message.MessageManager;
import com.d4nger.lavarise.placeholder.LavaRisePlaceholderExpansion;
import com.d4nger.lavarise.player.PlayerTracker;
import com.d4nger.lavarise.scoreboard.ScoreboardManager;
import com.d4nger.lavarise.sound.SoundManager;
import java.io.File;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/DGLavaRise.class */
public final class DGLavaRise extends JavaPlugin {
    private static DGLavaRise instance;
    private static final String R = "\u001b[0m";
    private static final String RE = "\u001b[31m";
    private static final String GR = "\u001b[32m";
    private static final String YE = "\u001b[33m";
    private static final String CY = "\u001b[36m";
    private static final String WH = "\u001b[37m";
    private static final String BO = "\u001b[1m";
    private static final String GY = "\u001b[90m";
    private static final String BR = "\u001b[91m";
    private static final String BG = "\u001b[92m";
    private static final String BC = "\u001b[96m";
    private static final String BW = "\u001b[97m";
    private static final int W = 52;
    private MessageManager messageManager;
    private SoundManager soundManager;
    private ArenaManager arenaManager;
    private ArenaSelection arenaSelection;
    private EventManager eventManager;
    private PlayerTracker playerTracker;
    private ScoreboardManager scoreboardManager;
    private LobbyManager lobbyManager;
    private PlatformGlowManager platformGlowManager;
    private EconomyManager economyManager;
    private LeaderboardManager leaderboardManager;
    private LootManager lootManager;
    private BorderSelection borderSelection;
    private MapSnapshot mapSnapshot;
    private MapManager mapManager;
    private SpectatorListener spectatorListener;
    private TestingManager testingManager;
    private CenterManager centerManager;
    private PersistentDataManager persistentDataManager;
    private SetupProfileManager setupProfileManager;
    private FileConfiguration lootConfig;
    private File lootConfigFile;
    private LavaRisePlaceholderExpansion placeholderExpansion;

    public void onEnable() {
        instance = this;
        long startTime = System.currentTimeMillis();
        try {
            saveDefaultConfig();
            saveResourceIfAbsent("messages.yml");
            saveResourceIfAbsent("sounds.yml");
            saveResourceIfAbsent("scoreboard.yml");
            saveResourceIfAbsent("loot.yml");
            initializeManagers();
            this.scoreboardManager.startUpdating();
            if (this.setupProfileManager != null) {
                this.setupProfileManager.autoLoadLastProfile();
            }
            registerPlaceholderExpansion();
            printStartupBanner();
            top();
            empty();
            line("\u001b[33m\u001b[1m>> Initializing Plugin Components <<");
            empty();
            step("Registering commands...");
            registerCommands();
            done("Commands registered");
            step("Registering listeners...");
            registerListeners();
            done("Listeners registered");
            step("Plugin bridge...");
            boolean bridged = this.scoreboardManager.isSharedWithDGChat();
            if (bridged) {
                done("DG_Chat scoreboard bridge ACTIVE");
            } else {
                done("Standalone scoreboard (no DG_Chat)");
            }
            empty();
            line("\u001b[92m\u001b[1m✓ PLUGIN ENABLED SUCCESSFULLY!");
            line("\u001b[90mLoaded in \u001b[37m" + (System.currentTimeMillis() - startTime) + "ms");
            empty();
            bot();
        } catch (Exception ex) {
            printFail(ex);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    public void onDisable() {
        printShutdownBanner();
        top();
        empty();
        line("\u001b[33m\u001b[1m>> Saving Data & Cleaning Up <<");
        empty();
        if (this.eventManager != null && this.eventManager.isRunning()) {
            this.eventManager.forceStop();
            done("Active event stopped");
        }
        if (this.platformGlowManager != null) {
            this.platformGlowManager.stop();
            done("Platform glow stopped");
        }
        if (this.lootManager != null) {
            this.lootManager.stop();
        }
        if (this.leaderboardManager != null) {
            this.leaderboardManager.saveData();
            done("Leaderboard data saved");
        }
        if (this.arenaManager != null) {
            this.arenaManager.saveArena();
            done("Arena data saved");
        }
        if (this.lobbyManager != null) {
            this.lobbyManager.savePositions();
            done("Lobby positions saved");
        }
        if (this.scoreboardManager != null) {
            this.scoreboardManager.stopUpdating();
            this.scoreboardManager.removeAll();
            done("Scoreboards removed");
        }
        unregisterPlaceholderExpansion();
        empty();
        line("\u001b[92m\u001b[1m✓ PLUGIN DISABLED SUCCESSFULLY!");
        line("\u001b[90mDeveloped by \u001b[1m\u001b[96mD4NGER");
        empty();
        bot();
        log("");
    }

    private void initializeManagers() {
        this.messageManager = new MessageManager(this);
        this.soundManager = new SoundManager(this);
        this.arenaManager = new ArenaManager(this);
        this.arenaSelection = new ArenaSelection(this);
        this.borderSelection = new BorderSelection(this);
        this.persistentDataManager = new PersistentDataManager(this);
        this.mapSnapshot = new MapSnapshot(this);
        this.mapManager = new MapManager(this);
        this.centerManager = new CenterManager(this);
        this.setupProfileManager = new SetupProfileManager(this);
        this.economyManager = new EconomyManager(this);
        this.playerTracker = new PlayerTracker(this);
        this.leaderboardManager = new LeaderboardManager(this);
        this.scoreboardManager = new ScoreboardManager(this);
        this.lobbyManager = new LobbyManager(this);
        this.platformGlowManager = new PlatformGlowManager(this);
        this.lootManager = new LootManager(this);
        this.eventManager = new EventManager(this);
        this.testingManager = new TestingManager(this);
    }

    private void registerCommands() {
        LavaRiseCommand cmd = new LavaRiseCommand(this);
        LavaRiseTabCompleter tab = new LavaRiseTabCompleter(this);
        ((PluginCommand) Objects.requireNonNull(getCommand("lavarise"))).setExecutor(cmd);
        ((PluginCommand) Objects.requireNonNull(getCommand("lavarise"))).setTabCompleter(tab);
        LeaderboardCommand lbCmd = new LeaderboardCommand(this);
        ((PluginCommand) Objects.requireNonNull(getCommand("leaderboard"))).setExecutor(lbCmd);
        HelpCommand helpCmd = new HelpCommand(this);
        ((PluginCommand) Objects.requireNonNull(getCommand("help"))).setExecutor(helpCmd);
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new WandListener(this), this);
        getServer().getPluginManager().registerEvents(new BorderListener(this), this);
        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new LobbyListener(this), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new FlightListener(this), this);
        getServer().getPluginManager().registerEvents(new LavaProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new CustomItemListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryClickListener(this), this);
        getServer().getPluginManager().registerEvents(new CustomItemsGUI(this), this);
        this.spectatorListener = new SpectatorListener(this);
        getServer().getPluginManager().registerEvents(this.spectatorListener, this);
        this.spectatorListener.startPovTracker();
    }

    public void reloadAllConfigs() {
        reloadConfig();
        if (this.lootConfigFile == null) {
            this.lootConfigFile = new File(getDataFolder(), "loot.yml");
        }
        this.lootConfig = YamlConfiguration.loadConfiguration(this.lootConfigFile);
        this.messageManager.reload();
        this.soundManager.reload();
        this.scoreboardManager.loadConfig();
        if (this.platformGlowManager != null) {
            this.platformGlowManager.loadConfig();
        }
    }

    public FileConfiguration getLootConfig() {
        if (this.lootConfig == null) {
            this.lootConfigFile = new File(getDataFolder(), "loot.yml");
            this.lootConfig = YamlConfiguration.loadConfiguration(this.lootConfigFile);
        }
        return this.lootConfig;
    }

    private void saveResourceIfAbsent(String name) {
        File f = new File(getDataFolder(), name);
        if (!f.exists()) {
            saveResource(name, false);
        }
    }

    public static DGLavaRise getInstance() {
        return instance;
    }

    public MessageManager getMessageManager() {
        return this.messageManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public ArenaManager getArenaManager() {
        return this.arenaManager;
    }

    public ArenaSelection getArenaSelection() {
        return this.arenaSelection;
    }

    public EventManager getEventManager() {
        return this.eventManager;
    }

    public PlayerTracker getPlayerTracker() {
        return this.playerTracker;
    }

    public ScoreboardManager getScoreboardManager() {
        return this.scoreboardManager;
    }

    public LobbyManager getLobbyManager() {
        return this.lobbyManager;
    }

    public PlatformGlowManager getPlatformGlowManager() {
        return this.platformGlowManager;
    }

    public EconomyManager getEconomyManager() {
        return this.economyManager;
    }

    public LeaderboardManager getLeaderboardManager() {
        return this.leaderboardManager;
    }

    public LootManager getLootManager() {
        return this.lootManager;
    }

    public BorderSelection getBorderSelection() {
        return this.borderSelection;
    }

    public MapSnapshot getMapSnapshot() {
        return this.mapSnapshot;
    }

    public MapManager getMapManager() {
        return this.mapManager;
    }

    public SpectatorListener getSpectatorListener() {
        return this.spectatorListener;
    }

    public TestingManager getTestingManager() {
        return this.testingManager;
    }

    public CenterManager getCenterManager() {
        return this.centerManager;
    }

    public PersistentDataManager getPersistentDataManager() {
        return this.persistentDataManager;
    }

    public SetupProfileManager getSetupProfileManager() {
        return this.setupProfileManager;
    }

    private void registerPlaceholderExpansion() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            getLogger().info("PlaceholderAPI not found - placeholders disabled");
            return;
        }
        try {
            this.placeholderExpansion = new LavaRisePlaceholderExpansion(this);
            this.placeholderExpansion.register();
            getLogger().info("PlaceholderAPI expansion registered successfully!");
            getLogger().info("Available placeholders: %lavarise_player_name%, %lavarise_lava_y%, etc.");
        } catch (Exception e) {
            getLogger().warning("Failed to register PlaceholderAPI expansion: " + e.getMessage());
        }
    }

    private void unregisterPlaceholderExpansion() {
        if (this.placeholderExpansion != null) {
            try {
                this.placeholderExpansion.unregister();
                getLogger().info("PlaceholderAPI expansion unregistered");
            } catch (Exception e) {
                getLogger().warning("Failed to unregister PlaceholderAPI expansion: " + e.getMessage());
            }
        }
    }

    private void printStartupBanner() {
        log("");
        top();
        empty();
        line("\u001b[91m\u001b[1m      _                   ____  _                ");
        line("\u001b[91m\u001b[1m     | |    __ ___   ____|  _ \\(_)___ ___        ");
        line("\u001b[91m\u001b[1m     | |   / _` \\ \\ / / _| |_) | / __/ _ \\       ");
        line("\u001b[91m\u001b[1m     | |__| (_| |\\ V / (__|  _ <| | (_  __/      ");
        line("\u001b[91m\u001b[1m     |_____\\__,_| \\_/ \\___|_| \\_\\_|_\\___\\___|    ");
        empty();
        mid();
        empty();
        line("\u001b[33m\u001b[1m>> Premium LavaRise Tournament System <<");
        empty();
        info("Version", "v" + getDescription().getVersion());
        info("Author", "D4NGER");
        info("Platform", "Paper 1.21+");
        empty();
        bot();
        log("");
    }

    private void printShutdownBanner() {
        log("");
        top();
        empty();
        line("\u001b[91m\u001b[1m      _                   ____  _                ");
        line("\u001b[91m\u001b[1m     | |    __ ___   ____|  _ \\(_)___ ___        ");
        line("\u001b[91m\u001b[1m     | |   / _` \\ \\ / / _| |_) | / __/ _ \\       ");
        line("\u001b[91m\u001b[1m     | |__| (_| |\\ V / (__|  _ <| | (_  __/      ");
        line("\u001b[91m\u001b[1m     |_____\\__,_| \\_/ \\___|_| \\_\\_|_\\___\\___|    ");
        empty();
        mid();
        empty();
        line("\u001b[31m\u001b[1m>> Plugin Shutting Down <<");
        empty();
        bot();
        log("");
    }

    private void printFail(Exception ex) {
        top();
        empty();
        line("\u001b[1m\u001b[91m✖ PLUGIN FAILED TO ENABLE!");
        empty();
        line("\u001b[33mError: \u001b[37m" + trunc(ex.getMessage(), 44));
        empty();
        bot();
        log("");
        getLogger().log(Level.SEVERE, "Failed to enable DG_LavaRise", (Throwable) ex);
    }

    private void step(String m) {
        line("\u001b[33m  .. \u001b[90m" + m);
    }

    private void done(String m) {
        line("\u001b[32m  OK \u001b[37m" + m);
    }

    private void line(String content) {
        String plain = strip(content);
        int pad = W - plain.length();
        if (pad < 0) {
            log(content);
            return;
        }
        int leftPad = pad / 2;
        int rightPad = pad - leftPad;
        log("\u001b[31m    ║\u001b[0m" + " ".repeat(leftPad) + content + "\u001b[0m" + " ".repeat(rightPad) + "\u001b[31m║\u001b[0m");
    }

    private void info(String key, String val) {
        String k = (key + ":         ").substring(0, 10);
        String row = "\u001b[90m" + k + "\u001b[37m>> \u001b[1m\u001b[96m" + val;
        line(row);
    }

    private static String strip(String s) {
        return s.replaceAll("\u001b\\[[;\\d]*m", "");
    }

    private void top() {
        log("\u001b[31m    ╔" + "═".repeat(W) + "╗\u001b[0m");
    }

    private void bot() {
        log("\u001b[31m    ╚" + "═".repeat(W) + "╝\u001b[0m");
    }

    private void mid() {
        log("\u001b[31m    ╠" + "═".repeat(W) + "╣\u001b[0m");
    }

    private void empty() {
        log("\u001b[31m    ║" + " ".repeat(W) + "║\u001b[0m");
    }

    private void log(String m) {
        Bukkit.getConsoleSender().sendMessage(m);
    }

    private static String trunc(String s, int x) {
        return s == null ? "Unknown error" : s.length() <= x ? s : s.substring(0, x - 3) + "...";
    }
}
