package org.ffp.hbm1201machine.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.ffp.hbm1201machine.client.render.PanelObj;
import org.ffp.hbm1201machine.common.init.ModSounds;

/**
 * Old {@code ParticleSpentCasing}: the casing model with a brass tint, gravity, ground bounces,
 * a slow tumble, a thin smoke trail and a plink on hard landings. Two cases are ported:
 * the Arty's 16-inch {@code Straight} case and Jeremy's 240mm {@code Bottleneck} case.
 */
public class CasingParticle extends Particle {

    /** Model group, scale and brass tint of one old {@code SpentCasing} preset. */
    public enum Variant {
        /** Old {@code SIXTEEN_INCH_CASE}: scale (15, 15, 10) at dScale 0.05, 0xD89128. */
        INCH16("Straight", 0.75F, 0.5F, 0.847F, 0.569F, 0.157F),
        /** Old {@code CASINNG240MM}: scale 7.5, COLOR_CASE_BRASS 0xEBC35E. */
        INCH240("Bottleneck", 0.375F, 0.375F, 0.922F, 0.765F, 0.369F);

        final String group;
        final float scaleXZ;
        final float scaleLength;
        final float tintR;
        final float tintG;
        final float tintB;

        Variant(String group, float scaleXZ, float scaleLength,
                float tintR, float tintG, float tintB) {
            this.group = group;
            this.scaleXZ = scaleXZ;
            this.scaleLength = scaleLength;
            this.tintR = tintR;
            this.tintG = tintG;
            this.tintB = tintB;
        }
    }

    private static final ResourceLocation MODEL = new ResourceLocation(
        "hbm1201machine", "models/effect/casings.obj");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "hbm1201machine", "textures/particle/casings.png");
    private static final int MAX_AGE = 300;

    public static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textureManager) {
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.setShader(GameRenderer::getRendertypeEntityCutoutShader);
            RenderSystem.setShaderTexture(0, TEXTURE);
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
        }
    };

    private final Variant variant;
    private final float spinYaw;
    private final float spinPitch;
    private float rotYaw;
    private float rotPitch;
    private boolean grounded;

    protected CasingParticle(net.minecraft.client.multiplayer.ClientLevel level,
                             double x, double y, double z,
                             double vx, double vy, double vz, Variant variant) {
        super(level, x, y, z);
        this.variant = variant;
        this.lifetime = MAX_AGE;
        this.gravity = 0.04F;
        this.hasPhysics = false;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.spinYaw = (float) (this.random.nextGaussian() * 120.0D);
        this.spinPitch = (float) (this.random.nextGaussian() * 120.0D);
        this.rotYaw = this.random.nextFloat() * 360.0F;
        this.rotPitch = this.random.nextFloat() * 360.0F;
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    @Override
    public void tick() {
        if (++this.age >= this.lifetime) {
            this.remove();
            return;
        }
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        double nx = this.x + this.xd;
        double ny = this.y + this.yd;
        double nz = this.z + this.zd;

        if (!this.grounded) {
            this.yd -= 0.04D;
            BlockPos below = BlockPos.containing(nx, ny - 0.2D, nz);
            BlockState state = this.level.getBlockState(below);
            if (state.isSolidRender(this.level, below) && this.yd < 0.0D) {
                double impactYd = this.yd;
                ny = below.getY() + 1.05D;
                if (Math.abs(this.yd) < 0.06D) {
                    this.grounded = true;
                    this.yd = 0.0D;
                    this.xd = 0.0D;
                    this.zd = 0.0D;
                    this.rotPitch = (float) Math.round(this.rotPitch / 90.0F) * 90.0F;
                } else {
                    // Old ParticleSpentCasing: a hard vertical hit plays the casing plink.
                    if (Math.abs(impactYd) >= 0.2D) {
                        this.level.playLocalSound(nx, below.getY() + 1.0D, nz,
                            ModSounds.WEAPON_CASING_SMALL.get(), SoundSource.PLAYERS, 0.5F,
                            0.9F + this.random.nextFloat() * 0.3F, false);
                    }
                    this.yd = -this.yd * 0.4D;
                    this.xd *= 0.6D;
                    this.zd *= 0.6D;
                    this.spinRoll();
                }
            }
        }

        this.setPos(nx, ny, nz);
        if (!this.grounded) {
            this.rotYaw += this.spinYaw * 0.05F;
            this.rotPitch += this.spinPitch * 0.05F;
            // Old smoke nodes: a thin white trail while the casing is still in the air.
            if (this.age < 80 && this.age % 5 == 0) {
                this.level.addParticle(ParticleTypes.SMOKE, this.x, this.y, this.z,
                    this.random.nextGaussian() * 0.005D, 0.01D,
                    this.random.nextGaussian() * 0.005D);
            }
        }
    }

    private void spinRoll() {
        this.rotPitch += this.random.nextGaussian() * 30.0F;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        PanelObj model = PanelObj.get(MODEL);
        if (model.isEmpty()) return;
        Vec3 cam = camera.getPosition();
        double px = Mth.lerp(partialTick, this.xo, this.x) - cam.x;
        double py = Mth.lerp(partialTick, this.yo, this.y) - cam.y;
        double pz = Mth.lerp(partialTick, this.zo, this.z) - cam.z;
        PoseStack pose = new PoseStack();
        pose.translate(px, py, pz);
        pose.mulPose(Axis.YP.rotationDegrees(this.rotYaw));
        pose.mulPose(Axis.ZP.rotationDegrees(this.rotPitch));
        pose.scale(this.variant.scaleXZ, this.variant.scaleXZ, this.variant.scaleLength);
        model.renderShaded(this.variant.group, pose, buffer, this.getLightColor(partialTick),
            OverlayTexture.NO_OVERLAY, this.variant.tintR, this.variant.tintG,
            this.variant.tintB);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return RENDER_TYPE;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final Variant variant;

        public Provider(SpriteSet sprites, Variant variant) {
            this.variant = variant;
        }

        @Override
        public Particle createParticle(SimpleParticleType type,
                                       net.minecraft.client.multiplayer.ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new CasingParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.variant);
        }
    }
}
