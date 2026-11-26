package dev.adaptiveevolution.mixin;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class ZombieShieldDamageMixin {
    @Inject(method = "hurtCurrentlyUsedShield", at = @At("HEAD"))
    private void adaptiveEvolution$wearShield(float damage, CallbackInfo callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if ((entity.getType() == EntityType.ZOMBIE || entity.getType() == EntityType.PIGLIN) && entity.getUsedItemHand() == InteractionHand.OFF_HAND
                && entity.getUseItem().is(Items.SHIELD) && damage >= 3) {
            entity.getUseItem().hurtAndBreak(1 + Mth.floor(damage), entity, EquipmentSlot.OFFHAND);
        }
    }
}
