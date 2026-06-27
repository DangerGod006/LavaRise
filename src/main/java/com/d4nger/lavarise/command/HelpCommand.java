package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Advanced Help Command with clickable commands and rich hover descriptions
 * Features:
 * - Clickable commands with gradient text
 * - Hover descriptions with detailed help
 * - Sound effects on menu open
 * - Advanced MiniMessage formatting
 * - Professional UI design
 * @author DANGERxDEV
 */
public class HelpCommand implements CommandExecutor {

    private final DGLavaRise plugin;

    public HelpCommand(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command is for players only!");
            return true;
        }

        // Play help menu sound
        if (plugin.getSoundManager() != null) {
            plugin.getSoundManager().play(player, "ENTITY_PLAYER_LEVELUP", 0.8f, 1.0f);
        }

        // Send help menu
        sendHelpMenu(player);
        return true;
    }

    private void sendHelpMenu(Player player) {
        player.sendMessage("");

        // Header with borders
        player.sendMessage(Component.text()
                .append(Component.text("  ╔════════════════════════════════════════╗").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        // Title
        player.sendMessage(Component.text()
                .append(Component.text("  ║  ").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .append(createMiniMessageComponent("<b><gradient:#FF0000:#FF6600:#FFD700>ʟᴀᴠᴀ ʀɪꜱᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ ʜᴇʟᴘ</gradient></b>"))
                .append(Component.text("  ║").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        // Divider
        player.sendMessage(Component.text()
                .append(Component.text("  ╠════════════════════════════════════════╣").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        // Command entries with hover effects
        player.sendMessage(createCommandEntry("/lavarise help", "ꜱʜᴏᴡ ᴀʟʟ ᴄᴏᴍᴍᴀɴᴅꜱ",
                "<b><gradient:#FFD700:#FFA500>Command Help</gradient></b>\n<gray>View complete list of all available tournament commands with descriptions and usage.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise lobby <on|off>", "ᴍᴀɴᴀɢᴇ ᴛʜᴇ ʟᴏʙʙʏ",
                "<b><gradient:#00FF88:#00CC66>Manage Tournament Lobby</gradient></b>\n<gray>Enable or disable the lobby phase. Players join waiting area before tournament starts.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise start [time]", "ꜱᴛᴀʀᴛ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ",
                "<b><gradient:#FF4400:#FF0000>⚡ Start Tournament ⚡</gradient></b>\n<gray>Begin the lava rise event. Optional: Add countdown time (e.g., 30s, 1m, 2m).</gray>"));

        player.sendMessage(createCommandEntry("/lavarise stop", "ᴇɴᴅ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ",
                "<b><gradient:#FF4444:#FF0000>🏁 Stop Tournament 🏁</gradient></b>\n<gray>End the lava rise event immediately. Players returned to spawn, leaderboard updated.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise pause", "ᴘᴀᴜꜱᴇ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ",
                "<b><gradient:#FF4444:#FF0000>⚠ Pause Tournament ⚠</gradient></b>\n<gray>Temporarily pause the lava rise. Lava stops but players can still fight.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise resume", "ʀᴇꜱᴜᴍᴇ ᴛʜᴇ ᴛᴏᴜʀɴᴀᴍᴇɴᴛ",
                "<b><gradient:#58FF00:#29FF06>✓ Resume Tournament ✓</gradient></b>\n<gray>Resume a paused tournament. Lava continues from where it was paused.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise speed <multiplier>", "ɪɴᴄʀᴇᴀꜱᴇ ʟᴀᴠᴀ ꜱᴘᴇᴇᴅ",
                "<b><gradient:#FF6600:#FFD700>⚡ Speed Up Lava ⚡</gradient></b>\n<gray>Increase lava rise speed (1x-10x). Example: /lavarise speed 2x for 2x speed.</gray>"));

        player.sendMessage(createCommandEntry("/leaderboard", "ᴠɪᴇᴡ ᴛᴏᴘ ᴘʟᴀʏᴇʀꜱ",
                "<b><gradient:#FFD700:#FFA500>🏆 Tournament Leaderboard 🏆</gradient></b>\n<gray>View top 3 players ranked by kills and survival time with earnings.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise wand", "ɢᴇᴛ ᴀʀᴇɴᴀ ꜱᴇʟᴇᴄᴛɪᴏɴ ᴡᴀɴᴅ",
                "<b><gradient:#FF6600:#FF3300>🎯 Arena Wand 🎯</gradient></b>\n<gray>Receive wand to select arena. Left-click = Position 1, Right-click = Position 2.</gray>"));

        player.sendMessage(createCommandEntry("/lavarise reload", "ʀᴇʟᴏᴀᴅ ᴄᴏɴꜰɪɢᴜʀᴀᴛɪᴏɴ",
                "<b><gradient:#58FF00:#29FF06>⟳ Reload Config ⟳</gradient></b>\n<gray>Reload all configurations without restarting. Safe during tournaments.</gray>"));

        // Divider
        player.sendMessage(Component.text()
                .append(Component.text("  ╠════════════════════════════════════════╣").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        // Footer
        player.sendMessage(Component.text()
                .append(Component.text("  ║ ").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .append(createMiniMessageComponent("<gray>💡 Hover over commands for details | Click to execute</gray>"))
                .append(Component.text(" ║").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        // Bottom border
        player.sendMessage(Component.text()
                .append(Component.text("  ╚════════════════════════════════════════╝").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build());

        player.sendMessage("");
    }

    private Component createCommandEntry(String command, String shortDesc, String longDesc) {
        return Component.text()
                .append(Component.text("  ║ ").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .append(createMiniMessageComponent("<gradient:#FFD700:#FFA500>⚡</gradient>"))
                .append(Component.text(" "))
                .append(Component.text(command)
                        .color(net.kyori.adventure.text.format.NamedTextColor.GOLD)
                        .decorate(TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand(command))
                        .hoverEvent(HoverEvent.showText(
                                createMiniMessageComponent(longDesc + "\n<yellow>» Click to execute!</yellow>")
                        )))
                .append(Component.text(" "),  Component.text(" - ").color(net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY))
                .append(createMiniMessageComponent("<gray>" + shortDesc + "</gray>"))
                .append(Component.text(" ║").color(net.kyori.adventure.text.format.NamedTextColor.DARK_RED))
                .build();
    }

    private Component createMiniMessageComponent(String miniMessage) {
        try {
            return net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(miniMessage);
        } catch (Exception e) {
            return Component.text(miniMessage);
        }
    }
}
