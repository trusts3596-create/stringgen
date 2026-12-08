# 更好的物品 / Better Items

> 刷线机 + 可扩容饰品栏 + 实用附魔 + 护符/主动道具 + 跨模组兼容修复
> A string farm, expandable accessory slots, practical enchantments, charms and active items, plus cross-mod compatibility fixes.

---

## 中文版

### 依赖与环境
- Minecraft **26.3**，Fabric Loader ≥ 0.20.1
- 前置依赖：**Fabric API** 0.167.0+26.3
- 客户端与服务端均可安装（服务端必需，客户端可选）

### 机器
**高速自动刷线机**：外观基于工作台贴图改绘的方块。每 20 tick 产出 10 根线，内置 10 格仓库，
可自动把产物推送到上方的容器。

### 附魔
- **自动喂食**（头盔）：饱食度未满时自动食用背包中的安全食物，耐久消耗与食物黑名单可配置。
- **自动冶炼 / 烧烤**（工具）：方块掉落直接产出熔炼结果并掉落经验球，可与时运叠加。
- **磁铁**（仅原版指南针）：佩戴后自动吸附周围 5 格掉落物。
- **虚空漂浮**：带该附魔的掉落物免疫火焰、岩浆、仙人掌销毁。
- **安全**：鞘翅飞行时的摔落与撞击伤害每级降低 12%。

### 饰品栏
1–8 格可动态调整，支持持久化、死亡掉落、跨维度共享。按 **G** 键或背包左侧“饰”按钮打开，
Shift 可在背包与饰品栏之间转移物品。

### 护符与主动道具
- **被动护符**：疾行（+10% 移动速度）、再生、夜视、抗性提升 II、水下呼吸、抗火、跳跃提升 II、急迫 II。
- **主动道具**：治疗护符（右键回 4 颗心）、净化护符（右键清除有害效果）、归途护符（右键传送回出生点）、
  共振护符（左键连锁挖掘最多 9 格同种方块）、烈焰符 / 霜雪符（右键投掷）、
  巨力护手（+3 攻击伤害）、磐岩护手（+4 护甲）。

### 指令
`/stringgen help` 查看全部功能。查看类指令免 OP，修改类需要权限 2。

### 模组兼容
- **Curios（Fabric 17.x）**：饰品可放入 Curios 槽；护符效果、磁铁、装备属性、不死图腾联动均生效；
  注册时写入 Curios 原生属性组件，额外提供通用槽位，并有 `/stringgen curioembed|curioextract` 强制嵌入/取回。
- **LambDynamicLights**：饰品栏与 Curios 槽中的火把、灯笼等光源物品产生动态光照。
- **Advanced Netherite**：补齐原版附魔标签与可附魔组件，其工具与护甲可正常使用附魔书与附魔台。
- **通用附魔兼容**：未声明可附魔组件的模组工具、武器、护甲会被视为可附魔。
- 修复 Iris 与 chunksfadein 的 mixin 冲突，以及 Tweakeroo 亮度覆写导致的设置保存报错。

### 源码与许可
GitHub：https://github.com/trusts3596-create/stringgen ｜ 许可证：MIT

---

## English

### Requirements
- Minecraft **26.3**, Fabric Loader ≥ 0.20.1
- Required: **Fabric API** 0.167.0+26.3
- Runs on client and server (server-side required, client optional)

### Machine
**High-Speed String Generator**: a block based on the vanilla crafting table texture with pixel
edits. Produces 10 string every 20 ticks, stores them in 10 internal slots and pushes output into
the container above.

### Enchantments
- **Auto Feeding** (helmet): eats safe food from your inventory until saturation is full;
  durability cost and a food blacklist are configurable.
- **Auto Smelting / Roasting** (tools): block drops come out already smelted and drop XP orbs;
  stacks with Fortune.
- **Magnet** (vanilla compass only): pulls item drops within 5 blocks into your inventory.
- **Void Floating**: enchanted drops are immune to fire, lava and cactus destruction.
- **Safety**: reduces fall and collision damage while gliding by 12% per level.

### Accessory Bar
1–8 slots, adjustable at runtime, persisted across death, respawn and dimension changes.
Open with **G** or the button on the left of the inventory screen; Shift-click moves items
between inventories.

### Charms and active items
- **Passive**: Swiftness (+10% speed), Regeneration, Night Vision, Resistance II, Water Breathing,
  Fire Resistance, Jump Boost II, Haste II.
- **Active**: Healing Charm, Purge Charm, Recall Charm (right-click), Resonance Charm (left-click
  chain mining up to 9 blocks), Ember Charm and Frost Charm (throwable), Might Gauntlet (+3 attack
  damage), Bulwark Gauntlet (+4 armor).

### Commands
`/stringgen help` lists everything. View commands need no OP; changes require permission level 2.

### Mod compatibility
- **Curios (Fabric 17.x)**: accessories can be worn in Curios slots; charm effects, magnet,
  equipment attributes and the Totem of Undying all work there. Native
  `curios:attribute_modifiers` are written at registration, an extra generic slot type is added,
  and `/stringgen curioembed|curioextract` force-places or retrieves items in any slot.
- **LambDynamicLights**: light sources in the accessory bar or Curios slots emit dynamic light.
- **Advanced Netherite**: adds the missing enchantability component and vanilla enchantable tags,
  so its tools and armor accept enchanted books and the enchanting table.
- **Generic enchanting compat**: modded tools, weapons and armor shipped without an `enchantable`
  component are treated as enchantable.
- Fixes the Iris / chunksfadein mixin conflict and the Tweakeroo gamma-override save error.

### Source and license
GitHub: https://github.com/trusts3596-create/stringgen ｜ License: MIT
