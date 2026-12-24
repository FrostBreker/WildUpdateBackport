package fr.frostbreker.wildupdate.client.particle;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildLevelEventPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.IAnimatedSprite;
import net.minecraft.client.particle.IParticleFactory;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;

import java.util.Random;

public final class WildParticlesClient {
    private WildParticlesClient() {
    }

    public static void handleLevelEvent(int eventType, BlockPos pos, int data) {
        Minecraft mc = Minecraft.getInstance();
        ClientWorld level = mc.level;
        if (level == null) {
            return;
        }
        if (eventType == WildLevelEventPacket.EVENT_SCULK_CHARGE) {
            if (data >> 6 > 0) {
                showCharge(level, pos, data >> 6, data & 63);
            } else {
                showChargeEnd(level, pos);
            }
        } else if (eventType == WildLevelEventPacket.EVENT_SCULK_SHRIEK) {
            level.playLocalSound(pos, ModSounds.SCULK_SHRIEKER_SHRIEK.get(), SoundCategory.BLOCKS,
                    2.0F, 0.6F + level.random.nextFloat() * 0.4F, false);
            for (int i = 0; i < 10; i++) {
                // The first speed is the delay of the wave.
                level.addParticle(ModParticles.SHRIEK.get(),
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        i * 5.0D, 0.0D, 0.0D);
            }
        }
    }

    /** A charge moves through sculk (no faces) or through the given faces of a vein. */
    private static void showCharge(ClientWorld level, BlockPos pos, int charge, int faces) {
        Random random = level.random;
        if (random.nextFloat() < 0.3F + charge * 0.1F) {
            level.playLocalSound(pos, ModSounds.SCULK_CHARGE.get(), SoundCategory.BLOCKS,
                    0.15F + 0.02F * charge * charge * random.nextFloat(), 0.4F + 0.3F * charge * random.nextFloat(), false);
        }
        for (Direction face : Direction.values()) {
            if (faces != 0 && (faces & 1 << face.ordinal()) == 0) {
                continue;
            }
            // In a vein the particles are inside the block, so that they turn the other way.
            boolean upsideDown = face == (faces == 0 ? Direction.DOWN : Direction.UP);
            double distance = faces != 0 ? 0.35D : face.getAxis() == Direction.Axis.Y ? 0.65D : 0.57D;
            for (int i = random.nextInt(charge + 1); i > 0; i--) {
                Particle particle = Minecraft.getInstance().particleEngine.createParticle(ModParticles.SCULK_CHARGE.get(),
                        pos.getX() + 0.5D + onFace(random, face.getStepX(), distance),
                        pos.getY() + 0.5D + onFace(random, face.getStepY(), distance),
                        pos.getZ() + 0.5D + onFace(random, face.getStepZ(), distance),
                        spread(random, 0.005D), spread(random, 0.005D), spread(random, 0.005D));
                if (upsideDown && particle instanceof SculkChargeParticle) {
                    ((SculkChargeParticle) particle).turnOver();
                }
            }
        }
    }

    private static void showChargeEnd(ClientWorld level, BlockPos pos) {
        level.playLocalSound(pos, ModSounds.SCULK_CHARGE.get(), SoundCategory.BLOCKS, 1.0F, 1.0F, false);
        boolean fullBlock = level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
        double radius = fullBlock ? 0.45D : 0.25D;
        for (int i = fullBlock ? 40 : 20; i > 0; i--) {
            double dx = spread(level.random, 1.0D);
            double dy = spread(level.random, 1.0D);
            double dz = spread(level.random, 1.0D);
            level.addParticle(ModParticles.SCULK_CHARGE_POP.get(),
                    pos.getX() + 0.5D + dx * radius, pos.getY() + 0.5D + dy * radius, pos.getZ() + 0.5D + dz * radius,
                    dx * 0.07D, dy * 0.07D, dz * 0.07D);
        }
    }

    private static double spread(Random random, double range) {
        return (random.nextDouble() * 2.0D - 1.0D) * range;
    }

    private static double onFace(Random random, int step, double distance) {
        return step == 0 ? spread(random, 0.5D) : step * distance;
    }

    /** Sends a wave to a block, or to an entity when the id is not -1. */
    public static void showVibration(BlockPos from, BlockPos to, int entityId, int ticks) {
        Particle particle = Minecraft.getInstance().particleEngine.createParticle(ModParticles.VIBRATION.get(),
                from.getX() + 0.5D, from.getY() + 0.5D, from.getZ() + 0.5D, 0.0D, 0.0D, 0.0D);
        if (particle instanceof VibrationParticle) {
            ((VibrationParticle) particle).flyTo(to, entityId, ticks);
        }
    }

    /** Shines in the dark, runs through its images and slows down a little. */
    private abstract static class SculkParticle extends SpriteTexturedParticle {
        private final IAnimatedSprite sprites;

        SculkParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
                return;
            }
            this.move(this.xd, this.yd, this.zd);
            this.xd *= 0.96D;
            this.yd *= 0.96D;
            this.zd *= 0.96D;
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
        }

        @Override
        public IParticleRenderType getRenderType() {
            return IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    public static class SculkSoulParticle extends SculkParticle {
        protected SculkSoulParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd, sprites);
            this.xd = this.xd * 0.01D + xd;
            this.yd = this.yd * 0.01D + yd;
            this.zd = this.zd * 0.01D + zd;
            this.lifetime = (int) (8.0D / (this.random.nextDouble() * 0.8D + 0.2D)) + 4;
            this.scale(1.5F);
            this.setSpriteFromAge(sprites);
        }

        public static class Provider implements IParticleFactory<BasicParticleType> {
            private final IAnimatedSprite sprites;

            public Provider(IAnimatedSprite sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xd, double yd, double zd) {
                return new SculkSoulParticle(level, x, y, z, xd, yd, zd, this.sprites);
            }
        }
    }

    public static class SculkChargeParticle extends SculkParticle {
        protected SculkChargeParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd, sprites);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.hasPhysics = false;
            this.lifetime = 8 + this.random.nextInt(12);
            this.scale(1.5F);
            this.setSpriteFromAge(sprites);
        }

        void turnOver() {
            this.oRoll = this.roll = (float) Math.PI;
        }

        public static class Provider implements IParticleFactory<BasicParticleType> {
            private final IAnimatedSprite sprites;

            public Provider(IAnimatedSprite sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xd, double yd, double zd) {
                return new SculkChargeParticle(level, x, y, z, xd, yd, zd, this.sprites);
            }
        }
    }

    public static class SculkChargePopParticle extends SculkParticle {
        protected SculkChargePopParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd, sprites);
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.hasPhysics = false;
            this.lifetime = 6 + this.random.nextInt(4);
            this.setSpriteFromAge(sprites);
        }

        public static class Provider implements IParticleFactory<BasicParticleType> {
            private final IAnimatedSprite sprites;

            public Provider(IAnimatedSprite sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xd, double yd, double zd) {
                return new SculkChargePopParticle(level, x, y, z, xd, yd, zd, this.sprites);
            }
        }
    }

    /** A ring that rises and grows, made of two tilted halves. */
    public static class ShriekParticle extends SpriteTexturedParticle {
        private static final float TILT = 1.0472F;
        private int delay;

        protected ShriekParticle(ClientWorld level, double x, double y, double z, int delay, IAnimatedSprite sprites) {
            super(level, x, y, z, 0.0D, 0.0D, 0.0D);
            this.delay = delay;
            this.lifetime = 30;
            this.gravity = 0.0F;
            this.xd = 0.0D;
            this.yd = 0.1D;
            this.zd = 0.0D;
            this.quadSize = 0.85F;
            this.pickSprite(sprites);
        }

        @Override
        public void tick() {
            if (this.delay > 0) {
                this.delay--;
            } else {
                super.tick();
            }
        }

        @Override
        public float getQuadSize(float partialTick) {
            return this.quadSize * MathHelper.clamp((this.age + partialTick) / this.lifetime * 0.75F, 0.0F, 1.0F);
        }

        @Override
        public void render(IVertexBuilder buffer, ActiveRenderInfo camera, float partialTick) {
            if (this.delay > 0) {
                return;
            }
            this.alpha = 1.0F - MathHelper.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
            this.renderHalf(buffer, camera, partialTick, 0.0F, -TILT);
            this.renderHalf(buffer, camera, partialTick, (float) -Math.PI, TILT);
        }

        private void renderHalf(IVertexBuilder buffer, ActiveRenderInfo camera, float partialTick, float yaw, float tilt) {
            Vector3d eye = camera.getPosition();
            Quaternion rotation = Vector3f.YP.rotation(yaw);
            rotation.mul(Vector3f.XP.rotation(tilt));
            float size = this.getQuadSize(partialTick);
            float[][] corners = {
                    {-1.0F, -1.0F, this.getU1(), this.getV1()},
                    {-1.0F, 1.0F, this.getU1(), this.getV0()},
                    {1.0F, 1.0F, this.getU0(), this.getV0()},
                    {1.0F, -1.0F, this.getU0(), this.getV1()}};
            for (float[] corner : corners) {
                Vector3f vertex = new Vector3f(corner[0], corner[1], 0.0F);
                vertex.transform(rotation);
                vertex.mul(size);
                vertex.add((float) (MathHelper.lerp(partialTick, this.xo, this.x) - eye.x),
                        (float) (MathHelper.lerp(partialTick, this.yo, this.y) - eye.y),
                        (float) (MathHelper.lerp(partialTick, this.zo, this.z) - eye.z));
                buffer.vertex(vertex.x(), vertex.y(), vertex.z()).uv(corner[2], corner[3])
                        .color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(this.getLightColor(partialTick)).endVertex();
            }
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
        }

        @Override
        public IParticleRenderType getRenderType() {
            return IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        public static class Provider implements IParticleFactory<BasicParticleType> {
            private final IAnimatedSprite sprites;

            public Provider(IAnimatedSprite sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xd, double yd, double zd) {
                return new ShriekParticle(level, x, y, z, (int) xd, this.sprites);
            }
        }
    }

    public static class SonicBoomParticle extends SpriteTexturedParticle {
        private final IAnimatedSprite sprites;

        protected SonicBoomParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, 0.0D, 0.0D, 0.0D);
            this.sprites = sprites;
            this.lifetime = 16;
            this.quadSize = 1.5F;
            float shade = this.random.nextFloat() * 0.6F + 0.4F;
            this.setColor(shade, shade, shade);
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            if (this.age++ >= this.lifetime) {
                this.remove();
            } else {
                this.setSpriteFromAge(this.sprites);
            }
        }

        @Override
        public int getLightColor(float partialTick) {
            return 15728880;
        }

        @Override
        public IParticleRenderType getRenderType() {
            return IParticleRenderType.PARTICLE_SHEET_LIT;
        }

        public static class Provider implements IParticleFactory<BasicParticleType> {
            private final IAnimatedSprite sprites;

            public Provider(IAnimatedSprite sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xd, double yd, double zd) {
                return new SonicBoomParticle(level, x, y, z, xd, yd, zd, this.sprites);
            }
        }
    }
}
