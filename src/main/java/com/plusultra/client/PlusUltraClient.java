package com.plusultra.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.data.Titles;
import com.plusultra.network.UseAbilityPayload;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import com.plusultra.quirk.Strain;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Todo lo que solo existe en el cliente: teclas, boton del inventario y HUD. */
@Mod(value = PlusUltra.MODID, dist = Dist.CLIENT)
public class PlusUltraClient {

    private static final String CATEGORY = "key.categories.plusultra";
    // Z X C V B N -> slots 0..5
    private static final KeyMapping[] KEYS = {
            new KeyMapping("key.plusultra.ability1", InputConstants.KEY_Z, CATEGORY),
            new KeyMapping("key.plusultra.ability2", InputConstants.KEY_X, CATEGORY),
            new KeyMapping("key.plusultra.ability3", InputConstants.KEY_C, CATEGORY),
            new KeyMapping("key.plusultra.ability4", InputConstants.KEY_V, CATEGORY),
            new KeyMapping("key.plusultra.ability5", InputConstants.KEY_B, CATEGORY),
            new KeyMapping("key.plusultra.ability6", InputConstants.KEY_N, CATEGORY)
    };
    private static final KeyMapping HUD_KEY = new KeyMapping("key.plusultra.hud", InputConstants.KEY_H, CATEGORY);
    private static final KeyMapping MENU_KEY = new KeyMapping("key.plusultra.menu", InputConstants.KEY_K, CATEGORY);

    public PlusUltraClient(IEventBus modBus) {
        modBus.addListener(PlusUltraClient::registerKeys);
        modBus.addListener(PlusUltraClient::registerLayers);
        modBus.addListener(PlusUltraClient::registerWingsModel);
        modBus.addListener(PlusUltraClient::addWingsLayer);
        NeoForge.EVENT_BUS.addListener(WingsClient::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(WingsClient::onRenderPre);
        NeoForge.EVENT_BUS.addListener(PlusUltraClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(PlusUltraClient::onScreenInit);
        NeoForge.EVENT_BUS.addListener(RopeRenderer::onRender);
    }

    /** Nombre de la tecla asignada a un slot (por defecto Z X C V B N). */
    public static String keyLabel(int slot) {
        return KEYS[slot].getTranslatedKeyMessage().getString();
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping k : KEYS) event.register(k);
        event.register(MENU_KEY);
        event.register(HUD_KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (int slot = 0; slot < KEYS.length; slot++) {
            while (KEYS[slot].consumeClick()) {
                PacketDistributor.sendToServer(new UseAbilityPayload(slot));
            }
        }
        while (HUD_KEY.consumeClick()) {
            hudMode = (hudMode + 1) % 3;
            String[] names = {"HUD: compacto", "HUD: minimo", "HUD: oculto"};
            mc.player.displayClientMessage(Component.literal(names[hudMode]), true);
        }
        while (MENU_KEY.consumeClick()) {
            if (mc.screen == null) mc.setScreen(openMenu(mc));
        }
    }

    /** Sin quirk abre la pantalla de eleccion; con quirk, el menu de tecnicas. */
    private static Screen openMenu(Minecraft mc) {
        PlayerData d = mc.player.getData(ModAttachments.PLAYER_DATA);
        return Quirks.get(d.getQuirk()) == null ? new QuirkSelectScreen() : new QuirkScreen();
    }

    /** Boton "Quirk" arriba del inventario. */
    private static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inv) {
            Button button = Button.builder(Component.literal("Quirk (K)"),
                            b -> Minecraft.getInstance().setScreen(openMenu(Minecraft.getInstance())))
                    .bounds(inv.getGuiLeft() + 176 - 64, inv.getGuiTop() - 22, 64, 18)
                    .build();
            event.addListener(button);
        }
    }

