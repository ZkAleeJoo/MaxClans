package org.zkaleejoo.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.database.ChestContents;
import org.zkaleejoo.models.Clan;
import org.zkaleejoo.utils.FoliaCompat;
import org.zkaleejoo.utils.MessageUtils;
import org.zkaleejoo.utils.SoundUtils;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public final class ClanChestManager implements Listener {
    private final MaxClans plugin;
    private final Map<Clan, Session> sessions = new HashMap<>();

    private static final class Session implements InventoryHolder {
        final Clan clan;
        final CompletableFuture<String> contents;
        final Set<UUID> viewers = new HashSet<>();
        Inventory inventory;
        boolean saveScheduled;
        boolean encodingFailed;
        Session(Clan clan, CompletableFuture<String> contents) {
            this.clan = clan;
            this.contents = contents;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    public ClanChestManager(MaxClans plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private boolean allowed(Player player, Clan clan) {
        return player.isOnline() && player.hasPermission("maxclans.command.chest")
                && plugin.getClanManager().getClanByPlayer(player.getUniqueId()) == clan
                && clan.isActive() && plugin.getClanLevelManager().hasChestAccess(clan.getLevel());
    }

    public void openChest(Player player, Clan clan) {
        if (clan == null) return;
        if (!allowed(player, clan)) {
            MessageUtils.sendMessage(player, plugin.getMainConfigManager().getMessage("chest-locked")
                    .replace("{level}", String.valueOf(clan.getLevel())));
            return;
        }
        Session session;
        UUID id = player.getUniqueId();
        synchronized (sessions) {
            session = sessions.computeIfAbsent(clan, c -> new Session(c, plugin.getClanStorage().loadClanChest(c.getName())));
            if (session.viewers.contains(id)) return;
            if (FoliaCompat.isFolia() && !session.viewers.isEmpty()) {
                MessageUtils.sendMessage(player, plugin.getMainConfigManager().getMessage("chest-busy"));
                return;
            }
            session.viewers.add(id);
        }
        session.contents.whenComplete((data, error) -> {
            if (!plugin.isEnabled()) return;
            FoliaCompat.runForEntity(plugin, player, () -> {
                synchronized (sessions) {
                    if (sessions.get(clan) != session || !allowed(player, clan)) {
                        release(session, id);
                        return;
                    }
                    try {
                        if (error != null) throw new IllegalStateException("Chest load failed", error);
                        if (session.inventory == null) {
                            ItemStack[] items = ChestContents.decode(data);
                            int used = items.length;
                            while (used > 0 && (items[used - 1] == null || items[used - 1].getType().isAir())) used--;
                            int rows = Math.clamp(plugin.getClanLevelManager().getChestRows(clan.getLevel()), 1, 6);
                            int size = Math.max(rows * 9, ((used + 8) / 9) * 9);
                            String title = plugin.getMainConfigManager().getMessage("chest-title").replace("{clan}", clan.getName());
                            session.inventory = Bukkit.createInventory(session, size, MessageUtils.toLegacy(title));
                            for (int i = 0; i < used; i++) session.inventory.setItem(i, items[i]);
                        }
                        if (player.openInventory(session.inventory) == null) release(session, id);
                        else SoundUtils.playSound(player, "BLOCK_CHEST_OPEN", 0.9f, 1f);
                    } catch (Exception failure) {
                        release(session, id);
                        plugin.getLogger().log(Level.SEVERE, "Could not open chest for " + clan.getName(), failure);
                        MessageUtils.sendMessage(player, plugin.getMainConfigManager().getMessage("chest-unavailable"));
                    }
                }
            }, () -> release(session, id));
        });
    }

    private void release(Session session, UUID viewer) {
        synchronized (sessions) {
            session.viewers.remove(viewer);
            if (session.viewers.isEmpty() && !session.encodingFailed) sessions.remove(session.clan, session);
        }
    }

    private void guard(InventoryInteractEvent event) {
        if (!(event.getInventory().getHolder() instanceof Session session) || !(event.getWhoClicked() instanceof Player player)) return;
        synchronized (sessions) {
            if (sessions.get(session.clan) != session || !session.viewers.contains(player.getUniqueId()) || !allowed(player, session.clan)) {
                event.setCancelled(true);
                FoliaCompat.runForEntity(plugin, player, () -> {
                    if (player.getOpenInventory().getTopInventory() == session.inventory) player.closeInventory();
                });
            } else if (!session.saveScheduled && !event.isCancelled()) {
                session.saveScheduled = true;
                FoliaCompat.runForEntity(plugin, player, () -> {
                    synchronized (sessions) {
                        session.saveScheduled = false;
                        if (sessions.get(session.clan) == session) save(session);
                    }
                });
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) { guard(event); }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) { guard(event); }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Session session) {
            synchronized (sessions) {
                if (sessions.get(session.clan) == session) {
                    save(session);
                    release(session, event.getPlayer().getUniqueId());
                }
            }
        }
    }

    private void save(Session session) {
        try {
            plugin.getClanStorage().saveClanChest(session.clan.getName(), ChestContents.encode(session.inventory.getContents()));
            session.encodingFailed = false;
        } catch (Exception failure) {
            session.encodingFailed = true;
            plugin.getLogger().log(Level.SEVERE, "Could not save chest for " + session.clan.getName(), failure);
        }
    }

    public void purgeClanChest(String name) {
        Session session;
        synchronized (sessions) {
            session = sessions.remove(plugin.getClanManager().getClanByName(name));
            if (session == null) return;
            for (UUID id : session.viewers) {
                Player viewer = Bukkit.getPlayer(id);
                if (viewer != null) FoliaCompat.runForEntity(plugin, viewer, () -> {
                    if (viewer.getOpenInventory().getTopInventory() == session.inventory) viewer.closeInventory();
                });
            }
        }
    }

    public void saveAll() {
        synchronized (sessions) {
            for (Session session : List.copyOf(sessions.values())) {
                if (session.inventory == null) continue;
                // Folia closes inventories on their owner thread. Never inspect their contents from the global region.
                if (!FoliaCompat.isFolia()) {
                    save(session);
                    for (var viewer : List.copyOf(session.inventory.getViewers())) viewer.closeInventory();
                } else if (session.encodingFailed || session.saveScheduled) {
                    plugin.getLogger().warning("Unconfirmed final chest snapshot for " + session.clan.getName());
                }
            }
            sessions.clear();
        }
    }
}
