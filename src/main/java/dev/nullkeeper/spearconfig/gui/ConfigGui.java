/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.gui;

import dev.nullkeeper.spearconfig.SpearConfigPlugin;
import dev.nullkeeper.spearconfig.config.EnchantmentRule;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.model.AttackType;
import dev.nullkeeper.spearconfig.model.DisplayColor;
import dev.nullkeeper.spearconfig.model.SpearTier;
import dev.nullkeeper.spearconfig.service.SpearTracker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ConfigGui implements Listener {
    private static final int SIZE = 45;
    private static final int CENTER = 22;
    private static final int BACK = 36;
    private static final int PREVIOUS_PAGE = 38;
    private static final int MASTER_TOGGLE = 40;
    private static final int NEXT_PAGE = 42;
    private static final int[] LIMIT_VALUE_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] LIMIT_TOGGLE_SLOTS = {28, 29, 30, 31, 32, 33, 34};
    private static final int[] ENCHANTMENT_ROW_STARTS = {10, 19, 28};
    private static final int ENCHANTMENTS_PER_PAGE = ENCHANTMENT_ROW_STARTS.length;

    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;
    private final ChatInputManager chatInput;

    public ConfigGui(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker,
        ChatInputManager chatInput
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
        this.chatInput = chatInput;
    }

    public void openMain(Player player) {
        Inventory inventory = create(GuiPage.MAIN, 0, "Spear Config");
        inventory.setItem(10, item(
            Material.CRAFTING_TABLE,
            "Craft Limits",
            "Configure all seven tier limits."
        ));
        inventory.setItem(12, item(
            Material.CLOCK,
            "Attack Cooldowns",
            "Configure jab and lunge separately."
        ));
        inventory.setItem(14, item(
            Material.ROTTEN_FLESH,
            "Mob Drops",
            "Control natural mob spear drops."
        ));
        inventory.setItem(16, item(
            Material.ENCHANTED_BOOK,
            "Enchantments",
            "Allow, block, and cap compatible enchantments."
        ));
        inventory.setItem(28, item(
            Material.GLOW_INK_SAC,
            "Wielder Visuals",
            "Configure glow, tab names, and color."
        ));
        inventory.setItem(30, item(
            Material.COMPASS,
            "Position Reveal",
            "Configure broadcasts and their interval."
        ));
        inventory.setItem(32, item(
            Material.BELL,
            "Announcements",
            "Configure chat and title announcements."
        ));
        inventory.setItem(34, item(
            Material.ENDER_CHEST,
            "Tracking / Reload",
            "Refresh counts or reload config.yml."
        ));
        inventory.setItem(CENTER, item(
            Material.NETHERITE_SPEAR,
            "Spear Config",
            "Every category is mirrored around this center.",
            "Tracked spears: " + trackedTotal()
        ));
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof ConfigGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
            || event.getRawSlot() < 0
            || event.getRawSlot() >= SIZE) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == BACK && holder.page() != GuiPage.MAIN) {
            Bukkit.getScheduler().runTask(plugin, () -> openMain(player));
            return;
        }

        switch (holder.page()) {
            case MAIN -> handleMain(player, slot);
            case LIMITS -> handleLimits(player, slot);
            case COOLDOWNS -> handleCooldowns(player, slot);
            case MOB_DROPS -> handleMobDrops(player, slot);
            case ENCHANTMENTS -> handleEnchantments(player, holder, slot);
            case VISUALS -> handleVisuals(player, slot, event.isLeftClick(), event.isRightClick());
            case REVEAL -> handleReveal(player, slot);
            case ANNOUNCEMENTS -> handleAnnouncements(player, slot);
            case TRACKING -> handleTracking(player, slot);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof ConfigGuiHolder
            && event.getRawSlots().stream().anyMatch(slot -> slot < SIZE)) {
            event.setCancelled(true);
        }
    }

    private void handleMain(Player player, int slot) {
        GuiPage page = switch (slot) {
            case 10 -> GuiPage.LIMITS;
            case 12 -> GuiPage.COOLDOWNS;
            case 14 -> GuiPage.MOB_DROPS;
            case 16 -> GuiPage.ENCHANTMENTS;
            case 28 -> GuiPage.VISUALS;
            case 30 -> GuiPage.REVEAL;
            case 32 -> GuiPage.ANNOUNCEMENTS;
            case 34 -> GuiPage.TRACKING;
            default -> null;
        };
        if (page != null) {
            schedule(player, page, 0);
        }
    }

    private void handleLimits(Player player, int slot) {
        int valueIndex = indexOf(LIMIT_VALUE_SLOTS, slot);
        if (valueIndex >= 0) {
            SpearTier tier = SpearTier.values()[valueIndex];
            requestInteger(
                player,
                tier.displayName() + " spear limit",
                0,
                Integer.MAX_VALUE,
                value -> plugin.getConfig().set(
                    "limits." + tier.key() + ".amount",
                    value
                ),
                GuiPage.LIMITS,
                0
            );
            return;
        }

        int toggleIndex = indexOf(LIMIT_TOGGLE_SLOTS, slot);
        if (toggleIndex >= 0) {
            SpearTier tier = SpearTier.values()[toggleIndex];
            plugin.getConfig().set(
                "limits." + tier.key() + ".enabled",
                !settings.limitEnabled(tier)
            );
            applyAndReopen(player, GuiPage.LIMITS, 0);
        }
    }

    private void handleCooldowns(Player player, int slot) {
        AttackType valueType = slot == 11
            ? AttackType.JAB
            : slot == 15 ? AttackType.LUNGE : null;
        if (valueType != null) {
            requestInteger(
                player,
                valueType.displayName() + " cooldown seconds",
                0,
                Integer.MAX_VALUE,
                value -> plugin.getConfig().set(
                    "cooldown." + valueType.key() + ".seconds",
                    value
                ),
                GuiPage.COOLDOWNS,
                0
            );
            return;
        }

        AttackType toggleType = slot == 29
            ? AttackType.JAB
            : slot == 33 ? AttackType.LUNGE : null;
        if (toggleType != null) {
            plugin.getConfig().set(
                "cooldown." + toggleType.key() + ".enabled",
                !settings.cooldownEnabled(toggleType)
            );
            applyAndReopen(player, GuiPage.COOLDOWNS, 0);
        }
    }

    private void handleMobDrops(Player player, int slot) {
        if (slot != CENTER) {
            return;
        }
        plugin.getConfig().set("blockMobDrop", !settings.blockMobDrop());
        applyAndReopen(player, GuiPage.MOB_DROPS, 0);
    }

    private void handleEnchantments(Player player, ConfigGuiHolder holder, int slot) {
        NamespacedKey levelKey = holder.enchantmentLevelSlots().get(slot);
        if (levelKey != null) {
            settings.findCompatibleEnchantment(levelKey.asString()).ifPresent(enchantment -> {
                requestInteger(
                    player,
                    friendlyEnchantmentName(enchantment) + " maximum level",
                    1,
                    enchantment.getMaxLevel(),
                    value -> plugin.getConfig().set(
                        PluginSettings.enchantmentPath(levelKey) + ".maxLevel",
                        value
                    ),
                    GuiPage.ENCHANTMENTS,
                    holder.enchantmentPage()
                );
            });
            return;
        }

        NamespacedKey toggleKey = holder.enchantmentToggleSlots().get(slot);
        if (toggleKey != null) {
            settings.findCompatibleEnchantment(toggleKey.asString()).ifPresent(enchantment -> {
                plugin.getConfig().set(
                    PluginSettings.enchantmentPath(toggleKey) + ".allowed",
                    !settings.isAllowed(enchantment)
                );
                applyAndReopen(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage());
            });
            return;
        }

        int pageCount = enchantmentPageCount();
        if (slot == PREVIOUS_PAGE && holder.enchantmentPage() > 0) {
            schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage() - 1);
        } else if (slot == NEXT_PAGE && holder.enchantmentPage() + 1 < pageCount) {
            schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage() + 1);
        } else if (slot == MASTER_TOGGLE && holder.enchantmentPage() + 1 == pageCount) {
            plugin.getConfig().set("enchantable", !settings.enchantable());
            applyAndReopen(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage());
        }
    }

    private void handleVisuals(Player player, int slot, boolean left, boolean right) {
        if (slot == 13) {
            plugin.getConfig().set("glow", !settings.glow());
        } else if (slot == 31) {
            plugin.getConfig().set("tab", !settings.tab());
        } else if (slot == CENTER && (left || right)) {
            List<DisplayColor> colors = Arrays.asList(DisplayColor.values());
            int direction = left ? 1 : -1;
            int next = Math.floorMod(colors.indexOf(settings.color()) + direction, colors.size());
            plugin.getConfig().set("color", colors.get(next).name());
        } else {
            return;
        }
        applyAndReopen(player, GuiPage.VISUALS, 0);
    }

    private void handleReveal(Player player, int slot) {
        if (slot == 13) {
            plugin.getConfig().set("reveal.enabled", !settings.revealEnabled());
            applyAndReopen(player, GuiPage.REVEAL, 0);
        } else if (slot == 31) {
            requestInteger(
                player,
                "position reveal interval in seconds",
                PluginSettings.MINIMUM_REVEAL_INTERVAL,
                Integer.MAX_VALUE,
                value -> plugin.getConfig().set("reveal.interval", value),
                GuiPage.REVEAL,
                0
            );
        }
    }

    private void handleAnnouncements(Player player, int slot) {
        if (slot == 13) {
            plugin.getConfig().set("announcements.chat", !settings.chatAnnouncements());
        } else if (slot == 31) {
            plugin.getConfig().set("announcements.title", !settings.titleAnnouncements());
        } else {
            return;
        }
        applyAndReopen(player, GuiPage.ANNOUNCEMENTS, 0);
    }

    private void handleTracking(Player player, int slot) {
        if (slot == 13) {
            Map<SpearTier, Integer> counts = plugin.refreshTrackedSpears();
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            player.sendMessage(Component.text(
                "Refreshed tracked spears: " + total + " total.",
                NamedTextColor.GREEN
            ));
            schedule(player, GuiPage.TRACKING, 0);
        } else if (slot == 31) {
            plugin.reloadPluginConfiguration();
            player.sendMessage(Component.text(
                "Reloaded config.yml and restarted tasks.",
                NamedTextColor.GREEN
            ));
            schedule(player, GuiPage.TRACKING, 0);
        }
    }

    private void open(Player player, GuiPage page, int enchantmentPage) {
        switch (page) {
            case MAIN -> openMain(player);
            case LIMITS -> openLimits(player);
            case COOLDOWNS -> openCooldowns(player);
            case MOB_DROPS -> openMobDrops(player);
            case ENCHANTMENTS -> openEnchantments(player, enchantmentPage);
            case VISUALS -> openVisuals(player);
            case REVEAL -> openReveal(player);
            case ANNOUNCEMENTS -> openAnnouncements(player);
            case TRACKING -> openTracking(player);
        }
    }

    private void openLimits(Player player) {
        Inventory inventory = create(GuiPage.LIMITS, 0, "Craft Limits");
        for (int index = 0; index < SpearTier.values().length; index++) {
            SpearTier tier = SpearTier.values()[index];
            inventory.setItem(LIMIT_VALUE_SLOTS[index], valueItem(
                tier.material(),
                tier.displayName() + " Limit",
                settings.limit(tier),
                "Tracked: " + tracker.count(tier),
                "0 blocks every craft while enabled."
            ));
            inventory.setItem(LIMIT_TOGGLE_SLOTS[index], toggleItem(
                tier.displayName() + " Limit",
                settings.limitEnabled(tier),
                "Disabled means unlimited crafting.",
                "Configured amount: " + settings.limit(tier)
            ));
        }
        inventory.setItem(CENTER, item(
            Material.CRAFTING_TABLE,
            "Craft Limit Controls",
            "Amounts are above; master toggles are below.",
            "Click an amount to type an exact value."
        ));
        player.openInventory(inventory);
    }

    private void openCooldowns(Player player) {
        Inventory inventory = create(GuiPage.COOLDOWNS, 0, "Attack Cooldowns");
        inventory.setItem(11, valueItem(
            Material.IRON_SPEAR,
            "Jab Cooldown",
            settings.cooldown(AttackType.JAB),
            "seconds",
            "0 means no wait while enabled."
        ));
        inventory.setItem(15, valueItem(
            Material.FIREWORK_ROCKET,
            "Lunge Cooldown",
            settings.cooldown(AttackType.LUNGE),
            "seconds",
            "0 means no wait while enabled."
        ));
        inventory.setItem(29, toggleItem(
            "Jab Cooldown",
            settings.cooldownEnabled(AttackType.JAB),
            "Configured value: " + settings.cooldown(AttackType.JAB) + " seconds"
        ));
        inventory.setItem(33, toggleItem(
            "Lunge Cooldown",
            settings.cooldownEnabled(AttackType.LUNGE),
            "Configured value: " + settings.cooldown(AttackType.LUNGE) + " seconds"
        ));
        inventory.setItem(CENTER, item(
            Material.CLOCK,
            "Cooldown Controls",
            "Values are above; master toggles are below.",
            "Click a value to type an exact duration."
        ));
        player.openInventory(inventory);
    }

    private void openMobDrops(Player player) {
        Inventory inventory = create(GuiPage.MOB_DROPS, 0, "Mob Drops");
        inventory.setItem(CENTER, toggleItem(
            "Block Mob Spear Drops",
            settings.blockMobDrop(),
            "Filters naturally spear-carrying mob deaths."
        ));
        player.openInventory(inventory);
    }

    private void openEnchantments(Player player, int requestedPage) {
        int pageCount = enchantmentPageCount();
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        Inventory inventory = create(
            GuiPage.ENCHANTMENTS,
            page,
            "Spear Enchants " + (page + 1) + "/" + pageCount
        );
        ConfigGuiHolder holder = (ConfigGuiHolder) inventory.getHolder();
        List<Enchantment> enchantments = settings.compatibleEnchantments();

        int firstIndex = page * ENCHANTMENTS_PER_PAGE;
        int endIndex = Math.min(firstIndex + ENCHANTMENTS_PER_PAGE, enchantments.size());
        for (int index = firstIndex; index < endIndex; index++) {
            Enchantment enchantment = enchantments.get(index);
            int rowStart = ENCHANTMENT_ROW_STARTS[index - firstIndex];
            addEnchantmentRow(inventory, holder, rowStart, enchantment);
        }

        if (enchantments.isEmpty()) {
            inventory.setItem(CENTER, item(
                Material.BARRIER,
                "No Compatible Enchantments",
                "Paper did not report any enchantments",
                "as valid for a spear."
            ));
        }
        if (page > 0) {
            inventory.setItem(PREVIOUS_PAGE, item(
                Material.ARROW,
                "Previous Page",
                "Open page " + page + "."
            ));
        }
        if (page + 1 < pageCount) {
            inventory.setItem(NEXT_PAGE, item(
                Material.ARROW,
                "Next Page",
                "Open page " + (page + 2) + "."
            ));
        } else {
            inventory.setItem(MASTER_TOGGLE, toggleItem(
                "Spear Enchanting",
                settings.enchantable(),
                "Master control for tables and anvils."
            ));
        }
        player.openInventory(inventory);
    }

    private void addEnchantmentRow(
        Inventory inventory,
        ConfigGuiHolder holder,
        int rowStart,
        Enchantment enchantment
    ) {
        EnchantmentRule rule = settings.enchantmentRule(enchantment);
        String name = friendlyEnchantmentName(enchantment);
        int naturalMaximum = enchantment.getMaxLevel();

        for (int level = 1; level <= 5; level++) {
            int slot = rowStart + level - 1;
            holder.enchantmentLevelSlots().put(slot, enchantment.getKey());
            Material material;
            String availability;
            if (level > naturalMaximum) {
                material = Material.GRAY_DYE;
                availability = "Not available for this enchantment.";
            } else if (level == rule.maxLevel()) {
                material = Material.ENCHANTED_BOOK;
                availability = "Current configured maximum.";
            } else if (level < rule.maxLevel()) {
                material = Material.BOOK;
                availability = "Allowed by the current maximum.";
            } else {
                material = Material.GUNPOWDER;
                availability = "Above the current maximum.";
            }
            inventory.setItem(slot, item(
                material,
                name + " — Level " + level,
                availability,
                "Current maximum: " + rule.maxLevel(),
                "Natural maximum: " + naturalMaximum,
                "",
                "Click to enter an exact level in chat."
            ));
        }

        int toggleSlot = rowStart + 6;
        holder.enchantmentToggleSlots().put(toggleSlot, enchantment.getKey());
        inventory.setItem(toggleSlot, toggleItem(
            name,
            rule.allowed(),
            "Maximum level: " + rule.maxLevel(),
            "Click to allow or block this enchantment."
        ));
    }

    private void openVisuals(Player player) {
        Inventory inventory = create(GuiPage.VISUALS, 0, "Wielder Visuals");
        inventory.setItem(13, toggleItem(
            "Wielder Glow",
            settings.glow(),
            "Applies to anyone carrying a spear."
        ));
        inventory.setItem(CENTER, item(
            settings.color().icon(),
            "Shared Color: " + settings.color().displayName(),
            "Left-click: next color",
            "Right-click: previous color",
            "Used for glow, tab, and dropped spear names."
        ));
        inventory.setItem(31, toggleItem(
            "Tab-list Names",
            settings.tab(),
            "Colors anyone carrying a spear in the tab list."
        ));
        player.openInventory(inventory);
    }

    private void openReveal(Player player) {
        Inventory inventory = create(GuiPage.REVEAL, 0, "Position Reveal");
        inventory.setItem(13, toggleItem(
            "Position Reveal",
            settings.revealEnabled(),
            "Broadcasts every spear carrier's position."
        ));
        inventory.setItem(31, valueItem(
            Material.CLOCK,
            "Reveal Interval",
            settings.revealInterval(),
            "seconds",
            "Minimum: " + PluginSettings.MINIMUM_REVEAL_INTERVAL
        ));
        player.openInventory(inventory);
    }

    private void openAnnouncements(Player player) {
        Inventory inventory = create(GuiPage.ANNOUNCEMENTS, 0, "Announcements");
        inventory.setItem(13, toggleItem(
            "Chat Announcements",
            settings.chatAnnouncements(),
            "Covers spear crafts and tier-limit events."
        ));
        inventory.setItem(31, toggleItem(
            "Title Announcements",
            settings.titleAnnouncements(),
            "Covers spear crafts and tier-limit events."
        ));
        player.openInventory(inventory);
    }

    private void openTracking(Player player) {
        Inventory inventory = create(GuiPage.TRACKING, 0, "Tracking / Reload");
        inventory.setItem(13, item(
            Material.ENDER_CHEST,
            "Refresh Tracking",
            "Scan online inventories, ender chests,",
            "and nested shulker boxes."
        ));
        inventory.setItem(CENTER, item(
            Material.CHEST,
            "Tracked Total",
            Integer.toString(trackedTotal())
        ));
        inventory.setItem(31, item(
            Material.REPEATER,
            "Reload Config",
            "Reload config.yml and restart tasks."
        ));
        player.openInventory(inventory);
    }

    private Inventory create(GuiPage page, int enchantmentPage, String title) {
        ConfigGuiHolder holder = new ConfigGuiHolder(page, enchantmentPage);
        Inventory inventory = Bukkit.createInventory(
            holder,
            SIZE,
            Component.text(title, NamedTextColor.GOLD).decorate(TextDecoration.BOLD)
        );
        holder.setInventory(inventory);
        fillBorder(inventory);
        if (page != GuiPage.MAIN) {
            inventory.setItem(BACK, item(Material.ARROW, "Back", "Return to the main menu."));
        }
        return inventory;
    }

    private static void fillBorder(Inventory inventory) {
        ItemStack border = item(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int slot = 0; slot < SIZE; slot++) {
            int row = slot / 9;
            int column = slot % 9;
            if (row == 0 || row == 4 || column == 0 || column == 8) {
                inventory.setItem(slot, border);
            }
        }
    }

    private static ItemStack valueItem(
        Material material,
        String name,
        int value,
        String... details
    ) {
        List<String> lore = new ArrayList<>();
        lore.add("Current value: " + value);
        lore.addAll(Arrays.asList(details));
        lore.add("");
        lore.add("Click to enter an exact integer in chat.");
        return item(material, name, lore.toArray(String[]::new));
    }

    private static ItemStack toggleItem(String name, boolean enabled, String... details) {
        List<String> lore = new ArrayList<>();
        lore.add("Status: " + (enabled ? "Enabled" : "Disabled"));
        lore.addAll(Arrays.asList(details));
        lore.add("");
        lore.add("Click to toggle.");
        return item(
            enabled ? Material.LIME_DYE : Material.BARRIER,
            name,
            lore.toArray(String[]::new)
        );
    }

    private static ItemStack item(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GOLD).decoration(
            TextDecoration.ITALIC,
            false
        ));
        if (loreLines.length > 0) {
            meta.lore(Arrays.stream(loreLines)
                .map(line -> Component.text(line, NamedTextColor.GRAY).decoration(
                    TextDecoration.ITALIC,
                    false
                ))
                .toList());
        }
        item.setItemMeta(meta);
        return item;
    }

    private void requestInteger(
        Player player,
        String label,
        int minimum,
        int maximum,
        IntConsumer update,
        GuiPage page,
        int enchantmentPage
    ) {
        Bukkit.getScheduler().runTask(plugin, () -> chatInput.requestInteger(
            player,
            label,
            minimum,
            maximum,
            value -> {
                update.accept(value);
                plugin.applyConfigurationChanges();
                open(player, page, enchantmentPage);
            },
            () -> open(player, page, enchantmentPage)
        ));
    }

    private void applyAndReopen(Player player, GuiPage page, int enchantmentPage) {
        plugin.applyConfigurationChanges();
        schedule(player, page, enchantmentPage);
    }

    private void schedule(Player player, GuiPage page, int enchantmentPage) {
        Bukkit.getScheduler().runTask(plugin, () -> open(player, page, enchantmentPage));
    }

    private int enchantmentPageCount() {
        return Math.max(
            1,
            (settings.compatibleEnchantments().size() + ENCHANTMENTS_PER_PAGE - 1)
                / ENCHANTMENTS_PER_PAGE
        );
    }

    private int trackedTotal() {
        return tracker.snapshot().values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int indexOf(int[] values, int sought) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == sought) {
                return index;
            }
        }
        return -1;
    }

    private static String friendlyEnchantmentName(Enchantment enchantment) {
        String key = enchantment.getKey().getKey();
        String[] words = key.split("[_./-]+");
        StringBuilder friendly = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!friendly.isEmpty()) {
                friendly.append(' ');
            }
            friendly.append(word.substring(0, 1).toUpperCase(Locale.ROOT));
            friendly.append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return friendly.isEmpty() ? key : friendly.toString();
    }
}
