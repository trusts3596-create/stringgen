package com.muzidawang.stringgen.accessory;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 轻量饰品：速度/再生为动态效果，其余护符持续提供对应状态效果。
 */
public final class TestAccessories {
	public static final Item SPEED_CHARM = register("test_speed_charm", properties ->
			com.muzidawang.stringgen.compat.CuriosItemComponents.withAttribute(properties,
					net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
					0.10, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	public static final Item REGEN_CHARM = register("test_regen_charm");
	public static final Item NIGHT_VISION_CHARM = register("night_vision_charm");
	public static final Item RESISTANCE_CHARM = register("resistance_charm");
	public static final Item WATER_BREATHING_CHARM = register("water_breathing_charm");
	public static final Item FIRE_RESISTANCE_CHARM = register("fire_resistance_charm");
	public static final Item JUMP_BOOST_CHARM = register("jump_boost_charm");
	public static final Item HASTE_CHARM = register("haste_charm");

	private TestAccessories() {
	}

	public static void register() {
		// 触发类初始化；物品本身在静态字段里注册。
	}

	private static Item register(String name) {
		return register(name, properties -> properties);
	}

	private static Item register(String name, java.util.function.UnaryOperator<Item.Properties> customizer) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StringGeneratorMod.id(name));
		Item item = new Item(customizer.apply(new Item.Properties().setId(key).stacksTo(1)));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
