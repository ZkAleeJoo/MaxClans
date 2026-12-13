package org.zkaleejoo.tasks;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.models.Clan;
import org.zkaleejoo.models.ClanHome;
import org.zkaleejoo.models.ClanLevelConfig;
import org.zkaleejoo.utils.FoliaCompat;

public class ClanBaseEffectTask implements Runnable {

    private final MaxClans plugin;
    private int runs;

    public ClanBaseEffectTask(MaxClans plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (++runs >= 20) {
            plugin.getClanTeleportManager().pruneCooldowns();
            runs = 0;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.getClanManager().isInClan(player.getUniqueId()))
                FoliaCompat.runForEntity(plugin, player, () -> apply(player));
        }
    }

    private void apply(Player player) {
        if (!player.isOnline()) return;
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null)
            return;

        if (plugin.getClanLevelManager() == null || !plugin.getClanLevelManager().hasBaseEffect(clan.getLevel())) {
            return;
        }

        ClanLevelConfig config = plugin.getClanLevelManager().getLevelConfig(clan.getLevel());
        if (config == null || !config.hasBaseEffect())
            return;

        double radius = config.getBaseEffectRadius();
        double radiusSquared = radius * radius;

        var position = player.getLocation();
        boolean inBase = false;
        for (ClanHome home : clan.getHomes().values()) {
            if (home.getWorldName() != null && home.getWorldName().equalsIgnoreCase(position.getWorld().getName())) {
                double dx = position.getX() - home.getX();
                double dy = position.getY() - home.getY();
                double dz = position.getZ() - home.getZ();
                double distSq = dx * dx + dy * dy + dz * dz;

                if (distSq <= radiusSquared) {
                    inBase = true;
                    break;
                }
            }
        }

        if (inBase) {
            PotionEffectType type = resolveEffectType(config.getBaseEffectType());
            player.addPotionEffect(new PotionEffect(type, 160, config.getBaseEffectAmplifier(), true, false, true));
        }
    }

    private PotionEffectType resolveEffectType(String name) {
        if (name == null)
            return PotionEffectType.HASTE;
        String clean = name.toUpperCase(java.util.Locale.ROOT).trim();
        return switch (clean) {
            case "REGEN", "REGENERATION" -> PotionEffectType.REGENERATION;
            case "SPEED" -> PotionEffectType.SPEED;
            case "RESISTANCE" -> PotionEffectType.RESISTANCE;
            case "STRENGTH" -> PotionEffectType.STRENGTH;
            case "JUMP", "JUMP_BOOST" -> PotionEffectType.JUMP_BOOST;
            default -> PotionEffectType.HASTE;
        };
    }
}
