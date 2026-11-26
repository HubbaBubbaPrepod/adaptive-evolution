package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.animal.armadillo.Armadillo;

public final class ArmadilloGoal extends AnimalBehavior {
    public ArmadilloGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        Armadillo armadillo = (Armadillo) e.mob();
        if (!armadillo.canStayRolledUp()) return false;
        armadillo.rollUp();
        return true;
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.23,0);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,5,1,1.15,p->sheltered(e,p));
    }
}
