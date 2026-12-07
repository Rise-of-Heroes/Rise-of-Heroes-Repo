package com.plusultra.quirk;

import java.util.List;

/** Un quirk (poder): nombre, descripcion para el menu de eleccion y sus habilidades (se equipan 6 a la vez). */
public record Quirk(String id, String name, String shortName, String description, List<Ability> abilities) {

    public Ability ability(int index) {
        return index >= 0 && index < abilities.size() ? abilities.get(index) : null;
    }
}
