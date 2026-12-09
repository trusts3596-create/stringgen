package com.muzidawang.stringgen.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 服务端配置，持久化在 config/stringgen.json。
 * 通过 /stringgen 指令修改，改完立即生效。
 */
public final class StringGenConfig {
	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringgen.json");

	private static StringGenConfig instance = new StringGenConfig();

	public boolean autoFeedingEnabled = true;
	public int accessorySlots = 2;
	public int feedingDurabilityCost = 1;
	public boolean skipHarmfulEffects = true;
	public int hopperTransferBatch = 64;
	public List<String> autoFeedingBlacklist = new ArrayList<>();

	private StringGenConfig() {
	}

	public static StringGenConfig get() {
		return instance;
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
			StringGenConfig loaded = GSON.fromJson(reader, StringGenConfig.class);

			if (loaded != null) {
				instance = loaded;
			}

			instance.normalize();
		} catch (Exception exception) {
			StringGeneratorMod.LOGGER.warn("读取 config/stringgen.json 失败，继续使用当前配置: {}", exception.getMessage());
		}
	}

	public static void save() {
		instance.normalize();

		try {
			Files.createDirectories(FILE.getParent());

			try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException exception) {
			StringGeneratorMod.LOGGER.warn("写入 config/stringgen.json 失败: {}", exception.getMessage());
		}
	}

	private void normalize() {
		feedingDurabilityCost = Math.max(0, Math.min(10, feedingDurabilityCost));
		accessorySlots = Math.max(1, Math.min(8, accessorySlots));
		hopperTransferBatch = Math.max(1, Math.min(1024, hopperTransferBatch));

		if (autoFeedingBlacklist == null) {
			autoFeedingBlacklist = new ArrayList<>();
		}
	}
}
