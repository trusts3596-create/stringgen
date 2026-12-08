package com.muzidawang.stringgen.accessory;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.Equippable;

import com.muzidawang.stringgen.StringGeneratorTags;

/**
 * 饰品槽准入规则：
 * 1. 在 #stringgen:accessories 白名单内；
 * 2. 在 #stringgen:accessory_lights 光源标签内（火把/灯笼/模组光源）；
 * 3. 带 #stringgen:magnet 附魔，且不是武器、不是盔甲。
 */
public final class AccessoryRules {
	private AccessoryRules() {
	}

	public static boolean canPlace(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}

		if (stack.typeHolder().is(StringGeneratorTags.ACCESSORIES)) {
			return true;
		}

		if (stack.typeHolder().is(StringGeneratorTags.ACCESSORY_LIGHTS)) {
			return true;
		}

		if (stack.typeHolder().is(StringGeneratorTags.ACCESSORY_WEAPONS)) {
			return false;
		}

		if (stack.typeHolder().is(StringGeneratorTags.ACCESSORY_ARMOR)) {
			return false;
		}

		// 模组物品不一定进原版标签，这里再看通用组件：
		// 可穿戴到盔甲槽 = 盔甲；带武器组件 = 武器（工具只有 TOOL 组件，仍可佩戴）。
		if (isArmorEquipment(stack) || isWeaponComponent(stack)) {
			return false;
		}

		return magnetLevel(stack) > 0;
	}

	private static boolean isArmorEquipment(ItemStack stack) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);

		if (equippable == null) {
			return false;
		}

		EquipmentSlot slot = equippable.slot();
		return slot == EquipmentSlot.HEAD
				|| slot == EquipmentSlot.CHEST
				|| slot == EquipmentSlot.LEGS
				|| slot == EquipmentSlot.FEET
				|| slot == EquipmentSlot.BODY;
	}

	private static boolean isWeaponComponent(ItemStack stack) {
		return stack.has(DataComponents.WEAPON)
				|| stack.has(DataComponents.PIERCING_WEAPON)
				|| stack.has(DataComponents.KINETIC_WEAPON);
	}

	/** 磁铁只对指南针生效：其它物品即使有该附魔也不吸附、也不能靠它进饰品槽。 */
	public static int magnetLevel(ItemStack stack) {
		if (stack.getItem() != net.minecraft.world.item.Items.COMPASS) {
			return 0;
		}

		return enchantmentLevel(stack, StringGeneratorTags.MAGNET);
	}

	public static int safetyLevel(ItemStack stack) {
		return enchantmentLevel(stack, StringGeneratorTags.SAFETY);
	}

	public static int enchantmentLevel(ItemStack stack, net.minecraft.tags.TagKey<Enchantment> tag) {
		ItemEnchantments enchantments = stack.getEnchantments();
		int level = 0;

		for (Holder<Enchantment> enchantment : enchantments.keySet()) {
			if (enchantment.is(tag)) {
				level = Math.max(level, enchantments.getLevel(enchantment));
			}
		}

		return level;
	}
}
