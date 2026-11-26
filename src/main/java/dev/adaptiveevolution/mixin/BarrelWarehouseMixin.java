package dev.adaptiveevolution.mixin;

import java.util.UUID;

import dev.adaptiveevolution.WarehouseOwnership;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BarrelBlockEntity.class)
abstract class BarrelWarehouseMixin implements WarehouseOwnership {
    @Unique
    private UUID adaptiveEvolution$owner;

    @Override
    public void adaptiveEvolution$markWarehouse(UUID owner) {
        adaptiveEvolution$owner = owner;
        ((BarrelBlockEntity) (Object) this).setChanged();
    }

    @Override
    public boolean adaptiveEvolution$belongsTo(UUID owner) {
        return owner.equals(adaptiveEvolution$owner);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void adaptiveEvolution$saveWarehouse(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        if (adaptiveEvolution$owner != null) {
            tag.putUUID("AdaptiveEvolutionWarehouse", adaptiveEvolution$owner);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void adaptiveEvolution$loadWarehouse(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        adaptiveEvolution$owner = tag.hasUUID("AdaptiveEvolutionWarehouse")
                ? tag.getUUID("AdaptiveEvolutionWarehouse") : null;
    }
}
