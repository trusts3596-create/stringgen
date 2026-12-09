# stringgen 交接文档（新窗口从这里续作）

> 需求文档：`<需求文档>`（下文简称“md”）
> 工程目录：`<工程目录>`
> 游戏实例：`<实例目录>`（mods 在该目录下）
> 交接时间：2026-12-07，游戏已关闭，可直接替换 mods 内 jar

---

## 0. 一句话状态

md 的全部需求已实现并通过 `clean build` 与服务端冒烟（Mixin 注入、数据包标签、
附魔 JSON 均无报错）：**2 格饰品栏（持久化/死亡掉落/同步/G 键 GUI/Shift 转移/
准入与动态移除）、磁铁与安全附魔、2 个测试饰品、FTB Ultimine 软兼容、
LambDynamicLights 饰品光源**。jar 已装进实例 `mods`，待进游戏做交互验收（第 7 节）。

---

## 1. 环境与构建（已锁定，勿改）

- Minecraft **26.3**（没有 1.26.3；该版本号不存在）、Fabric Loader **0.20.1**、
  Fabric API **0.167.0+26.3**、Loom **1.19.6**、**官方 Mojang 映射**（26.x 无 Yarn）。
- `gradle.properties` 已写死：
  `org.gradle.java.home=C:/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot`
- 机器上另有 Java 17 / 27，**禁止使用**；已用「不设 JAVA_HOME 的 clean build」验证锁定生效。
- 没有 gradle wrapper。Gradle 9.8.2 已解压在 `beta/.scratch/gradle-9.8.2`
  （若丢失，从华为镜像重下：`https://mirrors.huaweicloud.com/gradle/gradle-9.8.2-bin.zip`；
  GitHub 直连会 reset，不要用）。
- 构建命令：

```bat
cd /d <工程目录>
.scratch\gradle-9.8.2\bin\gradle.bat --no-daemon --console=plain clean build
```

- 产物：`build/libs/stringgen-1.0.0.jar`；分发副本 `dist/stringgen-1.0.0+mc26.3.jar`；
  安装到实例 `mods\stringgen-1.0.0+mc26.3.jar`。
- 当前分发 jar SHA-256：`0d65da43f26ce24f9d3f9b37c660a2a5eb05573ef5933664de0ad64c77ca9f6b`
  （含 8 被动护符 + 8 主动道具/工具、工作台改像素的刷线机方块、Curios 17.0.2 反射桥接
  + `/stringgen curios` 诊断指令、Curios 发光物品的动态光源支持）。

### Curios Fabric 端口兼容（已对接 curios-fabric 17.0.2+26.3-fabric.1）
- 实测端口 API 与旧版不同：`ICuriosItemHandler#getEquippedCurios()` 返回的是
  Fabric Transfer `Storage<ItemVariant>`，槽位数据在 `getCurios()` 的
  `Map<String, ICurioStacksHandler>` → `getStacks()` → `getSlots()/getStackInSlot(i)`。
  `compat/CuriosAccessories` 已按此主路径实现，并保留 Storage 迭代兜底，仍为纯反射。
- Curios 17 只在 Curios 槽应用自己的 `curios:attributes`，不应用原版 `ATTRIBUTE_MODIFIERS`；
  因此 `AccessoryAttributes` 额外收集 Curios 物品的原版属性/附魔 ANY 修饰符（按 ID 去重），
  保证巨力护手(+3 攻击)/磐岩护手(+4 护甲) 放进 Curios 槽也生效，且与自带饰品栏同时佩戴不双挂。
- **准入根因（已修）**：Curios 17 的 `curios:tag` 校验器只认通用标签 `#curios:curio`，
  不读按槽位的 `curios:charm`。已补 `data/curios/tags/item/curio.json`
  （`#stringgen:accessories` + `#stringgen:accessory_lights`）。
- **原生属性（已修）**：`compat/CuriosItemComponents` 在注册时反射写入
  `curios:attribute_modifiers`（带 tooltip）：速度护符 +10% 移速、巨力护手 +3 攻击、
  磐岩护手 +4 护甲。放入 Curios 槽由 Curios 原生应用；本模组的补挂会跳过已带该组件的物品，
  避免 +10%→+20% / +3→+6 双算。启动自检 `Curios 原生属性自检: 通过`（SERVER_STARTING 阶段）。
  （不能在 mod init 里 new ItemStack —— 会 `Components not bound yet`。）
