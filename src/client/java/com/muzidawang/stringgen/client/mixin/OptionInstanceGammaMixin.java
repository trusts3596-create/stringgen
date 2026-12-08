package com.muzidawang.stringgen.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.serialization.Codec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

/**
 * 26.3 的 gamma 选项编码是 Codec.doubleRange(0,1)，Tweakeroo 的“亮度覆写”
 * 会把内存值写成 16，渲染能生效，但保存 options 时会报错且 gamma 行丢失。
 * 这里只对 gamma 这一项换成“编码/解码都夹到 0-1”的编码：
 * 内存继续保留覆写值（画面生效），文件始终写合法值（不再报错）。
 */
@Mixin(OptionInstance.class)
public class OptionInstanceGammaMixin {
	private static final Codec<Double> CLAMPED = Codec.DOUBLE.xmap(
			value -> Math.max(0.0, Math.min(1.0, value)),
			value -> Math.max(0.0, Math.min(1.0, value))
	);

	@Inject(method = "codec", at = @At("RETURN"), cancellable = true)
	private void stringgen$clampGammaCodec(CallbackInfoReturnable<Codec<Object>> cir) {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft == null || minecraft.options == null) {
			return;
		}

		OptionInstance<Double> gamma = minecraft.options.gamma();

		if (gamma == null || (Object) this != gamma) {
			return;
		}

		@SuppressWarnings("unchecked")
		Codec<Object> codec = (Codec<Object>) (Codec<?>) CLAMPED;
		cir.setReturnValue(codec);
	}
}
