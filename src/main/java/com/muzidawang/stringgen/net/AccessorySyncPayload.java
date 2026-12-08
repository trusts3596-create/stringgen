package com.muzidawang.stringgen.net;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * S2C：把玩家 2 格饰品同步给客户端（客户端缓存，供 HUD/动态光源等扩展使用）。
 */
public record AccessorySyncPayload(List<ItemStack> items) implements CustomPacketPayload {
	public static final Type<AccessorySyncPayload> TYPE = new Type<>(
			Identifier.fromNamespaceAndPath("stringgen", "accessory_sync")
	);

	public static final StreamCodec<RegistryFriendlyByteBuf, AccessorySyncPayload> CODEC = StreamCodec.composite(
			ItemStack.OPTIONAL_LIST_STREAM_CODEC,
			AccessorySyncPayload::items,
			AccessorySyncPayload::new
	);

	public AccessorySyncPayload {
		items = List.copyOf(items);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