- **原版物品联动（新增）**：
  - 不死图腾放 Curios 槽也生效（`TotemCuriosMixin` 注入 `checkTotemDeathProtection`，
    消耗槽内图腾并套用原版吸收/再生/抗火效果与音效）；
  - Curios 槽内原版装备的 `ATTRIBUTE_MODIFIERS` 不再限 ANY 组（`collectAll`），
    剑/镐等放进去属性也生效；带 `curios:attribute_modifiers` 的仍交给 Curios，不双算；
  - `#curios:curio` 补入图腾/指南针/追溯指针/时钟/望远镜，未安装本模组也能正常佩戴。
- **高级下界合金附魔兼容（新增）**：该模组工具类物品没写原版 `ENCHANTABLE` 组件，
  且未加入原版附魔标签，导致附魔书/附魔台无效。已补：
  ① `CompassMagnetMixin` 对 `advancednetherite:*_{sword,axe,pickaxe,shovel,hoe,spear}`
  补 `Enchantable(15)`；
  ② 12 个原版物品标签（`data/minecraft/tags/item/enchantable/*`）并入其全部工具与护甲
  （mining/mining_loot/sharp_weapon/melee_weapon/fire_aspect/sweeping/lunge/durability/
  head|chest|leg|foot_armor）。灵魂疾行 supported=foot_armor、经验修补 supported=durability，
  随上述标签自动覆盖，无需单独文件。
- **通用模组附魔兼容（新增）**：`compat/EnchantCompat` + `EnchantmentCompatMixin`：
  任何**非原版命名空间**、缺 `ENCHANTABLE` 组件、且带 TOOL/WEAPON/EQUIPPABLE 的物品，
  视为可附魔（值 15），并让 `Enchantment.canEnchant` 对其放行；已带组件的物品不介入。
- **饰品栏属性扩展**：自家饰品栏也按“全槽组”收集装备属性（放剑/盔甲属性生效）；
  若同 ID 修饰符已由真实装备/Curios 永久挂上则跳过，避免翻倍，也不会在换饰品时误删它们。
- **联动指令（新增）**：
  - `/stringgen curioembed <槽位> [序号]`：把手持物品**绕过准入校验**直接写入 Curios 槽
    （`setEquippedCurio` 反射；原格物品退回背包；序号越界/槽位不存在会提示）；
  - `/stringgen curioextract <槽位> <序号>`：把槽内物品取回背包。
- 已接入：Curios 槽位里的本模组护符触发效果；磁铁附魔指南针在 Curios 槽也吸附；
  `#curios:curio` 已并入饰品白名单；`data/curios/tags/item/charm.json`（8 个护符）
  对应端口 charm 槽的 `curios:tag` 校验器。
- 服务端冒烟（runServer + Curios）：`Curios API (Fabric) initialized`、
  `Loaded 11 curio slots`、`stringgen 检测到 Curios：槽位读取已绑定`，无报错。
- 客户端动态光源（LambDynamicLights 软兼容）：`AccessoryLightHelper.curiosLuminance(player)`
  读取 Curios 槽位物品的 LDL 亮度（反射其 ItemLightSourceManager，失败退化为方块光级），
  按“玩家 + tickCount”缓存，避免每帧遍历；客户端 Mixin 取自带饰品栏与 Curios 的较大值。
  因此原版火把/灯笼/萤石等放进 Curios 槽也会发光。`#stringgen:accessory_lights` 已补到 22 项
  （青蛙灯、发光浆果、紫水晶簇、发光地衣等），并整体并入 `curios:charm` 标签，
  Curios 的 charm 槽可直接佩戴这些光源物品。
- Curios 通用槽扩展：`data/stringgen/curios/slots/generic_extra.json`（size 2，无校验器，
  绑定 `#curios:player_like`，复用 curio 槽图标）。实测槽类型 11 → 12。
  指令：`/stringgen curioslots` 查看当前格数，`/stringgen curioslots <0-8>` 设置（OP；
  通过 Curios 的 `IDynamicStackHandler.grow/shrink` 反射调整，缩容前检查物品；
  Curios 自带的 `/curios add|set` 也可用）。
  属性组件：`/stringgen curioattr <属性ID> <数值> [槽位ID]`（OP，写入手持物品的 `curios:attribute_modifiers`；
  实现见 `compat/CuriosAttributes`，反射 Builder 并与已有条目合并；26.3 属性 ID 形如 `minecraft:attack_damage`）。
  游戏内验收（无法自动化 GUI 部分）：`/stringgen curios` 查看桥接与已读物品；
  ① 8 个护符逐个放入 Curios charm 槽 → 效果出现、取出消失；② 指南针(磁铁)放 Curios → 5 格吸附；
  ③ 两套槽位同时戴同类护符 → 不叠加；④ 巨力/磐岩护手放 Curios → 属性面板数值变化；
  ⑤ 增删后日志无异常、关服无 Curios 数据丢失。