    // ---------------- HUD ----------------
    private static void registerWingsModel(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WingsLayer.LAYER, WingsModel::create);
    }

    private static void addWingsLayer(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers event) {
        for (net.minecraft.client.resources.PlayerSkin.Model skin : net.minecraft.client.resources.PlayerSkin.Model.values()) {
            Object r = event.getSkin(skin);
            if (r instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer pr) {
                pr.addLayer(new WingsLayer(pr, event.getEntityModels()));
            }
        }
    }

    private static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "hud"),
                (gfx, delta) -> renderHud(gfx));
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "anim"),
                (gfx, delta) -> AnimationOverlay.render(gfx));
    }

    /** 0 = compacto (nombres), 1 = minimo (solo teclas), 2 = oculto. Se cambia con la tecla H. */
    private static int hudMode = 0;

    /** HUD pequeno en la esquina superior izquierda, con barras inclinadas al estilo de los juegos de lucha de anime. */
    private static void renderHud(GuiGraphics gfx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || hudMode == 2) return;

        PlayerData d = mc.player.getData(ModAttachments.PLAYER_DATA);
        Quirk q = Quirks.get(d.getQuirk());
        Font font = mc.font;
        long time = mc.level.getGameTime();
        int x = 4, y = 4;

        if (q == null) {
            GuiStyle.label(gfx, font, "Sin quirk: pulsa K", x, y, 0xFFFFFFFF);
            return;
        }

        boolean awakened = d.isAwakened();
        double pulse = (Math.sin(time / 6.0) + 1) / 2.0;
        int rank = 0xFF000000 | Titles.levelRankColor(d.getLevel());
        int accent = awakened ? argb(255, 255, (int) (170 + pulse * 85), (int) (pulse * 120)) : rank;

        double maxE = Math.max(1, d.getMaxEnergy());
        double eFrac = Math.max(0, Math.min(1, d.getEnergy() / maxE));
        double xpFrac = d.getLevel() >= d.getMaxLevel() ? 1 : Math.min(1, (double) d.getXp() / d.xpToNext());
        int top = 0xFFB8F23C, bottom = 0xFF2E9E1A;               // verde de "vida"
        if (awakened) { top = 0xFFFFE680; bottom = 0xFFE09A00; }   // dorado al despertar
        if (eFrac < 0.25) { top = 0xFFFF6E6E; bottom = 0xFFB71C1C; }

        int barX, barW;

        if (hudMode == 0) {
            int portraitW = 26, portraitH = 22;
            // Retrato inclinado con la ilustracion del quirk
            GuiStyle.para(gfx, x, y, portraitW, portraitH, 6, 0xE02A4A6A, 0xE0101828);
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "textures/gui/quirk/" + q.id() + ".png");
            gfx.blit(tex, x + 5, y + 2, 18, 18, 0, 0, 256, 256, 256, 256);
            GuiStyle.paraOutline(gfx, x, y, portraitW, portraitH, 6, accent);

            barX = x + portraitW + 8;
            barW = 96;
            // Nombre (cursiva negrita) y nivel
            String nm = font.plainSubstrByWidth(q.shortName().toUpperCase(), barW - 28);
            GuiStyle.label(gfx, font, nm, barX, y, awakened ? accent : 0xFFFFFFFF);
            String lv = "Nv." + d.getLevel();
            GuiStyle.label(gfx, font, lv, barX + barW - GuiStyle.labelWidth(font, lv), y, accent);
            // Barra principal (energia) + fina (XP)
            GuiStyle.bar(gfx, barX - 2, y + 10, barW, 7, 4, eFrac, top, bottom, 0xC0101820);
            GuiStyle.paraOutline(gfx, barX - 2, y + 10, barW, 7, 4, 0xFF000000);
            GuiStyle.bar(gfx, barX - 4, y + 18, barW - 4, 3, 2, xpFrac, 0xFFFFFFFF, 0xFFBBD7FF, 0xA0101820);
            y += 26;
        } else {
            barX = x;
            barW = 6 * 21 - 1;
            GuiStyle.bar(gfx, barX, y, barW, 5, 3, eFrac, top, bottom, 0xC0101820);
            GuiStyle.bar(gfx, barX, y + 6, barW, 2, 1, xpFrac, 0xFFFFFFFF, 0xFFBBD7FF, 0xA0101820);
            y += 11;
        }

        if (hudMode == 0) {
            // Tecnicas: 2 columnas x 3 filas de fichas inclinadas
            int tw = 64, th = 12, gapX = 4, gapY = 2;
            for (int slot = 0; slot < PlayerData.SLOTS; slot++) {
                int idx = d.loadoutAt(slot);
                int col = slot % 2, row = slot / 2;
                drawSlot(gfx, font, d, q.ability(idx), idx, slot, x + col * (tw + gapX), y + row * (th + gapY),
                        tw, th, time, true);
            }
            y += 3 * (th + gapY) + 1;
        } else {
            for (int slot = 0; slot < PlayerData.SLOTS; slot++) {
                int idx = d.loadoutAt(slot);
                drawSlot(gfx, font, d, q.ability(idx), idx, slot, x + slot * 21, y, 19, 12, time, false);
            }
            y += 15;
        }

        // Sobrecarga: barras inclinadas finas (el texto solo aparece cuando hay peligro)
        for (Strain s : Strain.values()) {
            if (s == Strain.NONE) continue;
            double v = d.getStrain(s);
            if (v < 1) continue;
            boolean danger = v >= 75;
            boolean blink = (time / 5) % 2 == 0;
            int c = danger ? (blink ? 0xFFFF3030 : 0xFFB02020) : (0xFF000000 | s.color);
            int w = hudMode == 0 ? 130 : 6 * 21 - 1;
            GuiStyle.bar(gfx, x, y, w, 4, 3, Math.min(1.0, v / 100.0), c, c & 0xFFB0B0B0 | 0xFF000000, 0x90101018);
            if (v >= 50) GuiStyle.label(gfx, font, s.shortLabel + " " + (int) v + "%", x + w + 6, y - 2, c);
            y += 6;
        }
    }

    private static void drawSlot(GuiGraphics gfx, Font font, PlayerData d, Ability a, int abilityIdx, int slot,
                                 int x, int y, int w, int h, long time, boolean showName) {
        int skew = 4;
        if (a == null) {
            GuiStyle.para(gfx, x, y, w, h, skew, 0x60101010);
            return;
        }
        boolean locked = !a.unlockedFor(d);
        boolean on = d.isToggleActive(abilityIdx);
        long remaining = Math.max(0, d.cooldownUntil(abilityIdx) - time);
        boolean noEnergy = d.getEnergy() < d.energyCost(a);

        if (on) GuiStyle.para(gfx, x, y, w, h, skew, 0xE03E8A3A, 0xE0143A18);
        else if (locked) GuiStyle.para(gfx, x, y, w, h, skew, 0xC05A2A2A, 0xC0201010);
        else GuiStyle.para(gfx, x, y, w, h, skew, GuiStyle.NAVY_TOP, GuiStyle.NAVY_BOT);

        if (!locked && remaining > 0) {
            double frac = Math.min(1.0, remaining / (double) Math.max(1, (long) (a.cooldownTicks() * d.cooldownFactor())));
            GuiStyle.para(gfx, x, y, (int) (w * frac), h, skew, 0xB0000000);
        }
        int edge = on ? 0xFF7CFC00 : (locked ? 0xFF8A3A3A : (remaining > 0 ? 0xFF666666 : (noEnergy ? 0xFFCC5555 : GuiStyle.CYAN)));
        GuiStyle.paraOutline(gfx, x, y, w, h, skew, edge);

        String key = keyLabel(slot);
        int keyColor = on ? 0xFF7CFC00 : (locked ? 0xFF997777 : GuiStyle.GOLD);
        int ty = y + (h - 8) / 2;
        if (showName) {
            GuiStyle.label(gfx, font, key, x + 6, ty, keyColor);
            String name = font.plainSubstrByWidth(a.name(), w - 22);
            GuiStyle.italic(gfx, font, name, x + 6 + GuiStyle.labelWidth(font, key) + 3, ty, locked ? 0xFF997777 : 0xFFFFFFFF);
        } else {
            GuiStyle.label(gfx, font, key, x + 5 + (w - 8 - GuiStyle.labelWidth(font, key)) / 2, ty, keyColor);
        }
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int argb(int a, int r, int g, int b) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
    }
}
