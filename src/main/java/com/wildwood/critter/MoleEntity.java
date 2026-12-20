package com.wildwood.critter;

import com.wildwood.ModBlocks;
import com.wildwood.WildwoodConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumSet;

/**
 * A mole. It tunnels just beneath the surface (you can only see the dirt it pushes up), digs under farmland to
 * eat ripe crops, pops up to pick sweet berries, digs itself a burrow with a mole hill entrance and stores food there.
 */
public class MoleEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_HIDDEN =
            SynchedEntityData.defineId(MoleEntity.class, EntityDataSerializers.BOOLEAN);

    private BlockPos burrow;
    private int food;
    private int surfaceTimer;

    public MoleEntity(EntityType<? extends MoleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HIDDEN, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(2, new DigGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D) {
            @Override
            public boolean canUse() {
                return !MoleEntity.this.isHidden() && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 5.0F));
    }

    public boolean isHidden() {
        return this.entityData.get(DATA_HIDDEN);
    }

    private void setHidden(boolean hidden) {
        this.entityData.set(DATA_HIDDEN, hidden);
        this.noPhysics = hidden;            // moves through the soil
        this.setNoGravity(hidden);
    }

    /** Pops out of the ground for a while (hurt, picking berries, resting). */
    private void surface(int ticks) {
        if (this.isHidden()) {
            int gy = this.groundY(Mth.floor(this.getX()), Mth.floor(this.getZ()));
            this.setHidden(false);
            this.setPos(this.getX(), gy, this.getZ());
        }
        this.surfaceTimer = ticks;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !this.level().isClientSide) {
            this.surface(160);
        }
        return r;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && this.surfaceTimer > 0) {
            this.surfaceTimer--;
        }
    }

    private int groundY(int x, int z) {
        return this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static boolean diggable(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.FARMLAND)
                || s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT);
    }

    private boolean canDigAt(int x, int z) {
        int gy = this.groundY(x, z);
        BlockState top = this.level().getBlockState(new BlockPos(x, gy - 1, z));
        return diggable(top) && this.level().getFluidState(new BlockPos(x, gy, z)).isEmpty();
    }

    // ------------------------------------------------------------------ digging brain

    private class DigGoal extends Goal {
        private static final int WANDER = 0, CROP = 1, BERRY = 2, BUILD = 3, DEPOSIT = 4;
        private BlockPos target;
        private int mode;
        private int timer;

        DigGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            MoleEntity m = MoleEntity.this;
            return !m.level().isClientSide && m.surfaceTimer <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void start() {
            this.pickTarget();
        }

        @Override
        public void stop() {
            MoleEntity m = MoleEntity.this;
            if (m.isHidden() && m.surfaceTimer > 0) {
                m.surface(m.surfaceTimer);
            }
        }

        private void pickTarget() {
            MoleEntity m = MoleEntity.this;
            this.timer = 0;
            int bx = m.getBlockX(), bz = m.getBlockZ();
            if (m.food >= 2 && m.burrow != null && m.level().getBlockState(m.burrow).is(ModBlocks.MOLE_HILL.get())) {
                this.target = m.burrow;
                this.mode = DEPOSIT;
                return;
            }
            if (m.food >= 1 && m.burrow == null) {
                this.target = new BlockPos(bx, m.groundY(bx, bz), bz);
                this.mode = BUILD;
                return;
            }
            if (m.getRandom().nextFloat() < 0.7F) {                          // look for food nearby
                BlockPos best = null;
                double bestD = Double.MAX_VALUE;
                for (int i = 0; i < 40; i++) {
                    int x = bx + m.getRandom().nextInt(25) - 12;
                    int z = bz + m.getRandom().nextInt(25) - 12;
                    if (!m.level().hasChunkAt(new BlockPos(x, 0, z))) continue;
                    BlockPos p = new BlockPos(x, m.groundY(x, z), z);
                    BlockState s = m.level().getBlockState(p);
                    int kind = 0;
                    if (s.getBlock() instanceof CropBlock cb && cb.isMaxAge(s) && WildwoodConfig.MOLES_EAT_CROPS.get()) kind = CROP;
                    else if (s.is(Blocks.SWEET_BERRY_BUSH) && s.getValue(SweetBerryBushBlock.AGE) >= 2) kind = BERRY;
                    if (kind != 0) {
                        double d = p.distSqr(m.blockPosition());
                        if (d < bestD) {
                            bestD = d;
                            best = p;
                            this.mode = kind;
                        }
                    }
                }
                if (best != null) {
                    this.target = best;
                    return;
                }
            }
            this.mode = WANDER;
            double a = m.getRandom().nextDouble() * Math.PI * 2.0D;
            double dist = 5 + m.getRandom().nextInt(8);
            int tx = bx + (int) (Math.cos(a) * dist), tz = bz + (int) (Math.sin(a) * dist);
            this.target = new BlockPos(tx, m.groundY(tx, tz), tz);
        }

        @Override
        public void tick() {
            MoleEntity m = MoleEntity.this;
            if (!(m.level() instanceof ServerLevel sl)) return;
            this.timer++;
            int cx = Mth.floor(m.getX()), cz = Mth.floor(m.getZ());
            if (!m.isHidden()) {
                if (m.canDigAt(cx, cz)) {                                    // dive
                    m.setHidden(true);
                    m.getNavigation().stop();
                    m.setPos(m.getX(), m.groundY(cx, cz) - 0.9D, m.getZ());
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sl.getBlockState(new BlockPos(cx, m.groundY(cx, cz) - 1, cz))),
                            m.getX(), m.getY() + 1.0D, m.getZ(), 8, 0.2D, 0.05D, 0.2D, 0.05D);
                    sl.playSound(null, m.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.NEUTRAL, 0.6F, 1.0F);
                } else {
                    m.surfaceTimer = 60;                                     // nothing to dig here, wander on foot
                    return;
                }
            }
            if (this.target == null || this.timer > 600) {
                this.pickTarget();
                return;
            }
            double tx = this.target.getX() + 0.5D, tz = this.target.getZ() + 0.5D;
            double dx = tx - m.getX(), dz = tz - m.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 0.4D) {
                double step = 0.085D;
                double nx = m.getX() + dx / dist * step, nz = m.getZ() + dz / dist * step;
                int ix = Mth.floor(nx), iz = Mth.floor(nz);
                if (!m.canDigAt(ix, iz)) {                                   // rock, water or road ahead: choose another way
                    this.target = null;
                    return;
                }
                int gy = m.groundY(ix, iz);
                m.setPos(nx, gy - 0.9D, nz);
                float yaw = (float) (Mth.atan2(dz, dx) * 57.2957795D) - 90.0F;
                m.setYRot(yaw);
                m.yBodyRot = yaw;
                m.yHeadRot = yaw;
                if (m.tickCount % 3 == 0) {                                  // the effect you can see above ground
                    BlockState top = sl.getBlockState(new BlockPos(ix, gy - 1, iz));
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, top), nx, gy + 0.05D, nz,
                            2, 0.12D, 0.02D, 0.12D, 0.03D);
                }
                if (m.tickCount % 25 == 0) {
                    sl.playSound(null, m.blockPosition(), SoundEvents.ROOTED_DIRT_STEP, SoundSource.NEUTRAL, 0.35F, 0.8F);
                }
                return;
            }
            this.arrive(sl);
        }

        private void arrive(ServerLevel sl) {
            MoleEntity m = MoleEntity.this;
            BlockState s = sl.getBlockState(this.target);
            switch (this.mode) {
                case CROP -> {
                    if (s.getBlock() instanceof CropBlock cb && cb.isMaxAge(s)) {
                        sl.setBlock(this.target, cb.getStateForAge(0), 3);
                        m.food++;
                        m.playSound(SoundEvents.GENERIC_EAT, 0.6F, 0.8F);
                    }
                }
                case BERRY -> {
                    if (s.is(Blocks.SWEET_BERRY_BUSH) && s.getValue(SweetBerryBushBlock.AGE) >= 2) {
                        sl.setBlock(this.target, s.setValue(SweetBerryBushBlock.AGE, 1), 2);
                        m.food += 2;
                        m.playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8F, 1.0F);
                        m.surface(50);                                       // pops up beside the bush for a moment
                    }
                }
                case BUILD -> this.buildBurrow(sl);
                case DEPOSIT -> {
                    if (s.is(ModBlocks.MOLE_HILL.get())) {
                        int stored = s.getValue(MoleHillBlock.FOOD);
                        if (stored < 3) {
                            sl.setBlock(this.target, s.setValue(MoleHillBlock.FOOD, stored + 1), 3);
                        }
                        m.food = Math.max(0, m.food - 2);
                        m.surface(200);                                      // a rest at home
                    } else {
                        m.burrow = null;
                    }
                }
                default -> {
                    if (m.getRandom().nextInt(4) == 0) {
                        m.surface(60 + m.getRandom().nextInt(100));
                    }
                }
            }
            this.target = null;
        }

        /** Mole hill on the surface, a small chamber and a short side tunnel under it. */
        private void buildBurrow(ServerLevel sl) {
            MoleEntity m = MoleEntity.this;
            int x = this.target.getX(), z = this.target.getZ();
            int gy = m.groundY(x, z);
            BlockPos hill = new BlockPos(x, gy, z);
            BlockState here = sl.getBlockState(hill);
            if (!(here.isAir() || here.is(Blocks.GRASS) || here.is(Blocks.FERN)) || !m.canDigAt(x, z)) return;
            BlockPos c1 = hill.below(2), c2 = hill.below(3);
            if (!diggable(sl.getBlockState(c1)) || !diggable(sl.getBlockState(c2))) return;
            sl.setBlock(hill, ModBlocks.MOLE_HILL.get().defaultBlockState(), 3);
            sl.setBlock(c1, Blocks.CAVE_AIR.defaultBlockState(), 2);
            sl.setBlock(c2, Blocks.CAVE_AIR.defaultBlockState(), 2);
            double a = m.getRandom().nextInt(4) * Math.PI / 2.0D;
            for (int i = 1; i <= 3; i++) {
                BlockPos t = c1.offset((int) Math.round(Math.cos(a) * i), 0, (int) Math.round(Math.sin(a) * i));
                if (diggable(sl.getBlockState(t)) && sl.getFluidState(t).isEmpty()) {
                    sl.setBlock(t, Blocks.CAVE_AIR.defaultBlockState(), 2);
                }
            }
            m.burrow = hill;
            m.food = Math.max(0, m.food - 1);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()),
                    x + 0.5D, gy + 0.3D, z + 0.5D, 14, 0.3D, 0.1D, 0.3D, 0.05D);
            m.surface(160);
        }
    }

    // ------------------------------------------------------------------ misc

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Food", this.food);
        if (this.burrow != null) {
            tag.putInt("BurrowX", this.burrow.getX());
            tag.putInt("BurrowY", this.burrow.getY());
            tag.putInt("BurrowZ", this.burrow.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.food = tag.getInt("Food");
        if (tag.contains("BurrowX")) {
            this.burrow = new BlockPos(tag.getInt("BurrowX"), tag.getInt("BurrowY"), tag.getInt("BurrowZ"));
        }
        this.setHidden(false);                      // always wake up on the surface after loading
    }
}
