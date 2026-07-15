package com.d4nger.lavarise.sound;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/sound/SoundManager.class */
public class SoundManager {
    private final DGLavaRise plugin;
    private FileConfiguration soundConfig;

    public SoundManager(DGLavaRise plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(this.plugin.getDataFolder(), "sounds.yml");
        if (!file.exists()) {
            this.plugin.saveResource("sounds.yml", false);
        }
        this.soundConfig = YamlConfiguration.loadConfiguration(file);
    }

    public void playGlobal(String key) {
        String path = "sounds." + key;
        if (!this.soundConfig.contains(path)) {
            return;
        }
        String soundName = this.soundConfig.getString(path + ".sound", "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) this.soundConfig.getDouble(path + ".volume", 1.0d);
        float pitch = (float) this.soundConfig.getDouble(path + ".pitch", 1.0d);
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), sound, volume, pitch);
            }
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("Invalid sound: " + soundName);
        }
    }

    public void play(Player player, String key) {
        String path = "sounds." + key;
        if (!this.soundConfig.contains(path)) {
            return;
        }
        String soundName = this.soundConfig.getString(path + ".sound", "BLOCK_NOTE_BLOCK_PLING");
        float volume = (float) this.soundConfig.getDouble(path + ".volume", 1.0d);
        float pitch = (float) this.soundConfig.getDouble(path + ".pitch", 1.0d);
        try {
            Sound sound = Sound.valueOf(soundName.toUpperCase());
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException e) {
            this.plugin.getLogger().warning("Invalid sound: " + soundName);
        }
    }

    public void play(Player player, String entityPlayerLevelup, float v, float v1) {
    }
}
