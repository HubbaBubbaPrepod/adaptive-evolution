package dev.adaptiveevolution.behavior;

public final class MooshroomGoal extends AnimalBehavior {
    public MooshroomGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 7, 2, 1.15,
                pos -> e.world().getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.MYCELIUM));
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
        return seek(e,7,2,1.25,p->sheltered(e,p));
    }
}
