package org.ssnify.fishingbutbetter.managers;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.ssnify.fishingbutbetter.FishingButBetter;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

public class FishingLevelManager {

    private final FishingButBetter plugin;
    private final Map<UUID, Integer> xpMap       = new HashMap<>();
    private final Map<UUID, Integer> levelCache  = new HashMap<>();
    private final TreeMap<Integer, Integer> levelThresholds = new TreeMap<>();
    private final Map<Integer, String>          levelMessages = new HashMap<>();
    private final Map<Integer, List<String>>    levelCommands = new HashMap<>();
    private int maxLevel;
    private File dataFile;
    private YamlConfiguration dataConfig;
    private final java.util.concurrent.atomic.AtomicBoolean dirty = new java.util.concurrent.atomic.AtomicBoolean(false);
    private org.bukkit.scheduler.BukkitTask autoSaveTask;

    public FishingLevelManager(FishingButBetter plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
        }
        levelThresholds.clear();
        levelMessages.clear();
        levelCommands.clear();
        xpMap.clear();
        levelCache.clear();

        FileConfiguration lvlCfg = plugin.getConfigManager().getLevelsConfig();
        maxLevel = lvlCfg.getInt("levels.max-level", 20);

        var levelsSection = lvlCfg.getConfigurationSection("levels");
        if (levelsSection != null) {
            for (String key : levelsSection.getKeys(false)) {
                int lvl;
                try { lvl = Integer.parseInt(key); } catch (NumberFormatException e) { continue; }
                int xpRequired = levelsSection.getInt(key + ".xp-required", 0);
                levelThresholds.put(lvl, xpRequired);
                String msg = levelsSection.getString(key + ".message");
                if (msg != null) levelMessages.put(lvl, msg);
                List<String> cmds = levelsSection.getStringList(key + ".commands");
                if (!cmds.isEmpty()) levelCommands.put(lvl, cmds);
            }
        }

        loadPlayerData();

        int saveIntervalMins = plugin.getConfigManager().getMainConfig().getInt("auto-save-interval-minutes", 5);
        long ticks = Math.max(1200L, saveIntervalMins * 60L * 20L);
        autoSaveTask = Bukkit.getScheduler().runTaskTimer(plugin, this::saveAllDataAsync, ticks, ticks);
    }

    private void loadPlayerData() {
        dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        if (!dataFile.exists()) {
            try { dataFile.createNewFile(); } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create playerdata.yml", e);
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        for (String uuidStr : dataConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                int xp = dataConfig.getInt(uuidStr + ".xp", 0);
                xpMap.put(uuid, xp);
                levelCache.put(uuid, calculateLevel(xp));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void markDirty() {
        dirty.set(true);
    }

    public void saveAllDataAsync() {
        if (!dirty.getAndSet(false)) {
            return;
        }
        final Map<UUID, Integer> xpSnapshot = new HashMap<>(xpMap);
        final Map<UUID, Integer> levelSnapshot = new HashMap<>(levelCache);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (dataFile) {
                xpSnapshot.forEach((uuid, xp) -> {
                    String path = uuid.toString();
                    dataConfig.set(path + ".xp", xp);
                    dataConfig.set(path + ".level", levelSnapshot.getOrDefault(uuid, 1));
                });
                try {
                    dataConfig.save(dataFile);
                } catch (IOException e) {
                    plugin.getLogger().warning("Failed to async save playerdata.yml: " + e.getMessage());
                }
            }
        });
    }

    public void saveAllData() {
        dirty.set(false);
        synchronized (dataFile) {
            xpMap.forEach((uuid, xp) -> {
                String path = uuid.toString();
                dataConfig.set(path + ".xp", xp);
                dataConfig.set(path + ".level", levelCache.getOrDefault(uuid, 1));
            });
            try {
                dataConfig.save(dataFile);
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to save playerdata.yml: " + e.getMessage());
            }
        }
    }

    public void savePlayerData(UUID uuid) {
        int xp = getXp(uuid);
        int level = getLevel(uuid);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (dataFile) {
                String path = uuid.toString();
                dataConfig.set(path + ".xp", xp);
                dataConfig.set(path + ".level", level);
                try {
                    dataConfig.save(dataFile);
                } catch (IOException e) {
                    plugin.getLogger().warning("Failed to save data for " + uuid + ": " + e.getMessage());
                }
            }
        });
    }

    public void cancelTasks() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel();
            autoSaveTask = null;
        }
    }

    public void addXp(UUID uuid, int amount) {
        int current = xpMap.getOrDefault(uuid, 0);
        int newXp = current + amount;
        xpMap.put(uuid, newXp);
        int oldLevel = levelCache.getOrDefault(uuid, 1);
        int newLevel = calculateLevel(newXp);
        levelCache.put(uuid, newLevel);
        if (newLevel > oldLevel) {
            for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
                onLevelUp(uuid, lvl);
            }
        }
        markDirty();
    }

    public void removeXp(UUID uuid, int amount) {
        int current = xpMap.getOrDefault(uuid, 0);
        int newXp = Math.max(0, current - amount);
        xpMap.put(uuid, newXp);
        levelCache.put(uuid, calculateLevel(newXp));
        markDirty();
    }

    public void setLevel(UUID uuid, int level) {
        level = Math.max(1, Math.min(level, maxLevel));
        int xpNeeded = getXpRequiredForLevel(level);
        xpMap.put(uuid, xpNeeded);
        levelCache.put(uuid, level);
        markDirty();
    }

    public void addLevels(UUID uuid, int amount) {
        int oldLevel = getLevel(uuid);
        int newLevel = Math.max(1, Math.min(oldLevel + amount, maxLevel));
        setLevel(uuid, newLevel);
        if (newLevel > oldLevel) {
            for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
                onLevelUp(uuid, lvl);
            }
        }
    }

    public void removeLevels(UUID uuid, int amount) {
        setLevel(uuid, getLevel(uuid) - amount);
    }

    private void onLevelUp(UUID uuid, int newLevel) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return;

        String msg = levelMessages.getOrDefault(newLevel,
                "&e[FBB] You reached fishing level {level}!");
        player.sendMessage(ConfigManager.colorize(msg.replace("{level}", String.valueOf(newLevel))));

        List<String> cmds = levelCommands.getOrDefault(newLevel, Collections.emptyList());
        for (String cmd : cmds) {
            String parsed = cmd.replace("{player}", player.getName())
                              .replace("{level}", String.valueOf(newLevel));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }

    private int calculateLevel(int xp) {
        int level = 1;
        for (Map.Entry<Integer, Integer> entry : levelThresholds.entrySet()) {
            if (xp >= entry.getValue()) level = Math.max(level, entry.getKey());
        }
        return Math.min(level, maxLevel);
    }

    public int getLevel(UUID uuid)   { return levelCache.getOrDefault(uuid, 1); }
    public int getXp(UUID uuid)      { return xpMap.getOrDefault(uuid, 0); }
    public int getMaxLevel()         { return maxLevel; }

    public int getXpForNextLevel(UUID uuid) {
        int level = getLevel(uuid);
        if (level >= maxLevel) return 0;
        return getXpRequiredForLevel(level + 1) - getXp(uuid);
    }

    public int getXpRequiredForLevel(int level) {
        return levelThresholds.getOrDefault(level, 0);
    }

    public List<Map.Entry<UUID, Integer>> getLeaderboard() {
        List<Map.Entry<UUID, Integer>> entries = new ArrayList<>(xpMap.entrySet());
        entries.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return entries;
    }
}
