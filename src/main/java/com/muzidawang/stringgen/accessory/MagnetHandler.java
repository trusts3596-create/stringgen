package com.muzidawang.stringgen.accessory;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.muzidawang.stringgen.compat.CuriosAccessories;

/**
 * 「磁铁」附魔：佩戴者（饰品槽/装备栏/手持）周围 5 格内的掉落物会被拉向玩家，
 * 靠近后交由原版 ItemEntity.playerTouch 正常拾取进背包（不使用 placeItemBackInInventory）。
 */
public final class MagnetHandler {
	private static final double RADIUS = 5.0;

	private MagnetHandler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(MagnetHandler::onEndServerTick);
	}

	private static void onEndServerTick(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) {
			List<ServerPlayer> magnets = new ArrayList<>();

			for (ServerPlayer player : level.players()) {
				if (player.isAlive() && !player.isSpectator() && magnetLevel(player) > 0) {
					magnets.add(player);
				}
			}

			if (magnets.isEmpty()) {
				continue;
			}

			for (ServerPlayer player : magnets) {
				AABB area = player.getBoundingBox().inflate(RADIUS);
				List<Entity> entities = level.getEntities(player, area,
						entity -> entity instanceof ItemEntity && !entity.isRemoved());

				for (Entity entity : entities) {
					ItemEntity item = (ItemEntity) entity;

					if (nearestMagnet(magnets, item) == player) {
						pull(item, player);
					}
				}
			}
		}
	}

	private static ServerPlayer nearestMagnet(List<ServerPlayer> magnets, ItemEntity item) {
		ServerPlayer nearest = magnets.get(0);
		double best = Double.MAX_VALUE;

		for (ServerPlayer player : magnets) {
			double distance = player.position().distanceToSqr(item.position());

			if (distance < best) {
				best = distance;
				nearest = player;
			}
		}

		return nearest;
	}

	private static void pull(ItemEntity item, ServerPlayer player) {
		Vec3 target = player.position().add(0.0, 0.6, 0.0);
		Vec3 offset = target.subtract(item.position());
		double distance = offset.length();

		if (distance <= 0.001 || distance > RADIUS) {
			return;
		}

		if (item.hasPickUpDelay()) {
			item.setNoPickUpDelay();
		}

		if (distance <= 1.0) {
			// 原版拾取路径，背包/堆叠逻辑交给游戏本身处理。
			item.playerTouch(player);
			return;
		}

		double step = Math.min(0.55, distance * 0.6);
		Vec3 move = offset.scale(step / distance);
		item.setPos(item.getX() + move.x, item.getY() + move.y, item.getZ() + move.z);
	}

	private static int magnetLevel(ServerPlayer player) {
		int level = 0;

		AccessoryInventory inventory = AccessoryInventory.get(player);

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			level = Math.max(level, AccessoryRules.magnetLevel(inventory.getItem(i)));
		}

		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			level = Math.max(level, AccessoryRules.magnetLevel(player.getItemBySlot(slot)));
		}

		for (ItemStack stack : CuriosAccessories.equipped(player)) {
			level = Math.max(level, AccessoryRules.magnetLevel(stack));
		}

		return level;
	}
}
