/*
 * Spear Config
 * Copyright (C) 2026 NullKeeper-dev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 */
package dev.nullkeeper.spearconfig.model;

import java.util.Locale;
import java.util.Optional;

public enum AttackType {
    JAB("jab", "Jab"),
    LUNGE("lunge", "Lunge");

    private final String key;
    private final String displayName;

    AttackType(String key, String displayName) {
        this.key = key;
        this.displayName = displayName;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<AttackType> fromKey(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        for (AttackType type : values()) {
            if (type.key.equals(normalized)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
