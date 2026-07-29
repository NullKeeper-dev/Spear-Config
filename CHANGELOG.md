# Changelog

## [0.1.0]

### Added

- Seven tier-aware spear crafting limits with tracked counts, explanatory blocked-recipe barriers, successful-craft tracking, announcements, and online inventory/ender-chest/nested-shulker refreshes.
- Natural spear-drop suppression for zombies, husks, zombie villagers, zombie horse and camel husk encounters, piglins, and zombified piglins.
- Independent Paper-native jab and lunge cooldowns using `PrePlayerAttackEntityEvent` and `EntityLungeEvent`.
- Runtime discovery of spear-compatible enchantments through `Enchantment#canEnchantItem`, with allow-list and maximum-level enforcement at enchanting tables and anvils.
- Inventory-owner glow, tab-list color, dropped-item names, and interval-based position broadcasts using one shared color.
- Complete `/spearconfig` command tree, `/spearcfg` and `/scconfig` aliases, `spearconfig.admin`, and full argument tab completion.
- Symmetric 45-slot GUI with eight categories, consistent borders, centered controls, and uniform left/right/shift numeric adjustments.
- Java 25 Gradle build, Paper 26.1–26.2 metadata, default configuration, automated logic tests, and GPL-3.0-only project files.

### Compatibility notes

- `CraftLimitListener` changes `PrepareItemCraftEvent` results and cancels `CraftItemEvent` when limits would be exceeded; recipe or crafting plugins acting at the same priority may compete with it.
- `MobDropListener` filters `EntityDeathEvent#getDrops`; mob-loot plugins that rewrite drops later can reintroduce or override spear drops.
- `AttackCooldownListener` cancels Paper's `PrePlayerAttackEntityEvent` and `EntityLungeEvent`; combat plugins or ProtocolLib listeners can be sensitive to event/listener ordering.
- Colored glow uses the main scoreboard team `sc_wielders`; scoreboard, nameplate, or permissions plugins that manage player teams can override it or be temporarily displaced while a player owns a spear.
