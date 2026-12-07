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
                                        .mod(Attributes.JUMP_STRENGTH, 0.2, 0, MULT_TOTAL),
                                (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 2.5, 4)),
                        ab("Latigo Negro", "Jala enemigos; agachado te lanza hacia ellos. Contra un bloque te columpias (agachate para soltarte).", 8, 30, 100, Strain.BODY, 14,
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
                        ab("Pantalla de humo", "Nube de humo que ciega y frena a los enemigos cercanos.", 14, 35, 200, Strain.BODY, 12, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 c = p.position().add(0, 1, 0);
                            for (int k = 0; k < 3; k++) {
                                Scheduler.later(k * 6 + 1, () -> {
                                    Vfx.burst(l, ParticleTypes.LARGE_SMOKE, c, 50, 2.2, 0.02);
                                    Vfx.burst(l, ParticleTypes.CAMPFIRE_COSY_SMOKE, c, 12, 2.0, 0.01);
                                });
                            }
                            for (LivingEntity t : around(p, 6)) {
                                t.addEffect(Fx.eff(MobEffects.BLINDNESS, 100, 0));
                                t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                            }
                            p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 60, 1));
                            Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 1.0f, 0.6f);
                        }),
                        ab("Fa Jin", "Almacena fuerza (1er uso) y suelta un golpe enorme (2do uso).", 16, 30, 15, Strain.BODY, 10,
                                DekuQuirk::faJin),
                        ab("Sentido del peligro", "Marca con brillo a los enemigos cercanos durante 10 s.", 18, 30, 300, Strain.NONE, 0, (p, d) -> {
                            for (LivingEntity t : around(p, 24)) {
                                if (t instanceof Enemy) t.addEffect(Fx.eff(MobEffects.GLOWING, 200, 0));
                            }
                            Vfx.shockwave(Vfx.level(p), ParticleTypes.END_ROD, p.position().add(0, 0.3, 0), 8, 8);
                            p.displayClientMessage(Component.literal("Sentido del peligro: amenazas marcadas"), true);
                        }),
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
                                        .mod(Attributes.JUMP_STRENGTH, 0.5, 0, MULT_TOTAL),
                                (p, d) -> {
                                    Vfx.shockwave(Vfx.level(p), ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 5, 6);
                                    Vfx.sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.6f);
                                }),
                        awakened("Latigo Negro: Tormenta", "Latigos en todas direcciones: jalan, hieren y derriban.", 34, 80, 400, Strain.BODY, 35, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 c = p.position().add(0, 1, 0);
                            for (LivingEntity t : around(p, 10)) {
                                Vec3 tp = t.position().add(0, t.getBbHeight() / 2, 0);
                                Grapple.showRope(p, Grapple.WHIP, tp, t.getId(), 2, 10);
                                Vec3 pull = p.position().subtract(t.position()).normalize().scale(1.4);
                                t.setDeltaMovement(pull.x, 0.5, pull.z);
                                t.hurtMarked = true;
                                t.hurt(p.damageSources().playerAttack(p), (float) (16 * d.powerMultiplier()));
                                Vfx.impact(l, tp);
                            }
                            Vfx.shockwave(l, DARK, p.position().add(0, 0.3, 0), 6, 8);
                            Vfx.sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, 0.6f);
                        })
                ));
    }

    private static void blackwhip(ServerPlayer p, PlayerData d) {
        Grapple.whip(p, d, 20, Grapple.WHIP, 7);
    }

    /** Dos fases: primer uso carga, segundo uso suelta. Cuanto mas esperes (hasta 5 s), mas pega. */
    private static void faJin(ServerPlayer p, PlayerData d) {
        ServerLevel l = Vfx.level(p);
        long now = p.level().getGameTime();
        long start = d.getMark("fajin");
        if (start < 0 || now - start > 200) {
            d.setMark("fajin", now);
            Vfx.ring(l, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 0.2, 0), 1.2, 20);
            Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 0.8f, 0.7f);
            p.displayClientMessage(Component.literal("Fa Jin: fuerza almacenada. Usalo otra vez para soltarla."), true);
            return;
        }
        d.clearMark("fajin");
        double charge = Math.min(100, now - start) / 100.0;
        hit(p, d, 5, 2, 10 + 40 * charge, 1.0 + 2.0 * charge);
        Vfx.punch(p, GREEN, ParticleTypes.ELECTRIC_SPARK, 4.5, true);
        Vfx.shockwave(l, ParticleTypes.CRIT, p.position().add(0, 0.2, 0), 2 + 4 * charge, 6);
    }
}
