# 更好的物品（stringgen）

**简体中文** | [English](README_en.md)

Minecraft **26.3** Fabric 模组，一把梭的小工具合集：刷线机、自动喂食、自动冶炼、磁铁、饰品栏、护符与主动道具，并对 Curios / 动态光源 / 原版附魔做了软兼容。

## 功能

### 机器与附魔
- **高速自动刷线机**：原版工作台改像素外观的方块，每 20 tick 产出 10 根线，内置 10 格仓库，可向上推入容器。
- **自动喂食**：头盔附魔，饱食度未满时自动吃背包食物（可配置耐久消耗、有害效果黑名单，指令可改）。
- **自动冶炼 / 烧烤**：镐/锹/斧/剪刀类工具附魔，方块掉落直接产出熔炼物并掉落经验球，与时运叠加。
- **磁铁**：仅原版指南针可附魔；佩戴后 5 格内掉落物自动吸附（装备栏 / 饰品栏 / Curios 槽均生效）。
- **虚空漂浮**：掉落物免疫火焰、岩浆、仙人掌销毁。
- **安全**：鞘翅飞行时摔落/撞墙伤害每级降低 12%。

### 饰品栏
- 1–8 格可动态调整（`/stringgen accessories <1-8>`），持久化、死亡掉落、跨维度共享。
- 背包左侧「饰」按钮或 G 键打开；Shift 在背包与饰品栏间互转。
- 准入：饰品标签 / 光源标签 / 磁铁指南针 / 模组武器护甲自动排除。

### 护符（被动，佩戴即生效）
疾行（+10% 移速）、再生、夜视、抗性提升 II、水下呼吸、抗火、跳跃提升 II、急迫 II。
统一金环徽章图标，配方为 8 金锭 + 中央材料。

### 主动道具（鼠标互动）
- **治疗护符**：右键恢复 4 颗心（30s CD）
- **净化护符**：右键清除有害效果（30s CD）
- **归途护符**：右键传送回世界出生点（60s CD）
- **共振护符**：左键一次连锁挖 9 格同种方块（3s CD）
- **烈焰符 / 霜雪符**：右键投掷小火球 / 雪球
- **巨力护手 +3 攻击、磐岩护手 +4 护甲**（饰品栏 / 手持 / Curios 槽均生效）

## 兼容
- **Curios（Fabric 17.x）**：饰品可进 Curios 槽；护符效果、磁铁、光源、原版装备属性、不死图腾联动；
  启动时把原生 `curios:attribute_modifiers` 写入速度护符与护手；`/stringgen curioembed|curioextract` 可强制嵌入/取回任意物品。
- **LambDynamicLights**：饰品栏与 Curios 槽里的火把/灯笼等发光物品产生动态光。
- **Advanced Netherite**：补齐原版附魔标签与 `ENCHANTABLE` 组件，工具/护甲可正常附魔、附魔书可用。
- **通用模组附魔兼容**：缺 `ENCHANTABLE` 组件的模组工具/武器/护甲视为可附魔，并放行 `Enchantment#canEnchant`。
- **Iris / chunksfadein**：去除 chunksfadein 与 Iris 1.12 冲突的 mixin 配置。
- **Tweakeroo 满亮**：gamma 存档编码夹取 0–1，内存覆写值保留，不再刷保存报错。

## 指令
`/stringgen help` 查看全部。查看类免 OP；修改类需权限 2。

## 构建
- JDK 25，Gradle 9.8.2（本仓库不含 wrapper，可用本机 gradle 或自行生成 wrapper）
- `gradle clean build`，产物 `build/libs/stringgen-1.0.0.jar`
- 依赖：Fabric Loader 0.20.1、Fabric API 0.167.0+26.3

## 说明
- 服务端逻辑与数值以 `HANDOVER.md` 为准（含 26.3 API 坑与兼容记录）。
- 贴图由 `tools/generate_textures.py`、`tools/generate_extra.py` 生成（Pillow）。
- 投稿文案见 `MODRINTH.md`（中英双语）。
