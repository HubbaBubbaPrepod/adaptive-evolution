package dev.adaptiveevolution;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class AdaptiveEvolution {
    private AdaptiveEvolution() {
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        var command = literal("evolution").executes(context -> showProgress(context.getSource(), EntityType.ZOMBIE));
        EvolutionRules.SPECIES.forEach((name, species) ->
                command.then(literal(name).executes(context -> showProgress(context.getSource(), species))));
        var settings = literal("settings").requires(source -> source.hasPermission(2))
                .executes(context -> showSettings(context.getSource()));
        for (EvolutionState.Feature feature : EvolutionState.Feature.values()) {
            settings.then(literal(feature.key()).then(argument("enabled", BoolArgumentType.bool()).executes(context -> {
                EvolutionState.get(context.getSource().getServer()).setEnabled(feature,
                        BoolArgumentType.getBool(context, "enabled"));
                return showSettings(context.getSource());
            })));
        }
        command.then(argument("species", ResourceLocationArgument.id()).executes(context -> {
            var id = ResourceLocationArgument.getId(context, "species");
            var species = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (species.isEmpty()) {
                context.getSource().sendFailure(Component.literal("Unknown entity type " + id));
                return 0;
            }
            return showProgress(context.getSource(), species.get());
        }));
        command.then(settings);
        command.then(literal("settlements").executes(context -> {
            CommandSourceStack source = context.getSource();
            SettlementState state = SettlementState.get(source.getServer());
            source.sendSuccess(() -> Component.literal(state.summary(source.getLevel())), false);
            return 1;
        }));
        dispatcher.register(command);
    }

    private static int showSettings(CommandSourceStack source) {
        EvolutionState state = EvolutionState.get(source.getServer());
        StringBuilder summary = new StringBuilder("Evolution settings");
        for (EvolutionState.Feature feature : EvolutionState.Feature.values()) {
            summary.append(" | ").append(feature.key()).append('=').append(state.enabled(feature));
        }
        source.sendSuccess(() -> Component.literal(summary.toString()), false);
        return 1;
    }

    public static void recordPursuit(Mob mob, ServerPlayer player) {
        if (mob.level() instanceof ServerLevel world) {
            EvolutionState state = EvolutionState.get(world.getServer());
            state.learn(mob.getType(), 1);
            observeEquipment(state, mob.getType(), player);
        }
    }

    public static void recordCombat(LivingEntity victim, DamageSource source, boolean fatal) {
        if (!(victim.level() instanceof ServerLevel world)) {
            return;
        }
        Entity attacker = source.getEntity();
        EntityType<?> species;
        ServerPlayer player;
        int points;
        if (EvolutionRules.isSurvivalPlayer(attacker) && victim instanceof Mob) {
            species = victim.getType();
            player = (ServerPlayer) attacker;
            points = fatal ? 2 : 1;
        } else if (EvolutionRules.isSurvivalPlayer(victim) && attacker instanceof Mob) {
            species = attacker.getType();
            player = (ServerPlayer) victim;
            points = fatal ? 5 : 3;
        } else {
            return;
        }

        EvolutionState state = EvolutionState.get(world.getServer());
        state.learn(species, points);
        observeEquipment(state, species, player);
        Entity projectile = source.getDirectEntity();
        if (attacker == player && !EvolutionRules.carriesBow(player) && projectile != null
                && (projectile.getType() == EntityType.ARROW || projectile.getType() == EntityType.SPECTRAL_ARROW)) {
            state.observe(species, EvolutionRules.Habit.BOW);
        }
        if (victim instanceof Sheep sheep && state.level(species) >= 2) {
            SheepFlightGoal.warnHerd(world, sheep);
        }
        if (attacker == player && victim instanceof Mob mob && AnimalReactions.supports(species)
                && state.enabled(EvolutionState.Feature.ADAPTATION)) {
            if (mob instanceof net.minecraft.world.entity.animal.Animal animal
                    && (animal.isFood(player.getMainHandItem()) || animal.isFood(player.getOffhandItem()))) {
                state.observe(species, EvolutionRules.Habit.BAIT_ATTACK);
            }
            boolean observed = false;
            for (Mob witness : world.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(7),
                    candidate -> candidate != mob && candidate.getType() == species && candidate.isAlive()
                            && !candidate.isNoAi() && candidate.hasLineOfSight(mob)
                            && candidate.hasLineOfSight(player))) {
                ((WitnessMemory) witness).adaptiveEvolution$rememberAttacker(player);
                observed = true;
            }
            if (observed) state.observe(species, EvolutionRules.Habit.HERD_ATTACK);
        }
        if (attacker == player && victim instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
            SpeciesReaction.reactDragon(dragon, player, state);
        }
    }

    private static void observeEquipment(EvolutionState state, EntityType<?> species, ServerPlayer player) {
        if (EvolutionRules.carriesBlade(player)) {
            state.observe(species, EvolutionRules.Habit.BLADE);
        }
        if (EvolutionRules.carriesShield(player)) {
            state.observe(species, EvolutionRules.Habit.SHIELD);
        }
        if (EvolutionRules.carriesBow(player)) {
            state.observe(species, EvolutionRules.Habit.BOW);
        }

        EvolutionRules.Habit observed = EvolutionRules.materialSeen(player.getMainHandItem());
        if (observed != null) {
            state.observe(species, observed);
        }
        for (ItemStack armor : player.getArmorSlots()) {
            observed = EvolutionRules.materialSeen(armor);
            if (observed != null) {
                state.observe(species, observed);
                break;
            }
        }
    }

    private static int showProgress(CommandSourceStack source, EntityType<?> species) {
        EvolutionState state = EvolutionState.get(source.getServer());
        int xp = state.experience(species);
        int level = state.level(species);
        String title = species.getDescription().getString();
        String message = title + " evolution: level " + level + ", " + xp + " XP";
        String next = state.trainingOnly() ? " | Changes unlock after the first day"
                : level == EvolutionRules.MAX_LEVEL ? " | Maximum level"
                : " | Next at " + EvolutionRules.nextThreshold(level) + " XP";
        String habits = " | Observed blade " + state.observations(species, EvolutionRules.Habit.BLADE)
                + ", shield " + state.observations(species, EvolutionRules.Habit.SHIELD)
                + ", bow " + state.observations(species, EvolutionRules.Habit.BOW)
                + ", obstacles " + state.observations(species, EvolutionRules.Habit.BARRIER)
                + ", diamond " + state.observations(species, EvolutionRules.Habit.DIAMOND_GEAR)
                + ", netherite " + state.observations(species, EvolutionRules.Habit.NETHERITE_GEAR)
                + ", witnessed attacks " + state.observations(species, EvolutionRules.Habit.HERD_ATTACK)
                + ", bait attacks " + state.observations(species, EvolutionRules.Habit.BAIT_ATTACK);
        source.sendSuccess(() -> Component.literal(message + next + habits), false);
        return level + 1;
    }
}
