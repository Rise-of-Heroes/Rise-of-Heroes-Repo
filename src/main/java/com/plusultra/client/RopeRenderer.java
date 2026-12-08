package com.plusultra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.plusultra.network.RopePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Dibuja el latigo negro y la lengua de Tsuyu con la misma geometria de la cuerda (lead) de Minecraft,
 * pero con otros colores y mas fina: segmentos alternados, cruce de dos cintas y un poco de comba.
 */
public class RopeRenderer {
    private static final class Rope {
        final RopePayload p;
        final long start;
        Rope(RopePayload p, long start) { this.p = p; this.start = start; }
    }

    private static final List<Rope> ROPES = new ArrayList<>();
    private static final int SEGMENTS = 18;

    public static void add(RopePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ROPES.removeIf(r -> r.p.ownerId() == p.ownerId());
        if (p.life() <= 0) return;
        ROPES.add(new Rope(p, mc.level.getGameTime()));
    }

    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ROPES.isEmpty()) return;

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + pt;

        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();

        MultiBufferSource.BufferSource bs = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bs.getBuffer(RenderType.leash());

        Iterator<Rope> it = ROPES.iterator();
        while (it.hasNext()) {
            Rope r = it.next();
            double age = now - r.start;
            if (age > r.p.life()) { it.remove(); continue; }
            Entity owner = mc.level.getEntity(r.p.ownerId());
            if (owner == null) continue;

            Vec3 a = origin(owner, r.p.kind(), pt);
            Vec3 b;
            Entity target = r.p.targetId() >= 0 ? mc.level.getEntity(r.p.targetId()) : null;
            if (target != null) b = target.getPosition(pt).add(0, target.getBbHeight() * 0.5, 0);
            else b = new Vec3(r.p.ax(), r.p.ay(), r.p.az());

            double prog = Math.min(1.0, age / Math.max(1, r.p.extend()));
            prog = 1 - (1 - prog) * (1 - prog); // frena al llegar
            Vec3 tip = a.add(b.subtract(a).scale(prog));
            draw(m, vc, cam, a, tip, r.p.kind(), r.p.life() > 30 && prog >= 1.0, age);
            if (target != null && prog >= 1.0 && r.p.life() > 30 && r.p.kind() != RopePayload.TONGUE) {
                wrap(m, vc, cam, target, r.p.kind(), pt, age);
            }
        }

        bs.endBatch(RenderType.leash());
        ps.popPose();
    }

    /** Hebras enroscadas alrededor del cuerpo del objetivo: parece que esta amarrado. */
    private static void wrap(Matrix4f m, VertexConsumer vc, Vec3 cam, Entity t, int kind, float pt, double time) {
        Vec3 base = t.getPosition(pt);
        double h = t.getBbHeight();
        double rad = t.getBbWidth() * 0.5 + 0.1;
        boolean scarf = kind == RopePayload.SCARF;
        Strips st = new Strips(m, vc);
        int n = 36;
        for (int band = 0; band < 3; band++) {
            Vec3[] pts = new Vec3[n + 1];
            double phase = band * 2.094;
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n;
                double ang = phase + u * Math.PI * 5 + Math.sin(time * 0.1) * 0.15;
                double r = rad * (1.0 + 0.06 * Math.sin(u * 20 + band));
                pts[i] = base.add(Math.cos(ang) * r, h * (0.08 + 0.84 * u), Math.sin(ang) * r);
            }
            double w = scarf ? 0.05 : 0.032;
            if (scarf) {
                ribbon(st, cam, pts, null, -w, w, 0.85f, 0.86f, 0.80f);
            } else {
                ribbon(st, cam, pts, null, w * 0.9, w * 1.9, 0.15f, 0.9f, 1.0f);
                ribbon(st, cam, pts, null, -w * 1.9, -w * 0.9, 0.15f, 0.9f, 1.0f);
                ribbon(st, cam, pts, null, -w * 0.9, w * 0.9, 0.03f, 0.04f, 0.07f);
            }
        }
    }

    /** Punto de salida: la mano derecha (latigo y bufanda) o la boca (lengua). */
    private static Vec3 origin(Entity owner, int kind, float pt) {
        Vec3 look = owner.getViewVector(pt);
        Vec3 f = new Vec3(look.x, 0, look.z);
        f = f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
        Vec3 right = new Vec3(-f.z, 0, f.x);
        Vec3 eye = owner.getEyePosition(pt);
        if (kind == RopePayload.TONGUE) return eye.add(f.scale(0.3)).add(0, -0.25, 0);
        return eye.add(right.scale(0.34)).add(f.scale(0.4)).add(0, -0.6, 0);
    }

    /** Constructor de cintas (triangle strip) que une las tiras con vertices degenerados. */
    private static final class Strips {
        final Matrix4f m;
        final VertexConsumer vc;
        float[] last;
        boolean fresh = true;
        static final int LIGHT = 0xF000F0;

        Strips(Matrix4f m, VertexConsumer vc) { this.m = m; this.vc = vc; }

        void begin() { fresh = true; }

        void vertex(double x, double y, double z, float r, float g, float b) {
            if (fresh && last != null) {
                put(last[0], last[1], last[2], last[3], last[4], last[5]);
                put((float) x, (float) y, (float) z, r, g, b);
            }
            fresh = false;
            put((float) x, (float) y, (float) z, r, g, b);
            last = new float[]{(float) x, (float) y, (float) z, r, g, b};
        }

        private void put(float x, float y, float z, float r, float g, float b) {
            vc.addVertex(m, x, y, z).setColor(r, g, b, 1f).setLight(LIGHT);
        }
    }

    /**
     * Una cinta que siempre mira a la camara. pts = puntos del centro; off0/off1 = bordes laterales (en bloques).
     */
    private static void ribbon(Strips st, Vec3 cam, Vec3[] pts, double[] widthScale, double off0, double off1,
                               float r, float g, float b) {
        st.begin();
        for (int i = 0; i < pts.length; i++) {
            Vec3 p = pts[i];
            Vec3 tan = (i < pts.length - 1 ? pts[i + 1].subtract(p) : p.subtract(pts[i - 1]));
            Vec3 toCam = cam.subtract(p);
            Vec3 side = tan.cross(toCam);
            double sl = side.length();
            side = sl < 1.0E-6 ? new Vec3(0, 1, 0) : side.scale(1.0 / sl);
            double k = widthScale == null ? 1.0 : widthScale[i];
            st.vertex(p.x + side.x * off1 * k, p.y + side.y * off1 * k, p.z + side.z * off1 * k, r, g, b);
            st.vertex(p.x + side.x * off0 * k, p.y + side.y * off0 * k, p.z + side.z * off0 * k, r, g, b);
        }
    }

    private static void draw(Matrix4f m, VertexConsumer vc, Vec3 cam, Vec3 a, Vec3 b, int kind, boolean taut, double time) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.05) return;
        Vec3 axis = d.scale(1.0 / len);
        Vec3 up = Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = axis.cross(up).normalize();
        Vec3 v = axis.cross(u).normalize();
        Strips st = new Strips(m, vc);

        if (kind == RopePayload.TONGUE || kind == RopePayload.SCARF) {
            boolean scarf = kind == RopePayload.SCARF;
            // Lengua: una cinta ancha rosa con borde mas oscuro, un poco mas gruesa hacia la punta
            double sag = taut ? 0.0 : Math.min(0.5, len * 0.04);
            Vec3[] pts = new Vec3[SEGMENTS + 1];
            double[] ws = new double[SEGMENTS + 1];
            for (int i = 0; i <= SEGMENTS; i++) {
                double t = (double) i / SEGMENTS;
                pts[i] = a.add(d.scale(t)).add(0, -sag * 4 * t * (1 - t), 0);
                ws[i] = scarf ? 1.0 + 0.25 * Math.sin(t * 9 + time * 0.4) : 0.8 + 0.6 * t;
            }
            double w = scarf ? 0.075 : 0.05;
            float cr = scarf ? 0.85f : 0.98f, cg = scarf ? 0.86f : 0.45f, cb = scarf ? 0.80f : 0.62f;
            float er = scarf ? 0.45f : 0.62f, eg = scarf ? 0.46f : 0.14f, eb = scarf ? 0.42f : 0.30f;
            ribbon(st, cam, pts, ws, -w, w, cr, cg, cb);
            ribbon(st, cam, pts, ws, w, w * 1.6, er, eg, eb);
            ribbon(st, cam, pts, ws, -w * 1.6, -w, er, eg, eb);
            return;
        }

        // Latigo negro: varias hebras oscuras que se enroscan, con borde cian brillante (como en el anime)
        int strands = 5;
        double rMax = 0.09 + Math.min(0.12, len * 0.008);
        double w = 0.028;
        for (int k = 0; k < strands; k++) {
            double phase = k * Math.PI * 2 / strands;
            Vec3[] pts = new Vec3[SEGMENTS + 1];
            double[] ws = new double[SEGMENTS + 1];
            for (int i = 0; i <= SEGMENTS; i++) {
                double t = (double) i / SEGMENTS;
                double env = Math.pow(Math.sin(Math.PI * t), 0.8);
                double ang = phase + t * Math.PI * 3 - time * 0.45;
                double rad = rMax * env * (0.6 + 0.4 * Math.sin(phase * 2 + time * 0.2));
                Vec3 off = u.scale(Math.cos(ang) * rad).add(v.scale(Math.sin(ang) * rad));
                pts[i] = a.add(d.scale(t)).add(off);
                ws[i] = 0.55 + 0.45 * env;
            }
            // Borde cian a los lados y nucleo negro en el centro
            ribbon(st, cam, pts, ws, w * 0.9, w * 1.9, 0.15f, 0.9f, 1.0f);
            ribbon(st, cam, pts, ws, -w * 1.9, -w * 0.9, 0.15f, 0.9f, 1.0f);
            ribbon(st, cam, pts, ws, -w * 0.9, w * 0.9, 0.03f, 0.04f, 0.07f);
        }
    }
}
