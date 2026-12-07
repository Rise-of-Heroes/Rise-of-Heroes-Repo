package com.plusultra;

import com.plusultra.data.ModAttachments;
import com.plusultra.network.ModNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(PlusUltra.MODID)
public class PlusUltra {
    public static final String MODID = "rise_of_heroes";

    public PlusUltra(IEventBus modBus) {
        ModAttachments.ATTACHMENTS.register(modBus);
        modBus.addListener(ModNetwork::register);
    }
}
