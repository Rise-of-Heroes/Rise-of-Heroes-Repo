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

/** Shoto: Half-Cold Half-Hot. Hielo (sobrecarga FRIO) y fuego (sobrecarga CALOR). */
public class ShotoQuirk {
    private static final DustParticleOptions ICE = Vfx.dust(0.6f, 0.9f, 1.0f, 1.5f);
    private static final DustParticleOptions FIRE = Vfx.dust(1.0f, 0.4f, 0.1f, 1.5f);

    public static Quirk create() {
        return new Quirk("half_cold_half_hot", "Half-Cold Half-Hot (Shoto)", "Half-Cold Half-Hot",
                "Hielo a la derecha, fuego a la izquierda. Abusar de un lado te sobrecalienta o te congela; alternar los compensa.",
                List.of(
                        ab("Pilar de hielo", "Una ola de hielo avanza y congela al frente.", 1, 20, 40, Strain.COLD, 14, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
                            for (int i = 1; i <= 8; i++) {
                                final int k = i;
                                Scheduler.later(i, () -> {
                                    Vec3 c = p.position().add(dir.scale(k));
                                    Vfx.burst(l, ParticleTypes.SNOWFLAKE, c.add(0, 1, 0), 14, 0.4, 0.1);
                                    Vfx.burst(l, ICE, c.add(0, 0.5 + k * 0.15, 0), 10, 0.3, 0.05);
                                    Vfx.burst(l, ParticleTypes.ITEM_SNOWBALL, c.add(0, 1.5, 0), 6, 0.3, 0.05);
                                });
                            }
                            for (LivingEntity t : hit(p, d, 9, 1.8, 7, 0.8)) {
                                t.setTicksFrozen(t.getTicksRequiredToFreeze() + 120);
                                t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                            }
                            Vfx.sound(p, SoundEvents.GLASS_BREAK, 1.0f, 0.6f);
                        }),
                        ab("Llamarada", "Cono de fuego que quema todo el frente.", 1, 20, 40, Strain.HEAT, 14, (p, d) -> {
                            Vfx.cone(p, ParticleTypes.FLAME, 7, 22, 12, 7);
                            Vfx.cone(p, FIRE, 6, 18, 8, 6);
                            for (LivingEntity t : hit(p, d, 7, 2.2, 7, 0.5)) t.igniteForSeconds(5);
                            Vfx.sound(p, SoundEvents.BLAZE_SHOOT, 1.0f, 0.7f);
                        }),
                        ab("Camino de hielo", "Te deslizas sobre hielo y ganas velocidad un momento.", 3, 15, 100, Strain.COLD, 10, (p, d) -> {
                            dash(p, 1.3, 0.1);
                            p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 60, 2));
                            Vfx.line(Vfx.level(p), ICE, p.position(), p.position().add(p.getLookAngle().scale(8).multiply(1, 0, 1)), 24);
                            Vfx.burst(Vfx.level(p), ParticleTypes.SNOWFLAKE, p.position().add(0, 0.2, 0), 30, 0.6, 0.1);
                        }),
                        toggle("Armadura de fuego", "Modo: aura ardiente, mas dano y resistencia al fuego.", 6, 15,
                                new Toggle(3.0, Strain.HEAT, 2.0, ParticleTypes.FLAME)
                                        .mod(Attributes.ATTACK_DAMAGE, 3, 0.1, ADD)
                                        .eff(MobEffects.FIRE_RESISTANCE, 0),
                                (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.FLAME, p.position().add(0, 0.2, 0), 2.5, 4)),
                        toggle("Escudo de hielo", "Modo: armadura y resistencia al empuje.", 8, 15,
                                new Toggle(3.0, Strain.COLD, 2.0, ParticleTypes.SNOWFLAKE)
                                        .mod(Attributes.ARMOR, 6, 0.1, ADD)
                                        .mod(Attributes.KNOCKBACK_RESISTANCE, 0.4, 0, ADD),
                                (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.SNOWFLAKE, p.position().add(0, 0.2, 0), 2.5, 4)),
                        ab("Muro de hielo", "Un muro de nieve y hielo te protege y frena a los enemigos.", 10, 35, 160, Strain.COLD, 18, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 c = front(p, 3).add(0, -1, 0);
                            for (int i = 0; i < 6; i++) {
                                final int k = i;
                                Scheduler.later(i, () -> Vfx.ring(l, ICE, c.add(0, k * 0.6, 0), 2.2, 18));
                            }
                            for (LivingEntity t : aroundPoint(p, c, 3)) {
                                t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                                t.knockback(1.2, p.getX() - t.getX(), p.getZ() - t.getZ());
                            }
                            Vfx.sound(p, SoundEvents.GLASS_BREAK, 1.0f, 0.5f);
                        }),
                        ab("Lanza de fuego", "Un proyectil de fuego que explota al impactar.", 13, 30, 80, Strain.HEAT, 18, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 from = p.getEyePosition().add(0, -0.3, 0);
                            Vec3 to = front(p, 14);
                            Vfx.travel(l, FIRE, ParticleTypes.FLAME, from, to, 8, () -> {
                                Vfx.burst(l, ParticleTypes.EXPLOSION, to, 3, 0.5, 0);
                                Vfx.burst(l, ParticleTypes.FLAME, to, 50, 1.0, 0.15);
                                for (LivingEntity t : aroundPoint(p, to, 3)) {
                                    t.hurt(p.damageSources().playerAttack(p), (float) (12 * d.powerMultiplier()));
                                    t.igniteForSeconds(6);
                                }
                                Vfx.sound(l, to, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.3f);
                            });
                        }),
                        ab("Tormenta de nieve", "Nevada que ralentiza y congela alrededor.", 16, 40, 200, Strain.COLD, 22, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            for (int i = 0; i < 10; i++) {
                                Scheduler.later(i * 3, () -> Vfx.burst(l, ParticleTypes.SNOWFLAKE, p.position().add(0, 2, 0), 40, 3.5, 0.02));
                            }
                            for (LivingEntity t : around(p, 7)) {
                                t.setTicksFrozen(t.getTicksRequiredToFreeze() + 160);
                                t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 120, 2));
                                t.hurt(p.damageSources().playerAttack(p), (float) (6 * d.powerMultiplier()));
                            }
                        }),
                        ab("Explosion termica", "Hielo y fuego a la vez: onda de vapor que lanza a todos.", 20, 50, 240, Strain.HEAT, 25, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vfx.shockwave(l, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 7, 8);
                            Vfx.shockwave(l, ParticleTypes.FLAME, p.position().add(0, 0.5, 0), 5, 8);
                            Vfx.shockwave(l, ParticleTypes.SNOWFLAKE, p.position().add(0, 1, 0), 6, 8);
                            aroundHit(p, d, 7, 16, 2.2);
                            d.addStrain(Strain.COLD, -15);
                            Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 1.0f, 1.2f);
                        }),
                        awakened("Flashfire Fist", "Un puño llameante que arrasa en linea recta.", 25, 70, 240, Strain.HEAT, 30, (p, d) -> {
                            hit(p, d, 9, 2.5, 30, 2.5);
                            Vfx.punch(p, FIRE, ParticleTypes.FLAME, 8, true);
                            Vfx.cone(p, ParticleTypes.FLAME, 9, 10, 10, 9);
                            Vfx.sound(p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.0f, 1.0f);
                        }),
                        awakened("Gran Cascada de Hielo", "Un glaciar enorme arrasa el frente.", 30, 80, 300, Strain.COLD, 32, (p, d) -> {
                            ServerLevel l = Vfx.level(p);
                            Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
                            for (int i = 1; i <= 14; i++) {
                                final int k = i;
                                Scheduler.later(i, () -> {
                                    Vec3 c = p.position().add(dir.scale(k));
                                    Vfx.ring(l, ICE, c.add(0, k * 0.2, 0), 1.8, 12);
                                    Vfx.burst(l, ParticleTypes.SNOWFLAKE, c.add(0, 2, 0), 20, 1.2, 0.1);
                                });
                            }
                            for (LivingEntity t : hit(p, d, 14, 3.5, 30, 1.5)) {
                                t.setTicksFrozen(t.getTicksRequiredToFreeze() + 240);
                                t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 160, 3));
                            }
                            Vfx.sound(p, SoundEvents.GLASS_BREAK, 1.2f, 0.4f);
                        })
                ));
    }
}
