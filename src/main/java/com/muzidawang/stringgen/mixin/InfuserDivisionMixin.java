package com.muzidawang.stringgen.mixin;

import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Enchanting Infuser 兼容：当一件物品只匹配到 1 个附魔时（例如指南针 + 仅磁铁），
 * 它计算 maxPower-minPower 会得到 0 并抛 ArithmeticException。
 * 这里把分母 0 的情况兜底为 1，避免移动物品进注入机时中断整包处理。
 */
@Mixin(targets = "fuzs.enchantinginfuser.common.util.EnchantmentPowerHelper")
public class InfuserDivisionMixin {
	@Redirect(
			method = "getRelativePowerForLevel",
			at = @At(value = "INVOKE", target = "Lorg/apache/commons/lang3/math/Fraction;getFraction(II)Lorg/apache/commons/lang3/math/Fraction;")
	)
	private static Fraction stringgen$safeFraction(int numerator, int denominator) {
		return denominator == 0 ? Fraction.ONE : Fraction.getFraction(numerator, denominator);
	}
}
