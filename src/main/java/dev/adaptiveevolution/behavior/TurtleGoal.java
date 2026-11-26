package dev.adaptiveevolution.behavior;

public final class TurtleGoal extends AnimalBehavior {
    public TurtleGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return e.mob().isInWater() ? water(e, .21, -.19, 0)
                : seek(e, 9, 2, 1.15, pos -> e.world().getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return e.mob().isInWater()?water(e,.34,0,0):seek(e,8,2,1.25,p->wet(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return e.mob().isInWater()?water(e,.15,-.27,.22):seek(e,7,1,1.18,p->sheltered(e,p));
    }
}
