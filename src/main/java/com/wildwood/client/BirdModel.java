package com.wildwood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildwood.bird.BirdSpecies;
import com.wildwood.bird.WildBirdEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A real bird model (body, head, beak, eyes, crest, tail, two wings, two legs), built per species. */
public class BirdModel extends EntityModel<WildBirdEntity> {
    private static final float RAD = (float) Math.PI / 180.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart wingR;
    private final ModelPart wingL;
    private final ModelPart legR;
    private final ModelPart legL;

    public BirdModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.tail = this.body.getChild("tail");
        this.wingR = this.body.getChild("wing_r");
        this.wingL = this.body.getChild("wing_l");
        this.legR = root.getChild("leg_r");
        this.legL = root.getChild("leg_l");
    }

    public static LayerDefinition create(BirdSpecies s) {
        int[] d = s.dims;
        int[] uv = s.uv;
        float bw = d[0], bh = d[1], bl = d[2], hs = d[3];
        float kw = d[4], kh = d[5], kl = d[6];
        float tw = d[7], tl = d[8], wl = d[9], wc = d[10], leg = d[11], crest = d[12];
        boolean hook = d[13] != 0;

        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(uv[0], uv[1]).addBox(-bw / 2.0F, -bh / 2.0F, -bl / 2.0F, bw, bh, bl),
                PartPose.offset(0.0F, 24.0F - leg - bh / 2.0F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(uv[2], uv[3]).addBox(-hs / 2.0F, -hs + 1.0F, -hs / 2.0F, hs, hs, hs),
                PartPose.offset(0.0F, -bh / 2.0F + 1.5F, -bl / 2.0F + 1.0F));

        CubeListBuilder beak = CubeListBuilder.create().texOffs(uv[4], uv[5])
                .addBox(-kw / 2.0F, -kh / 2.0F, -kl, kw, kh, kl);
        if (hook) {
            beak.texOffs(uv[4], uv[5]).addBox(-kw / 2.0F, kh / 2.0F, -kl, kw, 1.0F, 1.0F);
        }
        head.addOrReplaceChild("beak", beak, PartPose.offset(0.0F, -hs / 2.0F + 1.5F, -hs / 2.0F));

        CubeListBuilder eye = CubeListBuilder.create().texOffs(uv[14], uv[15]).addBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        head.addOrReplaceChild("eye_r", eye, PartPose.offset(hs / 2.0F - 0.6F, -hs + 2.2F, -hs / 2.0F + 0.6F));
        head.addOrReplaceChild("eye_l", eye, PartPose.offset(-hs / 2.0F - 0.4F, -hs + 2.2F, -hs / 2.0F + 0.6F));

        if (crest > 0) {
            head.addOrReplaceChild("crest",
                    CubeListBuilder.create().texOffs(uv[12], uv[13]).addBox(-0.5F, -crest, 0.0F, 1.0F, crest, 3.0F),
                    PartPose.offsetAndRotation(0.0F, -hs + 1.0F, -hs / 2.0F + 1.0F, -0.35F, 0.0F, 0.0F));
        }

        body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(uv[6], uv[7]).addBox(-tw / 2.0F, -0.5F, 0.0F, tw, 1.0F, tl),
                PartPose.offsetAndRotation(0.0F, -bh / 2.0F + 1.5F, bl / 2.0F - 1.0F, -0.2F, 0.0F, 0.0F));

        body.addOrReplaceChild("wing_r",
                CubeListBuilder.create().texOffs(uv[8], uv[9]).addBox(0.0F, -0.5F, -wc / 2.0F, wl, 1.0F, wc),
                PartPose.offset(bw / 2.0F - 0.5F, -bh / 2.0F + 1.5F, 0.0F));
        body.addOrReplaceChild("wing_l",
                CubeListBuilder.create().texOffs(uv[8], uv[9]).mirror().addBox(-wl, -0.5F, -wc / 2.0F, wl, 1.0F, wc),
                PartPose.offset(-bw / 2.0F + 0.5F, -bh / 2.0F + 1.5F, 0.0F));

        CubeListBuilder legBox = CubeListBuilder.create().texOffs(uv[10], uv[11])
                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, leg, 1.0F)
                .texOffs(uv[10], uv[11]).addBox(-1.0F, leg - 0.5F, -2.0F, 2.0F, 0.5F, 2.5F);
        root.addOrReplaceChild("leg_r", legBox, PartPose.offset(bw / 4.0F + 0.5F, 24.0F - leg, 0.0F));
        root.addOrReplaceChild("leg_l", legBox, PartPose.offset(-bw / 4.0F - 0.5F, 24.0F - leg, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(WildBirdEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * RAD;
        this.head.xRot = headPitch * RAD;
        this.tail.xRot = -0.2F + Mth.sin(ageInTicks * 0.2F) * 0.04F;

        if (bird.isFlyingPose()) {
            boolean glide = bird.getDeltaMovement().y < -0.02D && bird.species == BirdSpecies.HAWK;
            float flap = glide ? 0.0F : Mth.sin(ageInTicks * 0.95F);
            this.wingR.zRot = -0.12F + flap * 0.85F;
            this.wingL.zRot = -this.wingR.zRot;
            this.wingR.yRot = 0.0F;
            this.wingL.yRot = 0.0F;
            this.legR.xRot = 0.9F;
            this.legL.xRot = 0.9F;
            this.body.xRot = 0.22F;
        } else {
            // wings folded back along the body
            this.wingR.zRot = 0.2F;
            this.wingL.zRot = -0.2F;
            this.wingR.yRot = -1.4F;
            this.wingL.yRot = 1.4F;
            float swing = Mth.cos(limbSwing * 0.9F) * 1.1F * limbSwingAmount;
            this.legR.xRot = swing;
            this.legL.xRot = -swing;
            this.body.xRot = 0.0F;
            if (bird.isPecking()) {
                this.body.xRot = 0.55F + Mth.sin(ageInTicks * 0.8F) * 0.35F;
                this.head.xRot += 0.5F;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
