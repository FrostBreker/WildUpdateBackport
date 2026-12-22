package fr.frostbreker.wildupdate.client.particle;

import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildLevelEventPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.IAnimatedSprite;
import net.minecraft.client.particle.IParticleFactory;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;

import java.util.Random;

public final class WildParticlesClient {
    private WildParticlesClient() {
    }

    public static void handleLevelEvent(int eventType, BlockPos pos, int data) {
        Minecraft mc = Minecraft.getInstance();
        ClientWorld level = mc.level;
        if (level == null) return;
        Random random = level.random;

        if (eventType == WildLevelEventPacket.EVENT_SCULK_CHARGE) {
            int intensity = data >> 6;
            if (intensity > 0) {
                if (random.nextFloat() < 0.3F + intensity * 0.1F) {
                    float volume = 0.15F + 0.02F * intensity * intensity * random.nextFloat();
                    float pitch = 0.4F + 0.3F * intensity * random.nextFloat();
                    level.playLocalSound(pos, ModSounds.SCULK_CHARGE.get(), SoundCategory.BLOCKS, volume, pitch, false);
                }
                int faceMask = data & 63;
                for (Direction dir : Direction.values()) {
                    if (faceMask == 0 || (faceMask & (1 << dir.ordinal())) != 0) {
                        int count = random.nextInt(intensity + 1);
                        for (int k = 0; k < count; k++) {
                            double px = pos.getX() + 0.5D + dir.getStepX() * 0.55D + (random.nextDouble() - 0.5D) * 0.5D;
                            double py = pos.getY() + 0.5D + dir.getStepY() * 0.55D + (random.nextDouble() - 0.5D) * 0.5D;
                            double pz = pos.getZ() + 0.5D + dir.getStepZ() * 0.55D + (random.nextDouble() - 0.5D) * 0.5D;
                            level.addParticle(ModParticles.SCULK_CHARGE.get(), px, py, pz,
                                    (random.nextDouble() - 0.5D) * 0.01D,
                                    (random.nextDouble() - 0.5D) * 0.01D,
                                    (random.nextDouble() - 0.5D) * 0.01D);
                        }
                    }
                }
            } else {
                level.playLocalSound(pos, ModSounds.SCULK_CHARGE.get(), SoundCategory.BLOCKS, 1.0F, 1.0F, false);
                boolean fullBlock = level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
                int count = fullBlock ? 40 : 20;
                float radius = fullBlock ? 0.45F : 0.25F;
                for (int i = 0; i < count; i++) {
                    double dx = (random.nextDouble() * 2.0D - 1.0D) * radius;
                    double dy = (random.nextDouble() * 2.0D - 1.0D) * radius;
                    double dz = (random.nextDouble() * 2.0D - 1.0D) * radius;
                    level.addParticle(ModParticles.SCULK_CHARGE_POP.get(),
                            pos.getX() + 0.5D + dx, pos.getY() + 0.5D + dy, pos.getZ() + 0.5D + dz,
                            dx * 0.05D, dy * 0.05D, dz * 0.05D);
                }
            }
        } else if (eventType == WildLevelEventPacket.EVENT_SCULK_SHRIEK) {
            level.playLocalSound(pos, ModSounds.SCULK_SHRIEKER_SHRIEK.get(), SoundCategory.BLOCKS,
                    2.0F, 0.6F + random.nextFloat() * 0.4F, false);
            for (int i = 0; i < 10; i++) {
                level.addParticle(ModParticles.SHRIEK.get(),
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        i * 5.0D, 0.0D, 0.0D);
            }
        }
    }

    public static class SculkSoulParticle extends SpriteTexturedParticle {
        private final IAnimatedSprite sprites;

        protected SculkSoulParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.lifetime = 20 + this.random.nextInt(12);
            this.yd = 0.05D;
            this.quadSize = 0.2F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
            this.alpha = 1.0F - ((float) this.age / (float) this.lifetime);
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
                return new SculkSoulParticle(level, x, y, z, xd, yd, zd, this.sprites);
            }
        }
    }

    public static class SculkChargeParticle extends SpriteTexturedParticle {
        private final IAnimatedSprite sprites;

        protected SculkChargeParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.lifetime = 16 + this.random.nextInt(8);
            this.quadSize = 0.15F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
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

    public static class SculkChargePopParticle extends SpriteTexturedParticle {
        private final IAnimatedSprite sprites;

        protected SculkChargePopParticle(ClientWorld level, double x, double y, double z, double xd, double yd, double zd, IAnimatedSprite sprites) {
            super(level, x, y, z, xd, yd, zd);
            this.sprites = sprites;
            this.lifetime = 8 + this.random.nextInt(4);
            this.quadSize = 0.1F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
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

    public static class ShriekParticle extends SpriteTexturedParticle {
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
                this.alpha = 0.0F;
                return;
            }
            this.alpha = Math.max(0.0F, 1.0F - ((float) this.age / (float) this.lifetime));
            super.tick();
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

        protected SonicBoomParticle(ClientWorld level, double x, double y, double z, IAnimatedSprite sprites) {
            super(level, x, y, z, 0.0D, 0.0D, 0.0D);
            this.sprites = sprites;
            this.lifetime = 16;
            this.quadSize = 1.5F;
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        public int getLightColor(float partialTick) {
            return 240;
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
                return new SonicBoomParticle(level, x, y, z, this.sprites);
            }
        }
    }
}
