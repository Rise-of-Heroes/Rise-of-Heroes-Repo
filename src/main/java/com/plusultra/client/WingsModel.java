package com.plusultra.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;

/** Alas de plumas rojas: un hueso base y 8 plumas en abanico por lado. */
public class WingsModel extends EntityModel<AbstractClientPlayer> {
    private static final int N = 8;
    private static final int[] LEN = {13, 16, 19, 22, 24, 22, 19, 15};

    private final ModelPart root;
    private final ModelPart[] wings = new ModelPart[2];      // 0 = izquierda (+x), 1 = derecha (-x)
    private final ModelPart[][] feathers = new ModelPart[2][N];

    public WingsModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        String[] names = {"left_wing", "right_wing"};
        for (int s = 0; s < 2; s++) {
            wings[s] = root.getChild(names[s]);
            for (int i = 0; i < N; i++) feathers[s][i] = wings[s].getChild("f" + i);
        }
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition rootDef = mesh.getRoot();
        String[] names = {"left_wing", "right_wing"};
        for (int s = 0; s < 2; s++) {
            float dir = s == 0 ? 1f : -1f;
            PartDefinition wing = rootDef.addOrReplaceChild(names[s],
                    CubeListBuilder.create().texOffs(0, 32).mirror(s == 1)
                            .addBox(s == 0 ? 0f : -9f, -2.5f, 0f, 9f, 5f, 1f),
                    PartPose.offset(dir * 2.0f, 3.0f, 2.6f));
            for (int i = 0; i < N; i++) {
                int len = LEN[i];
                wing.addOrReplaceChild("f" + i,
                        CubeListBuilder.create().texOffs(0, i * 4).mirror(s == 1)
                                .addBox(s == 0 ? 0f : -len, -1.5f, 0.2f, len, 3f, 1f),
                        PartPose.offset(dir * 7.0f, 0f, 0f));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(AbstractClientPlayer e, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        boolean air = !e.onGround() && !e.isInWater();
        float flap = air ? (float) Math.sin(ageInTicks * 0.4f) * 0.22f : 0f;
        for (int s = 0; s < 2; s++) {
            float dir = s == 0 ? 1f : -1f;
            // Subir la punta = roll negativo en la izquierda, positivo en la derecha
            wings[s].zRot = -dir * (air ? 0.12f + flap : 1.05f);
            wings[s].yRot = -dir * (air ? 0.30f : 0.85f);
            float spread = air ? 1.0f : 0.18f;
            for (int i = 0; i < N; i++) {
                float fan = 0.60f - 1.15f * i / (N - 1f);
                feathers[s][i].zRot = -dir * fan * spread;
                feathers[s][i].yRot = -dir * 0.05f * i * spread;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, int color) {
        root.render(ps, vc, light, overlay, color);
    }
}
