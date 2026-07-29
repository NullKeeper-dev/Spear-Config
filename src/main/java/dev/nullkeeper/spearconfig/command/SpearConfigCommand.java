/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.command;

import dev.nullkeeper.spearconfig.SpearConfigPlugin;
import dev.nullkeeper.spearconfig.config.EnchantmentRule;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.gui.ConfigGui;
import dev.nullkeeper.spearconfig.model.AttackType;
import dev.nullkeeper.spearconfig.model.DisplayColor;
import dev.nullkeeper.spearconfig.model.SpearTier;
import dev.nullkeeper.spearconfig.service.SpearTracker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;

public final class SpearConfigCommand implements CommandExecutor, TabCompleter {
    private static final List<String> ROOTS = List.of(
        "gui",
        "reload",
        "refresh",
        "set",
        "toggle",
        "enchantlevel",
        "whitelist"
    );
    private static final List<String> SET_OPTIONS = List.of(
        "limit",
        "cooldown",
        "revealinterval",
        "color"
    );
    private static final List<String> TOGGLE_OPTIONS = List.of(
        "limit",
        "cooldown",
        "blockmobdrop",
        "enchantable",
        "glow",
        "tab",
        "reveal",
        "announcements"
    );

    private final SpearConfigPlugin plugin;
    private final PluginSettings settings;
    private final SpearTracker tracker;
    private final ConfigGui gui;

