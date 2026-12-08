package com.muzidawang.stringgen.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.muzidawang.stringgen.StringGeneratorTags;
import com.muzidawang.stringgen.util.PendingExperience;

@Mixin(Block.class)
public class BlockDropSmeltMixin {
	@Inject(
			method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;",
			at = @At("RETURN"),
			cancellable = true
	)
	private static void stringgen$autoSmeltDrops(
			BlockState state,
			ServerLevel level,
			BlockPos pos,
			@Nullable BlockEntity blockEntity,
			@Nullable Entity source,
			@Nullable ItemInstance tool,
			CallbackInfoReturnable<List<ItemStack>> cir
	) {
		if (!(tool instanceof ItemStack stack) || stack.isEmpty()) {
			return;
		}

		if (autoSmeltLevel(stack) <= 0) {
			return;
		}

		List<ItemStack> drops = cir.getReturnValue();
		List<ItemStack> smelted = new ArrayList<>(drops.size());
		boolean changed = false;
		float experience = 0.0F;

		for (ItemStack drop : drops) {
			Smelted result = smeltResult(level, drop);

			if (result == null) {
				smelted.add(drop);
			} else {
				smelted.add(result.stack());
				experience += result.experience();
				changed = true;
			}
		}

		if (!changed) {
			return;
		}

		cir.setReturnValue(smelted);
		awardExperience(level, pos, source, experience);
	}

	private static int autoSmeltLevel(ItemStack stack) {
		ItemEnchantments enchantments = stack.getEnchantments();
		int result = 0;

		for (Holder<Enchantment> enchantment : enchantments.keySet()) {
			if (enchantment.is(StringGeneratorTags.SMELTS_BLOCK_LOOT)) {
				result = Math.max(result, enchantments.getLevel(enchantment));
			}
		}

		return result;
	}

	// 时运在掉落生成阶段已经翻倍，这里逐个物品冶炼，所以“时运 + 自动冶炼”可以叠加生效。
	private static @Nullable Smelted smeltResult(ServerLevel level, ItemStack drop) {
		if (drop.isEmpty()) {
			return null;
		}

		SingleRecipeInput input = new SingleRecipeInput(drop);
		Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess()
				.getRecipeFor(RecipeType.SMELTING, input, level);

		if (recipe.isEmpty()) {
			return null;
		}

		SmeltingRecipe smelting = recipe.get().value();
		ItemStack result = smelting.assemble(input);

		if (result.isEmpty()) {
			return null;
		}

		// 防自我转化/递归：熔炼产物和输入是同一种物品时不再转换
		// （部分模组配方会给出同物品，例如可再冶炼的粗矿变体）。
		if (result.getItem() == drop.getItem()) {
			return null;
		}

		// 原版熔炉每个物品给 recipe.experience() 点经验，这里按数量累计。
		float experience = smelting.experience() * drop.getCount();
		result.setCount(result.getCount() * drop.getCount());
		return new Smelted(result, experience);
	}

	private static void awardExperience(ServerLevel level, BlockPos pos, @Nullable Entity source, float amount) {
		int whole = PendingExperience.takeWhole(source, amount);

		if (whole > 0) {
			// 经验以经验球形式掉落在被破坏方块的位置，而不是静默加到经验条。
			ExperienceOrb.award(level, Vec3.atCenterOf(pos), whole);
		}
	}

	private record Smelted(ItemStack stack, float experience) {
	}
}
