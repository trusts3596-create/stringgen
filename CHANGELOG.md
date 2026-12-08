# 更新日志 / Changelog

## 1.0.0 — 2026-12-08

### 新增（中文）
- **高速自动刷线机**：工作台改像素外观的方块，每 20 tick 产出 10 根线，10 格内置仓库，可向容器推送。
- **附魔**：自动喂食、自动冶炼 / 烧烤、磁铁（仅指南针）、虚空漂浮、安全。
- **饰品栏**：1–8 格动态调整、持久化、死亡掉落、跨维度共享；G 键 / 背包「饰」按钮打开。
- **被动护符**：疾行、再生、夜视、抗性提升 II、水下呼吸、抗火、跳跃提升 II、急迫 II。
- **主动道具**：治疗、净化、归途（右键）、共振（左键连锁挖掘 9 格）、烈焰符、霜雪符（投掷）、
  巨力护手（+3 攻击）、磐岩护手（+4 护甲）。
- **指令**：`/stringgen help|reload|accessories|autofeed|curios|curioslots|curioattr|curioembed|curioextract`。

### 兼容（中文）
- **Curios（Fabric 17.x）**：槽位读取、护符/磁铁/光源/装备属性生效；写入原生
  `curios:attribute_modifiers`；不死图腾联动；额外通用槽位；强制嵌入 / 取回指令。
- **LambDynamicLights**：饰品栏与 Curios 槽光源物品发光。
- **Advanced Netherite**：补齐原版附魔标签与 `ENCHANTABLE` 组件。
- **通用附魔兼容**：缺组件的模组工具/武器/护甲视为可附魔并放行 `canEnchant`。

### 修复（中文）
- 附魔注入机单附魔集合零除崩溃。
- StackPlus 1000 堆叠烟花实体存档序列化失败。
- Iris 1.12 与 chunksfadein 的 mixin 冲突（移除冲突配置）。
- Tweakeroo 亮度覆写导致的 options 保存报错（存档时夹取 0–1，内存保留覆写值）。

---

### Added (English)
- **High-Speed String Generator**: crafting-table-reskinned block, 10 string per 20 ticks,
  10 internal slots, auto-output to the container above.
- **Enchantments**: Auto Feeding, Auto Smelting / Roasting, Magnet (compass only),
  Void Floating, Safety.
- **Accessory bar**: 1–8 runtime-adjustable slots; persists across death/respawn/dimensions;
  open with G or the inventory button.
- **Passive charms**: Swiftness, Regeneration, Night Vision, Resistance II, Water Breathing,
  Fire Resistance, Jump Boost II, Haste II.
- **Active items**: Healing, Purge, Recall (right-click), Resonance (left-click chain mining),
  Ember / Frost (throwable), Might Gauntlet (+3 attack), Bulwark Gauntlet (+4 armor).
- **Commands**: `/stringgen help|reload|accessories|autofeed|curios|curioslots|curioattr|curioembed|curioextract`.

### Compatibility (English)
- **Curios (Fabric 17.x)**: slot reading; charms, magnet, light sources and equipment
  attributes work; native `curios:attribute_modifiers` written into items; Totem of Undying
  works from Curios; extra generic slots; force embed / extract commands.
- **LambDynamicLights**: light-emitting items in the accessory bar or Curios emit dynamic light.
- **Advanced Netherite**: adds missing vanilla enchantable tags and `ENCHANTABLE` component.
- **Generic modded enchanting**: gear without `ENCHANTABLE` is treated as enchantable and
  allowed through `canEnchant`.

### Fixed (English)
- Enchanting Infuser division-by-zero with single-enchantment sets.
- StackPlus 1000-stack firework entity serialization failure.
- Iris 1.12 vs chunksfadein mixin conflict (conflicting config removed).
- Tweakeroo gamma override causing options save errors (clamped on save, override kept in memory).
