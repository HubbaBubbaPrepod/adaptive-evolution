package dev.adaptiveevolution;

import java.util.EnumSet;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class ZombieShieldGoal extends Goal {
    private final Zombie zombie;
    private long lowerAt;
    private long nextBlock;
    private long nextCoverSearch;
    private Zombie miner;
    private Path coverPath;
    private Vec3 coverPosition;
    private Vec3 coverThreat;

    public ZombieShieldGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || world.getGameTime() < nextBlock
                || zombie.isUsingItem() || !zombie.getOffhandItem().is(Items.SHIELD)) {
            return false;
        }
        int level = EvolutionState.get(world.getServer()).zombieLevel();
        LivingEntity target = zombie.getTarget();
        if (level == 4 && ZombieRole.of(zombie, level) == ZombieRole.GUARD
                && world.getGameTime() >= nextCoverSearch) {
            nextCoverSearch = world.getGameTime() + 10;
            var report = SettlementState.raidTarget(world, zombie);
            Vec3 threat = visibleTarget(target, 144) ? target.getEyePosition()
                    : report == null ? null : Vec3.atCenterOf(report.above());
            if (threat != null && zombie.distanceToSqr(threat) <= 144 && findCover(world, threat)) {
                return true;
            }
        }
        return level >= 2 && canGuard();
    }

    @Override
    public boolean canContinueToUse() {
        if (miner != null) {
            return miner.isAlive() && ((ZombieBreach) miner).adaptiveEvolution$getBreach() != null
                    && zombie.distanceToSqr(miner) < 36 && zombie.getOffhandItem().is(Items.SHIELD)
                    && zombie.distanceToSqr(coverThreat) <= 144 && zombie.level().getGameTime() < lowerAt
                    && (zombie.isUsingItem() || inPosition() || !zombie.getNavigation().isDone());
        }
        return zombie.isUsingItem() && zombie.getUsedItemHand() == InteractionHand.OFF_HAND
                && zombie.level().getGameTime() < lowerAt && canGuard();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        long now = zombie.level().getGameTime();
        if (miner != null) {
            lowerAt = now + 90;
            nextBlock = now + 20;
            if (inPosition()) {
                raiseShield();
            } else {
                zombie.getNavigation().moveTo(coverPath, 1.2);
            }
            return;
        }
        lowerAt = now + 20;
        nextBlock = now + 65 + zombie.getRandom().nextInt(21);
        raiseShield();
    }

    private void raiseShield() {
        zombie.getNavigation().stop();
        zombie.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override
    public void tick() {
        if (miner != null && inPosition() && !zombie.isUsingItem()) {
            raiseShield();
        }
        LivingEntity target = zombie.getTarget();
        if (miner != null) {
            zombie.lookAt(Anchor.EYES, coverThreat);
        } else if (target != null) {
            zombie.lookAt(Anchor.EYES, target.getEyePosition());
        }
    }

    @Override
    public void stop() {
        if (miner != null) {
            zombie.getNavigation().stop();
        }
        miner = null;
        coverPath = null;
        coverPosition = null;
        coverThreat = null;
        if (zombie.isUsingItem() && zombie.getUsedItemHand() == InteractionHand.OFF_HAND) {
            zombie.releaseUsingItem();
        }
    }

    private boolean canGuard() {
        return zombie.getOffhandItem().is(Items.SHIELD) && visibleTarget(zombie.getTarget(), 25);
    }

    private boolean visibleTarget(LivingEntity target, double reachSquared) {
        return EvolutionRules.isSurvivalPlayer(target) && target.isAlive() && zombie.distanceToSqr(target) <= reachSquared
                && zombie.getSensing().hasLineOfSight(target);
    }

    private boolean findCover(ServerLevel world, Vec3 threat) {
        for (Zombie ally : world.getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(5, 2, 5),
                candidate -> candidate.getType() == EntityType.ZOMBIE && candidate.isAlive()
                        && ((ZombieBreach) candidate).adaptiveEvolution$getBreach() != null)) {
            Vec3 toward = threat.subtract(ally.position()).multiply(1, 0, 1);
            if (toward.horizontalDistanceSqr() < 4) {
                continue;
            }
            Vec3 forward = toward.normalize();
            Vec3 flank = new Vec3(-forward.z, 0, forward.x);
            Vec3 front = ally.position().add(forward.scale(1.35));
            // A wall can occupy the direct cover position. Try either shoulder before giving up.
            for (Vec3 position : new Vec3[]{front, ally.position().add(forward.scale(0.45)).add(flank),
                    ally.position().add(forward.scale(0.45)).subtract(flank)}) {
                boolean near = zombie.distanceToSqr(position) <= 0.64;
                if (!near && world.getBlockCollisions(zombie,
                        zombie.getBoundingBox().move(position.subtract(zombie.position()))).iterator().hasNext()) {
                    continue;
                }
                Path path = near ? null : zombie.getNavigation().createPath(position.x, position.y, position.z, 0);
                if (!near && (path == null || !path.canReach())) {
                    continue;
                }
                miner = ally;
                coverPosition = position;
                coverThreat = threat;
                coverPath = path;
                return true;
            }
        }
        return false;
    }

    private boolean inPosition() {
        return zombie.distanceToSqr(coverPosition) <= 0.64;
    }
}
