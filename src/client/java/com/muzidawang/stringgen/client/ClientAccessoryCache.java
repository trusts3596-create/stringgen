package com.muzidawang.stringgen.client;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * 客户端饰品缓存（S2C 同步结果），供未来的 HUD / 动态光源扩展读取。
 */
public final class ClientAccessoryCache {
	private static List<ItemStack> items = List.of(ItemStack.EMPTY, ItemStack.EMPTY);

	private ClientAccessoryCache() {
	}

	public static void set(List<ItemStack> stacks) {
		items = List.copyOf(stacks);
	}

	public static List<ItemStack> items() {
		return items;
	}
}
