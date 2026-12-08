package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import com.plusultra.data.ModAttachments;
import com.plusultra.network.RopePayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Latigos y lenguas: atraen enemigos, y si apuntas a un bloque te cuelgas y te columpias.
 * Agachado (shift) mientras estas colgado = sueltas y sales disparado con el impulso.
 * Agachado al lanzar contra un enemigo = te lanzas hacia el.
 */
public class Grapple {
    public static final int WHIP = RopePayload.WHIP;
    public static final int TONGUE = RopePayload.TONGUE;
    public static final int SCARF = RopePayload.SCARF;
    /** Un columpio dura casi indefinidamente (30 s); la recarga llega al tocar el suelo. */
    private static final int MAX_TICKS = 600;
    private static final Map<UUID, State> ACTIVE = new HashMap<>();

    private static final class State {
        final Vec3 anchor;
        double length;
        int age = 0;
        final int kind;
        State(Vec3 anchor, double length, int kind) {
            this.anchor = anchor;
            this.length = length;
            this.kind = kind;
        }
    }

    /** Jugadores en cadena de columpios: indice de la habilidad del latigo, hasta que tocan el suelo. */
    private static final Map<UUID, Integer> CHAIN = new HashMap<>();

    public static boolean active(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }

    /** Indice de la habilidad cuya cadena de columpios esta en curso (o -1). */
    public static int chainIdx(ServerPlayer p) { return CHAIN.getOrDefault(p.getUUID(), -1); }

    private static int findIdx(Quirk q, int kind) {
        String key = kind == WHIP ? "Latigo" : kind == SCARF ? "Bufanda" : "Lengua";
        for (int i = 0; q != null && i < q.abilities().size(); i++) {
            if (q.ability(i).name().startsWith(key)) return i;
        }
        return -1;
    }

    /** Cada tick: al tocar el suelo tras columpiarte empieza la recarga de la habilidad. */
    public static void tick(ServerPlayer p, PlayerData d) {
        Integer idx = CHAIN.get(p.getUUID());
        if (idx == null || ACTIVE.containsKey(p.getUUID()) || !p.onGround()) return;
        CHAIN.remove(p.getUUID());
        Quirk q = Quirks.get(d.getQuirk());
        Ability a = q == null ? null : q.ability(idx);
        if (a == null) return;
        d.setCooldown(idx, p.level().getGameTime() + (long) (a.cooldownTicks() * d.cooldownFactor()));
        p.displayClientMessage(Component.literal(a.name() + ": recargando"), true);
    }

    /** Los latigos negros y la bufanda no hieren: amarran (inmovilizan) al objetivo. */
    private static boolean binds(int kind) { return kind == WHIP || kind == SCARF; }

