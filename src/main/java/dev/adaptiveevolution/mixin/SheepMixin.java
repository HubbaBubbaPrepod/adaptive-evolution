package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.EvolutionRules;
import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.SheepFlightGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Sheep.class)
abstract class SheepMixin extends Animal {
    protected SheepMixin(EntityType<? extends Animal> type, Level world) {
        super(type, world);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void adaptiveEvolution$addFearGoals(CallbackInfo callback) {
        Sheep sheep = (Sheep) (Object) this;
        goalSelector.addGoal(1, new SheepFlightGoal(sheep));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(sheep, ServerPlayer.class, 7, 1.25, 1.5,
                candidate -> candidate instanceof ServerPlayer player && EvolutionRules.isSurvivalPlayer(player)
                        && EvolutionRules.carriesBlade(player) && level() instanceof ServerLevel world
                        && EvolutionState.get(world.getServer()).level(EntityType.SHEEP) >= 1));
    }
}
