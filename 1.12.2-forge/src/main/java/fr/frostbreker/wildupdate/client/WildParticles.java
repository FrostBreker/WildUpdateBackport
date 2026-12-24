package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.util.WildParticle;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** The particles of 1.19, with the values of the vanilla game. Their images are in the block atlas. */
public final class WildParticles {
    private static final int FULL_LIGHT = 240;
    private static final TextureAtlasSprite[] SOUL = new TextureAtlasSprite[11];
    private static final TextureAtlasSprite[] CHARGE = new TextureAtlasSprite[7];
    private static final TextureAtlasSprite[] CHARGE_POP = new TextureAtlasSprite[4];
    private static final TextureAtlasSprite[] SONIC_BOOM = new TextureAtlasSprite[16];
    private static TextureAtlasSprite shriek;
    private static TextureAtlasSprite vibration;

    private WildParticles() {
    }

    static void registerSprites(TextureMap map) {
        register(map, SOUL, "sculk_soul_");
        register(map, CHARGE, "sculk_charge_");
        register(map, CHARGE_POP, "sculk_charge_pop_");
        register(map, SONIC_BOOM, "sonic_boom_");
        shriek = map.registerSprite(WildUpdateMod.id("particle/shriek_16"));
        vibration = map.registerSprite(WildUpdateMod.id("particle/vibration_32"));
    }

    private static void register(TextureMap map, TextureAtlasSprite[] sprites, String name) {
        for (int i = 0; i < sprites.length; i++) {
            sprites[i] = map.registerSprite(WildUpdateMod.id("particle/" + name + i));
        }
    }

    private static void add(Particle particle) {
        Minecraft.getMinecraft().effectRenderer.addEffect(particle);
    }

    public static void spawn(WildParticle type, World world, double x, double y, double z, double dx, double dy, double dz) {
        switch (type) {
            case SCULK_SOUL:
                add(new Soul(world, x, y, z, dx, dy, dz));
                break;
            case SCULK_CHARGE:
                add(new Charge(world, x, y, z, dx, dy, dz, false));
                break;
            case SCULK_CHARGE_POP:
                add(new ChargePop(world, x, y, z, dx, dy, dz));
                break;
            case SHRIEK:
                add(new Shriek(world, x, y, z, (int) dx));
                break;
            default:
                add(new SonicBoom(world, x, y, z));
                break;
        }
    }

