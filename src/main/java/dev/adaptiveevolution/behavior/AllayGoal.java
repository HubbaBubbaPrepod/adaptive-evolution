package dev.adaptiveevolution.behavior;

public final class AllayGoal extends AnimalBehavior {
    public AllayGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away().add(e.side().scale(.35)), .25, .26);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.22,.45);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.34,-.14);
    }
}
