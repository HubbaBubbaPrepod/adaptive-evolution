package dev.adaptiveevolution.behavior;

public final class HoglinGoal extends AnimalBehavior {
    public HoglinGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.mob().isBaby()) return impulse(e, e.away(), .34, .06);
        if (e.stage() >= 2) rally(e, 7, 2);
        return impulse(e, e.side().scale(.45).subtract(e.away()), .33, .1);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.away(),.3,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return rallyOrEvade(e,7,2);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().subtract(e.away().scale(.5)),.33,.1);
    }
}
