package com.muzidawang.stringgen.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 给手持物品写入 Curios 的属性组件（curios:attribute_modifiers），纯反射。
 *
 * 26.3 没有 NBT，Curios 17 的属性走独立组件（不读原版 ATTRIBUTE_MODIFIERS），
 * 这里用 CurioAttributeModifiers.Builder 构造并与已有条目合并后写回。
 */
public final class CuriosAttributes {
	private static boolean probed;
	private static boolean available;
	private static Field componentField;
	private static Method builderMethod;
	private static Method addModifierPlain;
	private static Method addModifierSlots;
	private static Method addModifierPredicate;
	private static Method buildMethod;

	private CuriosAttributes() {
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
			buildMethod = modifiersClass.getMethod("build");

			Class<?> builderClass = Class.forName("top.theillusivec4.curios.api.CurioAttributeModifiers$Builder");
			Class<?> predicateClass = Class.forName("top.theillusivec4.curios.api.common.slot.SlotTypePredicate");

			addModifierPlain = builderClass.getMethod("addModifier", Holder.class, AttributeModifier.class);
			addModifierSlots = builderClass.getMethod("addModifier", Holder.class, AttributeModifier.class, String[].class);
			addModifierPredicate = builderClass.getMethod("addModifier", Holder.class, AttributeModifier.class, predicateClass);

			available = true;
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Curios 属性组件桥接失败（忽略）：{}", throwable.toString());
		}
	}

	/**
	 * 给物品追加/覆盖一条 Curios 属性。slot 为 null 表示任意槽位。
	 * 返回 null 表示成功，否则为失败原因。
	 */
	public static String apply(ItemStack stack, Identifier attributeId, double amount, String slot) {
		probe();

		if (!available) {
			return "未安装 Curios 或不支持该 API";
		}

		if (stack.isEmpty()) {
			return "请手持要修改的物品";
		}

		var holder = BuiltInRegistries.ATTRIBUTE.get(attributeId);

		if (holder.isEmpty()) {
			return "不存在的属性: " + attributeId;
		}

		try {
			Identifier modifierId = StringGeneratorMod.id("curio_" + attributeId.getPath());
			AttributeModifier modifier = new AttributeModifier(modifierId, amount, AttributeModifier.Operation.ADD_VALUE);

			Object builder = builderMethod.invoke(null);
			@SuppressWarnings("unchecked")
			DataComponentType<Object> type = (DataComponentType<Object>) componentField.get(null);

			Object existing = stack.get(type);

			if (existing != null) {
				Method entryList = existing.getClass().getMethod("modifiers");
				@SuppressWarnings("unchecked")
				List<Object> entries = (List<Object>) entryList.invoke(existing);

				for (Object entry : entries) {
					Method attr = entry.getClass().getMethod("attributeHolder");
					Method mod = entry.getClass().getMethod("modifier");
					Method predicate = entry.getClass().getMethod("slotType");
					addModifierPredicate.invoke(builder, attr.invoke(entry), mod.invoke(entry), predicate.invoke(entry));
				}
			}

			if (slot == null || slot.isBlank()) {
				addModifierPlain.invoke(builder, holder.get(), modifier);
			} else {
				addModifierSlots.invoke(builder, holder.get(), modifier, new String[] { slot });
			}

			stack.set(type, buildMethod.invoke(builder));
			return null;
		} catch (Throwable throwable) {
			return "写入失败: " + throwable.getClass().getSimpleName();
		}
	}
}
