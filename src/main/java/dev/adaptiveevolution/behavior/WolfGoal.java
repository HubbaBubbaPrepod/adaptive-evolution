package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.TamableAnimal;

public final class WolfGoal extends AnimalBehavior {
    public WolfGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        if (e.mob() instanceof TamableAnimal pet && pet.isOwnedBy(e.player())) {
            return impulse(e, e.away(), .27, 0);
        }
        if (e.stage() >= 2) rally(e, 6, 2);
        return counterstep(e, .29);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.side(),.26,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return rallyOrEvade(e,6,2);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().subtract(e.away().scale(.35)),.33,0);
    }
}
