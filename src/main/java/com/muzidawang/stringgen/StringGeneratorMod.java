package com.muzidawang.stringgen;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import com.muzidawang.stringgen.accessory.AccessoryEffects;
import com.muzidawang.stringgen.accessory.AccessoryInventory;
import com.muzidawang.stringgen.accessory.AccessoryStorage;
import com.muzidawang.stringgen.accessory.MagnetHandler;
import com.muzidawang.stringgen.accessory.TestAccessories;
import com.muzidawang.stringgen.block.StringGeneratorBlock;
import com.muzidawang.stringgen.block.entity.StringGeneratorBlockEntity;
import com.muzidawang.stringgen.command.StringGenCommands;
import com.muzidawang.stringgen.compat.CuriosCompat;
import com.muzidawang.stringgen.config.StringGenConfig;
import com.muzidawang.stringgen.feeding.AutoFeedingHandler;
import com.muzidawang.stringgen.item.ActiveItems;
import com.muzidawang.stringgen.menu.AccessoryMenus;
import com.muzidawang.stringgen.net.AccessoryNetworking;
import com.muzidawang.stringgen.recipe.StringGeneratorRecipe;
import com.muzidawang.stringgen.screen.StringGeneratorScreenHandler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StringGeneratorMod implements ModInitializer {
	public static final String MOD_ID = "stringgen";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final ResourceKey<CreativeModeTab> FUNCTIONAL_BLOCKS_TAB =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks"));

	public static final Block STRING_GENERATOR = registerBlock("string_generator");
	public static final BlockItem STRING_GENERATOR_ITEM = registerBlockItem("string_generator", STRING_GENERATOR);

	public static final BlockEntityType<StringGeneratorBlockEntity> STRING_GENERATOR_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			id("string_generator"),
			FabricBlockEntityTypeBuilder.<StringGeneratorBlockEntity>create(StringGeneratorBlockEntity::new, STRING_GENERATOR).build()
	);

	public static final MenuType<StringGeneratorScreenHandler> STRING_GENERATOR_MENU = Registry.register(
			BuiltInRegistries.MENU,
			id("string_generator"),
			new MenuType<>(StringGeneratorScreenHandler::new, FeatureFlags.VANILLA_SET)
	);

	public static final RecipeSerializer<StringGeneratorRecipe> STRING_GENERATOR_RECIPE_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			id("crafting_string_generator"),
			StringGeneratorRecipe.SERIALIZER
	);

	@Override
	public void onInitialize() {
		TestAccessories.register();
		ActiveItems.register();
		AccessoryMenus.register();
		AccessoryNetworking.register();
		AccessoryStorage.register();
		AccessoryEffects.register();
		MagnetHandler.register();

		CreativeModeTabEvents.modifyOutputEvent(FUNCTIONAL_BLOCKS_TAB)
				.register(output -> {
					output.accept(STRING_GENERATOR_ITEM);
					output.accept(TestAccessories.SPEED_CHARM);
					output.accept(TestAccessories.REGEN_CHARM);
					output.accept(TestAccessories.NIGHT_VISION_CHARM);
					output.accept(TestAccessories.RESISTANCE_CHARM);
					output.accept(TestAccessories.WATER_BREATHING_CHARM);
					output.accept(TestAccessories.FIRE_RESISTANCE_CHARM);
					output.accept(TestAccessories.JUMP_BOOST_CHARM);
					output.accept(TestAccessories.HASTE_CHARM);
					output.accept(ActiveItems.HEALING_CHARM);
					output.accept(ActiveItems.PURGE_CHARM);
					output.accept(ActiveItems.RECALL_CHARM);
					output.accept(ActiveItems.RESONANCE_CHARM);
					output.accept(ActiveItems.EMBER_CHARM);
					output.accept(ActiveItems.FROST_CHARM);
					output.accept(ActiveItems.MIGHT_GAUNTLET);
					output.accept(ActiveItems.BULWARK_GAUNTLET);
				});

		// 1.21.2+ 原版不再同步全部配方到客户端；JEI 等查看器依赖 Fabric 的配方同步，
		// 自定义序列化器必须显式登记，否则客户端查不到这条配方。
		RecipeSynchronization.synchronizeRecipeSerializer(STRING_GENERATOR_RECIPE_SERIALIZER);

		AutoFeedingHandler.register();
		CuriosCompat.init();
		com.muzidawang.stringgen.compat.NetheritePlusCompat.init();

		// 物品组件在注册完成前无法构造 ItemStack，自检放到服务器启动阶段。
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			if (com.muzidawang.stringgen.compat.CuriosItemComponents.available()) {
				StringGeneratorMod.LOGGER.info("Curios 原生属性自检: {}", com.muzidawang.stringgen.compat.CuriosItemComponents.selfCheck());
			}
		});
		StringGenConfig.load();
		AccessoryInventory.setSlotCount(StringGenConfig.get().accessorySlots);
		StringGenCommands.register();

		// 启动期就加载 Player/ItemEntity，让 Mixin 立刻完成注入校验；
		// 注入目标写错时会在启动日志直接报错，而不是等玩家进世界才炸。
		try {
			ClassLoader loader = StringGeneratorMod.class.getClassLoader();
			Class.forName("net.minecraft.world.entity.player.Player", false, loader);
			Class.forName("net.minecraft.world.entity.item.ItemEntity", false, loader);
			// 普通工具类不能放在 mixin 包里（会被 Mixin 子系统拒绝加载），这里提前加载验证。
			Class.forName("com.muzidawang.stringgen.util.PendingExperience", false, loader);
		} catch (ClassNotFoundException ignored) {
		}

		LOGGER.info("更好的物品已加载");
	}

	private static Block registerBlock(String name) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		Block block = new StringGeneratorBlock(BlockBehaviour.Properties.of()
				.setId(key)
				.strength(3.5F)
				.requiresCorrectToolForDrops()
				.sound(SoundType.STONE));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static BlockItem registerBlockItem(String name, Block block) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
