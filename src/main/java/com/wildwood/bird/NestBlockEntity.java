package com.wildwood.bird;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class NestBlockEntity extends BlockEntity {
    private String species = "";
    private int eggs;
    private int timer;
    private boolean parentNear;

    public NestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBirds.NEST_BE.get(), pos, state);
    }

    public int eggs() {
        return this.eggs;
    }

    /** Called by a bird that has finished building: puts {@code n} eggs of that species in the nest. */
    public void lay(String speciesId, int n, int hatchTicks) {
        this.species = speciesId;
        this.eggs = n;
        this.timer = hatchTicks;
        this.setChanged();
        if (this.level != null) {
            this.level.setBlock(this.worldPosition, this.getBlockState().setValue(NestBlock.EGGS, n), 3);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, NestBlockEntity be) {
        if (be.eggs <= 0 || !(level instanceof ServerLevel sl)) return;
        if (sl.getGameTime() % 20 == 0) {
            be.parentNear = !sl.getEntitiesOfClass(WildBirdEntity.class, new AABB(pos).inflate(8.0D),
                    e -> !e.isBaby() && e.species.id.equals(be.species)).isEmpty();
        }
        be.timer -= be.parentNear ? 3 : 1;      // eggs warm up faster with a parent sitting close by
        if (be.timer <= 0) {
            be.hatch(sl, pos, state);
        }
    }

    private void hatch(ServerLevel sl, BlockPos pos, BlockState state) {
        BirdSpecies bs = BirdSpecies.byId(this.species);
        int n = this.eggs;
        this.eggs = 0;
        this.timer = 0;
        this.setChanged();
        sl.setBlock(pos, state.setValue(NestBlock.EGGS, 0), 3);
        if (bs == null) return;
        for (int i = 0; i < n; i++) {
            WildBirdEntity bird = ModBirds.TYPES.get(bs).get().create(sl);
            if (bird == null) continue;
            bird.moveTo(pos.getX() + 0.5D + (sl.random.nextDouble() - 0.5D) * 0.5D, pos.getY() + 0.3D,
                    pos.getZ() + 0.5D + (sl.random.nextDouble() - 0.5D) * 0.5D, sl.random.nextFloat() * 360.0F, 0.0F);
            bird.setBaby(true);
            bird.setAge(-9000);
            sl.addFreshEntity(bird);
        }
        sl.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 1.3F);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                8, 0.3D, 0.2D, 0.3D, 0.0D);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Species", this.species);
        tag.putInt("Eggs", this.eggs);
        tag.putInt("Timer", this.timer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.species = tag.getString("Species");
        this.eggs = tag.getInt("Eggs");
        this.timer = tag.getInt("Timer");
    }
}
