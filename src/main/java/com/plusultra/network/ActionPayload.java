package com.plusultra.network;

import com.plusultra.PlusUltra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Cliente -> servidor: acciones del menu.
 *  EQUIP:     a = slot (0-5), b = indice de la habilidad a equipar
 *  BUY_SKILL: arg = id de la skill
 *  AWAKEN:    sin datos
 *  CHOOSE:    arg = id del quirk elegido en la pantalla de seleccion
 */
public record ActionPayload(int action, int a, int b, String arg) implements CustomPacketPayload {
    public static final int EQUIP = 0;
    public static final int BUY_SKILL = 1;
    public static final int AWAKEN = 2;
    public static final int CHOOSE = 3;
    /** Aleteo de las alas (gasta energia). */
    public static final int FLAP = 4;

    public static final Type<ActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "action"));

    public static final StreamCodec<ByteBuf, ActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::action,
            ByteBufCodecs.VAR_INT, ActionPayload::a,
            ByteBufCodecs.VAR_INT, ActionPayload::b,
            ByteBufCodecs.STRING_UTF8, ActionPayload::arg,
            ActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
