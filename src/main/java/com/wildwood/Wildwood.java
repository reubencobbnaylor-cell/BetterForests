package com.wildwood;

import com.wildwood.world.ModFeatures;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Wildwood.MODID)
public class Wildwood {
    public static final String MODID = "wildwood";

    public Wildwood() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModBlocks.ITEMS.register(bus);
        ModTabs.TABS.register(bus);
        ModFeatures.FEATURES.register(bus);
        ModFeatures.MODIFIERS.register(bus);
    }
}
