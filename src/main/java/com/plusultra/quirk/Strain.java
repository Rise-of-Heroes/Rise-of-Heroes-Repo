package com.plusultra.quirk;

/** Tipos de sobrecarga: se acumulan al usar habilidades y al llegar a 100 causan una penalizacion. */
public enum Strain {
    NONE("Ninguna", "-", 0xAAAAAA),
    HEAT("Sobrecalentamiento", "CALOR", 0xFF7043),
    COLD("Congelamiento", "FRIO", 0x4FC3F7),
    BODY("Tension corporal", "CUERPO", 0xE0A060),
    MIND("Descontrol", "MENTE", 0xB388FF),
    NAUSEA("Nauseas", "MAREO", 0x9CCC65);

    public final String label;
    public final String shortLabel;
    /** Color RGB (sin alfa). */
    public final int color;

    Strain(String label, String shortLabel, int color) {
        this.label = label;
        this.shortLabel = shortLabel;
        this.color = color;
    }
}
