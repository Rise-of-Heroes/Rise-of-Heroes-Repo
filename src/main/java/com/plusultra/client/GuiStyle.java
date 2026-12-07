package com.plusultra.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Estilo de interfaz inspirado en los juegos de lucha de anime: paralelogramos inclinados, barras con degradado,
 * rayas diagonales y textos en negrita cursiva. Todo con rectangulos (sin texturas), asi que se adapta a cualquier tamano.
 */
public final class GuiStyle {
    private GuiStyle() {}

    public static final int CYAN = 0xFF38D4FF;
    public static final int GOLD = 0xFFFFC107;
    public static final int NAVY_TOP = 0xE02A3A5A;
    public static final int NAVY_BOT = 0xE00E1424;

    private static int lerp(int c0, int c1, float t) {
        int a = (int) (((c0 >>> 24) & 255) + (((c1 >>> 24) & 255) - ((c0 >>> 24) & 255)) * t);
        int r = (int) (((c0 >> 16) & 255) + (((c1 >> 16) & 255) - ((c0 >> 16) & 255)) * t);
        int g = (int) (((c0 >> 8) & 255) + (((c1 >> 8) & 255) - ((c0 >> 8) & 255)) * t);
        int b = (int) ((c0 & 255) + ((c1 & 255) - (c0 & 255)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int off(int skew, int h, int row) {
        return h <= 1 ? 0 : Math.round(skew * (h - 1 - row) / (float) (h - 1));
    }

    /** Paralelogramo relleno con degradado vertical. skew = desplazamiento horizontal total (px). */
    public static void para(GuiGraphics g, int x, int y, int w, int h, int skew, int top, int bottom) {
        for (int r = 0; r < h; r++) {
            int o = off(skew, h, r);
            g.fill(x + o, y + r, x + o + w, y + r + 1, lerp(top, bottom, h <= 1 ? 0 : r / (float) (h - 1)));
        }
    }

    public static void para(GuiGraphics g, int x, int y, int w, int h, int skew, int color) {
        para(g, x, y, w, h, skew, color, color);
    }

    /** Borde de un paralelogramo. */
    public static void paraOutline(GuiGraphics g, int x, int y, int w, int h, int skew, int color) {
        for (int r = 0; r < h; r++) {
            int o = off(skew, h, r);
            if (r == 0 || r == h - 1) {
                g.fill(x + o, y + r, x + o + w, y + r + 1, color);
            } else {
                g.fill(x + o, y + r, x + o + 1, y + r + 1, color);
                g.fill(x + o + w - 1, y + r, x + o + w, y + r + 1, color);
            }
        }
    }

    /** Barra inclinada con relleno parcial (frac 0..1) y degradado. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, int skew, double frac,
                           int top, int bottom, int bg) {
        para(g, x, y, w, h, skew, bg);
        int fw = (int) Math.round(w * Math.max(0, Math.min(1, frac)));
        if (fw > 0) {
            for (int r = 0; r < h; r++) {
                int o = off(skew, h, r);
                g.fill(x + o, y + r, x + o + fw, y + r + 1, lerp(top, bottom, h <= 1 ? 0 : r / (float) (h - 1)));
            }
        }
    }

    /** Texto en negrita cursiva (como los nombres de los juegos de lucha). */
    public static void label(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, Component.literal(text).withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC)
                .getVisualOrderText(), x, y, color, true);
    }

    public static int labelWidth(Font font, String text) {
        return font.width(Component.literal(text).withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC));
    }

    /** Texto cursiva normal. */
    public static void italic(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, Component.literal(text).withStyle(ChatFormatting.ITALIC).getVisualOrderText(), x, y, color, true);
    }

    /** Trazo diagonal (pincelada) dorado con borde oscuro, para titulos. */
    public static void brush(GuiGraphics g, int x, int y, int w, int h, int color) {
        para(g, x - 2, y + 1, w + 4, h, h / 2, 0xA0000000);
        para(g, x, y, w, h, h / 2, color);
    }
}
