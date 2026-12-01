package org.ssnify.fishingbutbetter.seacreature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.logging.Logger;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.ssnify.fishingbutbetter.managers.ConfigManager;

/**
 * A single battle sea creature, fully defined by seacreatures.yml.
 * Replaces what used to be a hardcoded enum with exactly 3 constants -
 * now the list is whatever is in the config, in whatever order it's
 * listed, with whatever stats/equipment/effects/bonus drops you give it.
 */
public class SeaCreatureDefinition {

    private static final Map<Integer, SeaCreatureTier> TIERS = new LinkedHashMap<>();
    private static final Map<String, SeaCreatureDefinition> BY_ID = new LinkedHashMap<>();
    private static final List<SeaCreatureDefinition> ORDERED = new ArrayList<>();

    private final String id;
    private final String displayName;
    private final int tier;
    private final EntityType entityType;
    private final int minFishingLevel;
    private final double catchChance;
    private final double health;
    private final int xpReward;
    private final Material dropMaterial;
    private final String dropName;
    private final int minDrops;
    private final int maxDrops;
    private final Map<String, Material> equipment;
    private final List<PotionEffect> mobEffects;
    private final BonusDrop bonusDrop;
    private final String headTexture;
    private final boolean giveDropInInventory;
    private final boolean summonerBonusEnabled;

    private SeaCreatureDefinition(String id, String displayName, int tier, EntityType entityType,
                                   int minFishingLevel, double catchChance, double health, int xpReward,
                                   Material dropMaterial, String dropName, int minDrops, int maxDrops,
                                   Map<String, Material> equipment, List<PotionEffect> mobEffects,
                                   BonusDrop bonusDrop, String headTexture, boolean giveDropInInventory,
                                   boolean summonerBonusEnabled) {
        this.id = id;
        this.displayName = displayName;
        this.tier = tier;
        this.entityType = entityType;
        this.minFishingLevel = minFishingLevel;
        this.catchChance = catchChance;
        this.health = health;
        this.xpReward = xpReward;
        this.dropMaterial = dropMaterial;
        this.dropName = dropName;
        this.minDrops = minDrops;
        this.maxDrops = maxDrops;
        this.equipment = equipment;
        this.mobEffects = mobEffects;
        this.bonusDrop = bonusDrop;
        this.headTexture = headTexture;
        this.giveDropInInventory = giveDropInInventory;
        this.summonerBonusEnabled = summonerBonusEnabled;
    }

    // ── getters ─────────────────────────────────────────────

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTier() {
        return tier;
    }

    public SeaCreatureTier getTierDef() {
        return TIERS.getOrDefault(tier, SeaCreatureTier.fallback(tier));
    }

