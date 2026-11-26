package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;

public final class SpiderCeilingGoal extends Goal {
    private final Spider spider;
    private long after;
    private long until;

    public SpiderCeilingGoal(Spider spider) {
        this.spider = spider;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(spider.level() instanceof ServerLevel world) || world.getGameTime() < after
                || spider.isNoGravity() || !spider.onClimbable() || !underCeiling(world)) {
            return false;
        }
        after = world.getGameTime() + 140;
        return world.getMaxLocalRawBrightness(spider.blockPosition()) <= 7
                && EvolutionState.get(world.getServer()).level(EntityType.SPIDER) >= 3;
    }

    @Override
    public boolean canContinueToUse() {
        if (!(spider.level() instanceof ServerLevel world) || !underCeiling(world) || world.getGameTime() >= until) {
            return false;
        }
        var target = spider.getTarget();
        return target == null || spider.distanceToSqr(target) > 16;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        until = spider.level().getGameTime() + 60;
        spider.getNavigation().stop();
    }

    @Override
    public void tick() {
        spider.setDeltaMovement(0, 0.085, 0);
    }

    private boolean underCeiling(ServerLevel world) {
        BlockPos pos = BlockPos.containing(spider.getX(), spider.getBoundingBox().maxY + 0.16, spider.getZ());
        return world.hasChunkAt(pos) && world.getBlockState(pos).isFaceSturdy(world, pos, Direction.DOWN);
    }
}
