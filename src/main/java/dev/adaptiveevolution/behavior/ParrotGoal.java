package dev.adaptiveevolution.behavior;

public final class ParrotGoal extends AnimalBehavior {
    public ParrotGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.side().add(e.away().scale(.5)), .23, .38);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.22,.46);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.34,-.16);
    }
}
