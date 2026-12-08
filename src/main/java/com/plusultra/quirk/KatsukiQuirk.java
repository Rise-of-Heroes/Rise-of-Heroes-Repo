package com.plusultra.quirk;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.plusultra.quirk.QuirkDsl.*;

/** Katsuki: Explosion. Sudor explosivo; abusar sobrecalienta. */
public class KatsukiQuirk {
    private static final DustParticleOptions ORANGE = Vfx.dust(1.0f, 0.55f, 0.1f, 1.6f);

    public static Quirk create() {
        return new Quirk("explosion", "Explosion (Katsuki)", "Explosion",
                "Sudor que explota. Mucho dano y movilidad aerea, pero sobrecalienta tus manos si abusas.",
                List.of(
                        ab("Explosion", "Explosion frontal con mucho empuje.", 1, 20, 30, Strain.HEAT, 12, (p, d) -> {
                            Vec3 c = front(p, 2.5);
                            for (LivingEntity t : aroundPoint(p, c, 2.5)) {
                                t.hurt(p.damageSources().playerAttack(p), (float) (8 * d.powerMultiplier()));
                                t.knockback(1.3, p.getX() - t.getX(), p.getZ() - t.getZ());
                                Vfx.impact(Vfx.level(p), t.position().add(0, 1, 0));
                            }
                            Vfx.burst(Vfx.level(p), ParticleTypes.EXPLOSION, c, 2, 0.3, 0);
                            Vfx.burst(Vfx.level(p), ORANGE, c, 30, 0.8, 0.1);
                            Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.4f);
                        }),
                        ab("Impulso explosivo", "Una explosion tras de ti te lanza hacia delante.", 2, 15, 60, Strain.HEAT, 10, (p, d) -> {
                            dash(p, 1.6, 0.35);
                            Vfx.burst(Vfx.level(p), ParticleTypes.EXPLOSION, p.position().add(0, 0.8, 0), 2, 0.2, 0);
                            Vfx.burst(Vfx.level(p), ParticleTypes.FLAME, p.position().add(0, 0.8, 0), 25, 0.4, 0.15);
                            Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.6f, 1.6f);
                        }),
                        ab("AP Shot", "Rafaga concentrada: perfora al enemigo que mires.", 5, 25, 60, Strain.HEAT, 14, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 from = p.getEyePosition().add(0, -0.3, 0);
                            Vec3 to = front(p, 16);
                            Vfx.travel(l, ORANGE, ParticleTypes.FLAME, from, to, 4, () -> {
                                for (LivingEntity t : targetsInFront(p, 16, 0.8)) {
                                    t.hurt(p.damageSources().playerAttack(p), (float) (14 * d.powerMultiplier()));
                                    Vfx.impact(l, t.position().add(0, 1, 0));
                                }
                                Vfx.burst(l, ParticleTypes.EXPLOSION, to, 1, 0.1, 0);
                            });
                            Vfx.sound(p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0f, 0.8f);
                        }),
                        toggle("Sudor ardiente", "Modo: manos listas, mas dano y velocidad.", 7, 15,
                                new Toggle(3.0, Strain.HEAT, 2.0, ParticleTypes.SMALL_FLAME)
                                        .mod(Attributes.ATTACK_DAMAGE, 3, 0.1, ADD)
                                        .mod(Attributes.MOVEMENT_SPEED, 0.12, 0, MULT_TOTAL),
                                (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.SMALL_FLAME, p.position().add(0, 0.2, 0), 2, 4)),
                        ab("Cegar", "Destello cegador que desorienta a los de al lado.", 9, 20, 120, Strain.HEAT, 8, (p, d) -> {
                            Vfx.burst(Vfx.level(p), ParticleTypes.FLASH, p.position().add(0, 1, 0), 1, 0, 0);
                            Vfx.burst(Vfx.level(p), ParticleTypes.FIREWORK, p.position().add(0, 1, 0), 40, 1.2, 0.2);
                            for (LivingEntity t : around(p, 6)) t.addEffect(Fx.eff(MobEffects.BLINDNESS, 80, 0));
                            Vfx.sound(p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0f, 1.0f);
                        }),
                        ab("Howitzer Impact", "Giras en el aire y estallas con fuerza en un solo golpe.", 12, 50, 140, Strain.HEAT, 25, (p, d) -> {
                            dash(p, 1.2, 0.5);
                            Scheduler.later(5, () -> {
                                ServerLevel l = Vfx.level(p);
                                Vfx.arc(p, ORANGE, 2.5, 340, 40, 1.0);
                                Vfx.burst(l, ParticleTypes.EXPLOSION, p.position().add(0, 1, 0), 3, 1, 0);
                                aroundHit(p, d, 4.5, 18, 1.8);
                                Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.0f);
                            });
                        }),
                        ab("Granada de sudor", "Lanza una esfera que explota al impactar.", 15, 35, 90, Strain.HEAT, 16, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 from = p.getEyePosition().add(0, -0.3, 0);
                            Vec3 to = front(p, 11);
                            Vfx.travel(l, ORANGE, ParticleTypes.LAVA, from, to, 7, () -> {
                                Vfx.burst(l, ParticleTypes.EXPLOSION_EMITTER, to, 1, 0, 0);
                                for (LivingEntity t : aroundPoint(p, to, 4)) {
                                    t.hurt(p.damageSources().playerAttack(p), (float) (16 * d.powerMultiplier()));
                                    t.knockback(1.5, to.x - t.getX() + 0.01, to.z - t.getZ());
                                }
                                Vfx.sound(l, to, SoundEvents.GENERIC_EXPLODE, 1.0f, 0.9f);
                            });
                        }),
                        ab("Propulsion explosiva", "Varias explosiones bajo tus pies te mantienen en el aire y te empujan hacia donde miras.", 14, 40, 150, Strain.HEAT, 20, (p, d) -> {
                            if (p.onGround()) p.setDeltaMovement(p.getDeltaMovement().add(0, 0.5, 0));
                            for (int i = 0; i < 7; i++) {
                                Scheduler.later(i * 4, () -> {
                                    Vec3 look = p.getLookAngle();
                                    p.setDeltaMovement(look.x * 0.7, 0.42 + Math.max(0, look.y) * 0.3, look.z * 0.7);
                                    p.hurtMarked = true;
                                    p.fallDistance = 0;
                                    Vec3 feet = p.position().add(0, 0.2, 0);
                                    Vfx.burst(Vfx.level(p), ParticleTypes.EXPLOSION, feet, 1, 0.1, 0);
                                    Vfx.burst(Vfx.level(p), ParticleTypes.FLAME, feet, 18, 0.3, 0.1);
                                    Vfx.burst(Vfx.level(p), ParticleTypes.SMOKE, feet, 10, 0.3, 0.05);
                                    Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.4f, 1.8f);
                                    for (LivingEntity t : around(p, 3)) t.hurt(p.damageSources().playerAttack(p), (float) (3 * d.powerMultiplier()));
                                });
                            }
                        }),
                        awakened("Stun Grenade Rain", "Lluvia de explosiones alrededor.", 22, 60, 220, Strain.HEAT, 30, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            for (int i = 0; i < 8; i++) {
                                Scheduler.later(i * 3, () -> {
                                    double a = Math.random() * Math.PI * 2, r = 1.5 + Math.random() * 4;
                                    Vec3 c = p.position().add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
                                    Vfx.burst(l, ParticleTypes.EXPLOSION, c, 2, 0.3, 0);
                                    Vfx.burst(l, ORANGE, c, 15, 0.6, 0.1);
                                    for (LivingEntity t : aroundPoint(p, c, 2.5)) {
                                        t.hurt(p.damageSources().playerAttack(p), (float) (7 * d.powerMultiplier()));
                                    }
                                    Vfx.sound(l, c, SoundEvents.GENERIC_EXPLODE, 0.6f, 1.3f);
                                });
                            }
                        }),
                        awakened("Canon AP", "Un cañon de gran potencia que arrasa el frente.", 28, 80, 300, Strain.HEAT, 35, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vfx.cone(p, ParticleTypes.FLAME, 14, 6, 10, 14);
                            Vfx.cone(p, ORANGE, 14, 5, 8, 14);
                            hit(p, d, 14, 2.5, 38, 3.0);
                            Vfx.burst(l, ParticleTypes.EXPLOSION_EMITTER, front(p, 12), 1, 0, 0);
                            Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.6f);
                        })
                ));
    }
}
