package com.wildwood;

import com.wildwood.bird.ModBirds;
import com.wildwood.critter.ModCritters;
import com.wildwood.world.ModFeatures;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Wildwood.MODID)
public class Wildwood {
    public static final String MODID = "wildwood";

    public Wildwood() {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, WildwoodConfig.SPEC);
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModBlocks.ITEMS.register(bus);
        ModTabs.TABS.register(bus);
        ModBirds.ENTITY_TYPES.register(bus);
        ModBirds.EGGS.register(bus);
        ModBirds.BLOCK_ENTITIES.register(bus);
        ModCritters.ENTITY_TYPES.register(bus);
        ModCritters.EGGS.register(bus);
        ModCritters.BLOCK_ENTITIES.register(bus);
        ModFeatures.FEATURES.register(bus);
        ModFeatures.MODIFIERS.register(bus);
        ModFeatures.BIOME_SOURCES.register(bus);
    }
}
