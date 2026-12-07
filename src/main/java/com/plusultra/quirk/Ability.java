package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.server.level.ServerPlayer;

/**
 * Una habilidad de un quirk. Puede ser:
 *  - instantanea (toggle == null): se usa, gasta energia, tiene recarga y suma "strainAmount" de sobrecarga;
 *  - un modo activable (toggle != null): se enciende y se apaga a voluntad (ver Toggle).
 *
 * @param strain         tipo de sobrecarga que genera al usarla (NONE = ninguna)
 * @param requires       indice (en la lista del quirk) de la habilidad que hay que dominar antes (-1 = ninguna)
 * @param awakenedOnly   si es true, ademas del nivel necesita que el quirk este despertado
 */
public record Ability(String name, String description, int minLevel, int energyCost, int cooldownTicks,
                      Strain strain, int strainAmount, boolean awakenedOnly, Toggle toggle, Action action, int requires) {

    @FunctionalInterface
    public interface Action {
        void use(ServerPlayer player, PlayerData data);
    }

    public static final Action NOTHING = (p, d) -> { };

    public boolean isToggle() { return toggle != null; }

    /** Usos necesarios de la habilidad previa para considerarla dominada. */
    public static final int MASTERY_USES = 10;

    /** Copia de esta habilidad que exige dominar la habilidad de indice idx. */
    public Ability after(int idx) {
        return new Ability(name, description, minLevel, energyCost, cooldownTicks, strain, strainAmount,
                awakenedOnly, toggle, action, idx);
    }

    public boolean levelOk(PlayerData d) {
        return d.getLevel() >= minLevel && (!awakenedOnly || d.isAwakened());
    }

    public boolean unlockedFor(PlayerData d) {
        return levelOk(d) && (requires < 0 || d.getUses(requires) >= MASTERY_USES);
    }

    /** Texto del requisito, para menus. */
    public String requirement() {
        return awakenedOnly ? "Nv." + minLevel + " + Despertar" : "Nv." + minLevel;
    }

    /** Texto corto de lo que falta para desbloquearla, para el HUD. */
    public String lockText(PlayerData d) {
        if (!levelOk(d)) return awakenedOnly && d.getLevel() >= minLevel ? "Despertar" : "Nv." + minLevel;
        return "Dominar";
    }

    /** Tipo de sobrecarga que usa (de la habilidad o de su modo activable). */
    public Strain effectiveStrain() {
        return toggle != null ? toggle.strain() : strain;
    }
}
