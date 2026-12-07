package com.plusultra.network;

import com.plusultra.PlusUltra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: abre una pantalla (0 = eleccion de quirk, 1 = menu de habilidades). */
public record OpenScreenPayload(int screen) implements CustomPacketPayload {
    public static final int SELECT = 0;
    public static final int MENU = 1;

    public static final Type<OpenScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "open_screen"));

    public static final StreamCodec<ByteBuf, OpenScreenPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(OpenScreenPayload::new, OpenScreenPayload::screen);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
