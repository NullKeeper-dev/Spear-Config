/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.gui;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class ConfigGuiHolder implements InventoryHolder {
    private final GuiPage page;
    private final int enchantmentPage;
    private final NamespacedKey enchantmentKey;
    private final Map<Integer, NamespacedKey> enchantmentSlots = new HashMap<>();
    private Inventory inventory;

    ConfigGuiHolder(GuiPage page, int enchantmentPage, NamespacedKey enchantmentKey) {
        this.page = page;
        this.enchantmentPage = enchantmentPage;
        this.enchantmentKey = enchantmentKey;
    }

    public GuiPage page() {
        return page;
    }

    public int enchantmentPage() {
        return enchantmentPage;
    }

    public NamespacedKey enchantmentKey() {
        return enchantmentKey;
    }

    public Map<Integer, NamespacedKey> enchantmentSlots() {
        return enchantmentSlots;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
