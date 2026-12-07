package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Herramientas para escribir quirks: constructores de habilidades y utilidades de combate.
 * Uso: import static com.plusultra.quirk.QuirkDsl.*;
 */
public final class QuirkDsl {
    private QuirkDsl() {}

    public static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;
    public static final AttributeModifier.Operation MULT_BASE = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
    public static final AttributeModifier.Operation MULT_TOTAL = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

    // ---------- Constructores de habilidades ----------

    /** Habilidad instantanea. Parametros: nombre, descripcion, nivel, energia, recarga (ticks), sobrecarga (tipo y cantidad), accion. */
    public static Ability ab(String name, String desc, int lvl, int cost, int cd, Strain s, int amt, Ability.Action act) {
        return new Ability(name, desc, lvl, cost, cd, s, amt, false, null, act, -1);
    }

    /** Habilidad instantanea que exige haber despertado. */
    public static Ability awakened(String name, String desc, int lvl, int cost, int cd, Strain s, int amt, Ability.Action act) {
        return new Ability(name, desc, lvl, cost, cd, s, amt, true, null, act, -1);
    }

    /** Modo activable (se enciende y se apaga). cost = energia al encenderlo, onOn = efecto visual al encenderlo. */
    public static Ability toggle(String name, String desc, int lvl, int cost, Toggle t, Ability.Action onOn) {
        return new Ability(name, desc, lvl, cost, 20, Strain.NONE, 0, false, t, onOn, -1);
    }

    /** Modo activable que exige haber despertado. */
    public static Ability toggleA(String name, String desc, int lvl, int cost, Toggle t, Ability.Action onOn) {
        return new Ability(name, desc, lvl, cost, 20, Strain.NONE, 0, true, t, onOn, -1);
    }

    // ---------- Posiciones y objetivos ----------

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

    /** Entidades vivas alrededor de un punto cualquiera. */
    public static List<LivingEntity> aroundPoint(ServerPlayer p, Vec3 c, double radius) {
        AABB box = new AABB(c.x - radius, c.y - radius, c.z - radius, c.x + radius, c.y + radius, c.z + radius);
        return p.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive());
    }

    /** El enemigo mas cercano que el jugador esta mirando (hasta "range" bloques), o null. */
    public static LivingEntity rayTarget(ServerPlayer p, double range) {
        Vec3 from = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 to = from.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive())) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.4).clip(from, to);
            if (hit.isPresent()) {
                double dist = from.distanceToSqr(hit.get());
                if (dist < bestDist) {
                    bestDist = dist;
                    best = e;
                }
            }
        }
        return best;
    }

    // ---------- Danio ----------

    /** Golpe frontal: dano + empuje + marca de impacto. Devuelve a quienes golpeo. */
    public static List<LivingEntity> hit(ServerPlayer p, PlayerData d, double range, double width,
                                         double baseDamage, double knock) {
        double dmg = baseDamage * d.powerMultiplier();
        List<LivingEntity> targets = targetsInFront(p, range, width);
        ServerLevel l = Vfx.level(p);
        for (LivingEntity t : targets) {
            t.hurt(p.damageSources().playerAttack(p), (float) dmg);
            if (knock > 0) t.knockback(knock, p.getX() - t.getX(), p.getZ() - t.getZ());
            Vfx.impact(l, t.position().add(0, t.getBbHeight() / 2, 0));
        }
        return targets;
    }

    /** Golpe en area alrededor del jugador. Devuelve a quienes golpeo. */
    public static List<LivingEntity> aroundHit(ServerPlayer p, PlayerData d, double radius,
                                               double baseDamage, double knock) {
        double dmg = baseDamage * d.powerMultiplier();
        List<LivingEntity> targets = around(p, radius);
        ServerLevel l = Vfx.level(p);
        for (LivingEntity t : targets) {
            t.hurt(p.damageSources().playerAttack(p), (float) dmg);
            if (knock > 0) t.knockback(knock, p.getX() - t.getX(), p.getZ() - t.getZ());
            Vfx.impact(l, t.position().add(0, t.getBbHeight() / 2, 0));
        }
        return targets;
    }

    // ---------- Movimiento y particulas ----------

    /** Impulso en la direccion de la mirada. */
    public static void dash(ServerPlayer p, double horizontal, double vertical) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * horizontal, vertical, look.z * horizontal);
        p.hurtMarked = true;
    }

    /** Particulas (se envian desde el servidor). */
    public static void fx(ServerPlayer p, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        Vfx.burst(Vfx.level(p), type, pos, count, spread, speed);
    }
}
