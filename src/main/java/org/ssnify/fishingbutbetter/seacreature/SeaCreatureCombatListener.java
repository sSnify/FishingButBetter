package org.ssnify.fishingbutbetter.seacreature;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.managers.ConfigManager;
import org.ssnify.fishingbutbetter.rods.FishingRodType;

public class SeaCreatureCombatListener implements Listener {

    private final FishingButBetter plugin;
    private final Random random = new Random();
    private BukkitTask retargetTask;

    public SeaCreatureCombatListener(FishingButBetter plugin) {
        this.plugin = plugin;
        this.startRetargetTask();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDamagesCreature(EntityDamageByEntityEvent e) {
        Entity entity = e.getDamager();
        if (!(entity instanceof Player player)) {
            return;
        }
        Entity entity2 = e.getEntity();
        if (!(entity2 instanceof LivingEntity target)) {
            return;
        }
        if (!this.plugin.getSeaCreatureSpawner().isSeaCreature(target)) {
            return;
        }

        this.plugin.getSeaCreatureSpawner().cancelIdleTimer(target.getUniqueId());

        int playerLevel = this.plugin.getLevelManager().getLevel(player.getUniqueId());
        double levelBonus = 1.0 + playerLevel * 0.02;

        // If player attacks directly wielding a fishing rod in their main hand, grant small rod combat bonus:
        FishingRodType mainRod = FishingRodType.fromItem(player.getInventory().getItemInMainHand());
        double rodBonus = mainRod != null ? 1.0 + (mainRod.getSpeedBonus() * 0.5) : 1.0;

        e.setDamage(e.getDamage() * levelBonus * rodBonus);

        SeaCreatureDefinition def = this.plugin.getSeaCreatureSpawner().getDefinition(target).orElse(null);
        if (def != null) {
            SeaCreatureTier tierDef = def.getTierDef();
            if (tierDef != null) {
                this.spawnParticles(target.getLocation(), tierDef.getHitParticle(), 8, 0.3, 0.3, 0.3, 0.05);
            }
            if (this.plugin.getBossBarManager() != null) {
                Bukkit.getScheduler().runTask(this.plugin, () -> {
                    if (target.isValid()) {
                        this.plugin.getBossBarManager().updateBossBar(target, def);
                    }
                });
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCreatureDamagesPlayer(EntityDamageByEntityEvent e) {
        Entity entity = e.getDamager();
        if (!(entity instanceof LivingEntity attacker)) {
            return;
        }
        Entity entity2 = e.getEntity();
        if (!(entity2 instanceof Player player)) {
            return;
        }
        if (!this.plugin.getSeaCreatureSpawner().isSeaCreature(attacker)) {
            return;
        }

        int playerLevel = this.plugin.getLevelManager().getLevel(player.getUniqueId());
        double reduction = Math.min(0.40, playerLevel * 0.01);
        e.setDamage(Math.max(0.5, e.getDamage() * (1.0 - reduction)));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSeaCreatureDeath(EntityDeathEvent e) {
        LivingEntity entity = e.getEntity();
        if (!this.plugin.getSeaCreatureSpawner().isSeaCreature(entity)) {
            return;
        }

        SeaCreatureSpawner.CreatureDeathResult result = this.plugin.getSeaCreatureSpawner().onCreatureDeath(entity).orElse(null);
        if (result == null) {
            return;
        }

        SeaCreatureDefinition def = result.definition();
        e.getDrops().clear();
        e.setDroppedExp(0);

        Player killer = entity.getKiller();
        Player summoner = result.summonerUuid() != null ? Bukkit.getPlayer(result.summonerUuid()) : null;

        // Fallback to summoner if killed indirectly or by environmental damage
        Player recipient = killer != null ? killer : (summoner != null && summoner.isOnline() ? summoner : null);

        int dropCount = def.getMinDrops() == def.getMaxDrops()
                ? def.getMinDrops()
                : def.getMinDrops() + this.random.nextInt(def.getMaxDrops() - def.getMinDrops() + 1);

        if (recipient != null) {
            boolean isSummoner = recipient.equals(summoner);
            boolean summonerBonus = def.isSummonerBonusEnabled();
            int xp = (isSummoner && summonerBonus) ? (int) (def.getXpReward() * 1.25) : def.getXpReward();
            this.plugin.getLevelManager().addXp(recipient.getUniqueId(), xp);
            recipient.playSound(recipient.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            recipient.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &7You slew " + def.getDisplayName()
                    + "\u00a77! &e+" + xp + " Fishing XP" + (isSummoner && summonerBonus ? " &a(Summoner Bonus)" : "")));

            if (dropCount > 0) {
                ItemStack drop = def.createDrop(dropCount);
                this.giveOrDrop(recipient, entity, drop, def);
                recipient.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &7Dropped: &b" + dropCount
                        + "x \u00a7r" + def.getDisplayName() + " \u00a77Drop"));
            }

            Optional<ItemStack> bonus = def.rollBonusDrop(this.random);
            if (bonus.isPresent()) {
                this.giveOrDrop(recipient, entity, bonus.get(), def);
                String bonusName = bonus.get().hasItemMeta() && bonus.get().getItemMeta().hasDisplayName()
                        ? bonus.get().getItemMeta().getDisplayName() : bonus.get().getType().name();
                recipient.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &6\u00a7l\u2605 RARE BONUS DROP! &r" + bonusName));
            }
        } else {
            // Unattended/offline death: drop naturally so loot is not lost
            if (dropCount > 0) {
                entity.getWorld().dropItemNaturally(entity.getLocation(), def.createDrop(dropCount));
            }
            def.rollBonusDrop(this.random).ifPresent(b -> entity.getWorld().dropItemNaturally(entity.getLocation(), b));
        }

        if (summoner != null && !summoner.equals(recipient) && def.isSummonerBonusEnabled()) {
            int consolation = def.getXpReward() / 4;
            this.plugin.getLevelManager().addXp(summoner.getUniqueId(), consolation);
            summoner.sendMessage(ConfigManager.colorize("&8[&bFBB&8] &7Your " + def.getDisplayName()
                    + " \u00a77was slain! &e+" + consolation + " Fishing XP \u00a77(summoner bonus)"));
        }

        SeaCreatureTier tierDef = def.getTierDef();
        this.spawnParticles(entity.getLocation(), tierDef.getDeathParticle(), tierDef.getDeathParticleCount(), 0.0, 0.0, 0.0, 0.0);
        this.spawnParticles(entity.getLocation(), Particle.SPLASH, 30, 0.5, 0.5, 0.5, 0.1);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onElderGuardianEffect(EntityPotionEffectEvent e) {
        Entity entity = e.getEntity();
        if (!(entity instanceof Player player)) {
            return;
        }
        if (e.getAction() != EntityPotionEffectEvent.Action.ADDED) {
            return;
        }
        PotionEffect effect = e.getNewEffect();
        if (effect == null || !effect.getType().equals(PotionEffectType.MINING_FATIGUE)) {
            return;
        }
        boolean creatureNearby = player.getNearbyEntities(50.0, 50.0, 50.0).stream()
                .anyMatch(en -> en instanceof LivingEntity && this.plugin.getSeaCreatureSpawner().isSeaCreature((LivingEntity) en));
        if (creatureNearby) {
            e.setCancelled(true);
        }
    }

    private void startRetargetTask() {
        this.retargetTask = new BukkitRunnable() {
            public void run() {
                SeaCreatureCombatListener.this.plugin.getSeaCreatureSpawner().getAllTracked().forEach((entityUuid, summonerUuid) -> {
                    Entity entity = Bukkit.getEntity(entityUuid);
                    Player summoner = Bukkit.getPlayer(summonerUuid);
                    if (entity == null || !entity.isValid()) {
                        return;
                    }
                    if (summoner == null || !summoner.isOnline()) {
                        entity.remove();
                        return;
                    }
                    if (entity instanceof Monster m) {
                        try {
                            m.setTarget(summoner);
                        } catch (Exception ignored) {
                        }
                    }
                });
            }
        }.runTaskTimer(this.plugin, 40L, 40L);
    }

    public void cancelTasks() {
        if (this.retargetTask != null) {
            this.retargetTask.cancel();
            this.retargetTask = null;
        }
    }

    private void giveOrDrop(Player killer, LivingEntity entity, ItemStack item, SeaCreatureDefinition def) {
        if (def.isGiveDropInInventory()) {
            java.util.Map<Integer, ItemStack> leftover = killer.getInventory().addItem(item);
            for (ItemStack overflow : leftover.values()) {
                entity.getWorld().dropItemNaturally(killer.getLocation(), overflow);
            }
        } else {
            entity.getWorld().dropItemNaturally(entity.getLocation(), item);
        }
    }

    private void spawnParticles(Location loc, Particle particle, int count, double dx, double dy, double dz, double speed) {
        try {
            loc.getWorld().spawnParticle(particle, loc, count, dx, dy, dz, speed);
        } catch (Exception ignored) {
        }
    }
}
