package dev.adaptiveevolution.behavior;

public final class CodGoal extends AnimalBehavior {
    public CodGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .32, -.10, .08);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.42,0,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.15,-.23,.24);
    }
}
