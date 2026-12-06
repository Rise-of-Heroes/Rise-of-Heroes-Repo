package com.plusultra.quirk;

import java.util.LinkedHashMap;
import java.util.Map;

/** Skills pasivas que se compran con puntos de skill (1 punto por nivel). */
public class Skills {
    public static final String ENERGY_UP = "energy_up";
    public static final String REGEN_UP = "regen_up";
    public static final String POWER_UP = "power_up";

    public record Skill(String id, String name, String description, int cost, int minLevel) {}

    public static final Map<String, Skill> ALL = new LinkedHashMap<>();

    static {
        register(new Skill(ENERGY_UP, "Reserva de energia", "+50 de energia maxima", 1, 3));
        register(new Skill(REGEN_UP, "Recuperacion rapida", "Regeneras energia mas rapido", 2, 6));
        register(new Skill(POWER_UP, "Poder desatado", "+25% de poder en tus habilidades", 3, 10));
    }

    private static void register(Skill s) { ALL.put(s.id(), s); }

    public static Skill get(String id) { return ALL.get(id); }
}
