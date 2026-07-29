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
import java.util.Map;
import java.util.Optional;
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
    private static final int BACK = 40;
    private static final int[] LIMIT_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] ENCHANTMENT_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34
    };

    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;

    public ConfigGui(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
    }

    public void openMain(Player player) {
        Inventory inventory = create(GuiPage.MAIN, 0, null, "Spear Config");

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
            "Toggle craft and limit announcements."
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
            "Tracked spears: " + tracker.snapshot().values().stream().mapToInt(Integer::intValue).sum()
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
            if (holder.page() == GuiPage.ENCHANTMENT_DETAIL) {
                schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage(), null);
            } else {
                Bukkit.getScheduler().runTask(plugin, () -> openMain(player));
            }
            return;
        }

        switch (holder.page()) {
            case MAIN -> handleMain(player, slot);
            case LIMITS -> handleLimits(player, slot, numericDelta(event));
            case COOLDOWNS -> handleCooldowns(player, slot, numericDelta(event));
            case MOB_DROPS -> handleMobDrops(player, slot);
            case ENCHANTMENTS -> handleEnchantments(player, holder, slot);
            case ENCHANTMENT_DETAIL -> handleEnchantmentDetail(
                player,
                holder,
                slot,
                numericDelta(event)
            );
            case VISUALS -> handleVisuals(player, slot, event.isLeftClick(), event.isRightClick());
            case REVEAL -> handleReveal(player, slot, numericDelta(event));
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
            schedule(player, page, 0, null);
        }
    }

    private void handleLimits(Player player, int slot, int delta) {
        int index = indexOf(LIMIT_SLOTS, slot);
        if (index < 0 || delta == 0) {
            return;
        }
        SpearTier tier = SpearTier.values()[index];
        int value = Math.max(0, settings.limit(tier) + delta);
        plugin.getConfig().set("limits." + tier.key(), value);
        applyAndReopen(player, GuiPage.LIMITS, 0, null);
    }

    private void handleCooldowns(Player player, int slot, int delta) {
        AttackType type = slot == 11 ? AttackType.JAB : slot == 15 ? AttackType.LUNGE : null;
        if (type == null || delta == 0) {
            return;
        }
        int value = Math.max(0, settings.cooldown(type) + delta);
        plugin.getConfig().set("cooldown." + type.key(), value);
        applyAndReopen(player, GuiPage.COOLDOWNS, 0, null);
    }

    private void handleMobDrops(Player player, int slot) {
        if (slot != 13) {
            return;
        }
        plugin.getConfig().set("blockMobDrop", !settings.blockMobDrop());
        applyAndReopen(player, GuiPage.MOB_DROPS, 0, null);
    }

    private void handleEnchantments(Player player, ConfigGuiHolder holder, int slot) {
        if (slot == CENTER) {
            plugin.getConfig().set("enchantable", !settings.enchantable());
            applyAndReopen(
                player,
                GuiPage.ENCHANTMENTS,
                holder.enchantmentPage(),
                null
            );
            return;
        }

        NamespacedKey key = holder.enchantmentSlots().get(slot);
        if (key != null) {
            schedule(player, GuiPage.ENCHANTMENT_DETAIL, holder.enchantmentPage(), key);
            return;
        }
        int pageCount = enchantmentPageCount();
        if (slot == 38 && holder.enchantmentPage() > 0) {
            schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage() - 1, null);
        } else if (slot == 42 && holder.enchantmentPage() + 1 < pageCount) {
            schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage() + 1, null);
        }
    }

    private void handleEnchantmentDetail(
        Player player,
        ConfigGuiHolder holder,
        int slot,
        int delta
    ) {
        Optional<Enchantment> enchantment = settings.findCompatibleEnchantment(
            holder.enchantmentKey().asString()
        );
        if (enchantment.isEmpty()) {
            schedule(player, GuiPage.ENCHANTMENTS, holder.enchantmentPage(), null);
            return;
        }

        String path = PluginSettings.enchantmentPath(enchantment.get().getKey());
        if (slot == 11) {
            plugin.getConfig().set(path + ".allowed", !settings.isAllowed(enchantment.get()));
            applyAndReopen(
                player,
                GuiPage.ENCHANTMENT_DETAIL,
                holder.enchantmentPage(),
                enchantment.get().getKey()
            );
        } else if (slot == 15 && delta != 0) {
            EnchantmentRule rule = settings.enchantmentRule(enchantment.get());
            int value = Math.max(
                1,
                Math.min(enchantment.get().getMaxLevel(), rule.maxLevel() + delta)
            );
            plugin.getConfig().set(path + ".maxLevel", value);
            applyAndReopen(
                player,
                GuiPage.ENCHANTMENT_DETAIL,
                holder.enchantmentPage(),
                enchantment.get().getKey()
            );
        }
    }

    private void handleVisuals(Player player, int slot, boolean left, boolean right) {
        if (slot == 11) {
            plugin.getConfig().set("glow", !settings.glow());
        } else if (slot == 15) {
            plugin.getConfig().set("tab", !settings.tab());
        } else if (slot == 13 && (left || right)) {
            List<DisplayColor> colors = Arrays.asList(DisplayColor.values());
            int direction = left ? 1 : -1;
            int next = Math.floorMod(colors.indexOf(settings.color()) + direction, colors.size());
            plugin.getConfig().set("color", colors.get(next).name());
        } else {
            return;
        }
        applyAndReopen(player, GuiPage.VISUALS, 0, null);
    }

    private void handleReveal(Player player, int slot, int delta) {
        if (slot == 11) {
            plugin.getConfig().set("reveal.enabled", !settings.revealEnabled());
        } else if (slot == 15 && delta != 0) {
            int value = Math.max(
                PluginSettings.MINIMUM_REVEAL_INTERVAL,
                settings.revealInterval() + delta
            );
            plugin.getConfig().set("reveal.interval", value);
        } else {
            return;
        }
        applyAndReopen(player, GuiPage.REVEAL, 0, null);
    }

    private void handleAnnouncements(Player player, int slot) {
        if (slot != 13) {
            return;
        }
        plugin.getConfig().set("announcements", !settings.announcements());
        applyAndReopen(player, GuiPage.ANNOUNCEMENTS, 0, null);
    }

    private void handleTracking(Player player, int slot) {
        if (slot == 11) {
            Map<SpearTier, Integer> counts = plugin.refreshTrackedSpears();
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            player.sendMessage(Component.text(
                "Refreshed tracked spears: " + total + " total.",
                NamedTextColor.GREEN
            ));
            schedule(player, GuiPage.TRACKING, 0, null);
        } else if (slot == 15) {
            plugin.reloadPluginConfiguration();
            player.sendMessage(Component.text(
                "Reloaded config.yml and restarted tasks.",
                NamedTextColor.GREEN
            ));
            schedule(player, GuiPage.TRACKING, 0, null);
        }
    }

    private void open(Player player, GuiPage page, int enchantmentPage, NamespacedKey key) {
        switch (page) {
            case MAIN -> openMain(player);
            case LIMITS -> openLimits(player);
            case COOLDOWNS -> openCooldowns(player);
            case MOB_DROPS -> openMobDrops(player);
            case ENCHANTMENTS -> openEnchantments(player, enchantmentPage);
            case ENCHANTMENT_DETAIL -> openEnchantmentDetail(player, enchantmentPage, key);
            case VISUALS -> openVisuals(player);
            case REVEAL -> openReveal(player);
            case ANNOUNCEMENTS -> openAnnouncements(player);
            case TRACKING -> openTracking(player);
        }
    }

    private void openLimits(Player player) {
        Inventory inventory = create(GuiPage.LIMITS, 0, null, "Craft Limits");
        for (int index = 0; index < SpearTier.values().length; index++) {
            SpearTier tier = SpearTier.values()[index];
            inventory.setItem(LIMIT_SLOTS[index], numericItem(
                tier.material(),
                tier.displayName() + " Limit",
                settings.limit(tier),
                "0 means unlimited",
                "Tracked: " + tracker.count(tier)
            ));
        }
        player.openInventory(inventory);
    }

    private void openCooldowns(Player player) {
        Inventory inventory = create(GuiPage.COOLDOWNS, 0, null, "Attack Cooldowns");
        inventory.setItem(11, numericItem(
            Material.IRON_SPEAR,
            "Jab Cooldown",
            settings.cooldown(AttackType.JAB),
            "seconds; 0 disables"
        ));
        inventory.setItem(15, numericItem(
            Material.FIREWORK_ROCKET,
            "Lunge Cooldown",
            settings.cooldown(AttackType.LUNGE),
            "seconds; 0 disables"
        ));
        player.openInventory(inventory);
    }

    private void openMobDrops(Player player) {
        Inventory inventory = create(GuiPage.MOB_DROPS, 0, null, "Mob Drops");
        inventory.setItem(13, toggleItem(
            "Block Mob Spear Drops",
            settings.blockMobDrop(),
            "Filters naturally spear-carrying mob deaths."
        ));
        player.openInventory(inventory);
    }

    private void openEnchantments(Player player, int requestedPage) {
        int pageCount = enchantmentPageCount();
        int page = Math.max(0, Math.min(requestedPage, pageCount - 1));
        Inventory inventory = create(GuiPage.ENCHANTMENTS, page, null, "Enchantments");
        ConfigGuiHolder holder = (ConfigGuiHolder) inventory.getHolder();

        List<Enchantment> enchantments = settings.compatibleEnchantments();
        inventory.setItem(CENTER, toggleItem(
            "Spear Enchanting",
            settings.enchantable(),
            "Global override for tables and anvils."
        ));
        int start = page * ENCHANTMENT_SLOTS.length;
        int end = Math.min(start + ENCHANTMENT_SLOTS.length, enchantments.size());
        for (int index = start; index < end; index++) {
            Enchantment enchantment = enchantments.get(index);
            int slot = ENCHANTMENT_SLOTS[index - start];
            EnchantmentRule rule = settings.enchantmentRule(enchantment);
            holder.enchantmentSlots().put(slot, enchantment.getKey());
            inventory.setItem(slot, item(
                settings.isAllowed(enchantment) ? Material.ENCHANTED_BOOK : Material.BOOK,
                enchantment.getKey().asString(),
                "Allowed: " + yesNo(rule.allowed()),
                "Maximum level: " + rule.maxLevel(),
                "Click to configure"
            ));
        }
        if (enchantments.isEmpty()) {
            inventory.setItem(13, item(
                Material.BARRIER,
                "No Compatible Enchantments",
                "Paper did not report any enchantments",
                "as valid for a spear."
            ));
        }
        if (page > 0) {
            inventory.setItem(38, item(Material.ARROW, "Previous Page", "Page " + page));
        }
        if (page + 1 < pageCount) {
            inventory.setItem(42, item(Material.ARROW, "Next Page", "Page " + (page + 2)));
        }
        player.openInventory(inventory);
    }

    private void openEnchantmentDetail(Player player, int page, NamespacedKey key) {
        Optional<Enchantment> enchantment = key == null
            ? Optional.empty()
            : settings.findCompatibleEnchantment(key.asString());
        if (enchantment.isEmpty()) {
            openEnchantments(player, page);
            return;
        }

        Inventory inventory = create(
            GuiPage.ENCHANTMENT_DETAIL,
            page,
            key,
            "Configure Enchantment"
        );
        EnchantmentRule rule = settings.enchantmentRule(enchantment.get());
        inventory.setItem(11, toggleItem(
            "Allow " + enchantment.get().getKey().asString(),
            rule.allowed(),
            "Only server-compatible enchantments appear."
        ));
        inventory.setItem(15, numericItem(
            Material.EXPERIENCE_BOTTLE,
            "Maximum Level",
            rule.maxLevel(),
            "Natural maximum: " + enchantment.get().getMaxLevel()
        ));
        inventory.setItem(CENTER, item(
            Material.ENCHANTED_BOOK,
            enchantment.get().getKey().asString(),
            "Configure allow-list and level cap."
        ));
        player.openInventory(inventory);
    }

    private void openVisuals(Player player) {
        Inventory inventory = create(GuiPage.VISUALS, 0, null, "Wielder Visuals");
        inventory.setItem(11, toggleItem(
            "Wielder Glow",
            settings.glow(),
            "Uses a colored scoreboard team."
        ));
        inventory.setItem(13, item(
            settings.color().icon(),
            "Shared Color: " + settings.color().displayName(),
            "Left-click: next color",
            "Right-click: previous color",
            "Also colors dropped spear names."
        ));
        inventory.setItem(15, toggleItem(
            "Tab-list Names",
            settings.tab(),
            "Colors inventory owners in the tab list."
        ));
        player.openInventory(inventory);
    }

    private void openReveal(Player player) {
        Inventory inventory = create(GuiPage.REVEAL, 0, null, "Position Reveal");
        inventory.setItem(11, toggleItem(
            "Position Reveal",
            settings.revealEnabled(),
            "Broadcast inventory owners' positions."
        ));
        inventory.setItem(15, numericItem(
            Material.CLOCK,
            "Reveal Interval",
            settings.revealInterval(),
            "seconds; minimum 5"
        ));
        player.openInventory(inventory);
    }

    private void openAnnouncements(Player player) {
        Inventory inventory = create(GuiPage.ANNOUNCEMENTS, 0, null, "Announcements");
        inventory.setItem(13, toggleItem(
            "Craft Announcements",
            settings.announcements(),
            "Covers crafts and tier-limit reached events."
        ));
        player.openInventory(inventory);
    }

    private void openTracking(Player player) {
        Inventory inventory = create(GuiPage.TRACKING, 0, null, "Tracking / Reload");
        inventory.setItem(11, item(
            Material.ENDER_CHEST,
            "Refresh Tracking",
            "Scan online inventories, ender chests,",
            "and nested shulker boxes."
        ));
        inventory.setItem(15, item(
            Material.REPEATER,
            "Reload Config",
            "Reload config.yml and restart tasks."
        ));
        inventory.setItem(CENTER, item(
            Material.CHEST,
            "Tracked Total",
            Integer.toString(tracker.snapshot().values().stream().mapToInt(Integer::intValue).sum())
        ));
        player.openInventory(inventory);
    }

    private Inventory create(
        GuiPage page,
        int enchantmentPage,
        NamespacedKey enchantmentKey,
        String title
    ) {
        ConfigGuiHolder holder = new ConfigGuiHolder(page, enchantmentPage, enchantmentKey);
        Inventory inventory = Bukkit.createInventory(
            holder,
            SIZE,
            Component.text(title, NamedTextColor.GOLD, TextDecoration.BOLD)
        );
        holder.setInventory(inventory);
        fillBorder(inventory);
        if (page != GuiPage.MAIN) {
            inventory.setItem(BACK, item(Material.ARROW, "Back", "Return to the previous menu."));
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

    private static ItemStack numericItem(
        Material material,
        String name,
        int value,
        String... details
    ) {
        List<String> lore = new ArrayList<>();
        lore.add("Current: " + value);
        lore.addAll(Arrays.asList(details));
        lore.add("");
        lore.add("Left-click: +1");
        lore.add("Right-click: -1");
        lore.add("Shift-click: ±10");
        return item(material, name, lore.toArray(String[]::new));
    }

    private static ItemStack toggleItem(String name, boolean enabled, String... details) {
        List<String> lore = new ArrayList<>();
        lore.add("Status: " + (enabled ? "Enabled" : "Disabled"));
        lore.addAll(Arrays.asList(details));
        lore.add("");
        lore.add("Click to toggle");
        return item(
            enabled ? Material.LIME_DYE : Material.RED_DYE,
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

    private void applyAndReopen(
        Player player,
        GuiPage page,
        int enchantmentPage,
        NamespacedKey key
    ) {
        plugin.applyConfigurationChanges();
        schedule(player, page, enchantmentPage, key);
    }

    private void schedule(Player player, GuiPage page, int enchantmentPage, NamespacedKey key) {
        Bukkit.getScheduler().runTask(
            plugin,
            () -> open(player, page, enchantmentPage, key)
        );
    }

    private int enchantmentPageCount() {
        return Math.max(
            1,
            (settings.compatibleEnchantments().size() + ENCHANTMENT_SLOTS.length - 1)
                / ENCHANTMENT_SLOTS.length
        );
    }

    private static int numericDelta(InventoryClickEvent event) {
        int step = event.isShiftClick() ? 10 : 1;
        if (event.isLeftClick()) {
            return step;
        }
        if (event.isRightClick()) {
            return -step;
        }
        return 0;
    }

    private static int indexOf(int[] values, int sought) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == sought) {
                return index;
            }
        }
        return -1;
    }

    private static String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }
}
