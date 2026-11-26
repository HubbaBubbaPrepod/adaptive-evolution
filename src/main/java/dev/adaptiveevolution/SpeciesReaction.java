package dev.adaptiveevolution;

import net.minecraft.server.level.ServerPlayer;
import dev.adaptiveevolution.behavior.AnimalBehavior;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.phys.Vec3;

/** A combat response that does not replace a mob's navigation or brain. */
public final class SpeciesReaction {
    private SpeciesReaction() {}

    public static void reactDragon(EnderDragon dragon, ServerPlayer attacker, EvolutionState state) {
        var phases = dragon.getPhaseManager();
        if (state.enabled(EvolutionState.Feature.ADAPTATION) && state.level(dragon.getType()) >= 2
                && state.observations(dragon.getType(), EvolutionRules.Habit.BOW) >= 4
                && phases.getCurrentPhase().getPhase() == EnderDragonPhase.HOLDING_PATTERN
                && dragon.distanceToSqr(attacker) <= 4096 && dragon.getRandom().nextInt(3) == 0) {
            phases.setPhase(EnderDragonPhase.STRAFE_PLAYER);
            phases.getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(attacker);
        }
    }

    public static boolean canReact(Mob mob, ServerPlayer attacker, EvolutionState state) {
        var type = mob.getType();
        if (!EvolutionRules.isSurvivalPlayer(attacker) || !attacker.isAlive()
                || !state.enabled(EvolutionState.Feature.ADAPTATION) || state.level(type) == 0
                || mob.isNoAi() || mob.isPassenger() || mob.isDeadOrDying() || !mob.hasLineOfSight(attacker)) {
            return false;
        }
        if (type == EntityType.ZOMBIE || type == EntityType.SHEEP || type == EntityType.SKELETON
                || type == EntityType.SPIDER || type == EntityType.PIGLIN) {
            return false;
        }
        boolean ranged = state.observations(type, EvolutionRules.Habit.BOW) >= 4;
        boolean close = mob.distanceToSqr(attacker) < 25
                && state.observations(type, EvolutionRules.Habit.BLADE) >= 4;
        return ranged || close || state.level(type) >= 2;
    }

    public static boolean react(Mob mob, ServerPlayer attacker, EvolutionState state) {
        return react(mob, attacker, state, null);
    }

    public static boolean react(Mob mob, ServerPlayer attacker, EvolutionState state, AnimalBehavior goal) {
        if (!canReact(mob, attacker, state)) return false;
        boolean retreat = !(mob instanceof Enemy) && mob.getTarget() != attacker;
        Vec3 away = mob.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
        if (away.lengthSqr() < 0.1) {
            return false;
        }
        if (goal != null && AnimalReactions.react(mob, attacker, away, state.level(mob.getType()), goal)) {
            return true;
        }
        if (mob.isVehicle() || (mob instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOrderedToSit())) {
            return false;
        }
        Vec3 motion = retreat ? away : new Vec3(-away.z, 0, away.x);
        if (!retreat && mob.getRandom().nextBoolean()) {
            motion = motion.reverse();
        }
        for (int i = 0; i < (retreat ? 1 : 2); i++, motion = motion.reverse()) {
            Vec3 step = motion.scale(mob.isInWater() ? 0.35 : 0.24);
            if (mob.level().noCollision(mob, mob.getBoundingBox().move(step.scale(2)))) {
                mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.45, 1, 0.45).add(step));
                mob.hurtMarked = true;
                return true;
            }
        }
        return false;
    }
}
