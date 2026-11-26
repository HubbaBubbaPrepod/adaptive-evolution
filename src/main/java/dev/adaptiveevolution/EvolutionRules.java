package dev.adaptiveevolution;

import java.util.Locale;
import java.util.Map;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;

public final class EvolutionRules {
    static final int MAX_LEVEL = 4;
    static final int PURSUIT_XP = 20;
    static final int REINFORCEMENTS_XP = 60;
    static final Map<String, EntityType<?>> SPECIES = Map.of(
            "zombie", EntityType.ZOMBIE, "sheep", EntityType.SHEEP,
            "skeleton", EntityType.SKELETON, "spider", EntityType.SPIDER, "piglin", EntityType.PIGLIN);
    private static final int[] THRESHOLDS = {PURSUIT_XP, REINFORCEMENTS_XP, 150, 320};

    public enum Habit {
        BLADE, SHIELD, BOW, BARRIER, DIAMOND_GEAR, NETHERITE_GEAR, HERD_ATTACK, BAIT_ATTACK;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private EvolutionRules() {
    }

    static int nextThreshold(int level) {
        return THRESHOLDS[level];
    }

    public static boolean isSurvivalPlayer(Entity entity) {
        return entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator();
    }

    public static boolean carriesBlade(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof SwordItem
                || player.getMainHandItem().getItem() instanceof AxeItem;
    }

    static boolean carriesShield(ServerPlayer player) {
        return player.getOffhandItem().is(Items.SHIELD) || player.getMainHandItem().is(Items.SHIELD);
    }

    static Habit materialSeen(ItemStack stack) {
        if (stack.getItem() instanceof TieredItem tool) {
            if (tool.getTier() == Tiers.NETHERITE) {
                return Habit.NETHERITE_GEAR;
            }
            if (tool.getTier() == Tiers.DIAMOND) {
                return Habit.DIAMOND_GEAR;
            }
        } else if (stack.getItem() instanceof ArmorItem armor) {
            if (armor.getMaterial().equals(ArmorMaterials.NETHERITE)) {
                return Habit.NETHERITE_GEAR;
            }
            if (armor.getMaterial().equals(ArmorMaterials.DIAMOND)) {
                return Habit.DIAMOND_GEAR;
            }
        }
        return null;
    }

    static boolean carriesBow(ServerPlayer player) {
        return player.getMainHandItem().is(Items.BOW) || player.getMainHandItem().is(Items.CROSSBOW);
    }
}
