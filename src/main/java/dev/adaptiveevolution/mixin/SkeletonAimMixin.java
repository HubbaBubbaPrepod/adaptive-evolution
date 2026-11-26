package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionRules;
import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.SkeletonMeleeGoal;
import dev.adaptiveevolution.SkeletonTacticGoal;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(AbstractSkeleton.class)
abstract class SkeletonAimMixin extends Monster {
    protected SkeletonAimMixin(EntityType<? extends Monster> type, Level world) {
        super(type, world);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void adaptiveEvolution$registerMelee(CallbackInfo callback) {
        if (getType() == EntityType.SKELETON) {
            goalSelector.addGoal(3, new SkeletonMeleeGoal((AbstractSkeleton) (Object) this));
            goalSelector.addGoal(3, new SkeletonTacticGoal((AbstractSkeleton) (Object) this));
        }
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void adaptiveEvolution$carrySpareWeapon(ServerLevelAccessor world, DifficultyInstance difficulty,
                                                    MobSpawnType reason, SpawnGroupData data,
                                                    CallbackInfoReturnable<SpawnGroupData> callback) {
        if (getType() == EntityType.SKELETON && getOffhandItem().isEmpty()
                && EvolutionState.get(world.getLevel().getServer()).level(EntityType.SKELETON) >= 3
                && world.getRandom().nextBoolean()) {
            setItemSlot(EquipmentSlot.OFFHAND, Items.STONE_SWORD.getDefaultInstance());
            ((AbstractSkeleton) (Object) this).setDropChance(EquipmentSlot.OFFHAND, 0);
        }
    }

    @Inject(method = "performRangedAttack", at = @At("HEAD"), cancellable = true)
    private void adaptiveEvolution$waitForOpenShot(LivingEntity target, float velocity, CallbackInfo callback) {
        if (getType() == EntityType.SKELETON && target.isBlocking() && level() instanceof ServerLevel world
                && EvolutionState.get(world.getServer()).level(EntityType.SKELETON) >= 3
                && EvolutionState.get(world.getServer()).observations(EntityType.SKELETON,
                EvolutionRules.Habit.SHIELD) >= 4) {
            callback.cancel();
        }
    }
    @ModifyArgs(method = "performRangedAttack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"))
    private void adaptiveEvolution$leadMovingPlayer(Args args, LivingEntity target, float velocity) {
        AbstractSkeleton skeleton = (AbstractSkeleton) (Object) this;
        if (skeleton.getType() != EntityType.SKELETON || !(skeleton.level() instanceof ServerLevel world)
                || !EvolutionRules.isSurvivalPlayer(target)) {
            return;
        }

        int level = EvolutionState.get(world.getServer()).level(EntityType.SKELETON);
        if (level > 0) {
            float spread = args.get(4);
            args.set(4, spread * (1 - 0.16f * level));
        }
        if (level >= 2) {
            float shotSpeed = args.get(3);
            double leadTicks = Math.min(8, skeleton.distanceTo(target) / Math.max(0.5, shotSpeed)) * 0.65;
            Vec3 motion = target.getDeltaMovement();
            args.set(0, (double) args.get(0) + motion.x * leadTicks);
            args.set(2, (double) args.get(2) + motion.z * leadTicks);
        }
    }
}
