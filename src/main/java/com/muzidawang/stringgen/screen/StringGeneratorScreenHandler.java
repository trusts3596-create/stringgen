package com.muzidawang.stringgen.screen;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.StringGeneratorMod;

public class StringGeneratorScreenHandler extends AbstractContainerMenu {
	public static final int SLOT_COUNT = 10;
	private static final int COLUMNS = 5;
	private static final int ROWS = 2;
	private static final int SLOTS_START_X = 43;
	private static final int SLOTS_START_Y = 20;
	private static final int PLAYER_INVENTORY_START = SLOT_COUNT;
	private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 36;

	private final Container container;

	// 客户端构造器：服务端只会同步槽位内容，这里用空容器占位。
	public StringGeneratorScreenHandler(int containerId, Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(SLOT_COUNT));
	}

	// 服务端构造器：直接使用方块实体的真实容器。
	public StringGeneratorScreenHandler(int containerId, Inventory playerInventory, Container container) {
		super(StringGeneratorMod.STRING_GENERATOR_MENU, containerId);
		checkContainerSize(container, SLOT_COUNT);
		this.container = container;

		for (int row = 0; row < ROWS; row++) {
			for (int column = 0; column < COLUMNS; column++) {
				int slot = column + row * COLUMNS;
				addSlot(new ReadOnlySlot(
						container,
						slot,
						SLOTS_START_X + column * SLOT_SIZE,
						SLOTS_START_Y + row * SLOT_SIZE
				));
			}
		}

		addStandardInventorySlots(playerInventory, 8, 84);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);

		if (slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		// 机器槽位只能取出，不能通过 Shift 点击塞入。
		if (slotIndex >= SLOT_COUNT) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack clicked = stack.copy();

		if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true)) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return clicked;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	private static class ReadOnlySlot extends Slot {
		ReadOnlySlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}
	}
}
