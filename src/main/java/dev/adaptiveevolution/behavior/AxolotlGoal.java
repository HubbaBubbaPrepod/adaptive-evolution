package dev.adaptiveevolution.behavior;

import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.axolotl.Axolotl;

public final class AxolotlGoal extends AnimalBehavior {
    public AxolotlGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        Axolotl axolotl = (Axolotl) e.mob();
        if (axolotl.isInWater() && axolotl.getHealth() <= axolotl.getMaxHealth() * .6
                && !axolotl.isPlayingDead()) {
            axolotl.getBrain().setMemory(MemoryModuleType.PLAY_DEAD_TICKS, 100);
            return true;
        }
        return water(e, .26, -.17, .05);
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return water(e,.20,-.22,0);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return water(e,.18,-.10,.26);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return water(e,.12,-.28,.32);
    }
}
