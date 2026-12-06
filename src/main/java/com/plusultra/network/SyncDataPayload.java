package com.plusultra.network;

import com.plusultra.PlusUltra;
import com.plusultra.data.PlayerData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Servidor -> cliente: copia de los datos del jugador (para el HUD). */
public record SyncDataPayload(int level, int xp, int skillPoints, String quirk, List<String> skills, double energy)
        implements CustomPacketPayload {

    public static final Type<SyncDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "sync_data"));

    public static final StreamCodec<ByteBuf, SyncDataPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncDataPayload::level,
            ByteBufCodecs.VAR_INT, SyncDataPayload::xp,
            ByteBufCodecs.VAR_INT, SyncDataPayload::skillPoints,
            ByteBufCodecs.STRING_UTF8, SyncDataPayload::quirk,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SyncDataPayload::skills,
            ByteBufCodecs.DOUBLE, SyncDataPayload::energy,
            SyncDataPayload::new);

    public static SyncDataPayload from(PlayerData d) {
        return new SyncDataPayload(d.getLevel(), d.getXp(), d.getSkillPoints(), d.getQuirk(),
                List.copyOf(d.getSkills()), d.getEnergy());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
