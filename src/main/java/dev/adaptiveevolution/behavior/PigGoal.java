package dev.adaptiveevolution.behavior;

public final class PigGoal extends AnimalBehavior {
    public PigGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 9, 1, 1.3, pos ->
                e.world().getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.MUD));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,1,1.27,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away(),.32,0);
    }
}
