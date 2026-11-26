package dev.adaptiveevolution.behavior;

public final class ZombieHorseGoal extends AnimalBehavior {
    public ZombieHorseGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away().scale(.4).add(e.side()), .34, 0);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,8,1,1.23,p->e.world().getMaxLocalRawBrightness(p)<8);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.away(),.36,.15);
    }
}
