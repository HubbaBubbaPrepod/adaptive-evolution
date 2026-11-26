package dev.adaptiveevolution.behavior;

public final class CatGoal extends AnimalBehavior {
    public CatGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 7, 1, 1.4, pos -> sheltered(e, pos) && e.world().getMaxLocalRawBrightness(pos) <= 7);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away().add(e.side()),.31,.12);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,8,2,1.45,p->p.getY()>e.pos().getY()&&sheltered(e,p));
    }
}
