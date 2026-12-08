package com.muzidawang.stringgen.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import com.muzidawang.stringgen.StringGeneratorMod;
import com.muzidawang.stringgen.net.OpenAccessoryPayload;

/**
 * 在原版背包界面左侧加“饰”按钮（打开饰品栏）。
 *
 * 为了不在客户端加载阶段硬依赖 Mixin，这里用反射调用 Screen#addRenderableWidget
 * 并读取 AbstractContainerScreen 的 leftPos/topPos；失败只记一次日志，不影响游戏。
 */
public final class AccessoryInventoryButton {
	private static boolean resolved;
	private static boolean broken;
	private static Field leftPosField;
	private static Field topPosField;
	private static Method addRenderableWidget;

	private AccessoryInventoryButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof InventoryScreen)) {
				return;
			}

			try {
				addButton(screen);
			} catch (ReflectiveOperationException e) {
				if (!broken) {
					broken = true;
					StringGeneratorMod.LOGGER.warn("背包饰品按钮注入失败：{}", e.toString());
				}
			}
		});
	}

	private static void addButton(Screen screen) throws ReflectiveOperationException {
		resolve();

		int guiLeft = leftPosField.getInt(screen);
		int guiTop = topPosField.getInt(screen);

		Button button = Button.builder(Component.literal("饰"), b -> ClientPlayNetworking.send(new OpenAccessoryPayload()))
				.bounds(guiLeft - 22, guiTop + 4, 20, 20)
				.tooltip(Tooltip.create(Component.translatable("container.stringgen.accessories")))
				.build();

		addRenderableWidget.invoke(screen, button);
	}

	private static void resolve() throws ReflectiveOperationException {
		if (resolved) {
			return;
		}

		leftPosField = AbstractContainerScreen.class.getDeclaredField("leftPos");
		leftPosField.setAccessible(true);
		topPosField = AbstractContainerScreen.class.getDeclaredField("topPos");
		topPosField.setAccessible(true);
		addRenderableWidget = Screen.class.getDeclaredMethod("addRenderableWidget", GuiEventListener.class);
		addRenderableWidget.setAccessible(true);
		resolved = true;
	}
}
