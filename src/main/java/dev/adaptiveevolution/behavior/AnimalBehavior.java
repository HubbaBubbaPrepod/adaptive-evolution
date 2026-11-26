package dev.adaptiveevolution.behavior;

import dev.adaptiveevolution.AnimalReactions;
import dev.adaptiveevolution.EvolutionRules;
import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.SpeciesReaction;
import dev.adaptiveevolution.WitnessMemory;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared navigation and response primitives for individual mob behaviors. */
public abstract class AnimalBehavior extends Goal {
    private final Mob mob;
    private ServerPlayer threat;
    private boolean hit;
    private boolean witnessed;
    private int nextAttempt;
    private int nextScan;
    private int until;
    private Path route;

    protected AnimalBehavior(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(mob.level() instanceof ServerLevel world) || mob.tickCount < nextAttempt || mob.isVehicle()
                || mob.isPassenger() || (mob instanceof TamableAnimal pet && pet.isOrderedToSit())) return false;
        EvolutionState state = EvolutionState.get(world.getServer());
        if (!state.enabled(EvolutionState.Feature.ADAPTATION) || state.level(mob.getType()) == 0) return false;
        if (mob.tickCount - mob.getLastHurtByMobTimestamp() <= 12
                && mob.getLastHurtByMob() instanceof ServerPlayer attacker
                && SpeciesReaction.canReact(mob, attacker, state)) {
            threat = attacker;
            hit = true;
            return true;
        }
        if (mob.tickCount < nextScan) return false;
        nextScan = mob.tickCount + 10 + Math.floorMod(mob.getId(), 4);
        ServerPlayer witness = ((WitnessMemory) mob).adaptiveEvolution$witnessedAttacker();
        var nearby = witness != null ? witness : world.getNearestPlayer(mob, 11);
        if (nearby instanceof ServerPlayer player && AnimalReactions.anticipate(mob, player, world, state,
                witness == player, this, false)) {
            threat = player;
            witnessed = witness == player;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        ServerLevel world = (ServerLevel) mob.level();
        EvolutionState state = EvolutionState.get(world.getServer());
        Path previous = mob.getNavigation().getPath();
        boolean reacted = hit ? SpeciesReaction.react(mob, threat, state, this)
                : AnimalReactions.anticipate(mob, threat, world, state, witnessed, this, true);
        Path current = mob.getNavigation().getPath();
        route = reacted && current != previous ? current : null;
        nextAttempt = mob.tickCount + (reacted ? 45 : 8);
        until = mob.tickCount + 40;
    }

    @Override
    public boolean canContinueToUse() {
        return route != null && mob.tickCount < until && mob.getNavigation().getPath() == route
                && !mob.getNavigation().isDone() && threat != null && threat.level() == mob.level()
                && threat.isAlive() && EvolutionRules.isSurvivalPlayer(threat) && !mob.isVehicle() && !mob.isPassenger()
                && !(mob instanceof TamableAnimal pet && pet.isOrderedToSit())
                && mob.level() instanceof ServerLevel world
                && EvolutionState.get(world.getServer()).enabled(EvolutionState.Feature.ADAPTATION);
    }

    @Override
    public void stop() {
        if (route != null && mob.getNavigation().getPath() == route) mob.getNavigation().stop();
        route = null;
        threat = null;
        hit = false;
        witnessed = false;
    }
    public record Encounter(Mob mob, ServerPlayer player, ServerLevel world, Vec3 away, Vec3 side, int stage) {
        public BlockPos pos() { return mob.blockPosition(); }
    }

    public abstract boolean onThreat(Encounter encounter);
    public abstract boolean onWeapon(Encounter encounter);
    public abstract boolean onWitness(Encounter encounter);
    public abstract boolean onTactic(Encounter encounter);

