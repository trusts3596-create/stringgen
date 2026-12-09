# Better Items (stringgen)

[简体中文](README.md) | **English**

![banner](docs/banner.jpg)

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-3fb950?style=flat-square)](https://minecraft.net)
[![Loader](https://img.shields.io/badge/Loader-Fabric-5b8dee?style=flat-square)](https://fabricmc.net)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v1.0.0-brightgreen?style=flat-square)](https://github.com/trusts3596-create/stringgen/releases/tag/v1.0.0)

> A string farm, expandable accessory slots, practical enchantments and charms — with Curios and dynamic-light integration.

---

## Contents
- [Items](#items)
- [Integrations](#integrations)
- [Extensions](#extensions)
- [Fixes and adjustments](#fixes-and-adjustments)
- [Commands](#commands)
- [Building](#building)
- [Docs](#docs)

---

## Items

![items](docs/items.jpg)

### Machine
| Item | Description |
|---|---|
| High-Speed String Generator | Crafting-table reskin block; 10 string every 20 ticks, 10 internal slots, auto-output into the container above |

### Passive charms
| Charm | Effect |
|---|---|
| Swift Charm | +10% movement speed |
| Regeneration Charm | Regeneration I |
| Night Vision Charm | Night Vision |
| Resistance Charm | Resistance II |
| Water Breathing Charm | Water Breathing |
| Fire Resistance Charm | Fire Resistance |
| Jump Boost Charm | Jump Boost II |
| Haste Charm | Haste II |

Golden-badge icons; crafted with **8 gold ingots + one center material**.

### Active items
| Item | Input | Effect |
|---|---|---|
| Healing Charm | Right-click | Restore 4 hearts (30s CD) |
| Purge Charm | Right-click | Clear harmful effects (30s CD) |
| Recall Charm | Right-click | Teleport to world spawn (60s CD) |
| Resonance Charm | Left-click | Chain-mine up to 9 matching blocks (3s CD) |
| Ember Charm | Right-click throw | Small fireball |
| Frost Charm | Right-click throw | Snowball |
| Might Gauntlet | Passive | +3 attack damage |
| Bulwark Gauntlet | Passive | +4 armor |

Gauntlet attributes apply from the **accessory bar, held in hand, or a Curios slot**.

---

## Integrations

- **Curios (Fabric 17.x)**
  - Accessories can be worn in Curios slots (slots read via `getCurios()` → `getStacks()`);
  - Charm effects, magnet, dynamic lights, vanilla equipment attributes and the **Totem of Undying**
    all work from Curios slots;
  - Native `curios:attribute_modifiers` are written into the speed charm and gauntlets at registration;
  - `#curios:curio` and `curios:charm` tags are provided so items are accepted.
- **LambDynamicLights**: torches, lanterns, glowstone and other light sources in the accessory bar or
  Curios slots emit dynamic light (client mixin, not loaded when absent).
- **Advanced Netherite**: adds the missing vanilla enchantable tags and `ENCHANTABLE` component so its
  tools and armor work with enchanted books and the enchanting table.
- **Netherite Plus**: injects recommended bow/crossbow/trident damage and durability into its `CONFIG` and syncs `config/netherite_plus/config.toml` (one-time `.stringgen.bak` backup; applies to newly created items after restart); also adds enchantability and enchantable tags for its ranged weapons.
- **Enchanting Infuser**: fixes division-by-zero for single-enchantment sets, e.g. a compass.

## Extensions

- **Expandable accessory bar**: `/stringgen accessories <1-8>`, with overflow checks when shrinking.
- **Extra Curios generic slot**: a size-2 generic slot type, adjustable with `/stringgen curioslots <0-8>`.
- **Force-embed any item**: `/stringgen curioembed <slot> [index]` bypasses slot validation and
  `/stringgen curioextract` retrieves it; `/stringgen curioattr <attribute> <amount> [slot]` writes
  Curios attributes onto the held item.
- **Datapack-friendly**: admission, light sources and food blacklist are all item tags.
- **Batched hopper transfer** (StackPlus 1000-stack friendly): `/stringgen hopper [1-1024]`, default 64 per move, for hoppers and hopper minecarts.
- **Generic modded enchanting**: gear without an `ENCHANTABLE` component is treated as enchantable
  and allowed through `Enchantment#canEnchant`.

## Fixes and adjustments

| Problem | Fix |
|---|---|
| StackPlus 1000-stack firework entity serialization | Clamp stack count to 99 before saving (`FireworkRocketSaveMixin`) |
| Enchanting Infuser division by zero | `@Redirect` guards a zero denominator (optional mixin) |
| Iris 1.12 vs chunksfadein mixin conflict | Drops the conflicting chunksfadein Iris config |
| Tweakeroo gamma override save error | Clamp gamma to 0–1 only when saving; keep the override in memory |
| Accessory attributes lost after dimension change | Re-apply transient modifiers whenever a new `ServerPlayer` is detected |

---

## Commands
| Command | Description |
|---|---|
| `/stringgen help` | All commands |
| `/stringgen accessories [1-8]` | View / set accessory slot count |
| `/stringgen autofeed …` | Auto-feeding configuration |
| `/stringgen curios` | Curios bridge status and read items |
| `/stringgen curioslots [0-8]` | Curios generic slot count |
| `/stringgen curioattr <attribute> <amount> [slot]` | Write Curios attributes to the held item |
| `/stringgen curioembed <slot> [index]` / `curioextract` | Force-embed / retrieve Curios slot items |

View commands need no OP; changes require permission level 2.

## Building
- JDK 25, Gradle 9.8.2 (no wrapper in this repo)
- `gradle clean build` → `build/libs/stringgen-1.0.0.jar`
- Depends on Fabric Loader 0.20.1 and Fabric API 0.167.0+26.3

## Docs
- [Changelog](CHANGELOG.md)
- [Store copy (bilingual)](MODRINTH.md)
- [Development and compatibility notes](HANDOVER.md)
- [Texture generators](tools/)

## License
[MIT](LICENSE) © 2026 muzidawang
