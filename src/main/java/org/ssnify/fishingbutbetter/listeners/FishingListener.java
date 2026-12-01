package org.ssnify.fishingbutbetter.listeners;

import java.util.Random;

import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.baits.BaitType;
import org.ssnify.fishingbutbetter.managers.ConfigManager;
import org.ssnify.fishingbutbetter.rods.FishingRodType;

public class FishingListener implements Listener {

    private final FishingButBetter plugin;
    private final Random random = new Random();

    public FishingListener(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFishingCast(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.FISHING) {
            return;
        }
        Player player = e.getPlayer();
        FishingRodType rod = FishingRodType.fromPlayer(player);
        if (rod != null) {
            int playerLevel = this.plugin.getLevelManager().getLevel(player.getUniqueId());
            if (playerLevel < rod.getMinLevel()) {
                e.setCancelled(true);
                player.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &cYou need fishing level &e" + rod.getMinLevel()
                        + " &cto use " + rod.getDisplayName() + "&c."));
                return;
            }
        }

        if (e.getHook() != null) {
            FishHook hook = e.getHook();
            int minTicks = hook.getMinWaitTime();
            int maxTicks = hook.getMaxWaitTime();

            double rodSpeed = rod != null ? rod.getSpeedBonus() : 0.0;
            BaitType bait = this.plugin.getBaitManager().getActiveBait(player);
            double baitSpeed = bait != null ? bait.getSpeedBonus() : 0.0;

            double reduction = Math.min(0.85, rodSpeed + baitSpeed);
            if (reduction > 0) {
                hook.setMinWaitTime(Math.max(1, (int) (minTicks * (1.0 - reduction))));
                hook.setMaxWaitTime(Math.max(2, (int) (maxTicks * (1.0 - reduction))));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFishCaught(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH) {
            return;
        }

        Player player = e.getPlayer();
        FishHook hook = e.getHook();
        FishingRodType rod = FishingRodType.fromPlayer(player);
        BaitType bait = this.plugin.getBaitManager().getActiveBait(player);

        double rodCreatureBonus = rod != null ? rod.getCreatureChanceBonus() : 0.0;
        double baitCreatureBonus = bait != null ? bait.getCreatureChanceBonus() : 0.0;
        double totalCreatureBonus = rodCreatureBonus + baitCreatureBonus;

        if (hook != null && hook.getLocation() != null) {
            this.plugin.getSeaCreatureSpawner().rollForCreature(player, hook.getLocation(), totalCreatureBonus);
        }

        // Double Catch handling
        if (rod != null && this.random.nextDouble() < rod.getDoubleCatchChance()) {
            Entity caught = e.getCaught();
            if (caught instanceof Item caughtItem) {
                ItemStack duplicate = caughtItem.getItemStack().clone();
                player.getInventory().addItem(duplicate);
                player.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &6\u2726 Double Catch! &e(x2 Fish/Loot)"));
            } else if (hook != null && hook.getLocation() != null) {
                this.plugin.getSeaCreatureSpawner().rollForCreature(player, hook.getLocation(), totalCreatureBonus);
                player.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &6\u2726 Double Catch! &e(Extra Creature Roll)"));
            }
        }

        // Calculate and award XP
        int baseXp = this.plugin.getConfigManager().getMainConfig().getInt("levels.base-xp-per-catch", 10);
        double rodPower = rod != null ? rod.getDoubleCatchChance() + rod.getCreatureChanceBonus() + rod.getSpeedBonus() : 0.0;
        int rodBonus = (int) (baseXp * rodPower);
        double xpMultiplier = bait != null ? bait.getXpMultiplier() : 1.0;
        int totalXp = Math.max(1, (int) ((baseXp + rodBonus) * xpMultiplier));

        this.plugin.getLevelManager().addXp(player.getUniqueId(), totalXp);

        // Consume bait if used
        if (bait != null) {
            this.plugin.getBaitManager().consumeBait(player);
        }

        String rodName = rod != null ? " \u00a78(\u00a77" + ChatColor.stripColor(rod.getDisplayName()) + "\u00a78)" : "";
        String baitTag = bait != null ? " \u00a78[\u00a7b" + ChatColor.stripColor(bait.getDisplayName()) + "\u00a78]" : "";
        player.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &7Cast successful! &e+" + totalXp + " XP" + rodName + baitTag));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        this.plugin.getLevelManager().savePlayerData(e.getPlayer().getUniqueId());
    }
}
