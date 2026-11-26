package dev.adaptiveevolution;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class ZombieEquipment {
    private ZombieEquipment() {
    }

    public static void equipOnSpawn(Zombie zombie, int level, RandomSource random) {
        if (level == 0 || random.nextFloat() >= (level == 1 ? 0.35f : 0.55f)) {
            return;
        }

        ZombieRole role = ZombieRole.of(zombie, level);
        if (role == ZombieRole.MINER) {
            equipSpawnItem(zombie, EquipmentSlot.MAINHAND, Items.IRON_PICKAXE);
            if (level == 4) {
                equipSpawnItem(zombie, EquipmentSlot.OFFHAND, Items.STONE_AXE);
            }
        } else if (role == ZombieRole.MARKSMAN) {
            equipSpawnItem(zombie, EquipmentSlot.MAINHAND, Items.CROSSBOW);
            if (zombie.getMainHandItem().is(Items.CROSSBOW)) {
                ZombieSupply.of(zombie).addItem(new ItemStack(Items.ARROW, 3));
            }
        } else if (role == ZombieRole.GUARD) {
            equipSpawnItem(zombie, EquipmentSlot.OFFHAND, Items.SHIELD);
        }

        if (level == 1) {
            equipSpawnItem(zombie, EquipmentSlot.MAINHAND, random.nextBoolean() ? Items.STONE_SWORD : Items.WOODEN_SWORD);
            equipSpawnItem(zombie, EquipmentSlot.HEAD, Items.LEATHER_HELMET);
        } else {
            EvolutionState state = EvolutionState.get(((ServerLevel) zombie.level()).getServer());
            boolean netherite = level == 4 && state.observations(EntityType.ZOMBIE, EvolutionRules.Habit.NETHERITE_GEAR) >= 6
                    && random.nextInt(24) == 0;
            boolean diamond = !netherite && level >= 3
                    && state.observations(EntityType.ZOMBIE, EvolutionRules.Habit.DIAMOND_GEAR) >= 5
                    && random.nextInt(10) == 0;
            Item weapon = netherite ? Items.NETHERITE_SWORD : diamond ? Items.DIAMOND_SWORD
                    : random.nextFloat() < 0.8f ? Items.IRON_SWORD : Items.IRON_AXE;
            boolean vacantHand = zombie.getMainHandItem().isEmpty();
            equipSpawnItem(zombie, EquipmentSlot.MAINHAND, weapon);
            if (vacantHand && netherite) {
                zombie.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(Enchantments.SHARPNESS)
                        .ifPresent(sharpness -> zombie.getMainHandItem().enchant(sharpness, 2));
            }
            if (random.nextBoolean()) {
                equipSpawnItem(zombie, EquipmentSlot.HEAD, netherite ? Items.NETHERITE_HELMET : diamond ? Items.DIAMOND_HELMET : Items.IRON_HELMET);
            } else {
                equipSpawnItem(zombie, EquipmentSlot.CHEST, netherite ? Items.NETHERITE_CHESTPLATE : diamond ? Items.DIAMOND_CHESTPLATE : Items.IRON_CHESTPLATE);
            }
            if (random.nextFloat() < 0.4f) {
                equipSpawnItem(zombie, EquipmentSlot.OFFHAND, Items.SHIELD);
            }
        }
    }

    private static void equipSpawnItem(Zombie zombie, EquipmentSlot slot, Item item) {
        if (zombie.getItemBySlot(slot).isEmpty()) {
            zombie.setItemSlot(slot, item.getDefaultInstance());
            zombie.setDropChance(slot, 0);
        }
    }

    public static EquipmentSlot upgradeSlot(Zombie zombie, ItemStack candidate, int level) {
        if (candidate.isEmpty() || level == 0) {
            return null;
        }

        ZombieRole role = ZombieRole.of(zombie, level);
        EquipmentSlot slot;
        switch (candidate.getItem()) {
            case ArmorItem armor when armor.getEquipmentSlot() != EquipmentSlot.BODY -> slot = armor.getEquipmentSlot();
            case SwordItem ignored -> slot = EquipmentSlot.MAINHAND;
            case AxeItem ignored -> slot = EquipmentSlot.MAINHAND;
            case PickaxeItem ignored when role == ZombieRole.MINER -> slot = EquipmentSlot.MAINHAND;
            default -> {
                if (role == ZombieRole.MARKSMAN && candidate.is(Items.CROSSBOW)) {
                    slot = EquipmentSlot.MAINHAND;
                } else if (candidate.is(Items.SHIELD) && level >= 2) {
                    slot = EquipmentSlot.OFFHAND;
                } else {
                    return null;
                }
            }
        }

        ItemStack current = zombie.getItemBySlot(slot);
        if (current.isEmpty()) {
            return slot;
        }
        if (EnchantmentHelper.has(current, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            return null;
        }
        if (slot == EquipmentSlot.OFFHAND && !current.is(Items.SHIELD)) {
            return null;
        }

        boolean specialUpgrade = roleTool(candidate, role);
        if (slot == EquipmentSlot.MAINHAND && specialUpgrade != roleTool(current, role)) {
            return specialUpgrade ? slot : null;
        }

        int quality = Double.compare(quality(zombie, candidate, slot), quality(zombie, current, slot));
        if (quality != 0) {
            return quality > 0 ? slot : null;
        }
        int enchantments = Integer.compare(candidate.getEnchantments().size(), current.getEnchantments().size());
        if (enchantments != 0) {
            return enchantments > 0 ? slot : null;
        }
        return candidate.getMaxDamage() - candidate.getDamageValue() > current.getMaxDamage() - current.getDamageValue()
                ? slot : null;
    }

    private static boolean roleTool(ItemStack stack, ZombieRole role) {
        return (role == ZombieRole.MINER && stack.getItem() instanceof PickaxeItem)
                || (role == ZombieRole.MARKSMAN && stack.is(Items.CROSSBOW));
    }

    private static double quality(Zombie zombie, ItemStack stack, EquipmentSlot slot) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return armor.getDefense() * 10 + armor.getToughness();
        }
        if (slot == EquipmentSlot.MAINHAND) {
            return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                    .compute(zombie.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), slot);
        }
        return 0;
    }
}
