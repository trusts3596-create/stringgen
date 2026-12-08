package com.muzidawang.stringgen.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.client.screen.AccessoryScreen;
import com.muzidawang.stringgen.client.screen.StringGeneratorScreen;
import com.muzidawang.stringgen.menu.AccessoryMenus;

public class StringGeneratorClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(StringGeneratorMod.STRING_GENERATOR_MENU, StringGeneratorScreen::new);
		MenuScreens.register(AccessoryMenus.TYPE, AccessoryScreen::new);
		AccessoryClient.register();
		AccessoryInventoryButton.register();
		LambDynamicLightsCompat.init();
		// 26.x 起没有 BlockRenderLayerMap：渲染层由模型贴图的透明度自动推导，
		// 本模组的 string_cross.png 只含 alpha 0/255，因此自动走 CUTOUT。
	}
}
