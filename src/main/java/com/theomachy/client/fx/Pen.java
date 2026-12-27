package com.theomachy.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.theomachy.Theomachy;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Arrays;

/**
 * Collects everything see-through or glowing that a frame has in it, then draws it in the right order: surfaces, then sprites from
 * the furthest to the nearest, then light, which can go in any order because it only adds.
 */
public final class Pen {
    /** Pictures: the first ones are laid over what's behind them, the rest are added to it as light. */
    public enum Tex {
        CRACK(false), WATER(false), FOAM(false), MIST(false), DUST(false), SPRITES(false), NIGHT(false), GLOW(true), FLARE(true), RAYS(true), BEAM(true), BOLT(true), RING(true), SLASH(true), SUN(true), CRACK_GLOW(true), LIGHT(true), MIST_LIGHT(true);

        final boolean light;
        final ResourceLocation file;

        Tex(boolean light) {
            this.light = light;
            String n = name().toLowerCase(java.util.Locale.ROOT);
            this.file = new ResourceLocation(Theomachy.ID, "textures/fx/" + (n.equals("light") || n.equals("night") ? "glow" : n.equals("mist_light") ? "mist" : n) + ".png");
        }
    }

    private static final int STEP = 24; // four corners of x y z u v colour
    private static final Tex[] TEX = Tex.values();
    private final float[][] quads = new float[TEX.length][STEP * 256];
    private final int[] size = new int[TEX.length];
    private long[] order = new long[1024];

    public double cx, cy, cz;
    // the camera's own directions
    public float lx, ly, lz, ux, uy, uz, fx, fy, fz;

    void begin(Camera c) {
        Arrays.fill(this.size, 0);
        Vec3 p = c.getPosition();
        this.cx = p.x;
        this.cy = p.y;
        this.cz = p.z;
        this.lx = c.getLeftVector().x();
        this.ly = c.getLeftVector().y();
        this.lz = c.getLeftVector().z();
        this.ux = c.getUpVector().x();
        this.uy = c.getUpVector().y();
        this.uz = c.getUpVector().z();
        this.fx = c.getLookVector().x();
        this.fy = c.getLookVector().y();
        this.fz = c.getLookVector().z();
    }

    static int argb(int rgb, float a) {
        return (int) (Math.max(0, Math.min(1, a)) * 255) << 24 | rgb & 0xffffff;
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }

    static int dim(int c, float f) {
        return mix(0, c, f);
    }

    private float[] room(Tex t) {
        float[] q = this.quads[t.ordinal()];
        int n = this.size[t.ordinal()];
        if (n + STEP > q.length) {
            this.quads[t.ordinal()] = q = Arrays.copyOf(q, q.length * 2);
        }
        this.size[t.ordinal()] = n + STEP;
        return q;
    }

    private void put(float[] q, int i, double x, double y, double z, float u, float v, int c) {
        q[i] = (float) (x - this.cx);
        q[i + 1] = (float) (y - this.cy);
        q[i + 2] = (float) (z - this.cz);
        q[i + 3] = u;
        q[i + 4] = v;
        q[i + 5] = Float.intBitsToFloat(c);
    }

    /** Any four corners, going round, each with its place in the picture and its colour. */
    public void quad(Tex t, double x0, double y0, double z0, float u0, float v0, int c0, double x1, double y1, double z1, float u1, float v1, int c1, double x2, double y2, double z2, float u2, float v2, int c2, double x3, double y3, double z3, float u3,
            float v3, int c3) {
        float[] q = room(t);
        int i = this.size[t.ordinal()] - STEP;
        put(q, i, x0, y0, z0, u0, v0, c0);
        put(q, i + 6, x1, y1, z1, u1, v1, c1);
        put(q, i + 12, x2, y2, z2, u2, v2, c2);
        put(q, i + 18, x3, y3, z3, u3, v3, c3);
    }

    /** A picture that always faces the camera. */
    public void sprite(Tex t, double x, double y, double z, float size, float roll, float u0, float v0, float u1, float v1, int c) {
        float co = (float) Math.cos(roll) * size, si = (float) Math.sin(roll) * size;
        float ax = -this.lx * co + this.ux * si, ay = -this.ly * co + this.uy * si, az = -this.lz * co + this.uz * si, bx = this.lx * si + this.ux * co, by = this.ly * si + this.uy * co, bz = this.lz * si + this.uz * co;
        quad(t, x - ax + bx, y - ay + by, z - az + bz, u0, v0, c, x - ax - bx, y - ay - by, z - az - bz, u0, v1, c, x + ax - bx, y + ay - by, z + az - bz, u1, v1, c, x + ax + bx, y + ay + by, z + az + bz, u1, v0, c);
    }

    public void glow(double x, double y, double z, float size, int rgb, float a) {
        shine(Tex.GLOW, x, y, z, size, 0, argb(rgb, a));
    }

    /** Light that hangs in the air: brought towards the camera, and made smaller to match, so that the ground doesn't cut a straight line across it. */
    public void shine(Tex t, double x, double y, double z, float size, float roll, int c) {
        double dx = this.cx - x, dy = this.cy - y, dz = this.cz - z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double k = d < 0.2 ? 0 : Math.min(size * 0.9, d * 0.6) / d;
        sprite(t, x + dx * k, y + dy * k, z + dz * k, (float) (size * (1 - k)), roll, 0, 0, 1, 1, c);
    }

