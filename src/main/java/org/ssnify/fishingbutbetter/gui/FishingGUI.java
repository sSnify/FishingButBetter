package org.ssnify.fishingbutbetter.gui;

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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FishingGUI {

    public static final String TITLE = "§3§l✦ Fishing Menu ✦";

    public static final int SLOT_LEVEL     = 10;
    public static final int SLOT_ROD       = 11;
    public static final int SLOT_CREATURES = 13;
    public static final int SLOT_LB        = 15;
    public static final int SLOT_CLOSE     = 18;
    public static final int SLOT_GUIDE     = 26;

    private final FishingButBetter plugin;

    public FishingGUI(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);

        ItemStack border = named(new ItemStack(Material.GRAY_STAINED_GLASS_PANE), " ");
        for (int i = 0; i < 27; i++) inv.setItem(i, border);

        FishingLevelManager lvl = plugin.getLevelManager();
        UUID uuid  = player.getUniqueId();
        int level  = lvl.getLevel(uuid);
        int xp     = lvl.getXp(uuid);
        int toNext = lvl.getXpForNextLevel(uuid);
        int maxLvl = lvl.getMaxLevel();

        inv.setItem(SLOT_LEVEL,     makeLevelItem(level, xp, toNext, maxLvl));
        inv.setItem(SLOT_ROD,       makeRodItem(player));
        inv.setItem(SLOT_CREATURES, makeCreaturesButton());
        inv.setItem(SLOT_LB,        makeLeaderboard());
        inv.setItem(SLOT_CLOSE,     makeClose());
        inv.setItem(SLOT_GUIDE,     makeGuideButton());

        player.openInventory(inv);
    }

    // ── Item builders ────

    private ItemStack makeLevelItem(int level, int xp, int toNext, int maxLevel) {
        ItemStack item = new ItemStack(Material.EXPERIENCE_BOTTLE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(rankColor(level) + "" + ChatColor.BOLD + "✦ Fishing Level " + level);
        List<String> lore = new ArrayList<>();
        lore.add("§8§m                    §r");
        lore.add("§7Level: §b" + level + " §7/ §b" + maxLevel);
        lore.add("§7Total XP: §a" + fmt(xp));
        if (level < maxLevel) lore.add("§7XP to next: §a" + fmt(toNext));
        else lore.add("§6§l  ★ MAX LEVEL REACHED ★");
        lore.add("§7Rank: " + rankLabel(level));
        lore.add("§8§m                    §r");
        lore.add("§eClick to view level progress");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeRodItem(Player player) {
        FishingRodType rodType = FishingRodType.fromItem(player.getInventory().getItemInMainHand());
        ItemStack item = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = item.getItemMeta();
        if (rodType != null) {
            meta.setDisplayName(rodType.getDisplayName());
            List<String> lore = new ArrayList<>();
            lore.add("§8§m                    §r");
            lore.add("§7Double Catch:    §a+" + pct(rodType.getDoubleCatchChance()));
            lore.add("§7Creature Chance: §a+" + pct(rodType.getCreatureChanceBonus()));
            lore.add("§7Faster Speed:    §a+" + pct(rodType.getSpeedBonus()));
            lore.add("§8§m                    §r");
            meta.setLore(lore);
        } else {
            meta.setDisplayName("§7§lVanilla Rod");
            meta.setLore(List.of("§8No bonuses.", "§7Equip a rod!"));
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeCreaturesButton() {
        ItemStack item = new ItemStack(Material.TROPICAL_FISH);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§b§l✦ Sea Creature Guide");
        meta.setLore(List.of("§7Browse all sea creatures", "§eClick to open"));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeLeaderboard() {
        var lb = plugin.getLevelManager().getLeaderboard();
        ItemStack item = new ItemStack(Material.GOLD_INGOT);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6§l✦ Top Fishers");
        List<String> lore = new ArrayList<>();
        String[] medals = {"§6#1","§7#2","§c#3","§e#4","§e#5"};
        for (int i = 0; i < Math.min(5, lb.size()); i++) {
            Map.Entry<UUID, Integer> e = lb.get(i);
            var op = Bukkit.getOfflinePlayer(e.getKey());
            String name = op.getName() != null ? op.getName() : "???";
            int lvl = plugin.getLevelManager().getLevel(e.getKey());
            lore.add(medals[i] + " §b" + name + " §7| Lv §e" + lvl);
        }
        if (lb.isEmpty()) lore.add("§7No data yet.");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeClose() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c§lClose");
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack makeGuideButton() {
        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e§l✦ Fishing Guide");
        List<String> lore = new ArrayList<>();
        lore.add("§8§m                    §r");
        lore.add("§7Everything you need to know");
        lore.add("§7about fishing, creatures,");
        lore.add("§7rods, items and dangers.");
        lore.add("§8§m                    §r");
        lore.add("§eClick to open");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    // ── Helpers ──────

    private static ItemStack named(ItemStack item, String name) {
        ItemMeta m = item.getItemMeta();
        if (m != null) { m.setDisplayName(name); item.setItemMeta(m); }
        return item;
    }

    public static ChatColor rankColor(int level) {
        if (level >= 18) return ChatColor.DARK_RED;
        if (level >= 15) return ChatColor.GOLD;
        if (level >= 12) return ChatColor.LIGHT_PURPLE;
        if (level >= 9)  return ChatColor.AQUA;
        if (level >= 6)  return ChatColor.GREEN;
        if (level >= 3)  return ChatColor.YELLOW;
        return ChatColor.GRAY;
    }

    public static String rankLabel(int level) {
        if (level >= 18) return "§4§lLegendary Fisher";
        if (level >= 15) return "§6§lMaster Fisher";
        if (level >= 12) return "§5Expert Fisher";
        if (level >= 9)  return "§bSkilled Fisher";
        if (level >= 6)  return "§aApprentice Fisher";
        return "§7Novice Fisher";
    }

    static String fmt(int v) {
        if (v >= 1_000_000) return String.format("%.1fM", v / 1_000_000.0);
        if (v >= 1_000)     return String.format("%.1fK", v / 1_000.0);
        return String.valueOf(v);
    }

    static String pct(double d) { return String.format("%.0f%%", d * 100); }
}