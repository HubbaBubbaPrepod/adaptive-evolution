package dev.adaptiveevolution;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SettlementState extends SavedData {
    private static final Factory<SettlementState> TYPE =
            new Factory<>(SettlementState::new, SettlementState::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private static final BlockPos WAREHOUSE = new BlockPos(0, 0, 2);
    private static final int MAX_SITES = 32;
    private static final int FOUNDATION_COBBLE = 8;
    private static final int FOUNDATION_PLANKS = 4;
    private static final int MEMBER_RANGE = 12;

    private record Structure(BlockPos offset, Block block, Item resource, int cost) {}

    private static final List<Structure> STRUCTURES = List.of(
            new Structure(new BlockPos(2, 0, 0), Blocks.CRAFTING_TABLE, Items.OAK_PLANKS, 4),
            new Structure(new BlockPos(-2, 0, 0), Blocks.FURNACE, Items.COBBLESTONE, 8),
            new Structure(WAREHOUSE, Blocks.BARREL, Items.OAK_PLANKS, 7),
            new Structure(new BlockPos(-2, 0, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1),
            new Structure(new BlockPos(-1, 0, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1),
            new Structure(new BlockPos(1, 0, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1),
            new Structure(new BlockPos(2, 0, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1),
            new Structure(new BlockPos(-2, 1, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1),
            new Structure(new BlockPos(2, 1, -2), Blocks.COBBLESTONE, Items.COBBLESTONE, 1)
    );

    private static final List<Item> DONATIONS = List.of(Items.COBBLESTONE, Items.OAK_PLANKS,
            Items.RAW_IRON, Items.IRON_INGOT, Items.COAL, Items.STICK);

    private static final class Camp {
        final UUID id;
        final ResourceLocation dimension;
        final BlockPos center;
        final SimpleContainer reserves = new SimpleContainer(9);
        int built;
        int population;
        BlockPos threat;
        long threatUntil;

        Camp(UUID id, ResourceLocation dimension, BlockPos center) {
            this.id = id;
            this.dimension = dimension;
            this.center = center;
        }

        boolean in(ServerLevel world) {
            return dimension.equals(world.dimension().location());
        }
    }

    private final List<Camp> camps = new ArrayList<>();

    private SettlementState() {}

    public static SettlementState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE, "adaptive_evolution_settlements");
    }

    public static void visit(ServerLevel world, Zombie zombie) {
        EvolutionState evolution = EvolutionState.get(world.getServer());
        if (evolution.zombieLevel() < 4 || !allowed(world, evolution) || zombie.isBaby() || zombie.getTarget() != null) {
            return;
        }

        SettlementState state = get(world.getServer());
        Camp camp = state.near(world, zombie.blockPosition(), MEMBER_RANGE);
        if (camp != null) {
            state.deposit(world, camp, zombie);
        } else if (ZombieRole.of(zombie, 4) == ZombieRole.SMITH) {
            state.found(world, zombie);
        }
    }

    private void found(ServerLevel world, Zombie founder) {
        BlockPos center = founder.blockPosition();
        if (camps.size() >= MAX_SITES || near(world, center, 64) != null || world.getMaxLocalRawBrightness(center) > 7) {
            return;
        }

        List<Zombie> members = inhabitants(world, center, 8);
        if (members.size() < 3 || !clearFor(world, center.offset(2, 0, 0))
                || !clearFor(world, center.offset(-2, 0, 0))
                || !clearFor(world, center.offset(WAREHOUSE))) {
            return;
        }

        int cobble = 0;
        int wood = 0;
        for (Zombie member : members) {
            cobble += ZombieSupply.of(member).countItem(Items.COBBLESTONE);
            wood += ZombieSupply.of(member).countItem(Items.OAK_PLANKS);
        }
        if (cobble < FOUNDATION_COBBLE || wood < FOUNDATION_PLANKS) {
            return;
        }
        Camp camp = new Camp(UUID.randomUUID(), world.dimension().location(), center);
        camp.population = members.size();
        members.stream().limit(8).forEach(Zombie::setPersistenceRequired);
        int remainingCobble = FOUNDATION_COBBLE;
        int remainingPlanks = FOUNDATION_PLANKS;
        for (Zombie member : members) {
            remainingCobble -= transfer(ZombieSupply.of(member), camp.reserves, Items.COBBLESTONE, remainingCobble);
            remainingPlanks -= transfer(ZombieSupply.of(member), camp.reserves, Items.OAK_PLANKS, remainingPlanks);
        }
        camps.add(camp);
        setDirty();
    }

    private void deposit(ServerLevel world, Camp camp, Zombie member) {
        if (!world.hasChunkAt(camp.center)) {
            return;
        }
        Container stock = warehouse(world, camp);
        BlockPos delivery = stock == camp.reserves ? camp.center : camp.center.offset(WAREHOUSE);
        if (delivery.distToCenterSqr(member.getX(), member.getY(), member.getZ()) > 25) {
            return;
        }
        var hit = world.clip(new ClipContext(member.getEyePosition(), Vec3.atCenterOf(delivery),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, member));
        if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(delivery)) {
            return;
        }
        boolean smith = ZombieRole.of(member, 4) == ZombieRole.SMITH;
        if (smith && stock != camp.reserves) {
            for (Item material : List.of(Items.RAW_IRON, Items.COAL, Items.IRON_INGOT, Items.STICK, Items.OAK_PLANKS)) {
                if (transfer(stock, ZombieSupply.of(member), material,
                        workshopReserve(material) - ZombieSupply.of(member).countItem(material)) > 0) {
                    setDirty();
                    return;
                }
            }
        }
        for (Item item : DONATIONS) {
            int reserve = item == Items.COBBLESTONE ? 4 : smith ? workshopReserve(item) : 0;
            int amount = Math.min(8, ZombieSupply.of(member).countItem(item) - reserve);
            if (transfer(ZombieSupply.of(member), stock, item, amount) > 0) {
                setDirty();
                break;
            }
        }
    }

    private static int workshopReserve(Item item) {
        if (item == Items.IRON_INGOT) return 3;
        if (item == Items.RAW_IRON || item == Items.COAL || item == Items.STICK) return 2;
        return item == Items.OAK_PLANKS ? 6 : 0;
    }

    public static void tick(ServerLevel world) {
        if (world.getGameTime() % 100 != 0) {
            return;
        }
        EvolutionState evolution = EvolutionState.get(world.getServer());
        if (evolution.zombieLevel() < 4 || !allowed(world, evolution)) {
            return;
        }

        SettlementState state = get(world.getServer());
        for (Camp camp : state.camps) {
            if (camp.in(world) && world.hasChunkAt(camp.center)) {
                state.develop(world, evolution, camp);
            }
        }
    }

    private void develop(ServerLevel world, EvolutionState evolution, Camp camp) {
        int population = inhabitants(world, camp.center, MEMBER_RANGE).size();
        if (population != camp.population) {
            camp.population = population;
            setDirty();
        }
        if (population < 2) {
            return;
        }

        Container stock = warehouse(world, camp);
        if (stock != camp.reserves) {
            for (Item item : DONATIONS) {
                if (transfer(camp.reserves, stock, item, 64) > 0) {
                    setDirty();
                }
            }
        }

        defendTerritory(world, evolution, camp);
        for (int i = 0; i < STRUCTURES.size(); i++) {
            Structure structure = STRUCTURES.get(i);
            BlockPos pos = camp.center.offset(structure.offset());
            if (!world.hasChunkAt(pos)) {
                continue;
            }
            int bit = 1 << i;
            if (world.getBlockState(pos).is(structure.block())
                    && (structure.block() != Blocks.BARREL || ownedBarrel(world, camp) != null)) {
                if ((camp.built & bit) == 0) {
                    camp.built |= bit;
                    setDirty();
                }
                continue;
            }
            if ((camp.built & bit) != 0) {
                camp.built &= ~bit;
                setDirty();
            }
            if (stock.countItem(structure.resource()) >= structure.cost() && clearFor(world, pos)
                    && evolution.allowBlockWork(world, pos)
                    && world.setBlockAndUpdate(pos, structure.block().defaultBlockState())) {
                take(stock, structure.resource(), structure.cost());
                if (structure.block() == Blocks.BARREL && world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
                    ((WarehouseOwnership) barrel).adaptiveEvolution$markWarehouse(camp.id);
                }
                camp.built |= bit;
                setDirty();
                return;
            }
        }
    }

    private static void defendTerritory(ServerLevel world, EvolutionState evolution, Camp camp) {
        if (evolution.level(EntityType.PIGLIN) < 2 || camp.population < 3) {
            return;
        }
        var trespassers = world.getEntitiesOfClass(net.minecraft.world.entity.monster.piglin.Piglin.class,
                new AABB(camp.center).inflate(4), piglin -> piglin.isAlive() && !piglin.isBaby());
        if (!trespassers.isEmpty()) {
            for (Zombie guard : inhabitants(world, camp.center, 8)) {
                if (ZombieRole.of(guard, 4) == ZombieRole.GUARD && guard.getTarget() == null) {
                    for (var piglin : trespassers) {
                        if (guard.hasLineOfSight(piglin) && guard.canAttack(piglin)) {
                            guard.setTarget(piglin);
                            return;
                        }
                    }
                }
            }
        }
    }

    public static void reportSight(ServerLevel world, Zombie observer, BlockPos playerPosition) {
        EvolutionState evolution = EvolutionState.get(world.getServer());
        if (evolution.zombieLevel() < 4 || !allowed(world, evolution)) {
            return;
        }
        SettlementState state = get(world.getServer());
        Camp camp = state.near(world, observer.blockPosition(), 20);
        long now = world.getGameTime();
        if (camp != null && (camp.threat == null || camp.threatUntil - now < 500 || camp.threat.distSqr(playerPosition) > 9)) {
            camp.threat = playerPosition.immutable();
            camp.threatUntil = now + 600;
            state.setDirty();
        }
    }

    public static BlockPos raidTarget(ServerLevel world, Zombie zombie) {
        if (!allowed(world, EvolutionState.get(world.getServer()))) {
            return null;
        }
        Camp camp = get(world.getServer()).near(world, zombie.blockPosition(), 24);
        if (camp == null || camp.threat == null || camp.threatUntil <= world.getGameTime()
                || Integer.bitCount(camp.built) < 3 || camp.population < 3 || !world.hasChunkAt(camp.threat)) {
            return null;
        }
        return camp.threat;
    }

    public String summary(ServerLevel world) {
        StringBuilder message = new StringBuilder("Zombie settlements");
        int count = 0;
        for (Camp camp : camps) {
            if (camp.in(world)) {
                message.append(" | ").append(camp.center.toShortString()).append(" (")
                        .append(camp.population).append(" zombies, ").append(Integer.bitCount(camp.built))
                        .append('/').append(STRUCTURES.size()).append(" structures)");
                count++;
            }
        }
        return count == 0 ? "No zombie settlements in this dimension" : message.toString();
    }

    private Camp near(ServerLevel world, BlockPos pos, int radius) {
        Camp nearest = null;
        double best = (double) radius * radius;
        for (Camp camp : camps) {
            double distance = camp.center.distSqr(pos);
            if (camp.in(world) && distance <= best) {
                nearest = camp;
                best = distance;
            }
        }
        return nearest;
    }

    private static Container warehouse(ServerLevel world, Camp camp) {
        BarrelBlockEntity barrel = ownedBarrel(world, camp);
        return barrel == null ? camp.reserves : barrel;
    }

    private static BarrelBlockEntity ownedBarrel(ServerLevel world, Camp camp) {
        BlockPos pos = camp.center.offset(WAREHOUSE);
        if (world.hasChunkAt(pos) && world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel
                && ((WarehouseOwnership) barrel).adaptiveEvolution$belongsTo(camp.id)) {
            return barrel;
        }
        return null;
    }

    private static List<Zombie> inhabitants(ServerLevel world, BlockPos center, int radius) {
        return world.getEntitiesOfClass(Zombie.class, new AABB(center).inflate(radius, 4, radius),
                zombie -> zombie.getType() == EntityType.ZOMBIE && zombie.isAlive() && !zombie.isBaby());
    }

    private static boolean clearFor(ServerLevel world, BlockPos pos) {
        BlockPos base = pos.below();
        return world.hasChunkAt(pos) && world.isInWorldBounds(pos) && world.getBlockState(pos).isAir()
                && world.getBlockState(base).isFaceSturdy(world, base, Direction.UP)
                && world.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty();
    }

    private static boolean allowed(ServerLevel world, EvolutionState state) {
        return state.enabled(EvolutionState.Feature.SETTLEMENTS)
                && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private static int transfer(Container from, Container to, Item item, int requested) {
        if (requested <= 0 || from == to) {
            return 0;
        }
        int inserted = 0;
        for (int sourceSlot = 0; sourceSlot < from.getContainerSize() && inserted < requested; sourceSlot++) {
            ItemStack sample = from.getItem(sourceSlot);
            if (!sample.is(item)) {
                continue;
            }
            int left = Math.min(requested - inserted, sample.getCount());
            for (int slot = 0; slot < to.getContainerSize() && left > 0; slot++) {
                ItemStack existing = to.getItem(slot);
                if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(sample, existing)) {
                    continue;
                }
                int capacity = Math.min(to.getMaxStackSize(), sample.getMaxStackSize()) - existing.getCount();
                int amount = Math.min(left, capacity);
                if (amount > 0) {
                    to.setItem(slot, sample.copyWithCount(existing.getCount() + amount));
                    from.removeItem(sourceSlot, amount);
                    inserted += amount;
                    left -= amount;
                }
            }
        }
        if (inserted > 0) {
            from.setChanged();
            to.setChanged();
        }
        return inserted;
    }

    private static void take(Container from, Item item, int count) {
        for (int slot = 0; slot < from.getContainerSize() && count > 0; slot++) {
            ItemStack stack = from.getItem(slot);
            if (stack.is(item)) {
                count -= from.removeItem(slot, Math.min(count, stack.getCount())).getCount();
            }
        }
        from.setChanged();
    }

    private static SettlementState load(CompoundTag tag, HolderLookup.Provider registries) {
        SettlementState state = new SettlementState();
        for (Tag entry : tag.getList("Camps", Tag.TAG_COMPOUND)) {
            CompoundTag record = (CompoundTag) entry;
            ResourceLocation dimension = ResourceLocation.tryParse(record.getString("Dimension"));
            if (dimension == null || state.camps.size() >= MAX_SITES) {
                continue;
            }
            UUID id = record.hasUUID("Id") ? record.getUUID("Id") : UUID.randomUUID();
            Camp camp = new Camp(id, dimension, BlockPos.of(record.getLong("Center")));
            camp.reserves.fromTag(record.getList("Reserves", Tag.TAG_COMPOUND), registries);
            camp.built = record.getInt("Built") & ((1 << STRUCTURES.size()) - 1);
            camp.population = Math.max(0, record.getInt("Population"));
            if (record.contains("Threat", Tag.TAG_LONG)) {
                camp.threat = BlockPos.of(record.getLong("Threat"));
                camp.threatUntil = record.getLong("ThreatUntil");
            }
            state.camps.add(camp);
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        for (Camp camp : camps) {
            CompoundTag record = new CompoundTag();
            record.putUUID("Id", camp.id);
            record.putString("Dimension", camp.dimension.toString());
            record.putLong("Center", camp.center.asLong());
            record.put("Reserves", camp.reserves.createTag(registries));
            record.putInt("Built", camp.built);
            record.putInt("Population", camp.population);
            if (camp.threat != null) {
                record.putLong("Threat", camp.threat.asLong());
                record.putLong("ThreatUntil", camp.threatUntil);
            }
            entries.add(record);
        }
        tag.put("Camps", entries);
        return tag;
    }
}
