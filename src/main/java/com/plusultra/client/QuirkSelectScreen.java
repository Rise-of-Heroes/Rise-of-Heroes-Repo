package com.plusultra.client;

import com.plusultra.PlusUltra;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.ActionPayload;
import com.plusultra.quirk.Ability;
import com.plusultra.quirk.Quirk;
import com.plusultra.quirk.Quirks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Pantalla grafica para elegir quirk: tarjetas con ilustracion + panel de detalle + boton Elegir.
 * Las ilustraciones son PNG en assets/rise_of_heroes/textures/gui/quirk/<id>.png (puedes reemplazarlas).
 */
public class QuirkSelectScreen extends Screen {
    private static final int COLS = 4;
    private static final int DETAIL_W = 176;

    private int selected = 0;
    private int gx, gy, cw, ch, gap = 4;
    private int dx, dy, dh;
    private Button confirm;

    public QuirkSelectScreen() {
        super(Component.literal("Elige tu Quirk"));
    }

    private static ResourceLocation tex(String id) {
        return ResourceLocation.fromNamespaceAndPath(PlusUltra.MODID, "textures/gui/quirk/" + id + ".png");
    }

    private PlayerData data() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? new PlayerData() : mc.player.getData(ModAttachments.PLAYER_DATA);
    }

    private int rows() { return (Quirks.ALL.size() + COLS - 1) / COLS; }

    @Override
    protected void init() {
        // Tamano de tarjeta segun la altura disponible
        int availH = height - 70;
        ch = Math.max(48, Math.min(88, availH / rows() - gap));
        cw = (int) (ch * 0.82);
        int gridW = COLS * (cw + gap) - gap;
        int totalW = gridW + 8 + DETAIL_W;
        gx = (width - totalW) / 2;
        gy = Math.max(26, (height - (rows() * (ch + gap) - gap)) / 2 + 4);
        dx = gx + gridW + 8;
        dy = gy;
        dh = rows() * (ch + gap) - gap;

        confirm = Button.builder(Component.literal("Elegir este quirk"), b -> confirm())
                .bounds(dx + 8, dy + dh - 24, DETAIL_W - 16, 18).build();
        confirm.active = Quirks.get(data().getQuirk()) == null;
        addRenderableWidget(confirm);
    }

    private void confirm() {
        Quirk q = Quirks.ALL.get(selected);
        PacketDistributor.sendToServer(new ActionPayload(ActionPayload.CHOOSE, 0, 0, q.id()));
        onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) { }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < Quirks.ALL.size(); i++) {
                int x = gx + (i % COLS) * (cw + gap);
                int y = gy + (i / COLS) * (ch + gap);
                if (mx >= x && mx < x + cw && my >= y && my < y + ch) {
                    selected = i;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int panelL = gx - 10, panelT = gy - 22;
        int panelW = dx + DETAIL_W + 10 - panelL;
        int panelH = dh + 22 + 10;
        g.fill(panelL, panelT, panelL + panelW, panelT + panelH, 0xA0101018);
        GuiStyle.para(g, panelL, panelT, panelW - 16, 4, 8, 0xFFFFC107);
        GuiStyle.para(g, panelL + panelW - 12, panelT, 12, 4, 8, GuiStyle.CYAN);
        frame(g, panelL, panelT, panelW, panelH, 0xFF3A3F55);
        GuiStyle.brush(g, panelL + 8, panelT + 8, GuiStyle.labelWidth(font, "ELIGE TU QUIRK") + 14, 11, 0xFFFFC107);
        GuiStyle.label(g, font, "ELIGE TU QUIRK", panelL + 15, panelT + 10, 0xFF101018);
        String hint = "Click en una tarjeta para ver sus tecnicas";
        g.drawString(font, hint, panelL + panelW - 10 - font.width(hint), panelT + 8, 0xFF8A8FA5, false);

        boolean hasQuirk = Quirks.get(data().getQuirk()) != null;

        for (int i = 0; i < Quirks.ALL.size(); i++) {
            Quirk q = Quirks.ALL.get(i);
            int x = gx + (i % COLS) * (cw + gap);
            int y = gy + (i / COLS) * (ch + gap);
            boolean hover = mouseX >= x && mouseX < x + cw && mouseY >= y && mouseY < y + ch;
            boolean sel = i == selected;

            g.fill(x, y, x + cw, y + ch, sel ? 0xC02A2A12 : 0x80141420);
            int img = cw - 6;
            g.blit(tex(q.id()), x + 3, y + 3, img, img, 0, 0, 256, 256, 256, 256);
            String nm = font.plainSubstrByWidth(q.shortName().toUpperCase(), cw - 12);
            GuiStyle.para(g, x + 2, y + ch - 14, cw - 8, 11, 4, sel ? 0xE0FFC107 : 0xB0101828);
            GuiStyle.label(g, font, nm, x + 6, y + ch - 12, sel ? 0xFF101018 : 0xFFFFFFFF);
            frame(g, x, y, cw, ch, sel ? 0xFFFFC107 : (hover ? 0xFFFFFFFF : 0xFF4A4A5A));
            if (sel) frame(g, x + 1, y + 1, cw - 2, ch - 2, 0xFFFFC107);
        }

        drawDetail(g, Quirks.ALL.get(selected), hasQuirk);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawDetail(GuiGraphics g, Quirk q, boolean hasQuirk) {
        g.fill(dx, dy, dx + DETAIL_W, dy + dh, 0x90080810);
        frame(g, dx, dy, DETAIL_W, dh, 0xFF3A3F55);

        int img = Math.min(72, dh / 3);
        g.blit(tex(q.id()), dx + 8, dy + 8, img, img, 0, 0, 256, 256, 256, 256);
        frame(g, dx + 8, dy + 8, img, img, 0xFF4A4A5A);

        int tx = dx + 8 + img + 6;
        int tw = DETAIL_W - img - 22;
        int ty = dy + 8;
        for (var line : font.split(Component.literal(q.name().toUpperCase()).withStyle(net.minecraft.ChatFormatting.BOLD, net.minecraft.ChatFormatting.ITALIC), tw)) {
            g.drawString(font, line, tx, ty, 0xFFFFD54F, true);
            ty += 10;
        }
        int toggles = 0, awake = 0;
        java.util.Set<com.plusultra.quirk.Strain> strains = new java.util.LinkedHashSet<>();
        for (Ability a : q.abilities()) {
            if (a.isToggle()) toggles++;
            if (a.awakenedOnly()) awake++;
            if (a.effectiveStrain() != com.plusultra.quirk.Strain.NONE) strains.add(a.effectiveStrain());
        }
        int cx = tx;
        cx = chip(g, cx, ty + 2, q.abilities().size() + " tecnicas", 0xFF4A6A8A);
        if (toggles > 0 && cx + 40 < tx + tw) cx = chip(g, cx, ty + 2, toggles + " modos", 0xFF3C7A4A);
        cx = tx;
        int cy = ty + 14;
        for (com.plusultra.quirk.Strain st : strains) {
            cx = chip(g, cx, cy, st.shortLabel, 0xFF000000 | st.color);
            if (cx > tx + tw - 30) { cx = tx; cy += 12; }
        }
        if (awake > 0) chip(g, tx, cy + 12, awake + " de despertar", 0xFFB8860B);

        int y = dy + 8 + img + 6;
        for (var line : font.split(FormattedText.of(q.description()), DETAIL_W - 16)) {
            if (y > dy + dh - 80) break;
            g.drawString(font, line, dx + 8, y, 0xFFCCCCCC, false);
            y += 9;
        }

        y += 3;
        g.drawString(font, "Tecnicas:", dx + 8, y, 0xFFAAAAAA, true);
        y += 10;
        List<Ability> list = q.abilities();
        int maxLines = Math.max(0, (dy + dh - 30 - y) / 9);
        for (int i = 0; i < list.size() && i < maxLines; i++) {
            Ability a = list.get(i);
            String line = "Nv." + a.minLevel() + " " + a.name() + (a.isToggle() ? " (modo)" : "");
            g.drawString(font, font.plainSubstrByWidth(line, DETAIL_W - 16), dx + 8, y,
                    a.awakenedOnly() ? 0xFFFFC107 : 0xFFFFFFFF, false);
            y += 9;
        }
        if (hasQuirk) {
            String t = "Ya tienes un quirk";
            g.drawString(font, t, dx + (DETAIL_W - font.width(t)) / 2, dy + dh - 36, 0xFFFF6666, true);
        }
    }

    private int chip(GuiGraphics g, int x, int y, String text, int color) {
        int w = font.width(text) + 6;
        g.fill(x, y, x + w, y + 10, 0xC0000000 | (color & 0xFFFFFF));
        g.drawString(font, text, x + 3, y + 1, 0xFFFFFFFF, false);
        return x + w + 3;
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
