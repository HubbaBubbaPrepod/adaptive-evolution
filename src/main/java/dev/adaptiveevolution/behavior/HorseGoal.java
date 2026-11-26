package dev.adaptiveevolution.behavior;

public final class HorseGoal extends AnimalBehavior {
    public HorseGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 11, 1, 1.35, pos ->
                e.world().canSeeSky(pos) && !e.world().getBlockState(pos.above()).blocksMotion());
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,10,1,1.28,p->herdNear(e,p,5));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().add(e.away()),.39,0);
    }
}
