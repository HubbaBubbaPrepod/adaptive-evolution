package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.animal.Pufferfish;

public final class PufferfishGoal extends AnimalBehavior {
    public PufferfishGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (!e.mob().isInWater()) return false;
        Pufferfish fish = (Pufferfish) e.mob();
        fish.setPuffState(Math.max(fish.getPuffState(), e.stage() >= 2 ? 2 : 1));
        return true;
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.26,-.14,.24);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.13,-.23,.34);
    }
}
