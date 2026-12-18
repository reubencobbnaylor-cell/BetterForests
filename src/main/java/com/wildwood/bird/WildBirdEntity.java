package com.wildwood.bird;

import com.wildwood.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * One class for every Wildwood bird; the {@link BirdSpecies} decides the model, size and behaviour.
 * Adults fly (parrot-style flying navigation), birdlings walk until they grow up.
 * Birds build nests, lay eggs, brood and hatch birdlings; seagulls and others peck at the ground for worms;
 * hawks swoop down on rabbits and chickens, carry them off and eat them.
 */
public class WildBirdEntity extends Animal {
    private static final EntityDataAccessor<Boolean> DATA_PECKING =
            SynchedEntityData.defineId(WildBirdEntity.class, EntityDataSerializers.BOOLEAN);

    public final BirdSpecies species;
    private final MoveControl flyMove;
    private final MoveControl groundMove;
    private final PathNavigation flyNav;
    private final PathNavigation groundNav;
    private boolean lastBaby;
    private BlockPos nestPos;
    private int nestCooldown;
    private int carryTicks;

    public WildBirdEntity(EntityType<? extends WildBirdEntity> type, Level level, BirdSpecies species) {
        super(type, level);
        this.species = species;
        this.flyMove = new FlyingMoveControl(this, 10, false);
        this.groundMove = new MoveControl(this);
        FlyingPathNavigation fn = new FlyingPathNavigation(this, level);
        fn.setCanOpenDoors(false);
        fn.setCanFloat(true);
        fn.setCanPassDoors(true);
        this.flyNav = fn;
        this.groundNav = new GroundPathNavigation(this, level);
        this.lastBaby = this.isBaby();
        this.applyFlightMode();
        this.nestCooldown = 1200 + this.random.nextInt(6000);
        this.initGoals();
    }

