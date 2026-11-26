package dev.adaptiveevolution.behavior;

import net.minecraft.core.particles.ParticleTypes;

public final class GlowSquidGoal extends AnimalBehavior {
    public GlowSquidGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (!water(e, .29, -.10, .17)) return false;
        e.world().sendParticles(ParticleTypes.GLOW_SQUID_INK, e.mob().getX(), e.mob().getY(.4), e.mob().getZ(),
                8, .25, .2, .25, .02);
        return true;
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.39,-.15,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return inkDive(e,true);
    }
}
