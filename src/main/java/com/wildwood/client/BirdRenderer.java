package com.wildwood.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wildwood.Wildwood;
import com.wildwood.bird.BirdSpecies;
import com.wildwood.bird.WildBirdEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BirdRenderer extends MobRenderer<WildBirdEntity, BirdModel> {
    private final ResourceLocation texture;

    public BirdRenderer(EntityRendererProvider.Context ctx, BirdSpecies species, ModelLayerLocation layer) {
        super(ctx, new BirdModel(ctx.bakeLayer(layer)), 0.2F + species.hitW * 0.3F);
        this.texture = new ResourceLocation(Wildwood.MODID, "textures/entity/" + species.id + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(WildBirdEntity entity) {
        return this.texture;
    }

    @Override
    protected void scale(WildBirdEntity entity, PoseStack poseStack, float partialTick) {
        if (entity.isBaby()) {
            poseStack.scale(0.55F, 0.55F, 0.55F);
        }
    }
}
