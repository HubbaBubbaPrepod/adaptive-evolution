package dev.adaptiveevolution.behavior;

public final class TraderLlamaGoal extends AnimalBehavior {
    public TraderLlamaGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        boolean nearTrader = !e.world().getEntitiesOfClass(net.minecraft.world.entity.npc.WanderingTrader.class,
                e.mob().getBoundingBox().inflate(8), trader -> trader.isAlive()).isEmpty();
        return nearTrader ? spit(e, 81, .2) : seek(e, 7, 1, 1.15, pos -> sheltered(e, pos));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return seek(e,6,1,1.22,p->sheltered(e,p));
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,7,1,1.3,p->traderNear(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().add(e.away()),.29,0);
    }
}
