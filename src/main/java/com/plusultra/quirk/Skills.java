package com.plusultra.quirk;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Skills pasivas que se compran con puntos de skill (1 punto por nivel).
 * Hay skills generales (para todos) y skills unicas de cada quirk. Algunas exigen tener otra skill antes.
 */
public class Skills {
    public static final String ENERGY_UP = "energy_up";
    public static final String REGEN_UP = "regen_up";
    public static final String POWER_UP = "power_up";
    public static final String CONTROL = "control";
    public static final String DISSIPATE = "dissipate";
    public static final String ENDURANCE = "endurance";
    public static final String EFFICIENCY = "efficiency";
    public static final String MASTERY = "mastery";

    /** Efecto numerico de una skill (se suman todas las que tengas). NONE = efecto fijo programado aparte. */
    public enum Effect { NONE, POWER, COOLDOWN, COST, REGEN, ENERGY, STRAIN, TOGGLE }

    /**
     * @param quirk    "" = general; si no, solo disponible para ese quirk
     * @param requires id de la skill que debes tener antes ("" = ninguna)
     */
    public record Skill(String id, String name, String description, int cost, int minLevel,
                        String quirk, String requires, Effect effect, double value) {
        public boolean availableFor(String quirkId) { return quirk.isEmpty() || quirk.equals(quirkId); }

        /** Las skills "awk_" solo se pueden comprar con el quirk despertado. */
        public boolean awakenedOnly() { return id.startsWith("awk_"); }
    }

    public static final Map<String, Skill> ALL = new LinkedHashMap<>();

