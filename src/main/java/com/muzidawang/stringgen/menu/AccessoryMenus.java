package com.muzidawang.stringgen.menu;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.accessory.AccessoryInventory;

public final class AccessoryMenus {
	public static final MenuType<AccessoryScreenHandler> TYPE = Registry.register(
			BuiltInRegistries.MENU,
			StringGeneratorMod.id("accessories"),
			new MenuType<>(AccessoryScreenHandler::new, FeatureFlags.VANILLA_SET)
	);

	private AccessoryMenus() {
	}

	public static void register() {
		// 触发类初始化。
	}

	public static void open(ServerPlayer player) {
		AccessoryInventory inventory = AccessoryInventory.get(player);
		player.openMenu(new SimpleMenuProvider(
				(containerId, playerInventory, ignored) -> new AccessoryScreenHandler(containerId, playerInventory, inventory),
				Component.translatable("container.stringgen.accessories")
		));
	}
}
