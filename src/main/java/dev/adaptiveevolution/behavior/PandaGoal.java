package dev.adaptiveevolution.behavior;

public final class PandaGoal extends AnimalBehavior {
    public PandaGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        ((net.minecraft.world.entity.animal.Panda) e.mob()).eat(false);
        return seek(e, 6, 1, 1.12, pos -> e.world().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.BAMBOO)
                || e.world().getBlockState(pos.north()).is(net.minecraft.world.level.block.Blocks.BAMBOO));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,1,1.18,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away(),.28,0);
    }
}
