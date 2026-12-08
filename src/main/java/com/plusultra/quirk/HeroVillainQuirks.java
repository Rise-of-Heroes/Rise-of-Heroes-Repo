package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

import static com.plusultra.quirk.QuirkDsl.*;

/** Heroes y villanos: Endeavor, Hawks, Mirio, Aizawa, Toga, Dabi, Shigaraki y Overhaul. */
public class HeroVillainQuirks {
    private static final DustParticleOptions RED_FIRE = Vfx.dust(1.0f, 0.3f, 0.05f, 1.6f);
    private static final DustParticleOptions BLUE_FIRE = Vfx.dust(0.2f, 0.6f, 1.0f, 1.6f);
    private static final DustParticleOptions FEATHER = Vfx.dust(0.9f, 0.15f, 0.12f, 1.2f);
    private static final DustParticleOptions GOLD = Vfx.dust(1.0f, 0.85f, 0.3f, 1.4f);
    private static final DustParticleOptions BLOOD = Vfx.dust(0.8f, 0.0f, 0.15f, 1.4f);
    private static final DustParticleOptions ASH = Vfx.dust(0.55f, 0.55f, 0.6f, 1.6f);
    private static final DustParticleOptions VIOLET = Vfx.dust(0.45f, 0.25f, 0.8f, 1.6f);
    private static final DustParticleOptions SCARF = Vfx.dust(0.85f, 0.85f, 0.8f, 1.4f);

    public static List<Quirk> all() {
        return List.of(hellflame(), fierceWings(), permeation(), erasure(), transform(), cremation(), decay(), overhaul());
    }

    // ---------- Utilidades ----------

    private static void cone(ServerPlayer p, PlayerData d, double range, double dmg, double knock,
                             ParticleOptions a, ParticleOptions b, Consumer<LivingEntity> on) {
        Vfx.cone(p, a, range, 22, 12, (int) range);
        Vfx.cone(p, b, range * 0.85, 18, 8, (int) (range * 0.85));
        for (LivingEntity t : hit(p, d, range, 2.2, dmg, knock)) on.accept(t);
    }

    private static void ball(ServerPlayer p, PlayerData d, double range, int ticks, ParticleOptions trail,
                             ParticleOptions head, double radius, double dmg, Consumer<LivingEntity> on) {
        ServerLevel l = Vfx.level(p);
        Vec3 to = front(p, range);
        Vfx.travel(l, trail, head, p.getEyePosition().add(0, -0.3, 0), to, ticks, () -> {
            Vfx.burst(l, ParticleTypes.EXPLOSION, to, 2, 0.4, 0);
            Vfx.burst(l, trail, to, 40, radius * 0.5, 0.12);
            for (LivingEntity t : aroundPoint(p, to, radius)) {
                t.hurt(p.damageSources().playerAttack(p), (float) (dmg * d.powerMultiplier()));
                on.accept(t);
            }
            Vfx.sound(l, to, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.2f);
        });
    }

    /** Onda de picos que avanza por el suelo hacia delante. */
    private static void groundWave(ServerPlayer p, PlayerData d, int length, double width, double dmg,
                                   ParticleOptions dust, ParticleOptions extra, Consumer<LivingEntity> on) {
        ServerLevel l = Vfx.level(p);
        Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 origin = p.position();
        for (int i = 1; i <= length; i++) {
            final int k = i;
            Scheduler.later(i, () -> {
                Vec3 c = origin.add(dir.scale(k));
                Vfx.burst(l, dust, c.add(0, 0.6 + k * 0.05, 0), 12, width * 0.4, 0.05);
                Vfx.burst(l, extra, c.add(0, 1.2, 0), 5, width * 0.3, 0.1);
                for (LivingEntity t : aroundPoint(p, c, width)) {
                    if (t.invulnerableTime > 0) continue;
                    t.hurt(p.damageSources().playerAttack(p), (float) (dmg * d.powerMultiplier()));
                    on.accept(t);
                }
            });
        }
        Vfx.sound(p, SoundEvents.GLASS_BREAK, 0.8f, 0.5f);
    }

