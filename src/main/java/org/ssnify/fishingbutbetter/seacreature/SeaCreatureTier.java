package org.ssnify.fishingbutbetter.seacreature;

import org.bukkit.Particle;

/**
 * Metadata for a sea creature "tier" (rarity band), loaded from the
 * {@code tiers:} section of seacreatures.yml. Creatures reference a
 * tier by number; you can define as many tiers as you like.
 */
public class SeaCreatureTier {

    private final int id;
    private final String label;
    private final String color;
    private final Particle hitParticle;
    private final Particle deathParticle;
    private final int deathParticleCount;
    private final boolean broadcastNearby;

    public SeaCreatureTier(int id, String label, String color, Particle hitParticle,
                            Particle deathParticle, int deathParticleCount, boolean broadcastNearby) {
        this.id = id;
        this.label = label;
        this.color = color;
        this.hitParticle = hitParticle;
        this.deathParticle = deathParticle;
        this.deathParticleCount = deathParticleCount;
        this.broadcastNearby = broadcastNearby;
    }

    public int getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getColor() {
        return color;
    }

    public Particle getHitParticle() {
        return hitParticle;
    }

    public Particle getDeathParticle() {
        return deathParticle;
    }

    public int getDeathParticleCount() {
        return deathParticleCount;
    }

    public boolean isBroadcastNearby() {
        return broadcastNearby;
    }

    /**
     * Fallback tier used if a creature references a tier id that isn't
     * defined, so a config typo never crashes the whole load.
     */
    static SeaCreatureTier fallback(int id) {
        return new SeaCreatureTier(id, "&7Unknown", "&7", Particle.CRIT,
                Particle.POOF, 1, false);
    }
}
