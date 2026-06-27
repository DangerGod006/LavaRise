package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.WorldBorder;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author DANGERxDEV
 */
public class MapManager {

    private final DGLavaRise plugin;
    private final File templateDir;
    private String activeMapWorldName = null;

    public MapManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.templateDir = new File(plugin.getDataFolder(), "maps/template");
        if (!templateDir.exists()) {
            templateDir.mkdirs();
        }
        // Extract bundled map.zip from jar if not already present
        File mapsDir = new File(plugin.getDataFolder(), "maps");
        if (!mapsDir.exists()) {
            mapsDir.mkdirs();
        }
        File mapZip = new File(mapsDir, "map.zip");
        if (!mapZip.exists()) {
            try (InputStream in = plugin.getResource("map.zip")) {
                if (in != null) {
                    java.nio.file.Files.copy(in, mapZip.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                plugin.getLogger().severe("[MapManager] Failed to extract map.zip: " + e.getMessage());
            }
        }
        // Copy default positions.yml
        File defaultPos = new File(templateDir, "positions.yml");
        if (!defaultPos.exists()) {
            try (InputStream in = plugin.getResource("map_positions.yml")) {
                if (in != null) {
                    java.nio.file.Files.copy(in, defaultPos.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                plugin.getLogger().severe("[MapManager] Failed to extract map_positions.yml: " + e.getMessage());
            }
        }
        autoLoadMapWorld();
    }

    public String getActiveMapWorldName() { return activeMapWorldName; }
    public boolean hasActiveMap() { return activeMapWorldName != null && Bukkit.getWorld(activeMapWorldName) != null; }

    private void saveActiveMap(String worldName) {
        plugin.getConfig().set("map.active-world", worldName);
        plugin.saveConfig();
    }

    private void clearActiveMap() {
        plugin.getConfig().set("map.active-world", null);
        plugin.saveConfig();
    }

    private void autoLoadMapWorld() {
        String savedWorld = plugin.getConfig().getString("map.active-world", "");
        if (savedWorld.isEmpty()) {
            String mainWorldName = Bukkit.getWorlds().get(0).getName();
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                World w = Bukkit.getWorld(mainWorldName);
                if (w != null) applyMapSettings(null, w);
            }, 5L);
            return;
        }

        File worldFolder = new File(Bukkit.getWorldContainer(), savedWorld);
        if (!worldFolder.exists() || !new File(worldFolder, "level.dat").exists()) {
            clearActiveMap();
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            World w = Bukkit.getWorld(savedWorld);
            if (w == null) {
                w = loadWorld(savedWorld);
            }
            if (w != null) {
                activeMapWorldName = savedWorld;
                applyMapSettings(null, w);
            }
        }, 5L);
    }

