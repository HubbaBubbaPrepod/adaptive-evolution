package dev.adaptiveevolution.behavior;

public final class StriderGoal extends AnimalBehavior {
    public StriderGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.mob().isInLava()) return impulse(e, e.away().add(e.side().scale(.8)), .31, 0);
        return seek(e, 8, 1, 1.15, pos -> e.world().getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.LAVA));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return e.mob().isInLava()?impulse(e,e.away(),.36,0):seek(e,8,1,1.2,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.32,0);
    }
}
