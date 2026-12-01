package org.ssnify.fishingbutbetter.seacreature;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.ConfigManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BossBarManager {

    private final FishingButBetter plugin;
    private final Map<UUID, BossBar> activeBars = new HashMap<>();

    public BossBarManager(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    public void createBossBar(LivingEntity entity, SeaCreatureDefinition def, Player summoner) {
        boolean enabled = plugin.getConfigManager().getMainConfig().getBoolean("bossbar.enabled", true);
        if (!enabled) {
            return;
        }
        int minTier = plugin.getConfigManager().getMainConfig().getInt("bossbar.min-tier", 2);
        if (def.getTier() < minTier) {
            return;
        }

        UUID entityId = entity.getUniqueId();
        removeBossBar(entityId);

        BarColor color = switch (def.getTier()) {
            case 1 -> BarColor.BLUE;
            case 2 -> BarColor.YELLOW;
            default -> BarColor.RED;
        };

        String title = formatTitle(entity, def);
        BossBar bar = Bukkit.createBossBar(title, color, BarStyle.SOLID);
        bar.setProgress(1.0);

        if (summoner != null && summoner.isOnline()) {
            bar.addPlayer(summoner);
        }

        updateNearbyPlayers(bar, entity.getLocation());
        activeBars.put(entityId, bar);
    }

    public void updateBossBar(LivingEntity entity, SeaCreatureDefinition def) {
        BossBar bar = activeBars.get(entity.getUniqueId());
        if (bar == null) {
            return;
        }

        double maxHealth = def.getHealth();
        AttributeInstance maxHealthAttr = entity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealthAttr != null && maxHealthAttr.getValue() > 0) {
            maxHealth = maxHealthAttr.getValue();
        }

        double currentHealth = Math.max(0.0, entity.getHealth());
        double progress = Math.max(0.0, Math.min(1.0, currentHealth / maxHealth));

        bar.setProgress(progress);
        bar.setTitle(formatTitle(entity, def));
        updateNearbyPlayers(bar, entity.getLocation());
    }

    public void removeBossBar(UUID entityId) {
        BossBar bar = activeBars.remove(entityId);
        if (bar != null) {
            bar.removeAll();
        }
    }

    public void cleanup() {
        activeBars.values().forEach(BossBar::removeAll);
        activeBars.clear();
    }

    private void updateNearbyPlayers(BossBar bar, Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return;
        }
        loc.getWorld().getNearbyEntities(loc, 40.0, 40.0, 40.0).forEach(e -> {
            if (e instanceof Player p && !bar.getPlayers().contains(p)) {
                bar.addPlayer(p);
            }
        });
    }

    private String formatTitle(LivingEntity entity, SeaCreatureDefinition def) {
        int currentHp = (int) Math.ceil(entity.getHealth());
        int maxHp = (int) def.getHealth();
        return ConfigManager.colorize(def.getTierDef().getColor() + def.getDisplayName()
                + " &8[&c" + currentHp + "&7/&c" + maxHp + " HP&8]");
    }
}
