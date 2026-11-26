package dev.adaptiveevolution.behavior;

public final class CowGoal extends AnimalBehavior {
    public CowGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 8, 1, 1.25, pos -> herdNear(e, pos, 4));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return seek(e,7,1,1.25,p->sheltered(e,p));
    }

    @Override
    public boolean onWitness(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away().add(e.side().scale(.4)),.31,0);
    }
}
