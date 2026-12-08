package com.plusultra.network;

import com.plusultra.PlusUltra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Servidor -> cliente: dibuja una cuerda (latigo negro o lengua) desde el jugador "ownerId".
 * Termina en la entidad targetId (si es >= 0) o en el punto fijo (ax, ay, az).
 * extend = ticks que tarda en estirarse; life = ticks que dura. life = 0 borra las cuerdas de ese jugador.
 */
public record RopePayload(int ownerId, int kind, double ax, double ay, double az,
                          int targetId, int extend, int life) implements CustomPacketPayload {
    public static final int WHIP = 0;
    public static final int TONGUE = 1;
    public static final int SCARF = 2;

    public static final Type<RopePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "rope"));

    public static final StreamCodec<ByteBuf, RopePayload> STREAM_CODEC = new StreamCodec<ByteBuf, RopePayload>() {
        @Override
        public RopePayload decode(ByteBuf b) {
            return new RopePayload(ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b),
                    ByteBufCodecs.DOUBLE.decode(b), ByteBufCodecs.DOUBLE.decode(b), ByteBufCodecs.DOUBLE.decode(b),
                    ByteBufCodecs.INT.decode(b), ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b));
        }

        @Override
        public void encode(ByteBuf b, RopePayload p) {
            ByteBufCodecs.VAR_INT.encode(b, p.ownerId());
            ByteBufCodecs.VAR_INT.encode(b, p.kind());
            ByteBufCodecs.DOUBLE.encode(b, p.ax());
            ByteBufCodecs.DOUBLE.encode(b, p.ay());
            ByteBufCodecs.DOUBLE.encode(b, p.az());
            ByteBufCodecs.INT.encode(b, p.targetId());
            ByteBufCodecs.VAR_INT.encode(b, p.extend());
            ByteBufCodecs.VAR_INT.encode(b, p.life());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
