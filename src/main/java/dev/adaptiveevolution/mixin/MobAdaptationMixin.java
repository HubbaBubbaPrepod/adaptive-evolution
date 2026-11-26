package dev.adaptiveevolution.mixin;

import dev.adaptiveevolution.AdaptiveEvolution;
import dev.adaptiveevolution.AnimalReactions;
import dev.adaptiveevolution.EvolutionRules;
import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.SpeciesReaction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.adaptiveevolution.WitnessMemory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class MobAdaptationMixin implements WitnessMemory {
    @Shadow @Final
    protected GoalSelector goalSelector;

    @Unique
    private boolean adaptiveEvolution$hasSpeciesGoal;
    @Unique
    private int adaptiveEvolution$nextReaction;

    @Unique
    private java.util.UUID adaptiveEvolution$recentAttacker;
    @Unique
    private int adaptiveEvolution$witnessUntil;

    @Override
    public void adaptiveEvolution$rememberAttacker(ServerPlayer attacker) {
        adaptiveEvolution$recentAttacker = attacker.getUUID();
        adaptiveEvolution$witnessUntil = ((Mob) (Object) this).tickCount + 100;
    }

    @Override
    public ServerPlayer adaptiveEvolution$witnessedAttacker() {
        Mob mob = (Mob) (Object) this;
        if (adaptiveEvolution$recentAttacker != null && mob.tickCount <= adaptiveEvolution$witnessUntil
                && mob.level() instanceof ServerLevel world) {
            return world.getPlayerByUUID(adaptiveEvolution$recentAttacker) instanceof ServerPlayer player ? player : null;
        }
        return null;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void adaptiveEvolution$addSpeciesGoal(EntityType<? extends Mob> type, Level level, CallbackInfo callback) {
        if (level.isClientSide) return;
        var goal = AnimalReactions.create((Mob) (Object) this);
        if (goal != null) {
            goalSelector.addGoal(0, goal);
            adaptiveEvolution$hasSpeciesGoal = true;
        }
    }

    @Inject(method = "serverAiStep", at = @At("TAIL"))
    private void adaptiveEvolution$learnFromPursuit(CallbackInfo callback) {
        Mob mob = (Mob) (Object) this;
        if (!adaptiveEvolution$hasSpeciesGoal && mob.tickCount >= adaptiveEvolution$nextReaction
                && mob.tickCount - mob.getLastHurtByMobTimestamp() <= 12
                && mob.getLastHurtByMob() instanceof ServerPlayer attacker
                && EvolutionRules.isSurvivalPlayer(attacker) && mob.level() instanceof ServerLevel world
                && SpeciesReaction.react(mob, attacker, EvolutionState.get(world.getServer()))) {
            adaptiveEvolution$nextReaction = mob.tickCount + 45;
        }
        if ((mob.tickCount + mob.getId()) % 160 == 0 && mob.getTarget() instanceof ServerPlayer player
                && EvolutionRules.isSurvivalPlayer(player) && player.isAlive() && mob.distanceToSqr(player) <= 100
                && mob.getSensing().hasLineOfSight(player)) {
            AdaptiveEvolution.recordPursuit(mob, player);
        }
    }
}
