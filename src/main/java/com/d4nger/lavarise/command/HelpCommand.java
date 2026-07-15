package com.d4nger.lavarise.command;

import com.d4nger.lavarise.DGLavaRise;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/command/HelpCommand.class */
public class HelpCommand implements CommandExecutor {
    private final DGLavaRise plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public HelpCommand(DGLavaRise plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command is for players only.");
            return true;
        }
        Player player = (Player) sender;
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
        sendHelpMenu(player);
        return true;
    }

    private void sendHelpMenu(Player player) {
        List<Component> lines = new ArrayList<>();
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(this.mm.deserialize("<gradient:#FF6B35:#FF8C42:#FFD700>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</gradient>"));
        lines.add(this.mm.deserialize("<b><gradient:#FF6B35:#FF8C42:#FFD700>ʟᴀᴠᴀʀɪꜱᴇ ᴄᴏᴍᴍᴀɴᴅ ʜᴇʟᴘ</gradient></b> <dark_gray>•</dark_gray> <gray>click to run</gray> <dark_gray>•</dark_gray> <gray>hover for info</gray>"));
        lines.add(this.mm.deserialize("<gradient:#FF6B35:#FF8C42:#FFD700>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</gradient>"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ᴍᴀɪɴ"));
        lines.add(entry("/lr info", "plugin info", "Shows current event, arena, loot and border info.", "/lr info"));
        lines.add(entry("/lr gui", "leaderboard gui", "Opens the tournament leaderboard GUI.", "/lr gui"));
        lines.add(entry("/lr custom", "custom items gui", "Opens the custom items manager GUI.", "/lr custom"));
        lines.add(entry("/leaderboard", "open leaderboard", "Open the saved leaderboard directly.", "/leaderboard"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ᴇᴠᴇɴᴛ"));
        lines.add(entry("/lr start", "start countdown", "Starts the tournament countdown.", "/lr start"));
        lines.add(entry("/lr forcestart", "fast 5s start", "Skips normal wait and starts with short countdown.", "/lr forcestart"));
        lines.add(entry("/lr stop", "stop event", "Stops the event and begins end/reset flow.", "/lr stop"));
        lines.add(entry("/lr pause", "pause event", "Pauses the running match.", "/lr pause"));
        lines.add(entry("/lr unpause", "resume event", "Resumes the paused match.", "/lr unpause"));
        lines.add(entry("/lr settime 25m", "set duration", "Sets event duration.", "/lr settime 25m"));
        lines.add(entry("/lr setmatchstart 30s", "set countdown", "Sets pre-match countdown length.", "/lr setmatchstart 30s"));
        lines.add(entry("/lr fastup 2x 30s", "lava speed boost", "Temporarily speeds up lava rise.", "/lr fastup 2x 30s"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ɢʟᴏᴡ + ʟᴏʙʙʏ"));
        lines.add(entry("/lr glow on", "toggle glow", "Enable global glow system.", "/lr glow on"));
        lines.add(entry("/lr glow color rainbow", "set glow color", "Set rainbow or fixed glow color.", "/lr glow color rainbow"));
        lines.add(entry("/lr glow timer 0.75", "set glow speed", "Change glow switch interval in seconds.", "/lr glow timer 0.75"));
        lines.add(entry("/lr lobby on", "enable lobby", "Turns lobby mode on.", "/lr lobby on"));
        lines.add(entry("/lr lobby pos 1", "set lobby slot", "Sets a lobby platform position at your location.", "/lr lobby pos 1"));
        lines.add(entry("/lr lobby addall", "add all players", "Places all online non-op players into lobby.", "/lr lobby addall"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ᴘʟᴀʏᴇʀ ᴍᴀɴᴀɢᴇ"));
        lines.add(entry("/lr eliminate <player>", "force eliminate", "Eliminates a player from the current match.", "/lr eliminate "));
        lines.add(entry("/lr revive <player>", "revive player", "Revives player and gives comeback loot.", "/lr revive "));
        lines.add(entry("/lr forcejoin <player>", "force join", "Force joins player into lobby or running match.", "/lr forcejoin "));
        lines.add(entry("/lr spectator add <player>", "spectator control", "Add player to spectator mode.", "/lr spectator add "));
        lines.add(entry("/lr winner <player>", "force winner", "Force declare a winner.", "/lr winner "));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ʙᴀɴ + ʟᴏᴏᴛ"));
        lines.add(entry("/lr ban on", "ban on death", "Normal players get banned on death, ops stay spectator.", "/lr ban on"));
        lines.add(entry("/lr ban spectators", "ban spectators", "Ban all current spectators except ops.", "/lr ban spectators"));
        lines.add(entry("/lr unbanall", "unban everyone", "Removes all profile bans.", "/lr unbanall"));
        lines.add(entry("/lr randomloot on", "toggle random loot", "Enable random loot system.", "/lr randomloot on"));
        lines.add(entry("/lr randomloot timer 2m", "set loot timer", "Change loot drop interval.", "/lr randomloot timer 2m"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ᴍᴀᴘ"));
        lines.add(entry("/lr mapcreate", "create map", "Loads/copies configured map world.", "/lr mapcreate"));
        lines.add(entry("/lr mapmerge", "merge active map", "Replace main world with active LavaRise map.", "/lr mapmerge"));
        lines.add(entry("/lr mapdelete", "delete active map", "Deletes the active LavaRise map world.", "/lr mapdelete"));
        lines.add(entry("/lr tp map", "teleport to map", "Teleport to active map world.", "/lr tp map"));
        lines.add(entry("/lr tp overworld", "teleport to overworld", "Teleport back to normal world.", "/lr tp overworld"));
        lines.add(entry("/lr arena snapshot", "save arena snapshot", "Takes manual arena restore snapshot.", "/lr arena snapshot"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(section("ᴏᴛʜᴇʀ"));
        lines.add(entry("/lr reload", "reload configs", "Reload plugin configs.", "/lr reload"));
        lines.add(entry("/lr reset", "reset arena", "Reset arena using snapshot/restore system.", "/lr reset"));
        lines.add(entry("/lr testing on", "testing mode", "Enable testing mode for match simulation.", "/lr testing on"));
        lines.add(entry("/lr apples on", "fire-res block", "Blocks fire resistance usage in lava flow fights.", "/lr apples on"));
        lines.add(entry("/lr newjoinmatch off", "mid-match join mode", "Choose whether new players join alive or spectator.", "/lr newjoinmatch off"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        lines.add(this.mm.deserialize("<gradient:#FF6B35:#FF8C42:#FFD700>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</gradient>"));
        lines.add(this.mm.deserialize("<gray>Tip:</gray> <yellow>Use tab complete with <white>/lr</white> for fast command suggestions.</yellow>"));
        lines.add(this.mm.deserialize("<gradient:#FF6B35:#FF8C42:#FFD700>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━</gradient>"));
        lines.add(this.mm.deserialize("<dark_gray>"));
        for (Component line : lines) {
            player.sendMessage(line);
        }
    }

    private Component section(String name) {
        return this.mm.deserialize("<b><gradient:#FFD700:#FFA500>» " + name + "</gradient></b>");
    }

    private Component entry(String command, String shortDesc, String longDesc, String suggest) {
        Component cmd = this.mm.deserialize("<b><gradient:#FFB347:#FFD700>" + escape(command) + "</gradient></b>").clickEvent(ClickEvent.suggestCommand(suggest)).hoverEvent(HoverEvent.showText(this.mm.deserialize("<gradient:#FF6B35:#FFD700>" + escape(command) + "</gradient>\n<gray>" + escape(longDesc) + "</gray>\n<dark_gray>Click to suggest command</dark_gray>")));
        Component desc = this.mm.deserialize("<gray> — " + escape(shortDesc) + "</gray>");
        return Component.text().append(cmd).append(desc).build();
    }

    private String escape(String text) {
        return text.replace("<", "\\<").replace(">", "\\>");
    }
}
