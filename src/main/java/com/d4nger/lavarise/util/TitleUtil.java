package com.d4nger.lavarise.util;

import java.time.Duration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/util/TitleUtil.class */
public class TitleUtil {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    public static void showAll(String titleRaw, String subtitleRaw) {
        Component title = MINI_MESSAGE.deserialize(titleRaw);
        Component subtitle = MINI_MESSAGE.deserialize(subtitleRaw);
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(t);
        }
    }

    public static void show(Player player, String titleRaw, String subtitleRaw) {
        Component title = MINI_MESSAGE.deserialize(titleRaw);
        Component subtitle = MINI_MESSAGE.deserialize(subtitleRaw);
        Title t = Title.title(title, subtitle, Title.Times.times(Duration.ofMillis(500L), Duration.ofSeconds(2L), Duration.ofMillis(500L)));
        player.showTitle(t);
    }
}
