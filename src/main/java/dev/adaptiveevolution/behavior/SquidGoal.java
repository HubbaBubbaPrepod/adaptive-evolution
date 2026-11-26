package dev.adaptiveevolution.behavior;

public final class SquidGoal extends AnimalBehavior {
    public SquidGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return water(e, .38, -.21, .05);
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
        return inkDive(e,false);
    }
}