- 汉化补充：`resourcepacks/stringgen-zh_cn-supplement.zip`，已写进 options.txt 启用。
  现覆盖 22 个命名空间、676 条：sodium / smoothboot / schematicpreview / netherite_plus / ecs /
  chunksfadein / chatanimation / balm / forgeconfigapiport / ftblibrary / iris / sodium-extra /
  stackplus / inventoryprofilesnext / trashslot / notenoughcrashes / betterbiomeblend /
  toms_storage / jade / nochatreports / enchantinginfuser / xray。
  仍由在线汉化包负责的大项：jei、collective、xaeroworldmap/xaerominimap、enchdesc、elytratrails。
- [x] Elytra Trails 1.6.10 在 26.3 反复崩溃（`TrailManager.gatherEntityTrails` 用
      Int2ObjectOpenHashMap 越界，12-08 一小时内两次 Render Frame 崩溃；`useOldRenderer=ALWAYS`
      无效，Modrinth 无 26.3 新版），已改为 `.disabled`。属模组在 26.3 提取阶段的多线程 bug。
- 服务端冒烟测试：`gradle runServer`（Loom 已配 `runs.server.runDir = "run"`；
  需先 `run/eula.txt`；验证进世界/数据包报错用）。

---

## 2. 已完成功能（勿重写）

| 功能 | 关键文件 | 说明 |
|---|---|---|
| 刷线机方块/10 格仓库/产线/漏斗/推箱/GUI | `block/`, `screen/`, `inventory/` | 26.3 容器/菜单/渲染已跑通 |
| 特殊工作台配方（返铁桶）+ 配方书 + JEI | `recipe/StringGeneratorRecipe.java` + `data/stringgen/recipe/string_generator.json` | 自定义 `CustomRecipe`，`display()`/`placementInfo()`/`isSpecial=false` 已实现 |
| 配方同步（JEI 能看到） | `StringGeneratorMod.onInitialize` → `RecipeSynchronization.synchronizeRecipeSerializer` | 少了这行客户端收不到配方 |
| 自动冶炼（时运/经验） | `mixin/BlockDropSmeltMixin.java` | 注入 `Block.getDrops(...ItemInstance tool)` RETURN；按 `RecipeType.SMELTING` 动态匹配；XP=配方 `experience()`×数量（铁0.7/金1.0/铜0.7）小数累计，**满 1 点在方块位置掉落经验球**（不再静默加到经验条） |
| 自动喂食（无冷却） | `feeding/AutoFeedingHandler.java` | `ServerTickEvents.END_SERVER_TICK`；饿就吃；跳过 `USE_REMAINDER` 食物与有害效果；**禁止调用 `Inventory.placeItemBackInInventory`** |
| 烧烤附魔（长矛） | `data/stringgen/enchantment/roasting.json` + 复用同一 mixin | 支持 `#minecraft:spears`；已进 `#stringgen:smelts_block_loot` |
| 指令配置 | `command/StringGenCommands.java`, `config/StringGenConfig.java` | `/stringgen autofeed ...`、`reload`；写 `config/stringgen.json`；查看类全员可用，修改类需 OP |
| 饰品栏（1-8 格，默认 2） | `accessory/`, `menu/`, `net/`, `mixin/PlayerAccessoryMixin` | UUID 存储 + `StringGenAccessories` NBT；`/stringgen accessories <1-8>` 或 config `accessorySlots`；槽位横向排列、槽框动态绘制；缩容前检查占用，溢出物暂存并退回背包/掉落；AFTER_DEATH/COPY_FROM/同步均已按动态数量处理 |
| 磁铁附魔（指南针专属） | `data/stringgen/enchantment/magnet.json` + `mixin/CompassMagnetMixin` + `accessory/MagnetHandler` | `supported_items/primary_items = minecraft:compass`；Mixin 给指南针注入 `ENCHANTABLE=10`，原版/模组附魔台与铁砧可附；佩戴（饰品槽/装备/手持）时吸引 5 格内掉落物，原版 `playerTouch` 入包；其它物品即使有磁铁也不生效 |
| 安全附魔 | `data/stringgen/enchantment/safety.json` + `mixin/LivingEntitySafetyMixin` | 鞘翅、最高 3 级；摔落/撞墙 12%/级 减伤 |
| 测试饰品 | `accessory/TestAccessories.java` + 配方/语言/贴图 | 疾行护符（+10% 移速 transient）、再生护符（每 40 tick 刷新再生 I） |

