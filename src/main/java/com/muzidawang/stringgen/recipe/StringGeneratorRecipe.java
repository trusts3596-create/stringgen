package com.muzidawang.stringgen.recipe;

import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

import com.muzidawang.stringgen.StringGeneratorMod;

/**
 * 特殊工作台配方：
 * 线 拉杆 线
 * 木板 水桶 木板
 * 线 木板 线
 * 合成后把水桶里的水“倒掉”，铁桶留在合成格中返还给玩家。
 */
public class StringGeneratorRecipe extends CustomRecipe {
	// 必须真正读写数据：StreamCodec.unit 在 encode 时会检查对象 equals，
	// 数据包解析出的实例与单例不相等，fabric:recipe_sync 封包会直接抛 IllegalStateException 导致掉线。
	public static final MapCodec<StringGeneratorRecipe> MAP_CODEC = CraftingBookCategory.CODEC
			.optionalFieldOf("category", CraftingBookCategory.REDSTONE)
			.xmap(StringGeneratorRecipe::new, StringGeneratorRecipe::category);
	public static final StreamCodec<RegistryFriendlyByteBuf, StringGeneratorRecipe> STREAM_CODEC =
			StreamCodec.composite(
					CraftingBookCategory.STREAM_CODEC,
					StringGeneratorRecipe::category,
					StringGeneratorRecipe::new
			);
	public static final RecipeSerializer<StringGeneratorRecipe> SERIALIZER =
			new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final CraftingBookCategory category;

	public StringGeneratorRecipe() {
		this(CraftingBookCategory.REDSTONE);
	}

	public StringGeneratorRecipe(CraftingBookCategory category) {
		this.category = category;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		if (input.width() != 3 || input.height() != 3) {
			return false;
		}

		return isString(input.getItem(0, 0)) && input.getItem(1, 0).getItem() == Items.LEVER && isString(input.getItem(2, 0))
				&& isPlanks(input.getItem(0, 1)) && input.getItem(1, 1).getItem() == Items.WATER_BUCKET && isPlanks(input.getItem(2, 1))
				&& isString(input.getItem(0, 2)) && isPlanks(input.getItem(1, 2)) && isString(input.getItem(2, 2));
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		return new ItemStack(StringGeneratorMod.STRING_GENERATOR_ITEM);
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		// 3x3 网格的中心格，水桶被消耗后在这里放回空桶。
		remaining.set(4, new ItemStack(Items.BUCKET));
		return remaining;
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public CraftingBookCategory category() {
		return this.category;
	}

	@Override
	public boolean isSpecial() {
		// 特殊配方默认不会进配方书；这里显式放开，配合下方的 display()/placementInfo()。
		return false;
	}

	@Override
	public List<RecipeDisplay> display() {
		SlotDisplay string = itemDisplay(Items.STRING);
		SlotDisplay lever = itemDisplay(Items.LEVER);
		SlotDisplay waterBucket = itemDisplay(Items.WATER_BUCKET);
		SlotDisplay planks = planksDisplay();

		return List.of(new ShapedCraftingRecipeDisplay(
				3,
				3,
				List.of(
						string, lever, string,
						planks, waterBucket, planks,
						string, planks, string
				),
				new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(StringGeneratorMod.STRING_GENERATOR_ITEM)),
				itemDisplay(Items.CRAFTING_TABLE)
		));
	}

	@Override
	public PlacementInfo placementInfo() {
		Ingredient planks = Ingredient.of(planksTagItems().stream());
		Ingredient string = Ingredient.of(Items.STRING);
		Ingredient lever = Ingredient.of(Items.LEVER);
		Ingredient waterBucket = Ingredient.of(Items.WATER_BUCKET);

		return PlacementInfo.createFromOptionals(List.of(
				Optional.of(string), Optional.of(lever), Optional.of(string),
				Optional.of(planks), Optional.of(waterBucket), Optional.of(planks),
				Optional.of(string), Optional.of(planks), Optional.of(string)
		));
	}

	private static SlotDisplay itemDisplay(Item item) {
		return new SlotDisplay.ItemSlotDisplay(item);
	}

	/** #minecraft:planks 里的全部木板，含模组木板；配方书里会轮换展示。 */
	private static SlotDisplay planksDisplay() {
		List<SlotDisplay> displays = planksTagItems().stream()
				.<SlotDisplay>map(SlotDisplay.ItemSlotDisplay::new)
				.toList();
		return new SlotDisplay.Composite(displays);
	}

	private static List<Item> planksTagItems() {
		return StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS).spliterator(), false)
				.map(Holder::value)
				.toList();
	}

	private static boolean isString(ItemStack stack) {
		return stack.getItem() == Items.STRING;
	}

	private static boolean isPlanks(ItemStack stack) {
		return !stack.isEmpty() && stack.typeHolder().is(ItemTags.PLANKS);
	}
}
