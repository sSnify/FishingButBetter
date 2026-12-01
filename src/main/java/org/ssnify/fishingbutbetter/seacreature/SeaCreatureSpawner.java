package org.ssnify.fishingbutbetter.seacreature;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.ConfigManager;

public class SeaCreatureSpawner {

    public static final String KEY_CREATURE_ID_STR = "creature_id";
    public static final String KEY_SUMMONER_UUID_STR = "summoner_uuid";

    private final FishingButBetter plugin;
    private final NamespacedKey keyCreatureId;
    private final NamespacedKey keySummonerUuid;
    private final Random random = new Random();
    private final Map<UUID, UUID> creatureSummoners = new HashMap<>();
    private final Map<UUID, SeaCreatureDefinition> spawnedCreatures = new HashMap<>();
    private final Map<UUID, BukkitTask> idleTimers = new HashMap<>();
    private static final long IDLE_DESPAWN_TICKS = 1200L;

    public SeaCreatureSpawner(FishingButBetter plugin) {
        this.plugin = plugin;
        this.keyCreatureId = new NamespacedKey(plugin, KEY_CREATURE_ID_STR);
        this.keySummonerUuid = new NamespacedKey(plugin, KEY_SUMMONER_UUID_STR);
    }

    public void rollForCreature(Player player, Location location) {
        this.rollForCreature(player, location, 0.0);
    }

    public void rollForCreature(Player player, Location location, double creatureBonus) {
        int maxActive = this.plugin.getConfigManager().getMainConfig().getInt("fishing.max-active-creatures-per-player", 1);
        if (maxActive > 0 && this.countActiveCreatures(player.getUniqueId()) >= maxActive) {
            return;
        }

        int playerLevel = this.plugin.getLevelManager().getLevel(player.getUniqueId());
        List<SeaCreatureDefinition> available = SeaCreatureDefinition.getAvailableFor(playerLevel);
        if (available.isEmpty()) {
            return;
        }

        double baseChance = this.plugin.getConfigManager().getMainConfig().getDouble("fishing.base-creature-chance", 0.08);
        double maxChance = this.plugin.getConfigManager().getMainConfig().getDouble("fishing.max-creature-chance", 0.65);
        double totalChance = Math.min(maxChance, baseChance + creatureBonus);
        if (this.random.nextDouble() >= totalChance) {
            return;
        }

        SeaCreatureDefinition selected = selectWeightedCreature(available, creatureBonus, this.random);
        if (selected != null) {
            this.spawnCreature(selected, player, location);
        }
    }

    static double effectiveWeight(SeaCreatureDefinition def, double creatureBonus) {
        return effectiveWeight(def.getCatchChance(), def.getTier(), creatureBonus);
    }

    public static double effectiveWeight(double catchChance, int tier, double creatureBonus) {
        double baseWeight = Math.max(0.001, catchChance);
        int tierShift = Math.max(0, tier - 1);
        return baseWeight * (1.0 + tierShift * Math.max(0.0, creatureBonus) * 3.0);
    }

    static SeaCreatureDefinition selectWeightedCreature(List<SeaCreatureDefinition> available, double creatureBonus, Random random) {
        if (available.isEmpty()) {
            return null;
        }
        double totalWeight = 0.0;
        for (SeaCreatureDefinition def : available) {
            totalWeight += effectiveWeight(def, creatureBonus);
        }

        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        for (SeaCreatureDefinition def : available) {
            cumulative += effectiveWeight(def, creatureBonus);
            if (roll <= cumulative) {
                return def;
            }
        }
        return available.get(available.size() - 1);
    }

    private int countActiveCreatures(UUID summonerUuid) {
        int count = 0;
        for (Map.Entry<UUID, UUID> entry : this.creatureSummoners.entrySet()) {
            if (!summonerUuid.equals(entry.getValue())) {
                continue;
            }
            Entity entity = this.plugin.getServer().getEntity(entry.getKey());
            if (entity != null && entity.isValid()) {
                count++;
            }
        }
        return count;
    }

    private void spawnCreature(SeaCreatureDefinition def, Player summoner, Location bobberLoc) {
        Location spawnLoc = summoner.getLocation().clone();
        LivingEntity entity = def.spawn(spawnLoc);
        if (entity instanceof Monster) {
            Monster monster = (Monster) entity;
            try {
                monster.setTarget(summoner);
            } catch (Exception ignored) {
            }
        }

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(this.keyCreatureId, PersistentDataType.STRING, def.getId());
        pdc.set(this.keySummonerUuid, PersistentDataType.STRING, summoner.getUniqueId().toString());

        UUID entityId = entity.getUniqueId();
        this.creatureSummoners.put(entityId, summoner.getUniqueId());
        this.spawnedCreatures.put(entityId, def);

        FishHook hook = this.getFishHook(summoner);
        if (hook != null && hook.isValid()) {
            hook.remove();
        }

        this.scheduleIdleDespawn(entity, def, summoner);

        if (this.plugin.getBossBarManager() != null) {
            this.plugin.getBossBarManager().createBossBar(entity, def, summoner);
        }

        String tierColor = ConfigManager.colorize(def.getTierDef().getColor());
        summoner.sendMessage(ConfigManager.colorize("&8[&bFBB&8] " + tierColor + def.getDisplayName()
                + " \u00a77has been hooked! \u00a7eSlay it for rewards!"));

        if (def.getTierDef().isBroadcastNearby()) {
            summoner.getWorld().getNearbyEntities(spawnLoc, 60.0, 60.0, 60.0).forEach(e -> {
                if (e instanceof Player && !e.equals(summoner)) {
                    Player nearby = (Player) e;
                    nearby.sendMessage(ConfigManager.colorize("&8[&bFBB&8] \u00a77" + summoner.getName()
                            + " \u00a77hooked a " + tierColor + def.getDisplayName() + "\u00a77 nearby!"));
                }
            });
        }
    }

