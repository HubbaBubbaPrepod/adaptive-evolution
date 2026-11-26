package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.AdaptiveEvolution;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class EvolutionDamageMixin {
    @Inject(method = "hurt", at = @At("RETURN"))
    private void adaptiveEvolution$recordSuccessfulHit(DamageSource source, float amount,
                                                        CallbackInfoReturnable<Boolean> callback) {
        if (amount > 0 && callback.getReturnValueZ()) {
            LivingEntity victim = (LivingEntity) (Object) this;
            AdaptiveEvolution.recordCombat(victim, source, victim.isDeadOrDying());
        }
    }
}
