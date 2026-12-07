package com.plusultra.quirk;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Modo activable (mejora personal): se enciende una vez y dura hasta que el jugador lo apague
 * (o se acabe la energia, o se sobrecargue). Gasta energia y suma sobrecarga cada segundo.
 * Los bonos se aplican como atributos (sin particulas de pocion).
 */
public final class Toggle {

    /** amount(nivel) = base + perLevel * (nivel - 1) */
    public record Mod(Holder<Attribute> attribute, double base, double perLevel, AttributeModifier.Operation operation) {
        public double amount(int level) { return base + perLevel * (level - 1); }
    }

    /** Efecto de pocion silencioso que se mantiene mientras el modo este activo. */
    public record Eff(Holder<MobEffect> effect, int amplifier) {}

    private final List<Mod> mods = new ArrayList<>();
    private final List<Eff> effects = new ArrayList<>();
    private final double drainPerSecond;
    private final Strain strain;
    private final double strainPerSecond;
    private final ParticleOptions aura;

    public Toggle(double drainPerSecond, Strain strain, double strainPerSecond, ParticleOptions aura) {
        this.drainPerSecond = drainPerSecond;
        this.strain = strain;
        this.strainPerSecond = strainPerSecond;
        this.aura = aura;
    }

    public Toggle mod(Holder<Attribute> attribute, double base, double perLevel, AttributeModifier.Operation op) {
        mods.add(new Mod(attribute, base, perLevel, op));
        return this;
    }

    public Toggle eff(Holder<MobEffect> effect, int amplifier) {
        effects.add(new Eff(effect, amplifier));
        return this;
    }

    public List<Mod> mods() { return mods; }
    public List<Eff> effects() { return effects; }
    public double drainPerSecond() { return drainPerSecond; }
    public Strain strain() { return strain; }
    public double strainPerSecond() { return strainPerSecond; }
    public ParticleOptions aura() { return aura; }
}
