package com.wildwood.critter;

import com.wildwood.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * A squirrel. It lives in a tree hollow, climbs trunks, collects acorns from the forest floor and carries them
 * home. Like bees, squirrels go inside the hollow to rest (at night, in the rain) and come out again by day.
 */
public class SquirrelEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_CARRYING =
            SynchedEntityData.defineId(SquirrelEntity.class, EntityDataSerializers.BOOLEAN);

    private BlockPos home;
    private int carry;
    private boolean climbing;

    public SquirrelEntity(EntityType<? extends SquirrelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CARRYING, false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5D));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 5.0F, 1.0D, 1.35D));
        this.goalSelector.addGoal(3, new GoHomeGoal());
        this.goalSelector.addGoal(4, new GatherAcornsGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public boolean isCarrying() {
        return this.entityData.get(DATA_CARRYING);
    }

    public void setHome(BlockPos pos) {
        this.home = pos;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            this.climbing = this.horizontalCollision;
        }
    }

    @Override
    public boolean onClimbable() {
        return this.climbing;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) return;
        if (this.home != null && !(this.level().getBlockState(this.home).getBlock() instanceof TreeHollowBlock)) {
            this.home = null;
        }
        if (this.home == null && this.tickCount % 120 == 7 && this.random.nextInt(3) == 0) {
            this.findHome();
        }
    }

    private void findHome() {
        BlockPos c = this.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-16, -4, -16), c.offset(16, 10, 16))) {
            if (this.level().getBlockState(p).getBlock() instanceof TreeHollowBlock) {
                BlockEntity be = this.level().getBlockEntity(p);
                if (be instanceof TreeHollowBlockEntity h && h.hasRoom()) {
                    double d = p.distSqr(c);
                    if (d < bestD) {
                        bestD = d;
                        best = p.immutable();
                    }
                }
            }
        }
        this.home = best;
    }

    private boolean wantsHome() {
        Level l = this.level();
        return this.carry >= 2 || !l.isDay() || l.isRaining() || this.tickCount % 3600 > 3300;
    }

    // ---- behaviour ----------------------------------------------------------------------

    private class GoHomeGoal extends Goal {
        GoHomeGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            SquirrelEntity s = SquirrelEntity.this;
            return !s.level().isClientSide && s.home != null && s.wantsHome();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void tick() {
            SquirrelEntity s = SquirrelEntity.this;
            BlockState hs = s.level().getBlockState(s.home);
            if (!(hs.getBlock() instanceof TreeHollowBlock)) {
                s.home = null;
                return;
            }
            BlockPos front = s.home.relative(hs.getValue(TreeHollowBlock.FACING));
            if (s.distanceToSqr(s.home.getX() + 0.5D, s.home.getY() + 0.5D, s.home.getZ() + 0.5D) < 3.0D) {
                BlockEntity be = s.level().getBlockEntity(s.home);
                if (be instanceof TreeHollowBlockEntity h && h.enter(s.carry)) {
                    s.discard();                        // tucked away inside the tree
                } else {
                    s.home = null;                      // full - look for another hollow
                }
                return;
            }
            if (s.getNavigation().isDone() || s.tickCount % 20 == 0) {
                s.getNavigation().moveTo(front.getX() + 0.5D, front.getY(), front.getZ() + 0.5D, 1.2D);
            }
        }
    }

    private class GatherAcornsGoal extends Goal {
        private BlockPos target;
        private int timer;

        GatherAcornsGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            SquirrelEntity s = SquirrelEntity.this;
            if (s.level().isClientSide || s.carry >= 3 || !s.level().isDay() || s.getRandom().nextInt(30) != 0) return false;
            BlockPos c = s.blockPosition();
            double best = Double.MAX_VALUE;
            this.target = null;
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -3, -10), c.offset(10, 3, 10))) {
                if (s.level().getBlockState(p).is(ModBlocks.ACORNS.get())) {
                    double d = p.distSqr(c);
                    if (d < best) {
                        best = d;
                        this.target = p.immutable();
                    }
                }
            }
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            SquirrelEntity s = SquirrelEntity.this;
            return this.target != null && this.timer < 300 && s.level().getBlockState(this.target).is(ModBlocks.ACORNS.get());
        }

        @Override
        public void start() {
            this.timer = 0;
        }

        @Override
        public void tick() {
            SquirrelEntity s = SquirrelEntity.this;
            this.timer++;
            if (s.distanceToSqr(Vec3.atCenterOf(this.target)) < 2.0D) {
                s.level().removeBlock(this.target, false);
                s.carry++;
                s.entityData.set(DATA_CARRYING, true);
                s.playSound(SoundEvents.ITEM_PICKUP, 0.5F, 1.7F);
                this.target = null;
            } else if (s.getNavigation().isDone()) {
                s.getNavigation().moveTo(this.target.getX() + 0.5D, this.target.getY(), this.target.getZ() + 0.5D, 1.1D);
            }
        }

        @Override
        public void stop() {
            this.target = null;
        }
    }

    // ---- misc ---------------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.5F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Carry", this.carry);
        if (this.home != null) {
            tag.putInt("HomeX", this.home.getX());
            tag.putInt("HomeY", this.home.getY());
            tag.putInt("HomeZ", this.home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.carry = tag.getInt("Carry");
        this.entityData.set(DATA_CARRYING, this.carry > 0);
        if (tag.contains("HomeX")) {
            this.home = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }
}
