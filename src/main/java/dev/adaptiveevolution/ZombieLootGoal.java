package dev.adaptiveevolution;

import java.util.EnumSet;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameRules;

public final class ZombieLootGoal extends Goal {
    private static final double PICKUP_DISTANCE_SQUARED = 2.25;

    private final Zombie zombie;
    private final Consumer<ItemEntity> loot;
    private ItemEntity target;
    private long nextSearch;
    private long giveUpAt;

    public ZombieLootGoal(Zombie zombie, Consumer<ItemEntity> loot) {
        this.zombie = zombie;
        this.loot = loot;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || !canSearch(world) || world.getGameTime() < nextSearch) {
            return false;
        }

        nextSearch = world.getGameTime() + 20 + zombie.getRandom().nextInt(20);
        int level = EvolutionState.get(world.getServer()).zombieLevel();
        if (level == 0) {
            return false;
        }

        double closest = 64;
        for (ItemEntity item : world.getEntitiesOfClass(ItemEntity.class, zombie.getBoundingBox().inflate(8, 2, 8),
                candidate -> candidate.isAlive() && !candidate.hasPickUpDelay())) {
            double distance = zombie.distanceToSqr(item);
            if (distance < closest && (ZombieEquipment.upgradeSlot(zombie, item.getItem(), level) != null
                    || ZombieSupply.canCollect(zombie, item.getItem(), level))
                    && zombie.hasLineOfSight(item)) {
                target = item;
                closest = distance;
            }
        }
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        ServerLevel world = (ServerLevel) zombie.level();
        return target != null && target.isAlive() && !target.hasPickUpDelay() && canSearch(world)
                && world.getGameTime() < giveUpAt && zombie.distanceToSqr(target) < 100
                && (canReachItem() || !zombie.getNavigation().isDone());
    }

    @Override
    public void start() {
        giveUpAt = zombie.level().getGameTime() + 80;
        zombie.getNavigation().moveTo(target, 1.0);
    }

    @Override
    public void tick() {
        if (target != null && target.isAlive() && !target.hasPickUpDelay() && canReachItem()) {
            if (zombie.level() instanceof ServerLevel world) {
                int level = EvolutionState.get(world.getServer()).zombieLevel();
                if (ZombieSupply.canCollect(zombie, target.getItem(), level)) {
                    ZombieSupply.collect(zombie, target);
                } else {
                    loot.accept(target);
                }
            }
            target = null;
        }
    }

    @Override
    public void stop() {
        target = null;
        zombie.getNavigation().stop();
    }

    private boolean canReachItem() {
        return zombie.distanceToSqr(target) <= PICKUP_DISTANCE_SQUARED && zombie.hasLineOfSight(target);
    }

    private boolean canSearch(ServerLevel world) {
        return zombie.getTarget() == null && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }
}
