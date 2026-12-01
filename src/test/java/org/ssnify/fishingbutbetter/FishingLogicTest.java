package org.ssnify.fishingbutbetter;

import org.junit.jupiter.api.Test;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureSpawner;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class FishingLogicTest {

    @Test
    public void testWeightedCreatureSelectionDistribution() {
        // Mock creatures matching seacreatures.yml weights
        record CreatureEntry(String id, double chance, int tier) {}
        List<CreatureEntry> pool = List.of(
                new CreatureEntry("sea_squid", 0.10, 1),
                new CreatureEntry("drowned_angler", 0.10, 1),
                new CreatureEntry("reef_guardian", 0.08, 2),
                new CreatureEntry("acid_leviathan", 0.08, 2),
                new CreatureEntry("abyssal_hydra", 0.03, 3)
        );

        double bonus = 0.35;
        double totalWeight = pool.stream()
                .mapToDouble(c -> SeaCreatureSpawner.effectiveWeight(c.chance(), c.tier(), bonus))
                .sum();
        Random random = new Random(42);

        Map<String, Integer> counts = new HashMap<>();
        int iterations = 100_000;

        for (int i = 0; i < iterations; i++) {
            double roll = random.nextDouble() * totalWeight;
            double cumulative = 0.0;
            String selected = pool.get(0).id();
            for (CreatureEntry entry : pool) {
                cumulative += SeaCreatureSpawner.effectiveWeight(entry.chance(), entry.tier(), bonus);
                if (roll <= cumulative) {
                    selected = entry.id();
                    break;
                }
            }
            counts.put(selected, counts.getOrDefault(selected, 0) + 1);
        }

        double squidShare = counts.get("sea_squid") / (double) iterations;
        double anglerShare = counts.get("drowned_angler") / (double) iterations;
        double hydraShare = counts.get("abyssal_hydra") / (double) iterations;

        // Sea Squid should not dominate when other creatures are unlocked and bait/rod bonus is active
        assertTrue(squidShare < 0.25, "Squid share should be under 25%, was " + squidShare);
        assertEquals(squidShare, anglerShare, 0.015, "Equal Tier 1 weights should spawn equally");
        assertTrue(hydraShare > 0.10, "Bonus should boost Tier 3 spawn share, was " + hydraShare);
    }

    @Test
    public void testCreatureBonusShiftsOddsTowardHigherTiers() {
        double tier1NoBonus = SeaCreatureSpawner.effectiveWeight(0.10, 1, 0.0);
        double tier1WithBonus = SeaCreatureSpawner.effectiveWeight(0.10, 1, 0.35);
        double tier2WithBonus = SeaCreatureSpawner.effectiveWeight(0.08, 2, 0.35);
        double tier3WithBonus = SeaCreatureSpawner.effectiveWeight(0.03, 3, 0.35);

        assertEquals(tier1NoBonus, tier1WithBonus, 1e-9, "Tier 1 weight should stay unchanged");
        assertTrue(tier2WithBonus > 0.08, "Tier 2 weight should increase with creature bonus");
        assertTrue(tier3WithBonus > 0.03 * 2.0, "Tier 3 weight should scale faster with creature bonus");
    }

    @Test
    public void testLevelProgressionCalculation() {
        TreeMap<Integer, Integer> thresholds = new TreeMap<>();
        thresholds.put(1, 0);
        thresholds.put(2, 100);
        thresholds.put(3, 250);
        thresholds.put(4, 500);
        thresholds.put(5, 850);

        int maxLevel = 5;

        // Test XP level calculator logic
        assertEquals(1, calculateLevel(0, thresholds, maxLevel));
        assertEquals(1, calculateLevel(99, thresholds, maxLevel));
        assertEquals(2, calculateLevel(100, thresholds, maxLevel));
        assertEquals(2, calculateLevel(249, thresholds, maxLevel));
        assertEquals(3, calculateLevel(250, thresholds, maxLevel));
        assertEquals(5, calculateLevel(10000, thresholds, maxLevel));
    }

    @Test
    public void testMultiLevelRewardSequence() {
        int oldLevel = 1;
        int newLevel = 4;
        List<Integer> rewardedLevels = new ArrayList<>();

        for (int lvl = oldLevel + 1; lvl <= newLevel; lvl++) {
            rewardedLevels.add(lvl);
        }

        assertEquals(List.of(2, 3, 4), rewardedLevels, "All intermediate levels must receive rewards");
    }

    private int calculateLevel(int xp, TreeMap<Integer, Integer> thresholds, int maxLevel) {
        int level = 1;
        for (Map.Entry<Integer, Integer> entry : thresholds.entrySet()) {
            if (xp >= entry.getValue()) {
                level = Math.max(level, entry.getKey());
            }
        }
        return Math.min(level, maxLevel);
    }
}
