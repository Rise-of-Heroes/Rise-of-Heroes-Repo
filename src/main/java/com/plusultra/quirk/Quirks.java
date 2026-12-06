package com.plusultra.quirk;

import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro de quirks. Para agregar uno nuevo: crea un Quirk aqui y llama a register().
 * Cada quirk tiene hasta 3 habilidades (teclas Z, X, C).
 */
public class Quirks {
    private static final Map<String, Quirk> ALL = new LinkedHashMap<>();

    public static Quirk get(String id) { return ALL.get(id); }

    public static List<String> ids() { return new ArrayList<>(ALL.keySet()); }

    public static Quirk random(RandomSource rng) {
        List<Quirk> list = new ArrayList<>(ALL.values());
        return list.get(rng.nextInt(list.size()));
    }

    private static void register(Quirk q) { ALL.put(q.id(), q); }

    static {
        // ================= DEKU: ONE FOR ALL =================
        register(new Quirk("one_for_all", "One For All (Deku)", List.of(
                new Ability("Smash", 1, 20, 40, (p, d) -> {
                    hit(p, d, 4, 1.5, 8, 1.2);
                    fx(p, ParticleTypes.EXPLOSION, front(p, 2.5), 3, 0.5, 0);
                }),
                new Ability("Full Cowl", 4, 40, 400, (p, d) -> {
                    int t = (int) (300 * d.powerMultiplier());
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1));
                    fx(p, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 40, 0.6, 0.1);
                }),
                new Ability("Delaware Smash", 12, 70, 240, (p, d) -> {
                    hit(p, d, 8, 3, 25, 3.0);
                    fx(p, ParticleTypes.EXPLOSION_EMITTER, front(p, 3), 1, 0, 0);
                })
        )));

        // ================= SHOTO: MITAD FRIO, MITAD CALOR =================
        register(new Quirk("half_cold_half_hot", "Mitad Frio, Mitad Calor (Shoto)", List.of(
                new Ability("Hielo", 1, 20, 40, (p, d) -> {
                    int dur = (int) (100 * d.powerMultiplier());
                    for (LivingEntity t : targetsInFront(p, 7, 1.5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, 3));
                        t.setTicksFrozen(t.getTicksRequiredToFreeze() + 60);
                    }
                    fx(p, ParticleTypes.SNOWFLAKE, front(p, 3), 40, 1.5, 0.02);
                }),
                new Ability("Fuego", 1, 20, 40, (p, d) -> {
                    for (LivingEntity t : targetsInFront(p, 7, 1.5)) {
                        t.igniteForSeconds((float) (5 * d.powerMultiplier()));
                    }
                    fx(p, ParticleTypes.FLAME, front(p, 3), 40, 1.5, 0.02);
                }),
                new Ability("Muro de hielo", 12, 50, 160, (p, d) -> {
                    for (LivingEntity t : around(p, 5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 4));
                        t.knockback(1.0, p.getX() - t.getX(), p.getZ() - t.getZ());
                    }
                    fx(p, ParticleTypes.SNOWFLAKE, p.position().add(0, 1, 0), 120, 3, 0.05);
                })
        )));

        // ================= KATSUKI: EXPLOSION =================
        register(new Quirk("explosion", "Explosion (Katsuki)", List.of(
                new Ability("Explosion", 1, 25, 50, (p, d) -> {
                    Vec3 f = front(p, 3);
                    float power = (float) Math.min(2.0 + d.getLevel() * 0.05, 4.0);
                    // NONE = no destruye bloques. Cambia a Level.ExplosionInteraction.TNT si quieres que rompa bloques.
                    p.level().explode(p, f.x, f.y, f.z, power, Level.ExplosionInteraction.NONE);
                }),
                new Ability("Propulsion", 8, 35, 120, (p, d) -> {
                    dash(p, 1.6, 0.4 + p.getLookAngle().y * 1.2);
                    fx(p, ParticleTypes.FLAME, p.position().add(0, 0.5, 0), 25, 0.3, 0.05);
                }),
                new Ability("Gran Explosion", 20, 80, 300, (p, d) -> {
                    Vec3 f = front(p, 5);
                    p.level().explode(p, f.x, f.y, f.z, 5.0f, Level.ExplosionInteraction.NONE);
                })
        )));

        // ================= FUMIKAGE: DARK SHADOW =================
        register(new Quirk("dark_shadow", "Dark Shadow (Fumikage)", List.of(
                new Ability("Sombra Oscura", 1, 20, 40, (p, d) -> {
                    double night = p.level().isNight() ? 1.5 : 1.0; // mas fuerte de noche
                    for (LivingEntity t : hit(p, d, 6, 2, 7 * night, 0.6)) {
                        t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                    }
                    fx(p, ParticleTypes.SQUID_INK, front(p, 3), 30, 1.0, 0.05);
                }),
                new Ability("Sombra Veloz", 5, 30, 100, (p, d) -> {
                    dash(p, 1.8, 0.2);
                    fx(p, ParticleTypes.SQUID_INK, p.position().add(0, 1, 0), 30, 0.5, 0.05);
                }),
                new Ability("Furia de Sombra", 15, 70, 240, (p, d) -> {
                    double night = p.level().isNight() ? 1.5 : 1.0;
                    for (LivingEntity t : aroundHit(p, d, 5, 10 * night, 1.5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    }
                    fx(p, ParticleTypes.SQUID_INK, p.position().add(0, 1, 0), 120, 3, 0.1);
                })
        )));

        // ================= URARAKA: ZERO GRAVITY =================
        register(new Quirk("zero_gravity", "Zero Gravity (Uraraka)", List.of(
                new Ability("Gravedad Cero", 1, 20, 60, (p, d) -> {
                    int dur = (int) (80 * d.powerMultiplier());
                    for (LivingEntity t : targetsInFront(p, 8, 2)) {
                        t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, dur, 0));
                    }
                    fx(p, ParticleTypes.END_ROD, front(p, 3), 30, 1.5, 0.03);
                }),
                new Ability("Flotar", 5, 30, 160, (p, d) -> {
                    p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 250, 0));
                    fx(p, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 30, 0.5, 0.03);
                }),
                new Ability("Lluvia de Meteoros", 12, 70, 260, (p, d) -> {
                    double dmg = 10 * d.powerMultiplier();
                    for (LivingEntity t : around(p, 8)) {
                        t.setDeltaMovement(0, 1.4, 0);
                        t.hurtMarked = true;
                        t.hurt(p.damageSources().playerAttack(p), (float) dmg);
                    }
                    fx(p, ParticleTypes.CRIT, p.position().add(0, 2, 0), 100, 4, 0.2);
                })
        )));

        // ================= MONOMA: COPY =================
        register(new Quirk("copy", "Copy (Monoma)", List.of(
                new Ability("Copiar 1", 1, 25, 60, (p, d) -> copy(p, d, 0)),
                new Ability("Copiar 2", 5, 35, 80, (p, d) -> copy(p, d, 1)),
                new Ability("Copiar 3", 12, 50, 120, (p, d) -> copy(p, d, 2))
        )));

        // ================= KENDO: BIG FISTS =================
        register(new Quirk("big_fists", "Big Fist (Kendo)", List.of(
                new Ability("Mano Grande", 1, 20, 40, (p, d) -> {
                    hit(p, d, 5, 2, 5, 1.2);
                    fx(p, ParticleTypes.CLOUD, front(p, 3), 15, 0.8, 0.05);
                }),
                new Ability("Puno Gigante", 6, 40, 120, (p, d) -> {
                    hit(p, d, 8, 2.5, 12, 2.0);
                    fx(p, ParticleTypes.CLOUD, front(p, 5), 30, 1.2, 0.05);
                }),
                new Ability("Palma Aplastante", 14, 65, 240, (p, d) -> {
                    for (LivingEntity t : aroundHit(p, d, 6, 15, 1.5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    }
                    fx(p, ParticleTypes.CLOUD, p.position().add(0, 0.5, 0), 80, 3, 0.1);
                })
        )));

        // ================= KIRISHIMA: HARDENING =================
        register(new Quirk("hardening", "Hardening (Kirishima)", List.of(
                new Ability("Endurecer", 1, 25, 300, (p, d) -> {
                    int t = (int) (300 * d.powerMultiplier());
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 2));
                    fx(p, ParticleTypes.CRIT, p.position().add(0, 1, 0), 30, 0.5, 0.1);
                }),
                new Ability("Puno Duro", 4, 25, 60, (p, d) -> {
                    hit(p, d, 3.5, 1.5, 9, 0.8);
                    fx(p, ParticleTypes.CRIT, front(p, 2), 20, 0.5, 0.2);
                }),
                new Ability("Unbreakable", 15, 70, 600, (p, d) -> {
                    int t = (int) (400 * d.powerMultiplier());
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, 3));
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, t, 2));
                    fx(p, ParticleTypes.CRIT, p.position().add(0, 1, 0), 60, 0.7, 0.2);
                })
        )));

        // ================= IIDA: ENGINE =================
        register(new Quirk("engine", "Engine (Iida)", List.of(
                new Ability("Motor", 1, 20, 200, (p, d) -> {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 3));
                    fx(p, ParticleTypes.SMOKE, p.position().add(0, 0.3, 0), 20, 0.3, 0.02);
                }),
                new Ability("Patada Veloz", 5, 35, 100, (p, d) -> {
                    dash(p, 1.8, 0.2);
                    hit(p, d, 3, 1.5, 7, 1.0);
                    fx(p, ParticleTypes.SMOKE, p.position().add(0, 0.5, 0), 30, 0.4, 0.05);
                }),
                new Ability("Recipro Burst", 15, 70, 400, (p, d) -> {
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 6));
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP, 100, 2));
                    fx(p, ParticleTypes.FLAME, p.position().add(0, 0.3, 0), 40, 0.4, 0.05);
                })
        )));

        // ================= TSUYU: FROG =================
        register(new Quirk("frog", "Frog (Tsuyu)", List.of(
                new Ability("Salto Rana", 1, 15, 60, (p, d) -> {
                    dash(p, 0.9, 1.0);
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0));
                }),
                new Ability("Lengua", 4, 25, 80, (p, d) -> {
                    double dmg = 3 * d.powerMultiplier();
                    for (LivingEntity t : targetsInFront(p, 9, 1.5)) {
                        Vec3 pull = p.position().subtract(t.position()).normalize().scale(1.3);
                        t.setDeltaMovement(pull.x, 0.3, pull.z);
                        t.hurtMarked = true;
                        t.hurt(p.damageSources().playerAttack(p), (float) dmg);
                    }
                    fx(p, ParticleTypes.CRIT, front(p, 4), 20, 1.0, 0.05);
                }),
                new Ability("Veneno", 10, 40, 160, (p, d) -> {
                    int dur = (int) (100 * d.powerMultiplier());
                    for (LivingEntity t : targetsInFront(p, 5, 1.5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.POISON, dur, 1));
                    }
                    fx(p, ParticleTypes.HAPPY_VILLAGER, front(p, 3), 30, 1.0, 0.02);
                })
        )));

        // ================= MINA: ACID =================
        register(new Quirk("acid", "Acid (Mina)", List.of(
                new Ability("Acido", 1, 20, 40, (p, d) -> {
                    for (LivingEntity t : hit(p, d, 6, 1.5, 4, 0)) {
                        t.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                    }
                    fx(p, ParticleTypes.HAPPY_VILLAGER, front(p, 3), 30, 1.0, 0.03);
                }),
                new Ability("Charco Acido", 6, 30, 100, (p, d) -> {
                    for (LivingEntity t : targetsInFront(p, 6, 2.5)) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                        t.hurt(p.damageSources().playerAttack(p), (float) (2 * d.powerMultiplier()));
                    }
                    fx(p, ParticleTypes.HAPPY_VILLAGER, front(p, 3), 50, 1.5, 0.02);
                }),
                new Ability("Lluvia Acida", 12, 60, 220, (p, d) -> {
                    for (LivingEntity t : aroundHit(p, d, 6, 8, 0)) {
                        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                    }
                    fx(p, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 2, 0), 100, 3, 0.1);
                })
        )));

        // ================= GENERICO: SUPER FUERZA =================
        register(new Quirk("super_strength", "Super Fuerza", List.of(
                new Ability("Golpe", 1, 20, 40, (p, d) -> {
                    hit(p, d, 4, 1.5, 6, 1.2);
                    fx(p, ParticleTypes.EXPLOSION, front(p, 2.5), 3, 0.5, 0);
                }),
                new Ability("Salto", 5, 30, 100, (p, d) -> {
                    dash(p, 1.2, 1.1);
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                }),
                new Ability("Puno Pleno", 15, 60, 200, (p, d) -> {
                    hit(p, d, 6, 3, 20, 2.5);
                    fx(p, ParticleTypes.EXPLOSION_EMITTER, front(p, 3), 1, 0, 0);
                })
        )));
    }

    // ---------------- Monoma: copiar ----------------

    /** Copia la habilidad nro. idx del quirk del jugador mas cercano (o de uno al azar si no hay nadie). */
    private static void copy(ServerPlayer p, PlayerData d, int idx) {
        ServerLevel level = (ServerLevel) p.level();
        Quirk source = null;
        String from = null;
        double best = 15 * 15;
        for (ServerPlayer o : level.players()) {
            if (o == p) continue;
            double dist = o.distanceToSqr(p);
            if (dist > best) continue;
            Quirk q = get(o.getData(ModAttachments.PLAYER_DATA).getQuirk());
            if (q == null || q.id().equals("copy")) continue;
            best = dist;
            source = q;
            from = o.getName().getString();
        }
        if (source == null) {
            List<String> pool = ids();
            pool.remove("copy");
            source = get(pool.get(p.getRandom().nextInt(pool.size())));
            from = "tu memoria";
        }
        Ability a = source.ability(idx);
        if (a == null) {
            p.displayClientMessage(Component.literal("No hay nada que copiar en ese slot."), true);
            return;
        }
        if (d.getLevel() < a.minLevel()) {
            p.displayClientMessage(Component.literal("Aun no puedes copiar " + a.name() + " (nivel " + a.minLevel() + ")"), true);
            return;
        }
        p.displayClientMessage(Component.literal("Copiaste " + a.name() + " de " + from), true);
        a.action().use(p, d);
    }

    // ---------------- Utilidades ----------------

    /** Punto delante del jugador a "dist" bloques, a la altura de los ojos. */
    public static Vec3 front(ServerPlayer p, double dist) {
        return p.getEyePosition().add(p.getLookAngle().scale(dist));
    }

    /** Entidades vivas en una caja delante del jugador. */
    public static List<LivingEntity> targetsInFront(ServerPlayer p, double range, double width) {
        Vec3 look = p.getLookAngle();
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(width);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
    }

    /** Entidades vivas alrededor del jugador. */
    public static List<LivingEntity> around(ServerPlayer p, double radius) {
        AABB box = p.getBoundingBox().inflate(radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
    }

    /** Golpe frontal: daño + empuje. Devuelve a quienes golpeo. */
    private static List<LivingEntity> hit(ServerPlayer p, PlayerData d, double range, double width,
                                          double baseDamage, double knock) {
        double dmg = baseDamage * d.powerMultiplier();
        List<LivingEntity> targets = targetsInFront(p, range, width);
        for (LivingEntity t : targets) {
            t.hurt(p.damageSources().playerAttack(p), (float) dmg);
            if (knock > 0) t.knockback(knock, p.getX() - t.getX(), p.getZ() - t.getZ());
        }
        return targets;
    }

    /** Golpe en area alrededor del jugador. Devuelve a quienes golpeo. */
    private static List<LivingEntity> aroundHit(ServerPlayer p, PlayerData d, double radius,
                                                double baseDamage, double knock) {
        double dmg = baseDamage * d.powerMultiplier();
        List<LivingEntity> targets = around(p, radius);
        for (LivingEntity t : targets) {
            t.hurt(p.damageSources().playerAttack(p), (float) dmg);
            if (knock > 0) t.knockback(knock, p.getX() - t.getX(), p.getZ() - t.getZ());
        }
        return targets;
    }

    /** Impulso en la direccion de la mirada. */
    private static void dash(ServerPlayer p, double horizontal, double vertical) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * horizontal, vertical, look.z * horizontal);
        p.hurtMarked = true;
    }

    /** Particulas (se envian desde el servidor). */
    private static void fx(ServerPlayer p, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        ((ServerLevel) p.level()).sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread / 2, spread, speed);
    }
}
