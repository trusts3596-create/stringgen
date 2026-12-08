package com.muzidawang.stringgen.accessory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * 让其它模组物品自带的属性修饰符在饰品槽里也生效。
 *
 * 取物品 ATTRIBUTE_MODIFIERS 组件 + 附魔的 attributes 效果中 slot group 为 ANY 的部分，
 * 以 transient 修饰符挂到玩家属性上；饰品变化时自动移除旧修饰符。
 *
 * 原版 addOrUpdateTransientModifier 按对象引用判断“未变化”，变了就 setDirty 并广播属性包，
 * 所以这里必须复用同一个 AttributeModifier 对象，且只在饰品栏内容真的变化时才重算。
 */
public final class AccessoryAttributes {
	private record Applied(Holder<Attribute> attribute, AttributeModifier modifier) {
		boolean sameAs(Applied other) {
			return attribute.equals(other.attribute()) && modifier.equals(other.modifier());
		}
	}

	private static final class State {
		private ServerPlayer player;
		private final List<ItemStack> stacks = new ArrayList<>();
		private final List<ItemStack> curios = new ArrayList<>();
		private final Map<Identifier, Applied> applied = new HashMap<>();
	}

	private static final Map<UUID, State> STATES = new HashMap<>();

	private AccessoryAttributes() {
	}

	/** 饰品栏 + Curios 槽位内容与上次相同时直接返回，不做任何重算。 */
	public static boolean unchanged(ServerPlayer player, List<ItemStack> curios) {
		State state = STATES.get(player.getUUID());

		if (state == null || state.player != player) {
			return false;
		}

		AccessoryInventory inventory = AccessoryInventory.get(player);

		if (inventory.getContainerSize() != state.stacks.size() || curios.size() != state.curios.size()) {
			return false;
		}

		for (int i = 0; i < state.stacks.size(); i++) {
			if (inventory.getItem(i) != state.stacks.get(i)) {
				return false;
			}
		}

		for (int i = 0; i < curios.size(); i++) {
			if (curios.get(i) != state.curios.get(i)) {
				return false;
			}
		}

		return true;
	}

	public static void refresh(ServerPlayer player, List<ItemStack> curios) {
		State state = STATES.computeIfAbsent(player.getUUID(), uuid -> new State());

		if (state.player != player) {
			// 跨维度/重生会换新的 ServerPlayer 对象，属性表是新的，必须整体重挂。
			state.player = player;
			state.applied.clear();
		}

		Map<Identifier, Applied> desired = new HashMap<>();
		AccessoryInventory inventory = AccessoryInventory.get(player);
		state.stacks.clear();
		state.curios.clear();
		state.curios.addAll(curios);

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			state.stacks.add(stack);
			collectAll(stack, desired);
		}

		// Curios 槽位里的物品：已带 curios:attribute_modifiers 的交给 Curios 原生应用；
		// 只给没有该组件的第三方物品补挂原版 ATTRIBUTE_MODIFIERS。
		for (ItemStack stack : curios) {
			if (!com.muzidawang.stringgen.compat.CuriosItemComponents.hasAttributeComponent(stack)) {
				collectAll(stack, desired);
			}
		}

		// 旧的修饰符对象若数值相同就继续复用，保持引用稳定，避免原版每 tick 标脏并广播属性包。
		for (Map.Entry<Identifier, Applied> entry : desired.entrySet()) {
			Applied previous = state.applied.get(entry.getKey());

			if (previous != null && previous.sameAs(entry.getValue())) {
				entry.setValue(previous);
			}
		}

		state.applied.entrySet().removeIf(entry -> {
			Applied wanted = desired.get(entry.getKey());

			if (wanted == entry.getValue()) {
				return false;
			}

			AttributeInstance instance = player.getAttribute(entry.getValue().attribute());

			if (instance != null) {
				instance.removeModifier(entry.getKey());
			}

			return true;
		});

		for (Map.Entry<Identifier, Applied> entry : desired.entrySet()) {
			AttributeInstance instance = player.getAttribute(entry.getValue().attribute());

			if (instance == null) {
				continue;
			}

			// 已由原版装备/Curios 永久挂上的同 ID 修饰符不再重复挂，避免数值翻倍。
			boolean permanent = instance.getPermanentModifiers().stream()
					.anyMatch(modifier -> modifier.id().equals(entry.getKey()));

			if (!permanent) {
				instance.addOrUpdateTransientModifier(entry.getValue().modifier());
				state.applied.put(entry.getKey(), entry.getValue());
			}
		}
	}

	private static void collect(ItemStack stack, Map<Identifier, Applied> desired) {
		if (stack.isEmpty()) {
			return;
		}

		ItemAttributeModifiers itemModifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);

		if (itemModifiers != null) {
			for (ItemAttributeModifiers.Entry entry : itemModifiers.modifiers()) {
				if (entry.slot() == EquipmentSlotGroup.ANY) {
					desired.put(entry.modifier().id(), new Applied(entry.attribute(), entry.modifier()));
				}
			}
		}

		EnchantmentHelper.forEachModifier(stack, EquipmentSlotGroup.ANY,
				(attribute, modifier) -> desired.put(modifier.id(), new Applied(attribute, modifier)));
	}

	/** Curios 槽位用：不限槽位组，原版装备的 MAINHAND 等修饰符也生效。 */
	private static void collectAll(ItemStack stack, Map<Identifier, Applied> desired) {
		if (stack.isEmpty()) {
			return;
		}

		ItemAttributeModifiers itemModifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);

		if (itemModifiers != null) {
			for (ItemAttributeModifiers.Entry entry : itemModifiers.modifiers()) {
				desired.put(entry.modifier().id(), new Applied(entry.attribute(), entry.modifier()));
			}
		}

		EnchantmentHelper.forEachModifier(stack, EquipmentSlotGroup.ANY,
				(attribute, modifier) -> desired.put(modifier.id(), new Applied(attribute, modifier)));
	}

	public static void clearFor(ServerPlayer player) {
		State state = STATES.remove(player.getUUID());

		if (state == null) {
			return;
		}

		for (Map.Entry<Identifier, Applied> entry : state.applied.entrySet()) {
			AttributeInstance instance = player.getAttribute(entry.getValue().attribute());

			if (instance != null) {
				instance.removeModifier(entry.getKey());
			}
		}
	}
}
