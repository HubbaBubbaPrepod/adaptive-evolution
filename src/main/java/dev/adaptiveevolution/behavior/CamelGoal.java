package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.animal.camel.Camel;

public final class CamelGoal extends AnimalBehavior {
    public CamelGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        Camel camel = (Camel) e.mob();
        if (camel.isCamelSitting()) camel.standUpInstantly();
        return impulse(e, e.away(), .34, .16);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,10,1,1.28,p->herdNear(e,p,5));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,8,1,1.3,p->sheltered(e,p));
    }
}