附魔现状：`auto_smelt`（镐/斧/铲/锄，`#enchantable/mining_loot`）、`auto_feeding`（头盔）、
`roasting`（长矛）。全部在 `#minecraft:non_treasure`（附魔台可出书），模组附魔台同样可见。

---

## 3. 本会话踩过的坑（务必避免重演）

1. **StackPlus（堆叠上限=1000）+ `placeItemBackInInventory` = 服务端线程 100% CPU 卡死**
   （玩家能走、不能挖/指令无效/区块不加载）。jstack 证据：
   `placeItemBackInInventory → Container.getMaxStackSize → StackPlus.getStackVariantKey → PatchedDataComponentMap.toString`。
   任何“把物品塞回背包”的代码都不要用；需要归还时直接 `player.drop(stack, false, Prediction.SERVER_ONLY)`
   或写入已知空槽 `inventory.setItem(slot, stack)`。
2. **`StreamCodec.unit(...)` 编码时会 `equals` 校验**，数据包加载出的实例 ≠ 单例 → 抛
   `IllegalStateException: Can't encode ...` → `fabric:recipe_sync` 掉线。自定义配方必须用
   真正的 `MapCodec` + `StreamCodec.composite`（见 `StringGeneratorRecipe`）。
3. **JEI 依赖 Fabric 配方同步**（1.21.2+ 原版不再同步全部配方）；自定义序列化器必须
   `RecipeSynchronization.synchronizeRecipeSerializer(...)`。
4. **`MenuType` 构造器与 `MenuScreens.register` 在 26.3 是私有的**，但 Fabric API 的
   `fabric-menu-api-v1.classtweaker` 已放宽；直接 `new MenuType<>(...)` / `MenuScreens.register(...)` 可编译。
5. 26.3 无 `DeferredRegister`（NeoForge），无 Yarn；实体/方块 NBT 用 `ValueInput/ValueOutput`。
6. 26.3 食物效果在 `Consumable` 组件，不在 `FoodProperties`；`ItemStack.finishUsingItem(...)`
   只应用效果并返回容器物，**不会自己扣数量**。
7. `Block.getDrops(BlockState, ServerLevel, BlockPos, BlockEntity, Entity, ItemInstance)` 是
   mixin 的正确目标；玩家挖掘路径 `dropResources(..., Entity, ItemStack)` 会传工具。
8. 日志里 `jeresources` 的 `Missing registry: minecraft:trade_set`、`ftblibrary` 的 JEI 入口点
   缺失都属于目标整合包的既有兼容问题，与本模组无关；EnchantmentDescriptions 需要
   `enchantment.<id>.desc` 语言键（已补）。
9. **物品标签里引用不存在的 `#c:torches` 会让整个标签加载失败**（数据包报
   `Couldn't load tag ... missing references`，随后 `#stringgen:accessory_lights` 整条失效）。
   兼容标签必须写成 `{"id": "#c:torches", "required": false}`。
10. 26.3 细节：`GameRules` 在 `net.minecraft.world.level.gamerules`、`DamageTypeTags`
    在 `net.minecraft.tags`、当前界面在 `Minecraft.gui.screen()`、按键类型枚举叫
    `InputConstants.Type.KEYBOARD`（无 KEYSYM）、客户端编译类路径不含 lwjgl（G 键用键码 71）。
11. 启动时 `Class.forName("net.minecraft.world.entity.player.Player", false, ...)` 强制加载
    Player，可让饰品 Mixin 在服务器启动阶段就完成注入校验，避免等到进世界才炸。
12. 26.3 物品被火焰/岩浆/仙人掌销毁统一走 `ItemEntity.hurtServer(ServerLevel,DamageSource,float)`
    （`final`，但可 Mixin HEAD 取消）；末影合金的「虚空漂浮」只处理掉进虚空，不含这些伤害源。
13. 附魔注册表很严格：标签里直接引用不存在的附魔 ID 会变成 unbound，导致
    `Registry loading errors` 并无法 freeze；外部附魔必须写成
    `{"id": "modid:ench", "required": false}`。
14. 跨模组识别用组件而非只看原版标签：`DataComponents.EQUIPPABLE`（盔甲槽 -> 盔甲）、
    `WEAPON/PIERCING_WEAPON/KINETIC_WEAPON`（武器）；工具只有 `TOOL` 组件，仍可作饰品。
    属性兼容：`ItemAttributeModifiers.modifiers()` 取 `slot==ANY` + `EnchantmentHelper.forEachModifier(stack, ANY, ...)`，
    以 transient 修饰符挂/摘。
