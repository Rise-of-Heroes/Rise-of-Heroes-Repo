package com.plusultra.quirk;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/** Efectos de pocion SIN particulas (para que los poderes no se llenen de burbujas de pocion). */
public class Fx {

    /** Sin particulas, pero con icono en pantalla (para efectos que el jugador debe ver). */
    public static MobEffectInstance eff(Holder<MobEffect> effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, duration, amplifier, false, false, true);
    }

    /** Sin particulas y sin icono (para efectos internos de los modos activables). */
    public static MobEffectInstance silent(Holder<MobEffect> effect, int duration, int amplifier) {
        return new MobEffectInstance(effect, duration, amplifier, false, false, false);
    }
}
