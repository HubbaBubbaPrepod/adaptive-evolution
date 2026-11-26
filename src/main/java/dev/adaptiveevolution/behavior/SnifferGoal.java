package dev.adaptiveevolution.behavior;

public final class SnifferGoal extends AnimalBehavior {
    public SnifferGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 7, 1, 1.15, pos ->
                sheltered(e, pos) && e.world().getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.DIRT));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,1,1.18,p->herdNear(e,p,5));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away(),.23,0);
    }
}
