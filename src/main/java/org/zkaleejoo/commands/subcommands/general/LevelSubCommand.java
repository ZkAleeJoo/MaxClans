package org.zkaleejoo.commands.subcommands.general;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.commands.SubCommand;
import org.zkaleejoo.config.MainConfigManager;
import org.zkaleejoo.managers.ClanLevelManager;
import org.zkaleejoo.models.Clan;
import org.zkaleejoo.models.ClanLevelConfig;
import org.zkaleejoo.utils.MessageUtils;
import org.zkaleejoo.utils.SoundUtils;

import java.util.Locale;

public class LevelSubCommand extends SubCommand {

    public LevelSubCommand(MaxClans plugin) {
        super(plugin, "level", "perks", "nivel", "niveles", "exp");
    }

    @Override
    public String getPermission() {
        return "maxclans.command.level";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        Clan clan = plugin.getClanManager().getClanByPlayer(player.getUniqueId());
        if (clan == null) {
            MessageUtils.send(player, MessageUtils.toComponent(
                    plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager()
                            .getMessage("not-in-clan", "&cYou are not in a clan.")));
            return;
        }

        ClanLevelManager lm = plugin.getClanLevelManager();
        if (lm == null) return;

        int level = clan.getLevel();
        int maxLvl = lm.getMaxLevel();
        int currentExp = clan.getExp();
        int neededExp = lm.getExpForNextLevel(clan);
        double percent = lm.getExpPercentage(clan);
        String progressBar = lm.getExpProgressBar(clan, 20);

        ClanLevelConfig currentConfig = lm.getLevelConfig(level);
        ClanLevelConfig nextConfig = (level < maxLvl) ? lm.getLevelConfig(level + 1) : null;

        MainConfigManager cm = plugin.getMainConfigManager();

        String header = cm.getMessage("level-progression-header",
                "&#94A3B8&m━━━━━━━━━━━━━&r &#7DD3FC&lCLAN PROGRESSION &#94A3B8&m━━━━━━━━━━━━━");
        MessageUtils.send(player, MessageUtils.toComponent(header));

        String clanLine = cm.getMessage("level-progression-clan",
                " &#7DD3FC✦ &7Clan: &f{clan} &#94A3B8[&#FDE047{tag}&#94A3B8]")
                .replace("{clan}", clan.getName())
                .replace("{tag}", clan.getTag());
        MessageUtils.send(player, MessageUtils.toComponent(clanLine));

        String maxTag = (level >= maxLvl) ? cm.getMessage("level-progression-max-tag", " &#6EE7B7(Max Level!)") : "";
        String currentLine = cm.getMessage("level-progression-current",
                " &#FDE047✦ &7Current Level: &#FDE047&lLevel {level}{max_tag}")
                .replace("{level}", String.valueOf(level))
                .replace("{max_tag}", maxTag);
        MessageUtils.send(player, MessageUtils.toComponent(currentLine));

        if (level < maxLvl) {
            String expLine = cm.getMessage("level-progression-exp",
                    " &#6EE7B7✦ &7EXP: &#6EE7B7{current} &7/ &#6EE7B7{needed} &7({percent}%)")
                    .replace("{current}", String.valueOf(currentExp))
                    .replace("{needed}", String.valueOf(neededExp))
                    .replace("{percent}", String.format(Locale.US, "%.1f", percent));
            MessageUtils.send(player, MessageUtils.toComponent(expLine));
            MessageUtils.send(player, MessageUtils.toComponent("   &#94A3B8[" + progressBar + "&#94A3B8]"));
        } else {
            String maxReached = cm.getMessage("level-progression-max-reached",
                    " &#6EE7B7✦ &7Progress: &#6EE7B7You have reached the peak of power!");
            MessageUtils.send(player, MessageUtils.toComponent(maxReached));
        }

        MessageUtils.send(player, MessageUtils.toComponent(""));

        String perksTitle = cm.getMessage("level-progression-active-perks",
                "&#7DD3FC&lActive Perks for Level {level}:")
                .replace("{level}", String.valueOf(level));
        MessageUtils.send(player, MessageUtils.toComponent(perksTitle));

        String membersLine = cm.getMessage("level-perk-members", " &7• Max members: &#6EE7B7{count}")
                .replace("{count}", String.valueOf(currentConfig.getMaxMembers()));
        MessageUtils.send(player, MessageUtils.toComponent(membersLine));

        String alliesLine = cm.getMessage("level-perk-allies", " &7• Allowed allies: &#6EE7B7{count}")
                .replace("{count}", String.valueOf(currentConfig.getMaxAllies()));
        MessageUtils.send(player, MessageUtils.toComponent(alliesLine));

        String homesLine = cm.getMessage("level-perk-homes", " &7• Clan homes: &#6EE7B7{count}")
                .replace("{count}", String.valueOf(currentConfig.getMaxHomes()));
        MessageUtils.send(player, MessageUtils.toComponent(homesLine));

        String unlockedStatus = cm.getMessage("level-status-unlocked", "&#6EE7B7✔ Unlocked");
        String lockedStatus = cm.getMessage("level-status-locked", "&#FDA4AF✖ Locked");

        String bankStatus = currentConfig.hasBankAccess() ? unlockedStatus : lockedStatus;
        String bankLine = cm.getMessage("level-perk-bank", " &7• Clan Bank: {status}")
                .replace("{status}", bankStatus);
        MessageUtils.send(player, MessageUtils.toComponent(bankLine));

        String chestStatus = currentConfig.hasChestAccess()
                ? cm.getMessage("level-status-unlocked-rows", "&#6EE7B7✔ Unlocked ({rows} rows)")
                        .replace("{rows}", String.valueOf(currentConfig.getChestRows()))
                : lockedStatus;
        String chestLine = cm.getMessage("level-perk-chest", " &7• Shared Chest (/clan chest): {status}")
                .replace("{status}", chestStatus);
        MessageUtils.send(player, MessageUtils.toComponent(chestLine));

        String baseEffectStatus = currentConfig.hasBaseEffect()
                ? cm.getMessage("level-status-base-effect", "&#6EE7B7✔ {effect} (Radius {radius}m)")
                        .replace("{effect}", currentConfig.getBaseEffectType())
                        .replace("{radius}", String.valueOf(currentConfig.getBaseEffectRadius()))
                : lockedStatus;
        String baseEffectLine = cm.getMessage("level-perk-base-effect", " &7• Passive base effect: {status}")
                .replace("{status}", baseEffectStatus);
        MessageUtils.send(player, MessageUtils.toComponent(baseEffectLine));

        if (nextConfig != null) {
            MessageUtils.send(player, MessageUtils.toComponent(""));
            String nextTitle = cm.getMessage("level-progression-next-title",
                    "&#7DD3FC&lNext Level {level} (Requires {needed} EXP):")
                    .replace("{level}", String.valueOf(level + 1))
                    .replace("{needed}", String.valueOf(neededExp));
            MessageUtils.send(player, MessageUtils.toComponent(nextTitle));

            if (nextConfig.getMaxMembers() > currentConfig.getMaxMembers()) {
                String upg = cm.getMessage("level-upgrade-members", " &#6EE7B7+ Increase to {count} members")
                        .replace("{count}", String.valueOf(nextConfig.getMaxMembers()));
                MessageUtils.send(player, MessageUtils.toComponent(upg));
            }
            if (nextConfig.getMaxAllies() > currentConfig.getMaxAllies()) {
                String upg = cm.getMessage("level-upgrade-allies", " &#6EE7B7+ Increase to {count} allies")
                        .replace("{count}", String.valueOf(nextConfig.getMaxAllies()));
                MessageUtils.send(player, MessageUtils.toComponent(upg));
            }
            if (nextConfig.getMaxHomes() > currentConfig.getMaxHomes()) {
                String upg = cm.getMessage("level-upgrade-homes", " &#6EE7B7+ Increase to {count} homes")
                        .replace("{count}", String.valueOf(nextConfig.getMaxHomes()));
                MessageUtils.send(player, MessageUtils.toComponent(upg));
            }
            if (!currentConfig.hasBankAccess() && nextConfig.hasBankAccess()) {
                MessageUtils.send(player, MessageUtils.toComponent(
                        cm.getMessage("level-unlock-bank", " &#6EE7B7+ Unlock Clan Bank")));
            }
            if (!currentConfig.hasChestAccess() && nextConfig.hasChestAccess()) {
                MessageUtils.send(player, MessageUtils.toComponent(
                        cm.getMessage("level-unlock-chest", " &#6EE7B7+ Unlock Shared Clan Chest")));
            }
            if (!currentConfig.hasBaseEffect() && nextConfig.hasBaseEffect()) {
                MessageUtils.send(player, MessageUtils.toComponent(
                        cm.getMessage("level-unlock-base-effect", " &#6EE7B7+ Unlock Passive Base Effect ({effect})")
                                .replace("{effect}", nextConfig.getBaseEffectType())));
            }
        }

        String footer = cm.getMessage("level-progression-footer",
                "&#94A3B8&m━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        MessageUtils.send(player, MessageUtils.toComponent(footer));
        SoundUtils.playSound(player, "BLOCK_ENCHANTMENT_TABLE_USE", 0.9f, 1.2f);
    }
}
