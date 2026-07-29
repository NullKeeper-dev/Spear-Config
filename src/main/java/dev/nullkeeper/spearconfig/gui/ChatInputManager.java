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
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ChatInputManager implements Listener {
    private static final long TIMEOUT_TICKS = 20L * 60L;

    private final SpearConfigPlugin plugin;
    private final Map<UUID, PendingInput> pendingInputs = new ConcurrentHashMap<>();

    public ChatInputManager(SpearConfigPlugin plugin) {
        this.plugin = plugin;
    }

    public void requestInteger(
        Player player,
        String label,
        int minimum,
        int maximum,
        IntConsumer onValue,
        Runnable reopen
    ) {
        PendingInput pending = new PendingInput(
            minimum,
            maximum,
            onValue,
            reopen
        );
        pendingInputs.put(player.getUniqueId(), pending);
        player.closeInventory();
        player.sendMessage(Component.text(
            "Enter " + label + " in chat (" + minimum + "–" + maximum
                + "), or type cancel.",
            NamedTextColor.YELLOW
        ));

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!pendingInputs.remove(player.getUniqueId(), pending)) {
                return;
            }
            if (player.isOnline()) {
                player.sendMessage(Component.text(
                    "Numeric input timed out.",
                    NamedTextColor.RED
                ));
                pending.reopen().run();
            }
        }, TIMEOUT_TICKS);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingInput pending = pendingInputs.get(player.getUniqueId());
        if (pending == null) {
            return;
        }
        event.setCancelled(true);

        String input = PlainTextComponentSerializer.plainText()
            .serialize(event.message())
            .trim();
        if ("cancel".equalsIgnoreCase(input)) {
            if (pendingInputs.remove(player.getUniqueId(), pending)) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    player.sendMessage(Component.text(
                        "Numeric input cancelled.",
                        NamedTextColor.GRAY
                    ));
                    pending.reopen().run();
                });
            }
            return;
        }

        Integer value = parseInteger(input);
        if (value == null || value < pending.minimum() || value > pending.maximum()) {
            Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(Component.text(
                "Enter a whole number from " + pending.minimum() + " to "
                    + pending.maximum() + ", or type cancel.",
                NamedTextColor.RED
            )));
            return;
        }

        if (pendingInputs.remove(player.getUniqueId(), pending)) {
            Bukkit.getScheduler().runTask(plugin, () -> pending.onValue().accept(value));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingInputs.remove(event.getPlayer().getUniqueId());
    }

    public void clear() {
        pendingInputs.clear();
    }

    private static Integer parseInteger(String input) {
        try {
            return Integer.valueOf(input);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private record PendingInput(
        int minimum,
        int maximum,
        IntConsumer onValue,
        Runnable reopen
    ) {
    }
}
