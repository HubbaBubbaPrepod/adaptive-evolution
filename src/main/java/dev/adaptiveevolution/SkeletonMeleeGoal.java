package dev.adaptiveevolution;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;

public final class SkeletonMeleeGoal extends MeleeAttackGoal {
    private final AbstractSkeleton skeleton;

    public SkeletonMeleeGoal(AbstractSkeleton skeleton) {
        super(skeleton, 1.13, false);
        this.skeleton = skeleton;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = skeleton.getTarget();
        return skeleton.level() instanceof ServerLevel world && EvolutionRules.isSurvivalPlayer(target)
                && skeleton.distanceToSqr(target) < 16 && skeleton.getMainHandItem().is(Items.BOW)
                && skeleton.getOffhandItem().getItem() instanceof SwordItem
                && EvolutionState.get(world.getServer()).level(EntityType.SKELETON) >= 3 && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = skeleton.getTarget();
        return EvolutionRules.isSurvivalPlayer(target) && skeleton.distanceToSqr(target) < 25
                && skeleton.getMainHandItem().getItem() instanceof SwordItem && super.canContinueToUse();
    }

    @Override
    public void start() {
        skeleton.stopUsingItem();
        switchHands();
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        if (skeleton.getOffhandItem().is(Items.BOW)
                && (skeleton.getMainHandItem().isEmpty() || skeleton.getMainHandItem().getItem() instanceof SwordItem)) {
            switchHands();
        }
    }

    private void switchHands() {
        var held = skeleton.getMainHandItem();
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, skeleton.getOffhandItem());
        skeleton.setItemSlot(EquipmentSlot.OFFHAND, held);
    }
}
