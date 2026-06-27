package com.d4nger.lavarise.sound;

import com.d4nger.lavarise.DGLavaRise;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;

/**
 * @author WAHAJ
 */
public class SoundManager {

    private final DGLavaRise plugin;
    private FileConfiguration soundConfig;

    public SoundManager(DGLavaRise plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "sounds.yml");
        if (!file.exists()) {
            plugin.saveResource("sounds.yml", false);
        }
        soundConfig = YamlConfiguration.loadConfiguration(file);
    }

    public void playGlobal(String key) {
        String path = "sounds." + key;
        if (!soundConfig.contains(path)) {
            return;
        }

        String soundName = soundConfig.getString(path + ".sound", "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) soundConfig.getDouble(path + ".volume", 1.0);
        float pitch = (float) soundConfig.getDouble(path + ".pitch", 1.0);

        Sound sound;
        try {
            sound = Sound.valueOf(soundName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound: " + soundName);
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    public void play(Player player, String key) {
        String path = "sounds." + key;
        if (!soundConfig.contains(path)) {
            return;
        }

        String soundName = soundConfig.getString(path + ".sound", "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) soundConfig.getDouble(path + ".volume", 1.0);
        float pitch = (float) soundConfig.getDouble(path + ".pitch", 1.0);

        Sound sound;
        try {
            sound = Sound.valueOf(soundName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound: " + soundName);
            return;
        }

        player.playSound(player.getLocation(), sound, volume, pitch);
    }

    public void play(Player player, String entityPlayerLevelup, float v, float v1) {
    }
}