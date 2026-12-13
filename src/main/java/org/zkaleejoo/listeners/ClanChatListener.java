package org.zkaleejoo.listeners;

import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.zkaleejoo.utils.FoliaCompat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.managers.ClanManager;
import org.zkaleejoo.utils.MessageUtils;

public class ClanChatListener implements Listener {

    private final MaxClans plugin;

    public ClanChatListener(MaxClans plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        ClanManager clanManager = plugin.getClanManager();

        if (clanManager.hasPendingCreation(player.getUniqueId())) {
            event.setCancelled(true);

            String message = event.getMessage();
            FoliaCompat.runForEntity(plugin, player, () -> handleName(player, message));
        }
    }

    private void handleName(Player player, String message) {
        ClanManager clanManager = plugin.getClanManager();
        if (clanManager.hasPendingCreation(player.getUniqueId())) {
            if (!player.hasPermission("maxclans.command.create")) {
                clanManager.removePendingCreation(player.getUniqueId());
                return;
            }

            if (message.equalsIgnoreCase("cancel")) {
                clanManager.removePendingCreation(player.getUniqueId());
                MessageUtils.send(player, MessageUtils.toComponent(
                        plugin.getMainConfigManager().getPrefix() + plugin.getMainConfigManager()
                                .getMessage("creation-cancelled", "&cClan creation cancelled.")));
                return;
            }

            if (message.length() < 3 || message.length() > 16) {
                MessageUtils.send(player, MessageUtils.toComponent(
                        plugin.getMainConfigManager().getPrefix()
                                + plugin.getMainConfigManager().getMessage("invalid-length",
                                        "&cClan name must be between 3 and 16 characters.")));
                return;
            }

            if (!message.matches("^[a-zA-Z0-9_]+$")) {
                MessageUtils.send(player, MessageUtils.toComponent(
                        plugin.getMainConfigManager().getPrefix()
                                + plugin.getMainConfigManager().getMessage("invalid-characters",
                                        "&cClan name can only contain letters, numbers, and underscores.")));
                return;
            }

            clanManager.removePendingCreation(player.getUniqueId());

            String tag = message.length() >= 3
                    ? message.substring(0, 3).toUpperCase(java.util.Locale.ROOT)
                    : message.toUpperCase(java.util.Locale.ROOT);

            clanManager.createClan(player, message, tag);
        }
    }
}
