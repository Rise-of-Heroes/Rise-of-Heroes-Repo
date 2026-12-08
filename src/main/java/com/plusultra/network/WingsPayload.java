package com.plusultra.network;

import com.plusultra.PlusUltra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: el jugador playerId tiene (on) o no las alas desplegadas. */
public record WingsPayload(int playerId, boolean on) implements CustomPacketPayload {
    public static final Type<WingsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "wings"));

    public static final StreamCodec<ByteBuf, WingsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WingsPayload::playerId,
            ByteBufCodecs.BOOL, WingsPayload::on,
            WingsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
