package org.ssnify.fishingbutbetter;

import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.ssnify.fishingbutbetter.baits.BaitManager;
import org.ssnify.fishingbutbetter.baits.BaitType;
import org.ssnify.fishingbutbetter.commands.FishingCommand;
import org.ssnify.fishingbutbetter.gui.GUIListener;
import org.ssnify.fishingbutbetter.hooks.FishingPlaceholders;
import org.ssnify.fishingbutbetter.listeners.FishingListener;
import org.ssnify.fishingbutbetter.managers.ConfigManager;
import org.ssnify.fishingbutbetter.managers.CraftingManager;
import org.ssnify.fishingbutbetter.managers.FishingLevelManager;
import org.ssnify.fishingbutbetter.rods.FishingRodType;
import org.ssnify.fishingbutbetter.seacreature.BossBarManager;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureCombatListener;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureDefinition;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureSpawner;

public class FishingButBetter extends JavaPlugin {

    private static FishingButBetter instance;
    private ConfigManager configManager;
    private FishingLevelManager levelManager;
    private SeaCreatureSpawner seaCreatureSpawner;
    private SeaCreatureCombatListener combatListener;
    private BossBarManager bossBarManager;
    private BaitManager baitManager;
    private CraftingManager craftingManager;

    @Override
    public void onEnable() {
        instance = this;
        this.configManager = new ConfigManager(this);
        SeaCreatureDefinition.loadAll(this.configManager.getSeaCreatureConfig(), this.getLogger());
        FishingRodType.loadAll(this.configManager.getRodsConfig(), this.getLogger());

        this.bossBarManager = new BossBarManager(this);
        this.baitManager = new BaitManager(this);
        this.levelManager = new FishingLevelManager(this);
        this.seaCreatureSpawner = new SeaCreatureSpawner(this);
        this.combatListener = new SeaCreatureCombatListener(this);

        this.craftingManager = new CraftingManager(this);
        this.craftingManager.registerRecipes();

        PluginManager pm = this.getServer().getPluginManager();
        pm.registerEvents(new FishingListener(this), this);
        pm.registerEvents(new GUIListener(this), this);
        pm.registerEvents(this.combatListener, this);

        FishingCommand cmd = new FishingCommand(this);
        if (this.getCommand("fishing") != null) {
            this.getCommand("fishing").setExecutor(cmd);
            this.getCommand("fishing").setTabCompleter(cmd);
        }

        if (pm.isPluginEnabled("PlaceholderAPI")) {
            new FishingPlaceholders(this).register();
            this.getLogger().info("Hooked into PlaceholderAPI!");
        }

        this.getLogger().info("FishingButBetter enabled! " + FishingRodType.getAll().size() + " rods, "
                + SeaCreatureDefinition.getAll().size() + " battle creatures, "
                + BaitType.getAll().size() + " baits loaded.");
    }

    @Override
    public void onDisable() {
        if (this.craftingManager != null) {
            this.craftingManager.unregisterRecipes();
        }
        if (this.combatListener != null) {
            this.combatListener.cancelTasks();
        }
        if (this.bossBarManager != null) {
            this.bossBarManager.cleanup();
        }
        if (this.levelManager != null) {
            this.levelManager.cancelTasks();
            this.levelManager.saveAllData();
        }
        if (this.seaCreatureSpawner != null) {
            this.seaCreatureSpawner.cleanup();
        }
        instance = null;
    }

    public void reload() {
        this.configManager.reload();
        SeaCreatureDefinition.loadAll(this.configManager.getSeaCreatureConfig(), this.getLogger());
        FishingRodType.loadAll(this.configManager.getRodsConfig(), this.getLogger());
        if (this.baitManager != null) {
            this.baitManager.reload();
        }
        if (this.craftingManager != null) {
            this.craftingManager.registerRecipes();
        }
        this.levelManager.reload();
    }

    public static FishingButBetter getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public FishingLevelManager getLevelManager() {
        return this.levelManager;
    }

    public SeaCreatureSpawner getSeaCreatureSpawner() {
        return this.seaCreatureSpawner;
    }

    public SeaCreatureCombatListener getCombatListener() {
        return this.combatListener;
    }

    public BossBarManager getBossBarManager() {
        return this.bossBarManager;
    }

    public BaitManager getBaitManager() {
        return this.baitManager;
    }

    public CraftingManager getCraftingManager() {
        return this.craftingManager;
    }
}
