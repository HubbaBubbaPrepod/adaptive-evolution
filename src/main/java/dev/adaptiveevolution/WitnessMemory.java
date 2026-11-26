package dev.adaptiveevolution;

import net.minecraft.server.level.ServerPlayer;

public interface WitnessMemory {
    void adaptiveEvolution$rememberAttacker(ServerPlayer attacker);
    ServerPlayer adaptiveEvolution$witnessedAttacker();
}
