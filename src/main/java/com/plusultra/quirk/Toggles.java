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
        Vfx.sound(p, SoundEvents.FIRECHARGE_USE, 0.7f, 1.3f);
        Vfx.burst((ServerLevel) p.level(), t.aura(), p.position().add(0, 1, 0), 30, 0.6, 0.1);
        p.displayClientMessage(Component.literal(a.name() + ": ACTIVADO").withStyle(ChatFormatting.GREEN), true);
    }

    /** Apaga el modo de la habilidad abilityIndex. */
    public static void deactivate(ServerPlayer p, PlayerData d, int abilityIndex, Ability a) {
        d.setToggle(abilityIndex, false);
        if (a != null && a.toggle() != null) {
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

            double drain = t.drainPerSecond() / 20.0 * (d.hasSkill(Skills.EFFICIENCY) ? 0.8 : 1.0);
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
            if (p.tickCount % 6 == 0 && t.aura() != null) {
                ((ServerLevel) p.level()).sendParticles(t.aura(), p.getX(), p.getY() + 1.0, p.getZ(),
                        3, 0.35, 0.6, 0.35, 0.02);
            }
        }
    }
}
