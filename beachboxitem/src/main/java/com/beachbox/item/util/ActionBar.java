package com.beachbox.item.util;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;

/** Version independent action bar sender (Spigot API first, Paper String API as fallback). */
public final class ActionBar {

    private static boolean spigotFailed = false;

    private ActionBar() {
    }

    public static void send(Player player, String legacyText) {
        if (!spigotFailed) {
            try {
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(legacyText));
                return;
            } catch (Throwable t) {
                spigotFailed = true;
            }
        }
        try {
            Method m = player.getClass().getMethod("sendActionBar", String.class);
            m.invoke(player, legacyText);
        } catch (Throwable t) {
            player.sendMessage(legacyText);
        }
    }
}
