package org.ssnify.fishingbutbetter.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.FishingLevelManager;
import org.ssnify.fishingbutbetter.rods.FishingRodType;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureDefinition;

public class FishingLevelGUI {

    public static final String TITLE_BASE = "\u00a73\u00a7lFishing Levels";
    public static final String TITLE_PREFIX = "\u00a73\u00a7lFishing Levels";
    public static final String TITLE = "\u00a73\u00a7lFishing Levels";
    private static final int SLOT_HEADER = 4;
    private static final int SLOT_PREV = 45;
    private static final int SLOT_CLOSE = 49;
    private static final int SLOT_NEXT = 53;
    private static final int CONTENT_START = 9;
    private static final int CONTENT_END = 45;
    private static final int LEVELS_PER_PAGE = 36;

    public static void open(Player player) {
        FishingLevelGUI.open(player, 0);
    }

    public static void open(Player player, int page) {
        FishingButBetter plugin = FishingButBetter.getInstance();
        FishingLevelManager lvlMgr = plugin.getLevelManager();
        int maxLevel = lvlMgr.getMaxLevel();
        int totalPages = (int) Math.ceil(maxLevel / 36.0);
        page = Math.max(0, Math.min(page, totalPages - 1));
        int playerLevel = lvlMgr.getLevel(player.getUniqueId());
        int playerXp = lvlMgr.getXp(player.getUniqueId());
        int toNext = lvlMgr.getXpForNextLevel(player.getUniqueId());
        String title = "\u00a73\u00a7lFishing Levels \u00a78(Pg " + (page + 1) + "/" + totalPages + ")";
        Inventory inv = Bukkit.createInventory(null, 54, title);
        ItemStack border = FishingLevelGUI.border();
        for (int i = 0; i < 9; ++i) {
            inv.setItem(i, border);
        }
        for (int i = 45; i < 54; ++i) {
            inv.setItem(i, border);
        }
        inv.setItem(4, FishingLevelGUI.makeHeader(playerLevel, playerXp, toNext, maxLevel));
        int start = page * 36;
        for (int i2 = 0; i2 < 36; ++i2) {
            int lvl = start + 1 + i2;
            if (lvl > maxLevel) {
                break;
            }
            inv.setItem(9 + i2, FishingLevelGUI.makeLevelNode(lvl, playerLevel, plugin));
        }
        if (page > 0) {
            inv.setItem(45, FishingLevelGUI.makeNav("\u00a7c\u25c0 Previous", page - 1));
        }
        inv.setItem(49, FishingLevelGUI.makeClose());
        if (page < totalPages - 1) {
            inv.setItem(53, FishingLevelGUI.makeNav("\u00a7a Next \u25b6", page + 1));
        }
        player.openInventory(inv);
    }

