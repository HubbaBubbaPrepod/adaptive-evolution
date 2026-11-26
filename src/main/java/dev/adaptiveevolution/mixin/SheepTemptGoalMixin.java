package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TemptGoal.class)
abstract class SheepTemptGoalMixin {
    @Shadow @Final
    private PathfinderMob mob;

    @Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
    private void adaptiveEvolution$avoidLure(CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ() && mob.getType() == EntityType.SHEEP
                && mob.level() instanceof ServerLevel world
                && EvolutionState.get(world.getServer()).level(EntityType.SHEEP) >= 3
                && EvolutionState.get(world.getServer()).observations(EntityType.SHEEP,
                dev.adaptiveevolution.EvolutionRules.Habit.BLADE) >= 10) {
            callback.setReturnValue(false);
        }
    }
}
