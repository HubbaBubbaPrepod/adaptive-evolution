package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.SettlementState;
import dev.adaptiveevolution.ZombieEquipment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class MobEquipmentMixin {
    @Shadow
    protected abstract float getEquipmentDropChance(EquipmentSlot slot);

    @Shadow
    protected abstract void setItemSlotAndDropWhenKilled(EquipmentSlot slot, ItemStack stack);

    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void adaptiveEvolution$visitSettlement(CallbackInfo callback) {
        if ((Object) this instanceof Zombie zombie && zombie.getType() == EntityType.ZOMBIE
                && (zombie.tickCount + zombie.getId()) % 80 == 0
                && zombie.level() instanceof ServerLevel world) {
            SettlementState.visit(world, zombie);
        }
    }

    @Inject(method = "pickUpItem", at = @At("HEAD"), cancellable = true)
    private void adaptiveEvolution$checkLootVisibility(ItemEntity item, CallbackInfo callback) {
        if ((Object) this instanceof Zombie zombie && zombie.getType() == EntityType.ZOMBIE
                && zombie.level() instanceof ServerLevel world
                && EvolutionState.get(world.getServer()).zombieLevel() > 0 && !zombie.hasLineOfSight(item)) {
            callback.cancel();
        }
    }

    @Inject(method = "equipItemIfPossible", at = @At("HEAD"), cancellable = true)
    private void adaptiveEvolution$equipUpgrade(ItemStack stack, CallbackInfoReturnable<ItemStack> callback) {
        if (!((Object) this instanceof Zombie zombie)
                || zombie.getType() != EntityType.ZOMBIE
                || !(zombie.level() instanceof ServerLevel world)) {
            return;
        }

        int level = EvolutionState.get(world.getServer()).zombieLevel();
        if (level == 0) {
            return;
        }

        EquipmentSlot slot = ZombieEquipment.upgradeSlot(zombie, stack, level);
        if (slot == null || !zombie.canHoldItem(stack)) {
            callback.setReturnValue(ItemStack.EMPTY);
            return;
        }

        ItemStack old = zombie.getItemBySlot(slot);
        if (!old.isEmpty() && Math.max(0, zombie.getRandom().nextFloat() - 0.1f) < getEquipmentDropChance(slot)) {
            zombie.spawnAtLocation(old);
        }
        ItemStack equipped = stack.copyWithCount(1);
        setItemSlotAndDropWhenKilled(slot, equipped);
        callback.setReturnValue(equipped);
    }
}
