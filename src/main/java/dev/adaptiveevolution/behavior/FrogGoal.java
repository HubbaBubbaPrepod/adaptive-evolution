package dev.adaptiveevolution.behavior;

public final class FrogGoal extends AnimalBehavior {
    public FrogGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away(), .25, .49);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,2,1.2,p->wet(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.28,.4);
    }
}