15. `ItemStack.has/get` 是 `DataComponentHolder` 的**默认方法**，ItemStack 未覆写；
    要让指南针“可附魔”，必须注入 `DataComponentHolder` 接口（`@Mixin` 接口 + private
    handler），不能注入 ItemStack。mixin 里 `this` 需 `((Object) this) instanceof ItemStack`。
16. LDL 4.13 的玩家亮度入口是静态 `LambDynLights.getLivingEntityLuminanceFromItems(LivingEntity)`
    （只统计装备槽 + Trinkets 兼容层）。软兼容做法：独立 `stringgen-ldl.mixins.json`
    （`required:false`，`environment:client`）+ `@Mixin(targets="...")` 字符串目标 +
    反射 `itemLightSourceManager().getLuminance(stack,false)`，零编译依赖。

---

## 4. 26.3 已验证 API 速查（md 后续要用）

### 网络
- payload 注册（**注意方法名不是 playS2C/playC2S**）：
  `PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)`、
  `PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC)`
- 服务端：`ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, ctx) -> { ctx.server().execute(...); })`；
  `ctx.player()`；发送 `ServerPlayNetworking.send(player, payload)`
- 客户端：`ClientPlayNetworking.registerGlobalReceiver(TYPE, (payload, ctx) -> ...)`；
  `ClientPlayNetworking.send(payload)`
- `CustomPacketPayload`：`record X(...) implements CustomPacketPayload`，
  `static final Type<X> TYPE = new Type<>(Identifier.fromNamespaceAndPath("stringgen", "..."));`
- 物品列表编解码现成常量：
  `ItemStack.OPTIONAL_LIST_STREAM_CODEC`（`StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>>`）
  另有 `ItemStack.OPTIONAL_STREAM_CODEC`、`STREAM_CODEC`。

### 玩家持久化 / 事件
- `Player` 有 **protected** `addAdditionalSaveData(ValueOutput)`、
  `readAdditionalSaveData(ValueInput)` → Mixin `@Inject(at=TAIL)` 存 2 个饰品槽。
- 用 UUID 作存储键即可天然跨重生/跨维度（UUID 不变），无需搬数据。
- `ServerLivingEntityEvents.AFTER_DEATH` → `void afterDeath(LivingEntity, DamageSource)`
  （用于死亡掉落；`keepInventory` = `level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)`）。
- `ServerPlayerEvents.COPY_FROM` → `void copyFromPlayer(ServerPlayer old, ServerPlayer new, boolean alive)`；
  `ServerPlayerEvents.JOIN` → `void onJoin(ServerPlayer)`（用于登录时下发同步包）。

### 按键 / 界面
- 模块已改名：`net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper`
  → `KeyMappingHelper.registerKeyMapping(KeyMapping)`。
- 26.3 的 `KeyMapping` 构造器：
  `new KeyMapping(String name, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category category)`；
  Category 用 `KeyMapping.Category.register(Identifier)` 创建；读取用 `consumeClick()`。
- `MenuType`：`new MenuType<>(AccessoryScreenHandler::new, FeatureFlags.VANILLA_SET)`；
  客户端 `MenuScreens.register(TYPE, AccessoryScreen::new)`。
- 自定义界面参考现有 `StringGeneratorScreen`（`extractRenderState` + `extractBackground` + `blit`）。

### 战斗 / 属性 / 标签
- `LivingEntity.actuallyHurt(ServerLevel, DamageSource, float)`（protected）→
  `@ModifyVariable(method="actuallyHurt", at=@At("HEAD"), argsOnly=true)` 缩放 float。
- 摔落：`DamageTypeTags.IS_FALL`；撞墙：`DamageTypes.FLY_INTO_WALL`（`source.is(ResourceKey)`）。
- `EquipmentSlotGroup.ANY` 可用于附魔 `slots`（“任意槽”语义）。
- `AttributeModifier(Identifier, double, AttributeModifier.Operation)`；
  `AttributeInstance.addOrUpdateTransientModifier(...)` / `removeModifier(Identifier)`；
  `Attributes.MOVEMENT_SPEED`。
- 标签：`#minecraft:swords`、`#minecraft:axes`、`#minecraft:enchantable/bow|crossbow|trident|mace`、
  `#minecraft:enchantable/armor`（**不含鞘翅**）、`#minecraft:spears`、`minecraft:elytra`；
  Fabric 约定标签 `#c:torches`、`#c:lanterns` 可用。
- 附魔等级读取沿用现有写法：遍历 `stack.getEnchantments().keySet()` + `Holder.is(TagKey)`。

