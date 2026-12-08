package com.muzidawang.stringgen.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.menu.AccessoryScreenHandler;

public class AccessoryScreen extends AbstractContainerScreen<AccessoryScreenHandler> {
	private static final Identifier TEXTURE =
			Identifier.fromNamespaceAndPath(StringGeneratorMod.MOD_ID, "textures/gui/accessory.png");
	private static final Identifier SLOT_TEXTURE =
			Identifier.fromNamespaceAndPath(StringGeneratorMod.MOD_ID, "textures/gui/accessory_slot.png");

	public AccessoryScreen(AccessoryScreenHandler menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void init() {
		super.init();
		titleLabelX = (imageWidth - font.width(title)) / 2;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		extractBackground(graphics, mouseX, mouseY, delta);
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		extractTooltip(graphics, mouseX, mouseY);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		int x = (width - imageWidth) / 2;
		int y = (height - imageHeight) / 2;
		graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

		// 槽位数量可变，槽框改为按菜单动态绘制。
		for (int i = 0; i < menu.getAccessorySlots(); i++) {
			Slot slot = menu.slots.get(i);
			graphics.blit(RenderPipelines.GUI_TEXTURED, SLOT_TEXTURE,
					leftPos + slot.x - 1, topPos + slot.y - 1,
					0, 0, 18, 18, 18, 18);
		}
	}
}
