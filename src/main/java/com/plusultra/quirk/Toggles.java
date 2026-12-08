package com.plusultra.quirk;

import com.plusultra.PlusUltra;
import com.plusultra.data.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.List;

/** Activa, mantiene y desactiva los modos activables (mejoras personales). */
public class Toggles {

    /** Atributos que tocan los modos; sirve para limpiar modificadores viejos al entrar o reaparecer. */
    private static final List<Holder<Attribute>> USED = List.of(
            Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.ARMOR,
            Attributes.ARMOR_TOUGHNESS, Attributes.KNOCKBACK_RESISTANCE, Attributes.JUMP_STRENGTH,
            Attributes.GRAVITY, Attributes.SAFE_FALL_DISTANCE, Attributes.STEP_HEIGHT, Attributes.MAX_HEALTH);

    private static ResourceLocation modId(int abilityIndex, int n) {
        return ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "t" + abilityIndex + "_" + n);
    }

    /** Nombre del modo activo del mismo grupo que impide encender este, o null si no hay conflicto. */
    public static String conflict(PlayerData d, Quirk q, int abilityIndex, Ability a) {
        if (q == null || a.toggle() == null || a.toggle().group().isEmpty()) return null;
        for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) {
            if (i == abilityIndex || !d.isToggleActive(i)) continue;
            Ability o = q.ability(i);
            if (o != null && o.toggle() != null && o.toggle().group().equals(a.toggle().group())) return o.name();
        }
        return null;
    }

    /** Enciende el modo de la habilidad abilityIndex. */
    public static void activate(ServerPlayer p, PlayerData d, int abilityIndex, Ability a) {
        Toggle t = a.toggle();
        if (t == null) return;
        d.setToggle(abilityIndex, true);
        for (int n = 0; n < t.mods().size(); n++) {
            Toggle.Mod m = t.mods().get(n);
            AttributeInstance inst = p.getAttribute(m.attribute());
            if (inst == null) continue;
            ResourceLocation id = modId(abilityIndex, n);
            inst.removeModifier(id);
            inst.addTransientModifier(new AttributeModifier(id, m.amount(d.getLevel()), m.operation()));
        }
        if (t.isWings()) Wings.send(p, true);
        Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 0.7f, 1.3f);
        Vfx.burst((ServerLevel) p.level(), t.aura(), p.position().add(0, 1, 0), 30, 0.6, 0.1);
        p.displayClientMessage(Component.literal(a.name() + ": ACTIVADO").withStyle(ChatFormatting.GREEN), true);
    }

    /** Apaga el modo de la habilidad abilityIndex. */
    public static void deactivate(ServerPlayer p, PlayerData d, int abilityIndex, Ability a) {
        d.setToggle(abilityIndex, false);
        if (a != null && a.toggle() != null) {
            if (a.toggle().isWings()) Wings.send(p, false);
            for (int n = 0; n < a.toggle().mods().size(); n++) {
                AttributeInstance inst = p.getAttribute(a.toggle().mods().get(n).attribute());
                if (inst != null) inst.removeModifier(modId(abilityIndex, n));
            }
        }
    }

    /** Apaga todos los modos activos del jugador. */
    public static void deactivateAll(ServerPlayer p, PlayerData d) {
        Quirk q = Quirks.get(d.getQuirk());
        for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) {
            if (d.isToggleActive(i)) deactivate(p, d, i, q == null ? null : q.ability(i));
        }
        clearAllModifiers(p);
        d.setToggleMask(0);
        Wings.send(p, false);
    }

    /** Borra cualquier modificador nuestro que haya quedado (al entrar al mundo o reaparecer). */
    public static void clearAllModifiers(ServerPlayer p) {
        for (Holder<Attribute> attr : USED) {
            AttributeInstance inst = p.getAttribute(attr);
            if (inst == null) continue;
            for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) {
                for (int n = 0; n < 8; n++) inst.removeModifier(modId(i, n));
            }
        }
    }

    /** Se llama cada tick: gasta energia, suma sobrecarga y mantiene efectos y aura de los modos activos. */
    public static void tick(ServerPlayer p, PlayerData d) {
        if (d.getToggleMask() == 0) return;
        Quirk q = Quirks.get(d.getQuirk());
        if (q == null) {
            deactivateAll(p, d);
            return;
        }
        for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) {
            if (!d.isToggleActive(i)) continue;
            Ability a = q.ability(i);
            if (a == null || !a.isToggle()) {
                d.setToggle(i, false);
                continue;
            }
            Toggle t = a.toggle();

            double drainPerSec = t.drainPerSecond() + (t.isWings() && !p.onGround() ? 2.0 : 0.0);
            double auraFactor = Math.max(0.2, 1.0 - d.bonus(Skills.Effect.TOGGLE));
            double drain = drainPerSec / 20.0 * (d.hasSkill(Skills.EFFICIENCY) ? 0.8 : 1.0) * auraFactor;
            if (t.isWings() && p.tickCount % 40 == 0) Wings.send(p, true);
            if (!d.consumeEnergy(drain)) {
                deactivate(p, d, i, a);
                p.displayClientMessage(Component.literal(a.name() + ": sin energia, desactivado")
                        .withStyle(ChatFormatting.RED), true);
                continue;
            }

            if (t.strain() != Strain.NONE && Overload.addContinuous(p, d, t.strain(), t.strainPerSecond() / 20.0)) {
                deactivateAll(p, d);
                return;
            }

            if (p.tickCount % 20 == 0) {
                for (Toggle.Eff e : t.effects()) {
                    p.addEffect(Fx.silent(e.effect(), 60, e.amplifier()));
                }
            }
            if (t.lightning() != null && p.tickCount % 3 == 0) lightning(p, t);
            if (p.tickCount % 6 == 0 && t.aura() != null) {
                ((ServerLevel) p.level()).sendParticles(t.aura(), p.getX(), p.getY() + 1.0, p.getZ(),
                        3, 0.35, 0.6, 0.35, 0.02);
            }
        }
    }

    private static final net.minecraft.core.particles.DustParticleOptions CORE =
            Vfx.dust(0.85f, 1.0f, 0.92f, 0.7f);

    /**
     * Rayos verdes que serpentean por el cuerpo (como los de Full Cowl en el anime): hebras sinuosas con un
     * nucleo casi blanco y un resplandor verde, con alguna ramita suelta.
     */
    private static void lightning(ServerPlayer p, Toggle t) {
        ServerLevel l = (ServerLevel) p.level();
        java.util.Random r = new java.util.Random();
        for (int k = 0; k < t.lightningArcs(); k++) {
            double ang = r.nextDouble() * Math.PI * 2;
            net.minecraft.world.phys.Vec3 cur = p.position().add(Math.cos(ang) * 0.75, 0.05 + r.nextDouble() * 0.9, Math.sin(ang) * 0.75);
            net.minecraft.world.phys.Vec3 dir = new net.minecraft.world.phys.Vec3(Math.cos(ang) * 0.7, 0.6, Math.sin(ang) * 0.7).normalize();
            int segs = 5 + r.nextInt(4);
            for (int seg = 0; seg < segs; seg++) {
                // La direccion serpentea suavemente (curvas largas, no zigzag seco)
                dir = dir.add((r.nextDouble() - 0.5) * 0.9, (r.nextDouble() - 0.5) * 0.5, (r.nextDouble() - 0.5) * 0.9).normalize();
                net.minecraft.world.phys.Vec3 next = cur.add(dir.scale(0.32));
                // Nunca por encima del pecho: asi los rayos no tapan tu vista en primera persona
                if (next.y > p.getY() + 1.2 || next.distanceTo(p.getEyePosition()) < 0.9) break;
                Vfx.line(l, t.lightning(), cur, next, 3);          // resplandor verde
                Vfx.line(l, CORE, cur, next, 3);                    // nucleo claro
                if (r.nextInt(5) == 0) {                            // ramita corta
                    net.minecraft.world.phys.Vec3 br = next.add((r.nextDouble() - 0.5) * 0.6, (r.nextDouble() - 0.2) * 0.4, (r.nextDouble() - 0.5) * 0.6);
                    Vfx.line(l, t.lightning(), next, br, 2);
                }
                cur = next;
            }
            Vfx.burst(l, net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, cur, 2, 0.08, 0.05);
        }
    }
}
