package org.ssnify.fishingbutbetter.managers;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import org.bukkit.ChatColor;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.ssnify.fishingbutbetter.FishingButBetter;

public class ConfigManager {

    private final FishingButBetter plugin;
    private FileConfiguration mainConfig;
    private FileConfiguration levelsConfig;
    private FileConfiguration seaCreatureConfig;
    private FileConfiguration fishingGuiConfig;
    private FileConfiguration rodsConfig;
    private FileConfiguration baitsConfig;

    public ConfigManager(FishingButBetter plugin) {
        this.plugin = plugin;
        this.load();
    }

    private void load() {
        this.plugin.saveDefaultConfig();
        this.plugin.reloadConfig();
        this.mainConfig = this.plugin.getConfig();
        this.levelsConfig = this.loadFile("levels.yml");
        this.seaCreatureConfig = this.loadFile("seacreatures.yml");
        this.fishingGuiConfig = this.loadFile("fishing-gui.yml");
        this.rodsConfig = this.loadFile("rods.yml");
        this.baitsConfig = this.loadFile("baits.yml");
    }

    private FileConfiguration loadFile(String name) {
        File file = new File(this.plugin.getDataFolder(), name);
        if (!file.exists()) {
            this.plugin.saveResource(name, false);
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        InputStream def = this.plugin.getResource(name);
        if (def != null) {
            cfg.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(def, StandardCharsets.UTF_8)));
        }
        return cfg;
    }

    public void reload() {
        this.load();
    }

    public FileConfiguration getMainConfig() {
        return this.mainConfig;
    }

    public FileConfiguration getLevelsConfig() {
        return this.levelsConfig;
    }

    public FileConfiguration getSeaCreatureConfig() {
        return this.seaCreatureConfig;
    }

    public FileConfiguration getFishingGuiConfig() {
        return this.fishingGuiConfig;
    }

    public FileConfiguration getRodsConfig() {
        return this.rodsConfig;
    }

    public FileConfiguration getBaitsConfig() {
        return this.baitsConfig;
    }

    public String getMessage(String key) {
        String prefix = ConfigManager.colorize(this.mainConfig.getString("messages.prefix", "&8[&bFBB&8]"));
        String raw = this.mainConfig.getString("messages." + key, "&cMissing message: " + key);
        return prefix + " " + ConfigManager.colorize(raw);
    }

    public String getRawMessage(String key) {
        return ConfigManager.colorize(this.mainConfig.getString("messages." + key, "&cMissing message: " + key));
    }

    public static String colorize(String s) {
        if (s == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
