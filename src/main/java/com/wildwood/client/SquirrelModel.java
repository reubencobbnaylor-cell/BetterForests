package com.wildwood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wildwood.critter.SquirrelEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Squirrel: body, head with snout and ears, a big three-part bushy tail, four legs and a nut for its mouth. */
public class SquirrelModel extends EntityModel<SquirrelEntity> {
    private static final float RAD = (float) Math.PI / 180.0F;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart nut;
    private final ModelPart tail;
    private final ModelPart legFR;
    private final ModelPart legFL;
    private final ModelPart legBR;
    private final ModelPart legBL;

    public SquirrelModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.head = body.getChild("head");
        this.nut = this.head.getChild("nut");
        this.tail = body.getChild("tail1");
        this.legFR = root.getChild("leg_fr");
        this.legFL = root.getChild("leg_fl");
        this.legBR = root.getChild("leg_br");
        this.legBL = root.getChild("leg_bl");
    }

    private static CubeListBuilder cube(int[] p, float x, float y, float z) {
        return CubeListBuilder.create().texOffs(p[0], p[1]).addBox(x, y, z, p[2], p[3], p[4]);
    }

    public static LayerDefinition create() {
        int[][] L = CritterLayout.SQUIRREL;      // body, head, snout, ear, tail1, tail2, tail3, legF, legB, nut
        float bw = L[0][2], bh = L[0][3], bl = L[0][4];
        float hw = L[1][2], hh = L[1][3], hd = L[1][4];
        float legH = 3.0F;
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", cube(L[0], -bw / 2, -bh / 2, -bl / 2),
                PartPose.offset(0.0F, 24.0F - legH - bh / 2, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", cube(L[1], -hw / 2, -hh / 2, -hd),
                PartPose.offset(0.0F, -1.0F, -bl / 2 + 0.5F));
        head.addOrReplaceChild("snout", cube(L[2], -L[2][2] / 2.0F, -L[2][3] / 2.0F, -L[2][4]),
                PartPose.offset(0.0F, 0.6F, -hd));
        head.addOrReplaceChild("ear_r", cube(L[3], -0.5F, -L[3][3], -0.5F), PartPose.offset(1.2F, -hh / 2, -1.2F));
        head.addOrReplaceChild("ear_l", cube(L[3], -0.5F, -L[3][3], -0.5F), PartPose.offset(-1.2F, -hh / 2, -1.2F));
        head.addOrReplaceChild("nut", cube(L[9], -L[9][2] / 2.0F, -L[9][3] / 2.0F, -L[9][4]),
                PartPose.offset(0.0F, 1.2F, -hd - 1.2F));

        PartDefinition tail1 = body.addOrReplaceChild("tail1", cube(L[4], -L[4][2] / 2.0F, -L[4][3] / 2.0F, 0.0F),
                PartPose.offset(0.0F, -bh / 2 + 1.0F, bl / 2 - 0.5F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", cube(L[5], -L[5][2] / 2.0F, -L[5][3], -L[5][4] / 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, L[4][4] - 0.5F, 0.35F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", cube(L[6], -L[6][2] / 2.0F, -L[6][3], -L[6][4] / 2.0F),
                PartPose.offsetAndRotation(0.0F, -L[5][3] + 0.5F, 0.0F, 0.45F, 0.0F, 0.0F));

        root.addOrReplaceChild("leg_fr", cube(L[7], -0.5F, 0.0F, -0.5F), PartPose.offset(1.3F, 24.0F - legH, -bl / 2 + 1.2F));
        root.addOrReplaceChild("leg_fl", cube(L[7], -0.5F, 0.0F, -0.5F), PartPose.offset(-1.3F, 24.0F - legH, -bl / 2 + 1.2F));
        root.addOrReplaceChild("leg_br", cube(L[8], -1.0F, 0.0F, -1.0F), PartPose.offset(1.6F, 24.0F - legH, bl / 2 - 1.6F));
        root.addOrReplaceChild("leg_bl", cube(L[8], -1.0F, 0.0F, -1.0F), PartPose.offset(-1.6F, 24.0F - legH, bl / 2 - 1.6F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(SquirrelEntity e, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * RAD;
        this.head.xRot = headPitch * RAD;
        this.nut.visible = e.isCarrying();
        float s = limbSwing * 1.5F;
        float a = limbSwingAmount * 1.3F;
        this.legFR.xRot = Mth.cos(s) * a;
        this.legBL.xRot = Mth.cos(s) * a;
        this.legFL.xRot = -Mth.cos(s) * a;
        this.legBR.xRot = -Mth.cos(s) * a;
        this.tail.yRot = Mth.sin(ageInTicks * 0.1F) * 0.12F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
