package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.accessory.AccessoryRules;

/**
 * “安全”附魔：鞘翅摔落 / 撞墙伤害按 12%/级 降低（最高 3 级，和摔落保护同档）。
 */
@Mixin(LivingEntity.class)
public class LivingEntitySafetyMixin {
	@ModifyVariable(
			method = "actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V",
			at = @At("HEAD"),
			argsOnly = true
	)
	private float stringgen$reduceSafetyDamage(float amount, ServerLevel level, DamageSource source, float originalAmount) {
		if (amount <= 0.0F) {
			return amount;
		}

		if (!((Object) this instanceof ServerPlayer player)) {
			return amount;
		}

		if (!source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypes.FLY_INTO_WALL)) {
			return amount;
		}

		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		int safety = AccessoryRules.safetyLevel(chest);

		if (safety <= 0) {
			return amount;
		}

		return amount * (1.0F - 0.12F * safety);
	}
}
