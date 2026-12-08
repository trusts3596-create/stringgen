package com.muzidawang.stringgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.muzidawang.stringgen.accessory.AccessoryHolder;
import com.muzidawang.stringgen.accessory.AccessoryInventory;

@Mixin(Player.class)
public abstract class PlayerAccessoryMixin implements AccessoryHolder {
	private static final String ACCESSORY_KEY = "StringGenAccessories";

	@Override
	public AccessoryInventory stringgen$accessories() {
		return AccessoryInventory.get((Player) (Object) this);
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void stringgen$saveAccessories(ValueOutput output, CallbackInfo ci) {
		ContainerHelper.saveAllItems(output.child(ACCESSORY_KEY),
				AccessoryInventory.get((Player) (Object) this).snapshotForSave());
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void stringgen$loadAccessories(ValueInput input, CallbackInfo ci) {
		input.child(ACCESSORY_KEY).ifPresent(child -> {
			AccessoryInventory inventory = AccessoryInventory.get((Player) (Object) this);
			NonNullList<ItemStack> saved = NonNullList.withSize(AccessoryInventory.MAX_SLOTS, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(child, saved);
			inventory.loadFrom(saved);
		});
	}
}
