package dev.adaptiveevolution.mixin;

import java.util.function.BooleanSupplier;

import dev.adaptiveevolution.SettlementState;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class SettlementTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void adaptiveEvolution$tickSettlements(BooleanSupplier haveTime, CallbackInfo callback) {
        SettlementState.tick((ServerLevel) (Object) this);
    }
}
