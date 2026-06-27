package com.d4nger.lavarise.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;

public class TitleUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    public static void showAll(String titleRaw, String subtitleRaw) {
        Component title = MINI_MESSAGE.deserialize(titleRaw);
        Component subtitle = MINI_MESSAGE.deserialize(subtitleRaw);

        Title t = Title.title(title, subtitle,
                Title.Times.times(
                        Duration.ofMillis(500),
                        Duration.ofSeconds(2),
                        Duration.ofMillis(500)));

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(t);
        }
    }

    public static void show(Player player, String titleRaw, String subtitleRaw) {
        Component title = MINI_MESSAGE.deserialize(titleRaw);
        Component subtitle = MINI_MESSAGE.deserialize(subtitleRaw);

        Title t = Title.title(title, subtitle,
                Title.Times.times(
                        Duration.ofMillis(500),
                        Duration.ofSeconds(2),
                        Duration.ofMillis(500)));

        player.showTitle(t);
    }
}
