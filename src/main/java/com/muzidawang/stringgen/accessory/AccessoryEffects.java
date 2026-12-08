package com.muzidawang.stringgen.accessory;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.compat.CuriosAccessories;
import com.muzidawang.stringgen.net.AccessoryNetworking;

/**
 * 每 tick 对齐一次饰品状态：
 * - 动态移除失去资格的物品；
 * - 速度护符：佩戴时 +10% 移动速度（transient 修饰符，摘下即移除）；
 * - 其余护符：佩戴时持续刷新对应状态效果（每 40 tick 刷新，持续时间远大于刷新间隔）；
 * - 槽位有变化时下发同步包。
 */
public final class AccessoryEffects {
	private static final Identifier SPEED_MODIFIER_ID = StringGeneratorMod.id("test_speed_charm");
	private static final AttributeModifier SPEED_MODIFIER = new AttributeModifier(
			SPEED_MODIFIER_ID,
			0.10,
			AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
	);
	private static final int REFRESH_INTERVAL = 40;

	private record CharmEffect(Holder<MobEffect> effect, int amplifier, int duration) {
	}

	private static final Map<Item, CharmEffect> CHARM_EFFECTS = Map.of(
			TestAccessories.REGEN_CHARM, new CharmEffect(MobEffects.REGENERATION, 0, 80),
			TestAccessories.NIGHT_VISION_CHARM, new CharmEffect(MobEffects.NIGHT_VISION, 0, 400),
			TestAccessories.RESISTANCE_CHARM, new CharmEffect(MobEffects.RESISTANCE, 1, 100),
			TestAccessories.WATER_BREATHING_CHARM, new CharmEffect(MobEffects.WATER_BREATHING, 0, 400),
			TestAccessories.FIRE_RESISTANCE_CHARM, new CharmEffect(MobEffects.FIRE_RESISTANCE, 0, 400),
			TestAccessories.JUMP_BOOST_CHARM, new CharmEffect(MobEffects.JUMP_BOOST, 1, 100),
			TestAccessories.HASTE_CHARM, new CharmEffect(MobEffects.HASTE, 1, 100)
	);

	private AccessoryEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(AccessoryEffects::onEndServerTick);
	}

	private static void onEndServerTick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			refresh(player);
		}
	}

	public static void refresh(ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}

		AccessoryInventory inventory = AccessoryInventory.get(player);
		List<ItemStack> curios = CuriosAccessories.equipped(player);
		// 只有饰品栏/Curios 内容变化时才做标签校验和属性重算（每 tick 全量重算是无用功）。
		boolean unchanged = AccessoryAttributes.unchanged(player, curios);

		if (!unchanged) {
			AccessoryStorage.validate(player);
			AccessoryAttributes.refresh(player, curios);
		}

		boolean speed = false;
		Set<Item> equipped = null;

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			Item item = inventory.getItem(i).getItem();

			if (item == net.minecraft.world.item.Items.AIR) {
				continue;
			}

			if (item == TestAccessories.SPEED_CHARM) {
				speed = true;
			} else if (CHARM_EFFECTS.containsKey(item)) {
				if (equipped == null) {
					equipped = new HashSet<>(4);
				}
				equipped.add(item);
			}
		}

		// Curios 端口存在时，Curios 槽位里的本模组护符同样生效。
		for (ItemStack stack : curios) {
			Item item = stack.getItem();

			if (item == TestAccessories.SPEED_CHARM) {
				// 带 Curios 原生属性组件的速度护符由 Curios 应用，避免 +10% 叠成 +20%。
				if (!com.muzidawang.stringgen.compat.CuriosItemComponents.hasAttributeComponent(stack)) {
					speed = true;
				}
			} else if (CHARM_EFFECTS.containsKey(item)) {
				if (equipped == null) {
					equipped = new HashSet<>(4);
				}
				equipped.add(item);
			}
		}

		applySpeed(player, speed);

		if (equipped != null && player.tickCount % REFRESH_INTERVAL == 0) {
			for (Item item : equipped) {
				CharmEffect spec = CHARM_EFFECTS.get(item);
				player.addEffect(new MobEffectInstance(spec.effect(), spec.duration(), spec.amplifier(), false, false, true));
			}
		}

		if (inventory.consumeDirty()) {
			AccessoryNetworking.sync(player);
		}
	}

	private static void applySpeed(ServerPlayer player, boolean speed) {
		Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute = Attributes.MOVEMENT_SPEED;
		AttributeInstance instance = player.getAttribute(attribute);

		if (instance == null) {
			return;
		}

		if (speed) {
			instance.addOrUpdateTransientModifier(SPEED_MODIFIER);
		} else if (instance.hasModifier(SPEED_MODIFIER_ID)) {
			instance.removeModifier(SPEED_MODIFIER_ID);
		}
	}
}
