package com.muzidawang.stringgen.command;

import java.util.function.Predicate;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.muzidawang.stringgen.accessory.AccessoryInventory;
import com.muzidawang.stringgen.accessory.AccessoryStorage;
import com.muzidawang.stringgen.config.StringGenConfig;
import com.muzidawang.stringgen.menu.AccessoryScreenHandler;
import com.muzidawang.stringgen.net.AccessoryNetworking;

/**
 * /stringgen 指令：游戏内修改自动喂食配置，写入 config/stringgen.json。
 * 查看类命令所有人可用；修改类命令需要管理员（权限等级 2 / OP）。
 */
public final class StringGenCommands {
	private static final Predicate<CommandSourceStack> ADMIN =
			Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);

	private static final String HELP = """
			/stringgen help - 显示帮助
			/stringgen autofeed status - 查看当前配置
			/stringgen autofeed enabled <true|false> - 自动喂食开关
			/stringgen autofeed durability <0-10> - 每次进食消耗头盔耐久
			/stringgen autofeed harmful <true|false> - 是否跳过有害效果食物
			/stringgen autofeed blacklist list - 查看额外黑名单
			/stringgen autofeed blacklist add <物品ID> - 拉黑食物
			/stringgen autofeed blacklist remove <物品ID> - 取消拉黑
			/stringgen hopper [1-1024] - 查看/设置漏斗每次搬运数量（需 OP 设置）
			/stringgen curios - 查看 Curios 桥接状态
			/stringgen curioslots [0-8] - 查看/设置 Curios 通用槽位格数（需 OP 设置）
			/stringgen curioattr <属性> <数值> [槽位] - 给手持物品写入 Curios 属性（需 OP）
			/stringgen curioembed <槽位> [序号] - 把手持物品直接嵌入 Curios 槽位（需 OP）
			  例: /stringgen curioembed charm 0（槽位名: charm / ring / necklace / stringgen:generic_extra）
			/stringgen curioextract <槽位> <序号> - 把 Curios 槽位物品取回背包（需 OP）
			/stringgen accessories - 查看饰品槽数量
			/stringgen accessories <1-8> - 设置饰品槽数量（需 OP）
			/stringgen reload - 重新读取 config/stringgen.json""";

	private StringGenCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
				dispatcher.register(build()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("stringgen")
				.then(Commands.literal("help")
						.executes(StringGenCommands::help))
				.then(Commands.literal("reload")
						.requires(ADMIN)
						.executes(context -> {
							StringGenConfig.load();
							AccessoryInventory.setSlotCount(StringGenConfig.get().accessorySlots);
							refreshAccessoryMenus(context.getSource().getServer());
							context.getSource().sendSuccess(() -> Component.literal("已重新加载 config/stringgen.json"), true);
							return 1;
						}))
				.then(Commands.literal("accessories")
						.executes(context -> {
							int count = StringGenConfig.get().accessorySlots;
							context.getSource().sendSuccess(() -> Component.literal("当前饰品槽数量: " + count), false);
							return 1;
						})
						.then(Commands.argument("count", IntegerArgumentType.integer(
										AccessoryInventory.MIN_SLOTS, AccessoryInventory.MAX_SLOTS))
								.requires(ADMIN)
								.executes(context -> setAccessorySlots(context,
										IntegerArgumentType.getInteger(context, "count")))))
				.then(Commands.literal("autofeed")
						.then(Commands.literal("status")
								.executes(StringGenCommands::status))
						.then(Commands.literal("enabled")
								.requires(ADMIN)
								.then(Commands.argument("value", BoolArgumentType.bool())
										.executes(context -> setEnabled(context, BoolArgumentType.getBool(context, "value")))))
						.then(Commands.literal("durability")
								.requires(ADMIN)
								.then(Commands.argument("cost", IntegerArgumentType.integer(0, 10))
										.executes(context -> setDurability(context, IntegerArgumentType.getInteger(context, "cost")))))
						.then(Commands.literal("harmful")
								.requires(ADMIN)
								.then(Commands.argument("value", BoolArgumentType.bool())
										.executes(context -> setSkipHarmful(context, BoolArgumentType.getBool(context, "value")))))
						.then(Commands.literal("blacklist")
								.then(Commands.literal("list")
										.executes(StringGenCommands::listBlacklist))
								.then(Commands.literal("add")
										.requires(ADMIN)
										.then(Commands.argument("item", IdentifierArgument.id())
												.executes(context -> addBlacklist(context, IdentifierArgument.getId(context, "item")))))
								.then(Commands.literal("remove")
										.requires(ADMIN)
										.then(Commands.argument("item", IdentifierArgument.id())
												.executes(context -> removeBlacklist(context, IdentifierArgument.getId(context, "item")))))));
	}

	private static int setAccessorySlots(CommandContext<CommandSourceStack> context, int count) {
		if (count < StringGenConfig.get().accessorySlots) {
			for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
				AccessoryInventory inventory = AccessoryInventory.get(player);

				for (int i = count; i < inventory.getContainerSize(); i++) {
					if (!inventory.getItem(i).isEmpty()) {
						context.getSource().sendFailure(Component.literal(
								"无法缩减：玩家 " + player.getName().getString() + " 的第 " + (i + 1) + " 个饰品槽仍有物品，请先取出"));
						return 0;
					}
				}
			}
		}

		StringGenConfig.get().accessorySlots = count;
		StringGenConfig.save();
		AccessoryInventory.setSlotCount(count);
		refreshAccessoryMenus(context.getSource().getServer());
		context.getSource().sendSuccess(() -> Component.literal("饰品槽数量已设为 " + count), true);
		return 1;
	}

	private static void refreshAccessoryMenus(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.containerMenu instanceof AccessoryScreenHandler) {
				player.closeContainer();
			}

			for (var overflow : AccessoryInventory.get(player).drainOverflow()) {
				AccessoryStorage.giveOrDrop(player, overflow);
			}

			AccessoryNetworking.sync(player);
		}
	}

	private static int curios(CommandContext<CommandSourceStack> context) {
		if (!com.muzidawang.stringgen.compat.CuriosAccessories.available()) {
			context.getSource().sendSuccess(() -> Component.literal("未检测到 Curios 或其 API（未安装时正常）"), false);
			return 1;
		}

		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendSuccess(() -> Component.literal("Curios 已连接；请在游戏内执行以查看槽位物品"), false);
			return 1;
		}

		var stacks = com.muzidawang.stringgen.compat.CuriosAccessories.equipped(player);
		String list = stacks.isEmpty() ? "无" : String.join(", ",
				stacks.stream().map(stack -> stack.getHoverName().getString() + " x" + stack.getCount()).toList());
		context.getSource().sendSuccess(() -> Component.literal("Curios 已连接，已读取 " + stacks.size() + " 件: " + list), false);
		return 1;
	}

	private static int curioAttr(CommandContext<CommandSourceStack> context, Identifier attribute, double amount, String slot) {
		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendFailure(Component.literal("该指令需由玩家执行"));
			return 0;
		}

		String failure = com.muzidawang.stringgen.compat.CuriosAttributes.apply(player.getMainHandItem(), attribute, amount, slot);

		if (failure != null) {
			context.getSource().sendFailure(Component.literal(failure));
			return 0;
		}

		context.getSource().sendSuccess(() -> Component.literal("已写入 Curios 属性 " + attribute + " " + amount
				+ (slot == null ? "（任意槽位）" : "（槽位 " + slot + "）")), true);
		return 1;
	}

	private static int curioEmbed(CommandContext<CommandSourceStack> context, String slot, int index) {
		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendFailure(Component.literal("该指令需由玩家执行"));
			return 0;
		}

		var held = player.getMainHandItem();

		if (held.isEmpty()) {
			context.getSource().sendFailure(Component.literal("请手持要嵌入的物品"));
			return 0;
		}

		int size = com.muzidawang.stringgen.compat.CuriosAccessories.slotSize(player, slot);

		if (size < 0) {
			context.getSource().sendFailure(Component.literal("不存在的 Curios 槽位: " + slot));
			return 0;
		}

		if (index >= size) {
			context.getSource().sendFailure(Component.literal("序号超范围: 该槽位只有 " + size + " 格"));
			return 0;
		}

		ItemStack old = ItemStack.EMPTY;

		for (var slotItem : com.muzidawang.stringgen.compat.CuriosAccessories.equippedSlots(player)) {
			if (slotItem.slot().equals(slot) && slotItem.index() == index) {
				old = slotItem.stack();
				break;
			}
		}

		String failure = com.muzidawang.stringgen.compat.CuriosAccessories.setSlot(player, slot, index, held.copy());

		if (failure != null) {
			context.getSource().sendFailure(Component.literal(failure));
			return 0;
		}

		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);

		if (!old.isEmpty()) {
			com.muzidawang.stringgen.accessory.AccessoryStorage.giveOrDrop(player, old);
		}

		context.getSource().sendSuccess(() -> Component.literal("已嵌入 " + slot + " 第 " + (index + 1) + " 格"), true);
		return 1;
	}

	private static int curioExtract(CommandContext<CommandSourceStack> context, String slot, int index) {
		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendFailure(Component.literal("该指令需由玩家执行"));
			return 0;
		}

		ItemStack found = ItemStack.EMPTY;

		for (var slotItem : com.muzidawang.stringgen.compat.CuriosAccessories.equippedSlots(player)) {
			if (slotItem.slot().equals(slot) && slotItem.index() == index) {
				found = slotItem.stack();
				break;
			}
		}

		if (found.isEmpty()) {
			context.getSource().sendFailure(Component.literal("该格没有物品"));
			return 0;
		}

		String failure = com.muzidawang.stringgen.compat.CuriosAccessories.setSlot(player, slot, index, ItemStack.EMPTY);

		if (failure != null) {
			context.getSource().sendFailure(Component.literal(failure));
			return 0;
		}

		com.muzidawang.stringgen.accessory.AccessoryStorage.giveOrDrop(player, found);
		context.getSource().sendSuccess(() -> Component.literal("已取回 " + slot + " 第 " + (index + 1) + " 格"), true);
		return 1;
	}

	private static int hopperBatch(CommandContext<CommandSourceStack> context) {
		int count = StringGenConfig.get().hopperTransferBatch;
		context.getSource().sendSuccess(() -> Component.literal("漏斗每次搬运数量: " + count), false);
		return 1;
	}

	private static int setHopperBatch(CommandContext<CommandSourceStack> context, int count) {
		StringGenConfig.get().hopperTransferBatch = count;
		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("漏斗每次搬运数量已设为 " + count), true);
		return 1;
	}

	private static int curiosSlots(CommandContext<CommandSourceStack> context) {
		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendSuccess(() -> Component.literal("该指令需由玩家执行"), false);
			return 1;
		}

		int count = com.muzidawang.stringgen.compat.CuriosAccessories.extraSlotCount(player);
		context.getSource().sendSuccess(() -> Component.literal(count < 0
				? "Curios 通用槽位不可用（未安装 Curios 或槽位未加载）"
				: "Curios 通用槽位: " + count + " 格"), false);
		return 1;
	}

	private static int setCuriosSlots(CommandContext<CommandSourceStack> context, int count) {
		ServerPlayer player = context.getSource().getPlayer();

		if (player == null) {
			context.getSource().sendSuccess(() -> Component.literal("该指令需由玩家执行"), false);
			return 1;
		}

		String failure = com.muzidawang.stringgen.compat.CuriosAccessories.setExtraSlotCount(player, count);

		if (failure != null) {
			context.getSource().sendFailure(Component.literal(failure));
			return 0;
		}

		context.getSource().sendSuccess(() -> Component.literal("Curios 通用槽位已设为 " + count + " 格"), true);
		return 1;
	}

	private static int help(CommandContext<CommandSourceStack> context) {
		context.getSource().sendSuccess(() -> Component.literal(HELP), false);
		return 1;
	}

	private static int status(CommandContext<CommandSourceStack> context) {
		StringGenConfig config = StringGenConfig.get();
		String text = "自动喂食: " + (config.autoFeedingEnabled ? "开" : "关")
				+ " | 每次耐久: " + config.feedingDurabilityCost
				+ " | 跳过有害效果: " + (config.skipHarmfulEffects ? "是" : "否")
				+ " | 额外黑名单: " + (config.autoFeedingBlacklist.isEmpty() ? "无" : String.join(", ", config.autoFeedingBlacklist));

		context.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static int setEnabled(CommandContext<CommandSourceStack> context, boolean value) {
		StringGenConfig.get().autoFeedingEnabled = value;
		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("自动喂食已" + (value ? "开启" : "关闭")), true);
		return 1;
	}

	private static int setDurability(CommandContext<CommandSourceStack> context, int value) {
		StringGenConfig.get().feedingDurabilityCost = value;
		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("每次进食耐久消耗已设为 " + value), true);
		return 1;
	}

	private static int setSkipHarmful(CommandContext<CommandSourceStack> context, boolean value) {
		StringGenConfig.get().skipHarmfulEffects = value;
		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("跳过有害效果食物: " + (value ? "开" : "关")), true);
		return 1;
	}

	private static int listBlacklist(CommandContext<CommandSourceStack> context) {
		var blacklist = StringGenConfig.get().autoFeedingBlacklist;

		if (blacklist.isEmpty()) {
			context.getSource().sendSuccess(() -> Component.literal("额外黑名单为空（数据包标签里的默认项仍生效）"), false);
		} else {
			context.getSource().sendSuccess(() -> Component.literal("额外黑名单: " + String.join(", ", blacklist)), false);
		}

		return 1;
	}

	private static int addBlacklist(CommandContext<CommandSourceStack> context, Identifier id) {
		if (BuiltInRegistries.ITEM.getOptional(id).isEmpty()) {
			context.getSource().sendFailure(Component.literal("不存在的物品: " + id));
			return 0;
		}

		var blacklist = StringGenConfig.get().autoFeedingBlacklist;

		if (blacklist.contains(id.toString())) {
			context.getSource().sendSuccess(() -> Component.literal("已在黑名单中: " + id), false);
			return 1;
		}

		blacklist.add(id.toString());
		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("已加入黑名单: " + id), true);
		return 1;
	}

	private static int removeBlacklist(CommandContext<CommandSourceStack> context, Identifier id) {
		var blacklist = StringGenConfig.get().autoFeedingBlacklist;

		if (!blacklist.remove(id.toString())) {
			context.getSource().sendSuccess(() -> Component.literal("黑名单里没有: " + id), false);
			return 1;
		}

		StringGenConfig.save();
		context.getSource().sendSuccess(() -> Component.literal("已移出黑名单: " + id), true);
		return 1;
	}
}
