package dev.adaptiveevolution;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.Sheep;

public final class SheepFlightGoal extends PanicGoal {
    private static final Map<Sheep, Long> WARNED_UNTIL = new WeakHashMap<>();

    private final Sheep sheep;

    public SheepFlightGoal(Sheep sheep) {
        super(sheep, 1.5);
        this.sheep = sheep;
    }

    public static void warnHerd(ServerLevel world, Sheep victim) {
        long until = world.getGameTime() + 90;
        int warned = 0;
        for (Sheep nearby : world.getEntitiesOfClass(Sheep.class, victim.getBoundingBox().inflate(8),
                sheep -> sheep != victim && sheep.isAlive() && sheep.hasLineOfSight(victim))) {
            WARNED_UNTIL.put(nearby, until);
            if (++warned == 12) {
                break;
            }
        }
    }

    @Override
    protected boolean shouldPanic() {
        return WARNED_UNTIL.getOrDefault(sheep, 0L) > sheep.level().getGameTime();
    }
}
