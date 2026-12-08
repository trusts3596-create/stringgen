package com.muzidawang.stringgen.accessory;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;

import com.muzidawang.stringgen.util.PendingExperience;
import com.muzidawang.stringgen.net.AccessoryNetworking;

/**
 * 饰品相关的服务端事件：登录同步、死亡掉落、重生兜底、动态移除保护。
 */
public final class AccessoryStorage {
	private AccessoryStorage() {
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(AccessoryStorage::onJoin);
		ServerPlayerEvents.LEAVE.register(player -> {
			AccessoryAttributes.clearFor(player);
			PendingExperience.clear(player.getUUID());
		});
		ServerPlayerEvents.COPY_FROM.register(AccessoryStorage::copyFrom);
		ServerLivingEntityEvents.AFTER_DEATH.register(AccessoryStorage::afterDeath);
	}

	private static void onJoin(ServerPlayer player) {
		// 配置缩减槽位后，超出上限的旧物品在这里退回背包或掉在脚下。
		for (ItemStack overflow : AccessoryInventory.get(player).drainOverflow()) {
			giveOrDrop(player, overflow);
		}

		validate(player);
		AccessoryEffects.refresh(player);
		AccessoryNetworking.sync(player);
	}

	private static void copyFrom(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
		AccessoryInventory source = AccessoryInventory.get(oldPlayer);
		AccessoryInventory target = AccessoryInventory.get(newPlayer);

		if (source == target) {
			return;
		}

		for (int i = 0; i < target.getContainerSize(); i++) {
			target.items().set(i, i < source.getContainerSize() ? source.getItem(i).copy() : ItemStack.EMPTY);
		}

		target.markDirty();
	}

	private static void afterDeath(LivingEntity entity, DamageSource source) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		// keepInventory 开启时原版本来就保留物品，饰品也保留。
		if (player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}

		AccessoryInventory inventory = AccessoryInventory.get(player);

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);

			if (!stack.isEmpty()) {
				inventory.setItem(i, ItemStack.EMPTY);
				player.drop(stack, false, Prediction.SERVER_ONLY);
			}
		}
	}

	/** 槽内物品失去资格（如磁铁附魔被磨掉）时，退回背包，失败则掉在脚下。 */
	public static void validate(ServerPlayer player) {
		AccessoryInventory inventory = AccessoryInventory.get(player);

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);

			if (stack.isEmpty() || AccessoryRules.canPlace(stack)) {
				continue;
			}

			inventory.setItem(i, ItemStack.EMPTY);
			giveOrDrop(player, stack);
		}
	}

	/**
	 * 只写入确定空的背包槽；绝不调用 placeItemBackInInventory。
	 * StackPlus 1000 堆叠环境下，后者会触发 getMaxStackSize 计算把服务端线程卡死。
	 */
	public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
		Inventory inventory = player.getInventory();

		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, stack);
				return;
			}
		}

		player.drop(stack, false, Prediction.SERVER_ONLY);
	}
}
