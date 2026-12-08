package com.muzidawang.stringgen.compat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * Curios Fabric 端口（17.x）的读取桥接，纯反射、无编译依赖。
 *
 * 17.x 的 ICuriosItemHandler#getEquippedCurios() 返回的是 Fabric Transfer Storage，
 * 槽位数据在 getCurios() 的 Map<String, ICurioStacksHandler> 里；因此主路径走 Map：
 * getCurios() → getStacks() → getSlots()/getStackInSlot(i)。
 * 另保留旧的 IItemHandler/Storage 迭代作为兜底，端口后续改 API 时不至于全瞎。
 */
public final class CuriosAccessories {
	private static boolean probed;
	private static boolean available;
	private static Method getCuriosInventory;
	private static Method getCurios;
	private static Method getStacksHandler;
	private static Method getStacks;
	private static Method getSlots;
	private static Method getStackInSlot;

	private CuriosAccessories() {
	}

	public record SlotItem(String slot, int index, ItemStack stack) {
	}

	private static Method setEquippedCurio;

	/** 找到指定物品所在的第一个 Curios 槽位。 */
	public static SlotItem findItem(Player player, net.minecraft.world.item.Item item) {
		for (SlotItem slotItem : equippedSlots(player)) {
			if (slotItem.stack().getItem() == item) {
				return slotItem;
			}
		}

		return null;
	}

	/** 遍历所有 Curios 槽位（含位置信息）。 */
	public static List<SlotItem> equippedSlots(Player player) {
		probe();

		if (!available) {
			return List.of();
		}

		try {
			Object inventory = unwrap(getCuriosInventory.invoke(null, player));

			if (inventory == null) {
				return List.of();
			}

			Method mapGetter = find(inventory.getClass(), "getCurios", 0);

			if (mapGetter == null) {
				return List.of();
			}

			Object value = unwrap(mapGetter.invoke(inventory));

			if (!(value instanceof Map<?, ?> map)) {
				return List.of();
			}

			List<SlotItem> result = new ArrayList<>();

			for (Map.Entry<?, ?> entry : map.entrySet()) {
				if (!(entry.getKey() instanceof String slot)) {
					continue;
				}

				Object handler = entry.getValue();

				if (handler == null) {
					continue;
				}

				Method stacksGetter = find(handler.getClass(), "getStacks", 0);
				Object dynamic = stacksGetter == null ? handler : unwrap(stacksGetter.invoke(handler));

				if (dynamic == null) {
					continue;
				}

				Method slotsGetter = find(dynamic.getClass(), "getSlots", 0);
				Method stackGetter = find(dynamic.getClass(), "getStackInSlot", 1);

				if (slotsGetter == null || stackGetter == null) {
					continue;
				}

				int slots = (Integer) slotsGetter.invoke(dynamic);

				for (int i = 0; i < slots; i++) {
					Object stack = stackGetter.invoke(dynamic, i);

					if (stack instanceof ItemStack itemStack && !itemStack.isEmpty()) {
						result.add(new SlotItem(slot, i, itemStack));
					}
				}
			}

			return result;
		} catch (Throwable throwable) {
			return List.of();
		}
	}

	/** 绕过准入校验，直接写入某个 Curios 槽位。 */
	public static String setSlot(Player player, String slot, int index, ItemStack stack) {
		probe();

		if (!available) {
			return "未安装 Curios";
		}

		try {
			Object inventory = unwrap(getCuriosInventory.invoke(null, player));

			if (inventory == null) {
				return "Curios 数据未就绪";
			}

			if (setEquippedCurio == null) {
				setEquippedCurio = find(inventory.getClass(), "setEquippedCurio", 3);

				if (setEquippedCurio == null) {
					return "Curios 版本不支持直接写入";
				}
			}

			setEquippedCurio.invoke(inventory, slot, index, stack);
			return null;
		} catch (Throwable throwable) {
			return "写入失败: " + throwable.getClass().getSimpleName();
		}
	}

	/** 某个槽位类型的格数。 */
	public static int slotSize(Player player, String slot) {
		probe();

		if (!available) {
			return -1;
		}

		try {
			Object inventory = unwrap(getCuriosInventory.invoke(null, player));

			if (inventory == null) {
				return -1;
			}

			Method mapGetter = find(inventory.getClass(), "getCurios", 0);
			Object value = mapGetter == null ? null : unwrap(mapGetter.invoke(inventory));

			if (!(value instanceof Map<?, ?> map)) {
				return -1;
			}

			Object handler = map.get(slot);

			if (handler == null) {
				return -1;
			}

			Method stacksGetter = find(handler.getClass(), "getStacks", 0);
			Object dynamic = stacksGetter == null ? handler : unwrap(stacksGetter.invoke(handler));

			if (dynamic == null) {
				return -1;
			}

			Object slots = invoke(dynamic, "getSlots");
			return slots instanceof Number number ? number.intValue() : -1;
		} catch (Throwable throwable) {
			return -1;
		}
	}

	public static boolean available() {
		probe();
		return available;
	}

	private static void probe() {
		if (probed) {
			return;
		}

		probed = true;

		if (!FabricLoader.getInstance().isModLoaded("curios")) {
			return;
		}

		try {
			Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
			getCuriosInventory = find(api, "getCuriosInventory", 1);
			available = getCuriosInventory != null;

			if (available) {
				StringGeneratorMod.LOGGER.info("检测到 Curios：槽位读取已绑定，护符/磁铁/属性对 Curios 槽位生效");
			}
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Curios 桥接初始化失败（忽略）：{}", throwable.toString());
		}
	}

