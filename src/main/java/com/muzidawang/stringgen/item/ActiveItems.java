package com.muzidawang.stringgen.item;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.state.BlockState;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 主动功能道具：右键使用的护符（治疗/净化/归途）+ 左键连锁挖掘的共振护符。
 * 全部为单件物品，带冷却，不消耗耐久。
 */
public final class ActiveItems {
	public static final Item HEALING_CHARM = register("healing_charm", HealingCharm::new);
	public static final Item PURGE_CHARM = register("purge_charm", PurgeCharm::new);
	public static final Item RECALL_CHARM = register("recall_charm", RecallCharm::new);
	public static final Item RESONANCE_CHARM = register("resonance_charm", PlainCharm::new);
	public static final Item EMBER_CHARM = register("ember_charm", EmberCharm::new);
	public static final Item FROST_CHARM = register("frost_charm", FrostCharm::new);
	public static final Item MIGHT_GAUNTLET = registerPlain("might_gauntlet", properties -> new Item(
			com.muzidawang.stringgen.compat.CuriosItemComponents.withAttribute(properties
			.attributes(ItemAttributeModifiers.builder()
					.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(
							StringGeneratorMod.id("might_gauntlet"), 3.0, AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.ANY)
					.build()),
					Attributes.ATTACK_DAMAGE, 3.0, AttributeModifier.Operation.ADD_VALUE)));
	public static final Item BULWARK_GAUNTLET = registerPlain("bulwark_gauntlet", properties -> new Item(
			com.muzidawang.stringgen.compat.CuriosItemComponents.withAttribute(properties
			.attributes(ItemAttributeModifiers.builder()
					.add(Attributes.ARMOR, new AttributeModifier(
							StringGeneratorMod.id("bulwark_gauntlet"), 4.0, AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.ANY)
					.build()),
					Attributes.ARMOR, 4.0, AttributeModifier.Operation.ADD_VALUE)));

	private static final int MAX_CHAIN_BLOCKS = 9;

	private ActiveItems() {
	}

	private static Item registerPlain(String name, java.util.function.Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StringGeneratorMod.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key).stacksTo(1)));
	}

	public static void register() {
		AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}

			ItemStack held = serverPlayer.getItemInHand(hand);

			if (held.getItem() != RESONANCE_CHARM || level.isClientSide()) {
				return InteractionResult.PASS;
			}

			if (serverPlayer.getCooldowns().isOnCooldown(held)) {
				return InteractionResult.FAIL;
			}

			return chainMine(serverPlayer, level, pos);
		});
	}

	@SuppressWarnings("unchecked")
	private static <T extends Item> T register(String name, java.util.function.Function<Item.Properties, T> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StringGeneratorMod.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key).stacksTo(1)));
	}

	/** 左键：一次破坏最多 9 个同种相邻方块，带 60 tick 冷却。 */
	private static InteractionResult chainMine(ServerPlayer player, Level level, BlockPos origin) {
		BlockState originState = level.getBlockState(origin);

		if (originState.isAir() || originState.getDestroySpeed(level, origin) < 0) {
			return InteractionResult.PASS;
		}

		if (!player.isCreative() && !player.hasCorrectToolForDrops(originState)) {
			return InteractionResult.PASS;
		}

		List<BlockPos> found = new ArrayList<>(MAX_CHAIN_BLOCKS);
		Set<BlockPos> seen = new HashSet<>();
		Set<BlockPos> queue = new HashSet<>();
		queue.add(origin);
		seen.add(origin);

		while (!queue.isEmpty() && found.size() < MAX_CHAIN_BLOCKS) {
			BlockPos current = queue.iterator().next();
			queue.remove(current);
			found.add(current);

			for (Direction direction : Direction.values()) {
				BlockPos next = current.relative(direction);

				if (seen.contains(next) || found.contains(next)) {
					continue;
				}

				BlockState state = level.getBlockState(next);

				if (state.getBlock() != originState.getBlock()) {
					continue;
				}

				seen.add(next);
				queue.add(next);
			}
		}

		ServerLevel serverLevel = (ServerLevel) level;

		for (BlockPos target : found) {
			serverLevel.destroyBlock(target, true, player, 512);
		}

		player.getCooldowns().addCooldown(player.getMainHandItem(), 60);
		return InteractionResult.SUCCESS;
	}

	private abstract static class Charm extends Item {
		private Charm(Item.Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.SUCCESS;
			}

			ItemStack stack = player.getItemInHand(hand);

			if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
				return InteractionResult.FAIL;
			}

			int cooldown = activate(serverPlayer, stack);

			if (cooldown < 0) {
				return InteractionResult.FAIL;
			}

			serverPlayer.getCooldowns().addCooldown(stack, cooldown);
			serverPlayer.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			return InteractionResult.SUCCESS;
		}

		/** 返回冷却 tick；返回负数表示当前条件不满足。 */
		protected abstract int activate(ServerPlayer player, ItemStack stack); 

		protected static void sound(ServerPlayer player) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS, 0.9F, 1.3F);
		}
	}

	private static final class HealingCharm extends Charm {
		private HealingCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			if (player.getHealth() >= player.getMaxHealth()) {
				return -1;
			}

			player.heal(8.0F);
			player.sendSystemMessage(Component.translatable("message.stringgen.healing_charm"), true);
			sound(player);
			return 30 * 20;
		}
	}

	private static final class PurgeCharm extends Charm {
		private PurgeCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			boolean removed = false;

			for (MobEffectInstance instance : List.copyOf(player.getActiveEffects())) {
				Holder<MobEffect> effect = instance.getEffect();

				if (effect.value().getCategory() == MobEffectCategory.HARMFUL) {
					player.removeEffect(effect);
					removed = true;
				}
			}

			if (!removed) {
				return -1;
			}

			player.sendSystemMessage(Component.translatable("message.stringgen.purge_charm"), true);
			sound(player);
			return 30 * 20;
		}
	}

	private static final class EmberCharm extends Charm {
		private EmberCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			var level = player.level();
			var ball = new net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball(
					level, player, player.getLookAngle().scale(1.4));
			ball.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
			level.addFreshEntity(ball);
			level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 1.2F);
			return 40;
		}
	}

	private static final class FrostCharm extends Charm {
		private FrostCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			var level = player.level();
			var ball = new net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball(
					level, player, new ItemStack(net.minecraft.world.item.Items.SNOWBALL));
			ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
			level.addFreshEntity(ball);
			level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 1.0F);
			return 20;
		}
	}

	private static final class RecallCharm extends Charm {
		private RecallCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			ServerLevel level = player.level();
			BlockPos spawn = level.getRespawnData().pos();

			player.teleportTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
			player.fallDistance = 0.0F;
			player.sendSystemMessage(Component.translatable("message.stringgen.recall_charm"), true);
			sound(player);
			return 60 * 20;
		}
	}

	/** 共振护符只响应左键，右键无行为。 */
	private static final class PlainCharm extends Charm {
		private PlainCharm(Item.Properties properties) {
			super(properties);
		}

		@Override
		protected int activate(ServerPlayer player, ItemStack stack) {
			return -1;
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			return InteractionResult.PASS;
		}
	}
}
