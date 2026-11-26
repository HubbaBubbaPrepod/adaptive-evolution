package dev.adaptiveevolution;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Searches nearby reachable chests for one useful equipment upgrade. */
public final class ZombieChestGoal extends Goal {
    private static final double REACH_SQUARED = 6.25;
    private final Zombie zombie;
    private BlockPos target;
    private Path route;
    private long nextSearch;
    private long giveUpAt;

    public ZombieChestGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || world.getGameTime() < nextSearch) {
            return false;
        }
        nextSearch = world.getGameTime() + 100 + zombie.getRandom().nextInt(80);
        int level = eligibleLevel(world);
        if (level == 0) {
            return false;
        }
        double best = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.withinManhattan(zombie.blockPosition(), 4, 1, 4)) {
            double distance = distanceTo(pos);
            if (distance >= best || !world.hasChunkAt(pos) || !world.getBlockState(pos).is(Blocks.CHEST)
                    || !visible(world, pos)) {
                continue;
            }
            ChestBlockEntity chest = availableChest(world, pos);
            if (chest == null || (chest.getLootTable() == null && upgradeIn(chest, level) < 0)) {
                continue;
            }
            Path path = distance <= REACH_SQUARED ? null : pathBeside(pos);
            if (distance > REACH_SQUARED && path == null) {
                continue;
            }
            target = pos.immutable();
            route = path;
            best = distance;
        }
        return target != null;
    }

    @Override
    public void start() {
        giveUpAt = zombie.level().getGameTime() + 80;
        if (route != null) {
            zombie.getNavigation().moveTo(route, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && zombie.level() instanceof ServerLevel world && eligibleLevel(world) > 0
                && world.getGameTime() < giveUpAt
                && (distanceTo(target) <= REACH_SQUARED || !zombie.getNavigation().isDone());
    }

    @Override
    public void tick() {
        if (target == null || distanceTo(target) > REACH_SQUARED || !(zombie.level() instanceof ServerLevel world)) {
            return;
        }
        int level = eligibleLevel(world);
        ChestBlockEntity chest = level > 0 && visible(world, target) ? availableChest(world, target) : null;
        if (chest != null) {
            chest.unpackLootTable(null);
            int slot = upgradeIn(chest, level);
            if (slot >= 0 && !zombie.equipItemIfPossible(chest.getItem(slot)).isEmpty()) {
                chest.removeItem(slot, 1);
                chest.setChanged();
            }
        }
        target = null;
    }

    @Override
    public void stop() {
        target = null;
        route = null;
        zombie.getNavigation().stop();
    }

    private int eligibleLevel(ServerLevel world) {
        if (zombie.getTarget() != null || zombie.isBaby()
                || !world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return 0;
        }
        EvolutionState state = EvolutionState.get(world.getServer());
        int level = state.zombieLevel();
        return level >= 3 && state.enabled(EvolutionState.Feature.LOOTING) ? level : 0;
    }

    private ChestBlockEntity availableChest(ServerLevel world, BlockPos pos) {
        if (!world.hasChunkAt(pos) || !world.getWorldBorder().isWithinBounds(pos)) {
            return null;
        }
        var state = world.getBlockState(pos);
        if (!state.is(Blocks.CHEST) || state.getValue(ChestBlock.WATERLOGGED)
                || ChestBlock.isChestBlockedAt(world, pos)
                || !(world.getBlockEntity(pos) instanceof ChestBlockEntity chest)
                || !unlocked(chest)) {
            return null;
        }
        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos partner = pos.relative(ChestBlock.getConnectedDirection(state));
            if (!world.hasChunkAt(partner) || !world.getWorldBorder().isWithinBounds(partner)
                    || ChestBlock.isChestBlockedAt(world, partner)
                    || !(world.getBlockEntity(partner) instanceof ChestBlockEntity other) || !unlocked(other)) {
                return null;
            }
        }
        return chest;
    }

    private static boolean unlocked(ChestBlockEntity chest) {
        return LockCode.NO_LOCK.equals(chest.collectComponents().getOrDefault(DataComponents.LOCK, LockCode.NO_LOCK));
    }

    private int upgradeIn(ChestBlockEntity chest, int level) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack item = chest.getItem(slot);
            if (ZombieEquipment.upgradeSlot(zombie, item, level) != null && zombie.canHoldItem(item)) {
                return slot;
            }
        }
        return -1;
    }

    private Path pathBeside(BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Path path = zombie.getNavigation().createPath(pos.relative(direction), 0);
            if (path != null && path.canReach()) {
                return path;
            }
        }
        return null;
    }

    private boolean visible(ServerLevel world, BlockPos pos) {
        var hit = world.clip(new ClipContext(zombie.getEyePosition(), Vec3.atCenterOf(pos),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    private double distanceTo(BlockPos pos) {
        return pos.distToCenterSqr(zombie.getX(), zombie.getY(0.5), zombie.getZ());
    }
}
