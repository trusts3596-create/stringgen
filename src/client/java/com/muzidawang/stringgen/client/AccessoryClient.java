package com.muzidawang.stringgen.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.client.screen.AccessoryScreen;
import com.muzidawang.stringgen.net.AccessorySyncPayload;
import com.muzidawang.stringgen.net.OpenAccessoryPayload;

public final class AccessoryClient {
	// GLFW 的 G 键键码（客户端编译类路径不暴露 lwjgl，所以直接用数值）。
	private static final int KEY_G = 71;
	private static KeyMapping openKey;

	private AccessoryClient() {
	}

	public static void register() {
		// 26.3 自建按键分类：翻译键为 key.category.<namespace>.<path>。
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(StringGeneratorMod.MOD_ID, "accessories")
		);

		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.stringgen.open_accessories",
				KEY_G,
				category
		));

		ClientTickEvents.END_CLIENT_TICK.register(AccessoryClient::onEndClientTick);

		ClientPlayNetworking.registerGlobalReceiver(AccessorySyncPayload.TYPE, (payload, context) -> {
			ClientAccessoryCache.set(payload.items());
			// 多人服上以服务端槽位数构造客户端菜单，避免数量不一致。
			com.muzidawang.stringgen.accessory.AccessoryInventory.applySlotCountFromServer(payload.items().size());
		});
	}

	private static void onEndClientTick(Minecraft client) {
		while (openKey.consumeClick()) {
			if (client.player == null) {
				continue;
			}

			// 26.3 的当前界面在 Minecraft.gui 上。
			if (client.gui.screen() instanceof AccessoryScreen) {
				continue;
			}

			ClientPlayNetworking.send(new OpenAccessoryPayload());
		}
	}
}
