package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class SpiderAmbushGoal extends Goal {
    private final Spider spider;
    private Path route;
    private ServerPlayer target;
    private long nextAttempt;
    private long stopAt;

    public SpiderAmbushGoal(Spider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(spider.level() instanceof ServerLevel world) || world.getGameTime() < nextAttempt
                || !(spider.getTarget() instanceof ServerPlayer player) || !EvolutionRules.isSurvivalPlayer(player)
                || !player.isAlive() || !spider.getSensing().hasLineOfSight(player)
                || world.getMaxLocalRawBrightness(spider.blockPosition()) > 7) {
            return false;
        }

        nextAttempt = world.getGameTime() + 85 + spider.getRandom().nextInt(35);
        int level = EvolutionState.get(world.getServer()).level(EntityType.SPIDER);
        double distance = spider.distanceToSqr(player);
        if (level == 0 || distance < 9 || distance > 100) {
            return false;
        }

        LivingEntity distractedBy = player.getLastHurtMob();
        boolean distracted = distractedBy != null && distractedBy != spider
                && player.tickCount - player.getLastHurtMobTimestamp() <= 60;
        if (level < 2 || !distracted) {
            Vec3 fromPlayer = spider.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            if (Vec3.directionFromRotation(0, player.getYRot()).dot(fromPlayer) < 0.3) {
                return false;
            }
        }

        Vec3 facing = Vec3.directionFromRotation(0, player.getYRot());
        double offset = spider.getRandom().nextBoolean() ? 1.75 : -1.75;
        Vec3 rear = player.position().subtract(facing.scale(2.8))
                .add(-facing.z * offset, 0, facing.x * offset);
        route = spider.getNavigation().createPath(rear.x, rear.y, rear.z, 0);
        target = player;
        return route != null && route.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return target == spider.getTarget() && target.isAlive() && spider.level().getGameTime() < stopAt
                && !spider.getNavigation().isDone();
    }

    @Override
    public void start() {
        stopAt = spider.level().getGameTime() + 48;
        spider.getNavigation().moveTo(route, 0.95);
    }

    @Override
    public void stop() {
        target = null;
        route = null;
        spider.getNavigation().stop();
    }
}
