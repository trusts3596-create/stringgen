package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * 末影合金「虚空漂浮」的扩展兼容：该附魔原本只保护掉进虚空的物品，
 * 这里让带附魔的物品同样不被火焰/岩浆/仙人掌销毁。
 *
 * 26.3 的物品销毁统一走 ItemEntity.hurtServer（火焰、岩浆、仙人掌都是伤害源），
 * 因此在 HEAD 取消即可；没有安装末影合金时不会有任何物品带这个附魔，逻辑自然空转。
 */
@Mixin(ItemEntity.class)
public class ItemEntityVoidFloatingMixin {
	private static final ResourceKey<Enchantment> VOID_FLOATING = ResourceKey.create(
			Registries.ENCHANTMENT,
			Identifier.fromNamespaceAndPath("enderitemod", "void_floating")
	);

	@Inject(
			method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
			at = @At("HEAD"),
			cancellable = true
	)
	private void stringgen$protectVoidFloating(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (!source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypes.LAVA) && !source.is(DamageTypes.CACTUS)) {
			return;
		}

		ItemEntity entity = (ItemEntity) (Object) this;
		ItemStack stack = entity.getItem();

		if (hasVoidFloating(stack)) {
			// 清掉燃烧状态，避免每 tick 重复触发销毁流程。
			entity.clearFire();
			cir.setReturnValue(false);
		}
	}

	private static boolean hasVoidFloating(ItemStack stack) {
		ItemEnchantments enchantments = stack.getEnchantments();

		for (Holder<Enchantment> enchantment : enchantments.keySet()) {
			if (enchantment.is(VOID_FLOATING)) {
				return enchantments.getLevel(enchantment) > 0;
			}
		}

		return false;
	}
}
