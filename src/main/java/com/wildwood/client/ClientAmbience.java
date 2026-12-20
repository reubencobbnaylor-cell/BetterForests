package com.wildwood.client;

import com.wildwood.Wildwood;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Fireflies drifting between the trees on forest, swamp and jungle nights. */
@Mod.EventBusSubscriber(modid = Wildwood.MODID, value = Dist.CLIENT)
public final class ClientAmbience {
    private ClientAmbience() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused() || level.isDay() || level.getGameTime() % 8 != 0) return;
        Holder<Biome> biome = level.getBiome(player.blockPosition());
        boolean wooded = biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(Biomes.SWAMP)
                || biome.is(Biomes.MANGROVE_SWAMP) || biome.is(Biomes.MEADOW);
        if (!wooded) return;
        for (int i = 0; i < 2; i++) {
            double x = player.getX() + (level.random.nextDouble() - 0.5D) * 30.0D;
            double z = player.getZ() + (level.random.nextDouble() - 0.5D) * 30.0D;
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (!level.getFluidState(new BlockPos((int) Math.floor(x), ground, (int) Math.floor(z))).isEmpty()) continue;
            double y = ground + 0.6D + level.random.nextDouble() * 2.4D;
            level.addParticle(ParticleTypes.GLOW, x, y, z,
                    (level.random.nextDouble() - 0.5D) * 0.02D, 0.004D, (level.random.nextDouble() - 0.5D) * 0.02D);
        }
    }
}
