package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * StackPlus 兼容：烟花火箭实体保存时用原版 ItemStack.CODEC（数量上限 99），
 * 1000 堆叠的烟花会让存档序列化失败。保存前把实体里的物品数量夹到 99。
 * 实体只代表一支火箭，数量本身没有实际作用。
 */
@Mixin(FireworkRocketEntity.class)
public class FireworkRocketSaveMixin {
	@Inject(method = "addAdditionalSaveData", at = @At("HEAD"))
	private void stringgen$clampFireworkCount(ValueOutput output, CallbackInfo ci) {
		FireworkRocketEntity self = (FireworkRocketEntity) (Object) this;
		ItemStack item = self.getItem();

		if (item.getCount() > 99) {
			item.setCount(99);
		}
	}
}
