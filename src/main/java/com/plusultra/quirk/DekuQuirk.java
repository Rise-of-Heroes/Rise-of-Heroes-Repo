package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.plusultra.quirk.QuirkDsl.*;

/** Deku: One For All. Fuerza bruta mas tecnicas heredadas (latigo negro, flotar, humo, Fa Jin...). */
public class DekuQuirk {
    private static final DustParticleOptions GREEN = Vfx.dust(0.3f, 1.0f, 0.4f, 1.4f);
    private static final DustParticleOptions MINT = Vfx.dust(0.15f, 1.0f, 0.55f, 1.5f);
    private static final DustParticleOptions DARK = Vfx.dust(0.08f, 0.05f, 0.12f, 1.8f);

    public static Quirk create() {
        return new Quirk("one_for_all", "One For All (Deku)", "One For All",
                "Un poder que se acumula y crece contigo. Fuerza bruta, velocidad y tecnicas heredadas: latigo negro, flotar, humo, Fa Jin y mas.",
                List.of(
                        ab("Smash", "Golpe potente con gran empuje.", 1, 20, 40, Strain.BODY, 10, (p, d) -> {
                            hit(p, d, 4, 1.5, 8, 1.2);
                            Vfx.punch(p, GREEN, ParticleTypes.ELECTRIC_SPARK, 3.5, false);
                        }),
                        toggle("Full Cowl", "Modo: mas velocidad, salto y fuerza. Gasta energia.", 4, 15,
                                new Toggle(3.0, Strain.BODY, 1.2, ParticleTypes.ELECTRIC_SPARK)
                                        .mod(Attributes.MOVEMENT_SPEED, 0.25, 0.004, MULT_TOTAL)
                                        .mod(Attributes.ATTACK_DAMAGE, 3, 0.1, ADD)
                                        .mod(Attributes.JUMP_STRENGTH, 0.2, 0, MULT_TOTAL)
                                        .group("cowl")
                                        .lightning(MINT, 2),
                                (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 2.5, 4)),
                        ab("Latigo Negro", "Amarra y jala enemigos sin hacerles dano; agachado te lanza hacia ellos. Contra un bloque te columpias casi sin limite; la recarga empieza al tocar el suelo.", 8, 30, 100, Strain.BODY, 14,
                                DekuQuirk::blackwhip),
                        toggle("Flotar", "Modo: gravedad casi nula y sin dano de caida.", 10, 10,
                                new Toggle(2.0, Strain.NAUSEA, 2.0, ParticleTypes.CLOUD)
                                        .mod(Attributes.GRAVITY, -0.75, 0, MULT_TOTAL)
                                        .mod(Attributes.SAFE_FALL_DISTANCE, 40, 0, ADD),
                                Ability.NOTHING),
                        ab("Delaware Smash", "Golpe devastador de gran alcance y onda de choque.", 12, 70, 240, Strain.BODY, 30, (p, d) -> {
                            hit(p, d, 8, 3, 25, 3.0);
                            Vfx.punch(p, GREEN, ParticleTypes.ELECTRIC_SPARK, 7, true);
                            Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, front(p, 5), 5, 6);
                            Vfx.sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.5f);
                        }),
                        ab("Pantalla de humo", "Enorme nube de humo (6 s) que ciega, frena y hace perder el objetivo a los enemigos; dentro de ella tu vas rapido y oculto.", 14, 35, 200, Strain.BODY, 12, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            final Vec3 c = p.position().add(0, 0.5, 0);
                            final double radius = 7;
                            Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 1.0f, 0.6f);
                            for (int k = 0; k < 30; k++) {
                                Scheduler.later(k * 4 + 1, () -> {
                                    // Humo denso a ras de suelo (no tapa tu vista) y columnas que suben
                                    Vfx.burst(l, ParticleTypes.LARGE_SMOKE, c.add(0, 0.6, 0), 45, radius * 0.45, 0.01);
                                    Vfx.burst(l, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.add(0, 0.3, 0), 6, radius * 0.4, 0.02);
                                    Vfx.burst(l, ParticleTypes.CLOUD, c.add(0, 1.2, 0), 10, radius * 0.4, 0.01);
                                    for (LivingEntity t : aroundPoint(p, c, radius)) {
                                        if (t.position().distanceTo(c) > radius) continue;
                                        t.addEffect(Fx.eff(MobEffects.BLINDNESS, 40, 0));
                                        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                                        if (t instanceof net.minecraft.world.entity.Mob m && m.getTarget() == p) m.setTarget(null);
                                    }
                                    if (p.position().distanceTo(c) <= radius) {
                                        p.addEffect(Fx.silent(MobEffects.MOVEMENT_SPEED, 30, 2));
                                        p.addEffect(Fx.silent(MobEffects.INVISIBILITY, 30, 0));
                                    }
                                });
                            }
                        }),
                        ab("Fa Jin", "1er uso: activa la carga; tu movimiento (agacharte, golpear el aire, correr) llena la barra. 2do uso: golpe enorme. Con otra tecnica la potencia.", 16, 30, 15, Strain.BODY, 10,
                                DekuQuirk::faJin),
                        ab("Sentido del peligro", "PASIVO: cada 40 s detecta y marca a los enemigos a menos de 30 bloques, sin que lo actives.", 18, 0, 0, Strain.NONE, 0, (p, d) ->
                                p.displayClientMessage(Component.literal("Sentido del peligro es pasivo: cada 40 s detecta enemigos a 30 bloques."), true)),
                        ab("Shoot Style", "Patada aerea: te lanzas hacia delante y golpeas.", 22, 45, 120, Strain.BODY, 18, (p, d) -> {
                            Vec3 start = p.position().add(0, 0.8, 0);
                            dash(p, 1.4, 0.5);
                            Scheduler.later(4, () -> {
                                hit(p, d, 3.5, 2, 13, 1.5);
                                Vfx.line(Vfx.level(p), GREEN, start, p.position().add(0, 0.8, 0), 14);
                                Vfx.burst(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 20, 0.5, 0.3);
                            });
                            Vfx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.8f);
                        }),
                        ab("St. Louis Smash", "Patada giratoria que barre todo el frente.", 26, 50, 160, Strain.BODY, 24, (p, d) -> {
                            hit(p, d, 5, 3.5, 14, 1.6);
                            Vfx.arc(p, GREEN, 3.5, 170, 30, 1.0);
                            Vfx.arc(p, ParticleTypes.ELECTRIC_SPARK, 2.5, 170, 24, 1.2);
                            Vfx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.7f);
                        }),
                        toggleA("Full Cowl 100%", "Modo supremo: fuerza, velocidad y defensa al maximo.", 30, 30,
                                new Toggle(6.0, Strain.BODY, 3.0, ParticleTypes.ELECTRIC_SPARK)
                                        .mod(Attributes.MOVEMENT_SPEED, 0.6, 0.004, MULT_TOTAL)
                                        .mod(Attributes.ATTACK_DAMAGE, 8, 0.2, ADD)
                                        .mod(Attributes.ARMOR, 6, 0, ADD)
                                        .mod(Attributes.KNOCKBACK_RESISTANCE, 0.5, 0, ADD)
                                        .mod(Attributes.JUMP_STRENGTH, 0.5, 0, MULT_TOTAL)
                                        .group("cowl")
                                        .lightning(MINT, 4),
                                (p, d) -> {
                                    Vfx.shockwave(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 5, 6);
                                    Vfx.sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
                                }),
                        ab("Patadas aereas", "Patada que te impulsa en el aire. 4 usos separados (10 s) antes de recargar; con Flotar llegas mas lejos.", 20, 12, 8, Strain.BODY, 5,
                                DekuQuirk::airKicks),
                        awakened("Latigo Negro: Tormenta", "Latigos en todas direcciones: jalan y amarran a todos los enemigos cercanos.", 34, 80, 400, Strain.BODY, 35, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 c = p.position().add(0, 1, 0);
                            for (LivingEntity t : around(p, 10)) {
                                Vec3 tp = t.position().add(0, t.getBbHeight() / 2, 0);
                                Grapple.showRope(p, Grapple.WHIP, tp, t.getId(), 2, 80);
                                Vec3 pull = p.position().subtract(t.position()).normalize().scale(1.4);
                                t.setDeltaMovement(pull.x, 0.5, pull.z);
                                t.hurtMarked = true;
                                Grapple.bind(t, 70);
                                Vfx.impact(l, tp);
                            }
                            Vfx.shockwave(l, DARK, p.position().add(0, 0.3, 0), 6, 8);
                            Vfx.sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.6f);
                        })
                ));
    }

    private static void blackwhip(ServerPlayer p, PlayerData d) {
        Grapple.whip(p, d, 20, Grapple.WHIP, 7);
        double boost = d.getPowerBoost();
        if (boost > 0) {
            // Fa Jin + Latigo Negro: gran impulso hacia donde miras (adelante o arriba)
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(look.scale(1.1 + 1.5 * boost).add(0, 0.3 + 0.4 * boost, 0));
            p.hurtMarked = true;
            p.fallDistance = 0;
            Vfx.burst(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 30, 0.5, 0.3);
            Vfx.sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.8f);
        }
    }

    /** Una patada en el aire. Tienes 4 usos (separados) antes de que empiece la recarga. */
    private static void airKicks(ServerPlayer p, PlayerData d) {
        long now = p.level().getGameTime();
        int n = (int) Math.max(0, d.getMark("kicks"));
        long first = d.getMark("kicks_t");
        if (n == 0 || first < 0 || now - first > 200) {
            n = 0;
            d.setMark("kicks_t", now);
        }
        n++;

        Quirk q = Quirks.get(d.getQuirk());
        boolean floating = false;
        for (int i = 0; q != null && i < PlayerData.MAX_ABILITIES; i++) {
            Ability ab = q.ability(i);
            if (ab != null && ab.name().equals("Flotar") && d.isToggleActive(i)) floating = true;
        }
        double power = floating ? 1.25 : 0.95;
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * power, look.y * power * 0.8 + (p.onGround() ? 0.5 : 0.18), look.z * power);
        p.hurtMarked = true;
        p.fallDistance = 0;
        hit(p, d, 3.4, 1.6, 6, 0.6);
        Vfx.arc(p, GREEN, 2.5, 140, 18, 0.9);
        Vfx.burst(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.6, 0), 14, 0.3, 0.2);
        Vfx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.2f);

        if (n >= 4) {
            d.setMark("kicks", 0);
            int idx = idxOf(q, "Patadas aereas");
            if (idx >= 0) d.setCooldown(idx, now + (long) (140 * d.cooldownFactor()));
            p.displayClientMessage(Component.literal("Patadas aereas 4/4: recargando"), true);
        } else {
            d.setMark("kicks", n);
            p.displayClientMessage(Component.literal("Patadas aereas " + n + "/4"), true);
        }
    }

    /** Sentido del peligro pasivo: cada 40 s detecta a los enemigos que esten a menos de 30 bloques. */
    public static void dangerTick(ServerPlayer p, PlayerData d) {
        Quirk q = Quirks.get(d.getQuirk());
        if (q == null || !q.id().equals("one_for_all")) return;
        int idx = idxOf(q, "Sentido del peligro");
        if (idx < 0 || !q.ability(idx).unlockedFor(d)) return;
        long now = p.level().getGameTime();
        if (d.getMark("danger") > now) return;
        LivingEntity nearest = null;
        int count = 0;
        for (LivingEntity t : around(p, 30)) {
            if (!(t instanceof Enemy) || t.distanceTo(p) > 30) continue;
            count++;
            t.addEffect(Fx.eff(MobEffects.GLOWING, 200, 0));
            if (nearest == null || t.distanceToSqr(p) < nearest.distanceToSqr(p)) nearest = t;
        }
        if (nearest == null) return; // la recarga de 40 s solo corre cuando detecta algo
        d.setMark("danger", now + 800);
        d.addUse(idx);
        p.displayClientMessage(Component.literal("!! Sentido del peligro: " + count + " enemigo(s), el mas cercano a "
                + (int) nearest.distanceTo(p) + " bloques !!"), true);
        Vfx.shockwave(Vfx.level(p), ParticleTypes.END_ROD, p.position().add(0, 0.3, 0), 6, 8);
        Vfx.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 0.5f);
    }

    /** Primer uso: activa el modo de carga. Con la barra llena de movimiento, el siguiente uso suelta el golpe. */
    private static void faJin(ServerPlayer p, PlayerData d) {
        ServerLevel l = Vfx.level(p);
        long now = p.level().getGameTime();
        if (!FaJin.armed(d, now)) {
            FaJin.arm(d, now);
            Vfx.ring(l, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 1.2, 20);
            Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 0.8f, 0.7f);
            p.displayClientMessage(Component.literal("Fa Jin ACTIVADO: agachate, golpea el aire o corre para cargar. Usalo otra vez para soltarlo."), true);
            return;
        }
        double charge = FaJin.charge(d);
        if (charge < 0.2) {
            FaJin.disarm(d);
            p.displayClientMessage(Component.literal("Fa Jin desactivado (sin carga)."), true);
            return;
        }
        FaJin.clear(d);
        hit(p, d, 5, 2, 10 + 40 * charge, 1.0 + 2.0 * charge);
        Vfx.punch(p, GREEN, ParticleTypes.ELECTRIC_SPARK, 4.5, true);
        Vfx.shockwave(l, ParticleTypes.CRIT, p.position().add(0, 0.2, 0), 2 + 4 * charge, 6);
    }

    private static int idxOf(Quirk q, String name) {
        for (int i = 0; q != null && i < q.abilities().size(); i++) if (q.ability(i).name().equals(name)) return i;
        return -1;
    }
}
