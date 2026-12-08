package com.muzidawang.stringgen.client;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.world.entity.player.Player;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * 把饰品栏物品的亮度换算成 LambDynamicLights 的亮度值。
 *
 * 通过反射调用 LDL 的物品亮度表（torch.json 等定义的值），避免引入编译依赖；
 * 反射不可用时退化为方块自身的光照等级。
 */
public final class AccessoryLightHelper {
	private static boolean reflectionResolved;
	private static boolean reflectionBroken;
	private static Object manager;
	private static Method getLuminance;
	private static List<ItemStack> cachedItems;
	private static int cachedLuminance;
	private static Player curiosPlayer;
	private static int curiosTick = -1;
	private static int curiosLuminance;

	private AccessoryLightHelper() {
	}

	public static int luminance() {
		List<ItemStack> items = ClientAccessoryCache.items();

		// LDL 对每个实体每帧都会问亮度，这里按同步包的列表引用缓存结果，避免高频反射调用。
		if (items == cachedItems) {
			return cachedLuminance;
		}

		int max = 0;

		for (ItemStack stack : items) {
			if (stack.isEmpty()) {
				continue;
			}

			max = Math.max(max, itemLuminance(stack));

			if (max >= 15) {
				break;
			}
		}

		cachedItems = items;
		cachedLuminance = max;
		return max;
	}

	/**
	 * Curios 槽位物品的亮度。Curios 每 tick 才可能变化，按玩家 + tickCount 缓存，
	 * 避免 LDL 每帧查询时反复反射遍历槽位。
	 */
	public static int curiosLuminance(Player player) {
		if (player == curiosPlayer && player.tickCount == curiosTick) {
			return curiosLuminance;
		}

		int max = 0;

		for (ItemStack stack : com.muzidawang.stringgen.compat.CuriosAccessories.equipped(player)) {
			if (stack.isEmpty()) {
				continue;
			}

			max = Math.max(max, itemLuminance(stack));

			if (max >= 15) {
				break;
			}
		}

		curiosPlayer = player;
		curiosTick = player.tickCount;
		curiosLuminance = max;
		return max;
	}

	private static int itemLuminance(ItemStack stack) {
		if (resolve()) {
			try {
				return (int) (Integer) getLuminance.invoke(manager, stack, false);
			} catch (ReflectiveOperationException e) {
				reflectionBroken = true;
			}
		}

		// 兜底：方块类物品直接读取方块光照等级（火把 14、灯笼 15 等）。
		if (stack.getItem() instanceof BlockItem blockItem) {
			return blockItem.getBlock().defaultBlockState().getLightEmission();
		}

		return 0;
	}

	private static boolean resolve() {
		if (reflectionBroken) {
			return false;
		}

		if (reflectionResolved) {
			return true;
		}

		reflectionResolved = true;

		try {
			Class<?> main = Class.forName("dev.lambdaurora.lambdynlights.LambDynLights");
			Object instance = main.getMethod("get").invoke(null);
			manager = main.getMethod("itemLightSourceManager").invoke(instance);

			Class<?> managerType = Class.forName("dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager");
			getLuminance = managerType.getMethod("getLuminance", ItemStack.class, boolean.class);
			return true;
		} catch (ReflectiveOperationException | LinkageError e) {
			reflectionBroken = true;
			return false;
		}
	}
}
