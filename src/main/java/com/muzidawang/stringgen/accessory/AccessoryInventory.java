package com.muzidawang.stringgen.accessory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家的饰品容器，槽位数量由 config/stringgen.json 的 accessorySlots 决定（1-8）。
 *
 * 以玩家 UUID 为键，所以重生、跨维度天然共享同一份数据；
 * 持久化由 PlayerAccessoryMixin 写入玩家 NBT。
 */
public final class AccessoryInventory implements Container {
	public static final int MIN_SLOTS = 1;
	public static final int MAX_SLOTS = 8;

	private static final Map<UUID, AccessoryInventory> INSTANCES = new ConcurrentHashMap<>();
	private static int slotCount = 2;

	private NonNullList<ItemStack> items;
	private final List<ItemStack> overflow = new ArrayList<>();
	private boolean dirty = true;

	private AccessoryInventory() {
		this.items = NonNullList.withSize(slotCount, ItemStack.EMPTY);
	}

	public static AccessoryInventory get(Player player) {
		return INSTANCES.computeIfAbsent(player.getUUID(), uuid -> new AccessoryInventory());
	}

	public static int slotCount() {
		return slotCount;
	}

	/** 服务端改槽位数量：重建所有在线玩家容器的存储并保留物品。 */
	public static void setSlotCount(int count) {
		int clamped = Math.max(MIN_SLOTS, Math.min(MAX_SLOTS, count));

		if (clamped == slotCount) {
			return;
		}

		slotCount = clamped;

		for (AccessoryInventory inventory : INSTANCES.values()) {
			inventory.resize(clamped);
		}
	}

	/** 客户端收到同步包后只更新静态数量，用于构造菜单；不触碰服务端数据。 */
	public static void applySlotCountFromServer(int count) {
		if (count >= MIN_SLOTS && count <= MAX_SLOTS) {
			slotCount = count;
		}
	}

	/** 供 NBT 读写使用。 */
	public NonNullList<ItemStack> items() {
		return items;
	}

	public boolean consumeDirty() {
		if (!dirty) {
			return false;
		}

		dirty = false;
		return true;
	}

	public void markDirty() {
		dirty = true;
	}

	/** 从存档数据装载；超过当前槽位上限的物品暂存，登录时退回背包。 */
	public void loadFrom(NonNullList<ItemStack> saved) {
		for (int i = 0; i < items.size(); i++) {
			items.set(i, i < saved.size() ? saved.get(i) : ItemStack.EMPTY);
		}

		for (int i = items.size(); i < saved.size(); i++) {
			if (!saved.get(i).isEmpty()) {
				overflow.add(saved.get(i));
			}
		}

		markDirty();
	}

	/** 存档快照：当前槽位 + 暂存溢出物（最多 MAX_SLOTS 个），避免缩容后未登录时丢件。 */
	public NonNullList<ItemStack> snapshotForSave() {
		NonNullList<ItemStack> snapshot = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);

		for (int i = 0; i < items.size() && i < MAX_SLOTS; i++) {
			snapshot.set(i, items.get(i));
		}

		for (int i = 0; i < overflow.size() && items.size() + i < MAX_SLOTS; i++) {
			snapshot.set(items.size() + i, overflow.get(i));
		}

		return snapshot;
	}

	public List<ItemStack> drainOverflow() {
		if (overflow.isEmpty()) {
			return List.of();
		}

		List<ItemStack> drained = List.copyOf(overflow);
		overflow.clear();
		return drained;
	}

	private void resize(int count) {
		if (items.size() == count) {
			return;
		}

		NonNullList<ItemStack> next = NonNullList.withSize(count, ItemStack.EMPTY);

		for (int i = 0; i < Math.min(count, items.size()); i++) {
			next.set(i, items.get(i));
		}

		for (int i = count; i < items.size(); i++) {
			if (!items.get(i).isEmpty()) {
				overflow.add(items.get(i));
			}
		}

		items = next;
		markDirty();
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public boolean isEmpty() {
		for (int i = 0; i < items.size(); i++) {
			if (!items.get(i).isEmpty()) {
				return false;
			}
		}

		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack stack = items.get(slot);

		if (stack.isEmpty() || amount <= 0) {
			return ItemStack.EMPTY;
		}

		ItemStack split = stack.split(amount);
		setChanged();
		return split;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack stack = items.get(slot);
		items.set(slot, ItemStack.EMPTY);
		return stack;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		setChanged();
	}

	@Override
	public void setChanged() {
		dirty = true;
	}

	@Override
	public void clearContent() {
		for (int i = 0; i < items.size(); i++) {
			items.set(i, ItemStack.EMPTY);
		}

		setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return AccessoryRules.canPlace(stack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}
}