	/** 读取 Curios 槽位里的全部非空物品；无 Curios 时返回空列表。 */
	public static List<ItemStack> equipped(Player player) {
		probe();

		if (!available) {
			return List.of();
		}

		try {
			Object inventory = unwrap(getCuriosInventory.invoke(null, player));

			if (inventory == null) {
				return List.of();
			}

			if (getCurios == null) {
				getCurios = find(inventory.getClass(), "getCurios", 0);
			}

			if (getCurios != null) {
				Object value = unwrap(getCurios.invoke(inventory));

				if (value instanceof Map<?, ?> map) {
					List<ItemStack> stacks = new ArrayList<>();

					for (Object handler : map.values()) {
						readHandler(handler, stacks);
					}

					return stacks;
				}
			}

			// 兜底：某些端口把 getEquippedCurios 做成可迭代的 Storage。
			Object storage = invokeOptional(inventory, "getEquippedCurios");

			if (storage instanceof Iterable<?> views) {
				List<ItemStack> stacks = new ArrayList<>();

				for (Object view : views) {
					if (view == null) {
						continue;
					}

					Object variant = invokeOptional(view, "resource");
					Object amount = invokeOptional(view, "amount");

					if (variant instanceof net.fabricmc.fabric.api.transfer.v1.item.ItemVariant itemVariant && amount instanceof Number number && number.longValue() > 0) {
						stacks.add(itemVariant.toStack((int) Math.min(Integer.MAX_VALUE, number.longValue())));
					}
				}

				return stacks;
			}
		} catch (Throwable ignored) {
		}

		return List.of();
	}

	private static void readHandler(Object handler, List<ItemStack> stacks) throws ReflectiveOperationException {
		if (handler == null) {
			return;
		}

		if (getStacksHandler == null) {
			getStacksHandler = find(handler.getClass(), "getStacks", 0);
		}

		Object dynamicStacks = getStacksHandler == null ? handler : unwrap(getStacksHandler.invoke(handler));

		if (dynamicStacks == null) {
			return;
		}

		if (getSlots == null || getStackInSlot == null) {
			getSlots = find(dynamicStacks.getClass(), "getSlots", 0);
			getStackInSlot = find(dynamicStacks.getClass(), "getStackInSlot", 1);
		}

		if (getSlots == null || getStackInSlot == null) {
			return;
		}

		int slots = (Integer) getSlots.invoke(dynamicStacks);

		for (int i = 0; i < slots; i++) {
			Object stack = getStackInSlot.invoke(dynamicStacks, i);

			if (stack instanceof ItemStack itemStack && !itemStack.isEmpty()) {
				stacks.add(itemStack);
			}
		}
	}

	/** 读取本模组“通用槽位”当前格数；未安装/未绑定返回 -1。 */
	public static int extraSlotCount(Player player) {
		Object dynamic = extraStacks(player);
		return dynamic == null ? -1 : (int) invokeInt(dynamic, "getSlots");
	}

	/**
	 * 调整本模组“通用槽位”格数（0-8）。
	 * 返回 null 表示成功，否则返回失败原因（中文，可直接发给玩家）。
	 */
	public static String setExtraSlotCount(Player player, int target) {
		Object dynamic = extraStacks(player);

		if (dynamic == null) {
			return "Curios 未就绪或不支持该槽位";
		}

		int current = (int) invokeInt(dynamic, "getSlots");

		if (target == current) {
			return null;
		}

		if (target > current) {
			invoke(dynamic, "grow", target - current);
			return null;
		}

		for (int i = target; i < current; i++) {
			if (!((ItemStack) invoke(dynamic, "getStackInSlot", i)).isEmpty()) {
				return "第 " + (i + 1) + " 格仍有物品，请先取出";
			}
		}

		invoke(dynamic, "shrink", current - target);
		return null;
	}

	private static Object extraStacks(Player player) {
		probe();

		if (!available) {
			return null;
		}

		try {
			Object inventory = unwrap(getCuriosInventory.invoke(null, player));

			if (inventory == null) {
				return null;
			}

			Method getCuriosMap = find(inventory.getClass(), "getCurios", 0);

			if (getCuriosMap == null) {
				return null;
			}

			Object value = unwrap(getCuriosMap.invoke(inventory));

			if (!(value instanceof Map<?, ?> map)) {
				return null;
			}

			Object handler = map.get("stringgen:generic_extra");

			if (handler == null) {
				handler = map.get("generic_extra");
			}

			if (handler == null) {
				return null;
			}

			Method getStacks = find(handler.getClass(), "getStacks", 0);
			return getStacks == null ? null : unwrap(getStacks.invoke(handler));
		} catch (Throwable throwable) {
			return null;
		}
	}

	private static int invokeInt(Object target, String name) {
		Object value = invoke(target, name);
		return value instanceof Number number ? number.intValue() : -1;
	}

	private static Object invoke(Object target, String name, Object... args) {
		try {
			for (Method method : target.getClass().getMethods()) {
				if (method.getName().equals(name) && method.getParameterCount() == args.length) {
					return method.invoke(target, args);
				}
			}
		} catch (Throwable ignored) {
		}

		return null;
	}

	private static Method find(Class<?> type, String name, int parameters) {
		for (Method method : type.getMethods()) {
			if (method.getName().equals(name) && method.getParameterCount() == parameters) {
				return method;
			}
		}

		return null;
	}

	private static Object invokeOptional(Object target, String name) {
		try {
			Method method = target.getClass().getMethod(name);

			if (method.getParameterCount() == 0) {
				return method.invoke(target);
			}
		} catch (Throwable ignored) {
		}

		return null;
	}

	private static Object unwrap(Object value) {
		if (value instanceof Optional<?> optional) {
			return optional.orElse(null);
		}

		return value;
	}
}
