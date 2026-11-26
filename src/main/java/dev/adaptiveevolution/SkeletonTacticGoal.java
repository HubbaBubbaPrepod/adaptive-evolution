package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SkeletonTacticGoal extends Goal {
    private final AbstractSkeleton skeleton;
    private Path route;
    private long after;
    private long until;

    public SkeletonTacticGoal(AbstractSkeleton skeleton) {
        this.skeleton = skeleton;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(skeleton.level() instanceof ServerLevel world) || world.getGameTime() < after
                || !(skeleton.getTarget() instanceof ServerPlayer player) || !EvolutionRules.isSurvivalPlayer(player)
                || !player.isAlive() || !skeleton.getMainHandItem().is(Items.BOW) || !skeleton.hasLineOfSight(player)) {
            return false;
        }
        after = world.getGameTime() + 75 + skeleton.getRandom().nextInt(35);
        EvolutionState state = EvolutionState.get(world.getServer());
        int level = state.level(EntityType.SKELETON);
        double distance = skeleton.distanceToSqr(player);
        if (level < 2 || distance > 144) {
            return false;
        }

        boolean wantsCover = level >= 3 && EvolutionRules.carriesBow(player)
                && state.observations(EntityType.SKELETON, EvolutionRules.Habit.BOW) >= 4;
        if (distance > 25 && !wantsCover) {
            return false;
        }
        Vec3 retreat = DefaultRandomPos.getPosAway(skeleton, 5, 2, player.position());
        for (int attempt = 0; wantsCover && attempt < 3; attempt++) {
            Vec3 candidate = DefaultRandomPos.getPosAway(skeleton, 5, 2, player.position());
            if (candidate != null && world.clip(new ClipContext(player.getEyePosition(), candidate.add(0, 1.4, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.BLOCK) {
                retreat = candidate;
                break;
            }
        }
        if (retreat == null) {
            return false;
        }
        route = skeleton.getNavigation().createPath(retreat.x, retreat.y, retreat.z, 0);
        return route != null && route.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return skeleton.getTarget() != null && !skeleton.getNavigation().isDone()
                && skeleton.level().getGameTime() < until;
    }

    @Override
    public void start() {
        until = skeleton.level().getGameTime() + 36;
        skeleton.getNavigation().moveTo(route, 1.18);
    }

    @Override
    public void stop() {
        route = null;
        skeleton.getNavigation().stop();
    }
}
