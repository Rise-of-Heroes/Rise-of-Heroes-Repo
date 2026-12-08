package com.plusultra.quirk;

import com.plusultra.data.PlayerData;
import com.plusultra.network.WingsPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Servidor: estado de las alas (modo de vuelo) y coste de batirlas. */
public final class Wings {
    private Wings() {}

    /** Coste de energia de cada aleteo (el cliente lo pide cada medio segundo mientras mantienes SALTO). */
    public static final double FLAP_COST = 4.0;

    public static boolean active(PlayerData d, Quirk q) {
        if (q == null) return false;
        for (int i = 0; i < PlayerData.MAX_ABILITIES; i++) {
            Ability a = q.ability(i);
            if (a != null && a.isToggle() && a.toggle().isWings() && d.isToggleActive(i)) return true;
        }
        return false;
    }

    /** Avisa a los clientes que ven a este jugador (y a el mismo) si tiene las alas desplegadas. */
    public static void send(ServerPlayer p, boolean on) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new WingsPayload(p.getId(), on));
    }

    /** Aleteo: gasta energia; si no queda, se pliegan las alas. */
    public static void flap(ServerPlayer p, PlayerData d) {
        if (p.onGround() || !active(d, Quirks.get(d.getQuirk()))) return;
        if (!d.consumeEnergy(FLAP_COST)) {
            Toggles.deactivateAll(p, d);
            p.displayClientMessage(Component.literal("Alas: sin energia").withStyle(ChatFormatting.RED), true);
            return;
        }
        p.fallDistance = 0;
        Vfx.burst(Vfx.level(p), ParticleTypes.CLOUD, p.position().add(0, 1.2, 0), 4, 0.4, 0.02);
        Vfx.sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.35f, 1.6f);
    }
}
