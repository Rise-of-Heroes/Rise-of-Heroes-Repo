package com.plusultra.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.UseAbilityPayload;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Todo lo que solo existe en el cliente: teclas y HUD. */
@Mod(value = PlusUltra.MODID, dist = Dist.CLIENT)
public class PlusUltraClient {

    private static final String CATEGORY = "key.categories.plusultra";
    // Z, X, C -> slots 0, 1, 2
    private static final KeyMapping[] KEYS = {
            new KeyMapping("key.plusultra.ability1", InputConstants.KEY_Z, CATEGORY),
            new KeyMapping("key.plusultra.ability2", InputConstants.KEY_X, CATEGORY),
            new KeyMapping("key.plusultra.ability3", InputConstants.KEY_C, CATEGORY)
    };

    public PlusUltraClient(IEventBus modBus) {
        modBus.addListener(PlusUltraClient::registerKeys);
        modBus.addListener(PlusUltraClient::registerLayers);
        NeoForge.EVENT_BUS.addListener(PlusUltraClient::onClientTick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping k : KEYS) event.register(k);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (int slot = 0; slot < KEYS.length; slot++) {
            while (KEYS[slot].consumeClick()) {
                PacketDistributor.sendToServer(new UseAbilityPayload(slot));
            }
        }
    }

    // ---------------- HUD ----------------
    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "hud"),
                (gfx, delta) -> renderHud(gfx));
    }

    private static void renderHud(GuiGraphics gfx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        PlayerData d = mc.player.getData(ModAttachments.PLAYER_DATA);
        Quirk q = Quirks.get(d.getQuirk());
        if (q == null) return;

        int x = 8;
        int y = mc.getWindow().getGuiScaledHeight() - 58;
        int barW = 100;

        gfx.drawString(mc.font, q.name() + "  Nv." + d.getLevel(), x, y, 0xFFFFFF, true);

        // Barra de energia
        int energyFill = (int) (barW * (d.getEnergy() / d.getMaxEnergy()));
        gfx.fill(x, y + 12, x + barW, y + 18, 0xFF202020);
        gfx.fill(x, y + 12, x + energyFill, y + 18, 0xFF2EA8FF);

        // Barra de XP
        int xpFill = (int) (barW * ((double) d.getXp() / d.xpToNext()));
        gfx.fill(x, y + 21, x + barW, y + 25, 0xFF202020);
        gfx.fill(x, y + 21, x + xpFill, y + 25, 0xFF7CFC00);

        if (d.getSkillPoints() > 0) {
            gfx.drawString(mc.font, "Puntos de skill: " + d.getSkillPoints(), x, y + 28, 0xFFD700, true);
        }
    }
}
