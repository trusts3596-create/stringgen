package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import com.muzidawang.stringgen.config.StringGenConfig;

/**
 * 漏斗/漏斗矿车按批搬运：原版每次只从源容器抽 1 个，StackPlus 单格 1000 堆叠时慢到不可用。
 *
 * 重写整段抽取逻辑而不是只改 removeItem 数量：原版在“目标只能装下一部分”时会把源数量还原，
 * 直接放大数字会造成复制。这里按实际搬运量扣减源格。
 */
@Mixin(HopperBlockEntity.class)
public class HopperBatchMixin {
	@Shadow
	private static boolean canTakeItemFromContainer(Container destination, Container source, ItemStack stack, int slot, Direction direction) {
		throw new AssertionError();
	}

	@Inject(method = "tryTakeInItemFromSlot", at = @At("HEAD"), cancellable = true)
	private static void stringgen$batchTake(Hopper hopper, Container container, int slot, Direction direction,
			CallbackInfoReturnable<Boolean> cir) {
		ItemStack stack = container.getItem(slot);

		if (stack.isEmpty() || !canTakeItemFromContainer((Container) hopper, container, stack, slot, direction)) {
			return;
		}

		int original = stack.getCount();
		int batch = Math.min(StringGenConfig.get().hopperTransferBatch, stack.getMaxStackSize());
		batch = Math.max(1, Math.min(batch, original));

		if (batch <= 1) {
			return;
		}

		ItemStack taken = container.removeItem(slot, batch);
		int takenCount = taken.getCount();
		ItemStack leftover = HopperBlockEntity.addItem((Container) hopper, container, taken, direction);
		int moved = takenCount - leftover.getCount();
		int remaining = original - moved;

		ItemStack current = container.getItem(slot);

		if (current.isEmpty()) {
			if (remaining > 0) {
				ItemStack rest = taken.copy();
				rest.setCount(remaining);
				container.setItem(slot, rest);
			}
		} else {
			current.setCount(remaining);
		}

		container.setChanged();
		cir.setReturnValue(moved > 0);
	}
}