---

## 5. md 需求清单与状态

- [x] Java 25 锁定（gradle.properties + clean build 验证）
- [x] 复用现有工程、不引 Curios
- [x] 自动冶炼 + 动态配方 + 经验/时运（FTB Ultimine 待实测，见 §7）
- [x] 烧烤附魔（长矛，md 之外的追加需求）
- [x] **2 格饰品栏**（持久化、死亡/keepInventory、跨维度、网络同步、G 键 GUI、Shift 转移）
- [x] **磁铁附魔**（任意非武器/非盔甲物品可佩戴）
- [x] **安全附魔**（鞘翅专属，摔落/撞墙减伤）
- [x] 发光物品准入（火把/灯笼 + `c:torches`/`c:lanterns` + 自定义标签）
- [x] 动态移除保护（失去资格自动退回背包/掉落）
- [x] 2 个测试饰品（属性型 + Tick 型）+ 配方/语言
- [x] FTB Ultimine 软兼容（确认走 `destroyBlock → playerDestroy → dropResources(工具)`；`smeltResult` 加同物品防递归）
- [x] LambDynamicLights 软兼容（可选客户端 Mixin 注入 `LambDynLights.getLivingEntityLuminanceFromItems`，
      反射读取其物品亮度表；饰品栏光源已真正生效，未安装时配置不加载）
- [x] 末影合金「虚空漂浮」扩展（`mixin/ItemEntityVoidFloatingMixin`：带该附魔的掉落物不被火焰/岩浆/仙人掌销毁）
- [x] 兼容修复：`InfuserDivisionMixin`（Enchanting Infuser 单附魔集合 max-min=0 零除；
      `stringgen-infuser.mixins.json` required:false）、`FireworkRocketSaveMixin`
      （StackPlus 1000 堆叠烟花在实体存档时 count>99 序列化失败，保存前夹到 99）
- [x] 背包界面左侧“饰”按钮（Fabric ScreenEvents + 反射加组件，失败仅丢按钮）；
      模组附魔扫描并入 `#stringgen:magnet`（enderitemod:void_floating、indestructible:indestructible）；
      `#curios:curio`/`#curios:curios` 物品标签并入饰品准入
- [x] 跨模组兼容（准入：`EQUIPPABLE 盔甲槽`/`WEAPON/PIERCING/KINETIC_WEAPON` 组件 +
      `#c:tools/melee_weapon|ranged_weapon|trident|mace`、`#c:armors` 可选标签；
      属性：饰品物品 `ATTRIBUTE_MODIFIERS(slot=ANY)` 与附魔 `attributes` 效果生效，
      见 `accessory/AccessoryAttributes`）
- [x] 服务端冒烟（`gradle runServer`：Mixin/数据包/附魔均无报错）
- [x] 性能：饰品栏改为变化驱动（`AccessoryAttributes.unchanged` 比较 ItemStack 引用，
      内容没变就跳过标签校验与属性重算；修饰符对象按数值复用，避免原版
      `addOrUpdateTransientModifier` 的引用比较失败导致每 tick 广播属性包；
      新 ServerPlayer 对象时整体重挂）。客户端饰品亮度按同步列表缓存，不再每帧反射。
      **注意：Mixin 类运行时不会加载，普通代码不能引用 Mixin 类；普通类也绝不能放在
      `mixin` 包下**（会被 Mixin 子系统拒绝转换而崩服，12-08 09:36 实际发生）。
      经验小数账本已移到 `util/PendingExperience`，启动时用 `Class.forName` 强制加载验证。
      玩家退出时清理。
- [x] 整合包调整：`simulationDistance 12→8`；Tweakeroo `gammaOverrideValue 16→1`
      （26.x 亮度范围 0–1，16 会导致每次保存 options 都报 `Error saving option 亮度`）；
      新增 BadOptimizations 3.0.1、Ksyxis 1.4.6、Sodium Extra 0.9.7。实例由 PCL 强制使用 JDK 27 运行（未改动）。
- [x] gamma 覆写（Tweakeroo 满亮）：26.3 的 gamma 选项编码为 `Codec.doubleRange(0,1)`，
  内存写 16 画面能亮但保存 options 报错且 gamma 行丢失。已加客户端 Mixin
  `OptionInstanceGammaMixin`（stringgen-client.mixins.json，required:false）：只对 gamma
  换用“编码/解码夹 0-1”的 Codec，内存保留覆写值、文件始终合法。Tweakeroo 配置已改为
  `TweakToggles.tweakGammaOverride=true`、`Generic.gammaOverrideValue=16.0`。
  验收：开游戏直接满亮；改任意设置保存，日志无 `Error saving option 亮度`。
