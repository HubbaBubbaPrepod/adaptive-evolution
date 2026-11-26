package dev.adaptiveevolution.behavior;

public final class TropicalFishGoal extends AnimalBehavior {
    public TropicalFishGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .26, -.08, .31);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.36,0,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.12,-.20,.39);
    }
}
