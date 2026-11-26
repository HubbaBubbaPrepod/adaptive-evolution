package dev.adaptiveevolution.behavior;

public final class BeeGoal extends AnimalBehavior {
    public BeeGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.stage() >= 2) rally(e, 5, 3);
        return impulse(e, e.side().scale(.8).subtract(e.away().scale(.35)), .3, .22);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.side(),.24,.18);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return rallyOrEvade(e,5,3);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away(),.28,.32);
    }
}
