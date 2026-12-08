package com.muzidawang.stringgen.util;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * 熔炉经验是小数（铁 0.7、金 1.0），按玩家累计小数部分，满 1 点再发放。
 * 放在普通类而不是 Mixin 类里：Mixin 类在运行时不会被加载，不能被普通代码引用。
 */
public final class PendingExperience {
	private static final Map<UUID, Float> PENDING = new HashMap<>();

	private PendingExperience() {
	}

	public static int takeWhole(Entity source, float amount) {
		if (amount <= 0.0F) {
			return 0;
		}

		if (!(source instanceof Player player)) {
			return (int) amount;
		}

		float pending = PENDING.getOrDefault(player.getUUID(), 0.0F) + amount;
		int whole = (int) pending;
		PENDING.put(player.getUUID(), pending - whole);
		return whole;
	}

	public static void clear(UUID player) {
		PENDING.remove(player);
	}
}