    /** @param v x, y, z, the three spreads and the speed */
    public static void spawn(WildParticle type, double[] v, int count) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        Random random = world.rand;
        if (count == 0) {
            spawn(type, world, v[0], v[1], v[2], v[3] * v[6], v[4] * v[6], v[5] * v[6]);
        }
        for (int i = 0; i < count; i++) {
            spawn(type, world, v[0] + random.nextGaussian() * v[3], v[1] + random.nextGaussian() * v[4], v[2] + random.nextGaussian() * v[5],
                    random.nextGaussian() * v[6], random.nextGaussian() * v[6], random.nextGaussian() * v[6]);
        }
    }

    public static void showLevelEvent(int type, BlockPos pos, int data) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        if (type == WildNetwork.PacketLevelEvent.EVENT_SCULK_CHARGE) {
            if (data >> 6 > 0) {
                showCharge(world, pos, data >> 6, data & 63);
            } else {
                showChargeEnd(world, pos);
            }
        } else if (type == WildNetwork.PacketLevelEvent.EVENT_SCULK_SHRIEK) {
            world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, ModSounds.SCULK_SHRIEKER_SHRIEK, SoundCategory.BLOCKS, 2.0F, 0.6F + world.rand.nextFloat() * 0.4F, false);
            for (int i = 0; i < 10; i++) {
                spawn(WildParticle.SHRIEK, world, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, i * 5.0D, 0.0D, 0.0D);
            }
        }
    }

    /** A charge moves through sculk (no faces) or through the given faces of a vein. */
    private static void showCharge(World world, BlockPos pos, int charge, int faces) {
        Random random = world.rand;
        if (random.nextFloat() < 0.3F + charge * 0.1F) {
            world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, ModSounds.SCULK_CHARGE, SoundCategory.BLOCKS,
                    0.15F + 0.02F * charge * charge * random.nextFloat(), 0.4F + 0.3F * charge * random.nextFloat(), false);
        }
        for (EnumFacing face : EnumFacing.values()) {
            if (faces != 0 && (faces & 1 << face.getIndex()) == 0) {
                continue;
            }
            // In a vein the particles are inside the block, so that they turn the other way.
            boolean upsideDown = face == (faces == 0 ? EnumFacing.DOWN : EnumFacing.UP);
            double distance = faces != 0 ? 0.35D : face.getAxis() == EnumFacing.Axis.Y ? 0.65D : 0.57D;
            for (int i = random.nextInt(charge + 1); i > 0; i--) {
                add(new Charge(world, pos.getX() + 0.5D + onFace(random, face.getXOffset(), distance),
                        pos.getY() + 0.5D + onFace(random, face.getYOffset(), distance),
                        pos.getZ() + 0.5D + onFace(random, face.getZOffset(), distance),
                        spread(random, 0.005D), spread(random, 0.005D), spread(random, 0.005D), upsideDown));
            }
        }
    }

    private static void showChargeEnd(World world, BlockPos pos) {
        world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, ModSounds.SCULK_CHARGE, SoundCategory.BLOCKS, 1.0F, 1.0F, false);
        boolean full = world.getBlockState(pos).isFullCube();
        double radius = full ? 0.45D : 0.25D;
        for (int i = full ? 40 : 20; i > 0; i--) {
            double dx = spread(world.rand, 1.0D);
            double dy = spread(world.rand, 1.0D);
            double dz = spread(world.rand, 1.0D);
            spawn(WildParticle.SCULK_CHARGE_POP, world, pos.getX() + 0.5D + dx * radius, pos.getY() + 0.5D + dy * radius, pos.getZ() + 0.5D + dz * radius,
                    dx * 0.07D, dy * 0.07D, dz * 0.07D);
        }
    }

    private static double spread(Random random, double range) {
        return (random.nextDouble() * 2.0D - 1.0D) * range;
    }

    private static double onFace(Random random, int step, double distance) {
        return step == 0 ? spread(random, 0.5D) : step * distance;
    }

    public static void showVibration(BlockPos from, BlockPos to, int entityId, int ticks) {
        World world = Minecraft.getMinecraft().world;
        if (world != null) {
            add(new Vibration(world, from, to, entityId, ticks));
        }
    }

    /** Shines in the dark, runs through its images and slows down a little. */
    private abstract static class Animated extends Particle {
        private final TextureAtlasSprite[] sprites;

        Animated(World world, double x, double y, double z, double dx, double dy, double dz, TextureAtlasSprite[] sprites) {
            super(world, x, y, z, dx, dy, dz);
            this.sprites = sprites;
        }

        void speed(double dx, double dy, double dz) {
            this.motionX = dx;
            this.motionY = dy;
            this.motionZ = dz;
        }

        void image() {
            this.setParticleTexture(this.sprites[Math.min(this.sprites.length - 1, this.particleAge * (this.sprites.length - 1) / this.particleMaxAge)]);
        }

        @Override
        public int getFXLayer() {
            return 1;
        }

        @Override
        public void onUpdate() {
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            if (this.particleAge++ >= this.particleMaxAge) {
                this.setExpired();
                return;
            }
            this.move(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.96D;
            this.motionY *= 0.96D;
            this.motionZ *= 0.96D;
            this.image();
        }

        @Override
        public int getBrightnessForRender(float partialTicks) {
            return FULL_LIGHT;
        }
    }

    private static final class Soul extends Animated {
        Soul(World world, double x, double y, double z, double dx, double dy, double dz) {
            super(world, x, y, z, dx, dy, dz, SOUL);
            this.speed(this.motionX * 0.01D + dx, this.motionY * 0.01D + dy, this.motionZ * 0.01D + dz);
            this.particleMaxAge = (int) (8.0D / (this.rand.nextDouble() * 0.8D + 0.2D)) + 4;
            this.multipleParticleScaleBy(1.5F);
            this.image();
        }
    }

    private static final class Charge extends Animated {
        Charge(World world, double x, double y, double z, double dx, double dy, double dz, boolean upsideDown) {
            super(world, x, y, z, dx, dy, dz, CHARGE);
            this.speed(dx, dy, dz);
            this.canCollide = false;
            this.particleMaxAge = 8 + this.rand.nextInt(12);
            this.multipleParticleScaleBy(1.5F);
            this.particleAngle = this.prevParticleAngle = upsideDown ? (float) Math.PI : 0.0F;
            this.image();
        }
    }

    private static final class ChargePop extends Animated {
        ChargePop(World world, double x, double y, double z, double dx, double dy, double dz) {
            super(world, x, y, z, dx, dy, dz, CHARGE_POP);
            this.speed(dx, dy, dz);
            this.canCollide = false;
            this.particleMaxAge = 6 + this.rand.nextInt(4);
            this.image();
        }
    }

    private static final class SonicBoom extends Animated {
        SonicBoom(World world, double x, double y, double z) {
            super(world, x, y, z, 0.0D, 0.0D, 0.0D, SONIC_BOOM);
            this.speed(0.0D, 0.0D, 0.0D);
            this.particleMaxAge = 16;
            this.particleScale = 15.0F;
            float shade = this.rand.nextFloat() * 0.6F + 0.4F;
            this.setRBGColorF(shade, shade, shade);
            this.image();
        }

        @Override
        public int getBrightnessForRender(float partialTicks) {
            return 15728880;
        }
    }

    /** Draws two tilted squares instead of one that faces the camera. */
    private abstract static class Wave extends Particle {
        static final float TILT = 1.0472F;

        Wave(World world, double x, double y, double z) {
            super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        }

        /** Rolls the square, tilts it, then turns it around the vertical axis. */
        void renderSquare(BufferBuilder buffer, float partialTicks, float size, float yaw, float tilt, float roll) {
            double x = this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX;
            double y = this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY;
            double z = this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ;
            float[][] corners = {
                    {-1.0F, -1.0F, this.particleTexture.getMaxU(), this.particleTexture.getMaxV()},
                    {-1.0F, 1.0F, this.particleTexture.getMaxU(), this.particleTexture.getMinV()},
                    {1.0F, 1.0F, this.particleTexture.getMinU(), this.particleTexture.getMinV()},
                    {1.0F, -1.0F, this.particleTexture.getMinU(), this.particleTexture.getMaxV()}};
            for (float[] corner : corners) {
                float x1 = corner[0] * MathHelper.cos(roll);
                float z1 = -corner[0] * MathHelper.sin(roll);
                float y2 = corner[1] * MathHelper.cos(tilt) - z1 * MathHelper.sin(tilt);
                float z2 = corner[1] * MathHelper.sin(tilt) + z1 * MathHelper.cos(tilt);
                float x3 = x1 * MathHelper.cos(yaw) + z2 * MathHelper.sin(yaw);
                float z3 = z2 * MathHelper.cos(yaw) - x1 * MathHelper.sin(yaw);
                buffer.pos(x + x3 * size, y + y2 * size, z + z3 * size).tex(corner[2], corner[3])
                        .color(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha).lightmap(0, FULL_LIGHT).endVertex();
            }
        }

        @Override
        public int getFXLayer() {
            return 1;
        }

        @Override
        public boolean shouldDisableDepth() {
            return true;
        }
    }

    private static final class Shriek extends Wave {
        private int delay;

        Shriek(World world, double x, double y, double z, int delay) {
            super(world, x, y, z);
            this.delay = delay;
            this.particleMaxAge = 30;
            this.motionX = 0.0D;
            this.motionY = 0.1D;
            this.motionZ = 0.0D;
            this.setParticleTexture(shriek);
        }

        @Override
        public void onUpdate() {
            if (this.delay > 0) {
                this.delay--;
            } else {
                super.onUpdate();
            }
        }

        @Override
        public void renderParticle(BufferBuilder buffer, Entity entity, float partialTicks, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ) {
            if (this.delay > 0) {
                return;
            }
            float age = MathHelper.clamp((this.particleAge + partialTicks) / this.particleMaxAge, 0.0F, 1.0F);
            this.particleAlpha = 1.0F - age;
            // The image has 13 pixels out of 16.
            float size = 0.85F * 0.75F * age * 16.0F / 13.0F;
            this.renderSquare(buffer, partialTicks, size, 0.0F, -TILT, 0.0F);
            this.renderSquare(buffer, partialTicks, size, (float) -Math.PI, TILT, 0.0F);
        }
    }

    private static final class Vibration extends Wave {
        private final double fromX;
        private final double fromY;
        private final double fromZ;
        private final int entityId;
        private double toX;
        private double toY;
        private double toZ;
        private float heading;
        private float lastHeading;

        Vibration(World world, BlockPos from, BlockPos to, int entityId, int ticks) {
            super(world, from.getX() + 0.5D, from.getY() + 0.5D, from.getZ() + 0.5D);
            this.fromX = this.posX;
            this.fromY = this.posY;
            this.fromZ = this.posZ;
            this.entityId = entityId;
            this.aim(to);
            this.particleMaxAge = Math.max(1, ticks);
            this.heading = this.lastHeading = this.heading();
            this.setParticleTexture(vibration);
        }

        private void aim(BlockPos to) {
            this.toX = to.getX() + 0.5D;
            this.toY = to.getY() + 0.5D;
            this.toZ = to.getZ() + 0.5D;
        }

        private float heading() {
            return (float) MathHelper.atan2(this.posX - this.toX, this.posZ - this.toZ);
        }

        @Override
        public void onUpdate() {
            this.prevPosX = this.posX;
            this.prevPosY = this.posY;
            this.prevPosZ = this.posZ;
            if (this.particleAge++ >= this.particleMaxAge) {
                this.setExpired();
                return;
            }
            if (this.entityId != -1) {
                Entity listener = this.world.getEntityByID(this.entityId);
                if (listener == null) {
                    this.setExpired();
                    return;
                }
                this.aim(new BlockPos(listener.getPositionEyes(1.0F)));
            }
            double progress = (double) this.particleAge / this.particleMaxAge;
            this.posX = this.fromX + (this.toX - this.fromX) * progress;
            this.posY = this.fromY + (this.toY - this.fromY) * progress;
            this.posZ = this.fromZ + (this.toZ - this.fromZ) * progress;
            this.lastHeading = this.heading;
            this.heading = this.heading();
        }

        @Override
        public void renderParticle(BufferBuilder buffer, Entity entity, float partialTicks, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ) {
            float roll = MathHelper.sin((this.particleAge + partialTicks - (float) (Math.PI * 2)) * 0.05F) * 2.0F;
            float yaw = this.lastHeading + (this.heading - this.lastHeading) * partialTicks;
            // The image has 18 pixels out of 32.
            float size = 0.3F * 32.0F / 18.0F;
            this.renderSquare(buffer, partialTicks, size, yaw, -TILT, roll);
            this.renderSquare(buffer, partialTicks, size, (float) -Math.PI + yaw, TILT, roll);
        }
    }
}