    private void scheduleIdleDespawn(LivingEntity entity, SeaCreatureDefinition def, Player summoner) {
        UUID entityId = entity.getUniqueId();
        BukkitTask task = this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
            this.idleTimers.remove(entityId);
            if (this.plugin.getBossBarManager() != null) {
                this.plugin.getBossBarManager().removeBossBar(entityId);
            }
            if (!this.spawnedCreatures.containsKey(entityId)) {
                return;
            }
            Entity e = this.plugin.getServer().getEntity(entityId);
            if (e != null && e.isValid()) {
                e.remove();
                if (summoner.isOnline()) {
                    summoner.sendMessage(ConfigManager.colorize("&8[&bFBB&8] \u00a77The " + def.getDisplayName()
                            + " \u00a77escaped into the depths!"));
                }
            }
            this.spawnedCreatures.remove(entityId);
            this.creatureSummoners.remove(entityId);
        }, IDLE_DESPAWN_TICKS);
        this.idleTimers.put(entityId, task);
    }

    public void cancelIdleTimer(UUID entityId) {
        BukkitTask task = this.idleTimers.remove(entityId);
        if (task != null) {
            task.cancel();
        }
    }

    public void registerAdminSpawn(LivingEntity entity, SeaCreatureDefinition def, UUID summonerUuid) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(this.keyCreatureId, PersistentDataType.STRING, def.getId());
        pdc.set(this.keySummonerUuid, PersistentDataType.STRING, summonerUuid.toString());

        UUID entityId = entity.getUniqueId();
        this.creatureSummoners.put(entityId, summonerUuid);
        this.spawnedCreatures.put(entityId, def);

        Player summoner = this.plugin.getServer().getPlayer(summonerUuid);
        if (entity instanceof Monster && summoner != null) {
            Monster monster = (Monster) entity;
            try {
                monster.setTarget(summoner);
            } catch (Exception ignored) {
            }
        }

        if (summoner != null) {
            this.scheduleIdleDespawn(entity, def, summoner);
            if (this.plugin.getBossBarManager() != null) {
                this.plugin.getBossBarManager().createBossBar(entity, def, summoner);
            }
        }
    }

    public Optional<CreatureDeathResult> onCreatureDeath(LivingEntity entity) {
        UUID entityId = entity.getUniqueId();
        this.cancelIdleTimer(entityId);
        if (this.plugin.getBossBarManager() != null) {
            this.plugin.getBossBarManager().removeBossBar(entityId);
        }

        SeaCreatureDefinition def = this.spawnedCreatures.remove(entityId);
        UUID summonerUuid = this.creatureSummoners.remove(entityId);

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (def == null && pdc.has(this.keyCreatureId, PersistentDataType.STRING)) {
            String id = pdc.get(this.keyCreatureId, PersistentDataType.STRING);
            if (id != null) {
                def = SeaCreatureDefinition.getById(id).orElse(null);
            }
        }

        if (summonerUuid == null && pdc.has(this.keySummonerUuid, PersistentDataType.STRING)) {
            String str = pdc.get(this.keySummonerUuid, PersistentDataType.STRING);
            if (str != null) {
                try {
                    summonerUuid = UUID.fromString(str);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        if (def == null) {
            return Optional.empty();
        }
        return Optional.of(new CreatureDeathResult(def, summonerUuid));
    }

    public boolean isSeaCreature(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (this.spawnedCreatures.containsKey(entity.getUniqueId())) {
            return true;
        }
        return entity.getPersistentDataContainer().has(this.keyCreatureId, PersistentDataType.STRING);
    }

    public Optional<SeaCreatureDefinition> getDefinition(LivingEntity entity) {
        if (entity == null) {
            return Optional.empty();
        }
        SeaCreatureDefinition def = this.spawnedCreatures.get(entity.getUniqueId());
        if (def != null) {
            return Optional.of(def);
        }
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (pdc.has(this.keyCreatureId, PersistentDataType.STRING)) {
            String id = pdc.get(this.keyCreatureId, PersistentDataType.STRING);
            if (id != null) {
                return SeaCreatureDefinition.getById(id);
            }
        }
        return Optional.empty();
    }

    public Optional<UUID> getSummoner(LivingEntity entity) {
        if (entity == null) {
            return Optional.empty();
        }
        UUID uuid = this.creatureSummoners.get(entity.getUniqueId());
        if (uuid != null) {
            return Optional.of(uuid);
        }
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (pdc.has(this.keySummonerUuid, PersistentDataType.STRING)) {
            String str = pdc.get(this.keySummonerUuid, PersistentDataType.STRING);
            if (str != null) {
                try {
                    return Optional.of(UUID.fromString(str));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return Optional.empty();
    }

    public Map<UUID, UUID> getAllTracked() {
        return Collections.unmodifiableMap(this.creatureSummoners);
    }

    public void cleanup() {
        this.idleTimers.values().forEach(BukkitTask::cancel);
        this.idleTimers.clear();
        this.spawnedCreatures.keySet().forEach(uuid -> {
            Entity entity = this.plugin.getServer().getEntity(uuid);
            if (entity != null) {
                entity.remove();
            }
        });
        this.spawnedCreatures.clear();
        this.creatureSummoners.clear();
    }

    private FishHook getFishHook(Player player) {
        return player.getWorld().getEntitiesByClass(FishHook.class).stream()
                .filter(h -> player.equals(h.getShooter())).findFirst().orElse(null);
    }

    public record CreatureDeathResult(SeaCreatureDefinition definition, UUID summonerUuid) {
    }
}