- [x] 漏斗批量搬运（`mixin/HopperBatchMixin` + `hopperTransferBatch` 配置/指令）：
  重写 `HopperBlockEntity.tryTakeInItemFromSlot` 整段逻辑，抽取 min(配置, 最大堆叠, 源数量)
  个并按实际搬运量扣源（原版“部分装入时还原源数量”的写法直接放大 removeItem 会复制物品）。
  漏斗矿车共用同一逻辑；默认 64 个/次，`/stringgen hopper [1-1024]` 可调。
  推入侧（漏斗→容器）与投掷器本来就是整栈/按容量，不受 64 限制；发射器仍按原版每次 1 个。
- [x] Netherite Plus 联动注入（`compat/NetheritePlusCompat`）：SERVER_STARTING 反射写
  `NetheritePlusMod.CONFIG.damage/durability`（弓 2.25 / 弩 3.375 / 三叉戟 1.15，
  耐久 442/535/497/74/386/288/274），并同步 `config/netherite_plus/config.toml`
  （首次备份 `.stringgen.bak`，重启后对新生成物品生效）。另给 `netherite_bow/crossbow/trident`
  补 `ENCHANTABLE` 与 `#minecraft:enchantable/bow|crossbow|trident|durability` 标签。
- [x] 光影：Iris 1.12.3 与 chunksfadein 3.0.29 的冲突点在 chunksfadein 的 `chunksfadein_iris.mixins.json`
      （`JcppProcessorMixin` handler 是旧签名，1.12.3 目标方法多了 `RealtimeSettings` 参数，
      改方法选择器无法修复已编译的 handler）。**最终方案：从 chunksfadein 的 `fabric.mod.json`
      只移除该 iris mixin 配置项（保留 mc/sodium/dh 三个），Iris 1.12.3 保持启用，光影正常加载**；
      代价仅是新版 Iris 下的“区块淡入动画”可能不生效，不影响着色器编译。
      备份：`.bak` 原版、`.patched` 失败补丁版。Iris 1.11.7 仍 `.disabled`（备用组合）。

---

## 6. 下一步实施计划（建议顺序）

### 6.1 饰品数据与规则（先做，纯服务端）
新建：
- `accessory/AccessoryInventory.java`：`Container`，2 槽 `NonNullList`，`setChanged` 回调；
  `AccessoryInventory.get(ServerPlayer)` 由 UUID Map 持有。
- `accessory/AccessoryRules.java`：`canPlace(ItemStack)` =
  `#stringgen:accessories` 标签 **或** `#stringgen:accessory_lights` **或**
  （`#stringgen:magnet` 附魔等级>0 且 非武器 且 非盔甲）；
  武器/盔甲用我们自己的组合标签文件（避免硬编码）：
  - `data/stringgen/tags/item/accessory_weapons.json` =
    `#minecraft:swords`、`#minecraft:axes`、`#minecraft:enchantable/bow|crossbow|trident|mace`、`#minecraft:spears`
  - `data/stringgen/tags/item/accessory_armor.json` = `#minecraft:enchantable/armor`、`minecraft:elytra`
- `mixin/PlayerAccessoryMixin.java`：Player 读写 NBT（`ContainerHelper.saveAllItems/loadAllItems`，
  键名如 `"StringGenAccessories"`），mixin 配置追加到 `stringgen.mixins.json`。
- 注册 `ServerLivingEntityEvents.AFTER_DEATH`：未开 keepInventory 时把 2 槽物品
  `player.drop(..., Prediction.SERVER_ONLY)` 并清空；COPY_FROM 兜底（alive=false 时按规则保留/清空）。

### 6.2 网络同步
- `net/AccessorySyncPayload.java`（S2C，2 槽物品；用 `ItemStack.OPTIONAL_LIST_STREAM_CODEC`）
- `net/OpenAccessoryPayload.java`（C2S，空包）
- `AccessoryNetworking.register()`：注册两个 payload + C2S 处理器（`player.openMenu(...)`）；
  在 `ServerPlayerEvents.JOIN` 与槽位变化时 `AccessoryNetworking.sync(player)`。
- 客户端接收后存 `ClientAccessoryCache`（可选，用于后续 HUD/动态光源）。

### 6.3 GUI 与快捷键
- `menu/AccessoryScreenHandler.java`：2 个 `AccessorySlot`（`mayPlace = AccessoryRules::canPlace`），
  玩家背包 `addStandardInventorySlots(inv, 8, 84)`；`quickMoveStack`：
  饰品→背包；背包→饰品（Shift 左键）。
