package dev.adaptiveevolution;

import net.minecraft.world.entity.monster.Zombie;

public enum ZombieRole {
    ORDINARY, GUARD, MARKSMAN, MINER, SMITH;

    public static ZombieRole of(Zombie zombie, int level) {
        if (level < 3) {
            return ORDINARY;
        }
        return switch (Math.floorMod(zombie.getUUID().hashCode(), 10)) {
            case 0 -> GUARD;
            case 1 -> MARKSMAN;
            case 2 -> MINER;
            case 3 -> SMITH;
            default -> ORDINARY;
        };
    }
}
