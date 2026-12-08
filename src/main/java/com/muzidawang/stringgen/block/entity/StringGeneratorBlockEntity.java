package com.muzidawang.stringgen.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.inventory.ImplementedInventory;
import com.muzidawang.stringgen.screen.StringGeneratorScreenHandler;

import org.jspecify.annotations.Nullable;

public class StringGeneratorBlockEntity extends BlockEntity implements ImplementedInventory, MenuProvider {
	public static final int SLOT_COUNT = 10;
	public static final int MAX_STACK_SIZE = 64;
	public static final int CAPACITY = SLOT_COUNT * MAX_STACK_SIZE;
	public static final int PRODUCE_INTERVAL = 20;
	public static final int PRODUCE_AMOUNT = 10;

	private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
	private int ticksSinceProduce;

	public StringGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(StringGeneratorMod.STRING_GENERATOR_BLOCK_ENTITY, pos, state);
	}

	@Override
	public NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	public int getMaxStackSize() {
		return MAX_STACK_SIZE;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return false;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("container.stringgen.string_generator");
	}

	@Override
	public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
		return new StringGeneratorScreenHandler(containerId, inventory, this);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, StringGeneratorBlockEntity blockEntity) {
		blockEntity.ticksSinceProduce++;

		if (blockEntity.ticksSinceProduce < PRODUCE_INTERVAL) {
			return;
		}

		blockEntity.ticksSinceProduce = 0;
		blockEntity.produceStrings();
		blockEntity.pushToContainerAbove();
	}

	private void produceStrings() {
		int remaining = Math.min(PRODUCE_AMOUNT, CAPACITY - getStoredCount());

		if (remaining <= 0) {
			return;
		}

		int initial = remaining;

		// 先补满已有线堆，再占用空槽，保证不溢出 640。
		for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
			ItemStack stack = items.get(i);

			if (stack.isEmpty() || stack.getItem() != Items.STRING) {
				continue;
			}

			int moved = Math.min(MAX_STACK_SIZE - stack.getCount(), remaining);
			stack.grow(moved);
			remaining -= moved;
		}

		for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
			if (!items.get(i).isEmpty()) {
				continue;
			}

			int moved = Math.min(MAX_STACK_SIZE, remaining);
			items.set(i, new ItemStack(Items.STRING, moved));
			remaining -= moved;
		}

		if (remaining != initial) {
			setChanged();
		}
	}

	private void pushToContainerAbove() {
		if (level == null) {
			return;
		}

		Storage<ItemVariant> target = ItemStorage.SIDED.find(level, worldPosition.above(), Direction.DOWN);

		if (target == null || !target.supportsInsertion()) {
			return;
		}

		boolean changed = false;

		for (int i = 0; i < SLOT_COUNT; i++) {
			ItemStack stack = items.get(i);

			if (stack.isEmpty()) {
				continue;
			}

			try (Transaction transaction = Transaction.openOuter()) {
				long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);

				if (inserted > 0) {
					transaction.commit();
					stack.shrink((int) inserted);
					changed = true;
				}
			}
		}

		if (changed) {
			setChanged();
		}
	}

	private int getStoredCount() {
		int total = 0;

		for (ItemStack stack : items) {
			total += stack.getCount();
		}

		return total;
	}
}
