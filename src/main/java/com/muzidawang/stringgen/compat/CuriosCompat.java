package com.muzidawang.stringgen.compat;

import net.fabricmc.loader.api.FabricLoader;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * Curios 软兼容。
 *
 * 现阶段（Curios 只有 NeoForge 版）做数据层兼容：
 * `#curios:curio` / `#curios:curios` 物品标签已并入饰品准入，
 * Curios 生态物品可以直接放进 2 格饰品栏。
 * 若后续出现 1.26.3 Fabric 端口，可在这里通过其 API 把
 * AccessoryInventory 桥接成真正的 Curios 槽位。
 */
public final class CuriosCompat {
	private static final String MOD_ID = "curios";

	private CuriosCompat() {
	}

	public static void init() {
		if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
			return;
		}

		StringGeneratorMod.LOGGER.info("检测到 Curios：物品标签兼容已生效，槽位读取桥接 {}", 
				CuriosAccessories.available() ? "已绑定" : "待端口定型后自动绑定");
	}
}
