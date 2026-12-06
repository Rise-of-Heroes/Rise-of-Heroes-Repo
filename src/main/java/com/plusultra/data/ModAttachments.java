package com.plusultra.data;

import com.plusultra.PlusUltra;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, PlusUltra.MODID);

    /** Datos del jugador: nivel, xp, quirk, skills. Se guardan con el jugador y se copian al morir. */
    public static final Supplier<AttachmentType<PlayerData>> PLAYER_DATA = ATTACHMENTS.register(
            "player_data",
            () -> AttachmentType.builder(PlayerData::new)
                    .serialize(PlayerData.CODEC)
                    .copyOnDeath()
                    .build());
}
