package org.zkaleejoo.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.zkaleejoo.MaxClans;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class CustomConfig {
    private final MaxClans plugin;
    private final String fileName;
    private volatile FileConfiguration fileConfiguration = null;
    private File file = null;
    private final String folderName;
    private final boolean newFile;

    public CustomConfig(String fileName, String folderName, MaxClans plugin, boolean newFile) {
        this.fileName = fileName;
        this.folderName = folderName;
        this.plugin = plugin;
        this.newFile = newFile;
    }

    public String getPath() {
        return this.fileName;
    }

    public void registerConfig() {
        if (folderName != null) {
            File folder = new File(plugin.getDataFolder(), folderName);
            if (!folder.exists()) {
                folder.mkdirs();
            }
            file = new File(folder, fileName);
        } else {
            file = new File(plugin.getDataFolder(), fileName);
        }

        if (!file.exists()) {
            if (newFile) {
                try {
                    file.createNewFile();
                } catch (IOException e) {
                    throw new IllegalStateException("Could not update " + fileName, e);
                }
            } else {
                String resourcePath = (folderName != null) ? folderName + "/" + fileName : fileName;
                plugin.saveResource(Objects.requireNonNull(resourcePath), false);
            }
        }

        try {
            YamlConfiguration loaded = new YamlConfiguration();
            loaded.load(file);
            fileConfiguration = loaded;
            if (!newFile) {
                updateConfig();
            }
        } catch (InvalidConfigurationException invalid) {
            // Parser messages may include lines containing credentials.
            throw new IllegalStateException("Invalid YAML in " + fileName);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
    }

    public void updateConfig() {
        if (fileName.equalsIgnoreCase("menus.yml")) {
            updateMenusConfig();
            return;
        }
        if (fileName.equalsIgnoreCase("placeholders.yml")) {
            return;
        }

        String resourcePath = (folderName != null) ? folderName + "/" + fileName : fileName;
        try (InputStream resourceStream = plugin.getResource(resourcePath)) {

            if (resourceStream == null)
                return;

            YamlConfiguration jarConfig = YamlConfiguration
                    .loadConfiguration(new InputStreamReader(resourceStream, StandardCharsets.UTF_8));

            boolean changed = false;
            for (String key : jarConfig.getKeys(true)) {
                if (!fileConfiguration.contains(key)) {
                    fileConfiguration.set(key, jarConfig.get(key));
                    changed = true;
                }
            }

            if (changed) {
                saveConfig();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not update " + fileName, e);
        }
    }

    private void updateMenusConfig() {
        String resourcePath = (folderName != null) ? folderName + "/" + fileName : fileName;
        try (InputStream resourceStream = plugin.getResource(resourcePath)) {

            if (resourceStream == null)
                return;

            YamlConfiguration jarConfig = YamlConfiguration
                    .loadConfiguration(new InputStreamReader(resourceStream, StandardCharsets.UTF_8));

            ConfigurationSection jarMenusSection = jarConfig.getConfigurationSection("menus");
            if (jarMenusSection == null)
                return;

            boolean changed = false;
            for (String menuId : jarMenusSection.getKeys(false)) {
                String menuPath = "menus." + menuId;
                if (!fileConfiguration.contains(menuPath)) {
                    fileConfiguration.set(menuPath, jarMenusSection.get(menuId));
                    changed = true;
                }
            }

            if (changed) {
                saveConfig();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not update " + fileName, e);
        }
    }

    public void saveConfig() {
        try {
            java.nio.file.Path original = file.toPath();
            java.nio.file.Path temporary = java.nio.file.Files.createTempFile(original.getParent(), fileName, ".tmp");
            try {
                fileConfiguration.save(temporary.toFile());
                try {
                    java.nio.file.Files.move(temporary, original, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (java.nio.file.AtomicMoveNotSupportedException unavailable) {
                    java.nio.file.Files.move(temporary, original, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                java.nio.file.Files.deleteIfExists(temporary);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not update " + fileName, e);
        }
    }

    public FileConfiguration getConfig() {
        if (fileConfiguration == null) {
            reloadConfig();
        }
        return fileConfiguration;
    }

    public boolean reloadConfig() {
        if (folderName != null) {
            file = new File(plugin.getDataFolder() + File.separator + folderName, fileName);
        } else {
            file = new File(plugin.getDataFolder(), fileName);
        }

        try {
            YamlConfiguration loaded = new YamlConfiguration();
            loaded.load(file);
            fileConfiguration = loaded;
            if (!newFile) updateConfig();
            return true;
        } catch (IOException | InvalidConfigurationException failure) {
            plugin.getLogger().warning("Invalid " + fileName + ". Keeping the previous configuration.");
            return false;
        }
    }
}
