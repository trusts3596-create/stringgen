package com.muzidawang.stringgen.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 在物品注册时写入 Curios 原生属性组件（curios:attribute_modifiers），纯反射。
 *
 * 26.3 的 Curios 不读原版 ATTRIBUTE_MODIFIERS，只认自己的组件；写入后
 * 物品放进 Curios 槽即可由 Curios 原生应用属性并显示在提示框里。
 * Curios 未安装或初始化较晚时静默跳过（此时本模组的饰品栏效果仍然生效）。
 */
public final class CuriosItemComponents {
	private static boolean probed;
	private static boolean available;
	private static Field componentField;
	private static Method builderMethod;
	private static Method addModifierPlain;
	private static Method addModifierSlots;
	private static Method buildMethod;
	private static Method withTooltipMethod;
	private static boolean loggedOnce;

	private CuriosItemComponents() {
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
			Class<?> components = Class.forName("top.theillusivec4.curios.api.CuriosDataComponents");
			componentField = components.getField("ATTRIBUTE_MODIFIERS");

			Class<?> modifiersClass = Class.forName("top.theillusivec4.curios.api.CurioAttributeModifiers");
			builderMethod = modifiersClass.getMethod("builder");
			withTooltipMethod = modifiersClass.getMethod("withTooltip", boolean.class);

			Class<?> builderClass = Class.forName("top.theillusivec4.curios.api.CurioAttributeModifiers$Builder");
			buildMethod = builderClass.getMethod("build");
			addModifierPlain = builderClass.getMethod("addModifier", Holder.class, AttributeModifier.class);
			addModifierSlots = builderClass.getMethod("addModifier", Holder.class, AttributeModifier.class, String[].class);

			available = true;
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Curios 物品组件桥接失败（忽略）：{}", throwable.toString());
		}
	}

	/** 给物品属性追加一条 Curios 属性；Curios 不可用时原样返回。 */
	public static Item.Properties withAttribute(Item.Properties properties, Holder<Attribute> attribute,
			double amount, AttributeModifier.Operation operation, String... slots) {
		probe();

		if (!available) {
			return properties;
		}

		try {
			AttributeModifier modifier = new AttributeModifier(
					StringGeneratorMod.id("curio_" + attribute.value().getDescriptionId().replace('.', '_')),
					amount, operation);

			Object builder = builderMethod.invoke(null);

			if (slots.length > 0) {
				addModifierSlots.invoke(builder, attribute, modifier, slots);
			} else {
				addModifierPlain.invoke(builder, attribute, modifier);
			}

			Object built = withTooltipMethod.invoke(buildMethod.invoke(builder), true);

			@SuppressWarnings("unchecked")
			DataComponentType<Object> type = (DataComponentType<Object>) componentField.get(null);

			if (!loggedOnce) {
				loggedOnce = true;
				StringGeneratorMod.LOGGER.info("已为饰品写入 Curios 原生属性组件");
			}

			return properties.component(type, built);
		} catch (Throwable throwable) {
			return properties;
		}
	}

	/** 启动自检：速度护符原型是否真的带上了 Curios 属性组件。 */
	public static String selfCheck() {
		probe();

		if (!available) {
			return "跳过（Curios 不可用）";
		}

		try {
			ItemStack stack = new ItemStack(com.muzidawang.stringgen.accessory.TestAccessories.SPEED_CHARM);
			return hasAttributeComponent(stack) ? "通过" : "失败（速度护符无属性组件）";
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Curios 自检异常", throwable);
			return "失败：" + throwable;
		}
	}

	/** 物品是否已带 Curios 属性组件（用于避免本模组再补挂原版属性造成双算）。 */
	public static boolean hasAttributeComponent(ItemStack stack) {
		probe();

		if (!available) {
			return false;
		}

		try {
			@SuppressWarnings("unchecked")
			DataComponentType<Object> type = (DataComponentType<Object>) componentField.get(null);
			return stack.get(type) != null;
		} catch (Throwable throwable) {
			return false;
		}
	}
}
