package org.zkaleejoo.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundUtils {

    public static void playSound(Player player, String soundName, float volume, float pitch) {
        if (player == null || soundName == null || soundName.isBlank() || soundName.equalsIgnoreCase("none")) {
            return;
        }
        if (!FoliaCompat.owns(player)) {
            FoliaCompat.runForEntity(org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(SoundUtils.class), player,
                    () -> playSound(player, soundName, volume, pitch));
            return;
        }
        try {
            String key = soundName.trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "_");
            NamespacedKey id = NamespacedKey.fromString(key);
            if (id == null)
                return;
            Sound sound = Registry.SOUNDS.get(id);
            if (sound == null && !key.contains(":"))
                sound = Registry.SOUNDS.get(NamespacedKey.minecraft(key.replace("_", ".")));
            if (sound == null) {
                sound = Sound.valueOf(
                        soundName.trim().toUpperCase(java.util.Locale.ROOT).replace(".", "_").replace(" ", "_"));
            }
            if (sound != null) {
                player.playSound(player.getLocation(), sound, volume, pitch);
            }
        } catch (IllegalArgumentException unknownSound) {
        }
    }

    public static void playSound(Player player, String soundName) {
        playSound(player, soundName, 1.0f, 1.0f);
    }
}
