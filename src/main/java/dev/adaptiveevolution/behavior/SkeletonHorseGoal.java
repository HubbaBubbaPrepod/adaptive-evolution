package dev.adaptiveevolution.behavior;

public final class SkeletonHorseGoal extends AnimalBehavior {
    public SkeletonHorseGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return e.mob().isInWater()
                ? water(e, .35, -.10, .12) : impulse(e, e.side().add(e.away().scale(.5)), .31, .22);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,1,1.27,p->herdNear(e,p,4));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return e.mob().isInWater()?water(e,.16,-.25,.30):impulse(e,e.side(),.36,.23);
    }
}