    public static AttributeSupplier.Builder createAttributes(double health) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.FLYING_SPEED, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D);
    }

    public static boolean checkSpawn(EntityType<WildBirdEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                     BlockPos pos, RandomSource random) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return level.getBlockState(pos).isAir() && level.getFluidState(pos).isEmpty()
                && (ground.isFaceSturdy(level, below, Direction.UP) || ground.is(BlockTags.LEAVES))
                && level.getRawBrightness(pos, 0) > 8;
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PECKING, false);
    }

    @Override
    protected void registerGoals() {
        // goals are added in initGoals(), once the species is known
    }

    private void initGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.6D));
        if (this.species.hunter) {
            this.goalSelector.addGoal(2, new HawkHuntGoal());
            this.goalSelector.addGoal(2, new CarryGoal());
        }
        if (this.species.shy) {
            this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 6.0F, 1.0D, 1.4D));
        }
        this.goalSelector.addGoal(4, new BroodGoal());
        this.goalSelector.addGoal(5, new NestGoal());
        if (this.species.peck) {
            this.goalSelector.addGoal(6, new PeckGoal());
        }
        this.goalSelector.addGoal(7, new PerchGoal());
        this.goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 1.0D) {
            @Override
            public boolean canUse() {
                return !WildBirdEntity.this.isBaby() && super.canUse();
            }
        });
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D) {
            @Override
            public boolean canUse() {
                return WildBirdEntity.this.isBaby() && super.canUse();
            }
        });
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /** Birdlings walk, adults fly. */
    private void applyFlightMode() {
        if (this.isBaby()) {
            this.moveControl = this.groundMove;
            this.navigation = this.groundNav;
            this.setNoGravity(false);
        } else {
            this.moveControl = this.flyMove;
            this.navigation = this.flyNav;
        }
        this.refreshDimensions();
    }

    // ------------------------------------------------------------------ small things

    public boolean isPecking() {
        return this.entityData.get(DATA_PECKING);
    }

    private void setPecking(boolean value) {
        this.entityData.set(DATA_PECKING, value);
    }

    /** True while the bird is in the air (used by the model for wing flapping). */
    public boolean isFlyingPose() {
        return !this.isBaby() && !this.onGround() && !this.isInWater() && !this.isPassenger();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions d = this.getType().getDimensions();
        return this.isBaby() ? d.scale(0.55F) : d;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.7F;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.species.hunter ? SoundEvents.FOX_SCREECH : SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        float base = super.getVoicePitch();
        return switch (this.species) {
            case CROW -> base * 0.6F;
            case SEAGULL -> base * 0.85F;
            case HAWK -> base * 0.8F;
            case TOUCAN -> base * 0.75F;
            case ROBIN, CARDINAL -> base * 1.35F;
            default -> base;
        };
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (this.hasPassenger(passenger)) {
            callback.accept(passenger, this.getX(), this.getY() - passenger.getBbHeight() * 0.7D, this.getZ());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.isBaby() != this.lastBaby) {
            this.lastBaby = this.isBaby();
            this.applyFlightMode();
        }
        if (!this.level().isClientSide && this.nestCooldown > 0) {
            this.nestCooldown--;
        }
        Vec3 v = this.getDeltaMovement();
        if (!this.onGround() && v.y < 0.0D && !this.isBaby()) {
            this.setDeltaMovement(v.multiply(1.0D, 0.6D, 1.0D));   // glide instead of dropping like a stone
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.nestPos != null) {
            tag.putInt("NestX", this.nestPos.getX());
            tag.putInt("NestY", this.nestPos.getY());
            tag.putInt("NestZ", this.nestPos.getZ());
        }
        tag.putInt("NestCooldown", this.nestCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("NestX")) {
            this.nestPos = new BlockPos(tag.getInt("NestX"), tag.getInt("NestY"), tag.getInt("NestZ"));
        }
        this.nestCooldown = tag.getInt("NestCooldown");
        this.lastBaby = !this.isBaby();     // forces the movement mode to be re-applied on the next tick
    }

    private void claimNest(BlockPos pos) {
        this.nestPos = pos;
        this.nestCooldown = 24000 + this.random.nextInt(24000);
    }

    private List<WildBirdEntity> adultsOfMySpecies(double range) {
        return this.level().getEntitiesOfClass(WildBirdEntity.class, this.getBoundingBox().inflate(range),
                e -> e != this && e.species == this.species && !e.isBaby() && e.isAlive());
    }

    private boolean airAt(BlockPos p) {
        return this.level().getBlockState(p).isAir();
    }

    // ------------------------------------------------------------------ nests

    private BlockPos findNestSite() {
        Level level = this.level();
        for (int i = 0; i < 24; i++) {
            int x = this.getBlockX() + this.random.nextInt(25) - 12;
            int z = this.getBlockZ() + this.random.nextInt(25) - 12;
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) continue;
            int y = level.getHeight(this.species.site == BirdSpecies.Site.TREE
                    ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            BlockPos below = pos.below();
            BlockState b = level.getBlockState(below);
            if (!airAt(pos) || !airAt(pos.above()) || !level.getFluidState(pos).isEmpty()) continue;
            boolean ok = switch (this.species.site) {
                case TREE -> b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS);
                case SHORE -> (b.is(BlockTags.SAND) || b.is(Blocks.GRAVEL))
                        && (level.getBiome(pos).is(BiomeTags.IS_BEACH) || level.getBiome(pos).is(BiomeTags.IS_RIVER));
                case GROUND -> b.is(BlockTags.DIRT) || b.is(BlockTags.SAND);
                case LEDGE -> (b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(Blocks.SNOW_BLOCK))
                        && y >= level.getSeaLevel() + 20;
            };
            if (ok) return pos;
        }
        return null;
    }

    private class NestGoal extends Goal {
        private BlockPos site;
        private int building;
        private int timer;

        NestGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.level().isClientSide || bird.isBaby() || bird.isVehicle() || bird.nestPos != null
                    || bird.nestCooldown > 0 || bird.getRandom().nextInt(40) != 0) {
                return false;
            }
            if (bird.adultsOfMySpecies(24.0D).isEmpty()) {      // needs a mate nearby
                return false;
            }
            this.site = bird.findNestSite();
            return this.site != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.site != null && WildBirdEntity.this.nestPos == null && !WildBirdEntity.this.isBaby() && this.timer < 700;
        }

        @Override
        public void start() {
            this.timer = 0;
            this.building = 0;
            this.goTo();
        }

        private void goTo() {
            WildBirdEntity.this.getNavigation().moveTo(this.site.getX() + 0.5D, this.site.getY() + 0.3D, this.site.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            this.timer++;
            double dist = bird.distanceToSqr(this.site.getX() + 0.5D, this.site.getY() + 0.3D, this.site.getZ() + 0.5D);
            if (dist < 6.0D) {
                bird.getNavigation().stop();
                this.building++;
                if (this.building % 12 == 0 && bird.level() instanceof ServerLevel sl) {
                    sl.playSound(null, bird.blockPosition(), SoundEvents.GRASS_PLACE, SoundSource.NEUTRAL, 0.7F, 1.4F);
                    sl.sendParticles(ParticleTypes.COMPOSTER, this.site.getX() + 0.5D, this.site.getY() + 0.2D,
                            this.site.getZ() + 0.5D, 3, 0.2D, 0.05D, 0.2D, 0.0D);
                }
                if (this.building >= 90) {
                    this.buildNest();
                    this.site = null;
                }
            } else if (bird.getNavigation().isDone()) {
                this.goTo();
            }
        }

        private void buildNest() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (!(bird.level() instanceof ServerLevel sl) || !sl.getBlockState(this.site).isAir()) return;
            int eggs = Math.max(1, bird.species.clutch - bird.getRandom().nextInt(2));
            sl.setBlock(this.site, ModBlocks.NEST.get().defaultBlockState().setValue(NestBlock.EGGS, eggs), 3);
            BlockEntity be = sl.getBlockEntity(this.site);
            if (be instanceof NestBlockEntity nest) {
                nest.lay(bird.species.id, eggs, bird.species.incubate);
            }
            bird.claimNest(this.site);
            for (WildBirdEntity mate : bird.adultsOfMySpecies(24.0D)) {
                if (mate.nestPos == null) {
                    mate.claimNest(this.site);
                }
            }
            sl.playSound(null, this.site, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 1.3F);
        }

        @Override
        public void stop() {
            this.site = null;
            this.building = 0;
        }
    }

    /** Parents stay close to the nest and sit on it while the eggs warm up. */
    private class BroodGoal extends Goal {
        BroodGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        private NestBlockEntity nest() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.nestPos == null) return null;
            BlockEntity be = bird.level().getBlockEntity(bird.nestPos);
            return be instanceof NestBlockEntity n ? n : null;
        }

        @Override
        public boolean canUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.level().isClientSide || bird.isBaby() || bird.isVehicle() || bird.nestPos == null) return false;
            NestBlockEntity n = this.nest();
            if (n == null || n.eggs() <= 0) {
                bird.nestPos = null;
                return false;
            }
            return bird.tickCount % 1000 < 700;         // regular foraging breaks
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            Vec3 top = Vec3.atBottomCenterOf(bird.nestPos).add(0.0D, 0.25D, 0.0D);
            if (bird.distanceToSqr(top) > 2.0D) {
                if (bird.getNavigation().isDone() || bird.tickCount % 20 == 0) {
                    bird.getNavigation().moveTo(top.x, top.y, top.z, 1.0D);
                }
            } else {
                bird.getNavigation().stop();
                bird.getLookControl().setLookAt(top.x + 1.0D, top.y, top.z);
            }
        }
    }

    // ------------------------------------------------------------------ pecking for worms

    private class PeckGoal extends Goal {
        private BlockPos spot;
        private int timer;
        private boolean pecking;

        PeckGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.level().isClientSide || bird.isBaby() || bird.isVehicle() || bird.getRandom().nextInt(110) != 0) {
                return false;
            }
            for (int i = 0; i < 12; i++) {
                int x = bird.getBlockX() + bird.getRandom().nextInt(21) - 10;
                int z = bird.getBlockZ() + bird.getRandom().nextInt(21) - 10;
                if (!bird.level().hasChunkAt(new BlockPos(x, 0, z))) continue;
                int y = bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos p = new BlockPos(x, y, z);
                BlockState below = bird.level().getBlockState(p.below());
                if (bird.airAt(p) && (below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(Blocks.GRAVEL))
                        && bird.level().getFluidState(p).isEmpty()) {
                    this.spot = p;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return this.spot != null && this.timer < 420;
        }

        @Override
        public void start() {
            this.timer = 0;
            this.pecking = false;
            this.walk();
        }

        private void walk() {
            WildBirdEntity.this.getNavigation().moveTo(this.spot.getX() + 0.5D, this.spot.getY(), this.spot.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            this.timer++;
            if (!this.pecking) {
                double d = bird.distanceToSqr(this.spot.getX() + 0.5D, bird.getY(), this.spot.getZ() + 0.5D);
                if (d < 1.5D && bird.onGround()) {
                    this.pecking = true;
                    this.timer = 0;
                    bird.getNavigation().stop();
                    bird.setPecking(true);
                } else if (bird.getNavigation().isDone()) {
                    this.walk();
                }
                return;
            }
            bird.getNavigation().stop();
            if (this.timer % 14 == 7 && bird.level() instanceof ServerLevel sl) {
                BlockState ground = sl.getBlockState(bird.blockPosition().below());
                Vec3 look = bird.getLookAngle();
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        bird.getX() + look.x * 0.3D, bird.getY() + 0.05D, bird.getZ() + look.z * 0.3D,
                        4, 0.06D, 0.03D, 0.06D, 0.04D);
                sl.playSound(null, bird.blockPosition(), SoundEvents.GRAVEL_STEP, SoundSource.NEUTRAL, 0.4F, 1.6F);
            }
            if (this.timer > 90 + (bird.getId() % 40)) {
                if (bird.getRandom().nextInt(3) == 0) {         // found a worm
                    bird.playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.5F);
                    bird.heal(1.0F);
                }
                this.spot = null;
            }
        }

        @Override
        public void stop() {
            WildBirdEntity.this.setPecking(false);
            this.spot = null;
            this.pecking = false;
        }
    }

    // ------------------------------------------------------------------ perching

    private class PerchGoal extends Goal {
        private BlockPos spot;
        private int timer;

        PerchGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.level().isClientSide || bird.isBaby() || bird.isVehicle() || bird.nestPos != null) return false;
            boolean night = !bird.level().isDay();
            if (bird.getRandom().nextInt(night ? 120 : 400) != 0) return false;
            for (int i = 0; i < 14; i++) {
                int x = bird.getBlockX() + bird.getRandom().nextInt(21) - 10;
                int z = bird.getBlockZ() + bird.getRandom().nextInt(21) - 10;
                if (!bird.level().hasChunkAt(new BlockPos(x, 0, z))) continue;
                int y = bird.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                BlockPos p = new BlockPos(x, y, z);
                BlockState below = bird.level().getBlockState(p.below());
                if (bird.airAt(p) && (below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS)
                        || below.is(BlockTags.BASE_STONE_OVERWORLD))) {
                    this.spot = p;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            boolean night = !WildBirdEntity.this.level().isDay();
            return this.spot != null && this.timer < (night ? 1200 : 260);
        }

        @Override
        public void start() {
            this.timer = 0;
            this.go();
        }

        private void go() {
            WildBirdEntity.this.getNavigation().moveTo(this.spot.getX() + 0.5D, this.spot.getY() + 0.2D, this.spot.getZ() + 0.5D, 1.0D);
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            this.timer++;
            if (bird.distanceToSqr(this.spot.getX() + 0.5D, this.spot.getY() + 0.2D, this.spot.getZ() + 0.5D) > 2.5D) {
                if (bird.getNavigation().isDone() && this.timer < 200) this.go();
            } else {
                bird.getNavigation().stop();
            }
        }

        @Override
        public void stop() {
            this.spot = null;
        }
    }

    // ------------------------------------------------------------------ hawks

    private boolean isPrey(LivingEntity e) {
        return (e instanceof Rabbit || e instanceof Chicken) && e.isAlive() && !e.isPassenger();
    }

    private class HawkHuntGoal extends Goal {
        private LivingEntity prey;
        private int timer;

        HawkHuntGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            if (bird.level().isClientSide || bird.isBaby() || bird.isVehicle() || bird.getRandom().nextInt(30) != 0) {
                return false;
            }
            List<LivingEntity> list = bird.level().getEntitiesOfClass(LivingEntity.class,
                    bird.getBoundingBox().inflate(28.0D, 14.0D, 28.0D), bird::isPrey);
            this.prey = list.stream().min(Comparator.comparingDouble((LivingEntity e) -> bird.distanceToSqr(e))).orElse(null);
            return this.prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            WildBirdEntity bird = WildBirdEntity.this;
            return this.prey != null && this.prey.isAlive() && !this.prey.isPassenger() && !bird.isVehicle() && this.timer < 500;
        }

        @Override
        public void start() {
            this.timer = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            this.timer++;
            bird.getLookControl().setLookAt(this.prey, 30.0F, 30.0F);
            bird.getNavigation().moveTo(this.prey, 1.5D);
            if (bird.distanceToSqr(this.prey) < 3.5D) {
                if (this.prey.getBbHeight() <= 0.75F && this.prey.getBbWidth() <= 0.75F) {
                    this.prey.startRiding(bird, true);          // grabbed in the talons
                    bird.carryTicks = 0;
                    bird.playSound(SoundEvents.FOX_SCREECH, 0.8F, 1.2F);
                } else {
                    this.prey.hurt(bird.damageSources().mobAttack(bird), 3.0F);
                }
                this.prey = null;
            }
        }

        @Override
        public void stop() {
            this.prey = null;
        }
    }

    /** After grabbing prey the hawk flies off with it and eats it a few seconds later. */
    private class CarryGoal extends Goal {
        private Vec3 dest;

        CarryGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return WildBirdEntity.this.isVehicle();
        }

        @Override
        public boolean canContinueToUse() {
            return WildBirdEntity.this.isVehicle();
        }

        @Override
        public void start() {
            WildBirdEntity.this.carryTicks = 0;
            this.dest = null;
        }

        private void pickDest() {
            WildBirdEntity bird = WildBirdEntity.this;
            this.dest = new Vec3(bird.getX() + bird.getRandom().nextInt(21) - 10,
                    bird.getY() + 4 + bird.getRandom().nextInt(6),
                    bird.getZ() + bird.getRandom().nextInt(21) - 10);
        }

        @Override
        public void tick() {
            WildBirdEntity bird = WildBirdEntity.this;
            Entity passenger = bird.getFirstPassenger();
            if (!(passenger instanceof LivingEntity prey)) {
                bird.carryTicks = 0;
                return;
            }
            bird.carryTicks++;
            if (this.dest == null || bird.getNavigation().isDone()) {
                this.pickDest();
                bird.getNavigation().moveTo(this.dest.x, this.dest.y, this.dest.z, 1.3D);
            }
            if (bird.carryTicks % 40 == 0) {
                prey.hurt(bird.damageSources().mobAttack(bird), 1.0F);
            }
            if (bird.carryTicks >= 180) {
                prey.stopRiding();
                prey.hurt(bird.damageSources().mobAttack(bird), 100.0F);
                bird.heal(4.0F);
                bird.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
                bird.carryTicks = 0;
            }
        }
    }
}
