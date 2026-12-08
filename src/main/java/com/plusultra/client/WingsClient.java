package com.plusultra.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.plusultra.data.ModAttachments;
import com.plusultra.data.PlayerData;
import com.plusultra.network.ActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;

/**
 * Cliente: quien tiene las alas desplegadas, la fisica de planeo (tipo elitros) del jugador local
 * y la inclinacion del cuerpo al volar.
 */
public final class WingsClient {
    private WingsClient() {}

    private static final Set<Integer> ON = new HashSet<>();
    private static int flapCooldown;

    public static void set(int playerId, boolean on) {
        if (on) ON.add(playerId);
        else ON.remove(playerId);
    }

    public static boolean has(int playerId) { return ON.contains(playerId); }

    private static boolean flying(Player p) {
        return has(p.getId()) && !p.onGround() && !p.isInWater() && !p.isInLava() && !p.isPassenger()
                && !p.getAbilities().flying;
    }

    /** Fisica de vuelo del jugador local (cada tick). Se calcula como los elitros, con aleteo extra. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!p.level().isClientSide) return;
        Minecraft mc = Minecraft.getInstance();
        if (p != mc.player || !flying(p)) return;

        PlayerData d = p.getData(ModAttachments.PLAYER_DATA);
        boolean flap = mc.options.keyJump.isDown() && mc.screen == null && d.getEnergy() > Wings_FLAP_MIN;

        double g = p.getAttributeValue(Attributes.GRAVITY);
        Vec3 seen = p.getDeltaMovement();
        // Recupera la velocidad antes del rozamiento de este tick (0.91 horizontal, 0.98 vertical)
        Vec3 v = new Vec3(seen.x / 0.91, seen.y / 0.98 + g, seen.z / 0.91);

        Vec3 look = p.getLookAngle();
        double pitch = Math.toRadians(p.getXRot());
        double hl = Math.sqrt(look.x * look.x + look.z * look.z);
        double hs = Math.sqrt(v.x * v.x + v.z * v.z);
        double cos = Math.cos(pitch);
        cos = cos * cos;

        // Igual que los elitros, pero con la gravedad mas suave (las alas sostienen mas)
        v = v.add(0, 0.05 * (-1.0 + cos * 0.8), 0);
        if (v.y < 0 && hl > 0) {
            double lift = v.y * -0.1 * cos;
            v = v.add(look.x * lift / hl, lift, look.z * lift / hl);
        }
        if (pitch < 0 && hl > 0) {
            double climb = hs * -Math.sin(pitch) * 0.04;
            v = v.add(-look.x * climb / hl, climb * 3.2, -look.z * climb / hl);
        }
        if (hl > 0) {
            v = v.add((look.x / hl * hs - v.x) * 0.1, 0, (look.z / hl * hs - v.z) * 0.1);
        }
        if (flap && hs < 2.4) {
            v = v.add(look.x * 0.09, 0.035 + Math.max(0, look.y) * 0.05, look.z * 0.09);
        }
        v = new Vec3(v.x * 0.99, Math.max(-0.9, v.y * 0.98), v.z * 0.99);

        // Compensa el rozamiento que Minecraft aplica al final del tick
        p.setDeltaMovement(v.x, v.y, v.z);
        p.fallDistance = 0;

        if (flapCooldown > 0) flapCooldown--;
        if (flap && flapCooldown == 0) {
            flapCooldown = 10;
            PacketDistributor.sendToServer(new ActionPayload(ActionPayload.FLAP, 0, 0, ""));
        }
    }

    private static final double Wings_FLAP_MIN = 4.0;

    /** Inclina el cuerpo como en el planeo de los elitros, segun la velocidad. */
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        if (!flying(p)) return;
        double speed = p.getDeltaMovement().horizontalDistance();
        float tilt = (float) Mth.clamp((speed - 0.15) / 0.6, 0, 1);
        if (tilt <= 0) return;
        float pt = event.getPartialTick();
        float bodyYaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        float pitch = Mth.lerp(pt, p.xRotO, p.getXRot());
        PoseStack ps = event.getPoseStack();
        float a = 180.0F - bodyYaw;
        ps.translate(0, 0.9, 0);
        ps.mulPose(Axis.YP.rotationDegrees(a));
        ps.mulPose(Axis.XP.rotationDegrees(tilt * (-90.0F - pitch)));
        ps.mulPose(Axis.YP.rotationDegrees(-a));
        ps.translate(0, -0.9, 0);
    }
}
