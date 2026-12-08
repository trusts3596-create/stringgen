package com.muzidawang.stringgen.client;

import net.fabricmc.loader.api.FabricLoader;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * LambDynamicLights 软兼容入口。
 *
 * 实际亮度接入在 stringgen-ldl.mixins.json 的客户端 Mixin 里：
 * 反射调用 LDL 的物品亮度表，把饰品栏亮度并入玩家的物品亮度。
 * 未安装时 Mixin 配置不加载，这里也不执行任何逻辑。
 */
public final class LambDynamicLightsCompat {
	private static final String MOD_ID = "lambdynlights";

	private LambDynamicLightsCompat() {
	}

	public static void init() {
		if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
			return;
		}

		StringGeneratorMod.LOGGER.info("检测到 LambDynamicLights：饰品栏动态光源已启用");
	}
}