    /** Amarra a un enemigo durante "ticks": no se mueve. */
    public static void bind(LivingEntity t, int ticks) {
        t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, ticks, 7));
        t.addEffect(Fx.eff(MobEffects.WEAKNESS, ticks, 1));
    }

    /** Lanza el latigo: enemigo (atraer / lanzarte hacia el), bloque (columpio) o nada. */
    public static void whip(ServerPlayer p, PlayerData d, double range, int kind, double damage) {
        if (active(p)) {
            release(p, true);
            return;
        }
        ServerLevel l = Vfx.level(p);
        Vec3 from = p.getEyePosition().add(0, -0.5, 0);

        LivingEntity t = QuirkDsl.rayTarget(p, range);
        if (t != null) {
            Vec3 target = t.position().add(0, t.getBbHeight() / 2, 0);
            boolean zip = p.isShiftKeyDown();
            showRope(p, kind, target, t.getId(), 3, zip ? 10 : (binds(kind) ? 70 : 8));
            Scheduler.later(3, () -> {
                if (!t.isAlive() || !p.isAlive()) return;
                if (zip) {
                    Vec3 dir = target.subtract(p.position().add(0, 0.9, 0)).normalize().scale(1.7);
                    p.setDeltaMovement(dir.x, dir.y + 0.25, dir.z);
                    p.hurtMarked = true;
                    p.fallDistance = 0;
                } else {
                    Vec3 pull = p.position().subtract(t.position()).normalize().scale(1.7);
                    t.setDeltaMovement(pull.x, 0.4, pull.z);
                    t.hurtMarked = true;
                    if (binds(kind)) bind(t, 60);
                    else t.addEffect(Fx.eff(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                }
                if (!binds(kind)) t.hurt(p.damageSources().playerAttack(p), (float) (damage * d.powerMultiplier()));
                Vfx.impact(l, target);
                Vfx.sound(l, target, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.8f);
            });
            return;
        }

        Vec3 to = from.add(p.getLookAngle().scale(range));
        BlockHitResult hit = l.clip(new ClipContext(p.getEyePosition(), to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 anchor = hit.getLocation();
            showRope(p, kind, anchor, -1, 3, MAX_TICKS + 10);
            Scheduler.later(3, () -> start(p, anchor, kind));
        } else {
            showRope(p, kind, to, -1, 4, 8);
            p.displayClientMessage(Component.literal("Nada a lo que agarrarse"), true);
        }
    }

    private static void start(ServerPlayer p, Vec3 anchor, int kind) {
        if (!p.isAlive()) return;
        State st = new State(anchor, p.getEyePosition().distanceTo(anchor), kind);
        PlayerData pd = p.getData(ModAttachments.PLAYER_DATA);
        com.plusultra.quirk.Achievements.grant(p, pd, "swing");
        // Mientras te columpias no hay recarga; empieza al tocar el suelo
        int idx = findIdx(Quirks.get(pd.getQuirk()), kind);
        if (idx >= 0) {
            CHAIN.put(p.getUUID(), idx);
            pd.setCooldown(idx, 0);
        }
        ACTIVE.put(p.getUUID(), st);
        Vfx.sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.8f, 1.4f);
        p.displayClientMessage(Component.literal("Colgado: agachate para soltarte y salir disparado"), true);
        step(p, st);
    }

    private static void step(ServerPlayer p, State st) {
        if (ACTIVE.get(p.getUUID()) != st) return;
        if (!p.isAlive() || p.isRemoved()) {
            ACTIVE.remove(p.getUUID());
            return;
        }
        st.age++;
        if (st.age > 8 && p.isShiftKeyDown()) {
            release(p, true);
            return;
        }
        if (st.age > MAX_TICKS) {
            release(p, false);
            return;
        }

        Vec3 pos = p.position().add(0, 0.9, 0);
        Vec3 toA = st.anchor.subtract(pos);
        double dist = toA.length();
        if (dist < 1.6) {
            release(p, true);
            return;
        }
        Vec3 dir = toA.scale(1.0 / dist);
        Vec3 v = p.getDeltaMovement();

        // Cuerda tensa: se quita la velocidad que te aleja del ancla (efecto pendulo)
        if (dist > st.length) {
            double vr = v.dot(dir);
            if (vr < 0) v = v.subtract(dir.scale(vr));
            v = v.add(dir.scale(Math.min(0.5, (dist - st.length) * 0.2)));
        }
        // Recoge un poco de cuerda y deja controlar el balanceo con la mirada
        v = v.add(dir.scale(0.03));
        st.length = Math.max(2.5, st.length - 0.05);
        Vec3 look = p.getLookAngle();
        v = v.add(look.x * 0.012, 0, look.z * 0.012);

        p.setDeltaMovement(v);
        p.hurtMarked = true;
        p.fallDistance = 0;

        Scheduler.later(1, () -> step(p, st));
    }

    /** Suelta la cuerda. Con boost = true conservas la velocidad y sales disparado. */
    public static void release(ServerPlayer p, boolean boost) {
        State st = ACTIVE.remove(p.getUUID());
        if (st == null) return;
        showRope(p, st.kind, Vec3.ZERO, -1, 0, 0);
        if (boost) {
            Vec3 v = p.getDeltaMovement().scale(1.25);
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(v.x + look.x * 0.25, v.y + 0.2, v.z + look.z * 0.25);
            p.hurtMarked = true;
            Vfx.burst(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 0.9, 0), 12, 0.3, 0.05);
        }
        p.fallDistance = 0;
    }

    /** Se llama al cambiar de quirk o morir. */
    public static void clear(ServerPlayer p) {
        CHAIN.remove(p.getUUID());
        if (ACTIVE.remove(p.getUUID()) != null) showRope(p, WHIP, Vec3.ZERO, -1, 0, 0);
    }

    /** Dibuja una cuerda en los clientes cercanos (life = 0 borra las del jugador). */
    public static void showRope(ServerPlayer p, int kind, Vec3 anchor, int targetId, int extend, int life) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,
                new RopePayload(p.getId(), kind, anchor.x, anchor.y, anchor.z, targetId, extend, life));
    }
}
