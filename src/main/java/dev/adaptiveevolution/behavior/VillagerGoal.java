package dev.adaptiveevolution.behavior;

public final class VillagerGoal extends AnimalBehavior {
    public VillagerGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 9, 2, 1.35, pos -> sheltered(e, pos) && !e.world().canSeeSky(pos));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,10,2,1.34,p->golemNear(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().add(e.away()),.27,0);
    }
}
