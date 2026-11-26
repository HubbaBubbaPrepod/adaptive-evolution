package dev.adaptiveevolution.behavior;

public final class IronGolemGoal extends AnimalBehavior {
    public IronGolemGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return e.mob().isWithinMeleeAttackRange(e.player()) && e.mob().canAttack(e.player())
                ? counterstep(e, .38) : impulse(e, e.side(), .24, 0);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return impulse(e,e.side(),.24,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return guardWitness(e);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().subtract(e.away().scale(.45)),.34,0);
    }
}
