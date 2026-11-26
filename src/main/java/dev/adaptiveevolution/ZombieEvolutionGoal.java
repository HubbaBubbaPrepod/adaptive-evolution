package dev.adaptiveevolution;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;

public final class ZombieEvolutionGoal extends Goal {
    private static final ResourceLocation PURSUIT_ID = ResourceLocation.fromNamespaceAndPath("adaptive_evolution", "zombie_pursuit");
    private static final AttributeModifier PURSUIT_SPEED =
            new AttributeModifier(PURSUIT_ID, 0.20, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private final Zombie zombie;
    private long nextCall;

    public ZombieEvolutionGoal(Zombie zombie) {
        this.zombie = zombie;
    }

    @Override
    public boolean canUse() {
        if (!(zombie.level() instanceof ServerLevel world)) {
            return false;
        }

        LivingEntity target = zombie.getTarget();
        return EvolutionRules.isSurvivalPlayer(target)
                && target.isAlive()
                && zombie.getSensing().hasLineOfSight(target)
                && EvolutionState.get(world.getServer()).zombieLevel() >= 1;
    }

    @Override
    public void start() {
        movementSpeed().addTransientModifier(PURSUIT_SPEED);
    }

    @Override
    public void stop() {
        movementSpeed().removeModifier(PURSUIT_ID);
    }

    @Override
    public void tick() {
        ServerLevel world = (ServerLevel) zombie.level();
        LivingEntity target = zombie.getTarget();
        if (world.getGameTime() < nextCall || !EvolutionRules.isSurvivalPlayer(target)
                || !target.isAlive() || EvolutionState.get(world.getServer()).zombieLevel() < 2) {
            return;
        }

        nextCall = world.getGameTime() + 100;
        int recruited = 0;
        for (Zombie ally : world.getEntitiesOfClass(Zombie.class, zombie.getBoundingBox().inflate(8),
                candidate -> candidate != zombie && candidate.getType() == EntityType.ZOMBIE
                        && candidate.isAlive() && !candidate.isNoAi() && candidate.getTarget() == null)) {
            if (ally.distanceToSqr(zombie) <= 64 && ally.canAttack(target)) {
                ally.setTarget(target);
                if (++recruited == 3) {
                    break;
                }
            }
        }
    }

    private AttributeInstance movementSpeed() {
        return zombie.getAttribute(Attributes.MOVEMENT_SPEED);
    }
}
