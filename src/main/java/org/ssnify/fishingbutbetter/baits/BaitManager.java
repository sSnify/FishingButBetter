package org.ssnify.fishingbutbetter.baits;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ssnify.fishingbutbetter.FishingButBetter;

public class BaitManager {

    private final FishingButBetter plugin;

    public BaitManager(FishingButBetter plugin) {
        this.plugin = plugin;
        this.reload();
    }

    public void reload() {
        BaitType.loadAll(this.plugin.getConfigManager().getBaitsConfig(), this.plugin.getLogger());
    }

    public BaitType getActiveBait(Player player) {
        if (player == null) {
            return null;
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        BaitType bait = BaitType.fromItem(offhand);
        if (bait != null) {
            return bait;
        }
        return null;
    }

    public boolean consumeBait(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        BaitType bait = BaitType.fromItem(offhand);
        if (bait != null) {
            int amount = offhand.getAmount();
            if (amount <= 1) {
                player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
            } else {
                offhand.setAmount(amount - 1);
            }
            return true;
        }
        return false;
    }
}
