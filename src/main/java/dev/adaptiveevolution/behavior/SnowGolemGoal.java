package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.animal.SnowGolem;

public final class SnowGolemGoal extends AnimalBehavior {
    public SnowGolemGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.stage() >= 2 && e.mob().canAttack(e.player()) && e.mob().distanceToSqr(e.player()) <= 64) {
            ((SnowGolem) e.mob()).performRangedAttack(e.player(), 1);
            return true;
        }
        return impulse(e, e.away(), .24, 0);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.away(),.24,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return guardWitness(e);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.30,0);
    }
}
