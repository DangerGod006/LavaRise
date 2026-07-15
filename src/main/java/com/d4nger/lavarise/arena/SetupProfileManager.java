package com.d4nger.lavarise.arena;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/arena/SetupProfileManager.class */
public class SetupProfileManager {
    private final DGLavaRise plugin;
    private final File profilesDir;
    private final File indexFile;
    private FileConfiguration index;

    public SetupProfileManager(DGLavaRise plugin) {
        this.plugin = plugin;
        this.profilesDir = new File(plugin.getDataFolder(), "profiles");
        this.indexFile = new File(plugin.getDataFolder(), "profiles.yml");
        if (!this.profilesDir.exists()) {
            this.profilesDir.mkdirs();
        }
        this.index = YamlConfiguration.loadConfiguration(this.indexFile);
    }

    public void reload() {
        this.index = YamlConfiguration.loadConfiguration(this.indexFile);
    }

    public void saveProfile(String profileName, String worldName) throws IOException {
        File dir = new File(this.profilesDir, sanitize(profileName));
        if (!dir.exists()) {
            dir.mkdirs();
        }
        copyIfExists(new File(this.plugin.getDataFolder(), "arena.yml"), new File(dir, "arena.yml"));
        copyIfExists(new File(this.plugin.getDataFolder(), "lobby.yml"), new File(dir, "lobby.yml"));
        copyIfExists(new File(this.plugin.getDataFolder(), "snapshot.dat"), new File(dir, "snapshot.dat"));
        File metaFile = new File(dir, "meta.yml");
        YamlConfiguration meta = new YamlConfiguration();
        meta.set("profile-name", profileName);
        meta.set("world", worldName);
        meta.set("map.active-world", this.plugin.getConfig().getString("map.active-world"));
        meta.set("event.default-duration", this.plugin.getConfig().getString("event.default-duration"));
        meta.set("event.countdown-seconds", Integer.valueOf(this.plugin.getConfig().getInt("event.countdown-seconds")));
        meta.set("event.countdown-min-seconds", Integer.valueOf(this.plugin.getConfig().getInt("event.countdown-min-seconds")));
        meta.set("event.countdown-max-seconds", Integer.valueOf(this.plugin.getConfig().getInt("event.countdown-max-seconds")));
        meta.set("event.new-join-match", Boolean.valueOf(this.plugin.getConfig().getBoolean("event.new-join-match")));
        meta.set("performance.snapshot-enabled", Boolean.valueOf(this.plugin.getConfig().getBoolean("performance.snapshot-enabled")));
        meta.set("glow.enabled", Boolean.valueOf(this.plugin.getConfig().getBoolean("glow.enabled", true)));
        meta.set("glow.color-mode", this.plugin.getConfig().getString("glow.color-mode", "rainbow"));
        meta.set("glow.fixed-color", this.plugin.getConfig().getString("glow.fixed-color", "aqua"));
        meta.set("glow.switch-interval-seconds", Double.valueOf(this.plugin.getConfig().getDouble("glow.switch-interval-seconds", 0.75d)));
        meta.save(metaFile);
        this.index.set("profiles." + sanitize(profileName) + ".world", worldName);
        this.index.set("profiles." + sanitize(profileName) + ".path", dir.getName());
        this.index.set("last-profile", sanitize(profileName));
        this.index.save(this.indexFile);
    }

    public boolean loadProfile(String profileName) throws IOException {
        File dir = new File(this.profilesDir, sanitize(profileName));
        if (!dir.exists()) {
            return false;
        }
        copyIfExists(new File(dir, "arena.yml"), new File(this.plugin.getDataFolder(), "arena.yml"));
        copyIfExists(new File(dir, "lobby.yml"), new File(this.plugin.getDataFolder(), "lobby.yml"));
        copyIfExists(new File(dir, "snapshot.dat"), new File(this.plugin.getDataFolder(), "snapshot.dat"));
        File metaFile = new File(dir, "meta.yml");
        if (metaFile.exists()) {
            YamlConfiguration meta = YamlConfiguration.loadConfiguration(metaFile);
            this.plugin.getConfig().set("map.active-world", meta.getString("map.active-world"));
            this.plugin.getConfig().set("event.default-duration", meta.getString("event.default-duration", this.plugin.getConfig().getString("event.default-duration")));
            this.plugin.getConfig().set("event.countdown-seconds", Integer.valueOf(meta.getInt("event.countdown-seconds", this.plugin.getConfig().getInt("event.countdown-seconds"))));
            this.plugin.getConfig().set("event.countdown-min-seconds", Integer.valueOf(meta.getInt("event.countdown-min-seconds", this.plugin.getConfig().getInt("event.countdown-min-seconds"))));
            this.plugin.getConfig().set("event.countdown-max-seconds", Integer.valueOf(meta.getInt("event.countdown-max-seconds", this.plugin.getConfig().getInt("event.countdown-max-seconds"))));
            this.plugin.getConfig().set("event.new-join-match", Boolean.valueOf(meta.getBoolean("event.new-join-match", this.plugin.getConfig().getBoolean("event.new-join-match"))));
            this.plugin.getConfig().set("performance.snapshot-enabled", Boolean.valueOf(meta.getBoolean("performance.snapshot-enabled", this.plugin.getConfig().getBoolean("performance.snapshot-enabled"))));
            this.plugin.getConfig().set("glow.enabled", Boolean.valueOf(meta.getBoolean("glow.enabled", this.plugin.getConfig().getBoolean("glow.enabled", true))));
            this.plugin.getConfig().set("glow.color-mode", meta.getString("glow.color-mode", this.plugin.getConfig().getString("glow.color-mode", "rainbow")));
            this.plugin.getConfig().set("glow.fixed-color", meta.getString("glow.fixed-color", this.plugin.getConfig().getString("glow.fixed-color", "aqua")));
            this.plugin.getConfig().set("glow.switch-interval-seconds", Double.valueOf(meta.getDouble("glow.switch-interval-seconds", this.plugin.getConfig().getDouble("glow.switch-interval-seconds", 0.75d))));
            this.plugin.saveConfig();
        }
        this.plugin.getArenaManager().loadArena();
        this.plugin.getLobbyManager().loadPositions();
        this.plugin.reloadAllConfigs();
        this.index.set("last-profile", sanitize(profileName));
        this.index.save(this.indexFile);
        return true;
    }

    public void autoLoadLastProfile() {
        String last = this.index.getString("last-profile", "");
        if (last.isEmpty()) {
            return;
        }
        try {
            loadProfile(last);
        } catch (IOException e) {
            this.plugin.getLogger().warning("[SetupProfile] Failed to auto-load profile: " + e.getMessage());
        }
    }

    private void copyIfExists(File from, File to) throws IOException {
        if (from.exists()) {
            Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String sanitize(String input) {
        return input.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
    }

    public String detectCurrentWorldName() {
        String active = this.plugin.getMapManager() != null ? this.plugin.getMapManager().getActiveMapWorldName() : null;
        if (active != null && !active.isBlank()) {
            return active;
        }
        World world = Bukkit.getWorlds().isEmpty() ? null : (World) Bukkit.getWorlds().get(0);
        return world != null ? world.getName() : "world";
    }
}
