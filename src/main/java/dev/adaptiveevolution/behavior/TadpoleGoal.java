package dev.adaptiveevolution.behavior;

public final class TadpoleGoal extends AnimalBehavior {
    public TadpoleGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .21, -.18, .21);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.29,-.15,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.12,-.22,.30);
    }
}
