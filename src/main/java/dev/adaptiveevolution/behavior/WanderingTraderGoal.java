package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Llama;

public final class WanderingTraderGoal extends AnimalBehavior {
    public WanderingTraderGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 9, 2, 1.25, pos ->
                !e.world().getEntitiesOfClass(Llama.class, new net.minecraft.world.phys.AABB(pos).inflate(4),
                        llama -> llama.getType() == EntityType.TRADER_LLAMA).isEmpty());
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return seek(e,9,2,1.28,p->traderLlamaNear(e,p));
    }

    @Override
    public boolean onTactic(Encounter e) {
        return seek(e,8,2,1.33,p->sheltered(e,p));
    }
}
