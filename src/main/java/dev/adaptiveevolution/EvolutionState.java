package dev.adaptiveevolution;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;

public final class EvolutionState extends SavedData {
    private static final String XP_KEY = "Experience";
    private static final String HABITS_KEY = "Habits";
    private static final String MATURE_KEY = "Mature";
    private static final Factory<EvolutionState> TYPE =
            new Factory<>(EvolutionState::new, EvolutionState::fromNbt, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    public enum Feature {
        MINING, SIEGES, SETTLEMENTS, LOOTING, ADAPTATION;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final BlockWorkBudget blockWork = new BlockWorkBudget();
    private final CompoundTag settings;
    private final CompoundTag experience;
    private final CompoundTag habits;
    private boolean mature;
    private long day;

    private EvolutionState() {
        this(new CompoundTag(), new CompoundTag(), new CompoundTag(), false);
    }

    private EvolutionState(CompoundTag experience, CompoundTag habits, CompoundTag settings, boolean mature) {
        this.settings = settings;
        this.experience = experience;
        this.habits = habits;
        this.mature = mature;
    }

    public static EvolutionState get(MinecraftServer server) {
        EvolutionState state = server.overworld().getDataStorage().computeIfAbsent(TYPE, "adaptive_evolution");
        state.day = Math.max(0, server.overworld().getDayTime() / 24000);
        if (!state.mature && state.day > 0 && !state.experience.isEmpty()) {
            state.mature = true;
            state.setDirty();
        }
        return state;
    }

    public boolean enabled(Feature feature) {
        return settings.contains(feature.key()) ? settings.getBoolean(feature.key()) : EvolutionDefaults.enabled(feature);
    }

    public void setEnabled(Feature feature, boolean enabled) {
        if (!settings.contains(feature.key()) || enabled(feature) != enabled) {
            settings.putBoolean(feature.key(), enabled);
            setDirty();
        }
    }

    public boolean allowBlockWork(ServerLevel world, BlockPos pos) {
        return blockWork.take(world, pos);
    }

    public int experience(EntityType<?> species) {
        return Math.max(0, experience.getInt(speciesKey(species)));
    }

    public int level(EntityType<?> species) {
        if (!mature) {
            return 0;
        }
        int xp = experience(species);
        int level = 0;
        while (level < EvolutionRules.MAX_LEVEL && xp >= EvolutionRules.nextThreshold(level)) {
            level++;
        }
        return level;
    }

    public int zombieLevel() {
        return level(EntityType.ZOMBIE);
    }

    public int observations(EntityType<?> species, EvolutionRules.Habit habit) {
        return habits.getCompound(speciesKey(species)).getInt(habit.key());
    }

    public boolean trainingOnly() {
        return !mature && day == 0;
    }

    void learn(EntityType<?> species, int points) {
        int previous = experience(species);
        int bonus = (int) Math.min(day / 10, 4);
        long earned = points + (long) points * bonus / 4;
        int updated = (int) Math.min(previous + earned, Integer.MAX_VALUE);
        if (updated != previous) {
            experience.putInt(speciesKey(species), updated);
            if (day > 0) {
                mature = true;
            }
            setDirty();
        }
    }

    void observe(EntityType<?> species, EvolutionRules.Habit habit) {
        String key = speciesKey(species);
        CompoundTag observations = habits.getCompound(key);
        int count = Math.max(0, observations.getInt(habit.key()));
        if (count < 1000) {
            observations.putInt(habit.key(), count + 1);
            habits.put(key, observations);
            setDirty();
        }
    }

    private static String speciesKey(EntityType<?> species) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(species).toString();
    }

    private static EvolutionState fromNbt(CompoundTag nbt, HolderLookup.Provider registries) {
        CompoundTag experience = nbt.getCompound(XP_KEY).copy();
        boolean mature = nbt.contains(MATURE_KEY, Tag.TAG_BYTE) ? nbt.getBoolean(MATURE_KEY) : !experience.isEmpty();
        return new EvolutionState(experience, nbt.getCompound(HABITS_KEY).copy(),
                nbt.getCompound("Settings").copy(), mature);
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
        nbt.put(XP_KEY, experience.copy());
        nbt.put(HABITS_KEY, habits.copy());
        nbt.putBoolean(MATURE_KEY, mature);
        nbt.put("Settings", settings.copy());
        return nbt;
    }
}
