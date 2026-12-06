package com.plusultra.quirk;

import java.util.List;

/** Un quirk (poder) con hasta 3 habilidades, una por tecla (Z, X, C). */
public record Quirk(String id, String name, List<Ability> abilities) {

    public Ability ability(int slot) {
        return slot >= 0 && slot < abilities.size() ? abilities.get(slot) : null;
    }
}
