package com.plusultra.client;

import net.minecraft.client.Minecraft;

/** Abre pantallas por orden del servidor. Solo se carga en el cliente. */
public class ClientHandlers {
    public static void open(int screen) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(screen == 0 ? new QuirkSelectScreen() : new QuirkScreen()));
    }
}
