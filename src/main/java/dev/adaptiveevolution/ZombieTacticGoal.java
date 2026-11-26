package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class ZombieTacticGoal extends Goal {
    private final Zombie zombie;
    private Path route;
    private ServerPlayer target;
    private long nextAttempt;
    private long stopAt;

    public ZombieTacticGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || world.getGameTime() < nextAttempt
                || !(zombie.getTarget() instanceof ServerPlayer player) || !EvolutionRules.isSurvivalPlayer(player)
                || !player.isAlive() || !zombie.getSensing().hasLineOfSight(player) || zombie.isInWater()) {
            return false;
        }

        nextAttempt = world.getGameTime() + 70 + zombie.getRandom().nextInt(30);
        EvolutionState state = EvolutionState.get(world.getServer());
        int level = state.zombieLevel();
        if (level < 1) {
            return false;
        }

        double distanceSquared = zombie.distanceToSqr(player);
        Vec3 destination;
        if (level >= 3 && distanceSquared < 81 && zombie.getHealth() < zombie.getMaxHealth() * 0.23f) {
            destination = DefaultRandomPos.getPosAway(zombie, 5, 2, player.position());
        } else if (level >= 2 && distanceSquared >= 4 && distanceSquared <= 49 && EvolutionRules.carriesShield(player)
                && state.observations(EntityType.ZOMBIE, EvolutionRules.Habit.SHIELD) >= 4) {
            Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 side = perpendicular(facing).scale(zombie.getRandom().nextBoolean() ? 2.5 : -2.5);
            destination = player.position().subtract(facing.scale(2)).add(side);
        } else if (level >= 2 && distanceSquared >= 16 && distanceSquared <= 144 && EvolutionRules.carriesBow(player)
                && state.observations(EntityType.ZOMBIE, EvolutionRules.Habit.BOW) >= 4) {
            Vec3 direction = player.position().subtract(zombie.position()).multiply(1, 0, 1).normalize();
            Vec3 side = perpendicular(direction).scale(zombie.getRandom().nextBoolean() ? 2.5 : -2.5);
            destination = zombie.position().add(direction.scale(3.5)).add(side);
        } else if (distanceSquared <= 16 && EvolutionRules.carriesBlade(player)
                && state.observations(EntityType.ZOMBIE, EvolutionRules.Habit.BLADE) >= 4
                && zombie.getRandom().nextBoolean()) {
            Vec3 away = zombie.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            double direction = zombie.getRandom().nextBoolean() ? 1.5 : -1.5;
            destination = zombie.position().add(away.scale(0.75)).add(perpendicular(away).scale(direction));
        } else {
            return false;
        }

        if (destination == null) {
            return false;
        }
        route = zombie.getNavigation().createPath(destination.x, destination.y, destination.z, 0);
        target = player;
        return route != null && route.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return target == zombie.getTarget() && target.isAlive()
                && zombie.level().getGameTime() < stopAt && !zombie.getNavigation().isDone();
    }

    @Override
    public void start() {
        stopAt = zombie.level().getGameTime() + 36;
        zombie.getNavigation().moveTo(route, 1.2);
    }

    @Override
    public void stop() {
        route = null;
        target = null;
        zombie.getNavigation().stop();
    }

    private static Vec3 perpendicular(Vec3 direction) {
        return new Vec3(-direction.z, 0, direction.x);
    }
}