    public String getTierLabel() {
        return ConfigManager.colorize(getTierDef().getLabel());
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public double getCatchChance() {
        return catchChance;
    }

    public double getHealth() {
        return health;
    }

    public int getXpReward() {
        return xpReward;
    }

    public int getMinFishingLevel() {
        return minFishingLevel;
    }

    public Material getDropMaterial() {
        return dropMaterial;
    }

    public int getMinDrops() {
        return minDrops;
    }

    public int getMaxDrops() {
        return maxDrops;
    }

    /** Base64 head texture value (from a head database), or null if this creature has no custom head. */
    public String getHeadTexture() {
        return headTexture;
    }

    public boolean hasHeadTexture() {
        return headTexture != null && !headTexture.isBlank();
    }

    /** If true, drops are placed directly into the killer's inventory instead of dropped on the ground. */
    public boolean isGiveDropInInventory() {
        return giveDropInInventory;
    }

    /** If true, the summoner gets the +25% kill bonus / 25% consolation XP described in seacreatures.yml. */
    public boolean isSummonerBonusEnabled() {
        return summonerBonusEnabled;
    }

    // ── behaviour ───────────────────────────────────────────

    public ItemStack createDrop(int amount) {
        ItemStack item = new ItemStack(dropMaterial, amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.setDisplayName(dropName != null ? dropName : displayName + " \u00a77Drop");
        List<String> lore = new ArrayList<>();
        lore.add("\u00a78\u00a7m                    \u00a7r");
        lore.add("\u00a77Dropped by: " + displayName);
        lore.add("\u00a77Rarity: " + getTierLabel());
        lore.add("\u00a78\u00a7m                    \u00a7r");
        meta.setLore(lore);
        item.setItemMeta(meta);
        item.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
        return item;
    }

    /** Rolls the optional bonus drop for this creature, if it has one. */
    public Optional<ItemStack> rollBonusDrop(Random random) {
        if (bonusDrop == null || random.nextDouble() >= bonusDrop.chance) {
            return Optional.empty();
        }
        return Optional.of(bonusDrop.build());
    }

    public LivingEntity spawn(Location loc) {
        LivingEntity entity = (LivingEntity) loc.getWorld().spawnEntity(loc, entityType);
        entity.setCustomName(displayName);
        entity.setCustomNameVisible(true);
        entity.setRemoveWhenFarAway(false);
        try {
            AttributeInstance attr = entity.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                attr.setBaseValue(health);
                entity.setHealth(health);
            }
        } catch (Exception ignored) {
        }
        applyEquipment(entity);
        applyMobEffects(entity);
        return entity;
    }

    private void applyEquipment(LivingEntity entity) {
        EntityEquipment eq = entity.getEquipment();
        if (eq == null) {
            return;
        }
        eq.setHelmetDropChance(0.0f);
        eq.setChestplateDropChance(0.0f);
        eq.setLeggingsDropChance(0.0f);
        eq.setBootsDropChance(0.0f);
        eq.setItemInMainHandDropChance(0.0f);
        Material helmet = equipment.get("helmet");
        Material chest = equipment.get("chestplate");
        Material legs = equipment.get("leggings");
        Material boots = equipment.get("boots");
        Material mainhand = equipment.get("mainhand");
        if (helmet != null) {
            eq.setHelmet(new ItemStack(helmet));
        }
        if (chest != null) {
            eq.setChestplate(new ItemStack(chest));
        }
        if (legs != null) {
            eq.setLeggings(new ItemStack(legs));
        }
        if (boots != null) {
            eq.setBoots(new ItemStack(boots));
        }
        if (mainhand != null) {
            eq.setItemInMainHand(new ItemStack(mainhand));
        }
    }

    private void applyMobEffects(LivingEntity entity) {
        for (PotionEffect effect : mobEffects) {
            entity.addPotionEffect(effect);
        }
    }

    // ── registry / loading ─────────────────────────────────

    public static List<SeaCreatureDefinition> getAll() {
        return Collections.unmodifiableList(ORDERED);
    }

    public static Optional<SeaCreatureDefinition> getById(String id) {
        return Optional.ofNullable(BY_ID.get(id.toLowerCase()));
    }

    public static SeaCreatureDefinition fromEntity(LivingEntity entity) {
        if (entity == null) {
            return null;
        }
        String name = entity.getCustomName();
        if (name == null) {
            return null;
        }
        for (SeaCreatureDefinition def : ORDERED) {
            if (def.displayName.equals(name)) {
                return def;
            }
        }
        return null;
    }

    public static List<SeaCreatureDefinition> getAvailableFor(int fishingLevel) {
        List<SeaCreatureDefinition> list = new ArrayList<>();
        for (SeaCreatureDefinition def : ORDERED) {
            if (def.minFishingLevel > fishingLevel) {
                continue;
            }
            list.add(def);
        }
        return list;
    }

    public static int getTierCount() {
        return TIERS.size();
    }

    /**
     * (Re)loads every tier and sea creature from seacreatures.yml.
     * Malformed entries are skipped with a warning instead of aborting
     * the whole load, so one typo doesn't take down every creature.
     */
    public static void loadAll(FileConfiguration cfg, Logger logger) {
        TIERS.clear();
        BY_ID.clear();
        ORDERED.clear();

        ConfigurationSection tiersSection = cfg.getConfigurationSection("tiers");
        if (tiersSection != null) {
            for (String key : tiersSection.getKeys(false)) {
                try {
                    int tierId = Integer.parseInt(key);
                    ConfigurationSection t = tiersSection.getConfigurationSection(key);
                    if (t == null) {
                        continue;
                    }
                    TIERS.put(tierId, new SeaCreatureTier(
                            tierId,
                            t.getString("label", "&7Tier " + tierId),
                            t.getString("color", "&7"),
                            parseParticle(t.getString("hit-particle", "CRIT"), logger),
                            parseParticle(t.getString("death-particle", "POOF"), logger),
                            t.getInt("death-particle-count", 1),
                            t.getBoolean("broadcast-nearby", false)
                    ));
                } catch (NumberFormatException e) {
                    logger.warning("[FishingButBetter] seacreatures.yml: tier key '" + key + "' is not a number, skipping.");
                }
            }
        }

        List<?> creatures = cfg.getList("sea-creatures");
        if (creatures == null) {
            logger.warning("[FishingButBetter] seacreatures.yml has no 'sea-creatures' list. No battle creatures loaded.");
            return;
        }

        int index = 0;
        for (Object raw : creatures) {
            index++;
            if (!(raw instanceof Map)) {
                logger.warning("[FishingButBetter] seacreatures.yml: entry #" + index + " is not a valid map, skipping.");
                continue;
            }
            try {
                SeaCreatureDefinition def = parseCreature((Map<?, ?>) raw, logger);
                if (def == null) {
                    continue;
                }
                if (BY_ID.containsKey(def.id.toLowerCase())) {
                    logger.warning("[FishingButBetter] seacreatures.yml: duplicate id '" + def.id + "', keeping the first one.");
                    continue;
                }
                BY_ID.put(def.id.toLowerCase(), def);
                ORDERED.add(def);
            } catch (Exception e) {
                logger.warning("[FishingButBetter] seacreatures.yml: failed to parse entry #" + index + " (" + e.getMessage() + "), skipping.");
            }
        }

        logger.info("[FishingButBetter] Loaded " + ORDERED.size() + " sea creature(s) across " + TIERS.size() + " tier(s).");

        // Always display/roll in ascending level order, regardless of the
        // order creatures happen to be listed in the yml. This is what
        // keeps the /fishing creatures GUI in a sane progression order
        // even after you insert a new creature in the middle of the list.
        ORDERED.sort(java.util.Comparator
                .comparingInt(SeaCreatureDefinition::getMinFishingLevel)
                .thenComparingInt(SeaCreatureDefinition::getTier));
    }

    @SuppressWarnings("unchecked")
    private static SeaCreatureDefinition parseCreature(Map<?, ?> raw, Logger logger) {
        Map<String, Object> m = (Map<String, Object>) raw;

        String id = str(m, "id", null);
        if (id == null || id.isBlank()) {
            logger.warning("[FishingButBetter] seacreatures.yml: entry missing 'id', skipping.");
            return null;
        }

        String displayName = ConfigManager.colorize(str(m, "display-name", id));
        int tier = num(m, "tier", 1).intValue();

        EntityType entityType = parseEnum(EntityType.class, str(m, "entity-type", "SQUID"), EntityType.SQUID, logger, id, "entity-type");
        int minFishingLevel = num(m, "min-fishing-level", 0).intValue();
        double catchChance = num(m, "catch-chance", 0.05).doubleValue();
        double health = num(m, "health", 20).doubleValue();
        int xpReward = num(m, "xp-reward", 10).intValue();

        Material dropMaterial = Material.PAPER;
        String dropName = null;
        int minDrops = 1;
        int maxDrops = 1;
        Object dropObj = m.get("drop");
        if (dropObj instanceof Map) {
            Map<String, Object> drop = (Map<String, Object>) dropObj;
            dropMaterial = parseEnum(Material.class, str(drop, "material", "PAPER"), Material.PAPER, logger, id, "drop.material");
            String rawDropName = str(drop, "name", null);
            dropName = rawDropName != null ? ConfigManager.colorize(rawDropName) : null;
            minDrops = num(drop, "min", 1).intValue();
            maxDrops = num(drop, "max", minDrops).intValue();
            if (maxDrops < minDrops) {
                maxDrops = minDrops;
            }
        }

        Map<String, Material> equipment = new LinkedHashMap<>();
        Object eqObj = m.get("equipment");
        if (eqObj instanceof Map) {
            Map<String, Object> eq = (Map<String, Object>) eqObj;
            for (String slot : new String[]{"helmet", "chestplate", "leggings", "boots", "mainhand"}) {
                if (eq.containsKey(slot)) {
                    Material mat = parseEnum(Material.class, String.valueOf(eq.get(slot)), null, logger, id, "equipment." + slot);
                    if (mat != null) {
                        equipment.put(slot, mat);
                    }
                }
            }
        }

        List<PotionEffect> mobEffects = new ArrayList<>();
        Object effectsObj = m.get("mob-effects");
        if (effectsObj instanceof List) {
            for (Object eo : (List<?>) effectsObj) {
                if (!(eo instanceof Map)) {
                    continue;
                }
                Map<String, Object> e = (Map<String, Object>) eo;
                PotionEffectType type = parsePotionEffectType(str(e, "type", null), logger, id);
                if (type == null) {
                    continue;
                }
                int amplifier = num(e, "amplifier", 0).intValue();
                mobEffects.add(new PotionEffect(type, Integer.MAX_VALUE, amplifier, false, false));
            }
        }

        BonusDrop bonusDrop = null;
        Object bonusObj = m.get("bonus-drop");
        if (bonusObj instanceof Map) {
            bonusDrop = parseBonusDrop((Map<String, Object>) bonusObj, logger, id);
        }

        String headTexture = str(m, "head-texture", null);
        if (headTexture != null && headTexture.isBlank()) {
            headTexture = null;
        }
        boolean giveDropInInventory = bool(m, "give-drop-in-inventory", false);
        boolean summonerBonusEnabled = bool(m, "summoner-bonus", true);

        return new SeaCreatureDefinition(id, displayName, tier, entityType, minFishingLevel, catchChance,
                health, xpReward, dropMaterial, dropName, minDrops, maxDrops, equipment, mobEffects, bonusDrop,
                headTexture, giveDropInInventory, summonerBonusEnabled);
    }

    @SuppressWarnings("unchecked")
    private static BonusDrop parseBonusDrop(Map<String, Object> m, Logger logger, String creatureId) {
        double chance = num(m, "chance", 0.0).doubleValue();
        Material material = parseEnum(Material.class, str(m, "material", "PAPER"), Material.PAPER, logger, creatureId, "bonus-drop.material");
        String displayName = ConfigManager.colorize(str(m, "display-name", "Bonus Drop"));
        List<String> lore = new ArrayList<>();
        Object loreObj = m.get("lore");
        if (loreObj instanceof List) {
            for (Object l : (List<?>) loreObj) {
                lore.add(ConfigManager.colorize(String.valueOf(l)));
            }
        }
        List<EnchantEntry> enchants = new ArrayList<>();
        Object enchObj = m.get("enchantments");
        if (enchObj instanceof List) {
            for (Object eo : (List<?>) enchObj) {
                if (!(eo instanceof Map)) {
                    continue;
                }
                Map<String, Object> e = (Map<String, Object>) eo;
                Enchantment ench = parseEnchantment(str(e, "type", ""));
                if (ench == null) {
                    logger.warning("[FishingButBetter] seacreatures.yml: unknown enchantment for '" + creatureId + "' bonus-drop, skipping.");
                    continue;
                }
                int level = num(e, "level", 1).intValue();
                boolean storage = Boolean.TRUE.equals(e.get("storage"));
                enchants.add(new EnchantEntry(ench, level, storage));
            }
        }
        return new BonusDrop(chance, material, displayName, lore, enchants);
    }

    // ── small parsing helpers ──────────────────────────────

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

    private static <T extends Enum<T>> T parseEnum(Class<T> type, String value, T def, Logger logger, String creatureId, String field) {
        if (value == null) {
            return def;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            logger.warning("[FishingButBetter] seacreatures.yml: '" + creatureId + "' has invalid " + field + " '" + value + "', using default.");
            return def;
        }
    }

    private static PotionEffectType parsePotionEffectType(String value, Logger logger, String creatureId) {
        if (value == null || value.isBlank()) {
            return null;
        }
        PotionEffectType type = null;
        try {
            type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(value.trim().toLowerCase()));
        } catch (Exception ignored) {
        }
        if (type == null) {
            type = PotionEffectType.getByName(value.trim().toUpperCase());
        }
        if (type == null) {
            logger.warning("[FishingButBetter] seacreatures.yml: '" + creatureId + "' has invalid mob-effects.type '" + value + "', skipping that effect.");
        }
        return type;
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

    private static org.bukkit.Particle parseParticle(String value, Logger logger) {
        try {
            return org.bukkit.Particle.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            logger.warning("[FishingButBetter] seacreatures.yml: invalid particle '" + value + "', using CRIT.");
            return org.bukkit.Particle.CRIT;
        }
    }

    // ── bonus drop support ─────────────────────────────────

    private static class BonusDrop {
        final double chance;
        final Material material;
        final String displayName;
        final List<String> lore;
        final List<EnchantEntry> enchantments;

        BonusDrop(double chance, Material material, String displayName, List<String> lore, List<EnchantEntry> enchantments) {
            this.chance = chance;
            this.material = material;
            this.displayName = displayName;
            this.lore = lore;
            this.enchantments = enchantments;
        }

        ItemStack build() {
            ItemStack item = new ItemStack(material, 1);
            ItemMeta meta = item.getItemMeta();
            if (meta == null) {
                return item;
            }
            meta.setDisplayName(displayName);
            meta.setLore(lore);
            for (EnchantEntry e : enchantments) {
                if (e.storage && meta instanceof EnchantmentStorageMeta) {
                    ((EnchantmentStorageMeta) meta).addStoredEnchant(e.enchantment, e.level, true);
                } else {
                    meta.addEnchant(e.enchantment, e.level, true);
                }
            }
            item.setItemMeta(meta);
            return item;
        }
    }

    private static class EnchantEntry {
        final Enchantment enchantment;
        final int level;
        final boolean storage;

        EnchantEntry(Enchantment enchantment, int level, boolean storage) {
            this.enchantment = enchantment;
            this.level = level;
            this.storage = storage;
        }
    }
}
