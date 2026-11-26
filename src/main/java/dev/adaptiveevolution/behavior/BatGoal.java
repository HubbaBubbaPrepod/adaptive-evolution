package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.ambient.Bat;

public final class BatGoal extends AnimalBehavior {
    public BatGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        ((Bat) e.mob()).setResting(false);
        return impulse(e, e.away().add(e.side().scale(.6)), .26, .18);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.24,.35);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.33,-.10);
    }
}
