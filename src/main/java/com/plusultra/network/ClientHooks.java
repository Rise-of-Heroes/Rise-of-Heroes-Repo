package com.plusultra.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/** Puente servidor/cliente: solo toca clases de cliente cuando se ejecuta en el cliente. */
public class ClientHooks {
    public static void openScreen(int screen) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        com.plusultra.client.ClientHandlers.open(screen);
    }

    public static void animation(AnimationPayload p) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        com.plusultra.client.AnimationOverlay.add(p.kind(), p.title(), p.sub());
    }

    public static void rope(RopePayload p) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        com.plusultra.client.RopeRenderer.add(p);
    }

    public static void wings(WingsPayload p) {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        com.plusultra.client.WingsClient.set(p.playerId(), p.on());
    }
}
