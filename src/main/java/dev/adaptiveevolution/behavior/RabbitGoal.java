package dev.adaptiveevolution.behavior;

public final class RabbitGoal extends AnimalBehavior {
    public RabbitGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return impulse(e, e.away().add(e.side().scale(.9)), .37, .34);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,1,1.4,p->sheltered(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.40,.20);
    }
}
