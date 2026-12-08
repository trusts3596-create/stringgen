package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import com.muzidawang.stringgen.compat.EnchantCompat;

/**
 * 附魔的 canEnchant 只查 supported_items 标签；没进标签的模组装备会被拒绝。
 * 这里对“缺 ENCHANTABLE 组件的模组工具/护甲”放行（原版物品不受影响）。
 */
@Mixin(Enchantment.class)
public class EnchantmentCompatMixin {
	@Inject(method = "canEnchant", at = @At("RETURN"), cancellable = true)
	private void stringgen$allowModdedGear(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValue() && EnchantCompat.needsGenericEnchant(stack)) {
			cir.setReturnValue(true);
		}
	}
}
