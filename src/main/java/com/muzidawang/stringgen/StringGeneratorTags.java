package com.muzidawang.stringgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public final class StringGeneratorTags {
	// 挂进这个标签的附魔都会触发“掉落自动冶炼”，模组也可以把自己的附魔加进来。
	public static final TagKey<Enchantment> SMELTS_BLOCK_LOOT = enchantmentTag("smelts_block_loot");

	// 挂进这个标签的附魔都会触发“自动喂食”。
	public static final TagKey<Enchantment> AUTO_FEEDING = enchantmentTag("auto_feeding");

	// 自动喂食不会消耗的食物（默认腐败/有害/高价值食物）。
	public static final TagKey<Item> AUTO_FEEDING_BLACKLIST = itemTag("auto_feeding_blacklist");

	// 白名单：任何情况下都可以放进饰品槽。
	public static final TagKey<Item> ACCESSORIES = itemTag("accessories");

	// 火把/灯笼等自带光的物品，无需附魔即可放进饰品槽。
	public static final TagKey<Item> ACCESSORY_LIGHTS = itemTag("accessory_lights");

	// 磁铁附魔的“武器/盔甲”排除组合标签。
	public static final TagKey<Item> ACCESSORY_WEAPONS = itemTag("accessory_weapons");
	public static final TagKey<Item> ACCESSORY_ARMOR = itemTag("accessory_armor");

	// 挂进这个标签的附魔都算“磁铁”，方便其它模组复用准入规则。
	public static final TagKey<Enchantment> MAGNET = enchantmentTag("magnet");

	// 挂进这个标签的附魔都算“安全”（鞘翅减伤）。
	public static final TagKey<Enchantment> SAFETY = enchantmentTag("safety");

	private StringGeneratorTags() {
	}

	private static TagKey<Enchantment> enchantmentTag(String name) {
		return TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(StringGeneratorMod.MOD_ID, name));
	}

	private static TagKey<Item> itemTag(String name) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(StringGeneratorMod.MOD_ID, name));
	}
}
