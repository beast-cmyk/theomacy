package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theomachy.god.Fx;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** What the younger gods and the Titans bring: giant flowers, rainbows, floods, blizzards, wings, scales, wheels, herds and exploding stars. */
final class Marvels {
    private static final float PI = (float) Math.PI;
    /** Violet to red, from the inside of the bow outwards. */
    private static final int[] BOW = { 0xB44AFF, 0x4A5AFF, 0x2AC4F4, 0x3AE04A, 0xFFE82A, 0xFF8A1A, 0xFF3A2A };

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float red(int c) {
        return (c >> 16 & 255) / 255f;
    }

    private static float green(int c) {
        return (c >> 8 & 255) / 255f;
    }

    private static float blue(int c) {
        return (c & 255) / 255f;
    }

    /** Light that stays behind what's in front of it, unlike light that hangs in the air. */
    private static void behind(Pen g, Pen.Tex t, Vec3 p, float size, float roll, int rgb, float a) {
        g.sprite(t, p.x, p.y, p.z, size, roll, 0, 0, 1, 1, Pen.argb(rgb, a));
    }

    private static boolean own(Entity e) {
        return e != null && e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    // --- a flower as big as a house ------------------------------------------------------------------------------------------

    static final class Flower extends Live {
        private int light;

        Flower(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            this.light = Math.max(LevelRenderer.getLightColor(this.level, BlockPos.containing(this.a.x, this.a.y + 1, this.a.z)), LightTexture.pack(8, 0));
        }

        private float open(float t) {
            float o = smooth((t - 4) / 10);
            return this.m.x() > 0 ? t < this.m.x() ? o : Math.max(0, 1 - (t - this.m.x()) / 3.5f) * o : o * (0.94f + 0.06f * Mth.sin(t * 0.08f));
        }

        @Override
        void tick() {
            if (this.age < 8 || this.age % 7 == 0) {
                double an = this.r.nextDouble() * 6.283;
                add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.LEAF : Bit.PETAL, this.a.x + Math.cos(an) * this.size * 0.6, this.a.y + this.size * 0.4, this.a.z + Math.sin(an) * this.size * 0.6, 50, 0xFFFFFF).go(Math.cos(an) * 0.08, 0.14, Math.sin(an) * 0.08).turn(this.r.nextDouble() * 6, gauss() * 0.1));
            }
            if (this.age % 3 == 0) {
                add(Bit.cell(Bit.GLINT, this.a.x + gauss() * this.size * 0.2, this.a.y + this.size * 0.5, this.a.z + gauss() * this.size * 0.2, 40, this.m.c2()).go(gauss() * 0.02, 0.05, gauss() * 0.02));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            // for whoever is standing in it, it lies flat: otherwise it's all they'd see
            boolean in = cam.distanceTo(this.a.add(0, 1.4, 0)) < this.size * 1.25 + 0.6;
            float t = this.age + pt, k = ease(Math.min(1, t / 11)) * smooth((this.life - t) / 12), s = this.size * k, o = in ? 1 : open(t);
            if (k < 0.02f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y - 0.1, this.a.z - cam.z);
            poses.mulPose(Axis.YP.rotation(this.m.seed() % 7));
            poses.scale(s, s, s);
            Things.mesh("flowerheart", poses, to, this.light, red(this.m.c2()), green(this.m.c2()), blue(this.m.c2()), 1);
            // the green ones underneath, and then three rows of petals, each more upright than the last
            for (int row = 0; row < 4; row++) {
                int n = row == 0 ? 6 : 7 - row;
                float lie = (row == 0 ? 1.45f : 1.34f - row * 0.26f) * o + (row == 0 ? 0.35f * (1 - o) : -0.05f) + (in && row > 0 ? 0.2f + row * 0.24f : 0), big = row == 0 ? 0.8f : 1.12f - row * 0.13f;
                int c = row == 0 ? 0x6E9A44 : Pen.mix(this.m.c1(), 0xFFFFFF, (row - 1) * 0.12f);
                for (int i = 0; i < n; i++) {
                    poses.pushPose();
                    poses.mulPose(Axis.YP.rotation(i * 2 * PI / n + row * 0.45f));
                    poses.translate(0, 0.05 + row * 0.03, 0.16 - row * 0.03);
                    poses.mulPose(Axis.XP.rotation(lie + 0.05f * Mth.sin(t * 0.13f + i * 2 + row)));
                    poses.scale(big, big, big);
                    Things.mesh("bigpetal", poses, to, this.light, red(c), green(c), blue(c), 1);
                    // the light comes through them
                    float lit = LightTexture.sky(this.light) / 15f * (row == 0 ? 0.12f : 0.34f);
                    Things.burning("bigpetal", poses, to, red(c) * lit, green(c) * lit, blue(c) * lit);
                    poses.popPose();
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 12) * smooth((this.life - t) / 12) * open(t);
            g.glow(this.a.x, this.a.y + this.size * 0.4, this.a.z, this.size * 0.9f, this.m.c2(), a * 0.35f);
        }
    }

    // --- a ray out of the sky ------------------------------------------------------------------------------------------------

    static final class Lance extends Live {
        private Vec3 at, was;

        Lance(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.b;
        }

        @Override
        void tick() {
            this.was = this.at;
            Entity e = who();
            if (e != null) {
                Vec3 eye = e.getEyePosition();
                this.at = Fx.chase(this.at, this.level.clip(new ClipContext(eye, eye.add(e.getViewVector(1).scale(100)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation());
            }
            float s = this.size;
            int earth = dust(this.at.x, this.at.y, this.at.z);
            for (int i = 0; i < 6 + s * 2; i++) {
                double an = this.r.nextDouble() * 6.283, d = this.r.nextDouble() * s, v = 0.12 + s * 0.06 * this.r.nextDouble();
                if (i % 3 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, this.at.x + Math.cos(an) * d, this.at.y + 0.3, this.at.z + Math.sin(an) * d, 26).go(Math.cos(an) * v, 0.06, Math.sin(an) * v).big(0.4 + s * 0.22, 0.04).paint(earth, 0.5).turn(an, 0.03);
                    b.dim = 0.9f;
                    add(b);
                } else {
                    Bit b = Bit.cell(i % 3 == 1 ? Bit.SPARK : Bit.GLINT, this.at.x + Math.cos(an) * d, this.at.y + 0.2, this.at.z + Math.sin(an) * d, 14 + this.r.nextInt(16), this.m.c1()).go(Math.cos(an) * v * 1.6, 0.2 + this.r.nextDouble() * 0.3, Math.sin(an) * v * 1.6);
                    b.size *= 1 + s * 0.12f;
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = this.was.lerp(this.at, pt), up = this.a.subtract(p).normalize();
            float t = this.age + pt, a = smooth(t / 5) * smooth((this.life - t) / 7), w = this.size * a * (0.94f + 0.06f * Mth.sin(t * 1.9f)), len = (float) this.a.distanceTo(p);
            Vec3 foot = p.subtract(up.scale(0.4));
            for (int k = 0; k < 4; k++) {
                float wd = w * (k == 0 ? 3.0f : k == 1 ? 1.9f : k == 2 ? 1.2f : 0.7f), v0 = t * (0.10f + k * 0.05f), v1 = v0 + len * 0.03f;
                int c = Pen.argb(k == 0 ? this.m.c2() : k < 3 ? this.m.c1() : 0xFFFFFF, a * (k == 0 ? 0.5f : 0.95f));
                g.strip(Pen.Tex.BEAM, this.a.x, this.a.y, this.a.z, foot.x, foot.y, foot.z, wd * 0.8f, wd, v0, v1, c, c);
            }
            g.glow(p.x, p.y + 0.4, p.z, w * 3.2f, this.m.c1(), a);
            g.glow(p.x, p.y + 0.4, p.z, w * 1.5f, 0xFFFFFF, a);
            g.shine(Pen.Tex.RAYS, p.x, p.y + 0.6, p.z, w * 4.4f, t * 0.05f, Pen.argb(this.m.c1(), a * 0.6f));
            for (int i = 0; i < 2; i++) {
                float q = (t * 0.06f + i * 0.5f) % 1;
                Forces.flat(g, Pen.Tex.GLOW, p.x, p.y + 0.12 + i * 0.03, p.z, this.size * (1.4f + q * 2.6f), t * 0.02f, Pen.argb(this.m.c1(), a * (1 - q) * 0.7f));
            }
        }
    }

    // --- rainbows ------------------------------------------------------------------------------------------------------------

    static final class Rainbow extends Live {
        private static final int N = 56;

        Rainbow(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 on(double k) {
            return this.a.lerp(this.b, k).add(0, Math.sin(k * Math.PI) * this.m.x() / 10.0, 0);
        }

        @Override
        void tick() {
            for (int i = 0; i < 4; i++) {
                double k = this.r.nextDouble() * Math.min(1, this.age / 14.0);
                Vec3 p = on(k);
                Bit b = Bit.cell(Bit.GLINT, p.x + gauss() * this.size * 0.4, p.y + gauss() * this.size * 0.4, p.z + gauss() * this.size * 0.4, 30, BOW[this.r.nextInt(7)]).go(0, 0.02, 0);
                b.size *= 0.8f + this.size * 0.12f;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, far = ease(Math.min(1, t / 16)), on = smooth((this.life - t) / 22);
            Vec3 way = this.b.subtract(this.a);
            Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
            Vec3[] p = new Vec3[N + 1], n = new Vec3[N + 1];
            for (int i = 0; i <= N; i++) {
                double k = (double) i / N;
                p[i] = on(k);
                Vec3 d = on(Math.min(1, k + 0.01)).subtract(on(Math.max(0, k - 0.01))).normalize(), o = side.cross(d).normalize();
                n[i] = o.y < 0 ? o.scale(-1) : o;
            }
            for (int i = 0; i < N; i++) {
                float k0 = (float) i / N, k1 = (float) (i + 1) / N;
                if (k0 > far) {
                    break;
                }
                float a0 = on * smooth(Math.min(k0, 1 - k0) * 14) * smooth((far - k0) * 12 + (far >= 1 ? 1 : 0)), a1 = on * smooth(Math.min(k1, 1 - k1) * 14) * smooth((far - k1) * 12 + (far >= 1 ? 1 : 0));
                for (int c = 0; c < 7; c++) {
                    double o0 = (c / 7.0 - 0.5) * this.size, o1 = ((c + 1) / 7.0 - 0.5) * this.size;
                    int next = BOW[Math.min(6, c + 1)], mine = c == 0 ? BOW[0] : Pen.mix(BOW[c - 1], BOW[c], 0.5f), after = Pen.mix(BOW[c], next, 0.5f);
                    for (int layer = 0; layer < 2; layer++) {
                        // one lot of paint and one of light, so that it shows against a bright sky as well as a dark one
                        Pen.Tex tex = layer == 0 ? Pen.Tex.NIGHT : Pen.Tex.LIGHT;
                        float f = layer == 0 ? 0.52f : 0.24f, e0 = c == 0 ? 0 : 1, e1 = c == 6 ? 0 : 1;
                        g.quad(tex, p[i].x + n[i].x * o0, p[i].y + n[i].y * o0, p[i].z + n[i].z * o0, 0.5f, 0.5f, Pen.argb(mine, a0 * f * e0), p[i].x + n[i].x * o1, p[i].y + n[i].y * o1, p[i].z + n[i].z * o1, 0.5f, 0.5f, Pen.argb(after, a0 * f * e1), p[i + 1].x + n[i + 1].x * o1,
                                p[i + 1].y + n[i + 1].y * o1, p[i + 1].z + n[i + 1].z * o1, 0.5f, 0.5f, Pen.argb(after, a1 * f * e1), p[i + 1].x + n[i + 1].x * o0, p[i + 1].y + n[i + 1].y * o0, p[i + 1].z + n[i + 1].z * o0, 0.5f, 0.5f, Pen.argb(mine, a1 * f * e0));
                    }
                }
            }
        }
    }

    // --- a flood -------------------------------------------------------------------------------------------------------------

    static final class Flood extends Live {
        private static final int RINGS = 20, SIDES = 44;
        private float lit = 1;
        private final boolean mist;

        Flood(FxMsg m, ClientLevel l) {
            super(m, l);
            this.mist = m.x() == 1;
        }

        private float high(float t) {
            float up = Math.min(60, this.life * 0.35f), down = Math.min(50, this.life * 0.3f);
            return (float) this.b.y * smooth(t / up) * smooth((this.life - t) / down);
        }

        /** How deep it is at this part of the way out. */
        private float shape(float q) {
            return 1 - smooth((q - 0.80f) / 0.20f);
        }

        private double level(double x, double z, float q, float t, float h) {
            double w = this.mist ? 0.35 : 0.28 + this.b.y * 0.035;
            return this.a.y + h * shape(q) + (Math.sin(x * 0.21 + t * 0.11) + Math.sin(z * 0.27 - t * 0.09) + Math.sin((x + z) * 0.13 + t * 0.06)) * w * 0.4 * Math.min(1, h) * shape(q) - 0.05;
        }

        @Override
        void tick() {
            if (this.age % 10 == 0) {
                this.lit = Math.max(0.3f, lit(this.a.x, this.a.y + this.b.y + 3, this.a.z));
            }
            float h = high(this.age);
            for (int i = 0; i < (this.mist ? 9 : 14); i++) {
                double an = this.r.nextDouble() * 6.283, q = this.mist ? Math.sqrt(this.r.nextDouble()) * 0.95 : i % 2 == 0 ? rnd(0.84, 0.97) : Math.sqrt(this.r.nextDouble()) * 0.9, d = q * this.size, x = this.a.x + Math.cos(an) * d, z = this.a.z + Math.sin(an) * d, y = level(x, z, (float) q, this.age, h);
                if (this.mist) {
                    Bit b = new Bit(Bit.Look.SMOKE, x, y + rnd(-1, 0.8), z, 50).big(1.6 + this.size * 0.05, 0.03).paint(this.m.c2(), 0.34).go(-Math.sin(an) * 0.05, 0.01, Math.cos(an) * 0.05).turn(an, 0.01);
                    b.fadeIn = 0.4f;
                    b.dim = Math.max(0.55f, this.lit);
                    add(b);
                } else if (i % 2 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, x, y + 0.3, z, 18).big(0.8 + this.b.y * 0.12, 0.05).paint(Pen.mix(this.m.c2(), 0xFFFFFF, 0.6f), 0.5).go(Math.cos(an) * 0.12, 0.08, Math.sin(an) * 0.12).turn(an, 0.03);
                    b.dim = this.lit;
                    add(b);
                } else {
                    Bit b = Bit.cell(i % 4 == 1 ? Bit.SPLASH : Bit.DROP, x, y + 0.1, z, 20, Pen.mix(this.m.c2(), 0xFFFFFF, 0.5f)).go(gauss() * 0.06, 0.24, gauss() * 0.06);
                    b.dim = this.lit;
                    b.size *= 1.4f;
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, h = high(t);
            if (h < 0.03f) {
                return;
            }
            float near = Math.min(1, h);
            int deep = Pen.dim(this.m.c1(), this.mist ? Math.max(0.6f, this.lit) : this.lit), pale = Pen.dim(this.m.c2(), this.mist ? Math.max(0.6f, this.lit) : this.lit);
            for (int layer = 0; layer < 2; layer++) {
                Pen.Tex tex = this.mist ? Pen.Tex.MIST : layer == 0 ? Pen.Tex.WATER : Pen.Tex.FOAM;
                double lift = layer * (this.mist ? 0.7 : 0.05);
                for (int j = 0; j < RINGS; j++) {
                    float q0 = ring(j), q1 = ring(j + 1);
                    for (int i = 0; i < SIDES; i++) {
                        double p = i * Math.PI * 2 / SIDES, q = (i + 1) * Math.PI * 2 / SIDES;
                        corner(p, q0, t, h, lift, layer, deep, pale, near, 0);
                        corner(p, q1, t, h, lift, layer, deep, pale, near, 1);
                        corner(q, q1, t, h, lift, layer, deep, pale, near, 2);
                        corner(q, q0, t, h, lift, layer, deep, pale, near, 3);
                        double[] a = this.k[0], b = this.k[1], c = this.k[2], d = this.k[3];
                        g.quad(tex, a[0], a[1], a[2], (float) a[3], (float) a[4], this.kc[0], b[0], b[1], b[2], (float) b[3], (float) b[4], this.kc[1], c[0], c[1], c[2], (float) c[3], (float) c[4], this.kc[2], d[0], d[1], d[2], (float) d[3], (float) d[4], this.kc[3]);
                    }
                }
            }
            // and if you're in it, that's all you can see
            double dx = g.cx - this.a.x, dz = g.cz - this.a.z;
            float q = (float) (Math.sqrt(dx * dx + dz * dz) / this.size);
            if (q < 1) {
                double under = level(g.cx, g.cz, q, t, h) - g.cy;
                if (under > 0 && g.cy > this.a.y - 3) {
                    g.sprite(Pen.Tex.NIGHT, g.cx + g.fx * 0.4, g.cy + g.fy * 0.4, g.cz + g.fz * 0.4, 1.2f, 0, 0.45f, 0.45f, 0.55f, 0.55f, Pen.argb(deep, (this.mist ? 0.42f : 0.5f) * (float) Math.min(1, under * 2)));
                }
            }
        }

        private final double[][] k = new double[4][5];
        private final int[] kc = new int[4];

        private static float ring(int j) {
            return (float) Math.pow((float) j / RINGS, 0.8);
        }

        private void corner(double an, float q, float t, float h, double lift, int layer, int deep, int pale, float near, int n) {
            double x = this.a.x + Math.cos(an) * q * this.size, z = this.a.z + Math.sin(an) * q * this.size;
            float edge = smooth((q - 0.72f) / 0.2f), al = near * smooth((1.02f - q) * 9);
            this.k[n][0] = x;
            this.k[n][1] = level(x, z, q, t, h) + lift;
            this.k[n][2] = z;
            double s = this.mist ? 0.035 : 0.07, turn = t * (this.mist ? 0.002 : 0.004) * (layer == 0 ? 1 : -0.7), co = Math.cos(turn), si = Math.sin(turn), rx = x - this.a.x, rz = z - this.a.z;
            this.k[n][3] = (rx * co - rz * si) * s + t * 0.002;
            this.k[n][4] = (rx * si + rz * co) * s - t * 0.003 + (this.k[n][1] - this.a.y) * 0.05;
            this.kc[n] = this.mist ? Pen.argb(layer == 0 ? deep : pale, al * 0.8f) : layer == 0 ? Pen.argb(Pen.mix(deep, pale, edge * 0.6f), al * 0.88f) : Pen.argb(Pen.mix(pale, 0xFFFFFF, 0.5f), al * (0.18f + edge * 0.75f));
        }
    }

    // --- an exploding star ---------------------------------------------------------------------------------------------------

    static final class Nova extends Live {
        Nova(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            int go = this.m.x();
            if (this.age < go) {
                float k = this.age / (float) go;
                for (int i = 0; i < 6 + k * 16; i++) {
                    // everything near is drawn in
                    Vec3 d = dir().scale(this.size * rnd(0.3, 0.7));
                    Bit b = Bit.cell(i % 4 == 0 ? Bit.CRUMB : Bit.GLINT, this.a.x + d.x, this.a.y + d.y, this.a.z + d.z, 18, i % 4 == 0 ? 0xA89C88 : this.m.c1()).go(-d.x * 0.05, -d.y * 0.05, -d.z * 0.05).air(0, 1.0);
                    b.hits = false;
                    b.size *= 1.5f;
                    add(b);
                }
            } else if (this.age < go + 5) {
                for (int i = 0; i < 80; i++) {
                    Vec3 d = dir();
                    double v = this.size * rnd(0.03, 0.075);
                    Bit b = i % 3 == 0 ? new Bit(Bit.Look.FIRE, this.a.x + d.x * 3, this.a.y + d.y * 3, this.a.z + d.z * 3, 34).big(this.size * 0.07, 0.06) : Bit.cell(i % 3 == 1 ? Bit.SPARK : Bit.EMBER, this.a.x + d.x * 3, this.a.y + d.y * 3, this.a.z + d.z * 3, 50, i % 3 == 1 ? this.m.c1() : 0xFFFFFF);
                    b.hits = false;
                    b.size *= i % 3 == 0 ? 1 : 3;
                    add(b.go(d.x * v, d.y * v, d.z * v).air(0, 0.95).turn(this.r.nextDouble() * 6, 0.05));
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, go = this.m.x();
            Vec3 c = this.a;
            if (t < go) {
                // it shrinks as it gets heavier
                float k = t / go, s = this.size * (0.035f + 0.11f * smooth(k * 1.6f) * (1 - 0.72f * smooth((k - 0.72f) / 0.28f))) * (1 + 0.05f * Mth.sin(t * (0.4f + k)));
                Forces.ball(g, Pen.Tex.SUN, c, s, 28, 16, t * 0.01f, 2, (n, v) -> Pen.argb(Pen.mix(this.m.c2(), 0xFFFFFF, 0.5f + 0.5f * k), 1));
                Forces.ball(g, Pen.Tex.LIGHT, c, s * 1.02f, 28, 16, 0.5f, 0, (n, v) -> Pen.argb(this.m.c1(), 0.6f));
                g.glow(c.x, c.y, c.z, s * 4.4f, this.m.c1(), 0.9f);
                g.glow(c.x, c.y, c.z, s * 11, this.m.c2(), 0.45f);
                g.shine(Pen.Tex.RAYS, c.x, c.y, c.z, s * (6 + 7 * k), t * 0.02f, Pen.argb(this.m.c1(), 0.35f + 0.5f * k));
                g.shine(Pen.Tex.FLARE, c.x, c.y, c.z, s * (4 + 10 * k * k), 0.3f, Pen.argb(0xFFFFFF, k));
                return;
            }
            float k = (t - go) / Math.max(1, this.life - go), r = this.size * (0.12f + 0.88f * ease(Math.min(1, k * 1.25f))), a = (float) Math.pow(1 - k, 1.5);
            Forces.ball(g, Pen.Tex.SUN, c, r, 40, 22, t * 0.004f, 2, (n, v) -> Pen.argb(this.m.c1(), a * 0.75f));
            Forces.ball(g, Pen.Tex.MIST_LIGHT, c, r * 0.94f, 40, 22, -t * 0.006f, 2.4f, (n, v) -> Pen.argb(this.m.c2(), a * 0.9f));
            Forces.ball(g, Pen.Tex.LIGHT, c, r * 1.01f, 40, 22, 0.5f, 0, (n, v) -> Pen.argb(this.m.c1(), a * (0.25f + 0.75f * (float) Math.pow(1 - Math.min(1, Math.abs(n)), 2))));
            // and what's left in the middle
            float in = this.size * 0.22f * (1 - k);
            g.glow(c.x, c.y, c.z, in * 5, 0xFFFFFF, a);
            g.glow(c.x, c.y, c.z, r * 1.5f, this.m.c2(), a * 0.7f);
            g.shine(Pen.Tex.RAYS, c.x, c.y, c.z, r * 1.7f, t * 0.01f, Pen.argb(this.m.c1(), a * 0.8f));
            // a ring thrown out flat
            float q = r * 1.5f;
            for (int i = 0; i < 64; i++) {
                double p = i * Math.PI / 32, o = (i + 1) * Math.PI / 32;
                int hot = Pen.argb(this.m.c1(), a), no = Pen.argb(this.m.c2(), 0);
                g.quad(Pen.Tex.LIGHT, c.x + Math.cos(p) * q, c.y, c.z + Math.sin(p) * q, 0.5f, 0.5f, hot, c.x + Math.cos(p) * q * 0.72, c.y, c.z + Math.sin(p) * q * 0.72, 0.5f, 0.5f, no, c.x + Math.cos(o) * q * 0.72, c.y, c.z + Math.sin(o) * q * 0.72, 0.5f, 0.5f, no, c.x + Math.cos(o) * q, c.y,
                        c.z + Math.sin(o) * q, 0.5f, 0.5f, hot);
            }
        }
    }

    // --- a blizzard ----------------------------------------------------------------------------------------------------------

    static final class Snow extends Live {
        Snow(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        /** A storm of any other colour is sand, or dust, or leaves. */
        private boolean cold() {
            return (this.m.c1() & 255) >= (this.m.c1() >> 16 & 255);
        }

        @Override
        void tick() {
            Entity e = who();
            Vec3 c = e != null ? e.position() : this.a, you = Minecraft.getInstance().player == null ? c : Minecraft.getInstance().player.getEyePosition();
            float on = Math.min(1, this.age / 16f) * Math.min(1, (this.life - this.age) / 24f);
            boolean here = you.distanceTo(c) < this.size + 12;
            int n = (int) (62 * on);
            for (int i = 0; i < n; i++) {
                // mostly round whoever is looking, because that's where it can be seen
                Vec3 p = here && i % 3 != 0 ? you.add(gauss() * 9 - this.b.x * 9, rnd(-3, 8), gauss() * 9 - this.b.z * 9) : c.add(gauss() * this.size * 0.45, rnd(0, 13), gauss() * this.size * 0.45);
                double dx = p.x - c.x, dz = p.z - c.z;
                if (dx * dx + dz * dz > this.size * this.size) {
                    continue;
                }
                double k = rnd(0.7, 1.4);
                if (i % 9 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, p.x, p.y - 1.5, p.z, 24).big(1.8 + this.r.nextDouble() * 2, 0.04).paint(this.m.c1(), 0.22).go(this.b.x * k * 0.8, this.b.y * 0.4, this.b.z * k * 0.8).turn(this.r.nextDouble() * 6, 0.02).air(0, 1);
                    b.fadeIn = 0.35f;
                    b.hits = false;
                    b.dim = Math.max(0.5f, lit(p.x, p.y, p.z));
                    add(b);
                } else {
                    Bit b = Bit.cell(cold() ? Bit.SNOW : Bit.CRUMB, p.x, p.y, p.z, 22, cold() ? 0xFFFFFF : this.m.c1()).go(this.b.x * k, this.b.y * k - 0.05, this.b.z * k).air(0, 1).turn(this.r.nextDouble() * 6, gauss() * 0.2);
                    b.size *= (float) rnd(0.7, 1.7);
                    add(b);
                }
            }
        }
    }

    // --- wings ---------------------------------------------------------------------------------------------------------------

    static final class Wings extends Live {
        private final float yaw;

        Wings(FxMsg m, ClientLevel l) {
            super(m, l);
            this.yaw = (float) Math.atan2(this.b.x, this.b.z);
        }

        /** Up slowly, and down all at once. */
        private float beat(float t) {
            float p = (t % this.m.x()) / this.m.x();
            return p < 0.5f ? Mth.lerp(smooth(p / 0.5f), -0.45f, 0.75f) : p < 0.66f ? Mth.lerp(smooth((p - 0.5f) / 0.16f), 0.75f, -0.6f) : Mth.lerp(smooth((p - 0.66f) / 0.34f), -0.6f, -0.45f);
        }

        private float big(float t) {
            return this.size * 0.72f * ease(Math.min(1, t / 26)) * smooth((this.life - t) / 20);
        }

        @Override
        void tick() {
            float s = big(this.age);
            Vec3 side = new Vec3(Math.cos(this.yaw), 0, -Math.sin(this.yaw));
            for (int i = 0; i < 5; i++) {
                double x = rnd(-1, 1) * s * 1.6, y = Math.abs(x) * 0.3;
                add(Bit.cell(i == 0 ? Bit.DOVE : Bit.GLINT, this.a.x + side.x * x, this.a.y + y, this.a.z + side.z * x, 60, i == 0 ? 0xFFF0C8 : this.m.c1()).go(gauss() * 0.04, -0.06, gauss() * 0.04).big(i == 0 ? 0.7 : 0.3, 0));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = big(t), f = beat(t);
            if (s < 0.05f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            poses.mulPose(Axis.YP.rotation(this.yaw));
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                poses.scale(s * i * 1.35f, s, s);
                poses.translate(0.05, 0, 0);
                poses.mulPose(Axis.ZP.rotation(f));
                poses.mulPose(Axis.YP.rotation(-0.25f));
                Things.mesh("greatwing", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
                Things.burning("greatwing", poses, to, 0.34f, 0.26f, 0.10f);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 20) * smooth((this.life - t) / 20), s = big(t);
            g.glow(this.a.x, this.a.y, this.a.z, s * 1.1f, this.m.c1(), a * 0.9f);
            g.glow(this.a.x, this.a.y, this.a.z, s * 3, this.m.c2(), a * 0.5f);
            g.shine(Pen.Tex.RAYS, this.a.x, this.a.y, this.a.z, s * 2.2f, t * 0.006f, Pen.argb(this.m.c1(), a * 0.55f));
        }
    }

    // --- scales --------------------------------------------------------------------------------------------------------------

    static final class Scales extends Live {
        Scales(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private float tilt(float t) {
            float k = Math.min(1, t / this.m.x());
            return Mth.sin(t * 0.09f) * 0.20f * (1 - k) + 0.40f * smooth((k - 0.55f) / 0.45f) + 0.02f * Mth.sin(t * 0.13f);
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size * ease(Math.min(1, t / 24)) * smooth((this.life - t) / 16), a = tilt(t);
            if (s < 0.05f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            poses.mulPose(Axis.YP.rotation((float) Math.atan2(cam.x - this.a.x, cam.z - this.a.z)));
            poses.scale(s, s, s);
            int full = LightTexture.FULL_BRIGHT;
            Things.mesh("balancepost", poses, to, full, 1, 1, 1, 1);
            poses.pushPose();
            poses.mulPose(Axis.ZP.rotation(a));
            Things.mesh("balancebeam", poses, to, full, 1, 1, 1, 1);
            poses.popPose();
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                poses.translate(Mth.cos(a) * i, Mth.sin(a) * i, 0);
                poses.mulPose(Axis.ZP.rotation(0.06f * Mth.sin(t * 0.08f + i)));
                Things.mesh("balancepan", poses, to, full, 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 24) * smooth((this.life - t) / 16);
            behind(g, Pen.Tex.GLOW, this.a, this.size * 1.9f, 0, this.m.c1(), a * 0.45f);
            behind(g, Pen.Tex.RAYS, this.a, this.size * 2.4f, t * 0.004f, this.m.c1(), a * 0.4f);
        }
    }

    // --- the wheel of fortune ------------------------------------------------------------------------------------------------

    static final class Fortune extends Live {
        private final float yaw;

        Fortune(FxMsg m, ClientLevel l) {
            super(m, l);
            this.yaw = (float) Math.atan2(this.b.x, this.b.z);
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size * ease(Math.min(1, t / 14)) * smooth((this.life - t) / 14);
            if (s < 0.05f) {
                return;
            }
            float k = Math.min(1, t / 80), left = (float) Math.pow(1 - k, 2.4);
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            poses.mulPose(Axis.YP.rotation(this.yaw));
            poses.scale(s, s, s);
            int full = LightTexture.FULL_BRIGHT;
            Things.mesh("fortunepin", poses, to, full, 1, 1, 1, 1);
            poses.mulPose(Axis.ZP.rotation(this.m.x() * PI / 4 - left * PI * 2 * 7));
            Things.mesh("fortune", poses, to, full, 1, 1, 1, 1);
            Things.burning("fortune", poses, to, 0.42f, 0.42f, 0.42f);
        }

        @Override
        void tick() {
            if (this.age % 2 == 0) {
                double an = this.r.nextDouble() * 6.283;
                Vec3 side = new Vec3(Math.cos(this.yaw), 0, -Math.sin(this.yaw)), p = this.a.add(side.scale(Math.cos(an) * this.size)).add(0, Math.sin(an) * this.size, 0);
                add(Bit.cell(Bit.GLINT, p.x, p.y, p.z, 40, this.m.c1()).go(gauss() * 0.06, gauss() * 0.06, gauss() * 0.06).big(0.34, 0));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 14) * smooth((this.life - t) / 14);
            Vec3 p = this.a.add(this.a.subtract(g.cx, g.cy, g.cz).normalize().scale(this.size * 0.4));
            behind(g, Pen.Tex.GLOW, p, this.size * 2.1f, 0, this.m.c1(), a * 0.7f);
            behind(g, Pen.Tex.RAYS, p, this.size * 2.7f, t * 0.01f, this.m.c1(), a * 0.8f);
        }
    }

    // --- a herd --------------------------------------------------------------------------------------------------------------

    static final class Herd extends Live {
        private final double[][] each;
        private final Vec3 way, side;

        Herd(FxMsg m, ClientLevel l) {
            super(m, l);
            this.way = this.b.normalize();
            this.side = new Vec3(-this.way.z, 0, this.way.x);
            this.each = new double[Math.min(16, m.x())][];
            for (int i = 0; i < this.each.length; i++) {
                // across, how far behind, how fast its legs go, where it is up and down
                int row = i / 4;
                this.each[i] = new double[] { ((i % 4) - 1.5) * 1.5 * this.size + gauss() * 0.3, -row * 3.2 * this.size + gauss() * 0.7, 0.5 + this.r.nextDouble() * 0.12, Double.NaN, Double.NaN };
            }
        }

        private Vec3 at(double[] e, float t) {
            return this.a.add(this.b.scale(t / this.life)).add(this.side.scale(e[0])).add(this.way.scale(e[1]));
        }

        @Override
        void tick() {
            for (double[] e : this.each) {
                Vec3 p = at(e, this.age + 1);
                double y = top(p.x, Double.isNaN(e[3]) ? this.a.y + 2 : e[3] + 1, p.z);
                e[4] = e[3];
                e[3] = Double.isNaN(e[3]) ? Double.isNaN(y) ? this.a.y : y : Double.isNaN(y) ? e[3] - 0.2 : e[3] + Mth.clamp(y - e[3], -0.4, 0.6);
                e[4] = Double.isNaN(e[4]) ? e[3] : e[4];
                if (this.r.nextInt(2) == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, p.x + gauss() * 0.4, e[3] + 0.2, p.z + gauss() * 0.4, 24).go(this.way.x * 0.05, 0.05, this.way.z * 0.05).big(0.5 * this.size, 0.05).paint(dust(p.x, e[3], p.z), 0.45).turn(this.r.nextDouble() * 6, 0.03);
                    b.dim = Math.max(0.35f, lit(p.x, e[3] + 1, p.z));
                    add(b);
                }
                if (this.r.nextInt(3) == 0) {
                    add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.LEAF : Bit.GLINT, p.x, e[3] + this.size * rnd(0.6, 2), p.z, 34, this.m.c1()).go(-this.way.x * 0.1, 0.05, -this.way.z * 0.1));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = smooth(t / 6) * smooth((this.life - t) / 7), s = this.size * k;
            if (k < 0.03f) {
                return;
            }
            int c1 = this.m.c1(), light = LightTexture.pack(12, 15);
            float r = red(c1) * 0.8f, g = green(c1) * 0.8f, b = blue(c1) * 0.8f, gr = red(this.m.c2()) * 0.42f, gg = green(this.m.c2()) * 0.42f, gb = blue(this.m.c2()) * 0.42f;
            for (double[] e : this.each) {
                if (Double.isNaN(e[3])) {
                    continue;
                }
                Vec3 p = at(e, t);
                float ph = (float) (t * e[2] + e[0] * 2);
                poses.pushPose();
                poses.translate(p.x - cam.x, Mth.lerp(pt, e[4], e[3]) - cam.y, p.z - cam.z);
                poses.mulPose(Axis.YP.rotation((float) Math.atan2(this.way.x, this.way.z)));
                poses.scale(s, s, s);
                poses.translate(0, 0.10 + 0.16 * Mth.sin(ph + 0.6f), 0);
                poses.mulPose(Axis.XP.rotation(-0.12f * Mth.sin(ph)));
                for (String part : new String[] { "horse", "antlers" }) {
                    Things.mesh(part, poses, to, light, r, g, b, 1);
                    Things.burning(part, poses, to, gr, gg, gb);
                }
                for (int l = 0; l < 4; l++) {
                    boolean front = l < 2;
                    float q = ph + (front ? 0 : 2.5f) + (l % 2) * 0.55f, thigh = (front ? -0.35f : 0.15f) + 0.85f * Mth.sin(q), knee = (front ? 1 : 0.9f) * Math.max(0, Mth.cos(q)) * 1.25f + 0.1f;
                    poses.pushPose();
                    poses.translate(l % 2 == 0 ? 0.16 : -0.16, 1.08, front ? 0.46 : -0.58);
                    poses.mulPose(Axis.XP.rotation(thigh));
                    Things.mesh("horseleg", poses, to, light, r, g, b, 1);
                    Things.burning("horseleg", poses, to, gr, gg, gb);
                    poses.translate(0, -0.5, 0);
                    poses.mulPose(Axis.XP.rotation(front ? knee : knee * 0.9f));
                    Things.mesh("horseshin", poses, to, light, r, g, b, 1);
                    Things.burning("horseshin", poses, to, gr, gg, gb);
                    poses.popPose();
                }
                poses.popPose();
            }
        }
    }

    // --- a ball of water round someone ---------------------------------------------------------------------------------------

    static final class Bubble extends Live {
        private float lit = 1;

        Bubble(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 mid(float pt) {
            Entity e = who();
            return e == null ? this.a.add(0, this.size * 0.6, 0) : e.getPosition(pt).add(0, e.getBbHeight() * 0.5, 0);
        }

        @Override
        void tick() {
            Vec3 c = mid(0);
            this.lit = Math.max(0.35f, lit(c.x, c.y, c.z));
            for (int i = 0; i < 3; i++) {
                Vec3 d = dir().scale(this.size * 0.7);
                Bit b = Bit.cell(Bit.GLINT, c.x + d.x, c.y + d.y * 0.6 - this.size * 0.3, c.z + d.z, 16, 0xE0FFFF).go(0, 0.07, 0);
                b.hits = false;
                b.size *= 0.7f;
                add(b);
            }
            if (this.age % 2 == 0) {
                Vec3 d = dir().scale(this.size);
                add(Bit.cell(Bit.DROP, c.x + d.x, c.y - Math.abs(d.y), c.z + d.z, 24, this.m.c2()));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 c = mid(pt);
            float t = this.age + pt, on = smooth(t / 8) * smooth((this.life - t) / 3), s = this.size * (0.3f + 0.7f * ease(Math.min(1, t / 8))) * (1 + 0.03f * Mth.sin(t * 0.35f));
            int deep = Pen.dim(this.m.c1(), this.lit), pale = Pen.dim(this.m.c2(), this.lit);
            Forces.ball(g, Pen.Tex.WATER, c, s, 24, 14, t * 0.006f, 1.2f, (n, v) -> Pen.argb(Pen.mix(pale, deep, Math.min(1, Math.abs(n) * 1.2f)), on * (0.42f + 0.4f * (1 - Math.min(1, Math.abs(n))))));
            Forces.ball(g, Pen.Tex.FOAM, c, s * 1.01f, 24, 14, -t * 0.008f, 1.4f, (n, v) -> Pen.argb(pale, on * 0.5f * (1 - Math.min(1, Math.abs(n)))));
            // where the light catches it
            g.glow(c.x - g.lx * s * 0.4 + g.ux * s * 0.5, c.y + g.uy * s * 0.5, c.z - g.lz * s * 0.4 + g.uz * s * 0.5, s * 0.5f, 0xFFFFFF, on * 0.5f * this.lit);
        }
    }

    // --- an eclipse ----------------------------------------------------------------------------------------------------------

    /** The moon goes in front of the sun, and stays there. */
    static final class Eclipse extends Live {
        private final Vec3 side, face;

        Eclipse(FxMsg m, ClientLevel l) {
            super(m, l);
            this.face = this.b.normalize();
            this.side = new Vec3(-this.face.z, 0.0001, this.face.x).normalize();
        }

        private float over(float t) {
            return 1 - smooth(t / 46);
        }

        private float on(float t) {
            return smooth(t / 12) * smooth((this.life - t) / 24);
        }

        private Vec3 sun(double x, double y, double z) {
            // straight behind it, for whoever is looking
            return this.a.add(this.a.subtract(x, y, z).normalize().scale(this.size * 1.25));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size * on(t);
            if (s < 0.05f) {
                return;
            }
            Vec3 p = this.a.add(this.side.scale(over(t) * this.size * 2.4)).add(0, over(t) * this.size * 0.5, 0);
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.scale(s, s, s);
            Things.mesh("moon", poses, to, LightTexture.FULL_BRIGHT, 0.015f, 0.015f, 0.03f, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, on = on(t), s = this.size, hid = 1 - over(t);
            Vec3 c = sun(g.cx, g.cy, g.cz);
            Forces.ball(g, Pen.Tex.SUN, c, s * 1.12f * on, 30, 18, t * 0.004f, 1.6f, (n, v) -> Pen.argb(0xFFF4DC, on));
            // the crown that can only be seen when the sun can't
            behind(g, Pen.Tex.GLOW, c, s * 2.9f, 0, 0xFFFFFF, on * (0.35f + 0.6f * hid));
            behind(g, Pen.Tex.GLOW, c, s * 1.9f, 0, this.m.c1(), on * hid);
            behind(g, Pen.Tex.GLOW, c, s * 6, 0, this.m.c2(), on * 0.6f);
            for (int i = 0; i < 3; i++) {
                behind(g, Pen.Tex.RAYS, c, s * (3.1f + i * 0.9f), t * 0.002f * (i % 2 == 0 ? 1 : -1) + i, i == 0 ? 0xFFFFFF : this.m.c1(), on * hid * 0.7f);
            }
            // one last bead of light at the rim
            Vec3 b = this.a.add(this.side.scale(-s * 0.93)).add(0, s * 0.36, 0);
            float bead = hid * (0.6f + 0.4f * Mth.sin(t * 0.21f)) * on;
            g.shine(Pen.Tex.FLARE, b.x, b.y, b.z, s * 1.9f, 0.2f, Pen.argb(0xFFFFFF, bead));
            g.glow(b.x, b.y, b.z, s * 0.6f, 0xFFFFFF, bead);
        }
    }

    private Marvels() {
    }
}
