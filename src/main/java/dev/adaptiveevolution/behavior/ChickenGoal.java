package dev.adaptiveevolution.behavior;

public final class ChickenGoal extends AnimalBehavior {
    public ChickenGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away().add(e.side().scale(.7)), .31, .2);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,1,1.3,p->herdNear(e,p,3));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,7,1,1.35,p->sheltered(e,p));
    }
}
