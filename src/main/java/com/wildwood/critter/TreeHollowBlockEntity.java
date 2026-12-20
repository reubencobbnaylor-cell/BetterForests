package com.wildwood.critter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class TreeHollowBlockEntity extends BlockEntity {
    private int residents;
    private int nuts;
    private int cooldown;

    public TreeHollowBlockEntity(BlockPos pos, BlockState state) {
        super(ModCritters.HOLLOW_BE.get(), pos, state);
    }

    public int nuts() {
        return this.nuts;
    }

    public boolean hasRoom() {
        return this.residents < 2;
    }

    /** A squirrel goes home: it stays inside (like a bee in a hive) and drops off the nuts it carried. */
    public boolean enter(int carried) {
        if (!this.hasRoom()) return false;
        this.residents++;
        this.nuts = Math.min(24, this.nuts + carried);
        this.setChanged();
        this.syncState();
        return true;
    }

    public void takeNuts(int n) {
        this.nuts = Math.max(0, this.nuts - n);
        this.setChanged();
        this.syncState();
    }

    private void syncState() {
        if (this.level == null || this.level.isClientSide) return;
        BlockState s = this.getBlockState();
        int v = this.nuts <= 0 ? 0 : (this.nuts <= 3 ? 1 : (this.nuts <= 8 ? 2 : 3));
        if (s.hasProperty(TreeHollowBlock.NUTS) && s.getValue(TreeHollowBlock.NUTS) != v) {
            this.level.setBlock(this.worldPosition, s.setValue(TreeHollowBlock.NUTS, v), 3);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TreeHollowBlockEntity be) {
        if (be.residents <= 0 || !(level instanceof ServerLevel sl)) return;
        if (--be.cooldown > 0) return;
        be.cooldown = 100 + sl.random.nextInt(100);
        if (!sl.isDay() || sl.isRaining() || sl.random.nextFloat() >= 0.5F) return;
        Direction face = state.getValue(TreeHollowBlock.FACING);
        BlockPos out = pos.relative(face);
        if (!sl.getBlockState(out).isAir()) {
            be.cooldown = 400;
            return;
        }
        SquirrelEntity squirrel = ModCritters.SQUIRREL.get().create(sl);
        if (squirrel == null) return;
        squirrel.moveTo(out.getX() + 0.5D, out.getY(), out.getZ() + 0.5D, face.toYRot(), 0.0F);
        squirrel.setHome(pos);
        sl.addFreshEntity(squirrel);
        be.residents--;
        be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Residents", this.residents);
        tag.putInt("Nuts", this.nuts);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.residents = tag.getInt("Residents");
        this.nuts = tag.getInt("Nuts");
    }
}
