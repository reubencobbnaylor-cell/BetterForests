package com.wildwood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildwood.critter.MoleEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Mole: round dark body, long pink snout, tiny eyes, big spade-like front paws. */
public class MoleModel extends EntityModel<MoleEntity> {
    private static final float RAD = (float) Math.PI / 180.0F;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart pawR;
    private final ModelPart pawL;
    private final ModelPart legR;
    private final ModelPart legL;

    public MoleModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.head = body.getChild("head");
        this.pawR = body.getChild("paw_r");
        this.pawL = body.getChild("paw_l");
        this.legR = root.getChild("leg_r");
        this.legL = root.getChild("leg_l");
    }

    private static CubeListBuilder cube(int[] p, float x, float y, float z) {
        return CubeListBuilder.create().texOffs(p[0], p[1]).addBox(x, y, z, p[2], p[3], p[4]);
    }

    public static LayerDefinition create() {
        int[][] L = CritterLayout.MOLE;          // body, head, snout, paw, legB, tail, eye
        float bw = L[0][2], bh = L[0][3], bl = L[0][4];
        float hw = L[1][2], hh = L[1][3], hd = L[1][4];
        float legH = 2.0F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", cube(L[0], -bw / 2, -bh / 2, -bl / 2),
                PartPose.offset(0.0F, 24.0F - legH - bh / 2, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", cube(L[1], -hw / 2, -hh / 2, -hd),
                PartPose.offset(0.0F, 0.0F, -bl / 2 + 0.5F));
        head.addOrReplaceChild("snout", cube(L[2], -L[2][2] / 2.0F, -L[2][3] / 2.0F, -L[2][4]),
                PartPose.offset(0.0F, 0.3F, -hd));
        head.addOrReplaceChild("eye_r", cube(L[6], 0.0F, 0.0F, 0.0F), PartPose.offset(hw / 2 - 0.6F, -0.9F, -hd + 0.8F));
        head.addOrReplaceChild("eye_l", cube(L[6], 0.0F, 0.0F, 0.0F), PartPose.offset(-hw / 2 - 0.4F, -0.9F, -hd + 0.8F));
        body.addOrReplaceChild("paw_r", cube(L[3], -1.5F, -0.5F, -1.5F),
                PartPose.offsetAndRotation(bw / 2 + 0.8F, bh / 2 - 0.5F, -bl / 2 + 1.5F, 0.0F, 0.0F, 0.5F));
        body.addOrReplaceChild("paw_l", cube(L[3], -1.5F, -0.5F, -1.5F),
                PartPose.offsetAndRotation(-bw / 2 - 0.8F, bh / 2 - 0.5F, -bl / 2 + 1.5F, 0.0F, 0.0F, -0.5F));
        body.addOrReplaceChild("tail", cube(L[5], -0.5F, -0.5F, 0.0F), PartPose.offset(0.0F, -0.5F, bl / 2));
        root.addOrReplaceChild("leg_r", cube(L[4], -0.5F, 0.0F, -0.5F), PartPose.offset(1.6F, 24.0F - legH, bl / 2 - 1.5F));
        root.addOrReplaceChild("leg_l", cube(L[4], -0.5F, 0.0F, -0.5F), PartPose.offset(-1.6F, 24.0F - legH, bl / 2 - 1.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(MoleEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * RAD;
        this.head.xRot = headPitch * RAD;
        float dig = e.isHidden() ? 0.7F : 0.25F;
        this.pawR.xRot = Mth.sin(ageInTicks * 0.5F) * 0.6F * dig + Mth.cos(limbSwing * 0.9F) * limbSwingAmount;
        this.pawL.xRot = Mth.sin(ageInTicks * 0.5F + 1.6F) * 0.6F * dig - Mth.cos(limbSwing * 0.9F) * limbSwingAmount;
        this.legR.xRot = -Mth.cos(limbSwing * 0.9F) * limbSwingAmount;
        this.legL.xRot = Mth.cos(limbSwing * 0.9F) * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
