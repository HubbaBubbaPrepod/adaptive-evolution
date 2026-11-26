package dev.adaptiveevolution;



import dev.adaptiveevolution.behavior.AnimalBehavior;
import dev.adaptiveevolution.behavior.AnimalBehavior.Encounter;
import dev.adaptiveevolution.behavior.AllayGoal;
import dev.adaptiveevolution.behavior.ArmadilloGoal;
import dev.adaptiveevolution.behavior.AxolotlGoal;
import dev.adaptiveevolution.behavior.BatGoal;
import dev.adaptiveevolution.behavior.BeeGoal;
import dev.adaptiveevolution.behavior.CamelGoal;
import dev.adaptiveevolution.behavior.CatGoal;
import dev.adaptiveevolution.behavior.ChickenGoal;
import dev.adaptiveevolution.behavior.CodGoal;
import dev.adaptiveevolution.behavior.CowGoal;
import dev.adaptiveevolution.behavior.DolphinGoal;
import dev.adaptiveevolution.behavior.DonkeyGoal;
import dev.adaptiveevolution.behavior.FoxGoal;
import dev.adaptiveevolution.behavior.FrogGoal;
import dev.adaptiveevolution.behavior.GlowSquidGoal;
import dev.adaptiveevolution.behavior.GoatGoal;
import dev.adaptiveevolution.behavior.HoglinGoal;
import dev.adaptiveevolution.behavior.HorseGoal;
import dev.adaptiveevolution.behavior.IronGolemGoal;
import dev.adaptiveevolution.behavior.LlamaGoal;
import dev.adaptiveevolution.behavior.MooshroomGoal;
import dev.adaptiveevolution.behavior.MuleGoal;
import dev.adaptiveevolution.behavior.OcelotGoal;
import dev.adaptiveevolution.behavior.PandaGoal;
import dev.adaptiveevolution.behavior.ParrotGoal;
import dev.adaptiveevolution.behavior.PigGoal;
import dev.adaptiveevolution.behavior.PolarBearGoal;
import dev.adaptiveevolution.behavior.PufferfishGoal;
import dev.adaptiveevolution.behavior.RabbitGoal;
import dev.adaptiveevolution.behavior.SalmonGoal;
import dev.adaptiveevolution.behavior.SkeletonHorseGoal;
import dev.adaptiveevolution.behavior.SnifferGoal;
import dev.adaptiveevolution.behavior.SnowGolemGoal;
import dev.adaptiveevolution.behavior.SquidGoal;
import dev.adaptiveevolution.behavior.StriderGoal;
import dev.adaptiveevolution.behavior.TadpoleGoal;
import dev.adaptiveevolution.behavior.TraderLlamaGoal;
import dev.adaptiveevolution.behavior.TropicalFishGoal;
import dev.adaptiveevolution.behavior.TurtleGoal;
import dev.adaptiveevolution.behavior.VillagerGoal;
import dev.adaptiveevolution.behavior.WanderingTraderGoal;
import dev.adaptiveevolution.behavior.WolfGoal;
import dev.adaptiveevolution.behavior.ZombieHorseGoal;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/** Connects each species behavior to learned threats. */
public final class AnimalReactions {
    private static final Map<EntityType<?>, java.util.function.Function<Mob, AnimalBehavior>> REACTIONS = new HashMap<>();

    static {
        register(EntityType.AXOLOTL, AxolotlGoal::new);
        register(EntityType.ARMADILLO, ArmadilloGoal::new);
        register(EntityType.CAMEL, CamelGoal::new);
        register(EntityType.WOLF, WolfGoal::new);
        register(EntityType.MOOSHROOM, MooshroomGoal::new);
        register(EntityType.GOAT, GoatGoal::new);
        register(EntityType.COW, CowGoal::new);
        register(EntityType.CAT, CatGoal::new);
        register(EntityType.RABBIT, RabbitGoal::new);
        register(EntityType.CHICKEN, ChickenGoal::new);
        register(EntityType.LLAMA, LlamaGoal::new);
        register(EntityType.TRADER_LLAMA, TraderLlamaGoal::new);
        register(EntityType.FOX, FoxGoal::new);
        register(EntityType.HORSE, HorseGoal::new);
        register(EntityType.ZOMBIE_HORSE, ZombieHorseGoal::new);
        register(EntityType.SKELETON_HORSE, SkeletonHorseGoal::new);
        register(EntityType.FROG, FrogGoal::new);
        register(EntityType.MULE, MuleGoal::new);
        register(EntityType.DONKEY, DonkeyGoal::new);
        register(EntityType.OCELOT, OcelotGoal::new);
        register(EntityType.PANDA, PandaGoal::new);
        register(EntityType.BEE, BeeGoal::new);
        register(EntityType.PARROT, ParrotGoal::new);
        register(EntityType.PIG, PigGoal::new);
        register(EntityType.STRIDER, StriderGoal::new);
        register(EntityType.SNIFFER, SnifferGoal::new);
        register(EntityType.HOGLIN, HoglinGoal::new);
        register(EntityType.TURTLE, TurtleGoal::new);
        register(EntityType.POLAR_BEAR, PolarBearGoal::new);
        register(EntityType.ALLAY, AllayGoal::new);
        register(EntityType.BAT, BatGoal::new);
        register(EntityType.IRON_GOLEM, IronGolemGoal::new);
        register(EntityType.SNOW_GOLEM, SnowGolemGoal::new);
        register(EntityType.VILLAGER, VillagerGoal::new);
        register(EntityType.WANDERING_TRADER, WanderingTraderGoal::new);
        register(EntityType.DOLPHIN, DolphinGoal::new);
        register(EntityType.COD, CodGoal::new);
        register(EntityType.SALMON, SalmonGoal::new);
        register(EntityType.TROPICAL_FISH, TropicalFishGoal::new);
        register(EntityType.PUFFERFISH, PufferfishGoal::new);
        register(EntityType.SQUID, SquidGoal::new);
        register(EntityType.GLOW_SQUID, GlowSquidGoal::new);
        register(EntityType.TADPOLE, TadpoleGoal::new);
    }

