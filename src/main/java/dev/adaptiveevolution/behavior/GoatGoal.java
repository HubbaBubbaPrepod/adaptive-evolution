package dev.adaptiveevolution.behavior;

public final class GoatGoal extends AnimalBehavior {
    public GoatGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away().add(e.side().scale(.4)), .3, .46);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,3,1.25,p->p.getY()>e.pos().getY());
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.37,.30);
    }
}
