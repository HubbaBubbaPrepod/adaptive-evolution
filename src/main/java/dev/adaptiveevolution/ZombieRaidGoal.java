package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.pathfinder.Path;

public final class ZombieRaidGoal extends Goal {
    private final Zombie zombie;
    private Path route;
    private long nextDispatch;
    private long stopsAt;

    public ZombieRaidGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || zombie.getTarget() != null
                || world.getGameTime() < nextDispatch) {
            return false;
        }
        nextDispatch = world.getGameTime() + 100 + zombie.getRandom().nextInt(60);
        if (EvolutionState.get(world.getServer()).zombieLevel() < 4 || ZombieRole.of(zombie, 4) == ZombieRole.SMITH) {
            return false;
        }
        BlockPos threat = SettlementState.raidTarget(world, zombie);
        if (threat == null || threat.distSqr(zombie.blockPosition()) < 16) {
            return false;
        }
        route = zombie.getNavigation().createPath(threat, 1);
        return route != null;
    }

    @Override
    public boolean canContinueToUse() {
        return zombie.getTarget() == null && !zombie.getNavigation().isDone()
                && zombie.level().getGameTime() < stopsAt;
    }

    @Override
    public void start() {
        stopsAt = zombie.level().getGameTime() + 125;
        zombie.getNavigation().moveTo(route, ZombieRole.of(zombie, 4) == ZombieRole.MARKSMAN ? 0.8 : 1.05);
    }

    @Override
    public void stop() {
        route = null;
        zombie.getNavigation().stop();
    }
}
