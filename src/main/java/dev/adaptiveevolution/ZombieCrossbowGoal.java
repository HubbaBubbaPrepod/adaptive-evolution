package dev.adaptiveevolution;

import java.util.EnumSet;

import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ZombieCrossbowGoal extends Goal {
    private final Zombie zombie;
    private long releaseAt;
    private long readyAt;
    private boolean fired;

    public ZombieCrossbowGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return zombie.level() instanceof ServerLevel world && world.getGameTime() >= readyAt && canAim()
                && ZombieRole.of(zombie, EvolutionState.get(world.getServer()).zombieLevel()) == ZombieRole.MARKSMAN;
    }

    @Override
    public boolean canContinueToUse() {
        return !fired && canAim();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        fired = false;
        releaseAt = zombie.level().getGameTime() + 25;
        readyAt = releaseAt + 28;
        zombie.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (!canAim()) {
            return;
        }
        LivingEntity target = zombie.getTarget();
        zombie.lookAt(Anchor.EYES, target.getEyePosition());
        if (zombie.level().getGameTime() < releaseAt) {
            return;
        }

        ItemStack weapon = zombie.getMainHandItem();
        ItemStack ammo = ZombieSupply.of(zombie).removeItemType(Items.ARROW, 1);
        if (ammo.isEmpty()) {
            return;
        }
        AbstractArrow arrow = ProjectileUtil.getMobArrow(zombie, ammo, 1, weapon);
        double dx = target.getX() - arrow.getX();
        double dz = target.getZ() - arrow.getZ();
        double dy = target.getY(0.4) - arrow.getY() + Math.hypot(dx, dz) * 0.1;
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.shoot(dx, dy, dz, 2.6f, 3.5f);
        if (zombie.level().addFreshEntity(arrow)) {
            weapon.hurtAndBreak(1, zombie, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        } else {
            ZombieSupply.of(zombie).addItem(ammo);
        }
        fired = true;
    }

    private boolean canAim() {
        LivingEntity target = zombie.getTarget();
        if (!EvolutionRules.isSurvivalPlayer(target) || !target.isAlive()
                || !zombie.getMainHandItem().is(Items.CROSSBOW)
                || ZombieSupply.of(zombie).countItem(Items.ARROW) == 0) {
            return false;
        }
        double distance = zombie.distanceToSqr(target);
        return distance >= 9 && distance <= 225 && zombie.getSensing().hasLineOfSight(target);
    }
}
