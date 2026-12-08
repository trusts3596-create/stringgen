package com.muzidawang.stringgen.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.accessory.AccessoryInventory;
import com.muzidawang.stringgen.accessory.AccessoryRules;

public class AccessoryScreenHandler extends AbstractContainerMenu {
	private static final int SLOT_START_X = 8;
	private static final int SLOT_Y = 20;
	private static final int SLOT_SPACING = 18;

	private final Container container;
	private final int accessorySlots;

	// 客户端构造器：内容由服务端槽位同步覆盖；槽位数用 S2C 同步到的值。
	public AccessoryScreenHandler(int containerId, Inventory playerInventory) {
		this(containerId, playerInventory, new SimpleContainer(AccessoryInventory.slotCount()));
	}

	public AccessoryScreenHandler(int containerId, Inventory playerInventory, Container container) {
		super(AccessoryMenus.TYPE, containerId);
		this.container = container;
		this.accessorySlots = container.getContainerSize();

		for (int i = 0; i < accessorySlots; i++) {
			addSlot(new AccessorySlot(container, i, SLOT_START_X + i * SLOT_SPACING, SLOT_Y));
		}

		addStandardInventorySlots(playerInventory, 8, 84);
	}

	public int getAccessorySlots() {
		return accessorySlots;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);

		if (slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack clicked = stack.copy();
		boolean moved;

		if (slotIndex < accessorySlots) {
			moved = moveItemStackTo(stack, accessorySlots, slots.size(), true);
		} else {
			moved = moveItemStackTo(stack, 0, accessorySlots, false);
		}

		if (!moved) {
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

	private static final class AccessorySlot extends Slot {
		private AccessorySlot(Container container, int slot, int x, int y) {
			super(container, slot, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return AccessoryRules.canPlace(stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}
}
