package org.zkaleejoo.utils;

import org.zkaleejoo.MaxClans;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class UpdateChecker {

    private static final String GITHUB_VERSION_URL = "https://gist.githubusercontent.com/ZkAleeJoo/662b5f1c4bcfebb6b10871a482c924ef/raw/MaxClans";

    private final MaxClans plugin;

    public UpdateChecker(MaxClans plugin) {
        this.plugin = plugin;
    }

    public void getVersion(final Consumer<String> consumer) {
        FoliaCompat.runAsync(this.plugin, () -> {
            HttpURLConnection connection = null;
            try {
                URL url = URI.create(GITHUB_VERSION_URL).toURL();
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestProperty("User-Agent", "MaxClans-UpdateChecker");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int statusCode = connection.getResponseCode();
                if (statusCode < 200 || statusCode >= 300) {
                    plugin.getLogger().warning("Could not check updates from the version endpoint. HTTP " + statusCode);
                    return;
                }

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    char[] value = new char[80];
                    int length = reader.read(value);
                    String latestVersion = length > 0 && length < value.length ? new String(value, 0, length) : null;
                    if (latestVersion != null && !latestVersion.isBlank()) {
                        String trimmedVersion = latestVersion.trim();
                        if (plugin.isEnabled() && trimmedVersion.matches("[0-9]+(?:\\.[0-9]+){1,3}(?:[-+][A-Za-z0-9.-]+)?")) {
                            FoliaCompat.runGlobal(plugin, () -> consumer.accept(trimmedVersion));
                        }
                    } else {
                        plugin.getLogger().info("The version in the version endpoint is empty");
                    }
                }
            } catch (Exception exception) {
                plugin.getLogger().info("Could not connect to the version endpoint to check for updates: " + exception.getMessage());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }
}
