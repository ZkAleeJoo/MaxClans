package org.zkaleejoo.hooks;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.zkaleejoo.MaxClans;

public final class PlaceholderIntegration implements Listener {
    private final MaxClans plugin;
    private Runnable unregister;

    public PlaceholderIntegration(MaxClans plugin) {
        this.plugin = plugin;
        if (plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) register();
    }

    private void register() {
        if (unregister != null) return;
        try {
            var hook = new PlaceholderAPIHook(plugin);
            if (hook.register()) unregister = hook::unregister;
            else plugin.getLogger().warning("PlaceholderAPI declined the maxclans expansion");
        } catch (RuntimeException | LinkageError incompatible) {
            plugin.getLogger().warning("PlaceholderAPI expansion unavailable: " + incompatible);
        }
    }

    @EventHandler public void onEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals("PlaceholderAPI")) register();
    }

    @EventHandler public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() == plugin || event.getPlugin().getName().equals("PlaceholderAPI")) {
            if (unregister != null) unregister.run();
            unregister = null;
        }
    }
}