    public SpearConfigCommand(
        SpearConfigPlugin plugin,
        PluginSettings settings,
        SpearTracker tracker,
        ConfigGui gui
    ) {
        this.plugin = plugin;
        this.settings = settings;
        this.tracker = tracker;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission("spearconfig.admin")) {
            error(sender, "You do not have permission to use Spear Config.");
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "gui" -> openGui(sender);
            case "reload" -> reload(sender);
            case "refresh" -> refresh(sender);
            case "set" -> set(sender, args);
            case "toggle" -> toggle(sender, args);
            case "enchantlevel" -> enchantLevel(sender, args);
            case "whitelist" -> whitelist(sender, args);
            default -> {
                error(sender, "Unknown subcommand. Use /spearconfig for help.");
                yield true;
            }
        };
    }

    private boolean openGui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            error(sender, "Only a player can open the settings GUI.");
            return true;
        }
        gui.openMain(player);
        return true;
    }

    private boolean reload(CommandSender sender) {
        plugin.reloadPluginConfiguration();
        success(sender, "Reloaded config.yml and restarted configuration-dependent tasks.");
        return true;
    }

    private boolean refresh(CommandSender sender) {
        Map<SpearTier, Integer> refreshed = plugin.refreshTrackedSpears();
        String summary = Arrays.stream(SpearTier.values())
            .map(tier -> tier.key() + "=" + refreshed.getOrDefault(tier, 0))
            .collect(Collectors.joining(", "));
        success(sender, "Refreshed online inventories, ender chests, and nested shulkers: " + summary);
        return true;
    }

    private boolean set(CommandSender sender, String[] args) {
        if (args.length < 2) {
            error(sender, "Usage: /spearconfig set <limit|cooldown|revealinterval|color> ...");
            return true;
        }
        return switch (args[1].toLowerCase(Locale.ROOT)) {
            case "limit" -> setLimit(sender, args);
            case "cooldown" -> setCooldown(sender, args);
            case "revealinterval" -> setRevealInterval(sender, args);
            case "color" -> setColor(sender, args);
            default -> {
                error(sender, "Unknown setting. Choose limit, cooldown, revealinterval, or color.");
                yield true;
            }
        };
    }

    private boolean setLimit(CommandSender sender, String[] args) {
        if (args.length != 4) {
            error(sender, "Usage: /spearconfig set limit <tier> <amount>");
            return true;
        }
        Optional<SpearTier> tier = SpearTier.fromKey(args[2]);
        Integer amount = nonNegativeInteger(args[3]);
        if (tier.isEmpty() || amount == null) {
            error(sender, "Use a valid tier and a whole amount of 0 or more.");
            return true;
        }

        plugin.getConfig().set("limits." + tier.get().key() + ".amount", amount);
        plugin.applyConfigurationChanges();
        success(
            sender,
            "Set the " + tier.get().key() + " spear limit to " + amount
                + "; its master switch is " + enabledText(settings.limitEnabled(tier.get())) + "."
        );
        return true;
    }

    private boolean setCooldown(CommandSender sender, String[] args) {
        if (args.length != 4) {
            error(sender, "Usage: /spearconfig set cooldown <jab|lunge> <seconds>");
            return true;
        }
        Optional<AttackType> type = AttackType.fromKey(args[2]);
        Integer seconds = nonNegativeInteger(args[3]);
        if (type.isEmpty() || seconds == null) {
            error(sender, "Use jab or lunge and a whole number of seconds 0 or greater.");
            return true;
        }

        plugin.getConfig().set("cooldown." + type.get().key() + ".seconds", seconds);
        plugin.applyConfigurationChanges();
        success(
            sender,
            "Set the " + type.get().key() + " cooldown to " + seconds
                + " seconds; its master switch is "
                + enabledText(settings.cooldownEnabled(type.get())) + "."
        );
        return true;
    }

    private boolean setRevealInterval(CommandSender sender, String[] args) {
        if (args.length != 3) {
            error(sender, "Usage: /spearconfig set revealinterval <seconds>");
            return true;
        }
        Integer seconds = nonNegativeInteger(args[2]);
        if (seconds == null || seconds < PluginSettings.MINIMUM_REVEAL_INTERVAL) {
            error(sender, "The reveal interval must be at least 5 seconds.");
            return true;
        }

        plugin.getConfig().set("reveal.interval", seconds);
        plugin.applyConfigurationChanges();
        success(sender, "Set the reveal interval to " + seconds + " seconds.");
        return true;
    }

    private boolean setColor(CommandSender sender, String[] args) {
        if (args.length != 3) {
            error(sender, "Usage: /spearconfig set color <color>");
            return true;
        }
        Optional<DisplayColor> color = DisplayColor.fromKey(args[2]);
        if (color.isEmpty()) {
            error(sender, "Unknown color. Use tab completion to see supported colors.");
            return true;
        }

        plugin.getConfig().set("color", color.get().name());
        plugin.applyConfigurationChanges();
        success(sender, "Set the shared spear color to " + color.get().displayName() + ".");
        return true;
    }

    private boolean toggle(CommandSender sender, String[] args) {
        if (args.length < 2 || !TOGGLE_OPTIONS.contains(args[1].toLowerCase(Locale.ROOT))) {
            error(sender, "Usage: /spearconfig toggle <setting> [tier|attack|announcement-mode]");
            return true;
        }

        String option = args[1].toLowerCase(Locale.ROOT);
        if ("limit".equals(option)) {
            return toggleLimit(sender, args);
        }
        if ("cooldown".equals(option)) {
            return toggleCooldown(sender, args);
        }
        if ("announcements".equals(option) && args.length == 3) {
            return toggleAnnouncementMode(sender, args);
        }
        if (args.length != 2) {
            error(sender, "That toggle does not accept another argument.");
            return true;
        }

        if ("announcements".equals(option)) {
            boolean enabled = !(settings.chatAnnouncements() && settings.titleAnnouncements());
            plugin.getConfig().set("announcements.chat", enabled);
            plugin.getConfig().set("announcements.title", enabled);
            plugin.applyConfigurationChanges();
            success(sender, "All announcement modes are now " + enabledText(enabled) + ".");
            return true;
        }

        String path = switch (option) {
            case "blockmobdrop" -> "blockMobDrop";
            case "reveal" -> "reveal.enabled";
            default -> option;
        };
        boolean enabled = !plugin.getConfig().getBoolean(path);
        plugin.getConfig().set(path, enabled);
        plugin.applyConfigurationChanges();
        success(sender, option + " is now " + enabledText(enabled) + ".");
        return true;
    }

    private boolean toggleLimit(CommandSender sender, String[] args) {
        if (args.length != 3) {
            error(sender, "Usage: /spearconfig toggle limit <tier>");
            return true;
        }
        Optional<SpearTier> tier = SpearTier.fromKey(args[2]);
        if (tier.isEmpty()) {
            error(sender, "Choose wood, stone, copper, iron, gold, diamond, or netherite.");
            return true;
        }

        boolean enabled = !settings.limitEnabled(tier.get());
        plugin.getConfig().set("limits." + tier.get().key() + ".enabled", enabled);
        plugin.applyConfigurationChanges();
        success(
            sender,
            tier.get().displayName() + " spear limits are now " + enabledText(enabled) + "."
        );
        return true;
    }

    private boolean toggleCooldown(CommandSender sender, String[] args) {
        if (args.length != 3) {
            error(sender, "Usage: /spearconfig toggle cooldown <jab|lunge>");
            return true;
        }
        Optional<AttackType> type = AttackType.fromKey(args[2]);
        if (type.isEmpty()) {
            error(sender, "Choose jab or lunge.");
            return true;
        }

        boolean enabled = !settings.cooldownEnabled(type.get());
        plugin.getConfig().set("cooldown." + type.get().key() + ".enabled", enabled);
        plugin.applyConfigurationChanges();
        success(sender, type.get().displayName() + " cooldowns are now " + enabledText(enabled) + ".");
        return true;
    }

    private boolean toggleAnnouncementMode(CommandSender sender, String[] args) {
        String mode = args[2].toLowerCase(Locale.ROOT);
        String path;
        boolean current;
        if ("chat".equals(mode)) {
            path = "announcements.chat";
            current = settings.chatAnnouncements();
        } else if ("title".equals(mode)) {
            path = "announcements.title";
            current = settings.titleAnnouncements();
        } else {
            error(sender, "Usage: /spearconfig toggle announcements <chat|title>");
            return true;
        }

        boolean enabled = !current;
        plugin.getConfig().set(path, enabled);
        plugin.applyConfigurationChanges();
        success(sender, mode + " announcements are now " + enabledText(enabled) + ".");
        return true;
    }

    private boolean enchantLevel(CommandSender sender, String[] args) {
        if (args.length != 3) {
            error(sender, "Usage: /spearconfig enchantlevel <enchantment> <max-level>");
            return true;
        }
        Optional<Enchantment> enchantment = settings.findCompatibleEnchantment(args[1]);
        Integer level = positiveInteger(args[2]);
        if (enchantment.isEmpty()) {
            error(sender, "That enchantment is not reported as spear-compatible by this server.");
            return true;
        }
        if (!settings.isAllowed(enchantment.get())) {
            error(sender, "Allow that enchantment before setting its maximum level.");
            return true;
        }
        if (level == null || level > enchantment.get().getMaxLevel()) {
            error(sender, "Choose a level from 1 to " + enchantment.get().getMaxLevel() + ".");
            return true;
        }

        plugin.getConfig().set(
            PluginSettings.enchantmentPath(enchantment.get().getKey()) + ".maxLevel",
            level
        );
        plugin.applyConfigurationChanges();
        success(sender, "Set " + enchantmentName(enchantment.get()) + " max level to " + level + ".");
        return true;
    }

    private boolean whitelist(CommandSender sender, String[] args) {
        if (args.length < 2) {
            error(sender, "Usage: /spearconfig whitelist <add|remove|list> [enchantment]");
            return true;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if ("list".equals(action)) {
            return listWhitelist(sender, args);
        }
        if (args.length != 3 || (!"add".equals(action) && !"remove".equals(action))) {
            error(sender, "Usage: /spearconfig whitelist <add|remove> <enchantment>");
            return true;
        }

        Optional<Enchantment> enchantment = settings.findCompatibleEnchantment(args[2]);
        if (enchantment.isEmpty()) {
            error(sender, "That enchantment is not reported as spear-compatible by this server.");
            return true;
        }

        boolean allowed = "add".equals(action);
        plugin.getConfig().set(
            PluginSettings.enchantmentPath(enchantment.get().getKey()) + ".allowed",
            allowed
        );
        plugin.applyConfigurationChanges();
        success(
            sender,
            (allowed ? "Allowed " : "Blocked ") + enchantmentName(enchantment.get()) + " on spears."
        );
        return true;
    }

    private boolean listWhitelist(CommandSender sender, String[] args) {
        if (args.length != 2) {
            error(sender, "Usage: /spearconfig whitelist list");
            return true;
        }
        List<String> allowed = settings.compatibleEnchantments().stream()
            .filter(settings::isAllowed)
            .map(enchantment -> {
                EnchantmentRule rule = settings.enchantmentRule(enchantment);
                return enchantmentName(enchantment) + " (max " + rule.maxLevel() + ")";
            })
            .toList();
        success(
            sender,
            allowed.isEmpty()
                ? "No spear enchantments are currently allowed."
                : "Allowed spear enchantments: " + String.join(", ", allowed)
        );
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("Spear Config commands:", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/spearconfig gui", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/spearconfig reload | refresh", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text(
            "/spearconfig set <limit|cooldown|revealinterval|color> ...",
            NamedTextColor.YELLOW
        ));
        sender.sendMessage(Component.text(
            "/spearconfig toggle <setting> [tier|attack|announcement-mode]",
            NamedTextColor.YELLOW
        ));
        sender.sendMessage(Component.text(
            "  limit <tier> | cooldown <jab|lunge> | announcements <chat|title>",
            NamedTextColor.GRAY
        ));
        sender.sendMessage(Component.text(
            "/spearconfig enchantlevel <enchantment> <max-level>",
            NamedTextColor.YELLOW
        ));
        sender.sendMessage(Component.text(
            "/spearconfig whitelist <add|remove|list> ...",
            NamedTextColor.YELLOW
        ));
    }

    @Override
    public List<String> onTabComplete(
        CommandSender sender,
        Command command,
        String alias,
        String[] args
    ) {
        if (!sender.hasPermission("spearconfig.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return partial(args[0], ROOTS);
        }

        String root = args[0].toLowerCase(Locale.ROOT);
        if ("set".equals(root)) {
            return completeSet(args);
        }
        if ("toggle".equals(root)) {
            return completeToggle(args);
        }
        if ("enchantlevel".equals(root)) {
            if (args.length == 2) {
                return partial(args[1], enchantmentKeys(true));
            }
            if (args.length == 3) {
                return partial(args[2], List.of("1"));
            }
        }
        if ("whitelist".equals(root)) {
            if (args.length == 2) {
                return partial(args[1], List.of("add", "remove", "list"));
            }
            if (args.length == 3 && "add".equalsIgnoreCase(args[1])) {
                return partial(args[2], enchantmentKeys(false));
            }
            if (args.length == 3 && "remove".equalsIgnoreCase(args[1])) {
                return partial(args[2], enchantmentKeys(true));
            }
        }
        return List.of();
    }

    private List<String> completeSet(String[] args) {
        if (args.length == 2) {
            return partial(args[1], SET_OPTIONS);
        }
        if (args.length == 3) {
            return switch (args[1].toLowerCase(Locale.ROOT)) {
                case "limit" -> partial(
                    args[2],
                    Arrays.stream(SpearTier.values()).map(SpearTier::key).toList()
                );
                case "cooldown" -> partial(
                    args[2],
                    Arrays.stream(AttackType.values()).map(AttackType::key).toList()
                );
                case "revealinterval" -> partial(args[2], List.of("5", "60", "300"));
                case "color" -> partial(
                    args[2],
                    Arrays.stream(DisplayColor.values()).map(DisplayColor::key).toList()
                );
                default -> List.of();
            };
        }
        if (args.length == 4 && "limit".equalsIgnoreCase(args[1])) {
            return partial(args[3], List.of("0", "1", "10"));
        }
        if (args.length == 4 && "cooldown".equalsIgnoreCase(args[1])) {
            return partial(args[3], List.of("0", "1", "5"));
        }
        return List.of();
    }

    private List<String> completeToggle(String[] args) {
        if (args.length == 2) {
            return partial(args[1], TOGGLE_OPTIONS);
        }
        if (args.length == 3) {
            return switch (args[1].toLowerCase(Locale.ROOT)) {
                case "limit" -> partial(
                    args[2],
                    Arrays.stream(SpearTier.values()).map(SpearTier::key).toList()
                );
                case "cooldown" -> partial(
                    args[2],
                    Arrays.stream(AttackType.values()).map(AttackType::key).toList()
                );
                case "announcements" -> partial(args[2], List.of("chat", "title"));
                default -> List.of();
            };
        }
        return List.of();
    }

    private List<String> enchantmentKeys(boolean allowed) {
        return settings.compatibleEnchantments().stream()
            .filter(enchantment -> settings.isAllowed(enchantment) == allowed)
            .map(SpearConfigCommand::enchantmentName)
            .toList();
    }

    private static List<String> partial(String token, List<String> values) {
        String normalized = token.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(normalized)) {
                matches.add(value);
            }
        }
        return matches;
    }

    private static String enchantmentName(Enchantment enchantment) {
        return "minecraft".equals(enchantment.getKey().getNamespace())
            ? enchantment.getKey().getKey()
            : enchantment.getKey().asString();
    }

    private static Integer nonNegativeInteger(String value) {
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 ? parsed : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Integer positiveInteger(String value) {
        Integer parsed = nonNegativeInteger(value);
        return parsed != null && parsed > 0 ? parsed : null;
    }

    private static String enabledText(boolean enabled) {
        return enabled ? "enabled" : "disabled";
    }

    private static void success(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.GREEN));
    }

    private static void error(CommandSender sender, String message) {
        sender.sendMessage(Component.text(message, NamedTextColor.RED));
    }
}
