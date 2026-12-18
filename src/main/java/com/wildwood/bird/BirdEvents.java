package com.wildwood.bird;

import com.wildwood.Wildwood;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Wildwood.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BirdEvents {
    private BirdEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        for (BirdSpecies s : BirdSpecies.values()) {
            e.put(ModBirds.TYPES.get(s).get(), WildBirdEntity.createAttributes(s.hunter ? 14.0D : 6.0D).build());
        }
    }

    @SubscribeEvent
    public static void spawns(SpawnPlacementRegisterEvent e) {
        for (BirdSpecies s : BirdSpecies.values()) {
            e.register(ModBirds.TYPES.get(s).get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildBirdEntity::checkSpawn,
                    SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }
}