    /** A strip from one place to another, turned to face the camera, w0 wide at the start and w1 at the end. */
    public void strip(Tex t, double ax, double ay, double az, double bx, double by, double bz, float w0, float w1, float v0, float v1, int c0, int c1) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, mx = (ax + bx) * 0.5 - this.cx, my = (ay + by) * 0.5 - this.cy, mz = (az + bz) * 0.5 - this.cz;
        double sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx, l = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (l < 1.0E-7) {
            return;
        }
        sx /= l;
        sy /= l;
        sz /= l;
        quad(t, ax + sx * w0, ay + sy * w0, az + sz * w0, 0, v0, c0, ax - sx * w0, ay - sy * w0, az - sz * w0, 1, v0, c0, bx - sx * w1, by - sy * w1, bz - sz * w1, 1, v1, c1, bx + sx * w1, by + sy * w1, bz + sz * w1, 0, v1, c1);
    }

    /** A strip through many places, turned to face the camera all the way and joined at every bend. It narrows to thin of its width by the end. */
    public void ribbon(Tex t, Vec3[] p, int step, float w, float thin, float v0, float dv, int rgb, float a) {
        double px = 0, py = 0, pz = 0, qx = 0, qy = 0, qz = 0;
        int last = p.length - 1;
        boolean first = true;
        float v = v0;
        for (int i = 0; i <= last; i = i == last ? last + 1 : Math.min(last, i + step)) {
            Vec3 c = p[i], b = p[Math.max(0, i - step)], n = p[Math.min(last, i + step)];
            double dx = n.x - b.x, dy = n.y - b.y, dz = n.z - b.z, mx = c.x - this.cx, my = c.y - this.cy, mz = c.z - this.cz;
            double sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx, l = Math.sqrt(sx * sx + sy * sy + sz * sz);
            double k = l < 1.0E-7 ? 0 : w * (1 - (1 - thin) * i / last) / l;
            double ax = c.x + sx * k, ay = c.y + sy * k, az = c.z + sz * k, ex = c.x - sx * k, ey = c.y - sy * k, ez = c.z - sz * k;
            if (!first) {
                int k0 = argb(rgb, a * Math.min(1, thin + 1.4f * (last - Math.max(0, i - step)) / last)), k1 = argb(rgb, a * Math.min(1, thin + 1.4f * (last - i) / last));
                quad(t, px, py, pz, 0, v, k0, qx, qy, qz, 1, v, k0, ex, ey, ez, 1, v + dv, k1, ax, ay, az, 0, v + dv, k1);
                v += dv;
            }
            first = false;
            px = ax;
            py = ay;
            pz = az;
            qx = ex;
            qy = ey;
            qz = ez;
        }
    }

    void draw(Matrix4f m) {
        boolean any = false;
        for (int n : this.size) {
            any |= n > 0;
        }
        if (!any) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        for (Tex t : TEX) {
            int n = this.size[t.ordinal()];
            if (n == 0) {
                continue;
            }
            if (t == Tex.MIST_LIGHT) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            } else if (t.light) {
                // light on light gets whiter but never burns out to one flat colour, even over grass at noon
                RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
            } else {
                RenderSystem.defaultBlendFunc();
            }
            RenderSystem.setShaderTexture(0, t.file);
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float[] q = this.quads[t.ordinal()];
            if (t.light) {
                for (int i = 0; i < n; i += STEP) {
                    corners(b, m, q, i, t != Tex.MIST_LIGHT);
                }
            } else {
                int k = n / STEP;
                if (this.order.length < k) {
                    this.order = new long[k * 2];
                }
                for (int i = 0; i < k; i++) {
                    int j = i * STEP;
                    float x = q[j] + q[j + 12], y = q[j + 1] + q[j + 13], z = q[j + 2] + q[j + 14];
                    // furthest first
                    this.order[i] = (long) (0x7fffffff - (int) Math.min(2.0E9f, (x * x + y * y + z * z) * 256)) << 32 | i;
                }
                Arrays.sort(this.order, 0, k);
                for (int i = 0; i < k; i++) {
                    corners(b, m, q, (int) this.order[i] * STEP, false);
                }
            }
            BufferUploader.drawWithShader(b.end());
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void corners(BufferBuilder b, Matrix4f m, float[] q, int i, boolean burn) {
        for (int k = i; k < i + STEP; k += 6) {
            int c = Float.floatToRawIntBits(q[k + 5]);
            if (burn) {
                int a = c >>> 24;
                b.vertex(m, q[k], q[k + 1], q[k + 2]).uv(q[k + 3], q[k + 4]).color((c >> 16 & 255) * a / 255, (c >> 8 & 255) * a / 255, (c & 255) * a / 255, 255).endVertex();
                continue;
            }
            b.vertex(m, q[k], q[k + 1], q[k + 2]).uv(q[k + 3], q[k + 4]).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
        }
    }
}
