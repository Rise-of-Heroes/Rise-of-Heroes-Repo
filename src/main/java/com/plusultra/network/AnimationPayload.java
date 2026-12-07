package com.plusultra.network;

import com.plusultra.PlusUltra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: lanza una animacion en pantalla (nivel, heroe, villano, despertar, logro). */
public record AnimationPayload(int kind, String title, String sub) implements CustomPacketPayload {
    public static final int LEVEL_UP = 0;
    public static final int HERO = 1;
    public static final int VILLAIN = 2;
    public static final int ACHIEVEMENT = 3;
    public static final int AWAKEN = 4;

    public static final Type<AnimationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "animation"));

    public static final StreamCodec<ByteBuf, AnimationPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AnimationPayload::kind,
            ByteBufCodecs.STRING_UTF8, AnimationPayload::title,
            ByteBufCodecs.STRING_UTF8, AnimationPayload::sub,
            AnimationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
