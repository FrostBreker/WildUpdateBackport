package fr.frostbreker.wildupdate.client.particle;

import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.particle.IAnimatedSprite;
import net.minecraft.client.particle.IParticleFactory;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;

/** The two crossed waves that fly from a sound to its listener. */
public class VibrationParticle extends SpriteTexturedParticle {
    private static final float TILT = 1.0472F;

    private final Vector3d origin;
    private Vector3d target;
    private int entityId = -1;
    private float heading;
    private float lastHeading;

    protected VibrationParticle(ClientWorld level, double x, double y, double z) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.origin = new Vector3d(x, y, z);
        this.target = this.origin;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.quadSize = 0.3F;
    }

    void flyTo(BlockPos pos, int entityId, int ticks) {
        this.target = Vector3d.atCenterOf(pos);
        this.entityId = entityId;
        this.lifetime = Math.max(1, ticks);
        this.heading = this.lastHeading = (float) MathHelper.atan2(this.x - this.target.x, this.z - this.target.z);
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
        if (this.entityId != -1) {
            Entity listener = this.level.getEntity(this.entityId);
            if (listener == null) {
                this.remove();
                return;
            }
            this.target = Vector3d.atCenterOf(new BlockPos(listener.getEyePosition(1.0F)));
        }
        double progress = (double) this.age / (double) this.lifetime;
        this.x = MathHelper.lerp(progress, this.origin.x, this.target.x);
        this.y = MathHelper.lerp(progress, this.origin.y, this.target.y);
        this.z = MathHelper.lerp(progress, this.origin.z, this.target.z);
        this.lastHeading = this.heading;
        this.heading = (float) MathHelper.atan2(this.x - this.target.x, this.z - this.target.z);
    }

    @Override
    public void render(IVertexBuilder buffer, ActiveRenderInfo camera, float partialTicks) {
        float roll = MathHelper.sin((this.age + partialTicks - (float) (Math.PI * 2)) * 0.05F) * 2.0F;
        float yaw = MathHelper.lerp(partialTicks, this.lastHeading, this.heading);
        this.renderWave(buffer, camera, partialTicks, yaw, -TILT, roll);
        this.renderWave(buffer, camera, partialTicks, (float) -Math.PI + yaw, TILT, roll);
    }

    private void renderWave(IVertexBuilder buffer, ActiveRenderInfo camera, float partialTicks, float yaw, float tilt, float roll) {
        Vector3d eye = camera.getPosition();
        float cx = (float) (MathHelper.lerp(partialTicks, this.xo, this.x) - eye.x);
        float cy = (float) (MathHelper.lerp(partialTicks, this.yo, this.y) - eye.y);
        float cz = (float) (MathHelper.lerp(partialTicks, this.zo, this.z) - eye.z);
        Quaternion rotation = Vector3f.YP.rotation(yaw);
        rotation.mul(Vector3f.XP.rotation(tilt));
        rotation.mul(Vector3f.YP.rotation(roll));

        float size = this.getQuadSize(partialTicks);
        int light = this.getLightColor(partialTicks);
        float[][] corners = {
                {-1.0F, -1.0F, this.getU1(), this.getV1()},
                {-1.0F, 1.0F, this.getU1(), this.getV0()},
                {1.0F, 1.0F, this.getU0(), this.getV0()},
                {1.0F, -1.0F, this.getU0(), this.getV1()}};
        for (float[] corner : corners) {
            Vector3f vertex = new Vector3f(corner[0], corner[1], 0.0F);
            vertex.transform(rotation);
            vertex.mul(size);
            vertex.add(cx, cy, cz);
            buffer.vertex(vertex.x(), vertex.y(), vertex.z()).uv(corner[2], corner[3])
                    .color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
        }
    }

    @Override
    public int getLightColor(float partialTicks) {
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
        public Particle createParticle(BasicParticleType type, ClientWorld level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            VibrationParticle particle = new VibrationParticle(level, x, y, z);
            particle.pickSprite(this.sprites);
            return particle;
        }
    }
}
