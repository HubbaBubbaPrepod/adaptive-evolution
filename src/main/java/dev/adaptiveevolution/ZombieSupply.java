package dev.adaptiveevolution;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public interface ZombieSupply {
    SimpleContainer adaptiveEvolution$getSupplies();

    static SimpleContainer of(Zombie zombie) {
        return ((ZombieSupply) zombie).adaptiveEvolution$getSupplies();
    }

    static boolean canCollect(Zombie zombie, ItemStack item, int level) {
        ZombieRole role = ZombieRole.of(zombie, level);
        if (level < 3 || item.isEmpty() || !of(zombie).canAddItem(item)) {
            return false;
        }
        if (item.is(Items.ARROW)) {
            return role == ZombieRole.MARKSMAN && of(zombie).countItem(Items.ARROW) < 16;
        }
        if (item.is(Items.DIRT) || item.is(Items.COBBLESTONE) || item.is(ItemTags.PLANKS)) {
            return true;
        }
        return (role == ZombieRole.MINER || role == ZombieRole.SMITH)
                && (item.is(Items.RAW_IRON) || item.is(Items.IRON_INGOT) || item.is(Items.COAL)
                || item.is(Items.CHARCOAL) || item.is(Items.STICK) || item.is(ItemTags.LOGS));
    }

    static void passMaterial(ServerLevel world, Zombie miner, net.minecraft.world.item.Item item) {
        if (item == Items.COBBLESTONE) {
            return;
        }
        int level = EvolutionState.get(world.getServer()).zombieLevel();
        for (Zombie recipient : world.getEntitiesOfClass(Zombie.class, miner.getBoundingBox().inflate(6),
                candidate -> candidate.getType() == net.minecraft.world.entity.EntityType.ZOMBIE && candidate.isAlive()
                        && ZombieRole.of(candidate, level) == ZombieRole.SMITH && miner.hasLineOfSight(candidate))) {
            if (of(recipient).addItem(new ItemStack(item)).isEmpty()) {
                of(miner).removeItemType(item, 1);
                return;
            }
        }
    }

    static void collect(Zombie zombie, ItemEntity entity) {
        ItemStack existing = entity.getItem();
        int allowed = existing.is(Items.ARROW) ? 16 - of(zombie).countItem(Items.ARROW) : existing.getCount();
        ItemStack offered = existing.copyWithCount(Math.min(allowed, existing.getCount()));
        ItemStack leftover = of(zombie).addItem(offered);
        int taken = Math.min(allowed, existing.getCount()) - leftover.getCount();
        if (taken > 0) {
            zombie.take(entity, taken);
            existing.shrink(taken);
            if (existing.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(existing);
            }
        }
    }
}
