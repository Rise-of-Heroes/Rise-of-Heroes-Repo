package com.plusultra.event;

import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.network.AnimationPayload;
import com.plusultra.quirk.Vfx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Detecta subidas de nivel y cambios de reputacion y lanza las animaciones en pantalla. */
public class Announcer {
    private static final String[] HERO_LINES = {
            "Empiezas a ganarte la confianza", "La gente te reconoce en la calle", "Eres un ejemplo para otros",
            "Un simbolo de esperanza", "El simbolo de la paz"};
    private static final String[] VILLAIN_LINES = {
            "Empiezan a desconfiar de ti", "Las aldeas cierran sus puertas", "Tu nombre da miedo",
            "Nadie esta a salvo", "El terror hecho persona"};

    public static void tick(ServerPlayer p, PlayerData d) {
        String title = Titles.karmaTitle(d.getKarma());
        if (d.getLastLevel() < 0 || d.getLastKarmaTitle() == null) {
            // Primera vez tras entrar: solo se memoriza el estado, sin animacion
            d.setLastLevel(d.getLevel());
            d.setLastKarmaTitle(title);
            return;
        }

        if (d.getLevel() > d.getLastLevel()) {
            PacketDistributor.sendToPlayer(p, new AnimationPayload(AnimationPayload.LEVEL_UP,
                    "NIVEL " + d.getLevel(), "PLUS ULTRA!  " + Titles.levelRank(d.getLevel())));
            Vfx.sound(p, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        d.setLastLevel(d.getLevel());

        if (!title.equals(d.getLastKarmaTitle())) {
            int k = d.getKarma();
            if (Titles.isHero(k)) {
                PacketDistributor.sendToPlayer(p, new AnimationPayload(AnimationPayload.HERO,
                        title.toUpperCase(), HERO_LINES[Math.min(4, Titles.karmaTier(k) - 1)]));
                Vfx.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            } else if (Titles.isVillain(k)) {
                PacketDistributor.sendToPlayer(p, new AnimationPayload(AnimationPayload.VILLAIN,
                        title.toUpperCase(), VILLAIN_LINES[Math.min(4, -Titles.karmaTier(k) - 1)]));
                Vfx.sound(p, SoundEvents.WITHER_SPAWN, 0.5f, 0.6f);
            }
            d.setLastKarmaTitle(title);
        }
    }
}
