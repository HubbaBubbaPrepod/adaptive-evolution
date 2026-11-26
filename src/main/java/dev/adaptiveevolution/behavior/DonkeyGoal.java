package dev.adaptiveevolution.behavior;

public final class DonkeyGoal extends AnimalBehavior {
    public DonkeyGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 8, 1, 1.22, pos -> e.world().getBlockState(pos.below()).is(
                net.minecraft.tags.BlockTags.DIRT) && e.world().canSeeSky(pos));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,1,1.21,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,7,1,1.25,p->sheltered(e,p));
    }
}
