package org.zkaleejoo.commands.subcommands.general;

import org.bukkit.command.CommandSender;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.commands.SubCommand;
import org.zkaleejoo.utils.MessageUtils;

import java.util.List;

public class HelpSubCommand extends SubCommand {

    public HelpSubCommand(MaxClans plugin) {
        super(plugin, "help");
    }

    @Override
    public String getPermission() {
        return "maxclans.command.help";
    }

    @Override
    public boolean isPlayerOnly() {
        return false;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        String titleTemplate = plugin.getMainConfigManager().getHelpTitle();
        MessageUtils.send(sender, MessageUtils.toComponent(plugin.getMainConfigManager().getPrefix()
                + titleTemplate.replace("{version}", plugin.getDescription().getVersion())));

        List<String> helpLines = plugin.getMainConfigManager().getHelpLines();
        for (String line : helpLines) {
            MessageUtils.send(sender, MessageUtils.toComponent(line));
        }
    }
}
