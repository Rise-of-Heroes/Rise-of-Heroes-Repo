package com.plusultra.quirk;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.plusultra.quirk.QuirkDsl.*;

/** Quirks de los demas personajes. */
public class OtherQuirks {
    private static final DustParticleOptions GREY = Vfx.dust(0.7f, 0.7f, 0.75f, 1.6f);
    private static final DustParticleOptions SHADOW = Vfx.dust(0.1f, 0.05f, 0.2f, 1.8f);
    private static final DustParticleOptions PINK = Vfx.dust(1.0f, 0.5f, 0.8f, 1.5f);
    private static final DustParticleOptions ACID = Vfx.dust(0.6f, 1.0f, 0.2f, 1.5f);
    private static final DustParticleOptions BLUE = Vfx.dust(0.3f, 0.6f, 1.0f, 1.5f);
    private static final DustParticleOptions GREEN = Vfx.dust(0.3f, 0.8f, 0.3f, 1.5f);

    public static List<Quirk> all() {
        return List.of(hardening(), zeroGravity(), darkShadow(), copy(), bigFists(), engine(), frog(), acid(), superStrength());
    }

    // Kirishima
    private static Quirk hardening() {
        return new Quirk("hardening", "Hardening (Kirishima)", "Hardening",
                "Endurece tu cuerpo hasta volverlo roca. Defensa y golpes duros.", List.of(
                ab("Puño de roca", "Golpe duro con la mano endurecida.", 1, 15, 30, Strain.BODY, 8, (p, d) -> {
                    hit(p, d, 3.5, 1.3, 7, 0.9);
                    Vfx.punch(p, GREY, ParticleTypes.CRIT, 3, false);
                }),
                toggle("Endurecer", "Modo: armadura alta y resistencia al empuje.", 3, 10,
                        new Toggle(2.5, Strain.BODY, 1.5, ParticleTypes.CRIT)
                                .mod(Attributes.ARMOR, 8, 0.15, ADD)
                                .mod(Attributes.ARMOR_TOUGHNESS, 3, 0, ADD)
                                .mod(Attributes.KNOCKBACK_RESISTANCE, 0.8, 0, ADD)
                                .mod(Attributes.MOVEMENT_SPEED, -0.1, 0, MULT_TOTAL),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.CRIT, p.position().add(0, 0.2, 0), 2, 4)),
                ab("Carga", "Embestida endurecida que derriba a lo que encuentra.", 5, 25, 100, Strain.BODY, 12, (p, d) -> {
                    dash(p, 1.5, 0.15);
                    Scheduler.later(4, () -> hit(p, d, 3, 2, 10, 1.8));
                    Vfx.line(Vfx.level(p), GREY, p.position(), p.position().add(p.getLookAngle().scale(5)), 18);
                }),
                ab("Terremoto", "Golpeas el suelo y las ondas sacuden alrededor.", 8, 35, 150, Strain.BODY, 16, (p, d) -> {
                    aroundHit(p, d, 5, 11, 1.4);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CAMPFIRE_COSY_SMOKE, p.position().add(0, 0.2, 0), 5, 6);
                    Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.7f, 0.7f);
                }),
                ab("Lluvia de golpes", "Cinco golpes rapidos seguidos.", 12, 40, 160, Strain.BODY, 20, (p, d) -> {
                    for (int i = 0; i < 5; i++) Scheduler.later(i * 3, () -> {
                        hit(p, d, 3.5, 1.5, 4, 0.2);
                        Vfx.punch(p, GREY, ParticleTypes.CRIT, 3, false);
                    });
                }),
                awakened("Unbreakable", "Piel inquebrantable: invulnerable un instante y gran onda.", 22, 60, 400, Strain.BODY, 30, (p, d) -> {
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_RESISTANCE, 100, 3));
                    aroundHit(p, d, 5, 15, 2.0);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CRIT, p.position().add(0, 0.5, 0), 5, 8);
                })));
    }

    // Uraraka
    private static Quirk zeroGravity() {
        return new Quirk("zero_gravity", "Zero Gravity (Uraraka)", "Zero Gravity",
                "Quita el peso a lo que tocas. Elevar enemigos, flotar y lanzar escombros. Abusar marea.", List.of(
                ab("Levitar", "Los enemigos cercanos flotan un momento.", 1, 20, 80, Strain.NAUSEA, 12, (p, d) -> {
                    for (LivingEntity t : targetsInFront(p, 6, 2.5)) {
                        t.addEffect(Fx.eff(MobEffects.LEVITATION, 50, 2));
                        Vfx.burst(Vfx.level(p), PINK, t.position().add(0, 1, 0), 20, 0.5, 0.05);
                    }
                    Vfx.cone(p, PINK, 6, 20, 8, 6);
                }),
                toggle("Ingravidez", "Modo: flotas y caes despacio.", 3, 8,
                        new Toggle(2.0, Strain.NAUSEA, 2.0, ParticleTypes.END_ROD)
                                .mod(Attributes.GRAVITY, -0.8, 0, MULT_TOTAL)
                                .mod(Attributes.SAFE_FALL_DISTANCE, 40, 0, ADD),
                        Ability.NOTHING),
                ab("Meteoro", "Bloques flotan y caen sobre los enemigos de frente.", 6, 30, 100, Strain.NAUSEA, 14, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = front(p, 6);
                    for (int i = 0; i < 6; i++) Scheduler.later(i * 3, () -> {
                        double a = Math.random() * 6.28, r = Math.random() * 2.5;
                        Vec3 s = c.add(Math.cos(a) * r, 5, Math.sin(a) * r);
                        Vec3 e = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vfx.travel(l, PINK, ParticleTypes.CRIT, s, e, 5, () -> Vfx.burst(l, ParticleTypes.POOF, e, 10, 0.3, 0.05));
                    });
                    Scheduler.later(18, () -> {
                        for (LivingEntity t : aroundPoint(p, c, 3.5)) t.hurt(p.damageSources().playerAttack(p), (float) (12 * d.powerMultiplier()));
                    });
                }),
                ab("Salto ligero", "Saltas muy alto sin dano de caida.", 8, 15, 60, Strain.NAUSEA, 6, (p, d) -> {
                    p.setDeltaMovement(p.getDeltaMovement().x, 1.3, p.getDeltaMovement().z);
                    p.hurtMarked = true;
                    p.addEffect(Fx.eff(MobEffects.SLOW_FALLING, 120, 0));
                    Vfx.burst(Vfx.level(p), PINK, p.position(), 25, 0.5, 0.1);
                }),
                ab("Campo flotante", "Elevas a todos alrededor un buen rato.", 14, 40, 180, Strain.NAUSEA, 18, (p, d) -> {
                    for (LivingEntity t : around(p, 8)) t.addEffect(Fx.eff(MobEffects.LEVITATION, 80, 1));
                    Vfx.shockwave(Vfx.level(p), PINK, p.position().add(0, 0.3, 0), 8, 8);
                }),
                awakened("Meteor Shower", "Lluvia masiva de escombros sobre la zona.", 24, 70, 360, Strain.NAUSEA, 30, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = front(p, 7);
                    for (int i = 0; i < 16; i++) Scheduler.later(i * 2, () -> {
                        double a = Math.random() * 6.28, r = Math.random() * 5;
                        Vec3 e = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vfx.travel(l, PINK, ParticleTypes.CRIT, e.add(0, 7, 0), e, 5, () -> {
                            Vfx.burst(l, ParticleTypes.EXPLOSION, e, 1, 0.2, 0);
                            for (LivingEntity t : aroundPoint(p, e, 2)) t.hurt(p.damageSources().playerAttack(p), (float) (7 * d.powerMultiplier()));
                        });
                    });
                })));
    }

    // Fumikage
    private static Quirk darkShadow() {
        return new Quirk("dark_shadow", "Dark Shadow (Fumikage)", "Dark Shadow",
                "Una sombra viva que ataca por ti. Mas fuerte en la oscuridad.", List.of(
                ab("Garra de sombra", "Dark Shadow golpea al frente.", 1, 15, 30, Strain.MIND, 8, (p, d) -> {
                    hit(p, d, 4.5, 1.5, 8, 0.8);
                    Vfx.punch(p, SHADOW, ParticleTypes.SQUID_INK, 4, false);
                }),
                toggle("Sombra protectora", "Modo: resistencia y velocidad con Dark Shadow envolviendote.", 4, 12,
                        new Toggle(2.5, Strain.MIND, 1.5, ParticleTypes.SQUID_INK)
                                .mod(Attributes.ARMOR, 4, 0.1, ADD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.15, 0, MULT_TOTAL)
                                .eff(MobEffects.NIGHT_VISION, 0),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.SQUID_INK, p.position().add(0, 0.2, 0), 2, 4)),
                ab("Zarpazo", "Un zarpazo amplio de sombra.", 6, 25, 70, Strain.MIND, 12, (p, d) -> {
                    hit(p, d, 5, 3.0, 11, 1.1);
                    Vfx.arc(p, SHADOW, 4, 160, 26, 1.0);
                    Vfx.arc(p, ParticleTypes.SQUID_INK, 3, 160, 18, 1.4);
                }),
                ab("Tentaculos", "Sombras atrapan y frenan enemigos cercanos.", 9, 30, 120, Strain.MIND, 14, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (LivingEntity t : around(p, 8)) {
                        Vfx.line(l, SHADOW, p.position().add(0, 1, 0), t.position().add(0, 1, 0), 14);
                        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                        t.hurt(p.damageSources().playerAttack(p), (float) (6 * d.powerMultiplier()));
                    }
                }),
                ab("Cuervo", "Dark Shadow vuela hacia delante y ataca.", 13, 35, 100, Strain.MIND, 16, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 to = front(p, 12);
                    Vfx.travel(l, SHADOW, ParticleTypes.SQUID_INK, p.getEyePosition(), to, 6, () -> {
                        for (LivingEntity t : aroundPoint(p, to, 3)) t.hurt(p.damageSources().playerAttack(p), (float) (13 * d.powerMultiplier()));
                        Vfx.burst(l, ParticleTypes.SQUID_INK, to, 40, 1, 0.1);
                    });
                }),
                awakened("Black Abyss", "Dark Shadow se desata: oscuridad y dano en area.", 24, 70, 300, Strain.MIND, 35, (p, d) -> {
                    aroundHit(p, d, 8, 22, 1.5);
                    for (LivingEntity t : around(p, 8)) t.addEffect(Fx.eff(MobEffects.DARKNESS, 100, 0));
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.SQUID_INK, p.position().add(0, 0.5, 0), 8, 8);
                })));
    }

    // Monoma
    private static Quirk copy() {
        return new Quirk("copy", "Copy (Monoma)", "Copy",
                "Copia los rasgos de quien tocas. Mientras mas nivel, mas dura y mas fuerte es la copia.", List.of(
                ab("Copiar", "Copias lo que mas se parece al enemigo mirado y lo usas 20 s.", 1, 25, 120, Strain.MIND, 12, (p, d) -> {
                    LivingEntity t = rayTarget(p, 6);
                    if (t == null) {
                        p.displayClientMessage(Component.literal("Nada que copiar"), true);
                        return;
                    }
                    int dur = 400 + d.getLevel() * 8;
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_BOOST, dur, 1));
                    p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, dur, 1));
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_RESISTANCE, dur, 0));
                    Vfx.burst(Vfx.level(p), ParticleTypes.ENCHANT, t.position().add(0, 1, 0), 40, 0.5, 0.5);
                    Vfx.line(Vfx.level(p), PINK, t.position().add(0, 1, 0), p.position().add(0, 1, 0), 14);
                }),
                ab("Golpe copiado", "Golpe con la fuerza copiada.", 2, 15, 30, Strain.MIND, 6, (p, d) -> {
                    hit(p, d, 3.5, 1.4, 8, 0.9);
                    Vfx.punch(p, PINK, ParticleTypes.ENCHANT, 3, false);
                }),
                ab("Eco de energia", "Lanza una onda con el poder que copiaste.", 5, 25, 70, Strain.MIND, 12, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 to = front(p, 12);
                    Vfx.travel(l, PINK, ParticleTypes.ENCHANT, p.getEyePosition().add(0, -0.3, 0), to, 6, () -> {
                        for (LivingEntity t : aroundPoint(p, to, 2.5)) t.hurt(p.damageSources().playerAttack(p), (float) (11 * d.powerMultiplier()));
                        Vfx.burst(l, ParticleTypes.ENCHANT, to, 40, 0.8, 0.3);
                    });
                }),
                toggle("Mimetismo", "Modo: velocidad y salto copiados.", 8, 10,
                        new Toggle(2.0, Strain.MIND, 1.5, ParticleTypes.ENCHANT)
                                .mod(Attributes.MOVEMENT_SPEED, 0.2, 0, MULT_TOTAL)
                                .mod(Attributes.JUMP_STRENGTH, 0.2, 0, MULT_TOTAL),
                        Ability.NOTHING),
                ab("Robo de fuerza", "Debilitas al enemigo y te fortaleces.", 12, 35, 160, Strain.MIND, 16, (p, d) -> {
                    LivingEntity t = rayTarget(p, 8);
                    if (t != null) {
                        t.addEffect(Fx.eff(MobEffects.WEAKNESS, 200, 1));
                        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                        Vfx.line(Vfx.level(p), PINK, t.position().add(0, 1, 0), p.position().add(0, 1, 0), 14);
                    }
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_BOOST, 300, 1));
                }),
                awakened("Copia perfecta", "Fuerza, velocidad y resistencia al maximo durante 30 s.", 22, 70, 500, Strain.MIND, 30, (p, d) -> {
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_BOOST, 600, 3));
                    p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 600, 2));
                    p.addEffect(Fx.eff(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.ENCHANT, p.position().add(0, 0.5, 0), 5, 8);
                })));
    }

    // Kendo
    private static Quirk bigFists() {
        return new Quirk("big_fists", "Big Fists (Kendo)", "Big Fists",
                "Agranda tus manos y golpea con una fuerza descomunal.", List.of(
                ab("Puñetazo gigante", "Puño enorme que golpea lejos.", 1, 15, 35, Strain.BODY, 8, (p, d) -> {
                    hit(p, d, 5, 2, 8, 1.2);
                    Vfx.punch(p, GREY, ParticleTypes.CRIT, 5, true);
                }),
                toggle("Manos grandes", "Modo: ataque y alcance mayores.", 3, 10,
                        new Toggle(2.0, Strain.BODY, 1.2, ParticleTypes.CRIT)
                                .mod(Attributes.ATTACK_DAMAGE, 4, 0.12, ADD)
                                .mod(Attributes.ENTITY_INTERACTION_RANGE, 1.5, 0, ADD),
                        Ability.NOTHING),
                ab("Palmada", "Golpe de palma que empuja a todos al frente.", 5, 20, 70, Strain.BODY, 10, (p, d) -> {
                    hit(p, d, 5, 3.5, 7, 2.2);
                    Vfx.cone(p, ParticleTypes.CLOUD, 5, 25, 10, 5);
                }),
                ab("Aplastar", "Golpe vertical que sacude el suelo.", 8, 30, 110, Strain.BODY, 14, (p, d) -> {
                    hit(p, d, 4, 2.5, 14, 0.4);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CAMPFIRE_COSY_SMOKE, front(p, 3).add(0, -1.2, 0), 3.5, 5);
                    Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.6f, 0.8f);
                }),
                ab("Mano gigante", "Una mano enorme barre a todos a tu alrededor.", 13, 40, 150, Strain.BODY, 18, (p, d) -> {
                    aroundHit(p, d, 6, 12, 2.0);
                    Vfx.arc(p, GREY, 5, 340, 40, 1.2);
                }),
                awakened("Titan Fist", "Un puño colosal aplasta todo al frente.", 22, 65, 300, Strain.BODY, 30, (p, d) -> {
                    hit(p, d, 8, 4, 30, 3.0);
                    Vfx.punch(p, GREY, ParticleTypes.CRIT, 8, true);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, front(p, 5), 5, 6);
                })));
    }

    // Iida
    private static Quirk engine() {
        return new Quirk("engine", "Engine (Iida)", "Engine",
                "Motores en las piernas: velocidad extrema y patadas devastadoras. Se sobrecalienta.", List.of(
                ab("Patada veloz", "Patada rapida con impulso.", 1, 15, 30, Strain.HEAT, 8, (p, d) -> {
                    dash(p, 1.0, 0.1);
                    Scheduler.later(3, () -> hit(p, d, 3, 1.5, 8, 0.8));
                    Vfx.arc(p, BLUE, 3, 150, 22, 0.8);
                }),
                toggle("Motores", "Modo: gran velocidad y salto. Gasta energia y calienta.", 3, 10,
                        new Toggle(3.0, Strain.HEAT, 3.0, ParticleTypes.CLOUD)
                                .mod(Attributes.MOVEMENT_SPEED, 0.4, 0.005, MULT_TOTAL)
                                .mod(Attributes.JUMP_STRENGTH, 0.25, 0, MULT_TOTAL)
                                .mod(Attributes.STEP_HEIGHT, 0.6, 0, ADD),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 0.2, 0), 2.5, 4)),
                ab("Recipro Burst", "Explosion de velocidad hacia delante.", 6, 30, 120, Strain.HEAT, 18, (p, d) -> {
                    dash(p, 2.4, 0.2);
                    Vfx.line(Vfx.level(p), BLUE, p.position().add(0, 0.5, 0), p.position().add(p.getLookAngle().scale(-6)).add(0, 0.5, 0), 20);
                    p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 60, 3));
                    Scheduler.later(5, () -> hit(p, d, 3.5, 2, 11, 1.4));
                }),
                ab("Patada de estela", "Patada giratoria que deja una estela.", 9, 25, 90, Strain.HEAT, 14, (p, d) -> {
                    hit(p, d, 4, 3, 10, 1.4);
                    Vfx.arc(p, BLUE, 3.5, 200, 30, 0.9);
                    Vfx.arc(p, ParticleTypes.FLAME, 3, 200, 24, 1.1);
                }),
                ab("Embestida", "Corres a toda marcha y derribas a los enemigos del camino.", 13, 35, 130, Strain.HEAT, 20, (p, d) -> {
                    dash(p, 2.0, 0.1);
                    for (int i = 1; i <= 4; i++) Scheduler.later(i * 2, () -> hit(p, d, 2.5, 1.5, 5, 1.0));
                }),
                awakened("Recipro Extend", "Velocidad absoluta: un instante de velocidad extrema.", 24, 60, 400, Strain.HEAT, 35, (p, d) -> {
                    p.addEffect(Fx.eff(MobEffects.MOVEMENT_SPEED, 160, 5));
                    dash(p, 3.0, 0.2);
                    aroundHit(p, d, 4, 14, 1.8);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 0.3, 0), 5, 6);
                })));
    }

    // Tsuyu
    private static Quirk frog() {
        return new Quirk("frog", "Frog (Tsuyu)", "Frog",
                "Habilidades de rana: saltos, lengua larga y agilidad en el agua.", List.of(
                ab("Lengua", "Jala enemigos; agachado te lanza hacia ellos. Contra un bloque te columpias.", 1, 15, 50, Strain.BODY, 6, (p, d) ->
                        Grapple.whip(p, d, 16, Grapple.TONGUE, 4)),
                toggle("Piel de rana", "Modo: velocidad, salto y respiracion acuatica.", 3, 8,
                        new Toggle(1.5, Strain.BODY, 0.8, ParticleTypes.SPLASH)
                                .mod(Attributes.JUMP_STRENGTH, 0.5, 0, MULT_TOTAL)
                                .mod(Attributes.MOVEMENT_SPEED, 0.1, 0, MULT_TOTAL)
                                .eff(MobEffects.WATER_BREATHING, 0)
                                .eff(MobEffects.DOLPHINS_GRACE, 0),
                        Ability.NOTHING),
                ab("Salto de rana", "Salto enorme hacia delante.", 5, 15, 60, Strain.BODY, 8, (p, d) -> {
                    dash(p, 1.2, 1.0);
                    p.addEffect(Fx.eff(MobEffects.SLOW_FALLING, 80, 0));
                    Vfx.burst(Vfx.level(p), ParticleTypes.SPLASH, p.position(), 20, 0.5, 0.1);
                }),
                ab("Patada de rana", "Patada saltando con gran impulso.", 8, 25, 90, Strain.BODY, 12, (p, d) -> {
                    dash(p, 1.4, 0.4);
                    Scheduler.later(4, () -> hit(p, d, 3, 1.8, 11, 1.4));
                    Vfx.arc(p, GREEN, 3, 150, 20, 0.8);
                }),
                ab("Veneno", "Lengua venenosa: envenena al enemigo mirado.", 12, 30, 140, Strain.BODY, 12, (p, d) -> {
                    LivingEntity t = rayTarget(p, 10);
                    if (t != null) {
                        t.addEffect(Fx.eff(MobEffects.POISON, 160, 1));
                        Grapple.showRope(p, Grapple.TONGUE, t.position().add(0, 1, 0), t.getId(), 2, 10);
                    }
                }),
                awakened("Lengua de acero", "Lengua que azota a todos los cercanos.", 22, 55, 300, Strain.BODY, 24, (p, d) -> {
                    for (LivingEntity t : around(p, 9)) {
                        Grapple.showRope(p, Grapple.TONGUE, t.position().add(0, 1, 0), t.getId(), 2, 10);
                        t.hurt(p.damageSources().playerAttack(p), (float) (12 * d.powerMultiplier()));
                        t.knockback(1.2, p.getX() - t.getX(), p.getZ() - t.getZ());
                    }
                })));
    }

    // Mina
    private static Quirk acid() {
        return new Quirk("acid", "Acid (Mina)", "Acid",
                "Secretas acido: corrosivo, resbaladizo y explosivo. Abusar te quema la piel.", List.of(
                ab("Salpicadura", "Disparo de acido que quema.", 1, 15, 30, Strain.BODY, 6, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 to = front(p, 9);
                    Vfx.travel(l, ACID, ParticleTypes.ITEM_SLIME, p.getEyePosition().add(0, -0.3, 0), to, 5, () -> {
                        for (LivingEntity t : aroundPoint(p, to, 2)) {
                            t.hurt(p.damageSources().playerAttack(p), (float) (7 * d.powerMultiplier()));
                            t.addEffect(Fx.eff(MobEffects.POISON, 60, 0));
                        }
                        Vfx.burst(l, ACID, to, 25, 0.6, 0.1);
                    });
                }),
                toggle("Piel acida", "Modo: velocidad y dano a quien te ataca de cerca.", 3, 10,
                        new Toggle(2.0, Strain.BODY, 1.2, ParticleTypes.ITEM_SLIME)
                                .mod(Attributes.MOVEMENT_SPEED, 0.2, 0, MULT_TOTAL)
                                .mod(Attributes.ARMOR, 3, 0, ADD),
                        Ability.NOTHING),
                ab("Resbalar", "Dejas un camino de acido y te deslizas.", 5, 20, 90, Strain.BODY, 8, (p, d) -> {
                    dash(p, 1.5, 0.1);
                    Vfx.line(Vfx.level(p), ACID, p.position(), p.position().add(p.getLookAngle().scale(7).multiply(1, 0, 1)), 24);
                    for (LivingEntity t : around(p, 5)) t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                }),
                ab("Muro de acido", "Una barrera de acido quema a quien la cruza.", 9, 30, 140, Strain.BODY, 12, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    Vec3 c = front(p, 3);
                    for (int i = 0; i < 6; i++) Scheduler.later(i * 4, () -> {
                        Vfx.ring(l, ACID, c.add(0, -0.5, 0), 2.2, 16);
                        for (LivingEntity t : aroundPoint(p, c, 2.5)) t.hurt(p.damageSources().playerAttack(p), (float) (3 * d.powerMultiplier()));
                    });
                }),
                ab("Lluvia acida", "Gotas de acido caen alrededor.", 14, 40, 180, Strain.BODY, 16, (p, d) -> {
                    ServerLevel l = Vfx.level(p);
                    for (int i = 0; i < 8; i++) Scheduler.later(i * 3, () -> {
                        Vfx.burst(l, ACID, p.position().add(0, 3, 0), 30, 3, 0.05);
                        for (LivingEntity t : around(p, 6)) t.hurt(p.damageSources().playerAttack(p), (float) (2.5 * d.powerMultiplier()));
                    });
                }),
                awakened("Acid Bomb", "Un mar de acido explota y quema todo.", 22, 60, 300, Strain.BODY, 26, (p, d) -> {
                    aroundHit(p, d, 7, 18, 1.5);
                    for (LivingEntity t : around(p, 7)) t.addEffect(Fx.eff(MobEffects.POISON, 120, 1));
                    Vfx.shockwave(Vfx.level(p), ACID, p.position().add(0, 0.5, 0), 7, 8);
                })));
    }

    // Generico: Super Strength
    private static Quirk superStrength() {
        return new Quirk("super_strength", "Super Strength", "Super Strength",
                "Fuerza sobrehumana pura. Sencillo y confiable: golpes, saltos y resistencia.", List.of(
                ab("Golpe fuerte", "Golpe con toda la fuerza.", 1, 15, 30, Strain.BODY, 8, (p, d) -> {
                    hit(p, d, 3.5, 1.4, 9, 1.2);
                    Vfx.punch(p, BLUE, ParticleTypes.CRIT, 3, false);
                }),
                toggle("Poder bruto", "Modo: ataque, vida y resistencia superiores.", 3, 10,
                        new Toggle(2.0, Strain.BODY, 1.2, ParticleTypes.CRIT)
                                .mod(Attributes.ATTACK_DAMAGE, 4, 0.12, ADD)
                                .mod(Attributes.KNOCKBACK_RESISTANCE, 0.3, 0, ADD)
                                .mod(Attributes.MAX_HEALTH, 4, 0, ADD),
                        (p, d) -> Vfx.shockwave(Vfx.level(p), ParticleTypes.CRIT, p.position().add(0, 0.2, 0), 2, 4)),
                ab("Salto de poder", "Un salto enorme y aterrizaje sacudiendo el suelo.", 5, 20, 80, Strain.BODY, 10, (p, d) -> {
                    dash(p, 0.9, 1.1);
                    Scheduler.later(18, () -> {
                        aroundHit(p, d, 4, 8, 1.2);
                        Vfx.shockwave(Vfx.level(p), ParticleTypes.CAMPFIRE_COSY_SMOKE, p.position().add(0, 0.2, 0), 4, 5);
                    });
                }),
                ab("Lanzar", "Agarras y lanzas al enemigo mirado.", 8, 25, 100, Strain.BODY, 12, (p, d) -> {
                    LivingEntity t = rayTarget(p, 4);
                    if (t != null) {
                        Vec3 v = p.getLookAngle().scale(2.0);
                        t.setDeltaMovement(v.x, 0.7, v.z);
                        t.hurtMarked = true;
                        t.hurt(p.damageSources().playerAttack(p), (float) (8 * d.powerMultiplier()));
                        Vfx.impact(Vfx.level(p), t.position().add(0, 1, 0));
                    }
                }),
                ab("Terremoto", "Golpe al suelo con onda de choque.", 12, 40, 160, Strain.BODY, 18, (p, d) -> {
                    aroundHit(p, d, 6, 13, 1.8);
                    Vfx.shockwave(Vfx.level(p), ParticleTypes.CAMPFIRE_COSY_SMOKE, p.position().add(0, 0.2, 0), 6, 6);
                    Vfx.sound(p, SoundEvents.GENERIC_EXPLODE, 0.8f, 0.7f);
                }),
                awakened("Puño devastador", "Un golpe a pleno poder.", 22, 60, 300, Strain.BODY, 28, (p, d) -> {
                    hit(p, d, 7, 3, 32, 3.0);
                    Vfx.punch(p, BLUE, ParticleTypes.CRIT, 7, true);
                })));
    }
}
