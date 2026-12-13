package org.zkaleejoo;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bstats.bukkit.Metrics;
import org.zkaleejoo.commands.ChatCommand;
import org.zkaleejoo.commands.MainCommand;
import org.zkaleejoo.config.MainConfigManager;
import org.zkaleejoo.database.ClanStorage;
import org.zkaleejoo.database.DatabaseManager;
import org.zkaleejoo.gui.MenuBuilder;
import org.zkaleejoo.listeners.ClanChatListener;
import org.zkaleejoo.listeners.ClanDamageListener;
import org.zkaleejoo.listeners.MenuListener;
import org.zkaleejoo.listeners.PlayerJoinListener;
import org.zkaleejoo.managers.ClanManager;
import org.zkaleejoo.managers.ClanLevelManager;
import org.zkaleejoo.managers.ClanChestManager;
import org.zkaleejoo.managers.ClanQuestManager;
import org.zkaleejoo.managers.ClanTeleportManager;
import org.zkaleejoo.managers.PlaceholderManager;
import org.zkaleejoo.utils.FoliaCompat;
import org.zkaleejoo.utils.FoliaCompat.WrappedTask;
import org.zkaleejoo.utils.MessageUtils;
import org.zkaleejoo.utils.UpdateChecker;

public class MaxClans extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 33651;
    private static final long UPDATE_CHECK_INTERVAL_TICKS = 20L * 60L * 60L * 5L;

    private volatile MainConfigManager mainConfigManager;
    private PlaceholderManager placeholderManager;
    private org.zkaleejoo.managers.PlayerStatistics statistics;
    private DatabaseManager databaseManager;
    private ClanStorage clanStorage;
    private ClanManager clanManager;
    private ClanTeleportManager clanTeleportManager;
    private volatile ClanLevelManager clanLevelManager;
    private ClanChestManager clanChestManager;
    private ClanQuestManager clanQuestManager;
    private MenuBuilder menuBuilder;
    private volatile String latestVersion;
    private Metrics metrics;
    private WrappedTask updateCheckTask;
    private WrappedTask baseEffectTask;

    @Override
    public void onEnable() {
        mainConfigManager = new MainConfigManager(this);
        statistics = new org.zkaleejoo.managers.PlayerStatistics(this);
        placeholderManager = new PlaceholderManager(this);
        placeholderManager.loadConfig(mainConfigManager.getConfigFile());
        databaseManager = new DatabaseManager(this);
        clanStorage = new ClanStorage(this, databaseManager);
        clanManager = new ClanManager(this, clanStorage);
        for (String name : java.util.List.of("maxclans", "clanchat")) {
            PluginCommand command = java.util.Objects.requireNonNull(getCommand(name));
            command.setExecutor((sender, cmd, alias, args) -> {
                MessageUtils.sendMessage(sender, mainConfigManager.getMessage("storage-loading", "&eLoading clans, please try again."));
                return true;
            });
            command.setTabCompleter((sender, cmd, alias, args) -> java.util.List.of());
        }

        clanStorage.initialize().whenComplete((loaded, failure) -> {
            if (!isEnabled()) return;
            FoliaCompat.runGlobal(this, () -> {
                if (!isEnabled()) return;
                try {
                    if (failure != null) throw new IllegalStateException("Could not initialize clan storage", failure);
                    clanManager.loadClans(loaded);
                    activate();
                } catch (RuntimeException | LinkageError error) {
                    getLogger().log(java.util.logging.Level.SEVERE, "MaxClans startup failed. Check database and configuration.", error);
                    getServer().getPluginManager().disablePlugin(this);
                }
            });
        });
    }

    private void activate() {
        syncMetricsState();
        clanLevelManager = new ClanLevelManager(this);
        clanChestManager = new ClanChestManager(this);
        clanQuestManager = new ClanQuestManager(this);

        clanTeleportManager = new ClanTeleportManager(this);

        menuBuilder = new MenuBuilder(this);

        PluginCommand maxclansCmd = getCommand("maxclans");
        if (maxclansCmd != null) {
            MainCommand mainCommand = new MainCommand(this);
            maxclansCmd.setExecutor(mainCommand);
            maxclansCmd.setTabCompleter(mainCommand);
        } else {
            getLogger().severe("Command 'maxclans' not found in plugin.yml!");
        }

        PluginCommand clanChatCmd = getCommand("clanchat");
        if (clanChatCmd != null) {
            ChatCommand chatCommand = new ChatCommand(this);
            clanChatCmd.setExecutor(chatCommand);
            clanChatCmd.setTabCompleter(chatCommand);
        } else {
            getLogger().severe("Command 'clanchat' not found in plugin.yml!");
        }

        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new ClanDamageListener(this), this);
        getServer().getPluginManager().registerEvents(new ClanChatListener(this), this);
        getServer().getPluginManager().registerEvents(new org.zkaleejoo.listeners.ClanTeleportListener(this), this);
        getServer().getPluginManager().registerEvents(new org.zkaleejoo.listeners.ClanExpListener(this), this);

        baseEffectTask = FoliaCompat.runGlobalTimer(this, new org.zkaleejoo.tasks.ClanBaseEffectTask(this), 60L, 60L);

        getServer().getPluginManager().registerEvents(new org.zkaleejoo.hooks.PlaceholderIntegration(this), this);

        startUpdateChecks();

        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent("&9&lMaxClans &8» &fPlugin Enabled!"));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9  __  __              _____ _                 "));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9 |  \\/  |            / ____| |                "));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9 | \\  / | __ ___  __| |    | | __ _ _ __  ___ "));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9 | |\\/| |/ _` \\ \\/ /| |    | |/ _` | '_ \\/ __|"));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9 | |  | | (_| |>  < | |____| | (_| | | | \\__ \\"));
        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                "&9&lMaxClans &8» &9 |_|  |_|\\__,_/_/\\_\\ \\_____|_|\\__,_|_| |_|___/"));
    }

    private void checkUpdates() {
        if (!getMainConfigManager().isUpdateCheckEnabled())
            return;

        new UpdateChecker(this).getVersion(version -> {
            if (this.getDescription().getVersion().equalsIgnoreCase(version)) {
                this.latestVersion = null;
                MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                        "&5&lMaxClans &8» &fA check for updates was performed and nothing was found."));
            } else {
                this.latestVersion = version;
                MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent(
                        "&9&lMaxClans &8» &f&lNEW VERSION: &7" + version));
                MessageUtils.send(Bukkit.getConsoleSender(),
                        MessageUtils.toComponent(
                                "&9&lMaxClans &8» &fDownload it now at the following link: &7https://modrinth.com/plugin/maxclans"));
            }
        });
    }

    private void startUpdateChecks() {
        if (updateCheckTask != null) {
            updateCheckTask.cancel();
            updateCheckTask = null;
        }

        if (!getMainConfigManager().isUpdateCheckEnabled()) {
            return;
        }

        checkUpdates();
        updateCheckTask = FoliaCompat.runGlobalTimer(this, this::checkUpdates,
                UPDATE_CHECK_INTERVAL_TICKS, UPDATE_CHECK_INTERVAL_TICKS);
    }

    private void syncMetricsState() {
        if (getMainConfigManager().isBStatsEnabled()) {
            if (metrics == null) {
                metrics = new Metrics(this, BSTATS_PLUGIN_ID);
            }
            return;
        }

        if (metrics != null) {
            metrics.shutdown();
            metrics = null;
        }
    }

    public String getLatestVersion() {
        return latestVersion;
    }

    @Override
    public void onDisable() {
        if (updateCheckTask != null) {
            updateCheckTask.cancel();
            updateCheckTask = null;
        }

        if (metrics != null) {
            metrics.shutdown();
            metrics = null;
        }

        if (baseEffectTask != null) {
            baseEffectTask.cancel();
            baseEffectTask = null;
        }

        if (clanChestManager != null) {
            clanChestManager.saveAll();
        }

        if (clanStorage != null) {
            clanStorage.close();
        }

        if (clanTeleportManager != null) {
            clanTeleportManager.cancelAll();
            clanTeleportManager = null;
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        MessageUtils.send(Bukkit.getConsoleSender(), MessageUtils.toComponent("&9&lMaxClans &8» &cPlugin Disabled!"));
    }

    public MainConfigManager getMainConfigManager() {
        return mainConfigManager;
    }

    public org.zkaleejoo.managers.PlayerStatistics getStatistics() { return statistics; }

    public PlaceholderManager getPlaceholderManager() {
        return placeholderManager;
    }

    public ClanManager getClanManager() {
        return clanManager;
    }

    public ClanTeleportManager getClanTeleportManager() {
        return clanTeleportManager;
    }

    public ClanLevelManager getClanLevelManager() {
        return clanLevelManager;
    }

    public ClanChestManager getClanChestManager() {
        return clanChestManager;
    }

    public ClanQuestManager getClanQuestManager() {
        return clanQuestManager;
    }

    public ClanStorage getClanStorage() {
        return clanStorage;
    }

    public MenuBuilder getMenuBuilder() {
        return menuBuilder;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    private final java.util.concurrent.atomic.AtomicBoolean reloading = new java.util.concurrent.atomic.AtomicBoolean();

    public java.util.concurrent.CompletableFuture<Void> reloadPluginState() {
        var result = new java.util.concurrent.CompletableFuture<Void>();
        if (!reloading.compareAndSet(false, true)) {
            result.completeExceptionally(new IllegalStateException("A reload is already running"));
            return result;
        }
        FoliaCompat.runAsync(this, () -> {
            try {
                MainConfigManager next = new MainConfigManager(this);
                if (!isEnabled()) throw new IllegalStateException("Plugin was disabled");
                FoliaCompat.runGlobal(this, () -> {
                    try {
                        mainConfigManager = next;
                        placeholderManager.loadConfig(next.getConfigFile());
                        clanLevelManager = new ClanLevelManager(this);
                        clanQuestManager.loadConfig();
                        syncMetricsState();
                        startUpdateChecks();
                        result.complete(null);
                    } catch (RuntimeException failure) {
                        result.completeExceptionally(failure);
                    } finally {
                        reloading.set(false);
                    }
                });
            } catch (RuntimeException failure) {
                reloading.set(false);
                result.completeExceptionally(failure);
            }
        });
        return result;
    }
}
