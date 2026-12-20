package com.wildwood.critter;

import com.wildwood.Wildwood;
import com.wildwood.world.FeatureUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Wildwood.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CritterEvents {
    private CritterEvents() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ModCritters.SQUIRREL.get(), SquirrelEntity.createAttributes().build());
        e.put(ModCritters.MOLE.get(), MoleEntity.createAttributes().build());
    }

    private static <T extends Mob> boolean groundSpawn(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason,
                                                       BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.DIRT) && level.getRawBrightness(pos, 0) > 8
                && !FeatureUtil.excluded(level.getBiome(pos));
    }

    @SubscribeEvent
    public static void spawns(SpawnPlacementRegisterEvent e) {
        e.register(ModCritters.SQUIRREL.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CritterEvents::groundSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(ModCritters.MOLE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CritterEvents::groundSpawn, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
