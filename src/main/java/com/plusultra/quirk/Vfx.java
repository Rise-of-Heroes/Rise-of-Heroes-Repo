package com.plusultra.quirk;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Coreografia visual de los ataques (todo con particulas y sonidos de Minecraft, sin texturas propias):
 * lineas, anillos, ondas de choque, arcos de golpe, rayos que viajan y explosiones.
 */
public class Vfx {

    // ---------- Basicos ----------

    public static ServerLevel level(ServerPlayer p) { return (ServerLevel) p.level(); }

    /** Particula de polvo de color (r, g, b entre 0 y 1). */
    public static DustParticleOptions dust(float r, float g, float b, float scale) {
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    public static void sound(ServerLevel l, Vec3 pos, SoundEvent s, float volume, float pitch) {
        l.playSound(null, pos.x, pos.y, pos.z, s, SoundSource.PLAYERS, volume, pitch);
    }

    /** Variante para sonidos registrados como Holder (segun la version de Minecraft algunos lo son). */
    public static void sound(ServerLevel l, Vec3 pos, Holder<SoundEvent> s, float volume, float pitch) {
        sound(l, pos, s.value(), volume, pitch);
    }

    public static void sound(ServerPlayer p, Holder<SoundEvent> s, float volume, float pitch) {
        sound(level(p), p.position(), s.value(), volume, pitch);
    }

    public static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        sound(level(p), p.position(), s, volume, pitch);
    }

    /** Estallido de particulas en un punto. speed > 0 las lanza hacia afuera. */
    public static void burst(ServerLevel l, ParticleOptions t, Vec3 c, int count, double spread, double speed) {
        l.sendParticles(t, c.x, c.y, c.z, count, spread, spread, spread, speed);
    }

    // ---------- Formas ----------

    /** Linea de particulas entre dos puntos. */
    public static void line(ServerLevel l, ParticleOptions t, Vec3 from, Vec3 to, int steps) {
        steps = Math.max(1, steps);
        for (int i = 0; i <= steps; i++) {
            Vec3 v = from.lerp(to, i / (double) steps);
            l.sendParticles(t, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
    }

    /** Anillo horizontal. */
    public static void ring(ServerLevel l, ParticleOptions t, Vec3 c, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            l.sendParticles(t, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    /** Onda de choque: anillos que se expanden durante varios ticks. */
    public static void shockwave(ServerLevel l, ParticleOptions t, Vec3 c, double maxRadius, int ticks) {
        for (int k = 1; k <= ticks; k++) {
            double r = maxRadius * k / ticks;
            Scheduler.later(k, () -> ring(l, t, c, r, (int) (14 + r * 9)));
        }
    }

    /** Media luna delante del jugador (como el trazo de un golpe o una patada). */
    public static void arc(ServerPlayer p, ParticleOptions t, double radius, double sweepDegrees, int points, double height) {
        ServerLevel l = level(p);
        double yaw = Math.toRadians(p.getYRot());
        for (int i = 0; i < points; i++) {
            double off = Math.toRadians(-sweepDegrees / 2 + sweepDegrees * i / Math.max(1, points - 1));
            double a = yaw + off;
            double x = p.getX() - Math.sin(a) * radius;
            double z = p.getZ() + Math.cos(a) * radius;
            l.sendParticles(t, x, p.getY() + height, z, 1, 0, 0, 0, 0);
        }
    }

    /** Cono de particulas delante del jugador (fuego, hielo, humo). */
    public static void cone(ServerPlayer p, ParticleOptions t, double length, double halfAngleDegrees, int rays, int steps) {
        ServerLevel l = level(p);
        Vec3 origin = p.getEyePosition().add(0, -0.3, 0);
        double yaw = Math.toRadians(p.getYRot());
        double pitch = Math.toRadians(p.getXRot());
        for (int r = 0; r < rays; r++) {
            double frac = rays == 1 ? 0 : (r / (double) (rays - 1)) * 2 - 1;
            double a = yaw + Math.toRadians(halfAngleDegrees) * frac;
            Vec3 dir = new Vec3(-Math.sin(a) * Math.cos(pitch), -Math.sin(pitch), Math.cos(a) * Math.cos(pitch));
            line(l, t, origin, origin.add(dir.scale(length)), steps);
        }
    }

    /** Rayo que avanza tick a tick desde from hacia to; al llegar ejecuta onEnd. */
    public static void travel(ServerLevel l, ParticleOptions t, ParticleOptions head, Vec3 from, Vec3 to, int ticks, Runnable onEnd) {
        ticks = Math.max(1, ticks);
        for (int k = 1; k <= ticks; k++) {
            Vec3 a = from.lerp(to, (k - 1) / (double) ticks);
            Vec3 b = from.lerp(to, k / (double) ticks);
            int steps = Math.max(2, (int) (a.distanceTo(b) * 3));
            Scheduler.later(k, () -> {
                line(l, t, a, b, steps);
                burst(l, head, b, 4, 0.1, 0.02);
            });
        }
        Scheduler.later(ticks + 1, onEnd);
    }

    // ---------- Combinaciones listas ----------

    /** Golpe con estela: linea hasta el alcance, arco, anillo e impacto en la punta, y sonido. */
    public static void punch(ServerPlayer p, ParticleOptions main, ParticleOptions spark, double reach, boolean big) {
        ServerLevel l = level(p);
        Vec3 from = p.getEyePosition().add(0, -0.4, 0);
        Vec3 to = from.add(p.getLookAngle().scale(reach));
        line(l, main, from, to, (int) (reach * 5));
        burst(l, spark, to, big ? 30 : 14, 0.35, 0.25);
        ring(l, spark, to, big ? 1.6 : 0.9, big ? 24 : 14);
        arc(p, spark, Math.min(reach, 3.0), big ? 150 : 100, big ? 22 : 14, 1.0);
        sound(p, big ? net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_KNOCKBACK : net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_STRONG,
                1.0f, big ? 0.8f : 1.1f);
        if (big) sound(p, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6f, 1.4f);
    }

    /** Marca de impacto sobre un objetivo golpeado. */
    public static void impact(ServerLevel l, Vec3 pos) {
        burst(l, ParticleTypes.CRIT, pos, 10, 0.3, 0.35);
        burst(l, ParticleTypes.ENCHANTED_HIT, pos, 6, 0.3, 0.3);
        burst(l, ParticleTypes.POOF, pos, 3, 0.2, 0.05);
    }
}
