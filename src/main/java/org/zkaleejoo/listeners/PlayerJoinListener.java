package org.zkaleejoo.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.utils.MessageUtils;
import org.zkaleejoo.config.MainConfigManager;

public class PlayerJoinListener implements Listener {

    private final MaxClans plugin;

    public PlayerJoinListener(MaxClans plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getStatistics().refresh(player);
        MainConfigManager config = plugin.getMainConfigManager();

        if (player.hasPermission("maxclans.admin")) {
            String latest = plugin.getLatestVersion();
            if (latest != null && !plugin.getDescription().getVersion().equalsIgnoreCase(latest)) {
                player.sendMessage(" ");
                MessageUtils.send(player, MessageUtils.toComponent(
                        config.getPrefix() + config.getMsgUpdateAvailable().replace("{version}", latest)));
                MessageUtils.send(player, MessageUtils.toComponent(
                        config.getPrefix() + config.getMsgUpdateCurrent().replace("{version}",
                                plugin.getDescription().getVersion())));
                MessageUtils.send(player, MessageUtils.toComponent(config.getPrefix() + config.getMsgUpdateDownload()));
                player.sendMessage(" ");
            }
        }
    }
}
