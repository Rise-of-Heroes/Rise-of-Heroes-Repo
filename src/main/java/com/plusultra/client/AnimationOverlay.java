package com.plusultra.client;

import com.mojang.math.Axis;
import com.plusultra.network.AnimationPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Animaciones en pantalla: banner con rayos (nivel, heroe, villano, despertar) y aviso deslizante (logros).
 * Todo es dibujo 2D con rectangulos y texto escalado; no usa texturas.
 */
public class AnimationOverlay {
    private record Anim(int type, String title, String sub, long start, long dur) {}

    private static final Deque<Anim> BANNERS = new ArrayDeque<>();
    private static final Deque<Anim> TOASTS = new ArrayDeque<>();
    private static Anim banner;
    private static Anim toast;

    public static void add(int type, String title, String sub) {
        if (type == AnimationPayload.ACHIEVEMENT) TOASTS.add(new Anim(type, title, sub, 0, 3800));
        else BANNERS.add(new Anim(type, title, sub, 0, 3400));
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long now = Util.getMillis();

        if (banner != null && now - banner.start() > banner.dur()) banner = null;
        if (banner == null && !BANNERS.isEmpty()) {
            Anim a = BANNERS.poll();
            banner = new Anim(a.type(), a.title(), a.sub(), now, a.dur());
        }
        if (toast != null && now - toast.start() > toast.dur()) toast = null;
        if (toast == null && !TOASTS.isEmpty()) {
            Anim a = TOASTS.poll();
            toast = new Anim(a.type(), a.title(), a.sub(), now, a.dur());
        }
        if (banner != null) drawBanner(g, mc.font, banner, now);
        if (toast != null) drawToast(g, mc.font, toast, now);
    }

    private static int argb(int a, int rgb) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    private static float easeOut(float x) {
        x = Math.max(0, Math.min(1, x));
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }

    private static void drawBanner(GuiGraphics g, Font font, Anim a, long now) {
        int W = g.guiWidth(), H = g.guiHeight();
        float t = (now - a.start()) / (float) a.dur();
        float env = t < 0.1f ? t / 0.1f : (t > 0.82f ? (1 - t) / 0.18f : 1f);
        env = Math.max(0, Math.min(1, env));

        int main, dark, light;
        boolean villain = a.type() == AnimationPayload.VILLAIN;
        switch (a.type()) {
            case AnimationPayload.HERO -> { main = 0x4FC3F7; dark = 0x07203A; light = 0xE1F5FE; }
            case AnimationPayload.VILLAIN -> { main = 0xE53935; dark = 0x240008; light = 0xFFCDD2; }
            case AnimationPayload.AWAKEN -> { main = 0xFFE082; dark = 0x2A1A00; light = 0xFFFFFF; }
            default -> { main = 0xFFC107; dark = 0x2A2000; light = 0xFFF8E1; }
        }
        int cx = W / 2, cy = (int) (H * 0.30f);

        // Destello inicial
        if (t < 0.15f) {
            int fl = (int) ((1 - t / 0.15f) * 90);
            g.fill(0, 0, W, H, argb(fl, villain ? 0xB71C1C : 0xFFFFFF));
        }
        // Viñeta oscura para villano
        if (villain) {
            int v = (int) (70 * env);
            g.fill(0, 0, W, 26, argb(v, 0x000000));
            g.fill(0, H - 26, W, H, argb(v, 0x000000));
            g.fill(0, 0, 18, H, argb(v / 2, 0x7F0000));
            g.fill(W - 18, 0, W, H, argb(v / 2, 0x7F0000));
        }

        // Rayos giratorios
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees((now / 35f) % 360f * (villain ? -1 : 1)));
        int rayLen = (int) (W * 0.55f * easeOut(t / 0.2f));
        for (int i = 0; i < 16; i++) {
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotationDegrees(360f / 16 * i));
            g.fill(14, -2, 14 + rayLen, 2, argb((int) (55 * env), main));
            g.pose().popPose();
        }
        g.pose().popPose();

        // Banda central que entra deslizando
        int half = 29;
        int slide = (int) ((1 - easeOut(t / 0.12f)) * W);
        GuiStyle.para(g, -slide - 40, cy - half, W + 80, half * 2, 30, argb((int) (215 * env), dark));
        GuiStyle.para(g, -slide - 40, cy - half, W + 80, 3, 30, argb((int) (255 * env), main));
        GuiStyle.para(g, -slide - 40, cy + half - 3, W + 80, 3, 30, argb((int) (255 * env), main));

        // Titulo grande con "golpe" al aparecer
        float punch = 1f + 0.4f * Math.max(0, 1 - t / 0.1f);
        float scale = 3f * punch;
        int jx = villain ? (int) (Math.sin(now / 22.0) * 2.2) : 0;
        int jy = villain ? (int) (Math.cos(now / 17.0) * 1.5) : 0;
        if (env > 0.05f) {
            g.pose().pushPose();
            g.pose().translate(cx + jx - slide, cy - 8 + jy, 0);
            g.pose().scale(scale, scale, 1f);
            g.drawString(font, Component.literal(a.title()).withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC).getVisualOrderText(),
                    -font.width(Component.literal(a.title()).withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC)) / 2, -4, argb((int) (255 * env), main), true);
            g.pose().popPose();
            String sub = a.sub();
            g.drawString(font, sub, cx - font.width(sub) / 2 - slide, cy + 15, argb((int) (255 * env), light), true);
        }

        // Chispas que suben (heroe / nivel / despertar)
        if (!villain) {
            for (int i = 0; i < 30; i++) {
                float seed = ((i * 7919) % 1000) / 1000f;
                float speed = 40 + (i * 13) % 50;
                float px = seed * W;
                float py = H * 0.62f - ((now - a.start()) / 1000f * speed) % (H * 0.5f) + (i * 31) % 40;
                float tw = (float) (0.5 + 0.5 * Math.sin(now / 120.0 + i));
                g.fill((int) px, (int) py, (int) px + 2, (int) py + 2, argb((int) (180 * env * tw), i % 3 == 0 ? light : main));
            }
        } else {
            // Glitch: barras horizontales que aparecen a ratos
            if ((now / 90) % 6 == 0) {
                int gy = cy - half + (int) ((now / 7) % (half * 2));
                g.fill(0, gy, W, gy + 2, argb((int) (120 * env), 0xFF1744));
            }
        }
    }

    private static void drawToast(GuiGraphics g, Font font, Anim a, long now) {
        int W = g.guiWidth();
        int w = 200, h = 34;
        float t = (now - a.start()) / (float) a.dur();
        float in = easeOut(t / 0.1f);
        float out = t > 0.88f ? easeOut((t - 0.88f) / 0.12f) : 0f;
        int y = (int) (-h + (h + 8) * (in - out));
        int x = (W - w) / 2;

        GuiStyle.para(g, x, y, w - 8, h, 8, 0xF02A3A5A, 0xF0101018);
        GuiStyle.para(g, x, y, 5, h, 8, 0xFFFFC107);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF3A3F55);
        // Estrella simple
        g.fill(x + 12, y + 14, x + 24, y + 18, 0xFFFFC107);
        g.fill(x + 16, y + 10, x + 20, y + 22, 0xFFFFC107);
        g.drawString(font, "LOGRO DESBLOQUEADO", x + 32, y + 5, 0xFFFFC107, false);
        g.drawString(font, font.plainSubstrByWidth(a.title(), w - 40), x + 32, y + 15, 0xFFFFFFFF, true);
        g.drawString(font, font.plainSubstrByWidth(a.sub(), w - 40), x + 32, y + 25, 0xFF9AA0B5, false);
    }
}
