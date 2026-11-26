package dev.adaptiveevolution.behavior;

public final class DolphinGoal extends AnimalBehavior {
    public DolphinGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .46, .14, .2);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.32,.23,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.21,-.18,.39);
    }
}