    protected static boolean wet(Encounter e, BlockPos pos) {
        return e.world.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER);
    }

    protected static boolean traderNear(Encounter e, BlockPos pos) {
        return !e.world.getEntitiesOfClass(net.minecraft.world.entity.npc.WanderingTrader.class,
                new net.minecraft.world.phys.AABB(pos).inflate(4), Mob::isAlive).isEmpty();
    }

    protected static boolean traderLlamaNear(Encounter e, BlockPos pos) {
        return !e.world.getEntitiesOfClass(Llama.class, new net.minecraft.world.phys.AABB(pos).inflate(4),
                mob -> mob.isAlive() && mob.getType() == EntityType.TRADER_LLAMA).isEmpty();
    }

    protected static boolean golemNear(Encounter e, BlockPos pos) {
        return !e.world.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class,
                new net.minecraft.world.phys.AABB(pos).inflate(4), Mob::isAlive).isEmpty();
    }

    protected static boolean rallyOrEvade(Encounter e, int range, int limit) {
        if (e.mob.isBaby() || e.mob instanceof TamableAnimal pet && pet.isTame()) {
            return impulse(e, e.away, .26, .06);
        }
        rally(e, range, limit);
        return impulse(e, e.side, .26, .06);
    }

    protected static boolean guardWitness(Encounter e) {
        if (!e.mob.canAttack(e.player)
                || e.mob instanceof net.minecraft.world.entity.animal.IronGolem golem && golem.isPlayerCreated()) {
            return impulse(e, e.away, .24, 0);
        }
        e.mob.setTarget(e.player);
        if (e.mob instanceof net.minecraft.world.entity.animal.SnowGolem snow) {
            snow.performRangedAttack(e.player, 1);
        }
        return true;
    }

    protected static boolean bearAlarm(Encounter e) {
        if (e.mob.isBaby()) return impulse(e, e.away, .32, 0);
        if (!e.mob.canAttack(e.player)) return false;
        e.mob.setTarget(e.player);
        return true;
    }

    protected static boolean inkDive(Encounter e, boolean glowing) {
        if (!water(e, .19, -.22, .29)) return false;
        var ink = glowing ? net.minecraft.core.particles.ParticleTypes.GLOW_SQUID_INK
                : net.minecraft.core.particles.ParticleTypes.SQUID_INK;
        e.world.sendParticles(ink, e.mob.getX(), e.mob.getY(.4), e.mob.getZ(), 9, .2, .2, .2, .02);
        return true;
    }

    public static boolean seek(Encounter e, int horizontal, int vertical, double speed, Predicate<BlockPos> preferred) {
        if (!(e.mob instanceof PathfinderMob walker)) return false;
        Vec3 destination = null;
        for (int i = 0; i < 4; i++) {
            Vec3 candidate = DefaultRandomPos.getPosAway(walker, horizontal, vertical, e.player.position());
            if (candidate != null && preferred.test(BlockPos.containing(candidate))) {
                destination = candidate;
                break;
            }
        }
        if (destination == null) destination = DefaultRandomPos.getPosAway(walker, horizontal, vertical, e.player.position());
        return destination != null && e.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, speed);
    }

    public static boolean sheltered(Encounter e, BlockPos pos) {
        return e.world.clip(new ClipContext(e.player.getEyePosition(), Vec3.atCenterOf(pos.above()),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e.player)).getType() == HitResult.Type.BLOCK;
    }

    public static boolean herdNear(Encounter e, BlockPos pos, double radius) {
        return !e.world.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(pos).inflate(radius),
                ally -> ally != e.mob && ally.getType() == e.mob.getType()).isEmpty();
    }

    public static boolean counterstep(Encounter e, double speed) {
        Vec3 direction = e.mob.canAttack(e.player) ? e.side.scale(.8).subtract(e.away.scale(.45)) : e.away;
        return impulse(e, direction, speed, 0);
    }

    public static boolean spit(Encounter e, int radiusSquared, double speed) {
        if (e.stage >= 2 && e.mob.distanceToSqr(e.player) <= radiusSquared && e.mob.canAttack(e.player)) {
            ((Llama) e.mob).performRangedAttack(e.player, 1);
            return true;
        }
        return impulse(e, e.away, speed, 0);
    }

    public static void rally(Encounter e, int range, int limit) {
        int called = 0;
        for (Mob ally : e.world.getEntitiesOfClass(Mob.class, e.mob.getBoundingBox().inflate(range),
                candidate -> candidate != e.mob && candidate.getType() == e.mob.getType() && candidate.isAlive()
                        && candidate.getTarget() == null && !candidate.isNoAi() && candidate.canAttack(e.player)
                        && candidate.hasLineOfSight(e.player))) {
            if (ally instanceof TamableAnimal pet && (pet.isTame() || pet.isOrderedToSit())) continue;
            if (ally instanceof net.minecraft.world.entity.animal.Bee bee && !bee.hasStung()) {
                bee.setPersistentAngerTarget(e.player.getUUID());
                bee.startPersistentAngerTimer();
            } else if (ally.getType() == EntityType.HOGLIN && !ally.isBaby()) {
                ally.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, e.player, 100);
            } else if (ally.getType() == EntityType.WOLF) {
                ally.setTarget(e.player);
            } else {
                continue;
            }
            if (++called == limit) break;
        }
    }

    public static boolean water(Encounter e, double forward, double vertical, double lateral) {
        if (!e.mob.isInWater()) return false;
        return move(e, e.away.scale(forward).add(e.side.scale(lateral)).add(0, vertical, 0), true);
    }

    public static boolean impulse(Encounter e, Vec3 direction, double speed, double y) {
        return move(e, direction.normalize().scale(speed).add(0, y, 0), false);
    }

    private static boolean move(Encounter e, Vec3 velocity, boolean water) {
        Vec3 next = velocity.scale(2);
        BlockPos destination = BlockPos.containing(e.mob.position().add(next));
        if (!e.world.hasChunkAt(destination)
                || (water && !e.world.getFluidState(destination).is(net.minecraft.tags.FluidTags.WATER))
                || !e.world.noCollision(e.mob, e.mob.getBoundingBox().move(next))) return false;
        e.mob.setDeltaMovement(velocity);
        e.mob.hurtMarked = true;
        return true;
    }
}
