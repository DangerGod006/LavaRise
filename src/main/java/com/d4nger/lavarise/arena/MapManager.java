package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.util.TriState;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.WorldCreator;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/MapManager.class */
public class MapManager {
    private final DGLavaRise plugin;
    private final File templateDir;
    private String activeMapWorldName = null;

    public MapManager(DGLavaRise plugin) {
        InputStream in;
        this.plugin = plugin;
        this.templateDir = new File(plugin.getDataFolder(), "maps/template");
        if (!this.templateDir.exists()) {
            this.templateDir.mkdirs();
        }
        File mapsDir = new File(plugin.getDataFolder(), "maps");
        if (!mapsDir.exists()) {
            mapsDir.mkdirs();
        }
        File mapZip = new File(mapsDir, "map.zip");
        if (!mapZip.exists()) {
            try {
                in = plugin.getResource("map.zip");
                if (in != null) {
                    try {
                        Files.copy(in, mapZip.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                    }
                }
                if (in != null) {
                    in.close();
                }
            } catch (IOException e) {
                plugin.getLogger().severe("[MapManager] Failed to extract map.zip: " + e.getMessage());
            }
        }
        File defaultPos = new File(this.templateDir, "positions.yml");
        if (!defaultPos.exists()) {
            try {
                in = plugin.getResource("map_positions.yml");
                if (in != null) {
                    try {
                        Files.copy(in, defaultPos.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                    }
                }
                if (in != null) {
                    in.close();
                }
            } catch (IOException e2) {
                plugin.getLogger().severe("[MapManager] Failed to extract map_positions.yml: " + e2.getMessage());
            }
        }
        autoLoadMapWorld();
    }

    public String getActiveMapWorldName() {
        return this.activeMapWorldName;
    }

    public boolean hasActiveMap() {
        return (this.activeMapWorldName == null || Bukkit.getWorld(this.activeMapWorldName) == null) ? false : true;
    }

    private void saveActiveMap(String worldName) {
        this.plugin.getConfig().set("map.active-world", worldName);
        this.plugin.saveConfig();
    }

    private void clearActiveMap() {
        this.plugin.getConfig().set("map.active-world", (Object) null);
        this.plugin.saveConfig();
    }

    private void autoLoadMapWorld() {
        String savedWorld = this.plugin.getConfig().getString("map.active-world", "");
        if (savedWorld.isEmpty()) {
            String mainWorldName = ((World) Bukkit.getWorlds().get(0)).getName();
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                World w = Bukkit.getWorld(mainWorldName);
                if (w != null) {
                    applyMapSettings(null, w);
                }
            }, 5L);
            return;
        }
        File worldFolder = new File(Bukkit.getWorldContainer(), savedWorld);
        if (!worldFolder.exists() || !new File(worldFolder, "level.dat").exists()) {
            clearActiveMap();
        } else {
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                World w = Bukkit.getWorld(savedWorld);
                if (w == null) {
                    w = loadWorld(savedWorld);
                }
                if (w != null) {
                    this.activeMapWorldName = savedWorld;
                    applyMapSettings(null, w);
                }
            }, 5L);
        }
    }

    public void createMap(CommandSender sender, String targetName) {
        String str;
        String baseWorldName = this.plugin.getConfig().getString("map.world-name", "lr_map");
        String mainWorldName = ((World) Bukkit.getWorlds().get(0)).getName();
        if (targetName == null || !targetName.equalsIgnoreCase("world")) {
            str = targetName != null ? targetName : baseWorldName;
        } else {
            str = mainWorldName;
        }
        String finalTargetName = str;
        boolean isReplacingMain = finalTargetName.equals(mainWorldName);
        if (Bukkit.getWorld(finalTargetName) != null && !isReplacingMain) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>World '<yellow>" + finalTargetName + "</yellow>' is already loaded!</red>");
            return;
        }
        File zipFile = new File(this.plugin.getDataFolder(), "maps/map.zip");
        boolean useZip = zipFile.exists();
        this.plugin.getMessageManager().sendRaw(sender, "<gray>Preparing world... please wait.</gray>");
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
            try {
                String tempName = isReplacingMain ? "world_replacement_temp" : finalTargetName;
                File targetDir = new File(Bukkit.getWorldContainer(), tempName);
                if (targetDir.exists()) {
                    deleteDirectory(targetDir.toPath());
                }
                if (useZip) {
                    extractZip(zipFile, targetDir, detectZipRoot(zipFile));
                } else {
                    copyDirectory(this.templateDir.toPath(), targetDir.toPath());
                }
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    if (isReplacingMain) {
                        startMainWorldReplacementSequence(sender, tempName, mainWorldName);
                        return;
                    }
                    World world = loadWorld(finalTargetName);
                    if (world != null) {
                        this.activeMapWorldName = finalTargetName;
                        saveActiveMap(finalTargetName);
                        applyMapSettings(sender, world);
                        this.plugin.getMessageManager().sendRaw(sender, "<green>World '<yellow>" + finalTargetName + "</yellow>' created!</green>");
                    }
                });
            } catch (IOException e) {
                this.plugin.getLogger().severe("Map creation failed: " + e.getMessage());
            }
        });
    }

    private void startMainWorldReplacementSequence(CommandSender sender, String tempFolderName, String mainWorldName) {
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        this.plugin.getMessageManager().broadcastRaw("  <gradient:#FF0000:#FF6600><b>⚠ CRITICAL SYSTEM UPDATE ⚠</b></gradient>");
        this.plugin.getMessageManager().broadcastRaw("  <gray>The main world is being replaced with a new map.</gray>");
        this.plugin.getMessageManager().broadcastRaw("  <yellow><b>Server will restart automatically in 10 seconds!</b></yellow>");
        this.plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        saveActiveMap(mainWorldName);
        for (int i = 5; i > 0; i--) {
            int sec = i;
            Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                this.plugin.getMessageManager().broadcastRaw("<red>Restarting in " + sec + "...</red>");
                if (sec == 1) {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.kick(Component.text("§cServer restarting to apply new map!\n§7Please wait a moment..."));
                    }
                    Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
                        performMainWorldSwap(tempFolderName, mainWorldName);
                        Bukkit.shutdown();
                    }, 20L);
                }
            }, ((long) (10 - i)) * 20);
        }
    }

    private void performMainWorldSwap(String tempName, String mainName) {
        final File mainDir = new File(Bukkit.getWorldContainer(), mainName);
        File tempDir = new File(Bukkit.getWorldContainer(), tempName);
        try {
            if (mainDir.exists()) {
                Files.walkFileTree(mainDir.toPath(), new SimpleFileVisitor<Path>(this) { // from class: com.d4nger.lavarise.arena.MapManager.1
                    @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        if (!file.getFileName().toString().equals("session.lock")) {
                            Files.delete(file);
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                    public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                        if (!dir.equals(mainDir.toPath())) {
                            Files.delete(dir);
                        }
                        return FileVisitResult.CONTINUE;
                    }
                });
            }
            copyDirectory(tempDir.toPath(), mainDir.toPath());
            deleteDirectory(tempDir.toPath());
        } catch (IOException e) {
            this.plugin.getLogger().severe("CRITICAL: Main world swap failed: " + e.getMessage());
        }
    }

    private World loadWorld(String name) {
        WorldCreator creator = new WorldCreator(name);
        creator.environment(World.Environment.NORMAL);
        creator.generateStructures(false);
        creator.keepSpawnLoaded(TriState.FALSE);
        World world = creator.createWorld();
        if (world != null) {
            applyMapSettings(null, world);
        }
        return world;
    }

    private void applyMapSettings(CommandSender sender, World world) {
        String worldName = world.getName();
        applyMapGamerules(world);
        WorldBorder wb = world.getWorldBorder();
        wb.setCenter(65.5d, 97.5d);
        wb.setSize(200.0d);
        world.setSpawnLocation(new Location(world, 65.5d, 98.0d, 97.5d));
        File posFile = new File(this.templateDir, "positions.yml");
        if (posFile.exists()) {
            int loaded = this.plugin.getLobbyManager().loadPositionsFromFile(posFile, worldName);
            if (sender != null) {
                this.plugin.getMessageManager().sendRaw(sender, "<gray>Loaded <yellow>" + loaded + "</yellow> lobby positions.</gray>");
            }
        } else {
            this.plugin.getLobbyManager().remapPositionsToWorld(worldName);
            if (sender != null) {
                this.plugin.getMessageManager().sendRaw(sender, "<gray>Template positions.yml missing. Positions remapped.</gray>");
            }
        }
        this.plugin.getBorderSelection().enableForWorld(world);
        world.getChunkAtAsync(4, 6);
    }

    public void mergeMap(CommandSender sender) {
        String baseWorldName = this.plugin.getConfig().getString("map.world-name", "lr_map");
        if (Bukkit.getWorld(baseWorldName) == null) {
            this.plugin.getMessageManager().sendRaw(sender, "<red>No active '<yellow>" + baseWorldName + "</yellow>' found to merge!</red>");
            return;
        }
        String mainWorldName = ((World) Bukkit.getWorlds().get(0)).getName();
        if (this.plugin.getPersistentDataManager() != null) {
            this.plugin.getPersistentDataManager().saveMergedWorld(mainWorldName, baseWorldName);
            this.plugin.getLogger().info("[MapManager] Saved merge data: " + mainWorldName + " <- " + baseWorldName);
        }
        startMainWorldReplacementSequence(sender, baseWorldName, mainWorldName);
    }

    public void deleteMap(CommandSender sender) {
        String worldName = this.plugin.getConfig().getString("map.world-name", "lr_map");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return;
        }
        World fallback = (World) Bukkit.getWorlds().get(0);
        for (Player p : world.getPlayers()) {
            p.teleport(fallback.getSpawnLocation());
        }
        if (Bukkit.unloadWorld(world, false)) {
            this.activeMapWorldName = null;
            clearActiveMap();
            Bukkit.getScheduler().runTaskAsynchronously(this.plugin, () -> {
                try {
                    deleteDirectory(new File(Bukkit.getWorldContainer(), worldName).toPath());
                } catch (IOException e) {
                }
            });
        }
    }

    public void tpToMap(Player player) {
        String worldName = this.plugin.getConfig().getString("map.world-name", "lr_map");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return;
        }
        player.teleport(world.getSpawnLocation());
    }

    public void tpToOverworld(Player player) {
        player.teleport(((World) Bukkit.getWorlds().get(0)).getSpawnLocation());
    }

    private void applyMapGamerules(World world) {
        setRule(world, "doDaylightCycle", "false");
        setRule(world, "doWeatherCycle", "false");
        setRule(world, "doMobSpawning", "false");
        setRule(world, "immediateRespawn", "true");
        setRule(world, "spawnRadius", "0");
        world.setTime(6000L);
        setRule(world, "locatorBar", "false");
    }

    private void setRule(World world, String rule, String value) {
        try {
            GameRule<?> gr = GameRule.getByName(rule);
            if (gr != null) {
                if (gr.getType() == Boolean.class) {
                    world.setGameRule(gr, Boolean.valueOf(Boolean.parseBoolean(value)));
                } else if (gr.getType() == Integer.class) {
                    world.setGameRule(gr, Integer.valueOf(Integer.parseInt(value)));
                }
            }
            world.setGameRuleValue(rule, value);
        } catch (Exception e) {
        }
    }

    private String detectZipRoot(File zipFile) throws IOException {
        ZipFile zip = new ZipFile(zipFile);
        try {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!"level.dat".equals(entry.getName())) {
                    if (entry.getName().endsWith("/level.dat")) {
                        String strSubstring = entry.getName().substring(0, entry.getName().lastIndexOf(47) + 1);
                        zip.close();
                        return strSubstring;
                    }
                } else {
                    zip.close();
                    return "";
                }
            }
            zip.close();
            return "";
        } catch (Throwable th) {
            try {
                zip.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private void extractZip(File zipFile, File destDir, String zipRoot) throws IOException {
        ZipFile zip = new ZipFile(zipFile);
        try {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!zipRoot.isEmpty()) {
                    if (name.startsWith(zipRoot)) {
                        name = name.substring(zipRoot.length());
                    }
                }
                if (!name.isEmpty() && !"session.lock".equals(name) && !"uid.dat".equals(name)) {
                    Path target = destDir.toPath().resolve(name);
                    if (entry.isDirectory()) {
                        Files.createDirectories(target, new FileAttribute[0]);
                    } else {
                        Files.createDirectories(target.getParent(), new FileAttribute[0]);
                        InputStream in = zip.getInputStream(entry);
                        try {
                            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                            if (in != null) {
                                in.close();
                            }
                        } finally {
                        }
                    }
                }
            }
            zip.close();
        } catch (Throwable th) {
            try {
                zip.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private void copyDirectory(final Path src, final Path dest) throws IOException {
        Files.walkFileTree(src, new SimpleFileVisitor<Path>(this) { // from class: com.d4nger.lavarise.arena.MapManager.2
            @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(dest.resolve(src.relativize(dir)), new FileAttribute[0]);
                return FileVisitResult.CONTINUE;
            }

            @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if ("session.lock".equals(file.getFileName().toString())) {
                    return FileVisitResult.CONTINUE;
                }
                Files.copy(file, dest.resolve(src.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void deleteDirectory(Path path) throws IOException {
        if (Files.exists(path, new LinkOption[0])) {
            Files.walkFileTree(path, new SimpleFileVisitor<Path>(this) { // from class: com.d4nger.lavarise.arena.MapManager.3
                @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override // java.nio.file.SimpleFileVisitor, java.nio.file.FileVisitor
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }
}
