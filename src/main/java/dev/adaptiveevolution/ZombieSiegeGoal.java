package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ZombieSiegeGoal extends Goal {
    private final Zombie zombie;
    private Vec3 lastSight;
    private long sightExpires;
    private long nextPlan;
    private long startedAt;
    private int duration;
    private BlockPos work;
    private BlockState original;
    private Item material;

    public ZombieSiegeGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || world.getGameTime() < nextPlan
                || zombie.isInWater()) {
            return false;
        }

        long now = world.getGameTime();
        nextPlan = now + 12;
        EvolutionState state = EvolutionState.get(world.getServer());
        int level = state.zombieLevel();
        if (level < 2 || !enabled(world, state)) {
            return false;
        }

        LivingEntity target = zombie.getTarget();
        boolean seesTarget = EvolutionRules.isSurvivalPlayer(target) && target.isAlive()
                && zombie.distanceToSqr(target) <= 144 && zombie.getSensing().hasLineOfSight(target);
        if (seesTarget) {
            lastSight = target.getEyePosition();
            sightExpires = now + 180;
            if (level == 4) {
                SettlementState.reportSight(world, zombie, target.blockPosition());
            }
        }
        if (level == 4 && (lastSight == null || now >= sightExpires)) {
            BlockPos report = SettlementState.raidTarget(world, zombie);
            if (report != null) {
                lastSight = Vec3.atCenterOf(report.above());
                sightExpires = now + 60;
            }
        }
        if (lastSight == null || now >= sightExpires || zombie.distanceToSqr(lastSight) > 100) {
            return false;
        }

        Path route = zombie.getNavigation().getPath();
        if (route != null && route.canReach() && !route.isDone()) {
            return false;
        }

        BlockHitResult obstruction = world.clip(new ClipContext(zombie.getEyePosition(), lastSight,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
        if (obstruction.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = obstruction.getBlockPos();
            if (world.hasChunkAt(pos) && inReach(pos) && canBreak(world, pos, level)) {
                work = pos;
                original = world.getBlockState(pos);
                material = null;
                state.observe(zombie.getType(), EvolutionRules.Habit.BARRIER);
                duration = Math.max(45, (int) (35 * original.getDestroySpeed(world, work)
                        / Math.max(1, zombie.getMainHandItem().getDestroySpeed(original))));
                return true;
            }
        }

        if (level >= 3) {
            return planPlacement(world);
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        ServerLevel world = (ServerLevel) zombie.level();
        return work != null && inReach(work) && world.getGameTime() < startedAt + duration + 20
                && world.hasChunkAt(work) && world.getBlockState(work) == original
                && enabled(world, EvolutionState.get(world.getServer()));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        startedAt = zombie.level().getGameTime();
        nextPlan = startedAt + duration + 55;
        zombie.getNavigation().stop();
        if (material == null && zombie.level() instanceof ServerLevel world
                && ZombieRole.of(zombie, EvolutionState.get(world.getServer()).zombieLevel()) == ZombieRole.MINER) {
            ((ZombieBreach) zombie).adaptiveEvolution$setBreach(work);
        }
    }

    @Override
    public void tick() {
        if (work == null) {
            return;
        }
        ServerLevel world = (ServerLevel) zombie.level();
        long elapsed = world.getGameTime() - startedAt;
        Vec3 center = Vec3.atCenterOf(work);
        zombie.getLookControl().setLookAt(center.x, center.y, center.z);

        if (elapsed < duration) {
            if (elapsed % 8 == 0) {
                zombie.swing(InteractionHand.MAIN_HAND);
                if (material == null) {
                    world.destroyBlockProgress(zombie.getId(), work, (int) (elapsed * 10 / duration));
                }
            }
            return;
        }

        EvolutionState state = EvolutionState.get(world.getServer());
        if (enabled(world, state) && world.hasChunkAt(work) && world.getBlockState(work) == original && inReach(work)) {
            if (material == null && canBreak(world, work, state.zombieLevel()) && canSeeWork(world)
                    && state.allowBlockWork(world, work)) {
                breakBlock(world);
            } else if (material != null && canPlace(world, work) && state.allowBlockWork(world, work)) {
                placeBlock(world);
            }
        }
        stop();
    }

    @Override
    public void stop() {
        ((ZombieBreach) zombie).adaptiveEvolution$setBreach(null);
        if (work != null && material == null && zombie.level() instanceof ServerLevel world) {
            world.destroyBlockProgress(zombie.getId(), work, -1);
        }
        work = null;
        material = null;
    }

    private boolean planPlacement(ServerLevel world) {
        var supplies = ZombieSupply.of(zombie);
        Item available = supplies.countItem(Items.COBBLESTONE) > 0 ? Items.COBBLESTONE
                : supplies.countItem(Items.DIRT) > 0 ? Items.DIRT : null;
        if (available == null || !zombie.onGround()) {
            return false;
        }
        Vec3 toward = lastSight.subtract(zombie.position());
        Direction direction = Math.abs(toward.x) >= Math.abs(toward.z)
                ? (toward.x >= 0 ? Direction.EAST : Direction.WEST)
                : (toward.z >= 0 ? Direction.SOUTH : Direction.NORTH);
        BlockPos forward = zombie.blockPosition().relative(direction);
        BlockPos proposed = forward.below();
        if (world.getBlockState(proposed).isFaceSturdy(world, proposed, Direction.UP)
                && lastSight.y - zombie.getEyeY() > 1.4) {
            proposed = forward;
        }
        if (!canPlace(world, proposed)) {
            return false;
        }
        work = proposed;
        original = world.getBlockState(work);
        material = available;
        duration = 25;
        return true;
    }

    private boolean canPlace(ServerLevel world, BlockPos pos) {
        if (!world.hasChunkAt(pos) || !world.isInWorldBounds(pos) || !world.getBlockState(pos).isAir()
                || !world.getFluidState(pos).isEmpty() || !inReach(pos)
                || !world.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            BlockPos support = pos.relative(direction);
            if (world.hasChunkAt(support)
                    && world.getBlockState(support).isFaceSturdy(world, support, direction.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    private boolean canBreak(ServerLevel world, BlockPos pos, int level) {
        BlockState block = world.getBlockState(pos);
        if (world.getBlockEntity(pos) != null || block.getDestroySpeed(world, pos) < 0) {
            return false;
        }
        if (block.is(BlockTags.WOODEN_DOORS) || block.is(BlockTags.PLANKS) || block.is(BlockTags.DIRT)) {
            return true;
        }
        return level >= 3 && ZombieRole.of(zombie, level) == ZombieRole.MINER
                && (block.is(Blocks.STONE) || block.is(Blocks.COBBLESTONE) || block.is(Blocks.STONE_BRICKS))
                && zombie.getMainHandItem().getItem() instanceof PickaxeItem
                && zombie.getMainHandItem().isCorrectToolForDrops(block);
    }

    private boolean canSeeWork(ServerLevel world) {
        BlockHitResult hit = world.clip(new ClipContext(zombie.getEyePosition(), Vec3.atCenterOf(work),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(work);
    }

    private void breakBlock(ServerLevel world) {
        if (world.destroyBlock(work, true, zombie) && zombie.getMainHandItem().isDamageableItem()) {
            zombie.getMainHandItem().hurtAndBreak(1, zombie, EquipmentSlot.MAINHAND);
        }
    }

    private void placeBlock(ServerLevel world) {
        ItemStack paid = ZombieSupply.of(zombie).removeItemType(material, 1);
        if (paid.isEmpty()) {
            return;
        }
        Block block = material == Items.COBBLESTONE ? Blocks.COBBLESTONE : Blocks.DIRT;
        if (!world.setBlockAndUpdate(work, block.defaultBlockState())) {
            ZombieSupply.of(zombie).addItem(paid);
        }
    }

    private boolean inReach(BlockPos pos) {
        return zombie.distanceToSqr(Vec3.atCenterOf(pos)) <= 9;
    }

    private static boolean enabled(ServerLevel world, EvolutionState state) {
        return world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && state.enabled(EvolutionState.Feature.SIEGES);
    }
}
