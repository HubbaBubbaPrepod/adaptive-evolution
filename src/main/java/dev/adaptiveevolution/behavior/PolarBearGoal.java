package dev.adaptiveevolution.behavior;

public final class PolarBearGoal extends AnimalBehavior {
    public PolarBearGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.mob().isBaby()) return impulse(e, e.away(), .26, 0);
        return counterstep(e, .36);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.away(),.25,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return bearAlarm(e);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.32,0);
    }
}