    /** Teletransporte hacia delante hasta "dist" bloques por el primer hueco libre (atraviesa paredes). */
    private static boolean phase(ServerPlayer p, double dist) {
        Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (double dd = dist; dd >= 1; dd -= 0.5) {
            Vec3 delta = dir.scale(dd);
            if (p.level().noCollision(p, p.getBoundingBox().move(delta))) {
                Vfx.burst(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 1, 0), 15, 0.4, 0.05);
                p.teleportTo(p.getX() + delta.x, p.getY(), p.getZ() + delta.z);
                Vfx.burst(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 1, 0), 15, 0.4, 0.05);
                return true;
            }
        }
        return false;
    }

    /** Plumas guiadas: una linea de plumas hacia cada enemigo cercano (hasta n). */
    private static void homing(ServerPlayer p, PlayerData d, int n, double radius, double dmg, ParticleOptions dust) {
        ServerLevel l = Vfx.level(p);
        List<LivingEntity> list = new ArrayList<>(around(p, radius));
        list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        for (int i = 0; i < Math.min(n, list.size()); i++) {
            LivingEntity t = list.get(i);
            Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0);
            Scheduler.later(i * 2, () -> Vfx.travel(l, dust, ParticleTypes.CRIT, p.getEyePosition(), to, 4, () -> {
                if (!t.isAlive()) return;
                t.hurt(p.damageSources().playerAttack(p), (float) (dmg * d.powerMultiplier()));
                Vfx.impact(l, to);
            }));
        }
        Vfx.sound(p, SoundEvents.ARROW_SHOOT, 1.0f, 1.6f);
    }

    // ---------- Endeavor ----------
    private static Quirk hellflame() {
        return new Quirk("hellflame", "Hellflame (Endeavor)", "Hellflame",
                "Llamas infernales cuyo calor crece con la tension. Fuego de gran alcance; sobrecalienta si abusas.", List.of(
                ab("Llamarada infernal", "Cono de fuego que quema todo el frente.", 1, 20, 40, Strain.HEAT, 14, (p, d) -> {
                    cone(p, d, 8, 8, 0.6, ParticleTypes.FLAME, RED_FIRE, t -> t.igniteForSeconds(6));
                    Vfx.sound(p, SoundEvents.BLAZE_SHOOT, 1.0f, 0.6f);
                }),
                toggle("Hellflame", "Modo: aura de fuego, mas dano y resistencia al fuego.", 3, 15,
                        new Toggle(3.0, Strain.HEAT, 2.5, ParticleTypes.FLAME)
                                .mod(Attributes.ATTACK_DAMAGE, 4, 0.12, ADD)
                                .mod(Attributes.ARMOR, 3, 0, ADD)
                                .eff(MobEffects.FIRE_RESISTANCE, 0),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.FLAME, p.position().add(0, 0.2, 0), 3, 5)),
                ab("Jet Burn", "Propulsion de fuego hacia delante que quema a tu paso.", 5, 25, 90, Strain.HEAT, 14, (p, d) -> {
                    dash(p, 1.7, 0.25);
                    for (int i = 1; i <= 5; i++) Scheduler.later(i * 2, () -> {
                        Vfx.burst(Vfx.level(p), ParticleTypes.FLAME, p.position().add(0, 0.8, 0), 25, 0.5, 0.05);
                        for (LivingEntity t : around(p, 2.5)) {
                            t.hurt(p.damageSources().playerAttack(p), (float) (4 * d.powerMultiplier()));
                            t.igniteForSeconds(4);
                        }
                    });
                }),
                ab("Hell Spider", "Telarana de fuego: lineas de llamas hacia todos los enemigos cercanos.", 8, 35, 140, Strain.HEAT, 18, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = p.position().add(0, 1, 0);
                    for (LivingEntity t : around(p, 9)) {
                        Vfx.line(l, RED_FIRE, c, t.position().add(0, 1, 0), 18);
                        t.hurt(p.damageSources().playerAttack(p), (float) (9 * d.powerMultiplier()));
                        t.igniteForSeconds(5);
                    }
                    Vfx.ring(l, ParticleTypes.FLAME, p.position().add(0, 0.3, 0), 4, 30);
                    Vfx.ring(l, ParticleTypes.FLAME, p.position().add(0, 0.3, 0), 8, 50);
                }),
                ab("Prominence Burn", "Esfera de fuego que explota al llegar.", 12, 45, 150, Strain.HEAT, 24, (p, d) ->
                        ball(p, d, 16, 9, RED_FIRE, ParticleTypes.FLAME, 5, 18, t -> t.igniteForSeconds(8))),
                awakened("Plasma Hellfire", "Llama azul blanquecina de enorme potencia: cono gigante.", 22, 80, 300, Strain.HEAT, 35, (p, d) -> {
                    cone(p, d, 14, 32, 2.0, ParticleTypes.SOUL_FIRE_FLAME, BLUE_FIRE, t -> t.igniteForSeconds(10));
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.FLAME, p.position().add(0, 0.3, 0), 6, 8);
                    Vfx.sound(p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.2f, 0.7f);
                })));
    }

    // ---------- Hawks ----------
    private static Quirk fierceWings() {
        return new Quirk("fierce_wings", "Fierce Wings (Hawks)", "Fierce Wings",
                "Alas de plumas controlables: vuelo veloz y lluvias de plumas que persiguen al enemigo.", List.of(
                ab("Salva de plumas", "Cinco plumas salen disparadas hacia delante.", 1, 15, 30, Strain.BODY, 6, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int i = -2; i <= 2; i++) {
                        Vec3 dir = p.getLookAngle().yRot((float) Math.toRadians(i * 7));
                        Vec3 to = p.getEyePosition().add(dir.scale(12));
                        Vfx.line(l, FEATHER, p.getEyePosition().add(0, -0.3, 0), to, 20);
                    }
                    hit(p, d, 12, 1.6, 9, 0.5);
                    Vfx.sound(p, SoundEvents.ARROW_SHOOT, 1.0f, 1.5f);
                }),
                toggle("Alas de Halcon", "Modo: despliegas tus alas. En el aire planeas como con elitros; manten SALTO para batirlas (gasta energia).", 3, 12,
                        new Toggle(2.5, Strain.BODY, 1.0, ParticleTypes.CLOUD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.15, 0.002, MULT_TOTAL)
                                .mod(Attributes.SAFE_FALL_DISTANCE, 60, 0, ADD)
                                .wings(),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 0.2, 0), 2.5, 4)),
                ab("Plumas guiadas", "Plumas que persiguen a los enemigos cercanos (hasta 5).", 5, 25, 80, Strain.BODY, 10,
                        (p, d) -> homing(p, d, 5, 16, 8, FEATHER)),
                ab("Picada", "Te lanzas en picada y golpeas con las alas.", 8, 30, 100, Strain.BODY, 14, (p, d) -> {
                    dash(p, 1.6, -0.15);
                    Scheduler.later(5, () -> {
                        aroundHit(p, d, 3.5, 14, 1.4);
                        Vfx.arc(p, FEATHER, 3, 300, 36, 1.0);
                    });
                }),
                ab("Tormenta de plumas", "Una lluvia de plumas cae sobre la zona al frente.", 12, 40, 160, Strain.BODY, 18, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = front(p, 7);
                    for (int i = 0; i < 12; i++) Scheduler.later(i * 2, () -> {
                        double a = Math.random() * 6.28, r = Math.random() * 4;
                        Vec3 e = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vfx.travel(l, FEATHER, ParticleTypes.CRIT, e.add(0, 6, 0), e, 4, () -> {
                            for (LivingEntity t : aroundPoint(p, e, 1.8)) t.hurt(p.damageSources().playerAttack(p), (float) (6 * d.powerMultiplier()));
                        });
                    });
                }),
                awakened("Alas desplegadas", "Todas las plumas a la vez: persiguen a 12 enemigos.", 22, 70, 300, Strain.BODY, 30, (p, d) -> {
                    homing(p, d, 12, 20, 16, FEATHER);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 1, 0), 6, 6);
                })));
    }

    // ---------- Mirio ----------
    private static Quirk permeation() {
        return new Quirk("permeation", "Permeation (Mirio)", "Permeation",
                "Atraviesa cualquier cosa: te hundes, apareces detras de los enemigos y golpeas donde no te esperan.", List.of(
                ab("Golpe fantasma", "Golpe rapido y limpio.", 1, 15, 25, Strain.BODY, 6, (p, d) -> {
                    hit(p, d, 3.5, 1.4, 8, 0.7);
                    Vfx.punch(p, GOLD, ParticleTypes.END_ROD, 3, false);
                }),
                toggle("Permeabilidad", "Modo: resistes casi todo el dano, mas velocidad y pasas desapercibido.", 3, 12,
                        new Toggle(3.0, Strain.BODY, 1.5, ParticleTypes.END_ROD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.2, 0, MULT_TOTAL)
                                .eff(MobEffects.DAMAGE_RESISTANCE, 2)
                                .eff(MobEffects.INVISIBILITY, 0),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.END_ROD, p.position().add(0, 0.2, 0), 2.5, 4)),
                ab("Atravesar", "Atraviesas paredes hacia delante (hasta 7 bloques).", 5, 20, 70, Strain.BODY, 8, (p, d) -> {
                    if (!phase(p, 7)) p.displayClientMessage(Component.literal("No hay espacio libre al otro lado"), true);
                }),
                ab("Emerger", "Apareces detras del enemigo que mires y lo golpeas.", 8, 30, 90, Strain.BODY, 12, (p, d) -> {
                    LivingEntity t = rayTarget(p, 12);
                    if (t == null) {
                        p.displayClientMessage(Component.literal("Sin objetivo"), true);
                        return;
                    }
                    Vec3 back = t.getLookAngle().multiply(1, 0, 1).normalize().scale(-1.6);
                    if (p.level().noCollision(p, p.getBoundingBox().move(t.position().add(back).subtract(p.position())))) {
                        p.teleportTo(t.getX() + back.x, t.getY(), t.getZ() + back.z);
                    }
                    t.hurt(p.damageSources().playerAttack(p), (float) (14 * d.powerMultiplier()));
                    Vfx.impact(Vfx.level(p), t.position().add(0, 1, 0));
                    Vfx.sound(p, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
                }),
                ab("Onda de impacto", "Golpeas el suelo y la onda lanza a los enemigos.", 12, 40, 130, Strain.BODY, 16, (p, d) -> {
                    aroundHit(p, d, 6, 12, 2.0);
                    Vfx.shockwave(Vfx.level(p), GOLD, p.position().add(0, 0.3, 0), 6, 7);
                }),
                awakened("Phantom Menace", "Te hundes y un golpe devastador sale desde abajo.", 22, 70, 300, Strain.BODY, 30, (p, d) -> {
                    phase(p, 5);
                    Scheduler.later(4, () -> {
                        hit(p, d, 6, 3, 34, 3.0);
                        Vfx.punch(p, GOLD, ParticleTypes.END_ROD, 6, true);
                        Vfx.shockwave(Vfx.level(p), GOLD, p.position().add(0, 0.3, 0), 5, 6);
                    });
                })));
    }

    // ---------- Aizawa ----------
    private static Quirk erasure() {
        return new Quirk("erasure", "Erasure (Aizawa)", "Erasure",
                "Con la mirada anulas los poderes ajenos. Bufanda de captura para atrapar y columpiarte.", List.of(
                ab("Borrar", "Anulas al enemigo mirado: pierde sus efectos y queda debil.", 1, 20, 60, Strain.MIND, 10, (p, d) -> {
                    LivingEntity t = rayTarget(p, 16);
                    if (t == null) {
                        p.displayClientMessage(Component.literal("Sin objetivo"), true);
                        return;
                    }
                    t.removeAllEffects();
                    t.addEffect(Fx.eff(MobEffects.WEAKNESS, 160, 1));
                    t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                    t.addEffect(Fx.eff(MobEffects.GLOWING, 160, 0));
                    Vfx.burst(Vfx.level(p), ParticleTypes.END_ROD, t.position().add(0, 1, 0), 20, 0.4, 0.1);
                }),
                toggle("Ojo de borrado", "Modo: vision nocturna y mas velocidad; ves a los enemigos.", 3, 8,
                        new Toggle(1.5, Strain.MIND, 1.5, ParticleTypes.END_ROD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.1, 0, MULT_TOTAL)
                                .eff(MobEffects.NIGHT_VISION, 0),
                        Ability.NOTHING),
                ab("Bufanda de captura", "Atrapa enemigos y los jala; agachado te lanza hacia ellos; contra un bloque te columpias.", 5, 20, 70, Strain.MIND, 8,
                        (p, d) -> Grapple.whip(p, d, 18, Grapple.SCARF, 6)),
                ab("Anular", "Anula a todos los enemigos cercanos.", 8, 35, 140, Strain.MIND, 16, (p, d) -> {
                    for (LivingEntity t : around(p, 9)) {
                        t.removeAllEffects();
                        t.addEffect(Fx.eff(MobEffects.WEAKNESS, 140, 1));
                        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                    }
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.END_ROD, p.position().add(0, 0.5, 0), 9, 8);
                }),
                ab("Combate cuerpo a cuerpo", "Tres golpes rapidos de arte marcial.", 12, 30, 90, Strain.MIND, 10, (p, d) -> {
                    for (int i = 0; i < 3; i++) Scheduler.later(i * 4, () -> {
                        hit(p, d, 3.2, 1.4, 5, 0.3);
                        Vfx.punch(p, SCARF, ParticleTypes.CRIT, 3, false);
                    });
                }),
                awakened("Borrado total", "Zona de silencio: todos los enemigos pierden su fuerza.", 22, 70, 360, Strain.MIND, 30, (p, d) -> {
                    for (LivingEntity t : around(p, 12)) {
                        t.removeAllEffects();
                        t.addEffect(Fx.eff(MobEffects.WEAKNESS, 300, 2));
                        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                        t.addEffect(Fx.eff(MobEffects.GLOWING, 300, 0));
                    }
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.END_ROD, p.position().add(0, 0.5, 0), 12, 10);
                })));
    }

    // ---------- Toga ----------
    private static Quirk transform() {
        return new Quirk("transform", "Transform (Toga)", "Transform",
                "Obsesion por la sangre: cuchillas, robo de vida y frenesi. Un quirk de villana, agil y peligroso.", List.of(
                ab("Cuchillada", "Tajo rapido que hace sangrar.", 1, 15, 25, Strain.BODY, 6, (p, d) -> {
                    for (LivingEntity t : hit(p, d, 3.2, 1.4, 7, 0.4)) t.addEffect(Fx.eff(MobEffects.POISON, 60, 0));
                    Vfx.arc(p, BLOOD, 2.8, 140, 18, 1.0);
                }),
                toggle("Transformacion", "Modo: velocidad, salto y agilidad aumentados.", 3, 10,
                        new Toggle(2.0, Strain.BODY, 1.2, ParticleTypes.CRIMSON_SPORE)
                                .mod(Attributes.MOVEMENT_SPEED, 0.25, 0.003, MULT_TOTAL)
                                .mod(Attributes.JUMP_STRENGTH, 0.3, 0, MULT_TOTAL)
                                .mod(Attributes.ATTACK_SPEED, 0.5, 0, ADD),
                        Ability.NOTHING),
                ab("Sangre robada", "Golpe que te cura con parte del dano causado.", 5, 25, 80, Strain.BODY, 10, (p, d) -> {
                    int n = hit(p, d, 3.5, 1.5, 10, 0.4).size();
                    if (n > 0) {
                        p.heal(4f * n);
                        Vfx.burst(Vfx.level(p), ParticleTypes.HEART, p.position().add(0, 1.8, 0), 5, 0.4, 0.05);
                    }
                    Vfx.arc(p, BLOOD, 3, 150, 20, 1.0);
                }),
                ab("Lluvia de agujas", "Anillo de agujas que hiere a los cercanos.", 8, 30, 120, Strain.BODY, 12, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int r = 2; r <= 6; r += 2) Vfx.ring(l, BLOOD, p.position().add(0, 1, 0), r, 24);
                    aroundHit(p, d, 6, 9, 0.8);
                }),
                ab("Frenesi", "Durante 10 s: fuerza, velocidad y regeneracion.", 12, 40, 400, Strain.BODY, 18, (p, d) -> {
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_BOOST, 200, 1));
                    p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 200, 1));
                    p.addEffect(Fx.eff(MobEffects.REGENERATION, 200, 1));
                    Vfx.shockwave(Vfx.level(p), BLOOD, p.position().add(0, 0.3, 0), 4, 6);
                }),
                awakened("Vampira total", "Drenas a todos los enemigos cercanos y te curas por cada uno.", 22, 65, 300, Strain.BODY, 28, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    int n = 0;
                    for (LivingEntity t : around(p, 8)) {
                        Vfx.line(l, BLOOD, t.position().add(0, 1, 0), p.position().add(0, 1, 0), 14);
                        t.hurt(p.damageSources().playerAttack(p), (float) (14 * d.powerMultiplier()));
                        n++;
                    }
                    p.heal(3f * n);
                    Vfx.shockwave(l, BLOOD, p.position().add(0, 0.3, 0), 8, 8);
                })));
    }

    // ---------- Dabi ----------
    private static Quirk cremation() {
        return new Quirk("cremation", "Cremation (Dabi)", "Cremation",
                "Llamas azules de altisima temperatura. Muy potente, pero su cuerpo no las soporta: sobrecalienta rapido.", List.of(
                ab("Llama azul", "Cono de fuego azul que quema el frente.", 1, 20, 35, Strain.HEAT, 16, (p, d) ->
                        cone(p, d, 8, 9, 0.5, ParticleTypes.SOUL_FIRE_FLAME, BLUE_FIRE, t -> t.igniteForSeconds(7))),
                toggle("Cuerpo en llamas", "Modo: fuego azul a tu alrededor, mas dano.", 3, 15,
                        new Toggle(3.5, Strain.HEAT, 3.5, ParticleTypes.SOUL_FIRE_FLAME)
                                .mod(Attributes.ATTACK_DAMAGE, 5, 0.12, ADD)
                                .eff(MobEffects.FIRE_RESISTANCE, 0),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.SOUL_FIRE_FLAME, p.position().add(0, 0.2, 0), 3, 5)),
                ab("Crematorio", "Esfera de llama azul que explota.", 5, 30, 90, Strain.HEAT, 20, (p, d) ->
                        ball(p, d, 14, 8, BLUE_FIRE, ParticleTypes.SOUL_FIRE_FLAME, 4, 14, t -> t.igniteForSeconds(8))),
                ab("Muro azul", "Una pared de llamas azules que quema a quien la cruce.", 8, 35, 160, Strain.HEAT, 22, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = front(p, 4).add(0, -1, 0);
                    for (int i = 0; i < 8; i++) Scheduler.later(i * 4, () -> {
                        Vfx.ring(l, ParticleTypes.SOUL_FIRE_FLAME, c, 2.4, 20);
                        Vfx.burst(l, BLUE_FIRE, c.add(0, 1, 0), 15, 1.2, 0.05);
                        for (LivingEntity t : aroundPoint(p, c, 3)) {
                            t.hurt(p.damageSources().playerAttack(p), (float) (3 * d.powerMultiplier()));
                            t.igniteForSeconds(4);
                        }
                    });
                }),
                ab("Salto de fuego", "Saltas con una explosion de llamas y caes con fuerza.", 12, 40, 140, Strain.HEAT, 24, (p, d) -> {
                    p.setDeltaMovement(p.getLookAngle().x * 0.8, 1.0, p.getLookAngle().z * 0.8);
                    p.hurtMarked = true;
                    Vfx.burst(Vfx.level(p), ParticleTypes.SOUL_FIRE_FLAME, p.position(), 40, 0.6, 0.15);
                    Scheduler.later(14, () -> {
                        aroundHit(p, d, 5, 16, 1.8);
                        Vfx.shockwave(Vfx.level(p), ParticleTypes.SOUL_FIRE_FLAME, p.position().add(0, 0.3, 0), 5, 6);
                    });
                }),
                awakened("Cremacion total", "Tornado de llamas azules a tu alrededor durante 4 s.", 22, 80, 360, Strain.HEAT, 40, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int i = 0; i < 16; i++) Scheduler.later(i * 5, () -> {
                        for (int r = 2; r <= 8; r += 3) Vfx.ring(l, ParticleTypes.SOUL_FIRE_FLAME, p.position().add(0, 0.5 + r * 0.2, 0), r, 24);
                        for (LivingEntity t : around(p, 8)) {
                            t.hurt(p.damageSources().playerAttack(p), (float) (4 * d.powerMultiplier()));
                            t.igniteForSeconds(6);
                        }
                    });
                    Vfx.sound(p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.2f, 0.5f);
                })));
    }

    // ---------- Shigaraki ----------
    private static Quirk decay() {
        return new Quirk("decay", "Decay (Shigaraki)", "Decay",
                "Todo lo que toca con sus cinco dedos se desintegra. Poder aterrador de un villano.", List.of(
                ab("Decaer", "Tocas al enemigo: dano y marchitamiento.", 1, 20, 40, Strain.BODY, 8, (p, d) -> {
                    for (LivingEntity t : hit(p, d, 3.2, 1.0, 10, 0.2)) t.addEffect(Fx.eff(MobEffects.WITHER, 100, 1));
                    Vfx.burst(Vfx.level(p), ASH, front(p, 2), 30, 0.6, 0.05);
                }),
                toggle("Cinco dedos", "Modo: ataque mucho mayor; tu toque es mortal.", 3, 12,
                        new Toggle(2.5, Strain.BODY, 2.0, ParticleTypes.ASH)
                                .mod(Attributes.ATTACK_DAMAGE, 5, 0.15, ADD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.1, 0, MULT_TOTAL),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.ASH, p.position().add(0, 0.2, 0), 2.5, 4)),
                ab("Onda de decaimiento", "Una onda de desintegracion marchita a todo el frente.", 5, 30, 100, Strain.BODY, 12, (p, d) -> {
                    cone(p, d, 7, 8, 0.4, ParticleTypes.ASH, ASH, t -> t.addEffect(Fx.eff(MobEffects.WITHER, 120, 1)));
                    Vfx.sound(p, SoundEvents.WITHER_SHOOT, 0.7f, 0.6f);
                }),
                ab("Toque mortal", "Agarras al enemigo mirado: dano enorme y debilidad.", 8, 30, 120, Strain.BODY, 14, (p, d) -> {
                    LivingEntity t = rayTarget(p, 4);
                    if (t == null) {
                        p.displayClientMessage(Component.literal("Sin objetivo al alcance"), true);
                        return;
                    }
                    t.hurt(p.damageSources().playerAttack(p), (float) (24 * d.powerMultiplier()));
                    t.addEffect(Fx.eff(MobEffects.WITHER, 160, 2));
                    t.addEffect(Fx.eff(MobEffects.WEAKNESS, 160, 1));
                    Vfx.burst(Vfx.level(p), ASH, t.position().add(0, 1, 0), 50, 0.6, 0.1);
                    Vfx.sound(p, SoundEvents.WITHER_BREAK_BLOCK, 0.8f, 0.8f);
                }),
                ab("Zona de decaimiento", "El suelo se desintegra en ondas que marchitan a todos.", 12, 45, 180, Strain.BODY, 20, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int s = 1; s <= 3; s++) {
                        final int k = s;
                        Scheduler.later(s * 6, () -> {
                            Vfx.ring(l, ASH, p.position().add(0, 0.3, 0), k * 3, 40);
                            for (LivingEntity t : around(p, k * 3)) {
                                t.hurt(p.damageSources().playerAttack(p), (float) (5 * d.powerMultiplier()));
                                t.addEffect(Fx.eff(MobEffects.WITHER, 80, 1));
                            }
                        });
                    }
                }),
                awakened("Decaimiento total", "Todo se convierte en polvo a tu alrededor.", 22, 80, 360, Strain.BODY, 35, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vfx.shockwave(l, ASH, p.position().add(0, 0.5, 0), 12, 10);
                    Vfx.shockwave(l, ParticleTypes.ASH, p.position().add(0, 1.5, 0), 10, 10);
                    for (LivingEntity t : around(p, 12)) {
                        t.hurt(p.damageSources().playerAttack(p), (float) (22 * d.powerMultiplier()));
                        t.addEffect(Fx.eff(MobEffects.WITHER, 200, 2));
                    }
                    Vfx.sound(p, SoundEvents.WITHER_SPAWN, 0.8f, 0.5f);
                })));
    }

    // ---------- Overhaul ----------
    private static Quirk overhaul() {
        return new Quirk("overhaul", "Overhaul (Chisaki)", "Overhaul",
                "Desarma y reconstruye la materia: picos del suelo, desintegracion al tacto y reparacion propia.", List.of(
                ab("Pico de suelo", "Un pico de piedra surge del suelo frente a ti.", 1, 15, 30, Strain.BODY, 6, (p, d) -> {
                    hit(p, d, 4, 1.4, 8, 0.8);
                    Vfx.burst(Vfx.level(p), VIOLET, front(p, 3).add(0, -0.5, 0), 25, 0.5, 0.1);
                    Vfx.sound(p, SoundEvents.STONE_BREAK, 1.0f, 0.6f);
                }),
                toggle("Armadura de picos", "Modo: armadura y regeneracion; el suelo te protege.", 3, 12,
                        new Toggle(2.5, Strain.BODY, 1.5, ParticleTypes.CRIT)
                                .mod(Attributes.ARMOR, 6, 0.1, ADD)
                                .mod(Attributes.KNOCKBACK_RESISTANCE, 0.4, 0, ADD)
                                .eff(MobEffects.REGENERATION, 0),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), VIOLET, p.position().add(0, 0.2, 0), 2.5, 4)),
                ab("Desintegrar", "Tocas al enemigo y lo desarmas: dano enorme.", 5, 30, 100, Strain.BODY, 14, (p, d) -> {
                    LivingEntity t = rayTarget(p, 4);
                    if (t == null) {
                        p.displayClientMessage(Component.literal("Sin objetivo al alcance"), true);
                        return;
                    }
                    t.hurt(p.damageSources().playerAttack(p), (float) (20 * d.powerMultiplier()));
                    Vfx.burst(Vfx.level(p), VIOLET, t.position().add(0, 1, 0), 40, 0.5, 0.15);
                    Vfx.impact(Vfx.level(p), t.position().add(0, 1, 0));
                }),
                ab("Muro de picos", "Una linea de picos avanza por el suelo.", 8, 35, 120, Strain.BODY, 16, (p, d) ->
                        groundWave(p, d, 9, 1.6, 8, VIOLET, ParticleTypes.CRIT, t -> t.knockback(0.6, p.getX() - t.getX(), p.getZ() - t.getZ()))),
                ab("Reparar", "Te reconstruyes: recuperas vida y te limpias efectos negativos.", 12, 40, 200, Strain.BODY, 10, (p, d) -> {
                    p.heal(10f);
                    p.removeEffect(MobEffects.POISON);
                    p.removeEffect(MobEffects.WITHER);
                    p.removeEffect(MobEffects.WEAKNESS);
                    Vfx.burst(Vfx.level(p), ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 30, 0.6, 0.1);
                    Vfx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.0f);
                }),
                awakened("Pesadilla de picos", "Oleadas de picos a tu alrededor: dano en toda la zona.", 22, 75, 320, Strain.BODY, 30, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int s = 1; s <= 4; s++) {
                        final int k = s;
                        Scheduler.later(s * 5, () -> {
                            Vfx.ring(l, VIOLET, p.position().add(0, 0.5, 0), k * 2.2, 36);
                            Vfx.burst(l, ParticleTypes.CRIT, p.position().add(0, 1, 0), 30, k * 1.5, 0.3);
                            for (LivingEntity t : around(p, k * 2.2)) {
                                if (t.invulnerableTime > 5) continue;
                                t.hurt(p.damageSources().playerAttack(p), (float) (9 * d.powerMultiplier()));
                                t.knockback(0.8, p.getX() - t.getX(), p.getZ() - t.getZ());
                            }
                        });
                    }
                    Vfx.sound(p, SoundEvents.STONE_BREAK, 1.2f, 0.4f);
                })));
    }
}
