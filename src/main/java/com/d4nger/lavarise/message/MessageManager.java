package com.d4nger.lavarise.message;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;

public class MessageManager {

    private final DGLavaRise plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private FileConfiguration messages;

    public MessageManager(DGLavaRise plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
    }

    public String getRaw(String key) {
        String raw = messages.getString(key, "<red>Missing: " + key + "</red>");
        // Replace prefix placeholders
        String prefix = messages.getString("prefix", "");
        String prefixGreen = messages.getString("prefix-green", "");
        String prefixRed = messages.getString("prefix-red", "");
        
        raw = raw.replace("{prefix}", prefix);
        raw = raw.replace("{prefix-green}", prefixGreen);
        raw = raw.replace("{prefix-red}", prefixRed);
        return raw;
    }

    public Component parse(String raw) {
        return miniMessage.deserialize(raw);
    }

    public void sendPrefixed(CommandSender sender, String key) {
        String raw = getRaw(key);
        sender.sendMessage(parse(raw));
    }

    public void sendPrefixed(Player player, String key) {
        String raw = getRaw(key);
        player.sendMessage(parse(raw));
    }

    public void sendRaw(CommandSender sender, String raw) {
        // Process prefix placeholders in raw string too
        String prefix = messages.getString("prefix", "");
        String prefixGreen = messages.getString("prefix-green", "");
        String prefixRed = messages.getString("prefix-red", "");
        
        raw = raw.replace("{prefix}", prefix);
        raw = raw.replace("{prefix-green}", prefixGreen);
        raw = raw.replace("{prefix-red}", prefixRed);
        sender.sendMessage(parse(raw));
    }

    public void broadcastPrefixed(String key) {
        String raw = getRaw(key);
        Component comp = parse(raw);
        Bukkit.getServer().sendMessage(comp);
    }

    public void broadcastRaw(String raw) {
        // Process prefix placeholders
        String prefix = messages.getString("prefix", "");
        String prefixGreen = messages.getString("prefix-green", "");
        String prefixRed = messages.getString("prefix-red", "");
        
        raw = raw.replace("{prefix}", prefix);
        raw = raw.replace("{prefix-green}", prefixGreen);
        raw = raw.replace("{prefix-red}", prefixRed);
        Component comp = parse(raw);
        Bukkit.getServer().sendMessage(comp);
    }
}
