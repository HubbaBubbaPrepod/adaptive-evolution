package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.ZombieEquipment;
import dev.adaptiveevolution.ZombieCrossbowGoal;
import dev.adaptiveevolution.ZombieBreach;
import dev.adaptiveevolution.ZombieWorkGoal;
import dev.adaptiveevolution.ZombieSupply;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import dev.adaptiveevolution.ZombieEvolutionGoal;
import dev.adaptiveevolution.ZombieLootGoal;
import dev.adaptiveevolution.ZombieChestGoal;
import dev.adaptiveevolution.ZombieShieldGoal;
import dev.adaptiveevolution.ZombieSiegeGoal;
import dev.adaptiveevolution.ZombieRaidGoal;
import dev.adaptiveevolution.ZombieTacticGoal;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
abstract class ZombieEntityMixin extends Monster implements ZombieSupply, ZombieBreach {
    @Unique
    private final SimpleContainer adaptiveEvolution$supplies = new SimpleContainer(8);

    @Unique
    private BlockPos adaptiveEvolution$breach;

    @Override
    public BlockPos adaptiveEvolution$getBreach() {
        return adaptiveEvolution$breach;
    }

    @Override
    public void adaptiveEvolution$setBreach(BlockPos pos) {
        adaptiveEvolution$breach = pos;
    }

    @Override
    public SimpleContainer adaptiveEvolution$getSupplies() {
        return adaptiveEvolution$supplies;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void adaptiveEvolution$saveSupplies(CompoundTag tag, CallbackInfo callback) {
        if (!adaptiveEvolution$supplies.isEmpty()) {
            tag.put("AdaptiveSupplies", adaptiveEvolution$supplies.createTag(registryAccess()));
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void adaptiveEvolution$loadSupplies(CompoundTag tag, CallbackInfo callback) {
        adaptiveEvolution$supplies.fromTag(tag.getList("AdaptiveSupplies", Tag.TAG_COMPOUND), registryAccess());
    }

    @Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
    private void adaptiveEvolution$dropSupplies(ServerLevel world, DamageSource source,
                                               boolean recentlyHit, CallbackInfo callback) {
        if (!adaptiveEvolution$supplies.isEmpty()) {
            Containers.dropContents(world, this, adaptiveEvolution$supplies);
            adaptiveEvolution$supplies.clearContent();
        }
    }
    protected ZombieEntityMixin(EntityType<? extends Monster> type, Level world) {
        super(type, world);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void adaptiveEvolution$addGoals(CallbackInfo callback) {
        if (getType() == EntityType.ZOMBIE) {
            Zombie zombie = (Zombie) (Object) this;
            goalSelector.addGoal(1, new ZombieShieldGoal(zombie));
            goalSelector.addGoal(1, new ZombieCrossbowGoal(zombie));
            goalSelector.addGoal(1, new ZombieTacticGoal(zombie));
            goalSelector.addGoal(1, new ZombieSiegeGoal(zombie));
            goalSelector.addGoal(5, new ZombieRaidGoal(zombie));
            goalSelector.addGoal(6, new ZombieLootGoal(zombie, this::pickUpItem));
            goalSelector.addGoal(6, new ZombieWorkGoal(zombie));
            goalSelector.addGoal(6, new ZombieChestGoal(zombie));
            goalSelector.addGoal(9, new ZombieEvolutionGoal(zombie));
        }
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void adaptiveEvolution$equipOnSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
                                               MobSpawnType reason, SpawnGroupData data,
                                               CallbackInfoReturnable<SpawnGroupData> callback) {
        if (getType() == EntityType.ZOMBIE) {
            int level = EvolutionState.get(world.getLevel().getServer()).zombieLevel();
            ZombieEquipment.equipOnSpawn((Zombie) (Object) this, level, world.getRandom());
        }
    }
}
