package com.theomachy.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.theomachy.Theomachy;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The light over Olympus, and the dark under everything. */
final class Skies {
    private static final ResourceLocation FLARE = new ResourceLocation(Theomachy.ID, "textures/fx/flare.png"), RAYS = new ResourceLocation(Theomachy.ID, "textures/fx/rays.png"), MIST = new ResourceLocation(Theomachy.ID, "textures/fx/mist.png");

    /** A clear morning that never ends, above the clouds. */
    static final class Olympus extends DimensionSpecialEffects {
        Olympus() {
            super(Float.NaN, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float day) {
            return new Vec3(1.0, 0.92, 0.80);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public float[] getSunriseColor(float time, float pt) {
            return null;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float pt, PoseStack poses, Camera cam, Matrix4f proj, boolean foggy, Runnable fog) {
            fog.run();
            float t = ticks + pt;
            // deep blue overhead, gold where it meets the clouds, and the clouds go on below
            dome(poses, new int[] { 0x2E6FC4, 0x5A9BDC, 0xA8CDEA, 0xFFE9C4, 0xFFF4E0, 0xF4E8DC, 0xDCD4DC }, new float[] { 90, 46, 20, 4, -4, -22, -90 });
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(770, 1, 1, 0);
            Vec3 sun = new Vec3(0.62, 0.52, 0.58).normalize();
            quad(poses, RAYS, sun, 62, t * 0.0011f, 1, 0.86f, 0.58f, 0.34f);
            quad(poses, RAYS, sun, 44, -t * 0.0017f, 1, 0.9f, 0.7f, 0.36f);
            quad(poses, FLARE, sun, 36, 0, 1, 0.93f, 0.78f, 1);
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            return true;
        }
    }

    /** No sky at all: a roof somewhere up in the mist, and far lights that might be stars and aren't. */
    static final class Underworld extends DimensionSpecialEffects {
        Underworld() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float day) {
            return new Vec3(0.055, 0.115, 0.115);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return true;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float pt, PoseStack poses, Camera cam, Matrix4f proj, boolean foggy, Runnable fog) {
            dome(poses, new int[] { 0x04080A, 0x071013, 0x0C1C1E, 0x16342F, 0x0E1D1D, 0x05090B }, new float[] { 90, 50, 18, 2, -14, -90 });
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(770, 1, 1, 0);
            float t = ticks + pt;
            for (int i = 0; i < 9; i++) {
                double a = i * 0.698 + t * 0.00006 * (i % 2 == 0 ? 1 : -1);
                quad(poses, MIST, new Vec3(Math.cos(a), 0.10 + 0.05 * Math.sin(i * 2.1), Math.sin(a)).normalize(), 58, i, 0.20f, 0.72f, 0.60f, 0.10f + 0.04f * Mth.sin(t * 0.013f + i));
            }
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            return true;
        }
    }

    private static void dome(PoseStack poses, int[] colour, float[] at) {
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableCull();
        Matrix4f m = poses.last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int n = 32;
        for (int r = 0; r < at.length - 1; r++) {
            for (int i = 0; i < n; i++) {
                point(b, m, i, n, at[r], colour[r]);
                point(b, m, i, n, at[r + 1], colour[r + 1]);
                point(b, m, i + 1, n, at[r + 1], colour[r + 1]);
                point(b, m, i + 1, n, at[r], colour[r]);
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
    }

    private static void point(BufferBuilder b, Matrix4f m, int i, int n, float up, int c) {
        float a = i * Mth.TWO_PI / n, u = up * Mth.DEG_TO_RAD, d = 100;
        b.vertex(m, Mth.cos(a) * Mth.cos(u) * d, Mth.sin(u) * d, Mth.sin(a) * Mth.cos(u) * d).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).endVertex();
    }

    private static void quad(PoseStack poses, ResourceLocation tex, Vec3 at, float size, float turn, float r, float g, float b, float a) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShaderColor(r, g, b, a);
        RenderSystem.disableCull();
        Vec3 x = at.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(at).normalize();
        float c = Mth.cos(turn) * size, s = Mth.sin(turn) * size;
        Vec3 p = x.scale(c).add(y.scale(s)), q = y.scale(c).subtract(x.scale(s)), o = at.scale(95);
        Matrix4f m = poses.last().pose();
        BufferBuilder v = Tesselator.getInstance().getBuilder();
        v.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        corner(v, m, o.subtract(p).subtract(q), 0, 1);
        corner(v, m, o.add(p).subtract(q), 1, 1);
        corner(v, m, o.add(p).add(q), 1, 0);
        corner(v, m, o.subtract(p).add(q), 0, 0);
        BufferUploader.drawWithShader(v.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableCull();
    }

    private static void corner(BufferBuilder b, Matrix4f m, Vec3 p, float u, float v) {
        b.vertex(m, (float) p.x, (float) p.y, (float) p.z).uv(u, v).endVertex();
    }

    private Skies() {
    }
}
