package com.muzidawang.stringgen.compat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 通用附魔兼容：给“没有写 ENCHANTABLE 组件、又不属于原版命名空间”的工具/武器/护甲
 * 一个默认附魔值，并让附魔的 canEnchant 对它们放行。
 *
 * 只影响模组物品，且物品自身已带 ENCHANTABLE 组件时不介入。
 */
public final class EnchantCompat {
	public static final int DEFAULT_VALUE = 15;

	private EnchantCompat() {
	}

	public static boolean needsGenericEnchant(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}

		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());

		if (id == null || id.getNamespace().equals("minecraft")) {
			return false;
		}

		if (stack.getPrototype().get(DataComponents.ENCHANTABLE) != null) {
			return false;
		}

		if (stack.has(DataComponents.TOOL)
				|| stack.has(DataComponents.WEAPON)
				|| stack.has(DataComponents.PIERCING_WEAPON)
				|| stack.has(DataComponents.KINETIC_WEAPON)) {
			return true;
		}

		String path = id.getPath();

		if (path.endsWith("_bow") || path.endsWith("_crossbow") || path.endsWith("_trident")) {
			return true;
		}

		return stack.has(DataComponents.EQUIPPABLE);
	}
}
