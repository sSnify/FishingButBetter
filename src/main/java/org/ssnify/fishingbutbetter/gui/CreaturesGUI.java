package org.ssnify.fishingbutbetter.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.FishingLevelManager;
import org.ssnify.fishingbutbetter.seacreature.HeadTextureUtil;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureDefinition;

public class CreaturesGUI {

    public static final String TITLE_BASE = "\u00a73\u00a7l\u2726 Sea Creature Guide \u2726";
    // Content area: rows 3-5 (slots 18-44), 7 columns per row, border on the rest.
    private static final int[] CONTENT_SLOTS = buildContentSlots();
    private static final int SLOT_PREV = 45;
    private static final int SLOT_CLOSE = 49;
    private static final int SLOT_NEXT = 53;

    private static int[] buildContentSlots() {
        List<Integer> slots = new ArrayList<>();
        for (int row = 2; row <= 4; row++) {
            for (int col = 1; col <= 7; col++) {
                slots.add(row * 9 + col);
            }
        }
        return slots.stream().mapToInt(Integer::intValue).toArray();
    }

    public static void open(Player player) {
        CreaturesGUI.open(player, 0);
    }

    public static void open(Player player, int page) {
        FishingButBetter plugin = FishingButBetter.getInstance();
        FishingLevelManager lvlMgr = plugin.getLevelManager();
        int playerLevel = lvlMgr.getLevel(player.getUniqueId());
        List<SeaCreatureDefinition> all = SeaCreatureDefinition.getAll();
        GuiSettings settings = GuiSettings.load(plugin.getConfigManager().getFishingGuiConfig());

        int perPage = CONTENT_SLOTS.length;
        int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) perPage));
        page = Math.max(0, Math.min(page, totalPages - 1));

        String title = TITLE_BASE + (totalPages > 1 ? " \u00a78(Pg " + (page + 1) + "/" + totalPages + ")" : "");
        Inventory inv = Bukkit.createInventory(null, 54, title);
        ItemStack border = CreaturesGUI.named(new ItemStack(settings.borderMaterial), " ");
        for (int i = 0; i < 54; ++i) {
            inv.setItem(i, border);
        }
        inv.setItem(4, CreaturesGUI.makeHeader(playerLevel, all.size()));

        int start = page * perPage;
        for (int i = 0; i < CONTENT_SLOTS.length && start + i < all.size(); ++i) {
            inv.setItem(CONTENT_SLOTS[i], CreaturesGUI.makeCreatureItem(all.get(start + i), playerLevel, settings, plugin.getLogger()));
        }

        if (page > 0) {
            inv.setItem(SLOT_PREV, CreaturesGUI.makeNav("\u00a7c\u25c0 Previous", page - 1));
        }
        inv.setItem(SLOT_CLOSE, CreaturesGUI.makeClose());
        if (page < totalPages - 1) {
            inv.setItem(SLOT_NEXT, CreaturesGUI.makeNav("\u00a7a Next \u25b6", page + 1));
        }
        player.openInventory(inv);
    }

    private static ItemStack makeCreatureItem(SeaCreatureDefinition def, int playerLevel, GuiSettings settings, Logger logger) {
        boolean unlocked = playerLevel >= def.getMinFishingLevel();

        ItemStack item = null;
        if (unlocked && def.hasHeadTexture()) {
            item = HeadTextureUtil.createHead(def.getHeadTexture(), logger);
        }
        if (item == null) {
            Material mat = unlocked ? settings.unlockedIconMaterial : settings.lockedIconMaterial;
            item = new ItemStack(mat);
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        if (unlocked) {
            meta.setDisplayName(def.getDisplayName());
            List<String> lore = new ArrayList<>();
            lore.add("\u00a78\u00a7m                      \u00a7r");
            lore.add("\u00a77Tier: " + def.getTierLabel());
            lore.add("\u00a77Required Level: \u00a7e" + def.getMinFishingLevel());
            lore.add("\u00a77Health: \u00a7c" + (int) def.getHealth() + " HP");
            lore.add("\u00a77Fishing XP: \u00a7a+" + def.getXpReward());
            if (settings.showDropMaterial) {
                String line = "\u00a77Drop: \u00a77" + CreaturesGUI.formatMat(def.getDropMaterial().name());
                if (settings.showDropAmount) {
                    line += " \u00a77x" + def.getMinDrops()
                            + (def.getMaxDrops() > def.getMinDrops() ? "-" + def.getMaxDrops() : "");
                }
                lore.add(line);
            }
            lore.add("\u00a77Spawn Chance: \u00a7e" + String.format("%.0f%%", def.getCatchChance() * 100.0));
            lore.add("\u00a78\u00a7m                      \u00a7r");
            lore.add("\u00a7a\u2714 Unlocked");
            meta.setLore(lore);
        } else {
            meta.setDisplayName(settings.lockedName);
            List<String> lore = new ArrayList<>();
            lore.add("\u00a78\u00a7m                      \u00a7r");
            for (String line : settings.lockedLore) {
                lore.add(line.replace("{level}", String.valueOf(def.getMinFishingLevel())));
            }
            lore.add("\u00a78\u00a7m                      \u00a7r");
            lore.add("\u00a78\ud83d\udd12 Locked");
            meta.setLore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack makeHeader(int playerLevel, int totalCreatures) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("\u00a7b\u00a7l\u2726 Sea Creature Compendium");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a77Your Level: \u00a7e" + playerLevel);
        lore.add("\u00a77Total Creatures: \u00a7b" + totalCreatures);
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a7a\u25a0 \u00a77= Unlocked   \u00a78\u25a0 \u00a77= Locked");
        lore.add("\u00a78\u00a7m                      \u00a7r");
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

    private static ItemStack named(ItemStack item, String name) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static String formatMat(String name) {
        StringBuilder sb = new StringBuilder();
        for (String part : name.split("_")) {
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }

    /** Parsed settings from fishing-gui.yml's creatures-guide: section, with safe fallbacks. */
    private static class GuiSettings {
        Material borderMaterial = Material.BLUE_STAINED_GLASS_PANE;
        Material unlockedIconMaterial = Material.GREEN_STAINED_GLASS_PANE;
        Material lockedIconMaterial = Material.GRAY_STAINED_GLASS_PANE;
        String lockedName = "\u00a78\u00a7l??? Unknown Creature";
        List<String> lockedLore = List.of("\u00a77Reach \u00a7elevel {level}", "\u00a77to discover this creature.");
        boolean showDropMaterial = true;
        boolean showDropAmount = false;

        static GuiSettings load(FileConfiguration cfg) {
            GuiSettings s = new GuiSettings();
            if (cfg == null) {
                return s;
            }
            org.bukkit.configuration.ConfigurationSection section = cfg.getConfigurationSection("creatures-guide");
            if (section == null) {
                return s;
            }
            s.borderMaterial = matOrDefault(section.getString("border-material", null), s.borderMaterial);
            s.unlockedIconMaterial = matOrDefault(section.getString("unlocked-icon-material", null), s.unlockedIconMaterial);
            s.lockedIconMaterial = matOrDefault(section.getString("locked-icon-material", null), s.lockedIconMaterial);
            s.lockedName = org.ssnify.fishingbutbetter.managers.ConfigManager.colorize(section.getString("locked-name", s.lockedName));
            List<String> lore = section.getStringList("locked-lore");
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>();
                for (String line : lore) {
                    colored.add(org.ssnify.fishingbutbetter.managers.ConfigManager.colorize(line));
                }
                s.lockedLore = colored;
            }
            s.showDropMaterial = section.getBoolean("show-drop-material", s.showDropMaterial);
            s.showDropAmount = section.getBoolean("show-drop-amount", s.showDropAmount);
            return s;
        }

        private static Material matOrDefault(String name, Material def) {
            if (name == null) {
                return def;
            }
            try {
                return Material.valueOf(name.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return def;
            }
        }
    }

}