    public void createMap(CommandSender sender, String targetName) {
        String baseWorldName = plugin.getConfig().getString("map.world-name", "lr_map");
        final String mainWorldName = Bukkit.getWorlds().get(0).getName();
        final String finalTargetName = (targetName != null && targetName.equalsIgnoreCase("world")) 
                ? mainWorldName : (targetName != null ? targetName : baseWorldName);

        boolean isReplacingMain = finalTargetName.equals(mainWorldName);

        if (Bukkit.getWorld(finalTargetName) != null && !isReplacingMain) {
            plugin.getMessageManager().sendRaw(sender, "<red>World '<yellow>" + finalTargetName + "</yellow>' is already loaded!</red>");
            return;
        }

        File zipFile = new File(plugin.getDataFolder(), "maps/map.zip");
        boolean useZip = zipFile.exists();

        plugin.getMessageManager().sendRaw(sender, "<gray>Preparing world... please wait.</gray>");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String tempName = isReplacingMain ? "world_replacement_temp" : finalTargetName;
                File targetDir = new File(Bukkit.getWorldContainer(), tempName);
                
                if (targetDir.exists()) deleteDirectory(targetDir.toPath());
                
                if (useZip) {
                    extractZip(zipFile, targetDir, detectZipRoot(zipFile));
                } else {
                    copyDirectory(templateDir.toPath(), targetDir.toPath());
                }

                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (isReplacingMain) {
                        startMainWorldReplacementSequence(sender, tempName, mainWorldName);
                    } else {
                        World world = loadWorld(finalTargetName);
                        if (world != null) {
                            activeMapWorldName = finalTargetName;
                            saveActiveMap(finalTargetName);
                            applyMapSettings(sender, world);
                            plugin.getMessageManager().sendRaw(sender, "<green>World '<yellow>" + finalTargetName + "</yellow>' created!</green>");
                        }
                    }
                });
            } catch (IOException e) {
                plugin.getLogger().severe("Map creation failed: " + e.getMessage());
            }
        });
    }

    private void startMainWorldReplacementSequence(CommandSender sender, String tempFolderName, String mainWorldName) {
        plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");
        plugin.getMessageManager().broadcastRaw("  <gradient:#FF0000:#FF6600><b>⚠ CRITICAL SYSTEM UPDATE ⚠</b></gradient>");
        plugin.getMessageManager().broadcastRaw("  <gray>The main world is being replaced with a new map.</gray>");
        plugin.getMessageManager().broadcastRaw("  <yellow><b>Server will restart automatically in 10 seconds!</b></yellow>");
        plugin.getMessageManager().broadcastRaw("<dark_gray>▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬</dark_gray>");

        saveActiveMap(mainWorldName);

        for (int i = 5; i > 0; i--) {
            final int sec = i;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                plugin.getMessageManager().broadcastRaw("<red>Restarting in " + sec + "...</red>");
                if (sec == 1) {
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        p.kick(net.kyori.adventure.text.Component.text("§cServer restarting to apply new map!\n§7Please wait a moment..."));
                    }
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        performMainWorldSwap(tempFolderName, mainWorldName);
                        Bukkit.shutdown();
                    }, 20L);
                }
            }, (10 - i) * 20L);
        }
    }

    private void performMainWorldSwap(String tempName, String mainName) {
        File mainDir = new File(Bukkit.getWorldContainer(), mainName);
        File tempDir = new File(Bukkit.getWorldContainer(), tempName);

        try {
            if (mainDir.exists()) {
                Files.walkFileTree(mainDir.toPath(), new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        if (!file.getFileName().toString().equals("session.lock")) {
                            Files.delete(file);
                        }
                        return FileVisitResult.CONTINUE;
                    }
                    @Override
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
            plugin.getLogger().severe("CRITICAL: Main world swap failed: " + e.getMessage());
        }
    }

    private World loadWorld(String name) {
        WorldCreator creator = new WorldCreator(name);
        creator.environment(World.Environment.NORMAL);
        creator.generateStructures(false);
        creator.keepSpawnLoaded(net.kyori.adventure.util.TriState.FALSE);
        World world = creator.createWorld();
        if (world != null) {
            applyMapSettings(null, world);
        }
        return world;
    }

    private void applyMapSettings(CommandSender sender, World world) {
        String worldName = world.getName();
        
        // 1. Gamerules
        applyMapGamerules(world);
        
        // 2. Center, Border & Spawn
        WorldBorder wb = world.getWorldBorder();
        wb.setCenter(65.5, 97.5);
        wb.setSize(200);
        
        // Set World Spawn to center
        world.setSpawnLocation(new Location(world, 65.5, 98.0, 97.5));
        
        // 3. Lobby Positions
        File posFile = new File(templateDir, "positions.yml");
        if (posFile.exists()) {
            int loaded = plugin.getLobbyManager().loadPositionsFromFile(posFile, worldName);
            if (sender != null) plugin.getMessageManager().sendRaw(sender, "<gray>Loaded <yellow>" + loaded + "</yellow> lobby positions.</gray>");
        } else {
            plugin.getLobbyManager().remapPositionsToWorld(worldName);
            if (sender != null) plugin.getMessageManager().sendRaw(sender, "<gray>Template positions.yml missing. Positions remapped.</gray>");
        }
        
        // 4. Border Selection
        plugin.getBorderSelection().enableForWorld(world);
        
        // 5. Pre-load center
        world.getChunkAtAsync(65 >> 4, 97 >> 4);
    }

    public void mergeMap(CommandSender sender) {
        String baseWorldName = plugin.getConfig().getString("map.world-name", "lr_map");
        if (Bukkit.getWorld(baseWorldName) == null) {
            plugin.getMessageManager().sendRaw(sender, "<red>No active '<yellow>" + baseWorldName + "</yellow>' found to merge!</red>");
            return;
        }
        
        // Save merge data to persistent storage
        String mainWorldName = Bukkit.getWorlds().get(0).getName();
        if (plugin.getPersistentDataManager() != null) {
            plugin.getPersistentDataManager().saveMergedWorld(mainWorldName, baseWorldName);
            plugin.getLogger().info("[MapManager] Saved merge data: " + mainWorldName + " <- " + baseWorldName);
        }
        
        startMainWorldReplacementSequence(sender, baseWorldName, mainWorldName);
    }

    public void deleteMap(CommandSender sender) {
        String worldName = plugin.getConfig().getString("map.world-name", "lr_map");
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;
        World fallback = Bukkit.getWorlds().get(0);
        for (Player p : world.getPlayers()) p.teleport(fallback.getSpawnLocation());
        if (!Bukkit.unloadWorld(world, false)) return;
        activeMapWorldName = null;
        clearActiveMap();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try { deleteDirectory(new File(Bukkit.getWorldContainer(), worldName).toPath()); } catch (IOException ignored) {}
        });
    }

    public void tpToMap(Player player) {
        String worldName = plugin.getConfig().getString("map.world-name", "lr_map");
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;
        player.teleport(world.getSpawnLocation());
    }

    public void tpToOverworld(Player player) {
        player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
    }

    @SuppressWarnings({"deprecation", "unchecked"})
    private void applyMapGamerules(World world) {
        // Core — available on all versions
        setRule(world, "doDaylightCycle", "false");
        setRule(world, "doWeatherCycle", "false");
        setRule(world, "doMobSpawning", "false");
        setRule(world, "immediateRespawn", "true");
        // Spawn protection = 0 (removes vanilla spawn protection radius)
        setRule(world, "spawnRadius", "0");
        world.setTime(6000);
        // 1.21.2+ gamerules (silently ignored on older versions)
        setRule(world, "locatorBar", "false");
    }

    private void setRule(World world, String rule, String value) {
        try {
            GameRule<?> gr = GameRule.getByName(rule);
            if (gr != null) {
                if (gr.getType() == Boolean.class)
                    world.setGameRule((GameRule<Boolean>) gr, Boolean.parseBoolean(value));
                else if (gr.getType() == Integer.class)
                    world.setGameRule((GameRule<Integer>) gr, Integer.parseInt(value));
            }
            // Also set via string API as fallback for newer/unknown rules
            world.setGameRuleValue(rule, value);
        } catch (Exception ignored) {}
    }

    private String detectZipRoot(File zipFile) throws IOException {
        try (ZipFile zip = new ZipFile(zipFile)) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if ("level.dat".equals(entry.getName())) return "";
                if (entry.getName().endsWith("/level.dat")) return entry.getName().substring(0, entry.getName().lastIndexOf('/') + 1);
            }
        }
        return "";
    }

    private void extractZip(File zipFile, File destDir, String zipRoot) throws IOException {
        try (ZipFile zip = new ZipFile(zipFile)) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!zipRoot.isEmpty()) {
                    if (!name.startsWith(zipRoot)) continue;
                    name = name.substring(zipRoot.length());
                }
                if (name.isEmpty() || "session.lock".equals(name) || "uid.dat".equals(name)) continue;
                Path target = destDir.toPath().resolve(name);
                if (entry.isDirectory()) Files.createDirectories(target);
                else {
                    Files.createDirectories(target.getParent());
                    try (InputStream in = zip.getInputStream(entry)) { Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING); }
                }
            }
        }
    }

    private void copyDirectory(Path src, Path dest) throws IOException {
        Files.walkFileTree(src, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(dest.resolve(src.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                if ("session.lock".equals(file.getFileName().toString())) return FileVisitResult.CONTINUE;
                Files.copy(file, dest.resolve(src.relativize(file)), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void deleteDirectory(Path path) throws IOException {
        if (!Files.exists(path)) return;
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }
            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