- `menu/ModMenus.java` 注册 `MenuType`（或直接放 `StringGeneratorMod`）。
- 客户端 `client/AccessoryClient.java`：`KeyMapping`（默认 G，Category 自建）+
  `ClientTickEvents.END_CLIENT_TICK` 检测 `consumeClick()` → `ClientPlayNetworking.send(OpenAccessoryPayload)`。
- `client/screen/AccessoryScreen.java`：176×166，2 个饰品槽（建议 (26,20)/(26,38)），
  贴图新生成 `assets/stringgen/textures/gui/accessory.png`（可复用
  `tools/generate_textures.py` 的绘图函数，新增一个生成函数）。
- `MenuScreens.register` 加在 `StringGeneratorClient.onInitializeClient` 内。

### 6.4 附魔
- `data/stringgen/enchantment/magnet.json`：
  `supported_items: "#minecraft:enchantable/durability"`（实用近似“任意可附魔物品”；
  火把等无耐久物品走发光规则），`slots: ["any"]`，max_level 1，non_treasure。
  `data/stringgen/tags/enchantment/magnet.json` 放入 `stringgen:magnet`。
- `data/stringgen/enchantment/safety.json`：`supported_items: "minecraft:elytra"`，
  `slots: ["chest"]`，max_level 3，non_treasure。
- `data/stringgen/tags/enchantment/safety.json`。
- `mixin/LivingEntitySafetyMixin.java`：`actuallyHurt` 缩放伤害：
  鞘翅槽带安全附魔且 `source` 为 `IS_FALL` 或 `FLY_INTO_WALL` 时
  `amount *= 1 - 0.12 * level`（与摔落保护同档 12%/级，最高 3 级）。
- 均补 `.desc` 语言键（EnchantmentDescriptions 依赖）。

### 6.5 测试饰品
- `accessory/TestAccessories.java` 注册两个 `Item`：
  - `test_speed_charm`：佩戴时 `Attributes.MOVEMENT_SPEED` +10%（transient modifier，UUID 固定）
  - `test_regen_charm`：佩戴时每 40 tick 刷新 Regeneration I
- 两者加入 `#stringgen:accessories`；合成表（现代 shaped JSON：key 直接字符串、
  result `{id,count}`）；中英 lang。
- 应用逻辑放在现有 `END_SERVER_TICK` 或新 `AccessoryTickHandler`。

### 6.6 软兼容
- FTB Ultimine：不引依赖；确认其批量破坏走 `Block.dropResources`（会带工具）→ 现有 mixin 覆盖；
  在 `smeltResult` 加保护：`if (result.getItem() == drop.getItem()) return null;`（防同物品自我转化/递归）。
- LambDynamicLights：模块未装时零报错；建议在 client 源集新建 `client/LambDynamicLightsCompat`，
  用 `FabricLoader.getInstance().isModLoaded("lambdynlights")` 保护；实际注册
  `DynamicLightHandlers` 需反射或 compileOnly，**若时间不足可先留日志占位并记录待办**。

---

## 7. 测试清单（新窗口完成后逐项跑）

1. `clean build` 必须通过。
2. 启动实例进世界：
   - G 键打开 2 格饰品界面；鼠标放入发光物品/磁铁附魔物品成功，放入剑/盔甲失败；
   - 背包与饰品槽 Shift 左键互转；关闭重开、退出重进、跨维度、死亡（keepInventory 开/关各一次）检查不丢不刷；
   - 拿走磁铁附魔后物品自动退回背包/掉落；
   - 长矛+烧烤收马铃薯 → 烤马铃薯；镐+自动冶炼挖铁矿 → 锭 + 经验；时运 3 数量随原矿翻倍；
   - 鞘翅+安全 3 级飞行撞墙/摔落伤害明显降低。
3. 检查日志无 `fabric:recipe_sync` 掉线、无 Mixin 注入失败、无 StackPlus 卡死。
4. 服务端冒烟：`gradle runServer`，确认 payload 注册/指令/附魔数据无报错。

---

## 8. 新窗口开场提示词（可直接复制）

> 读取 `<工程目录>/HANDOVER.md` 与 `<需求文档>`，
> 在 `<工程目录>` 继续开发：先做 2 格饰品栏（持久化/同步/GUI），
> 再做磁铁与安全附魔、测试饰品、软兼容；每阶段跑
> `gradle clean build`，
> 遵守 HANDOVER 第 3、4 节的约束与 API 速查，不要重写已完成模块。
