package com.soulscombat.core;

import java.util.List;

/** A weapon category's attack chains. Loaded from data/&lt;ns&gt;/movesets/&lt;name&gt;.json. */
public record Moveset(String itemTag, List<AttackDefinition> light, List<AttackDefinition> heavy) {

    public Moveset {
        if (itemTag == null || itemTag.isBlank()) throw new IllegalArgumentException("itemTag is missing");
        if (light == null || light.isEmpty()) throw new IllegalArgumentException("light chain is empty");
        if (heavy == null || heavy.isEmpty()) throw new IllegalArgumentException("heavy chain is empty");
        light = List.copyOf(light);
        heavy = List.copyOf(heavy);
    }

    public List<AttackDefinition> chain(AttackType type) {
        return type == AttackType.LIGHT ? light : heavy;
    }
}
