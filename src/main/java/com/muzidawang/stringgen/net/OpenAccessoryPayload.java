package com.muzidawang.stringgen.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C2S：客户端按下 G 键后请求打开饰品界面。
 */
public record OpenAccessoryPayload() implements CustomPacketPayload {
	public static final Type<OpenAccessoryPayload> TYPE = new Type<>(
			Identifier.fromNamespaceAndPath("stringgen", "open_accessory")
	);

	// 不用 StreamCodec.unit：它会做 equals 校验，单例反序列化稍不注意就会掉线。
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenAccessoryPayload> CODEC = StreamCodec.of(
			(buf, payload) -> {
			},
			buf -> new OpenAccessoryPayload()
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
