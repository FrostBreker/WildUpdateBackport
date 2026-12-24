package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.ai.FollowFoodGoal;
import fr.frostbreker.wildupdate.entity.ai.SmoothSwimmingMoveHelper;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.world.BiomeMangroveSwamp;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

public class EntityFrog extends EntityAnimal {
    private static final DataParameter<Integer> DATA_VARIANT = EntityDataManager.createKey(EntityFrog.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> DATA_ACTION = EntityDataManager.createKey(EntityFrog.class, DataSerializers.BYTE);

    public static final byte STATE_IDLE = 0;
    public static final byte STATE_CROAKING = 1;
    public static final byte STATE_USING_TONGUE = 2;
    public static final byte STATE_LONG_JUMPING = 3;

    private static final ResourceLocation BIG_DRIPLEAF = new ResourceLocation("cavesandcliffs", "big_dripleaf");
    private static final NodeProcessor NODES = new WalkNodeProcessor();

    public final AnimationState jumpAnimationState = new AnimationState();
    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState tongueAnimationState = new AnimationState();
    public final AnimationState walkAnimationState = new AnimationState();
    public final AnimationState swimAnimationState = new AnimationState();
    public final AnimationState swimIdleAnimationState = new AnimationState();

    private boolean pregnant;
    private int croakCooldown = 80;
    private int longJumpCooldown = 100;
    private int jumpTicks;
    private boolean keepsSpeed;

    public EntityFrog(World world) {
        super(world);
        this.setSize(0.5F, 0.5F);
        this.moveHelper = new SmoothSwimmingMoveHelper(this);
        this.setPathPriority(PathNodeType.WATER, 4.0F);
        this.stepHeight = 1.0F;
    }

    public enum Variant {
        TEMPERATE, WARM, COLD;

        private final ResourceLocation texture = WildUpdateMod.id("textures/entity/frog/" + this.getName() + "_frog.png");

        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }

        public ResourceLocation getTexture() {
            return this.texture;
        }

        static Variant byName(String name) {
            for (Variant variant : values()) {
                if (name.substring(name.indexOf(':') + 1).equals(variant.getName())) {
                    return variant;
                }
            }
            return TEMPERATE;
        }

        /** Snowy places, the End and the Deep Dark are cold; deserts, jungles, savannas, badlands and the Nether warm. */
        public static Variant of(World world, BlockPos pos) {
            if (DeepDarkZone.isDeepDark(world, pos)) {
                return COLD;
            }
            Biome biome = world.getBiome(pos);
            if (biome == BiomeMangroveSwamp.MANGROVE_SWAMP) {
                return WARM;
            }
            if (biome.getDefaultTemperature() <= 0.15F || BiomeDictionary.hasType(biome, BiomeDictionary.Type.END)) {
                return COLD;
            }
            return biome.getDefaultTemperature() >= 1.0F || BiomeDictionary.hasType(biome, BiomeDictionary.Type.JUNGLE)
                    || BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER) ? WARM : TEMPERATE;
        }
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DATA_VARIANT, 0);
        this.dataManager.register(DATA_ACTION, STATE_IDLE);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAIPanic(this, 2.0D));
        this.tasks.addTask(1, new LaySpawnGoal(this));
        this.tasks.addTask(2, new TongueGoal(this));
        this.tasks.addTask(3, new EntityAIMate(this, 1.0D));
        this.tasks.addTask(4, new FollowFoodGoal(this, 1.25D, Items.SLIME_BALL));
        this.tasks.addTask(5, new FindLandGoal(this));
        this.tasks.addTask(5, new LongJumpGoal(this));
        this.tasks.addTask(6, new CroakGoal(this));
        this.tasks.addTask(7, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        return new Navigator(this, world);
    }

    public Variant getVariant() {
        return Variant.values()[MathHelper.clamp(this.dataManager.get(DATA_VARIANT), 0, 2)];
    }

    public void setVariant(Variant variant) {
        this.dataManager.set(DATA_VARIANT, variant.ordinal());
    }

    public byte getActionState() {
        return this.dataManager.get(DATA_ACTION);
    }

    private void setActionState(byte state) {
        this.dataManager.set(DATA_ACTION, state);
    }

    public boolean isPregnant() {
        return this.pregnant;
    }

    public void setPregnant(boolean pregnant) {
        this.pregnant = pregnant;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public int getHorizontalFaceSpeed() {
        return 5;
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.85F;
    }

    // --- spawning and breeding ---------------------------------------------------------------

    /** On grass, mud and mangrove roots, in the light. */
    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = new BlockPos(this);
        Block below = this.world.getBlockState(pos.down()).getBlock();
        return (below == Blocks.GRASS || below == ModBlocks.MUD || below == ModBlocks.MANGROVE_ROOTS || below == ModBlocks.MUDDY_MANGROVE_ROOTS)
                && this.world.getLight(pos) > 8;
    }

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        this.setVariant(Variant.of(this.world, new BlockPos(this)));
        return super.onInitialSpawn(difficulty, data);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Items.SLIME_BALL;
    }

    /** Frogs have no kids: one of the two gets pregnant and lays its spawn on water. */
    @Nullable
    @Override
    public EntityAgeable createChild(EntityAgeable partner) {
        if (partner == this || !(partner instanceof EntityFrog) || !this.isInLove() || !((EntityFrog) partner).isInLove()) {
            return null;
        }
        EntityFrog other = (EntityFrog) partner;
        EntityPlayerMP player = this.getLoveCause() != null ? this.getLoveCause() : other.getLoveCause();
        if (player != null) {
            player.addStat(StatList.ANIMALS_BRED);
            CriteriaTriggers.BRED_ANIMALS.trigger(player, this, other, null);
        }
        this.setGrowingAge(6000);
        other.setGrowingAge(6000);
        this.resetInLove();
        other.resetInLove();
        this.pregnant = true;
        this.world.setEntityState(this, (byte) 18);
        if (this.world.getGameRules().getBoolean("doMobLoot")) {
            this.world.spawnEntity(new EntityXPOrb(this.world, this.posX, this.posY, this.posZ, this.rand.nextInt(7) + 1));
        }
        return null;
    }

    // --- movement ----------------------------------------------------------------------------

    private double jumpBoost() {
        PotionEffect effect = this.getActivePotionEffect(MobEffects.JUMP_BOOST);
        return effect == null ? 0.0D : 0.1D * (effect.getAmplifier() + 1);
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.isServerWorld() && this.isInWater()) {
            this.moveRelative(strafe, vertical, forward, this.getAIMoveSpeed());
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
            this.updateLimbSwing();
            return;
        }
        // During a long jump the air does not slow the frog down: 1.12 always applies the drag, so it is undone.
        boolean free = this.keepsSpeed && !this.onGround && !this.isInLava();
        super.travel(strafe, vertical, forward);
        if (free) {
            this.motionX /= 0.91D;
            this.motionY /= 0.98D;
            this.motionZ /= 0.91D;
        }
    }

    private void updateLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        this.limbSwingAmount += (Math.min(1.0F, MathHelper.sqrt(dx * dx + dz * dz) * 4.0F) - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    /** Five blocks more than other mobs before a fall hurts. */
    @Override
    public void fall(float distance, float multiplier) {
        super.fall(distance - 5.0F, multiplier);
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        if (DATA_ACTION.equals(key)) {
            byte state = this.getActionState();
            this.animate(this.jumpAnimationState, state == STATE_LONG_JUMPING);
            this.animate(this.croakAnimationState, state == STATE_CROAKING);
            this.animate(this.tongueAnimationState, state == STATE_USING_TONGUE);
        }
        super.notifyDataManagerChange(key);
    }

    private void animate(AnimationState animation, boolean play) {
        if (play) {
            animation.start(this.ticksExisted);
        } else {
            animation.stop();
        }
    }

    private void keepAnimating(AnimationState animation, boolean play) {
        if (play) {
            animation.startIfStopped(this.ticksExisted);
        } else {
            animation.stop();
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            // The client does not know the speed of a mob in 1.12: its last step tells it.
            double dx = this.posX - this.prevPosX;
            double dz = this.posZ - this.prevPosZ;
            boolean moving = dx * dx + dz * dz > 1.0E-6D;
            boolean inWater = this.isInWater();
            this.keepAnimating(this.walkAnimationState, !inWater && moving && this.onGround && this.getActionState() == STATE_IDLE);
            this.keepAnimating(this.swimAnimationState, inWater && moving);
            this.keepAnimating(this.swimIdleAnimationState, inWater && !moving);
            return;
        }
        if (this.croakCooldown > 0) this.croakCooldown--;
        if (this.longJumpCooldown > 0) this.longJumpCooldown--;
        if (this.getActionState() == STATE_LONG_JUMPING && this.jumpTicks++ > 1
                && (this.onGround || this.isInWater() || this.jumpTicks > 100)) {
            if (this.onGround) {
                this.motionX *= 0.1D;
                this.motionZ *= 0.1D;
                this.world.playSound(null, this.posX, this.posY, this.posZ, ModSounds.FROG_STEP, SoundCategory.NEUTRAL, 2.0F, 1.0F);
            }
            this.keepsSpeed = false;
            this.setActionState(STATE_IDLE);
        }
    }

    // --- food, data and sounds ---------------------------------------------------------------

    public static boolean canEat(Entity target) {
        return (target.getClass() == EntitySlime.class || target.getClass() == EntityMagmaCube.class) && ((EntitySlime) target).getSlimeSize() == 1;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target.attackEntityFrom(DamageSource.causeMobDamage(this),
                (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("variant", this.getVariant().getName());
        tag.setBoolean("IsPregnant", this.pregnant);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("variant", 8)) {
            this.setVariant(Variant.byName(tag.getString("variant")));
        } else if (tag.hasKey("Variant", 99)) {
            // Frogs of the first versions of this mod.
            this.setVariant(Variant.values()[MathHelper.clamp(tag.getInteger("Variant"), 0, 2)]);
        }
        this.pregnant = tag.getBoolean("IsPregnant");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.FROG_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.FROG_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.FROG_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        this.playSound(ModSounds.FROG_STEP, 0.15F, 1.0F);
    }

    // --- paths -------------------------------------------------------------------------------

    /** Lily pads and big dripleaves: frogs jump there, and do not walk on them. */
    private static boolean isForJumping(IBlockState state) {
        return state.getBlock() == Blocks.WATERLILY || BIG_DRIPLEAF.equals(state.getBlock().getRegistryName());
    }

    /** The nearest place that will do, within the given distances. */
    @Nullable
    private BlockPos findNearest(int horizontal, int vertical, Predicate<BlockPos> condition) {
        BlockPos origin = new BlockPos(this);
        BlockPos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.getAllInBoxMutable(origin.add(-horizontal, -vertical, -horizontal), origin.add(horizontal, vertical, horizontal))) {
            int distance = Math.abs(pos.getX() - origin.getX()) + Math.abs(pos.getY() - origin.getY()) + Math.abs(pos.getZ() - origin.getZ());
            if (distance < bestDistance && condition.test(pos)) {
                best = pos.toImmutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    private static final class Navigator extends PathNavigateGround {
        Navigator(EntityLiving frog, World world) {
            super(frog, world);
        }

        @Override
        protected PathFinder getPathFinder() {
            this.nodeProcessor = new Nodes();
            this.nodeProcessor.setCanEnterDoors(true);
            this.nodeProcessor.setCanSwim(true);
            return new PathFinder(this.nodeProcessor);
        }
    }

    private static final class Nodes extends WalkNodeProcessor {
        @Override
        public PathNodeType getPathNodeType(IBlockAccess world, int x, int y, int z) {
            return isForJumping(world.getBlockState(new BlockPos(x, y - 1, z))) ? PathNodeType.OPEN : super.getPathNodeType(world, x, y, z);
        }
    }

    // --- goals -------------------------------------------------------------------------------

    /** Leaves the water for the nearest ground within 8 blocks. */
    private static final class FindLandGoal extends EntityAIBase {
        private final EntityFrog frog;
        private int nextTry;

        FindLandGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        private boolean isLand(BlockPos pos) {
            World world = this.frog.world;
            IBlockState state = world.getBlockState(pos);
            return !state.getMaterial().isLiquid() && state.getCollisionBoundingBox(world, pos) == null
                    && world.isSideSolid(pos.down(), EnumFacing.UP);
        }

        @Override
        public boolean shouldExecute() {
            if (this.frog.ticksExisted < this.nextTry || !this.frog.isInWater()) {
                return false;
            }
            this.nextTry = this.frog.ticksExisted + 60;
            BlockPos land = this.frog.findNearest(8, 8, this::isLand);
            return land != null && this.frog.getNavigator().tryMoveToXYZ(land.getX() + 0.5D, land.getY(), land.getZ() + 0.5D, 1.5D);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return !this.frog.getNavigator().noPath() && !this.frog.isInLove();
        }

        @Override
        public void resetTask() {
            this.frog.getNavigator().clearPath();
        }
    }

    private static final class CroakGoal extends EntityAIBase {
        private final EntityFrog frog;
        private int ticks;

        CroakGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(5);
        }

        /** The game asks once in three ticks. */
        @Override
        public boolean shouldExecute() {
            return this.frog.croakCooldown <= 0 && this.frog.onGround && !this.frog.isInWater() && !this.frog.isInLava()
                    && this.frog.getActionState() == STATE_IDLE && this.frog.rand.nextInt(20) == 0;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.ticks < 60 && !this.frog.isInWater() && !this.frog.isInLava();
        }

        @Override
        public void startExecuting() {
            this.ticks = 0;
            this.frog.getNavigator().clearPath();
            this.frog.setActionState(STATE_CROAKING);
        }

        @Override
        public void updateTask() {
            this.ticks++;
        }

        @Override
        public void resetTask() {
            this.frog.setActionState(STATE_IDLE);
            this.frog.croakCooldown = 100 + this.frog.rand.nextInt(100);
        }
    }

    /**
     * Jumps to a block within 4 blocks that no path leads to: takes aim for two seconds, then follows a clear arc.
     * One time out of two only a lily pad or a big dripleaf will do.
     */
    private static final class LongJumpGoal extends EntityAIBase {
        private static final int WIDTH = 4;
        private static final int HEIGHT = 2;
        private static final double MAX_VELOCITY = 1.5D;
        private static final double GRAVITY = 0.08D;
        private static final int[] ANGLES = {65, 70, 75, 80};

        private final EntityFrog frog;
        private final List<BlockPos> candidates = new ArrayList<>();
        private boolean preferredOnly;
        private Vec3d start = Vec3d.ZERO;
        private int tries;
        private int aimTicks;
        @Nullable
        private BlockPos target;
        @Nullable
        private Vec3d velocity;

        LongJumpGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            return this.frog.longJumpCooldown <= 0 && this.frog.onGround && !this.frog.isInWater() && !this.frog.isInLove()
                    && !this.frog.pregnant && this.frog.getActionState() == STATE_IDLE && this.frog.getNavigator().noPath();
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.frog.getActionState() == STATE_IDLE && this.start.equals(this.frog.getPositionVector()) && !this.frog.isInWater()
                    && (this.velocity != null || this.tries > 0 && !this.candidates.isEmpty());
        }

        @Override
        public void startExecuting() {
            this.start = this.frog.getPositionVector();
            this.tries = 20;
            this.aimTicks = 0;
            this.velocity = null;
            this.preferredOnly = this.frog.rand.nextBoolean();
            this.candidates.clear();
            BlockPos origin = new BlockPos(this.frog);
            for (BlockPos pos : BlockPos.getAllInBox(origin.add(-WIDTH, -HEIGHT, -WIDTH), origin.add(WIDTH, HEIGHT, WIDTH))) {
                if ((pos.getX() != origin.getX() || pos.getZ() != origin.getZ()) && this.canLandOn(pos)) {
                    this.candidates.add(pos);
                }
            }
        }

        private boolean canLandOn(BlockPos pos) {
            World world = this.frog.world;
            IBlockState below = world.getBlockState(pos.down());
            boolean preferred = isForJumping(below);
            IBlockState state = world.getBlockState(pos);
            if (this.preferredOnly && !preferred || !preferred && !below.isOpaqueCube() || state.getMaterial().isLiquid()) {
                return false;
            }
            AxisAlignedBB box = state.getCollisionBoundingBox(world, pos);
            return box == null && this.frog.getPathPriority(NODES.getPathNodeType(world, pos.getX(), pos.getY(), pos.getZ())) == 0.0F;
        }

        /** The farther, the more likely. */
        private BlockPos nextCandidate() {
            BlockPos origin = new BlockPos(this.frog);
            int total = 0;
            for (BlockPos pos : this.candidates) {
                total += MathHelper.ceil(pos.distanceSq(origin));
            }
            int pick = this.frog.rand.nextInt(total);
            for (BlockPos pos : this.candidates) {
                pick -= MathHelper.ceil(pos.distanceSq(origin));
                if (pick < 0) {
                    this.candidates.remove(pos);
                    return pos;
                }
            }
            return this.candidates.remove(this.candidates.size() - 1);
        }

        private boolean canWalkTo(BlockPos pos) {
            Path path = this.frog.getNavigator().getPathToPos(pos);
            PathPoint end = path == null ? null : path.getFinalPathPoint();
            return end != null && end.x == pos.getX() && end.y == pos.getY() && end.z == pos.getZ();
        }

        @Override
        public void updateTask() {
            if (this.velocity != null && this.target != null) {
                this.frog.getLookHelper().setLookPosition(this.target.getX() + 0.5D, this.target.getY() + 0.5D, this.target.getZ() + 0.5D, 35.0F, 40.0F);
                if (++this.aimTicks >= 40) {
                    this.jump(this.velocity);
                }
                return;
            }
            this.tries--;
            for (int i = 0; i < 5 && this.velocity == null && !this.candidates.isEmpty(); i++) {
                BlockPos pos = this.nextCandidate();
                Vec3d found = this.findVelocity(new Vec3d(pos).add(0.5D, 0.5D, 0.5D));
                if (found != null && !this.canWalkTo(pos)) {
                    this.target = pos;
                    this.velocity = found;
                }
            }
        }

        private void jump(Vec3d speed) {
            this.frog.rotationYaw = (float) (MathHelper.atan2(speed.z, speed.x) * (180.0D / Math.PI)) - 90.0F;
            this.frog.renderYawOffset = this.frog.rotationYaw;
            this.frog.keepsSpeed = true;
            Vec3d boosted = speed.scale((speed.length() + this.frog.jumpBoost()) / speed.length());
            this.frog.motionX = boosted.x;
            this.frog.motionY = boosted.y;
            this.frog.motionZ = boosted.z;
            this.frog.isAirBorne = true;
            this.frog.jumpTicks = 0;
            this.frog.setActionState(STATE_LONG_JUMPING);
            this.frog.world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, ModSounds.FROG_LONG_JUMP, SoundCategory.NEUTRAL, 1.0F, 1.0F);
        }

        @Override
        public void resetTask() {
            boolean jumped = this.frog.getActionState() == STATE_LONG_JUMPING;
            int cooldown = 100 + this.frog.rand.nextInt(41);
            this.frog.longJumpCooldown = jumped ? cooldown : cooldown / 2;
            this.velocity = null;
            this.target = null;
        }

        @Nullable
        private Vec3d findVelocity(Vec3d to) {
            int first = this.frog.rand.nextInt(ANGLES.length);
            for (int i = 0; i < ANGLES.length; i++) {
                Vec3d found = this.findVelocity(to, Math.toRadians(ANGLES[(first + i) % ANGLES.length]));
                if (found != null) {
                    return found;
                }
            }
            return null;
        }

        /** The speed of a throw that starts here at this angle and comes down half a block before the target. */
        @Nullable
        private Vec3d findVelocity(Vec3d to, double angle) {
            Vec3d from = this.frog.getPositionVector();
            Vec3d flat = new Vec3d(to.x - from.x, 0.0D, to.z - from.z);
            Vec3d direction = flat.normalize();
            double distance = flat.length() - 0.5D;
            double height = to.y - from.y;
            double cos = Math.cos(angle);
            double tan = Math.tan(angle);
            double divisor = 2.0D * cos * cos * (distance * tan - height);
            if (distance <= 0.0D || divisor <= 0.0D) {
                return null;
            }
            double speed = Math.sqrt(GRAVITY * distance * distance / divisor);
            if (speed > MAX_VELOCITY) {
                return null;
            }
            double horizontal = speed * cos;
            int steps = MathHelper.ceil(distance / horizontal) * 2;
            for (int i = 1; i < steps - 1; i++) {
                double x = distance * i / steps;
                double y = x * tan - GRAVITY * x * x / (2.0D * horizontal * horizontal);
                if (!this.frog.world.getCollisionBoxes(this.frog, this.frog.getEntityBoundingBox().offset(direction.x * x, y, direction.z * x)).isEmpty()) {
                    return null;
                }
            }
            return new Vec3d(direction.x * horizontal, speed * Math.sin(angle), direction.z * horizontal).scale(0.95D);
        }
    }

    private static final class LaySpawnGoal extends EntityAIBase {
        private final EntityFrog frog;
        @Nullable
        private BlockPos water;

        LaySpawnGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        private boolean isStillWater(BlockPos pos) {
            IBlockState state = this.frog.world.getBlockState(pos);
            return state.getMaterial() == Material.WATER && state.getBlock().getMetaFromState(state) == 0 && this.frog.world.isAirBlock(pos.up());
        }

        @Override
        public boolean shouldExecute() {
            this.water = this.frog.pregnant ? this.frog.findNearest(8, 3, this::isStillWater) : null;
            return this.water != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.frog.pregnant && this.water != null && this.isStillWater(this.water);
        }

        @Override
        public void updateTask() {
            if (this.water == null) {
                return;
            }
            if (new BlockPos(this.frog).distanceSq(this.water) <= 4.0D) {
                this.frog.world.setBlockState(this.water.up(), ModBlocks.FROGSPAWN.getDefaultState(), 3);
                this.frog.world.playSound(null, this.frog.posX, this.frog.posY, this.frog.posZ, ModSounds.FROG_LAY_SPAWN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                this.frog.pregnant = false;
                this.water = null;
            } else if (this.frog.getNavigator().noPath()) {
                this.frog.getNavigator().tryMoveToXYZ(this.water.getX() + 0.5D, this.water.getY() + 1.0D, this.water.getZ() + 0.5D, 1.0D);
            }
        }
    }

    /** Goes to a small slime or magma cube, pulls it with the tongue and eats it. */
    private static final class TongueGoal extends EntityAIBase {
        private static final int TIMEOUT = 100;

        private enum Step {
            APPROACH, CATCH, EAT
        }

        private final EntityFrog frog;
        @Nullable
        private EntityLivingBase target;
        private Step step = Step.APPROACH;
        private int timer;
        private int timeout;

        TongueGoal(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (this.frog.isInLove() || this.frog.getActionState() != STATE_IDLE) {
                return false;
            }
            List<EntityLivingBase> found = this.frog.world.getEntitiesWithinAABB(EntityLivingBase.class, this.frog.getEntityBoundingBox().grow(10.0D),
                    e -> e.isEntityAlive() && canEat(e) && this.frog.canEntityBeSeen(e));
            this.target = found.stream().min(Comparator.comparingDouble(this.frog::getDistanceSq)).orElse(null);
            return this.target != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.target != null && (this.step == Step.EAT || this.target.isEntityAlive()) && this.timeout < TIMEOUT;
        }

        @Override
        public void startExecuting() {
            this.step = Step.APPROACH;
            this.timer = 0;
            this.timeout = 0;
        }

        @Override
        public void updateTask() {
            this.timeout++;
            if (this.target.isEntityAlive()) {
                this.frog.getLookHelper().setLookPositionWithEntity(this.target, 30.0F, 30.0F);
            }
            switch (this.step) {
                case APPROACH:
                    this.approach();
                    break;
                case CATCH:
                    if (++this.timer >= 6) {
                        this.eat();
                    }
                    break;
                default:
                    if (++this.timer >= 10) {
                        this.timeout = TIMEOUT;
                    }
                    break;
            }
        }

        private void approach() {
            if (this.frog.getDistance(this.target) >= 1.75F) {
                if (this.timeout % 10 == 1) {
                    this.frog.getNavigator().tryMoveToEntityLiving(this.target, 2.0D);
                }
                return;
            }
            this.frog.getNavigator().clearPath();
            this.frog.setActionState(STATE_USING_TONGUE);
            this.frog.playSound(ModSounds.FROG_TONGUE, 2.0F, 1.0F);
            Vec3d pull = this.frog.getPositionVector().subtract(this.target.getPositionVector()).normalize().scale(0.75D);
            this.target.motionX = pull.x;
            this.target.motionY = pull.y;
            this.target.motionZ = pull.z;
            this.step = Step.CATCH;
            this.timer = 0;
        }

        private void eat() {
            if (this.target.isEntityAlive()) {
                this.frog.playSound(ModSounds.FROG_EAT, 2.0F, 1.0F);
                this.frog.attackEntityAsMob(this.target);
                if (!this.target.isEntityAlive()) {
                    this.target.setDead();
                }
            }
            this.step = Step.EAT;
            this.timer = 0;
        }

        @Override
        public void resetTask() {
            this.frog.setActionState(STATE_IDLE);
            this.target = null;
        }
    }
}
