package com.plusultra.data;

/** Nombres y colores de rango (por nivel) y de reputacion (por karma). Sin clases de cliente: sirve en ambos lados. */
public class Titles {
    public static final int HERO_KARMA = 100;
    public static final int VILLAIN_KARMA = -100;

    public static String levelRank(int level) {
        if (level < 10) return "Novato";
        if (level < 25) return "Aprendiz";
        if (level < 50) return "Profesional";
        if (level < 75) return "Elite";
        return "Leyenda";
    }

    /** Color RGB (sin alfa). */
    public static int levelRankColor(int level) {
        if (level < 10) return 0xBDBDBD;
        if (level < 25) return 0x8BC34A;
        if (level < 50) return 0x4FC3F7;
        if (level < 75) return 0xBA68C8;
        return 0xFFC400;
    }

    /** Niveles de karma estilo inFAMOUS: -5 (Villano Supremo) ... 0 (Civil) ... +5 (Heroe Numero 1). */
    private static final int[] TIER_AT = {100, 250, 500, 800, 1000};
    private static final String[] HERO_NAMES = {"Voluntario", "Guardian", "Campeon", "Heroe", "Heroe Numero 1"};
    private static final String[] VILLAIN_NAMES = {"Maton", "Forajido", "Infame", "Villano", "Villano Supremo"};
    private static final int[] HERO_COLORS = {0x9CCC65, 0x66BB6A, 0x26C6DA, 0x42A5F5, 0xFFD54F};
    private static final int[] VILLAIN_COLORS = {0xFFAB91, 0xFF7043, 0xE53935, 0xB71C1C, 0xB388FF};

    public static int karmaTier(int karma) {
        int tier = 0;
        for (int i = 0; i < TIER_AT.length; i++) {
            if (karma >= TIER_AT[i]) tier = i + 1;
            else if (karma <= -TIER_AT[i]) tier = -(i + 1);
        }
        return tier;
    }

    public static String karmaTitle(int karma) {
        int tier = karmaTier(karma);
        if (tier == 0) return "Civil";
        return tier > 0 ? HERO_NAMES[tier - 1] : VILLAIN_NAMES[-tier - 1];
    }

    /** Color RGB (sin alfa). */
    public static int karmaColor(int karma) {
        int tier = karmaTier(karma);
        if (tier == 0) return 0xCCCCCC;
        return tier > 0 ? HERO_COLORS[tier - 1] : VILLAIN_COLORS[-tier - 1];
    }

    public static boolean isHero(int karma) { return karma >= HERO_KARMA; }

    public static boolean isVillain(int karma) { return karma <= VILLAIN_KARMA; }
}
