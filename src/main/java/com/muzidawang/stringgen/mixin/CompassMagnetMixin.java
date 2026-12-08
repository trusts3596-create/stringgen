package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;

/**
 * 让原版指南针成为可附魔物品（附魔值 10），从而支持原版/模组的附魔台与铁砧
 * 给它附上「磁铁」。
 *
 * has/get 是 DataComponentHolder 的默认方法，ItemStack 没有覆写，所以注入接口默认实现。
 * 效果本身在 AccessoryRules.magnetLevel 里限定为指南针。
 */
@Mixin(DataComponentHolder.class)
public interface CompassMagnetMixin {
	@Inject(method = "has(Lnet/minecraft/core/component/DataComponentType;)Z", at = @At("HEAD"), cancellable = true)
	private void stringgen$compassHasEnchantable(DataComponentType<?> type, CallbackInfoReturnable<Boolean> cir) {
		if (type == DataComponents.ENCHANTABLE && ((Object) this) instanceof ItemStack stack
				&& (stack.getItem() == Items.COMPASS || com.muzidawang.stringgen.compat.EnchantCompat.needsGenericEnchant(stack))) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true)
	private void stringgen$compassEnchantableValue(DataComponentType<?> type, CallbackInfoReturnable<Object> cir) {
		if (type == DataComponents.ENCHANTABLE && ((Object) this) instanceof ItemStack stack) {
			if (stack.getItem() == Items.COMPASS) {
				cir.setReturnValue(new Enchantable(10));
			} else if (com.muzidawang.stringgen.compat.EnchantCompat.needsGenericEnchant(stack)) {
				cir.setReturnValue(new Enchantable(com.muzidawang.stringgen.compat.EnchantCompat.DEFAULT_VALUE));
			}
		}
	}

}
