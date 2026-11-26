package dev.adaptiveevolution;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

final class BlockWorkBudget {
    private static final int MAX_CHANGES = 10;
    private static final long WINDOW = 1200;

    private record Region(ResourceKey<Level> dimension, ChunkPos chunk) {}
    private record Quota(long until, int used) {}

    private final Map<Region, Quota> regions = new HashMap<>();
    private long nextCleanup;

    boolean take(ServerLevel world, BlockPos pos) {
        long now = world.getGameTime();
        if (now >= nextCleanup) {
            regions.values().removeIf(quota -> now >= quota.until());
            nextCleanup = now + WINDOW;
        }

        Region region = new Region(world.dimension(), new ChunkPos(pos));
        Quota quota = regions.get(region);
        if (quota == null || now >= quota.until()) {
            regions.put(region, new Quota(now + WINDOW, 1));
            return true;
        }
        if (quota.used() >= MAX_CHANGES) {
            return false;
        }
        regions.put(region, new Quota(quota.until(), quota.used() + 1));
        return true;
    }
}