    private AnimalReactions() {}

    private static void register(EntityType<?> type, java.util.function.Function<Mob, AnimalBehavior> reaction) {
        REACTIONS.put(type, reaction);
    }

    public static AnimalBehavior create(Mob mob) {
        var factory = REACTIONS.get(mob.getType());
        return factory == null ? null : factory.apply(mob);
    }

    static boolean supports(EntityType<?> type) {
        return REACTIONS.containsKey(type);
    }

    static boolean react(Mob mob, ServerPlayer player, Vec3 away, int stage, AnimalBehavior reaction) {
        if (reaction == null || mob.isVehicle() || (mob instanceof TamableAnimal pet && pet.isOrderedToSit())) return false;
        Vec3 side = new Vec3(-away.z, 0, away.x).scale(mob.getRandom().nextBoolean() ? 1 : -1);
        return reaction.onThreat(new Encounter(mob, player, (ServerLevel) mob.level(), away, side, stage));
    }

    // Reading a weapon is warning, not permission for a passive mob to attack first.
    public static boolean anticipate(Mob mob, ServerPlayer player, ServerLevel world, EvolutionState state,
                               boolean witnessedAttack, AnimalBehavior reaction, boolean execute) {
        if (!supports(mob.getType()) || !state.enabled(EvolutionState.Feature.ADAPTATION)
                || mob.isPassenger() || mob.isVehicle() || mob.isNoAi()
                || (mob instanceof TamableAnimal pet && (pet.isOrderedToSit() || pet.isOwnedBy(player)))) return false;
        var type = mob.getType();
        int stage = state.level(type);
        if (stage == 0 || !EvolutionRules.isSurvivalPlayer(player) || !player.isAlive()
                || !mob.hasLineOfSight(player)) return false;
        double distance = mob.distanceToSqr(player);
        boolean bow = stage >= 3 && distance <= 121 && player.isUsingItem() && EvolutionRules.carriesBow(player)
                && state.observations(type, EvolutionRules.Habit.BOW) >= 4;
        boolean blade = distance <= 36 && EvolutionRules.carriesBlade(player)
                && state.observations(type, EvolutionRules.Habit.BLADE) >= 4;
        boolean shield = stage >= 3 && distance <= 36 && player.isBlocking() && mob.getTarget() == player
                && state.observations(type, EvolutionRules.Habit.SHIELD) >= 4;
        boolean herd = witnessedAttack && stage >= 2 && distance <= 100
                && state.observations(type, EvolutionRules.Habit.HERD_ATTACK) >= 3;
        boolean bait = stage >= 3 && distance <= 36 && mob instanceof net.minecraft.world.entity.animal.Animal animal
                && (animal.isFood(player.getMainHandItem()) || animal.isFood(player.getOffhandItem()))
                && state.observations(type, EvolutionRules.Habit.BAIT_ATTACK) >= 3;
        if (!(bow || blade || shield || herd || bait)) return false;
        Vec3 away = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize();
        if (away.lengthSqr() < .1) return false;
        Vec3 side = new Vec3(-away.z, 0, away.x).scale(mob.getRandom().nextBoolean() ? 1 : -1);
        Encounter e = new Encounter(mob, player, world, away, side, stage);
        if (!execute) return true;
        if (herd) return reaction.onWitness(e);
        if (bow || shield || bait) return reaction.onTactic(e);
        return reaction.onWeapon(e);
    }
}
