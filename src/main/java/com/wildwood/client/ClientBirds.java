package com.wildwood.client;

import com.wildwood.Wildwood;
import com.wildwood.bird.BirdSpecies;
import com.wildwood.bird.ModBirds;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Wildwood.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientBirds {
    private ClientBirds() {}

    private static ModelLayerLocation layer(BirdSpecies s) {
        return new ModelLayerLocation(new net.minecraft.resources.ResourceLocation(Wildwood.MODID, s.id), "main");
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (BirdSpecies s : BirdSpecies.values()) {
            e.registerLayerDefinition(layer(s), () -> BirdModel.create(s));
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (BirdSpecies s : BirdSpecies.values()) {
            e.registerEntityRenderer(ModBirds.TYPES.get(s).get(), ctx -> new BirdRenderer(ctx, s, layer(s)));
        }
    }
}
