<div align="center">
  <img src="INSERT IMAGE LINK HERE" alt="Spear Config icon" width="128">
  <h1>Spear Config</h1>
  <p>One polished control surface for every vanilla spear on your Paper server.</p>
  <p>
    <img alt="Paper" src="https://img.shields.io/badge/platform-Paper-1f8acb">
    <img alt="Server versions 26.1–26.2" src="https://img.shields.io/badge/server-26.1%E2%80%9326.2-5c7cfa">
    <img alt="GPL-3.0-only" src="https://img.shields.io/badge/license-GPL--3.0--only-a32d2a">
  </p>
</div>

| Tier-aware limits | Combat controls | Enchantment policy | Wielder awareness |
| --- | --- | --- | --- |
| Seven independent crafting caps with blocked-recipe feedback | Separate Paper-native jab and lunge cooldowns | Runtime-discovered allow-list and maximum levels | Colored glow, tab names, dropped items, and position broadcasts |
| Online inventory, ender chest, and nested-shulker recounting | Natural mob spear-drop suppression | Enchanting-table and anvil enforcement | One symmetric 45-slot GUI for every setting |

## See it in action

### Configure everything in one centered menu

Eight mirrored categories keep every setting within a predictable click path.

![Spear Config main menu](INSERT IMAGE LINK HERE)

### Stop crafting cleanly at each tier limit

The recipe result becomes an explanatory barrier, while the craft event remains protected against bypasses.

![Blocked spear recipe](INSERT IMAGE LINK HERE)

### Control only the enchantments Paper says are valid

Compatible enchantments are discovered from the running server and receive individual allow and level controls.

![Spear enchantment controls](INSERT IMAGE LINK HERE)

### Reveal current spear owners

Optional interval broadcasts show each inventory owner's name, dimension, and coordinates.

![Spear owner position broadcast](INSERT IMAGE LINK HERE)

## Install

1. Install a supported [Paper server](https://papermc.io/downloads/paper).
2. Download Spear Config from [Modrinth](https://modrinth.com/project/spear-config).
3. Drop the downloaded jar into the server's `plugins/` folder.
4. Start or restart the server, then edit `plugins/SpearConfig/config.yml` if desired.

> **Supported versions:** Paper 26.1–26.2 on Java 25. Paper dropped Spigot-runtime remapping in 26.1, so Spear Config is Paper-only.

## Use

1. Give administrators `spearconfig.admin`; operators receive it by default.
2. Run `/spearconfig gui` to open the symmetric settings menu. Left-click increases numeric values, right-click decreases them, and shift-click changes them by 10.
3. Set tier limits with `/spearconfig set limit <tier> <amount>`. Valid tiers are `wood`, `stone`, `copper`, `iron`, `gold`, `diamond`, and `netherite`; `0` is unlimited.
4. Set independent combat delays with `/spearconfig set cooldown <jab|lunge> <seconds>`; `0` disables the chosen delay.
5. Use `/spearconfig toggle <setting>` for `blockmobdrop`, `enchantable`, `glow`, `tab`, `reveal`, or `announcements`.
6. Configure the shared visual color with `/spearconfig set color <color>` and the reveal task with `/spearconfig set revealinterval <seconds>`. The reveal minimum is 5 seconds.
7. Manage the dynamic enchantment policy with `/spearconfig whitelist add|remove|list` and `/spearconfig enchantlevel <enchantment> <max-level>`.
8. Run `/spearconfig refresh` to recount, or `/spearconfig reload` after editing `config.yml`.

The root command also accepts `/spearcfg` and `/scconfig`. Every command and argument supports tab completion.

The default configuration enables mob-drop blocking, spear enchanting, and announcements. All craft limits and attack cooldowns are disabled, the shared color is gold, position reveals run every 300 seconds when enabled, and compatible enchantments start allowed at their natural maximum levels.

> **Tip:** A refresh scans online player inventories, their ender chests, and nested shulker boxes. It intentionally does not scan offline players or arbitrary world containers.

<details>
<summary><strong>Build from source</strong></summary>

Requires JDK 25. The 26.1 and 26.2 APIs are binary-compatible neighbors, so one build targets the full supported range:

```shell
./gradlew clean build
```

On Windows PowerShell:

```powershell
.\gradlew.bat clean build
```

The distributable jar is written to `build/libs/SpearConfig-<version>.jar`. The build does not create a sources jar.

</details>

---

GPL-3.0-only · 2026 · [NullKeeper-dev](https://github.com/NullKeeper-dev)
