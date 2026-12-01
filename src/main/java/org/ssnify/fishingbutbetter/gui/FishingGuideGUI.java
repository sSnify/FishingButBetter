package org.ssnify.fishingbutbetter.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.FishingLevelManager;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureDefinition;

public class FishingGuideGUI {

    public static final String TITLE = "\u00a7e\u00a7l\u2726 Fishing Guide \u2726";
    public static final int SLOT_HOW_IT_WORKS = 10;
    public static final int SLOT_COMBAT = 11;
    public static final int SLOT_RODS = 12;
    public static final int SLOT_CREATURES = 13;
    public static final int SLOT_BACK = 18;
    public static final int SLOT_CLOSE = 26;

    public static void open(Player player) {
        FishingButBetter plugin = FishingButBetter.getInstance();
        FishingLevelManager lvl = plugin.getLevelManager();
        int level = lvl.getLevel(player.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        ItemStack border = FishingGuideGUI.border();
        for (int i = 0; i < 27; ++i) {
            inv.setItem(i, border);
        }
        inv.setItem(10, FishingGuideGUI.makeHowItWorks());
        inv.setItem(11, FishingGuideGUI.makeCombat(level));
        inv.setItem(12, FishingGuideGUI.makeRods());
        inv.setItem(13, FishingGuideGUI.makeCreatures());
        inv.setItem(18, FishingGuideGUI.makeBack());
        inv.setItem(26, FishingGuideGUI.makeClose());
        player.openInventory(inv);
    }

    private static ItemStack makeHowItWorks() {
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a7f\u00a7l\u270e How Fishing Works");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                        \u00a7r");
        lore.add("\u00a77Cast your fishing rod in any");
        lore.add("\u00a77water body on your island.");
        lore.add(" ");
        lore.add("\u00a77Each successful catch gives");
        lore.add("\u00a77you \u00a7eFishing XP\u00a77. As you level");
        lore.add("\u00a77up, stronger sea creatures");
        lore.add("\u00a77become available.");
        lore.add(" ");
        lore.add("\u00a77Sea creatures spawn at your");
        lore.add("\u00a77location when hooked. \u00a7cEngage");
        lore.add("\u00a7cthem immediately \u00a77they escape");
        lore.add("\u00a77after \u00a7c60 seconds \u00a77if ignored.");
        lore.add(" ");
        lore.add("\u00a77Killing creatures rewards");
        lore.add("\u00a77bonus XP and item drops.");
        lore.add("\u00a78\u00a7m                        \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeCombat(int playerLevel) {
        double dmgBonus = playerLevel * 2.0;
        double dmgReduction = Math.min(40.0, playerLevel * 1.0);
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a7c\u00a7l\u270e Combat Scaling");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                        \u00a7r");
        lore.add("\u00a77Your fishing level directly");
        lore.add("\u00a77affects combat with sea");
        lore.add("\u00a77creatures.");
        lore.add(" ");
        lore.add("\u00a7b\u00a7lDamage Dealt:");
        lore.add("\u00a77Each level adds \u00a7a+2%\u00a77 damage");
        lore.add("\u00a77against sea creatures.");
        lore.add("\u00a77Higher tier creatures have");
        lore.add("\u00a77more HP and hit harder.");
        lore.add(" ");
        lore.add("\u00a7b\u00a7lDamage Received:");
        lore.add("\u00a77Each level reduces damage");
        lore.add("\u00a77taken by \u00a7a1%\u00a77, capped at \u00a7a40%\u00a77.");
        lore.add(" ");
        lore.add("\u00a7e\u00a7lYour Current Bonuses:");
        lore.add("\u00a77 \u25b8 Damage Dealt: \u00a7a+" + (int) dmgBonus + "%");
        lore.add("\u00a77 \u25b8 Damage Taken: \u00a7a-" + (int) dmgReduction + "%");
        lore.add("\u00a78\u00a7m                        \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeRods() {
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a76\u00a7l\u270e Custom Rods");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                        \u00a7r");
        lore.add("\u00a77Custom rods can be crafted");
        lore.add("\u00a77using sea creature drops!");
        lore.add("\u00a77Each rod has 3 bonuses:");
        lore.add(" ");
        lore.add("\u00a7b\u2726 Double Catch");
        lore.add("\u00a77Chance for double fish/loot");
        lore.add("\u00a77or a second sea creature.");
        lore.add(" ");
        lore.add("\u00a79\u2726 Creature Chance");
        lore.add("\u00a77Increases the probability of");
        lore.add("\u00a77a sea creature spawning on");
        lore.add("\u00a77each cast.");
        lore.add(" ");
        lore.add("\u00a73\u2726 Fishing Speed");
        lore.add("\u00a77Reduces hook wait time,");
        lore.add("\u00a77getting bites faster.");
        lore.add("\u00a78\u00a7m                        \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeCreatures() {
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a75\u00a7l\u270e Sea Creatures");
        List<String> lore = new ArrayList<>();
        int creatureCount = SeaCreatureDefinition.getAll().size();
        int tierCount = SeaCreatureDefinition.getTierCount();
        lore.add("\u00a78\u00a7m                        \u00a7r");
        lore.add("\u00a77There are \u00a7b" + creatureCount + " sea creatures \u00a77across");
        lore.add("\u00a77" + tierCount + " tiers. Higher tiers unlock");
        lore.add("\u00a77at higher fishing levels.");
        lore.add(" ");
        lore.add("\u00a77Killing the creature that");
        lore.add("\u00a77you hooked gives a \u00a7a25%");
        lore.add("\u00a7aXP summoner bonus\u00a77.");
        lore.add(" ");
        lore.add("\u00a77All creatures:");
        for (SeaCreatureDefinition def : SeaCreatureDefinition.getAll()) {
            String dropName = FishingGuideGUI.formatMat(def.getDropMaterial().name());
            lore.add("\u00a77 \u25b8 " + def.getDisplayName() + " \u00a78(Lv \u00a7e" + def.getMinFishingLevel()
                    + "\u00a78) \u00a77\u2014 \u00a7b" + dropName);
        }
        lore.add("\u00a78\u00a7m                        \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeBack() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a77\u25c0 Back");
        meta.setLore(List.of("\u00a77Return to Fishing Menu"));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeClose() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a7c\u00a7lClose");
        item.setItemMeta(meta);
        return item;
    }

    private static String formatMat(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : name.split("_")) {
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }

    private static ItemStack border() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }
}
