package com.plusultra.quirk;

import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Despertar del quirk. Al despertar: +100 energia maxima, regeneracion extra y +50% de poder.
 * Requisito: nivel PlayerData.AWAKEN_LEVEL (20).
 */
public class Awakening {

    /** Devuelve null si salio bien, o el motivo por el que no se pudo. */
    public static String tryAwaken(ServerPlayer p) {
        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        Quirk q = Quirks.get(d.getQuirk());
        if (q == null) return "Primero necesitas un quirk (/plusultra quirks).";
        if (d.isAwakened()) return "Tu quirk ya esta despertado.";
        if (d.getLevel() < PlayerData.AWAKEN_LEVEL) {
            return "Necesitas nivel " + PlayerData.AWAKEN_LEVEL + " para despertar (vas en " + d.getLevel() + ").";
        }

        d.setAwakened(true);
        d.setEnergy(Double.MAX_VALUE);

        ServerLevel level = (ServerLevel) p.level();
        level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 150, 0.6, 1.0, 0.6, 0.4);
        p.addEffect(Fx.eff(MobEffects.GLOWING, 200, 0));
        p.addEffect(Fx.eff(MobEffects.DAMAGE_BOOST, 400, 1));

        p.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal(p.getName().getString() + " desperto su quirk: " + q.name() + "!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,
                new com.plusultra.network.AnimationPayload(com.plusultra.network.AnimationPayload.AWAKEN, "DESPERTAR", q.name()));
        ModNetwork.sync(p);
        return null;
    }
}
