package com.muzidawang.stringgen.inventory;

import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 只补默认实现的 {@link WorldlyContainer}：子类只需给出物品列表。
 * 空列表实现遵循“机器只允许抽取、不允许塞入”的约定，由具体方块实体覆盖面向判断。
 */
public interface ImplementedInventory extends WorldlyContainer {
	NonNullList<ItemStack> getItems();

	static ImplementedInventory of(NonNullList<ItemStack> items) {
		return () -> items;
	}

	static ImplementedInventory ofSize(int size) {
		return of(NonNullList.withSize(size, ItemStack.EMPTY));
	}

	@Override
	default int[] getSlotsForFace(Direction side) {
		int[] slots = new int[getItems().size()];

		for (int i = 0; i < slots.length; i++) {
			slots[i] = i;
		}

		return slots;
	}

	@Override
	default boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	default boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	default int getContainerSize() {
		return getItems().size();
	}

	@Override
	default boolean isEmpty() {
		for (ItemStack stack : getItems()) {
			if (!stack.isEmpty()) {
				return false;
			}
		}

		return true;
	}

	@Override
	default ItemStack getItem(int slot) {
		return getItems().get(slot);
	}

	@Override
	default ItemStack removeItem(int slot, int count) {
		ItemStack removed = ContainerHelper.removeItem(getItems(), slot, count);

		if (!removed.isEmpty()) {
			setChanged();
		}

		return removed;
	}

	@Override
	default ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(getItems(), slot);
	}

	@Override
	default void setItem(int slot, ItemStack stack) {
		getItems().set(slot, stack);

		if (stack.getCount() > getMaxStackSize(stack)) {
			stack.setCount(getMaxStackSize(stack));
		}

		setChanged();
	}

	@Override
	default void clearContent() {
		getItems().clear();
	}

	@Override
	default void setChanged() {
	}

	@Override
	default boolean stillValid(Player player) {
		return true;
	}
}
