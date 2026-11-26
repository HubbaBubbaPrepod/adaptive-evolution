package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class ZombieWorkGoal extends Goal {
    private final Zombie zombie;
    private Job job;
    private BlockPos site;
    private BlockState targetBlock;
    private Path route;
    private long nextSearch;
    private long deadline;
    private long finishAt;
    private int duration;

    private enum Job {
        MINE, SMELT, REPAIR, CRAFT, SAW
    }

    public ZombieWorkGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world) || zombie.getTarget() != null
                || !world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || world.getGameTime() < nextSearch) {
            return false;
        }

        nextSearch = world.getGameTime() + 70 + zombie.getRandom().nextInt(45);
        EvolutionState evolution = EvolutionState.get(world.getServer());
        ZombieRole role = ZombieRole.of(zombie, evolution.zombieLevel());
        if (role != ZombieRole.MINER && role != ZombieRole.SMITH) {
            return false;
        }

        if (role == ZombieRole.MINER && !evolution.enabled(EvolutionState.Feature.MINING)) {
            return false;
        }
        SimpleContainer supplies = ZombieSupply.of(zombie);
        if (role == ZombieRole.SMITH && supplies.countItem(Items.OAK_LOG) > 0
                && supplies.canAddItem(new ItemStack(Items.OAK_PLANKS, 4))) {
            site = zombie.blockPosition();
            job = Job.SAW;
            duration = 35;
            route = null;
            return true;
        }
        BlockPos origin = zombie.blockPosition();
        double closest = Double.MAX_VALUE;
        BlockPos nearest = null;
        Job nearestJob = null;
        Path nearestRoute = null;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-5, -2, -5), origin.offset(5, 2, 5))) {
            if (!world.hasChunkAt(pos)) {
                continue;
            }
            double distance = pos.distSqr(origin);
            if (distance >= closest || distance > 25) {
                continue;
            }
            Job candidate = jobAt(world, pos, role, supplies);
            if (candidate != null && canReachSite(world, pos)) {
                boolean close = closeEnough(pos);
                Path approach = close ? null : pathBeside(pos);
                if (!close && approach == null) {
                    continue;
                }
                nearestRoute = approach;
                closest = distance;
                nearest = pos.immutable();
                nearestJob = candidate;
            }
        }
        if (nearest == null) {
            return false;
        }

        site = nearest;
        targetBlock = world.getBlockState(nearest);
        job = nearestJob;
        duration = job == Job.MINE ? mineDuration(world, site) : job == Job.SMELT ? 120 : 42;
        route = nearestRoute;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        ServerLevel world = (ServerLevel) zombie.level();
        return job != null && zombie.getTarget() == null && world.getGameTime() < deadline && world.hasChunkAt(site)
                && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && (closeEnough() || !zombie.getNavigation().isDone());
    }

    @Override
    public void start() {
        deadline = zombie.level().getGameTime() + 220;
        finishAt = 0;
        if (route != null) {
            zombie.getNavigation().moveTo(route, 0.95);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (job == null || !closeEnough()) {
            return;
        }
        ServerLevel world = (ServerLevel) zombie.level();
        if (!world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || zombie.getTarget() != null) {
            stop();
            return;
        }
        if (finishAt == 0) {
            zombie.getNavigation().stop();
            finishAt = world.getGameTime() + duration;
        }
        Vec3 center = Vec3.atCenterOf(site);
        zombie.getLookControl().setLookAt(center.x, center.y, center.z);
        long remaining = finishAt - world.getGameTime();
        if (remaining > 0) {
            if (job == Job.MINE && remaining % 8 == 0) {
                world.destroyBlockProgress(zombie.getId(), site, (int) ((duration - remaining) * 10 / duration));
                zombie.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            return;
        }

        SimpleContainer inventory = ZombieSupply.of(zombie);
        EvolutionState evolution = EvolutionState.get(world.getServer());
        ZombieRole role = ZombieRole.of(zombie, evolution.zombieLevel());
        if (job == Job.SAW && inventory.countItem(Items.OAK_LOG) > 0) {
            ItemStack remainder = inventory.addItem(new ItemStack(Items.OAK_PLANKS, 4));
            inventory.removeItemType(Items.OAK_LOG, 1);
            if (!remainder.isEmpty()) {
                zombie.spawnAtLocation(remainder);
            }
        } else if (canReachSite(world, site) && job == jobAt(world, site, role, inventory)) {
            switch (job) {
                case MINE -> mine(world);
                case SMELT -> smelt(inventory);
                case REPAIR -> repair(inventory);
                case CRAFT -> craft(inventory);
                case SAW -> { }
            }
        }
        if (job == Job.MINE) {
            world.destroyBlockProgress(zombie.getId(), site, -1);
        }
        job = null;
    }

    @Override
    public void stop() {
        if (job == Job.MINE && site != null && zombie.level() instanceof ServerLevel world) {
            world.destroyBlockProgress(zombie.getId(), site, -1);
        }
        job = null;
        site = null;
        zombie.getNavigation().stop();
    }

    private Job jobAt(ServerLevel world, BlockPos pos, ZombieRole role, SimpleContainer inventory) {
        BlockState state = world.getBlockState(pos);
        switch (role) {
            case MINER -> {
                if (mineable(world, pos, state) && inventory.countItem(Items.COBBLESTONE) < 32
                        && inventory.countItem(Items.RAW_IRON) < 16
                        && inventory.countItem(Items.OAK_LOG) < 12) {
                    return Job.MINE;
                }
            }
            case SMITH -> {
                if (state.is(Blocks.FURNACE) && inventory.countItem(Items.RAW_IRON) > 0 && fuel(inventory) != null) {
                    return Job.SMELT;
                }
                if (state.is(BlockTags.ANVIL) && inventory.countItem(Items.IRON_INGOT) > 0 && repairable() != null) {
                    return Job.REPAIR;
                }
                if (state.is(Blocks.CRAFTING_TABLE) && recipe(inventory) != null) {
                    return Job.CRAFT;
                }
            }
            default -> {
            }
        }
        return null;
    }

    private boolean mineable(ServerLevel world, BlockPos pos, BlockState state) {
        if (pos.equals(zombie.blockPosition().below())) {
            return false;
        }
        if (state.is(Blocks.OAK_LOG)) {
            return miningTool(state).getItem() instanceof AxeItem && world.getBlockEntity(pos) == null;
        }
        ItemStack tool = miningTool(state);
        boolean resource = state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COAL_ORES)
                || (pos.getY() < world.getSeaLevel() && state.is(Blocks.STONE));
        return resource && tool.getItem() instanceof PickaxeItem && tool.isCorrectToolForDrops(state)
                && world.getBlockEntity(pos) == null && state.getDestroySpeed(world, pos) >= 0;
    }

    private int mineDuration(ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        float speed = Math.max(1, miningTool(state).getDestroySpeed(state));
        return Math.max(40, (int) Math.ceil(50 * state.getDestroySpeed(world, pos) / speed));
    }

    private void mine(ServerLevel world) {
        BlockState target = world.getBlockState(site);
        Item material = target.is(BlockTags.IRON_ORES) ? Items.RAW_IRON
                : target.is(BlockTags.COAL_ORES) ? Items.COAL
                : target.is(Blocks.OAK_LOG) ? Items.OAK_LOG : Items.COBBLESTONE;
        if (!ZombieSupply.of(zombie).canAddItem(new ItemStack(material))) {
            return;
        }
        EvolutionState evolution = EvolutionState.get(world.getServer());
        if (target == targetBlock && evolution.enabled(EvolutionState.Feature.MINING)
                && evolution.allowBlockWork(world, site) && world.destroyBlock(site, false, zombie)) {
            ZombieSupply.of(zombie).addItem(new ItemStack(material));
            ZombieSupply.passMaterial(world, zombie, material);
            ItemStack tool = miningTool(target);
            EquipmentSlot slot = tool == zombie.getOffhandItem() ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
            tool.hurtAndBreak(1, zombie, slot);
        }
    }

    private ItemStack miningTool(BlockState block) {
        return block.is(Blocks.OAK_LOG) && zombie.getOffhandItem().getItem() instanceof AxeItem
                ? zombie.getOffhandItem() : zombie.getMainHandItem();
    }

    private void smelt(SimpleContainer supplies) {
        Item fuel = fuel(supplies);
        supplies.removeItemType(Items.RAW_IRON, 1);
        supplies.removeItemType(fuel, 1);
        ItemStack leftover = supplies.addItem(new ItemStack(Items.IRON_INGOT));
        if (!leftover.isEmpty()) {
            zombie.spawnAtLocation(leftover);
        }
    }

    private static Item fuel(SimpleContainer supplies) {
        if (supplies.countItem(Items.COAL) > 0) return Items.COAL;
        return supplies.countItem(Items.CHARCOAL) > 0 ? Items.CHARCOAL : null;
    }

    private ItemStack repairable() {
        ItemStack tool = zombie.getMainHandItem();
        return (tool.is(Items.IRON_SWORD) || tool.is(Items.IRON_AXE) || tool.is(Items.IRON_PICKAXE))
                && tool.getDamageValue() >= 12 ? tool : null;
    }

    private void repair(SimpleContainer supplies) {
        ItemStack equipment = repairable();
        supplies.removeItemType(Items.IRON_INGOT, 1);
        equipment.setDamageValue(Math.max(0, equipment.getDamageValue() - equipment.getMaxDamage() / 4));
    }

    private Item recipe(SimpleContainer supplies) {
        int ingots = supplies.countItem(Items.IRON_INGOT);
        int sticks = supplies.countItem(Items.STICK);
        if (ingots >= 3 && sticks >= 2) {
            return Items.IRON_PICKAXE;
        }
        if (ingots >= 2 && sticks >= 1) {
            return Items.IRON_SWORD;
        }
        if (ingots > 0 && supplies.countItem(Items.OAK_PLANKS) >= 6) {
            return Items.SHIELD;
        }
        return null;
    }

    private void craft(SimpleContainer supplies) {
        Item result = recipe(supplies);
        if (result == Items.IRON_PICKAXE) {
            supplies.removeItemType(Items.IRON_INGOT, 3);
            supplies.removeItemType(Items.STICK, 2);
        } else if (result == Items.IRON_SWORD) {
            supplies.removeItemType(Items.IRON_INGOT, 2);
            supplies.removeItemType(Items.STICK, 1);
        } else {
            supplies.removeItemType(Items.IRON_INGOT, 1);
            supplies.removeItemType(Items.OAK_PLANKS, 6);
        }
        zombie.spawnAtLocation(new ItemStack(result));
    }

    private Path pathBeside(BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Path candidate = zombie.getNavigation().createPath(pos.relative(direction), 0);
            if (candidate != null && candidate.canReach()) {
                return candidate;
            }
        }
        return null;
    }

    private boolean closeEnough() {
        return closeEnough(site);
    }

    private boolean closeEnough(BlockPos pos) {
        return pos.distToCenterSqr(zombie.getX(), zombie.getY(0.45), zombie.getZ()) < 6.25;
    }

    private boolean canReachSite(ServerLevel world, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        var result = world.clip(new net.minecraft.world.level.ClipContext(
                zombie.getEyePosition(), center, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, zombie));
        return result.getType() == net.minecraft.world.phys.HitResult.Type.MISS || result.getBlockPos().equals(pos);
    }
}
