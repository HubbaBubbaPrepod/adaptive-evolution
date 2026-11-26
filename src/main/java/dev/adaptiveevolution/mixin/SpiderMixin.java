package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.SpiderAmbushGoal;
import dev.adaptiveevolution.SpiderCeilingGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Spider.class)
abstract class SpiderMixin extends Monster {
    protected SpiderMixin(EntityType<? extends Monster> type, Level world) {
        super(type, world);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void adaptiveEvolution$addAmbush(CallbackInfo callback) {
        if (getType() == EntityType.SPIDER) {
            goalSelector.addGoal(1, new SpiderCeilingGoal((Spider) (Object) this));
            goalSelector.addGoal(2, new SpiderAmbushGoal((Spider) (Object) this));
        }
    }
}
