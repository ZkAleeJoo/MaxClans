package org.zkaleejoo.managers;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.zkaleejoo.MaxClans;
import org.zkaleejoo.utils.FoliaCompat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

/** Coalesces lookups from roster rendering and synchronous or asynchronous placeholder clients. */
public final class PlayerStatistics {
    private record Values(int kills, int deaths, int ticks) {}
    private static final Values EMPTY = new Values(0, 0, 0);
    private final Cache<UUID, Values> cache = CacheBuilder.newBuilder().maximumSize(8192)
            .expireAfterWrite(Duration.ofSeconds(30)).build();
    private final MaxClans plugin;
    private final Path world;

    public PlayerStatistics(MaxClans plugin) {
        this.plugin = plugin;
        Path folder = Bukkit.getWorlds().getFirst().getWorldFolder().toPath();
        this.world = folder.endsWith(Path.of("dimensions", "minecraft", "overworld"))
                ? folder.getParent().getParent().getParent() : folder;
    }

    public void refresh(Player player) {
        cache.put(player.getUniqueId(), new Values(player.getStatistic(Statistic.PLAYER_KILLS),
                player.getStatistic(Statistic.DEATHS), player.getStatistic(Statistic.PLAY_ONE_MINUTE)));
    }

    public int get(OfflinePlayer player, Statistic statistic) {
        if (player == null) return 0;
        UUID id = player.getUniqueId();
        Values values = cache.getIfPresent(id);
        if (values == null && cache.asMap().putIfAbsent(id, EMPTY) == null) {
            Player online = Bukkit.getPlayer(id);
            if (online == null) FoliaCompat.runAsync(plugin, () -> cache.put(id, readFile(id)));
            else if (FoliaCompat.owns(online)) refresh(online);
            else FoliaCompat.runForEntity(plugin, online, () -> refresh(online));
        }
        if (values == null) values = cache.getIfPresent(id);
        if (values == null) return 0;
        if (statistic == Statistic.PLAYER_KILLS) return values.kills;
        if (statistic == Statistic.DEATHS) return values.deaths;
        return values.ticks;
    }

    private Values readFile(UUID id) {
        String file = id + ".json";
        Path stats = world.resolve("players/stats").resolve(file);
        if (!Files.isRegularFile(stats)) stats = world.resolve("stats").resolve(file);
        if (!Files.isRegularFile(stats)) return EMPTY;
        try (var reader = Files.newBufferedReader(stats)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("stats");
            JsonObject custom = root == null ? null : root.getAsJsonObject("minecraft:custom");
            if (custom != null) return new Values(number(custom, "player_kills"), number(custom, "deaths"), number(custom, "play_time"));
        } catch (IOException | RuntimeException failure) {
            plugin.getLogger().fine("Could not read player statistics: " + failure.getClass().getSimpleName());
        }
        return EMPTY;
    }

    private static int number(JsonObject values, String key) {
        var value = values.get("minecraft:" + key);
        return value == null ? 0 : value.getAsInt();
    }
}