    private static ItemStack makeHeader(int playerLevel, int xp, int toNext, int maxLevel) {
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(FishingLevelGUI.rankColor(playerLevel) + "" + ChatColor.BOLD + "\u2726 Your Fishing Progress");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a77Level: \u00a7b\u00a7l" + playerLevel + " \u00a77/ \u00a7b\u00a7l" + maxLevel);
        lore.add("\u00a77XP: \u00a7a" + FishingLevelGUI.fmt(xp));
        lore.add("\u00a77To next: \u00a7a" + FishingLevelGUI.fmt(toNext) + " XP");
        lore.add("\u00a77Rank: " + FishingLevelGUI.rankLabel(playerLevel));
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a7a\u2714 \u00a77= Completed  \u00a7e\u25b6 \u00a77= Current  \u00a78\u2717 \u00a77= Locked");
        lore.add("\u00a78\u00a7m                      \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeLevelNode(int level, int playerLevel, FishingButBetter plugin) {
        String prefix;
        Material mat;
        boolean current = level == playerLevel;
        boolean done = level < playerLevel;
        if (done) {
            mat = Material.LIME_DYE;
            prefix = "\u00a7a\u2714 ";
        } else if (current) {
            mat = Material.YELLOW_DYE;
            prefix = "\u00a7e\u25b6 ";
        } else {
            mat = Material.GRAY_DYE;
            prefix = "\u00a78\u2717 ";
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(prefix + "\u00a7fLevel \u00a7e" + level);
        List<String> lore = new ArrayList<>();
        int xpReq = plugin.getLevelManager().getXpRequiredForLevel(level);
        lore.add("\u00a77XP Required: \u00a7a" + FishingLevelGUI.fmt(xpReq));
        SeaCreatureDefinition unlockedCreature = FishingLevelGUI.getCreatureUnlockedAt(level);
        if (unlockedCreature != null) {
            lore.add("\u00a78\u00a7m                      \u00a7r");
            lore.add("\u00a77New Creature:");
            lore.add("  " + unlockedCreature.getDisplayName());
            lore.add("  \u00a77HP: \u00a7c" + (int) unlockedCreature.getHealth() + "  \u00a77XP: \u00a7a"
                    + unlockedCreature.getXpReward() + "  " + unlockedCreature.getTierLabel());
            lore.add("  \u00a77Drop: \u00a7b" + FishingLevelGUI.formatMat(unlockedCreature.getDropMaterial().name()));
        }
        FishingRodType unlockedRod = FishingLevelGUI.getRodUnlockedAt(level);
        if (unlockedRod != null) {
            lore.add("\u00a78\u00a7m                      \u00a7r");
            lore.add("\u00a77New Rod:");
            lore.add("  " + unlockedRod.getDisplayName());
            lore.add("  \u00a7b+DC: \u00a7a" + FishingLevelGUI.pct(unlockedRod.getDoubleCatchChance())
                    + " \u00a79+CC: \u00a7a" + FishingLevelGUI.pct(unlockedRod.getCreatureChanceBonus())
                    + " \u00a73+Spd: \u00a7a" + FishingLevelGUI.pct(unlockedRod.getSpeedBonus()));
        }
        if (!lore.isEmpty()) {
            lore.add("\u00a78\u00a7m                      \u00a7r");
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeNav(String name, int targetPage) {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of("\u00a77Page " + (targetPage + 1), "\u00a70page:" + targetPage));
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

    private static ItemStack border() {
        ItemStack item = new ItemStack(Material.BLUE_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }

    private static SeaCreatureDefinition getCreatureUnlockedAt(int level) {
        for (SeaCreatureDefinition def : SeaCreatureDefinition.getAll()) {
            if (def.getMinFishingLevel() != level) {
                continue;
            }
            return def;
        }
        return null;
    }

    private static FishingRodType getRodUnlockedAt(int level) {
        for (FishingRodType rod : FishingRodType.getAll()) {
            if (rod.getMinLevel() != level) {
                continue;
            }
            return rod;
        }
        return null;
    }

    public static ChatColor rankColor(int level) {
        if (level >= 18) {
            return ChatColor.DARK_RED;
        }
        if (level >= 12) {
            return ChatColor.GOLD;
        }
        if (level >= 9) {
            return ChatColor.LIGHT_PURPLE;
        }
        if (level >= 6) {
            return ChatColor.AQUA;
        }
        if (level >= 3) {
            return ChatColor.GREEN;
        }
        return ChatColor.GRAY;
    }

    public static String rankLabel(int level) {
        if (level >= 18) {
            return ChatColor.DARK_RED + "" + ChatColor.BOLD + "Legendary Fisher";
        }
        if (level >= 12) {
            return ChatColor.GOLD + "" + ChatColor.BOLD + "Master Fisher";
        }
        if (level >= 9) {
            return ChatColor.LIGHT_PURPLE + "Expert Fisher";
        }
        if (level >= 6) {
            return ChatColor.AQUA + "Skilled Fisher";
        }
        if (level >= 3) {
            return ChatColor.GREEN + "Apprentice Fisher";
        }
        return ChatColor.GRAY + "Novice Fisher";
    }

    public static String fmt(int value) {
        if (value >= 1000000) {
            return String.format("%.1fM", value / 1000000.0);
        }
        if (value >= 1000) {
            return String.format("%.1fK", value / 1000.0);
        }
        return String.valueOf(value);
    }

    private static String pct(double d) {
        return String.format("%.0f%%", d * 100.0);
    }

    private static String formatMat(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : name.split("_")) {
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }
}
