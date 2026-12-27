package com.theomachy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theomachy.Theomachy;
import com.theomachy.entity.Idol;
import com.theomachy.god.God;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The marble gods in the temples, in their own robes and crowns. */
final class Statues extends EntityRenderer<Idol> {
    private static final ResourceLocation MARBLE = new ResourceLocation(Theomachy.ID, "textures/entity/idol.png");
    private final HumanoidModel<net.minecraft.world.entity.LivingEntity> body;
    private final Cloth[] robes = new Cloth[God.ALL.length];

    Statues(EntityRendererProvider.Context c) {
        super(c);
        this.body = new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER));
    }

    @Override
    public ResourceLocation getTextureLocation(Idol e) {
        return MARBLE;
    }

    @Override
    public void render(Idol e, float yaw, float pt, PoseStack poses, MultiBufferSource to, int light) {
        God g = God.of(e.god());
        if (g == null) {
            return;
        }
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot()));
        float s = e.size() * 0.9375f;
        poses.scale(-s, -s, s);
        poses.translate(0, -1.501f, 0);
        HumanoidModel<?> m = this.body;
        m.setAllVisible(true);
        m.head.setRotation(0.06f, 0, 0);
        m.hat.copyFrom(m.head);
        m.rightArm.setRotation(-0.55f, 0, 0.30f);
        m.leftArm.setRotation(-0.22f, 0, -0.16f);
        m.rightLeg.setRotation(0.03f, 0.05f, 0.02f);
        m.leftLeg.setRotation(-0.16f, -0.06f, -0.03f);
        m.renderToBuffer(poses, to.getBuffer(RenderType.entityCutoutNoCull(MARBLE)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        Costume.draw(g, m, new float[6], poses, to, light, 0b111111);
        Costume.arm(g, m, poses, to, light);
        Cloth c = this.robes[g.ordinal()];
        if (c == null) {
            c = this.robes[g.ordinal()] = new Cloth();
        }
        c.see(m, 0, 0);
        poses.scale(1 / 16f, 1 / 16f, 1 / 16f);
        c.draw(Cloth.of(g), poses, to.getBuffer(RenderType.entityCutoutNoCull(Costume.THINGS)), light, 1);
        poses.popPose();
        super.render(e, yaw, pt, poses, to, light);
    }
}
