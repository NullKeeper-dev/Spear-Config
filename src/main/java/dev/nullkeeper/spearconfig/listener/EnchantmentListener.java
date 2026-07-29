/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.listener;

import dev.nullkeeper.spearconfig.config.EnchantmentRule;
import dev.nullkeeper.spearconfig.config.PluginSettings;
import dev.nullkeeper.spearconfig.model.SpearTier;
import java.util.ArrayList;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class EnchantmentListener implements Listener {
    private final PluginSettings settings;

    public EnchantmentListener(PluginSettings settings) {
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (SpearTier.fromItem(event.getItem()).isEmpty()) {
            return;
        }

        EnchantmentOffer[] offers = event.getOffers();
        if (!settings.enchantable()) {
            event.setCancelled(true);
            clearOffers(offers);
            return;
        }

        for (int index = 0; index < offers.length; index++) {
            EnchantmentOffer offer = offers[index];
            if (offer == null || !settings.isAllowed(offer.getEnchantment())) {
                offers[index] = null;
                continue;
            }
            int maximum = settings.enchantmentRule(offer.getEnchantment()).maxLevel();
            offer.setEnchantmentLevel(Math.min(offer.getEnchantmentLevel(), maximum));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        if (SpearTier.fromItem(event.getItem()).isEmpty()) {
            return;
        }
        if (!settings.enchantable()) {
            event.setCancelled(true);
            event.getEnchanter().sendMessage(Component.text(
                "Spear enchanting is disabled.",
                NamedTextColor.RED
            ));
            return;
        }

        Map<Enchantment, Integer> additions = event.getEnchantsToAdd();
        for (Enchantment enchantment : new ArrayList<>(additions.keySet())) {
            if (!settings.isAllowed(enchantment)) {
                additions.remove(enchantment);
                continue;
            }
            int maximum = settings.enchantmentRule(enchantment).maxLevel();
            additions.computeIfPresent(enchantment, (ignored, level) -> Math.min(level, maximum));
        }

        if (additions.isEmpty()) {
            event.setCancelled(true);
            event.getEnchanter().sendMessage(Component.text(
                "None of that table's enchantments are allowed on spears.",
                NamedTextColor.RED
            ));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack result = event.getResult();
        if (result == null || SpearTier.fromItem(result).isEmpty()) {
            return;
        }

        Map<Enchantment, Integer> resultEnchantments = result.getEnchantments();
        if (!settings.enchantable() && !resultEnchantments.isEmpty()) {
            event.setResult(null);
            return;
        }

        ItemStack adjusted = result.clone();
        ItemMeta meta = adjusted.getItemMeta();
        boolean changed = false;
        for (Map.Entry<Enchantment, Integer> entry : resultEnchantments.entrySet()) {
            Enchantment enchantment = entry.getKey();
            if (!settings.isAllowed(enchantment)) {
                meta.removeEnchant(enchantment);
                changed = true;
                continue;
            }

            EnchantmentRule rule = settings.enchantmentRule(enchantment);
            if (entry.getValue() > rule.maxLevel()) {
                meta.removeEnchant(enchantment);
                meta.addEnchant(enchantment, rule.maxLevel(), true);
                changed = true;
            }
        }
        if (changed) {
            adjusted.setItemMeta(meta);
            event.setResult(adjusted);
        }
    }

    private static void clearOffers(EnchantmentOffer[] offers) {
        for (int index = 0; index < offers.length; index++) {
            offers[index] = null;
        }
    }
}
