package com.muzidawang.stringgen.feeding;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import com.muzidawang.stringgen.StringGeneratorTags;
import com.muzidawang.stringgen.config.StringGenConfig;

/**
 * “自动喂食”附魔的服务端逻辑：
 * 玩家只要不是满饱食度，每个服务器 tick 就立即吃掉一份背包里的安全食物，直到饱食度回满；
 * 每吃一次消耗头盔 1 点耐久。没有冷却。
 */
public final class AutoFeedingHandler {
	private static final int FULL_FOOD_LEVEL = 20;

	// 吃了不长饱食度的食物（模组异常/营养为 0），运行时记住并跳过，避免无限进食。
	private static final java.util.Set<String> INEFFECTIVE_FOODS = new java.util.HashSet<>();

	private AutoFeedingHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(AutoFeedingHandler::onEndServerTick);
	}

	private static void onEndServerTick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			tickPlayer(player);
		}
	}

	private static void tickPlayer(ServerPlayer player) {
		if (!StringGenConfig.get().autoFeedingEnabled) {
			return;
		}

		if (player.isSpectator() || player.isCreative() || !player.isAlive()) {
			return;
		}

		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);

		if (helmet.isEmpty() || autoFeedingLevel(helmet) <= 0) {
			return;
		}

		FoodData foodData = player.getFoodData();

		// 只要没吃饱就喂，不再有阈值和冷却。
		if (foodData.getFoodLevel() >= FULL_FOOD_LEVEL) {
			return;
		}

		Inventory inventory = player.getInventory();
		int slot = findFoodSlot(inventory);

		if (slot < 0) {
			return;
		}

		consumeFood(player, helmet, inventory, slot);
	}

	private static int findFoodSlot(Inventory inventory) {
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (isSuitableFood(inventory.getItem(slot))) {
				return slot;
			}
		}

		return -1;
	}

	private static boolean isSuitableFood(ItemStack stack) {
		if (stack.isEmpty() || !stack.has(DataComponents.FOOD)) {
			return false;
		}

		// 会返还容器（碗/瓶子等）的食物不走自动喂食：
		// 放回背包会触发 StackPlus 等模组的堆叠上限计算，严重时卡死服务端线程。
		if (stack.has(DataComponents.USE_REMAINDER)) {
			return false;
		}

		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());

		if (id != null && INEFFECTIVE_FOODS.contains(id.toString())) {
			return false;
		}

		// 黑名单标签：默认排除腐肉、蜘蛛眼、河豚、紫颂果等，模组食物可自行加入。
		if (stack.typeHolder().is(StringGeneratorTags.AUTO_FEEDING_BLACKLIST)) {
			return false;
		}

		// 指令里额外配置的黑名单。
		if (id != null && StringGenConfig.get().autoFeedingBlacklist.contains(id.toString())) {
			return false;
		}

		return !StringGenConfig.get().skipHarmfulEffects || !hasHarmfulEffect(stack);
	}

	/** 26.x 的食物效果挂在 Consumable 组件上，这里只拦“有害”效果，增益食物照常可吃。 */
	private static boolean hasHarmfulEffect(ItemStack stack) {
		Consumable consumable = stack.get(DataComponents.CONSUMABLE);

		if (consumable == null) {
			return false;
		}

		for (ConsumeEffect effect : consumable.onConsumeEffects()) {
			if (effect instanceof ApplyStatusEffectsConsumeEffect applied) {
				for (MobEffectInstance instance : applied.effects()) {
					if (instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
						return true;
					}
				}
			}
		}

		return false;
	}

	private static void consumeFood(ServerPlayer player, ItemStack helmet, Inventory inventory, int slot) {
		ItemStack stack = inventory.getItem(slot);
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		FoodData foodData = player.getFoodData();
		int foodBefore = foodData.getFoodLevel();

		// finishUsingItem 只应用饱食度/效果并返回容器物品（如碗），不会自行扣数量。
		ItemStack remainder = stack.finishUsingItem(player.level(), player);
		stack.shrink(1);

		if (!remainder.isEmpty() && remainder != stack) {
			// 不走 placeItemBackInInventory：它会触发模组（如 StackPlus）的堆叠上限计算，
			// 在背包较大时能直接把服务端线程拖死。返还物直接掉在脚下最安全。
			player.drop(remainder, false, Prediction.SERVER_ONLY);
		}

		int durabilityCost = StringGenConfig.get().feedingDurabilityCost;

		if (durabilityCost > 0 && helmet.isDamageableItem()) {
			helmet.hurtAndBreak(durabilityCost, player, EquipmentSlot.HEAD);
		}

		// 吃了不长饱食度的食物，记住它，避免每 tick 反复吃。
		if (id != null && foodData.getFoodLevel() <= foodBefore) {
			INEFFECTIVE_FOODS.add(id.toString());
		}
	}

	private static int autoFeedingLevel(ItemStack stack) {
		ItemEnchantments enchantments = stack.getEnchantments();
		int level = 0;

		for (Holder<Enchantment> enchantment : enchantments.keySet()) {
			if (enchantment.is(StringGeneratorTags.AUTO_FEEDING)) {
				level = Math.max(level, enchantments.getLevel(enchantment));
			}
		}

		return level;
	}
}
