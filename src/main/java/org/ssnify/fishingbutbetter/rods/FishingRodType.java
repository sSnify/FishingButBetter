package org.ssnify.fishingbutbetter.rods;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.ConfigManager;

/**
 * A custom fishing rod, fully defined by rods.yml. Replaces what used to
 * be a hardcoded enum with exactly 6 constants - the list is now whatever
 * is in the config, in whatever order it's listed, with whatever stats,
 * material, and enchantments you give it.
 */
public class FishingRodType {

    private static final Map<String, FishingRodType> BY_ID = new LinkedHashMap<>();
    private static final List<FishingRodType> ORDERED = new ArrayList<>();

    private final String id;
    private final String displayName;
    private final String description;
    private final String tierLabel;
    private final Material material;
    private final boolean unbreakable;
    private final boolean hideFlags;
    private final int minLevel;
    private final double doubleCatchChance;
    private final double creatureChanceBonus;
    private final double speedBonus;
    private final List<EnchantEntry> enchantments;
    private final List<String> recipeShape;
    private final Map<Character, Material> recipeIngredients;

    private FishingRodType(String id, String displayName, String description, String tierLabel, Material material,
                            boolean unbreakable, boolean hideFlags, int minLevel, double doubleCatchChance,
                            double creatureChanceBonus, double speedBonus, List<EnchantEntry> enchantments,
                            List<String> recipeShape, Map<Character, Material> recipeIngredients) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.tierLabel = tierLabel;
        this.material = material;
        this.unbreakable = unbreakable;
        this.hideFlags = hideFlags;
        this.minLevel = minLevel;
        this.doubleCatchChance = doubleCatchChance;
        this.creatureChanceBonus = creatureChanceBonus;
        this.speedBonus = speedBonus;
        this.enchantments = enchantments;
        this.recipeShape = recipeShape;
        this.recipeIngredients = recipeIngredients;
    }

    // ── getters ─────────────────────────────────────────────

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getTierLabel() {
        return tierLabel;
    }

    public double getDoubleCatchChance() {
        return doubleCatchChance;
    }

    public double getCreatureChanceBonus() {
        return creatureChanceBonus;
    }

    public double getSpeedBonus() {
        return speedBonus;
    }

    public int getMinLevel() {
        return minLevel;
    }

    public List<String> getRecipeShape() {
        return recipeShape;
    }

    public Map<Character, Material> getRecipeIngredients() {
        return recipeIngredients;
    }

    // ── behaviour ───────────────────────────────────────────

    public ItemStack build() {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.setDisplayName(displayName);
        meta.setUnbreakable(unbreakable);
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add(description);
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a7b\u2726 Double Catch:    \u00a7a+" + pct(doubleCatchChance));
        lore.add("\u00a79\u2726 Creature Chance: \u00a7a+" + pct(creatureChanceBonus));
        lore.add("\u00a73\u2726 Fishing Speed:   \u00a7a+" + pct(speedBonus));
        lore.add("\u00a78\u00a7m                      \u00a7r");
        lore.add("\u00a77Required Level: \u00a7e" + minLevel);
        lore.add("\u00a77Tier: " + tierLabel);
        lore.add("\u00a78\u00a7m                      \u00a7r");
        meta.setLore(lore);

        for (EnchantEntry e : enchantments) {
            meta.addEnchant(e.enchantment, e.level, true);
        }
        if (hideFlags) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);
        }

        NamespacedKey key = new NamespacedKey(FishingButBetter.getInstance(), "rod_id");
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    // ── lookup ──────────────────────────────────────────────

    public static FishingRodType fromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return null;
        }
        NamespacedKey key = new NamespacedKey(FishingButBetter.getInstance(), "rod_id");
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        if (!pdc.has(key, PersistentDataType.STRING)) {
            return null;
        }
        String storedId = pdc.get(key, PersistentDataType.STRING);
        return BY_ID.get(storedId == null ? "" : storedId.toLowerCase());
    }

    public static FishingRodType fromPlayer(Player player) {
        FishingRodType rod = fromItem(player.getInventory().getItemInMainHand());
        if (rod == null) {
            rod = fromItem(player.getInventory().getItemInOffHand());
        }
        return rod;
    }

    public static List<FishingRodType> getAll() {
        return Collections.unmodifiableList(ORDERED);
    }

    public static Optional<FishingRodType> getById(String id) {
        return Optional.ofNullable(BY_ID.get(id == null ? "" : id.toLowerCase()));
    }

    // ── registry / loading ─────────────────────────────────

    /**
     * (Re)loads every rod from rods.yml. Malformed entries are skipped
     * with a warning instead of aborting the whole load.
     */
    public static void loadAll(FileConfiguration cfg, Logger logger) {
        BY_ID.clear();
        ORDERED.clear();

        List<?> rods = cfg.getList("rods");
        if (rods == null) {
            logger.warning("[FishingButBetter] rods.yml has no 'rods' list. No custom rods loaded.");
            return;
        }

        int index = 0;
        for (Object raw : rods) {
            index++;
            if (!(raw instanceof Map)) {
                logger.warning("[FishingButBetter] rods.yml: entry #" + index + " is not a valid map, skipping.");
                continue;
            }
            try {
                FishingRodType rod = parseRod((Map<?, ?>) raw, logger);
                if (rod == null) {
                    continue;
                }
                if (BY_ID.containsKey(rod.id.toLowerCase())) {
                    logger.warning("[FishingButBetter] rods.yml: duplicate id '" + rod.id + "', keeping the first one.");
                    continue;
                }
                BY_ID.put(rod.id.toLowerCase(), rod);
                ORDERED.add(rod);
            } catch (Exception e) {
                logger.warning("[FishingButBetter] rods.yml: failed to parse entry #" + index + " (" + e.getMessage() + "), skipping.");
            }
        }

        ORDERED.sort(java.util.Comparator.comparingInt(FishingRodType::getMinLevel));
        logger.info("[FishingButBetter] Loaded " + ORDERED.size() + " fishing rod(s).");
    }

    @SuppressWarnings("unchecked")
    private static FishingRodType parseRod(Map<?, ?> raw, Logger logger) {
        Map<String, Object> m = (Map<String, Object>) raw;

        String id = str(m, "id", null);
        if (id == null || id.isBlank()) {
            logger.warning("[FishingButBetter] rods.yml: entry missing 'id', skipping.");
            return null;
        }

        String displayName = ConfigManager.colorize(str(m, "display-name", id));
        String description = ConfigManager.colorize(str(m, "description", ""));
        String tierLabel = ConfigManager.colorize(str(m, "tier-label", "&7Common"));
        Material material = parseMaterial(str(m, "material", "FISHING_ROD"), logger, id);
        boolean unbreakable = bool(m, "unbreakable", true);
        boolean hideFlags = bool(m, "hide-flags", true);
        int minLevel = num(m, "min-level", 1).intValue();
        double doubleCatchChance = num(m, "double-catch-chance", 0.0).doubleValue();
        double creatureChanceBonus = num(m, "creature-chance-bonus", 0.0).doubleValue();
        double speedBonus = num(m, "speed-bonus", 0.0).doubleValue();

        List<EnchantEntry> enchantments = new ArrayList<>();
        Object enchObj = m.get("enchantments");
        if (enchObj instanceof List) {
            for (Object eo : (List<?>) enchObj) {
                if (!(eo instanceof Map)) {
                    continue;
                }
                Map<String, Object> e = (Map<String, Object>) eo;
                int level = num(e, "level", 0).intValue();
                if (level <= 0) {
                    continue;
                }
                Enchantment ench = parseEnchantment(str(e, "type", ""));
                if (ench == null) {
                    logger.warning("[FishingButBetter] rods.yml: '" + id + "' has an unknown enchantment type, skipping that entry.");
                    continue;
                }
                enchantments.add(new EnchantEntry(ench, level));
            }
        }

        List<String> recipeShape = new ArrayList<>();
        Map<Character, Material> recipeIngredients = new HashMap<>();
        Object recipeObj = m.get("recipe");
        if (recipeObj instanceof Map<?, ?> recMap) {
            if (recMap.get("shape") instanceof List<?> sList) {
                for (Object s : sList) {
                    recipeShape.add(String.valueOf(s));
                }
            }
            if (recMap.get("ingredients") instanceof Map<?, ?> ingMap) {
                for (Map.Entry<?, ?> entry : ingMap.entrySet()) {
                    String k = String.valueOf(entry.getKey());
                    if (!k.isEmpty()) {
                        Material mat = parseMaterial(String.valueOf(entry.getValue()), logger, id);
                        if (mat != null) {
                            recipeIngredients.put(k.charAt(0), mat);
                        }
                    }
                }
            }
        }

        return new FishingRodType(id, displayName, description, tierLabel, material, unbreakable, hideFlags,
                minLevel, doubleCatchChance, creatureChanceBonus, speedBonus, enchantments,
                recipeShape, recipeIngredients);
    }

    private static String str(Map<?, ?> m, String key, String def) {
        Object v = m.get(key);
        return v == null ? def : String.valueOf(v);
    }

    private static boolean bool(Map<?, ?> m, String key, boolean def) {
        Object v = m.get(key);
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        if (v != null) {
            return Boolean.parseBoolean(String.valueOf(v));
        }
        return def;
    }

    private static Number num(Map<?, ?> m, String key, Number def) {
        Object v = m.get(key);
        if (v instanceof Number) {
            return (Number) v;
        }
        if (v != null) {
            try {
                return Double.parseDouble(String.valueOf(v));
            } catch (NumberFormatException ignored) {
            }
        }
        return def;
    }

    private static Material parseMaterial(String value, Logger logger, String rodId) {
        try {
            return Material.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            logger.warning("[FishingButBetter] rods.yml: '" + rodId + "' has invalid material '" + value + "', using FISHING_ROD.");
            return Material.FISHING_ROD;
        }
    }

    private static Enchantment parseEnchantment(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name.trim().toLowerCase()));
            if (ench != null) {
                return ench;
            }
        } catch (Exception ignored) {
        }
        return Enchantment.getByName(name.trim().toUpperCase());
    }

    private static String pct(double d) {
        return String.format("%.0f%%", d * 100.0);
    }

    private static class EnchantEntry {
        final Enchantment enchantment;
        final int level;

        EnchantEntry(Enchantment enchantment, int level) {
            this.enchantment = enchantment;
            this.level = level;
        }
    }
}
