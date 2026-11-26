package dev.adaptiveevolution.behavior;

public final class MuleGoal extends AnimalBehavior {
    public MuleGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 9, 3, 1.22, pos -> pos.getY() > e.pos().getY());
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,1,1.2,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().add(e.away()),.32,0);
    }
}
