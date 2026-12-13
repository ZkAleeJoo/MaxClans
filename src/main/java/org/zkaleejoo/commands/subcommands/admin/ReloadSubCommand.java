package org.zkaleejoo.commands.subcommands.admin;

import org.bukkit.command.CommandSender;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.commands.SubCommand;
import org.zkaleejoo.utils.MessageUtils;

public class ReloadSubCommand extends SubCommand {

    public ReloadSubCommand(MaxClans plugin) {
        super(plugin, "reload");
    }

    @Override
    public String getPermission() {
        return "maxclans.command.reload";
    }

    @Override
    public boolean hasPermission(CommandSender sender) {
        return sender.hasPermission("maxclans.command.reload") || sender.hasPermission("maxclans.admin");
    }

    @Override
    public boolean isPlayerOnly() {
        return false;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.reloadPluginState().whenComplete((ignored, failure) -> {
            if (!plugin.isEnabled()) return;
            if (failure != null) plugin.getLogger().log(java.util.logging.Level.WARNING, "Reload failed", failure);
            Runnable notify = () -> MessageUtils.sendMessage(sender, plugin.getMainConfigManager().getPrefix()
                    + (failure == null ? plugin.getMainConfigManager().getPluginReload()
                    : plugin.getMainConfigManager().getMessage("reload-invalid", "&cReload failed. Check the server log.")));
            if (sender instanceof org.bukkit.entity.Player player)
                org.zkaleejoo.utils.FoliaCompat.runForEntity(plugin, player, notify);
            else org.zkaleejoo.utils.FoliaCompat.runGlobal(plugin, notify);
        });
    }
}
