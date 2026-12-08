package com.muzidawang.stringgen.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import com.muzidawang.stringgen.client.AccessoryLightHelper;

/**
 * 软兼容 LambDynamicLights：它只统计装备槽（以及 Trinkets 兼容层），
 * 这里把 2 格饰品栏的亮度并入玩家/生物的“物品亮度”结果。
 * 未安装 LDL 时整份配置不会加载（required=false + client 环境）。
 */
@Mixin(targets = "dev.lambdaurora.lambdynlights.LambDynLights")
public class LambDynamicLightsAccessoryMixin {
	@Inject(method = "getLivingEntityLuminanceFromItems", at = @At("RETURN"), cancellable = true)
	private static void stringgen$accessoryLuminance(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
		// 饰品同步只发给本人，其它玩家的饰品数据客户端拿不到，不能套用本地缓存。
		if (!(entity instanceof Player) || entity != Minecraft.getInstance().player) {
			return;
		}

		int accessory = Math.max(
				AccessoryLightHelper.luminance(),
				AccessoryLightHelper.curiosLuminance(Minecraft.getInstance().player)
		);

		if (accessory > cir.getReturnValue()) {
			cir.setReturnValue(accessory);
		}
	}
}
