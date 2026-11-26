package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionRules;
import dev.adaptiveevolution.EvolutionState;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Piglin.class)
abstract class PiglinGearMixin {
    @Unique
    private long adaptiveEvolution$protectUntil;

    @Unique
    private long adaptiveEvolution$nextGuard;

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void adaptiveEvolution$equipPiglin(ServerLevelAccessor world, DifficultyInstance difficulty,
                                               MobSpawnType reason, SpawnGroupData data,
                                               CallbackInfoReturnable<SpawnGroupData> callback) {
        Piglin piglin = (Piglin) (Object) this;
        int level = EvolutionState.get(world.getLevel().getServer()).level(EntityType.PIGLIN);
        if (level >= 2 && !piglin.isBaby() && world.getRandom().nextInt(4) == 0) {
            if (piglin.getOffhandItem().isEmpty()) {
                piglin.setItemSlot(EquipmentSlot.OFFHAND, Items.SHIELD.getDefaultInstance());
                piglin.setDropChance(EquipmentSlot.OFFHAND, 0);
            }
            if (piglin.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
                piglin.setItemSlot(EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE.getDefaultInstance());
                piglin.setDropChance(EquipmentSlot.CHEST, 0);
            }
        }
    }

    @Inject(method = "customServerAiStep", at = @At("TAIL"))
    private void adaptiveEvolution$guardAgainstPlayer(CallbackInfo callback) {
        Piglin piglin = (Piglin) (Object) this;
        ServerLevel world = (ServerLevel) piglin.level();
        long now = world.getGameTime();
        if (adaptiveEvolution$protectUntil == 0 && now < adaptiveEvolution$nextGuard) {
            return;
        }
        LivingEntity target = piglin.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        boolean guard = piglin.getOffhandItem().is(Items.SHIELD)
                && EvolutionRules.isSurvivalPlayer(target) && target.isAlive()
                && piglin.distanceToSqr(target) <= 16 && piglin.getSensing().hasLineOfSight(target);
        if (adaptiveEvolution$protectUntil != 0) {
            if (!guard || now >= adaptiveEvolution$protectUntil
                    || !piglin.isUsingItem() || piglin.getUsedItemHand() != InteractionHand.OFF_HAND) {
                if (piglin.isUsingItem() && piglin.getUsedItemHand() == InteractionHand.OFF_HAND) {
                    piglin.stopUsingItem();
                }
                adaptiveEvolution$protectUntil = 0;
            } else {
                piglin.lookAt(Anchor.EYES, target.getEyePosition());
            }
        } else {
            adaptiveEvolution$nextGuard = now + 12;
            if (guard && !piglin.isUsingItem() && EvolutionState.get(world.getServer()).level(EntityType.PIGLIN) >= 2) {
                adaptiveEvolution$nextGuard = now + 75;
                adaptiveEvolution$protectUntil = now + 18;
                piglin.startUsingItem(InteractionHand.OFF_HAND);
            }
        }
    }
}