    static {
        // ---- Generales ----
        reg(new Skill(ENERGY_UP, "Reserva de energia", "+50 de energia maxima", 1, 3, "", "", Effect.NONE, 0));
        reg(new Skill(CONTROL, "Control del poder", "Acumulas 25% menos sobrecarga", 2, 6, "", "", Effect.NONE, 0));
        reg(new Skill(REGEN_UP, "Recuperacion rapida", "Regeneras energia mas rapido", 2, 6, "", "", Effect.NONE, 0));
        gen("combat_rhythm", "Ritmo de combate", "Tus recargas son 10% mas cortas", 2, 8, "", Effect.COOLDOWN, 0.10);
        reg(new Skill(DISSIPATE, "Disipacion", "La sobrecarga baja el doble de rapido", 2, 10, "", "", Effect.NONE, 0));
        reg(new Skill(POWER_UP, "Poder desatado", "+25% de poder en tus habilidades", 3, 10, "", "", Effect.NONE, 0));
        gen("deep_breath", "Segundo aire", "+0.08 de regeneracion de energia por tick", 2, 12, REGEN_UP, Effect.REGEN, 0.08);
        reg(new Skill(ENDURANCE, "Cuerpo templado", "Las penalizaciones por sobrecarga pegan la mitad", 3, 14, "", "", Effect.NONE, 0));
        reg(new Skill(EFFICIENCY, "Uso eficiente", "Tus habilidades cuestan 20% menos energia", 3, 18, "", "", Effect.NONE, 0));
        gen("deep_reserves", "Reservas profundas", "+80 de energia maxima", 3, 22, ENERGY_UP, Effect.ENERGY, 80);
        gen("aura_control1", "Control de aura", "Los modos activos gastan 15% menos energia", 2, 10, "", Effect.TOGGLE, 0.15);
        gen("aura_control2", "Aura serena", "Los modos activos gastan 15% menos energia (extra)", 3, 25, "aura_control1", Effect.TOGGLE, 0.15);
        gen("combo_master", "Maestro de combos", "Tus habilidades cuestan 10% menos energia", 3, 24, EFFICIENCY, Effect.COST, 0.10);
        reg(new Skill(MASTERY, "Maestria", "25% menos sobrecarga y te recuperas mejor", 5, 30, "", "", Effect.NONE, 0));

        // ---- Solo con el quirk despertado (permiten pasar del nivel 100 hasta el 150) ----
        gen("awk_power1", "Poder despierto", "+20% de poder", 4, 40, "", Effect.POWER, 0.20);
        gen("awk_power2", "Poder desbordado", "+25% de poder", 5, 70, "awk_power1", Effect.POWER, 0.25);
        gen("awk_power3", "Mas alla del limite", "+30% de poder", 6, 110, "awk_power2", Effect.POWER, 0.30);
        gen("awk_energy", "Pozo sin fondo", "+150 de energia maxima", 4, 50, "", Effect.ENERGY, 150);
        gen("awk_regen", "Flujo constante", "+0.15 de regeneracion de energia por tick", 4, 60, "awk_energy", Effect.REGEN, 0.15);
        gen("awk_cd1", "Instinto despierto", "Recargas 15% mas cortas", 4, 55, "", Effect.COOLDOWN, 0.15);
        gen("awk_cd2", "Reflejos perfectos", "Recargas 15% mas cortas", 5, 100, "awk_cd1", Effect.COOLDOWN, 0.15);
        gen("awk_strain", "Cuerpo adaptado", "25% menos sobrecarga", 4, 65, "", Effect.STRAIN, 0.25);
        gen("awk_cost", "Flujo perfecto", "Habilidades cuestan 10% menos", 5, 80, "", Effect.COST, 0.10);
        gen("awk_aura", "Aura despierta", "Los modos activos gastan 20% menos energia", 5, 90, "", Effect.TOGGLE, 0.20);

        // ---- Unicas de cada quirk (3 por quirk, en cadena) ----
        trio("one_for_all", "ofa",
                "Cuerpo heredado", "+10% de poder", Effect.POWER, 0.10,
                "Legado de los portadores", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12,
                "Plus Ultra!", "+20 de poder y 15% menos sobrecarga", Effect.POWER, 0.20);
        trio("half_cold_half_hot", "hch",
                "Equilibrio termico", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Mente fria, corazon ardiente", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Doble naturaleza", "+15% de poder", Effect.POWER, 0.15);
        trio("explosion", "exp",
                "Sudor estable", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Nitroglicerina", "+15% de poder", Effect.POWER, 0.15,
                "Siempre el numero uno", "+60 de energia maxima", Effect.ENERGY, 60);
        trio("hardening", "har",
                "Piel de roca", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Hombria", "+10% de poder", Effect.POWER, 0.10,
                "Inquebrantable", "+0.06 de regeneracion de energia", Effect.REGEN, 0.06);
        trio("zero_gravity", "zgr",
                "Estomago de acero", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Toque preciso", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Cero absoluto", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12);
        trio("dark_shadow", "dsh",
                "Pacto con la sombra", "+10% de poder", Effect.POWER, 0.10,
                "Dominio de la oscuridad", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Sombra desatada", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12);
        trio("copy", "cpy",
                "Ojo observador", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Memoria perfecta", "+60 de energia maxima", Effect.ENERGY, 60,
                "Copia superior", "+15% de poder", Effect.POWER, 0.15);
        trio("big_fists", "bfi",
                "Manos de acero", "+10% de poder", Effect.POWER, 0.10,
                "Golpe seguro", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Puño colosal", "+20% de poder", Effect.POWER, 0.20);
        trio("engine", "eng",
                "Refrigeracion", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Tubos de escape", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12,
                "Turbo", "+0.06 de regeneracion de energia", Effect.REGEN, 0.06);
        trio("frog", "fro",
                "Piel resistente", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Agilidad anfibia", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Instinto de rana", "Habilidades cuestan 10% menos", Effect.COST, 0.10);
        trio("acid", "aci",
                "Acido concentrado", "+10% de poder", Effect.POWER, 0.10,
                "Piel inmune", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Corrosion total", "+15% de poder", Effect.POWER, 0.15);
        trio("super_strength", "sup",
                "Musculos de acero", "+10% de poder", Effect.POWER, 0.10,
                "Resistencia", "+60 de energia maxima", Effect.ENERGY, 60,
                "Fuerza sin limites", "+20% de poder", Effect.POWER, 0.20);
        trio("hellflame", "hel",
                "Llama obstinada", "+10% de poder", Effect.POWER, 0.10,
                "Calor controlado", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Numero 1", "+15% de poder", Effect.POWER, 0.15);
        trio("fierce_wings", "fiw",
                "Plumas resistentes", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Velocidad maxima", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Alas rojas", "+15% de poder", Effect.POWER, 0.15);
        trio("permeation", "per",
                "Cuerpo ligero", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Reflejos", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Sonrisa de heroe", "+15% de poder", Effect.POWER, 0.15);
        trio("erasure", "era",
                "Ojos entrenados", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Tactica", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Heroe en las sombras", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12);
        trio("transform", "tra",
                "Obsesion", "+10% de poder", Effect.POWER, 0.10,
                "Sed de sangre", "+0.06 de regeneracion de energia", Effect.REGEN, 0.06,
                "Amor retorcido", "Recargas 12% mas cortas", Effect.COOLDOWN, 0.12);
        trio("cremation", "cre",
                "Piel quemada", "15% menos sobrecarga", Effect.STRAIN, 0.15,
                "Llama azul pura", "+15% de poder", Effect.POWER, 0.15,
                "Cenizas del pasado", "+60 de energia maxima", Effect.ENERGY, 60);
        trio("decay", "dcy",
                "Cinco dedos", "+10% de poder", Effect.POWER, 0.10,
                "Piel agrietada", "20% menos sobrecarga", Effect.STRAIN, 0.20,
                "Desintegracion total", "+20% de poder", Effect.POWER, 0.20);
        trio("overhaul", "ovh",
                "Reconstruccion", "Habilidades cuestan 10% menos", Effect.COST, 0.10,
                "Mente fria", "Recargas 10% mas cortas", Effect.COOLDOWN, 0.10,
                "Cirugia perfecta", "+15% de poder", Effect.POWER, 0.15);
    }

    private static void reg(Skill s) { ALL.put(s.id(), s); }

    private static void gen(String id, String name, String desc, int cost, int lvl, String requires, Effect e, double v) {
        reg(new Skill(id, name, desc, cost, lvl, "", requires, e, v));
    }

    private static void trio(String quirk, String key,
                             String n1, String d1, Effect e1, double v1,
                             String n2, String d2, Effect e2, double v2,
                             String n3, String d3, Effect e3, double v3) {
        reg(new Skill(key + "_1", n1, d1, 2, 5, quirk, "", e1, v1));
        reg(new Skill(key + "_2", n2, d2, 3, 15, quirk, key + "_1", e2, v2));
        reg(new Skill(key + "_3", n3, d3, 4, 25, quirk, key + "_2", e3, v3));
    }

    public static Skill get(String id) { return ALL.get(id); }
}
