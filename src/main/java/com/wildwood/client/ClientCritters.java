package com.wildwood.client;

import com.wildwood.Wildwood;
import com.wildwood.critter.ModCritters;
import com.wildwood.critter.MoleEntity;
import com.wildwood.critter.SquirrelEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Wildwood.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientCritters {
    private static final ModelLayerLocation SQUIRREL = new ModelLayerLocation(new ResourceLocation(Wildwood.MODID, "squirrel"), "main");
    private static final ModelLayerLocation MOLE = new ModelLayerLocation(new ResourceLocation(Wildwood.MODID, "mole"), "main");

    private ClientCritters() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(SQUIRREL, SquirrelModel::create);
        e.registerLayerDefinition(MOLE, MoleModel::create);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModCritters.SQUIRREL.get(), ctx -> new MobRenderer<SquirrelEntity, SquirrelModel>(
                ctx, new SquirrelModel(ctx.bakeLayer(SQUIRREL)), 0.25F) {
            private final ResourceLocation texture = new ResourceLocation(Wildwood.MODID, "textures/entity/squirrel.png");

            @Override
            public ResourceLocation getTextureLocation(SquirrelEntity entity) {
                return this.texture;
            }
        });
        e.registerEntityRenderer(ModCritters.MOLE.get(), ctx -> new MobRenderer<MoleEntity, MoleModel>(
                ctx, new MoleModel(ctx.bakeLayer(MOLE)), 0.2F) {
            private final ResourceLocation texture = new ResourceLocation(Wildwood.MODID, "textures/entity/mole.png");

            @Override
            public ResourceLocation getTextureLocation(MoleEntity entity) {
                return this.texture;
            }
        });
    }
}
