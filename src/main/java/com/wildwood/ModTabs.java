package com.wildwood;

import com.wildwood.bird.ModBirds;
import com.wildwood.critter.ModCritters;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Wildwood.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.wildwood"))
            .icon(() -> new ItemStack(ModBlocks.LITTER_AUTUMN.get()))
            .displayItems((params, output) -> {
                ModBlocks.ALL.values().forEach(b -> output.accept(b.get()));
                ModBlocks.BRANCHES.values().forEach(b -> output.accept(b.get()));
                output.accept(ModBlocks.NEST.get());
                ModBlocks.HOLLOWS.values().forEach(b -> output.accept(b.get()));
                output.accept(ModBlocks.MOLE_HILL.get());
                output.accept(ModBlocks.ACORN.get());
                ModBirds.EGGS.getEntries().forEach(i -> output.accept(i.get()));
                ModCritters.EGGS.getEntries().forEach(i -> output.accept(i.get()));
            })
            .build());

    private ModTabs() {}
}
