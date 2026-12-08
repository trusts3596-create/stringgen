package com.muzidawang.stringgen.compat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.loader.api.FabricLoader;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * Netherite Plus 联动注入：把本整合包调好的弓/弩/三叉戟伤害与耐久写回它的配置。
 *
 * - 运行时：反射修改 Netherite Plus 的 CONFIG 对象（三叉戟等按运行时读的值立即生效）；
 * - 文件层：同步 config/netherite_plus/config.toml（首次备份 .stringgen.bak），
 *   让新建物品的属性在下一次启动时按推荐数值生成。
 * 未安装该模组时不执行任何操作。
 */
public final class NetheritePlusCompat {
	private static final Map<String, String> VALUES = new LinkedHashMap<>();
	private static boolean applied;

	static {
		VALUES.put("bow_damage_multiplier", "2.25");
		VALUES.put("crossbow_damage_multiplier", "3.375");
		VALUES.put("trident_damage_multiplier", "1.15");
		VALUES.put("bow", "442");
		VALUES.put("crossbow", "535");
		VALUES.put("elytra", "497");
		VALUES.put("fishing_rod", "74");
		VALUES.put("shield", "386");
		VALUES.put("trident", "288");
		VALUES.put("shears", "274");
	}

	private NetheritePlusCompat() {
	}

	public static void init() {
		if (!FabricLoader.getInstance().isModLoaded("netherite_plus")) {
			return;
		}

		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> apply());
	}

	private static void apply() {
		if (applied) {
			return;
		}

		applied = true;

		try {
			Class<?> modClass = Class.forName("com.oroarmor.netherite_plus.NetheritePlusMod");
			Object config = modClass.getField("CONFIG").get(null);

			Object damage = config.getClass().getField("damage").get(config);
			setFloat(damage, "bowDamageMultiplier", 2.25F);
			setFloat(damage, "crossbowDamageMultiplier", 3.375F);
			setDouble(damage, "tridentDamageMultiplier", 1.15D);

			Object durability = config.getClass().getField("durability").get(config);
			setInt(durability, "bow", 442);
			setInt(durability, "crossbow", 535);
			setInt(durability, "elytra", 497);
			setInt(durability, "fishing_rod", 74);
			setInt(durability, "shield", 386);
			setInt(durability, "trident", 288);
			setInt(durability, "shears", 274);

			StringGeneratorMod.LOGGER.info("Netherite Plus 联动：弓/弩/三叉戟伤害与耐久已注入推荐数值");
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Netherite Plus 运行时注入失败（忽略）：{}", throwable.toString());
		}

		syncConfigFile();
	}

	private static void syncConfigFile() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("netherite_plus/config.toml");

		if (!Files.exists(file)) {
			return;
		}

		try {
			String original = Files.readString(file, StandardCharsets.UTF_8);
			String updated = original;
			int changed = 0;

			for (Map.Entry<String, String> entry : VALUES.entrySet()) {
				Pattern pattern = Pattern.compile("(?m)^([ \\t]*" + Pattern.quote(entry.getKey()) + "[ \\t]*=[ \\t]*)([^\\r\\n]*)$");
				Matcher matcher = pattern.matcher(updated);
				StringBuffer buffer = new StringBuffer();
				boolean localChange = false;

				while (matcher.find()) {
					String current = matcher.group(2).trim();

					if (!current.equals(entry.getValue())) {
						matcher.appendReplacement(buffer, Matcher.quoteReplacement(matcher.group(1) + entry.getValue()));
						localChange = true;
					}
				}

				matcher.appendTail(buffer);

				if (localChange) {
					updated = buffer.toString();
					changed++;
				}
			}

			if (changed == 0) {
				return;
			}

			Path backup = file.resolveSibling("config.toml.stringgen.bak");

			if (!Files.exists(backup)) {
				Files.copy(file, backup);
			}

			Files.writeString(file, updated, StandardCharsets.UTF_8);
			StringGeneratorMod.LOGGER.info("Netherite Plus 联动：配置已同步 {} 项推荐数值（重启后生效，原文件备份为 config.toml.stringgen.bak）", changed);
		} catch (Throwable throwable) {
			StringGeneratorMod.LOGGER.warn("Netherite Plus 配置同步失败（忽略）：{}", throwable.toString());
		}
	}

	private static void setFloat(Object target, String field, float value) throws ReflectiveOperationException {
		java.lang.reflect.Field f = target.getClass().getField(field);

		if (f.getType() == float.class) {
			f.setFloat(target, value);
		} else {
			f.set(target, Float.valueOf(value));
		}
	}

	private static void setDouble(Object target, String field, double value) throws ReflectiveOperationException {
		java.lang.reflect.Field f = target.getClass().getField(field);

		if (f.getType() == double.class) {
			f.setDouble(target, value);
		} else {
			f.set(target, Double.valueOf(value));
		}
	}

	private static void setInt(Object target, String field, int value) throws ReflectiveOperationException {
		java.lang.reflect.Field f = target.getClass().getField(field);

		if (f.getType() == int.class) {
			f.setInt(target, value);
		} else {
			f.set(target, Integer.valueOf(value));
		}
	}
}
