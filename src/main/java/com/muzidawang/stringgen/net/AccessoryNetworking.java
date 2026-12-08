package com.muzidawang.stringgen.net;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.accessory.AccessoryInventory;
import com.muzidawang.stringgen.menu.AccessoryMenus;

public final class AccessoryNetworking {
	private AccessoryNetworking() {
	}

	public static void register() {
		// 26.3 的方法名是 clientboundPlay()/serverboundPlay()，不是 playS2C/playC2S。
		PayloadTypeRegistry.clientboundPlay().register(AccessorySyncPayload.TYPE, AccessorySyncPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(OpenAccessoryPayload.TYPE, OpenAccessoryPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(OpenAccessoryPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			context.server().execute(() -> AccessoryMenus.open(player));
		});
	}

	public static void sync(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, AccessorySyncPayload.TYPE)) {
			return;
		}

		AccessoryInventory inventory = AccessoryInventory.get(player);
		List<ItemStack> items = new java.util.ArrayList<>(inventory.getContainerSize());

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			items.add(inventory.getItem(i).copy());
		}

		ServerPlayNetworking.send(player, new AccessorySyncPayload(items));
	}
}
