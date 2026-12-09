# 更好的物品（stringgen）

**简体中文** | [English](README_en.md)

![banner](docs/banner.jpg)

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-3fb950?style=flat-square)](https://minecraft.net)
[![Loader](https://img.shields.io/badge/Loader-Fabric-5b8dee?style=flat-square)](https://fabricmc.net)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v1.0.0-brightgreen?style=flat-square)](https://github.com/trusts3596-create/stringgen/releases/tag/v1.0.0)

> 刷线机、可扩容饰品栏、实用附魔与护符道具，并兼容 Curios 与动态光源的 Fabric 合集模组。

---

## 目录
- [自身物品](#自身物品)
- [联动](#联动)
- [拓展](#拓展)
- [修改与调整](#修改与调整)
- [指令](#指令)
- [构建](#构建)
- [相关文档](#相关文档)

---

## 自身物品

![items](docs/items.jpg)

### 机器
| 物品 | 说明 |
|---|---|
| 高速自动刷线机 | 工作台改像素外观的方块，每 20 tick 产出 10 根线，内置 10 格仓库，可自动把产物推入上方容器 |

### 被动护符（佩戴即生效）
| 护符 | 效果 |
|---|---|
| 疾行护符 | +10% 移动速度 |
| 再生护符 | 持续再生 I |
| 夜视护符 | 夜视（无闪烁刷新） |
| 抗性提升护符 | 抗性提升 II |
| 水下呼吸护符 | 水下呼吸 |
| 抗火护符 | 抗火 |
| 跳跃提升护符 | 跳跃提升 II |
| 急迫护符 | 急迫 II |

统一金环徽章图标，配方为 **8 金锭 + 中央材料**。

### 主动道具
| 道具 | 交互 | 效果 |
|---|---|---|
| 治疗护符 | 右键 | 恢复 4 颗心（30s 冷却） |
| 净化护符 | 右键 | 清除全部有害效果（30s 冷却） |
| 归途护符 | 右键 | 传送回世界出生点（60s 冷却） |
| 共振护符 | 左键 | 连锁挖掘最多 9 格同种方块（3s 冷却） |
| 烈焰符 | 右键投掷 | 发射小火球 |
| 霜雪符 | 右键投掷 | 投出雪球 |
| 巨力护手 | 被动 | +3 攻击伤害 |
| 磐岩护手 | 被动 | +4 护甲 |

护手属性在**饰品栏 / 手持 / Curios 槽**中均生效。

---

## 联动

- **Curios（Fabric 17.x）**
  - 饰品可直接放入 Curios 槽，槽位读取走 `getCurios()` → `getStacks()`；
  - 护符效果、磁铁、动态光源、原版装备属性、**不死图腾**在 Curios 槽中联动生效；
  - 注册时把原生 `curios:attribute_modifiers` 写入速度护符与护手，提示框可见；
  - 补上 `#curios:curio` 准入标签与 `curios:charm` 扩展标签。
- **LambDynamicLights**：饰品栏与 Curios 槽里的火把、灯笼、萤石等发光物品产生动态光（客户端 Mixin，未安装时不加载）。
- **Advanced Netherite**：补齐原版附魔标签与 `ENCHANTABLE` 组件，其工具/护甲可正常使用附魔书与附魔台。
- **Netherite Plus（下界合金拓展）**：启动时把弓/弩/三叉戟的伤害与耐久推荐值注入其 `CONFIG`，并同步 `config/netherite_plus/config.toml`（首次备份 `.stringgen.bak`，重启后对新建物品生效）；远程武器补齐可附魔组件与附魔标签。
- **附魔注入机**：修复单附魔集合的零除崩溃，指南针进注入机不再报错。

## 拓展

- **可扩容饰品栏**：`/stringgen accessories <1-8>` 动态调整，缩容前检查占用并退回物品。
- **Curios 通用槽位**：自带一个 `size 2` 的通用槽类型，可用 `/stringgen curioslots <0-8>` 实时调整。
- **任意物品嵌入**：`/stringgen curioembed <槽位> [序号]` 绕过准入直接放进 Curios 槽，`/stringgen curioextract` 取回；`/stringgen curioattr <属性> <数值> [槽位]` 给手持物品写 Curios 属性。
- **数据包可扩展**：饰品准入、光源、黑名单全部是标签（`#stringgen:accessories` 等），整合包可直接追加。
- **漏斗批量搬运**（适配 StackPlus 1000 堆叠）：`/stringgen hopper [1-1024]`，默认 64 个/次；漏斗与漏斗矿车从容器抽取时按批搬运，而不是原版 1 个/8 tick。
- **通用附魔兼容**：未声明 `ENCHANTABLE` 组件的模组工具/武器/护甲会被视为可附魔，并放行 `Enchantment#canEnchant`。

## 修改与调整

| 问题 | 处理 |
|---|---|
| StackPlus 1000 堆叠烟花实体存档序列化失败 | 保存前把数量夹到 99（`FireworkRocketSaveMixin`） |
| 附魔注入机单附魔集合零除 | `@Redirect` 分母 0 兜底为 1（可选 Mixin） |
| Iris 1.12 与 chunksfadein mixin 冲突 | 移除 chunksfadein 的 Iris 配置项，光影正常加载 |
| Tweakeroo 亮度覆写导致 options 保存报错 | 仅存档时把 gamma 夹到 0–1，内存保留覆写值 |
| 跨维度后饰品属性丢失 | 检测到新 `ServerPlayer` 时整体重挂 transient 修饰符 |

---

## 指令
| 指令 | 说明 |
|---|---|
| `/stringgen help` | 全部指令 |
| `/stringgen accessories [1-8]` | 查看/设置饰品槽数量 |
| `/stringgen autofeed …` | 自动喂食配置 |
| `/stringgen curios` | Curios 桥接状态与已读物品 |
| `/stringgen curioslots [0-8]` | Curios 通用槽格数 |
| `/stringgen curioattr <属性> <数值> [槽位]` | 给手持物品写 Curios 属性 |
| `/stringgen curioembed <槽位> [序号]` / `curioextract` | 强制嵌入 / 取回 Curios 槽物品 |

查看类免 OP；修改类需要权限 2。

## 构建
- JDK 25、Gradle 9.8.2（仓库不含 wrapper）
- `gradle clean build` → `build/libs/stringgen-1.0.0.jar`
- 依赖 Fabric Loader 0.20.1、Fabric API 0.167.0+26.3

## 相关文档
- [更新日志](CHANGELOG.md)
- [Modrinth / 百科投稿文案](MODRINTH.md)（中英双语）
- [开发与兼容记录](HANDOVER.md)
- [贴图生成脚本](tools/)

## 许可
[MIT](LICENSE) © 2026 muzidawang
