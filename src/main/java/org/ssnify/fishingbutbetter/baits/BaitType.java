package org.ssnify.fishingbutbetter.baits;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.ConfigManager;

import java.util.*;
import java.util.logging.Logger;

public class BaitType {

    private static final Map<String, BaitType> BY_ID = new LinkedHashMap<>();
    private static final List<BaitType> ORDERED = new ArrayList<>();

    private final String id;
    private final String displayName;
    private final String description;
    private final Material material;
    private final double creatureChanceBonus;
    private final double speedBonus;
    private final double xpMultiplier;
    private final List<String> recipeShape;
    private final Map<Character, Material> recipeIngredients;

    public BaitType(String id, String displayName, String description, Material material,
                    double creatureChanceBonus, double speedBonus, double xpMultiplier,
                    List<String> recipeShape, Map<Character, Material> recipeIngredients) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.material = material;
        this.creatureChanceBonus = creatureChanceBonus;
        this.speedBonus = speedBonus;
        this.xpMultiplier = xpMultiplier;
        this.recipeShape = recipeShape;
        this.recipeIngredients = recipeIngredients;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public Material getMaterial() {
        return material;
    }

    public double getCreatureChanceBonus() {
        return creatureChanceBonus;
    }

    public double getSpeedBonus() {
        return speedBonus;
    }

    public double getXpMultiplier() {
        return xpMultiplier;
    }

    public List<String> getRecipeShape() {
        return recipeShape;
    }

    public Map<Character, Material> getRecipeIngredients() {
        return recipeIngredients;
    }

    public ItemStack build(int amount) {
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(displayName);
        List<String> lore = new ArrayList<>();
        lore.add("§8§m                      §r");
        lore.add(description);
        lore.add("§8§m                      §r");
        if (speedBonus > 0) {
            lore.add("§3✦ Fishing Speed:   §a+" + String.format("%.0f%%", speedBonus * 100));
        }
        if (creatureChanceBonus > 0) {
            lore.add("§9✦ Creature Chance: §a+" + String.format("%.0f%%", creatureChanceBonus * 100));
        }
        if (xpMultiplier > 1.0) {
            lore.add("§e✦ Bonus XP:        §a+" + String.format("%.0f%%", (xpMultiplier - 1.0) * 100));
        }
        lore.add("§8§m                      §r");
        lore.add("§7Hold in §eOff-Hand §7while fishing.");
        meta.setLore(lore);

        NamespacedKey key = new NamespacedKey(FishingButBetter.getInstance(), "bait_id");
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public static BaitType fromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return null;
        }
        NamespacedKey key = new NamespacedKey(FishingButBetter.getInstance(), "bait_id");
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        if (!pdc.has(key, PersistentDataType.STRING)) {
            return null;
        }
        String storedId = pdc.get(key, PersistentDataType.STRING);
        return BY_ID.get(storedId == null ? "" : storedId.toLowerCase());
    }

    public static List<BaitType> getAll() {
        return Collections.unmodifiableList(ORDERED);
    }

    public static Optional<BaitType> getById(String id) {
        return Optional.ofNullable(BY_ID.get(id == null ? "" : id.toLowerCase()));
    }

    @SuppressWarnings("unchecked")
    public static void loadAll(FileConfiguration cfg, Logger logger) {
        BY_ID.clear();
        ORDERED.clear();

        if (cfg == null || !cfg.contains("baits")) {
            return;
        }

        List<?> list = cfg.getList("baits");
        if (list == null) {
            return;
        }

        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> m)) {
                continue;
            }
            try {
                String id = String.valueOf(m.get("id"));
                String displayName = ConfigManager.colorize(m.containsKey("display-name") ? String.valueOf(m.get("display-name")) : id);
                String desc = ConfigManager.colorize(m.containsKey("description") ? String.valueOf(m.get("description")) : "A fish bait.");
                String matStr = m.containsKey("material") ? String.valueOf(m.get("material")) : "PUMPKIN_SEEDS";
                Material mat = Material.matchMaterial(matStr);
                if (mat == null) mat = Material.PUMPKIN_SEEDS;

                double creatureChance = m.get("creature-chance-bonus") instanceof Number n ? n.doubleValue() : 0.0;
                double speedBonus = m.get("speed-bonus") instanceof Number n ? n.doubleValue() : 0.0;
                double xpMult = m.get("xp-multiplier") instanceof Number n ? n.doubleValue() : 1.0;

                List<String> shape = new ArrayList<>();
                Map<Character, Material> ing = new HashMap<>();
                if (m.get("recipe") instanceof Map<?, ?> recMap) {
                    if (recMap.get("shape") instanceof List<?> sList) {
                        for (Object s : sList) shape.add(String.valueOf(s));
                    }
                    if (recMap.get("ingredients") instanceof Map<?, ?> ingMap) {
                        for (Map.Entry<?, ?> e : ingMap.entrySet()) {
                            String k = String.valueOf(e.getKey());
                            if (!k.isEmpty()) {
                                Material iMat = Material.matchMaterial(String.valueOf(e.getValue()));
                                if (iMat != null) ing.put(k.charAt(0), iMat);
                            }
                        }
                    }
                }

                BaitType bait = new BaitType(id, displayName, desc, mat, creatureChance, speedBonus, xpMult, shape, ing);
                BY_ID.put(id.toLowerCase(), bait);
                ORDERED.add(bait);
            } catch (Exception e) {
                logger.warning("[FishingButBetter] Failed to parse bait entry: " + e.getMessage());
            }
        }
        logger.info("[FishingButBetter] Loaded " + ORDERED.size() + " custom bait type(s).");
    }
}
