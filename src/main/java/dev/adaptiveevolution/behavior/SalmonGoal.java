package dev.adaptiveevolution.behavior;

public final class SalmonGoal extends AnimalBehavior {
    public SalmonGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .43, .07, .12);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.43,-.12,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.22,-.18,.35);
    }
}
