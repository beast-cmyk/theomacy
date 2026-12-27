package com.theomachy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.theomachy.Theomachy;
import com.theomachy.entity.Worshipper;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Those who live by the temples, in linen and wool, who go down on their knees when their god walks by. */
final class People extends HumanoidMobRenderer<Worshipper, PlayerModel<Worshipper>> {
    private static final ResourceLocation[] LOOKS = new ResourceLocation[Worshipper.LOOKS];
    private static final Cloth.Wear[] ROBES = new Cloth.Wear[Worshipper.LOOKS];

    static {
        int[] linen = { 0xF4EEDC, 0xE8D8B0, 0xF0E4D8, 0xD8C49A, 0xFFF8EC, 0xE4E0D0, 0xF0D8C0, 0xDCD0B8 }, wool = { 0x8E3B2E, 0x4A6A8A, 0x7A8A4A, 0x6A4A6A, 0xB8863A, 0x3E6A64, 0xA86048, 0x54506A };
        float[] long_ = { 7.5f, 11.4f, 8, 11.4f, 7, 11.2f, 8.5f, 11.5f };
        for (int i = 0; i < LOOKS.length; i++) {
            LOOKS[i] = new ResourceLocation(Theomachy.ID, "textures/entity/worshipper_" + i + ".png");
            ROBES[i] = new Cloth.Wear(i, new Cloth.Cut(long_[i], 1.4f, linen[i], Cloth.LINEN, i % 3 == 0 ? 0 : i % 3 == 1 ? 2 : 1, wool[i] | 0x202020), i % 2 == 0 ? new Cloth.Cut(13, 1.1f, wool[i], Cloth.WOOL, -1, 0xFFFFFF) : null);
        }
    }

    People(EntityRendererProvider.Context c) {
        super(c, new Kneeling(c.bakeLayer(ModelLayers.PLAYER)), 0.45f);
        addLayer(new Robe(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Worshipper w) {
        return LOOKS[Math.floorMod(w.look(), LOOKS.length)];
    }

    @Override
    protected void scale(Worshipper w, PoseStack poses, float pt) {
        float s = 0.9375f - Math.floorMod(w.getId() * 7, 5) * 0.008f;
        poses.scale(s, s, s);
        // the knees are on the ground
        poses.translate(0, down(w, pt) * 0.36f, 0);
    }

    static float down(Worshipper w, float pt) {
        float d = Mth.lerp(pt, w.downO, w.down);
        return d * d * (3 - 2 * d);
    }

    private static final class Kneeling extends PlayerModel<Worshipper> {
        Kneeling(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(Worshipper w, float swing, float much, float age, float yaw, float pitch) {
            this.body.z = 0;
            super.setupAnim(w, swing, much, age, yaw, pitch);
            float d = down(w, net.minecraft.client.Minecraft.getInstance().getFrameTime());
            if (d > 0.01f) {
                // the trunk leans, the shins go back along the ground, the arms go up and come down again
                float bow = 0.30f + 0.26f * Mth.sin(age * 0.07f + w.getId()), up = 0.5f + 0.5f * Mth.sin(age * 0.07f + w.getId() + 2.4f);
                for (ModelPart p : new ModelPart[] { this.rightLeg, this.leftLeg }) {
                    p.xRot = Mth.lerp(d, p.xRot, 1.32f);
                    p.y = Mth.lerp(d, 12, 11.4f);
                    p.z = Mth.lerp(d, 0.1f, 1);
                    p.zRot = 0;
                }
                this.body.xRot = Mth.lerp(d, this.body.xRot, bow);
                float fz = -Mth.sin(bow) * 12 * d, fy = (12 - Mth.cos(bow) * 12) * d;
                this.body.z = fz;
                this.body.y = fy;
                this.head.z = fz;
                this.head.y = fy;
                this.head.xRot = Mth.lerp(d, this.head.xRot, 0.5f - up * 0.7f);
                for (ModelPart p : new ModelPart[] { this.rightArm, this.leftArm }) {
                    p.z = fz;
                    p.y = 2 + fy;
                    p.xRot = Mth.lerp(d, p.xRot, -0.9f - up * 1.3f);
                }
                this.rightArm.zRot = Mth.lerp(d, this.rightArm.zRot, 0.16f + up * 0.24f);
                this.leftArm.zRot = Mth.lerp(d, this.leftArm.zRot, -0.16f - up * 0.24f);
                this.hat.copyFrom(this.head);
                this.jacket.copyFrom(this.body);
                this.leftSleeve.copyFrom(this.leftArm);
                this.rightSleeve.copyFrom(this.rightArm);
                this.leftPants.copyFrom(this.leftLeg);
                this.rightPants.copyFrom(this.rightLeg);
            } else {
                this.rightLeg.z = this.leftLeg.z = 0.1f;
                this.head.z = 0;
            }
        }
    }

    private static final class Robe extends RenderLayer<Worshipper, PlayerModel<Worshipper>> {
        Robe(RenderLayerParent<Worshipper, PlayerModel<Worshipper>> on) {
            super(on);
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource to, int light, Worshipper w, float swing, float much, float pt, float age, float yaw, float pitch) {
            if (w.isInvisible()) {
                return;
            }
            Cloth.Wear r = ROBES[Math.floorMod(w.look(), ROBES.length)];
            Cloth c = Cloth.of(w);
            Cloth.tick(w, r);
            c.see(getParentModel(), 0, 0);
            poses.pushPose();
            poses.scale(1 / 16f, 1 / 16f, 1 / 16f);
            c.draw(r, poses, to.getBuffer(RenderType.entityCutoutNoCull(Costume.THINGS)), light, pt);
            poses.popPose();
        }
    }
}
