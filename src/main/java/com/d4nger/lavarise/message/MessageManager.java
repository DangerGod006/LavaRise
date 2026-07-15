package com.d4nger.lavarise.message;

import com.d4nger.lavarise.DGLavaRise;
import java.io.File;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/message/MessageManager.class */
public class MessageManager {
    private final DGLavaRise plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private FileConfiguration messages;

    public MessageManager(DGLavaRise plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(this.plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            this.plugin.saveResource("messages.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration(file);
    }

    public String getRaw(String key) {
        String raw = this.messages.getString(key, "<red>Missing: " + key + "</red>");
        String prefix = this.messages.getString("prefix", "");
        String prefixGreen = this.messages.getString("prefix-green", "");
        String prefixRed = this.messages.getString("prefix-red", "");
        return raw.replace("{prefix}", prefix).replace("{prefix-green}", prefixGreen).replace("{prefix-red}", prefixRed);
    }

    public Component parse(String raw) {
        return this.miniMessage.deserialize(raw);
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
        String prefix = this.messages.getString("prefix", "");
        String prefixGreen = this.messages.getString("prefix-green", "");
        String prefixRed = this.messages.getString("prefix-red", "");
        sender.sendMessage(parse(raw.replace("{prefix}", prefix).replace("{prefix-green}", prefixGreen).replace("{prefix-red}", prefixRed)));
    }

    public void broadcastPrefixed(String key) {
        String raw = getRaw(key);
        Component comp = parse(raw);
        Bukkit.getServer().sendMessage(comp);
    }

    public void broadcastRaw(String raw) {
        String prefix = this.messages.getString("prefix", "");
        String prefixGreen = this.messages.getString("prefix-green", "");
        String prefixRed = this.messages.getString("prefix-red", "");
        Component comp = parse(raw.replace("{prefix}", prefix).replace("{prefix-green}", prefixGreen).replace("{prefix-red}", prefixRed));
        Bukkit.getServer().sendMessage(comp);
    }
}
