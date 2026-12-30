package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theomachy.client.Smalls;
import com.theomachy.god.Fx;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the powers of those hardly anybody remembers look like: bees, a jar, beasts made of stars, the right moment, ribs, laughter, worlds, and things falling over. */
final class Forgotten {
    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static boolean own(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        return e != null && e == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    private static void yaw(PoseStack poses, Vec3 d) {
        poses.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
    }

    /** How brightly something solid is lit here. */
    private static int light(Live l, Vec3 p, int least) {
        return LightTexture.pack(4, Math.max(least, (int) (l.lit(p.x, p.y, p.z) * 15)));
    }

    /** One of the small pictures, facing whoever looks. flip turns it to look the other way. */
    private static void cell(Pen g, int cell, double x, double y, double z, float size, float roll, boolean flip, int c) {
        Bit.Look l = Bit.Look.CELL;
        float u0 = (l.x + cell % 8 * 64 + 0.5f) / 2048f, v0 = (l.y + cell / 8 * 64 + 0.5f) / 3072f, u1 = u0 + 63 / 2048f, v1 = v0 + 63 / 3072f;
        g.sprite(Pen.Tex.SPRITES, x, y, z, size, roll, flip ? u1 : u0, v0, flip ? u0 : u1, v1, c);
    }

    /** A patch of any colour, dark ones too, with no edge to it. */
    private static void soft(Pen g, double x, double y, double z, float size, int c) {
        cell(g, 24, x, y, z, size, 0, false, c);
    }

    /** The same, lying on the ground. */
    private static void stain(Pen g, double x, double y, double z, double s, int c) {
        Bit.Look l = Bit.Look.CELL;
        float u0 = (l.x + 0.5f) / 2048f, v0 = (l.y + 3 * 64 + 0.5f) / 3072f, u1 = u0 + 63 / 2048f, v1 = v0 + 63 / 3072f;
        g.quad(Pen.Tex.SPRITES, x - s, y, z - s, u0, v0, c, x - s, y, z + s, u0, v1, c, x + s, y, z + s, u1, v1, c, x + s, y, z - s, u1, v0, c);
    }

    private static Vec3[] ring(double x, double y, double z, double r, int n) {
        Vec3[] p = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            p[i] = new Vec3(x + Math.cos(a) * r, y, z + Math.sin(a) * r);
        }
        return p;
    }

    /** A ring that faces whoever is looking. */
    private static void circle(Pen g, Vec3 at, double r, float w, int rgb, float a) {
        Vec3[] p = new Vec3[49];
        for (int i = 0; i < p.length; i++) {
            double q = i * Math.PI / 24, co = Math.cos(q) * r, si = Math.sin(q) * r;
            p[i] = at.add(g.lx * co + g.ux * si, g.ly * co + g.uy * si, g.lz * co + g.uz * si);
        }
        g.ribbon(Pen.Tex.BEAM, p, 1, w, 1, 0, 0.1f, rgb, a);
    }

    // --- bees, and what's worse ----------------------------------------------------------------------------------------------

    static final class Swarm extends Live {
        private final boolean locusts;
        private final int n, fly;
        private final Vec3[] been = new Vec3[14];
        private Vec3 now, was;
        private final float[] k;
        private float lit = 1;

        Swarm(FxMsg m, ClientLevel l) {
            super(m, l);
            this.locusts = m.c2() == 1;
            this.n = Math.min(this.locusts ? 420 : 70, (int) (this.locusts ? 60 * this.size : 36 * this.size));
            this.fly = Mth.clamp((int) (this.a.distanceTo(this.b) / (this.locusts ? 1.2 : 1.1)), this.locusts ? 6 : 4, this.locusts ? 45 : 50);
            this.now = this.was = this.a;
            java.util.Arrays.fill(this.been, this.a);
            this.k = new float[this.n * 6];
            for (int i = 0; i < this.k.length; i++) {
                this.k[i] = this.r.nextFloat();
            }
        }

        @Override
        void tick() {
            Entity e = who();
            if (this.m.x() != 0 && (e == null || !e.isAlive()) && this.age > 2) {
                this.life = Math.min(this.life, this.age + 8);
            }
            Vec3 goal = e != null ? e.position().add(0, e.getBbHeight() * 0.6, 0) : this.b;
            this.was = this.now;
            int left = this.fly - this.age;
            this.now = left > 1 ? this.now.add(goal.subtract(this.now).scale(1.0 / left)).add(0, 0.25 * Math.sin(this.age * 0.5), 0) : this.now.lerp(goal, 0.45);
            System.arraycopy(this.been, 0, this.been, 1, this.been.length - 1);
            this.been[0] = this.now;
            this.lit = lit(this.now.x, this.now.y + 0.5, this.now.z);
            if (this.locusts && this.age % 2 == 0) {
                // so many of them that they're a kind of smoke
                Vec3 q = this.now.add(gauss() * this.size * 0.55, gauss() * this.size * 0.22, gauss() * this.size * 0.55);
                Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 40).go(gauss() * 0.05, 0.01, gauss() * 0.05).big(1.7, 0.03).paint(0x4A4A22, 0.24).turn(this.r.nextDouble() * 6, 0.03);
                b.dim = Math.max(0.35f, this.lit);
                add(b);
                add(Bit.cell(Bit.LEAF, q.x, q.y, q.z, 34, 0xC8C88A).go(gauss() * 0.06, 0.05, gauss() * 0.06).turn(this.r.nextDouble() * 6, gauss() * 0.2));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = Math.min(1, t / 4) * Mth.clamp((this.life - t) / 8, 0, 1), dim = Math.max(0.42f, this.lit);
            boolean mine = own(who());
            for (int i = 0; i < this.n; i++) {
                int j = i * 6;
                float lag = this.k[j] * 11, f = lag - (int) lag;
                int o = (int) lag;
                Vec3 c0 = this.been[o], c1 = this.been[o + 1];
                double cx = Mth.lerp(f, c0.x, c1.x) + (this.now.x - this.was.x) * (pt - 1), cy = Mth.lerp(f, c0.y, c1.y) + (this.now.y - this.was.y) * (pt - 1), cz = Mth.lerp(f, c0.z, c1.z) + (this.now.z - this.was.z) * (pt - 1);
                // each has its own way of getting nowhere
                double w1 = 0.12 + this.k[j + 1] * 0.20, w2 = 0.10 + this.k[j + 2] * 0.22, p1 = this.k[j + 3] * 6.28, p2 = this.k[j + 4] * 6.28, far = this.size * (0.45 + 0.75 * this.k[j + 5]);
                double jx = 0.16 * Math.sin(t * 0.9 + p1 * 5), jy = 0.13 * Math.sin(t * 1.1 + p2 * 5);
                double x = cx + Math.cos(t * w1 + p1) * far + jx, y = cy + Math.sin(t * w2 + p2) * far * (this.locusts ? 0.42 : 0.8) + jy, z = cz + Math.sin(t * w1 * 1.13 + p1) * far + 0.12 * Math.cos(t * 0.8 + p2);
                double vx = -Math.sin(t * w1 + p1) * w1 * far + (this.now.x - this.was.x), vz = Math.cos(t * w1 * 1.13 + p1) * w1 * far + (this.now.z - this.was.z);
                if (mine && (x - g.cx) * (x - g.cx) + (y - g.cy) * (y - g.cy) + (z - g.cz) * (z - g.cz) < 1) {
                    continue;
                }
                boolean left = vx * g.lx + vz * g.lz > 0;
                float s = (this.locusts ? 0.23f : 0.145f) * (0.8f + 0.4f * this.k[j + 2]);
                int c = Pen.argb(Pen.dim(0xFFFFFF, dim * (0.82f + 0.18f * this.k[j + 1])), a);
                cell(g, (this.locusts ? 18 : 16) + ((int) (t * 1.7f) + i) % 2, x, y, z, s, (float) (0.35 * Math.sin(t * 0.31 + p2)), left, c);
            }
            if (!this.locusts) {
                g.glow(this.now.x, this.now.y, this.now.z, this.size * 1.7f, this.m.c1(), a * 0.16f);
            }
        }
    }

    static final class Queen extends Live {
        private final int when;
        private float lit = 1;

        Queen(FxMsg m, ClientLevel l) {
            super(m, l);
            this.when = m.x();
        }

        private Vec3 on(float t) {
            Vec3 f = this.b.subtract(this.a).multiply(1, 0, 1).normalize(), over = this.b.add(f.scale(4.6)).add(0, 8.4, 0), up = this.a.subtract(f.scale(30)).add(0, 26, 0), away = this.b.add(f.scale(46)).add(0, 40, 0);
            Vec3 bob = new Vec3(0.35 * Math.sin(t * 0.13), 0.5 * Math.sin(t * 0.21), 0.35 * Math.cos(t * 0.11));
            if (t < 26) {
                return up.lerp(this.a, ease(t / 26)).add(bob);
            }
            if (t < this.when - 5) {
                return this.a.lerp(over.add(0, 4, 0), smooth((t - 26) / (this.when - 31))).add(bob.scale(0.6));
            }
            if (t < this.when + 12) {
                // down, all at once
                return over.add(0, 4, 0).lerp(over, Mth.clamp((t - this.when + 5) / 5, 0, 1)).add(0, t > this.when ? 0.2 * Math.sin((t - this.when) * 2.2) * Math.exp(-(t - this.when) * 0.3) : 0, 0);
            }
            return over.lerp(away, smooth((t - this.when - 12) / (this.life - this.when - 12)));
        }

        @Override
        void tick() {
            Vec3 p = on(this.age);
            this.lit = lit(p.x, p.y, p.z);
            double y = top(p.x, p.y - 6, p.z);
            if (!Double.isNaN(y)) {
                for (int i = 0; i < 5; i++) {
                    double an = this.r.nextDouble() * 6.28;
                    Bit b = new Bit(Bit.Look.SMOKE, p.x + Math.cos(an) * 3, y + 0.3, p.z + Math.sin(an) * 3, 24).go(Math.cos(an) * 0.36, 0.05, Math.sin(an) * 0.36).big(0.7, 0.07).paint(dust(p.x, y, p.z), 0.35);
                    b.dim = Math.max(0.35f, this.lit);
                    add(b);
                }
            }
            for (int i = 0; i < 2; i++) {
                add(Bit.cell(Bit.GLINT, p.x + gauss() * 2, p.y + gauss() * 1.6, p.z + gauss() * 2, 30, this.m.c1()));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = 3.3f * this.size, sting = smooth((t - this.when + 16) / 14) * (1 - smooth((t - this.when - 10) / 12));
            Vec3 p = on(t), f = this.b.subtract(this.a).multiply(1, 0, 1), v = on(t + 1).subtract(on(Math.max(0, t - 1)));
            int light = LightTexture.pack(5, Math.max(6, (int) (this.lit * 15)));
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            yaw(poses, f);
            poses.mulPose(Axis.XP.rotation((float) Mth.clamp(-v.y * 0.25, -0.5, 0.5) - 0.55f * sting));
            poses.scale(s, s, s);
            Things.mesh("beebody", poses, to, light, 1, 1, 1, 1);
            // the tail goes under her when she means it
            poses.pushPose();
            poses.translate(0, 0, -0.25);
            poses.mulPose(Axis.XP.rotation(0.12f * Mth.sin(t * 0.23f) - 0.12f - 1.05f * sting));
            poses.translate(0, 0, 0.25);
            Things.mesh("beetail", poses, to, light, 1, 1, 1, 1);
            poses.translate(0, -0.37, -2.24);
            poses.mulPose(Axis.XP.rotation(1.34f));
            float out = 0.45f + 0.85f * sting;
            poses.scale(1.3f, out, 1.3f);
            Things.mesh("beesting", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
            poses.popPose();
            for (int e = -1; e <= 1; e += 2) {
                for (int i = 0; i < 3; i++) {
                    poses.pushPose();
                    poses.translate(e * 0.20, -0.24, 0.36 - i * 0.26);
                    poses.scale(e, 1, 1);
                    poses.mulPose(Axis.YP.rotation((i - 1) * 0.45f));
                    poses.mulPose(Axis.ZP.rotation(-0.25f + 0.10f * Mth.sin(t * 0.3f + i * 2 + e) - 0.35f * sting));
                    Things.mesh("beeleg", poses, to, light, 1, 1, 1, 1);
                    poses.popPose();
                }
                // too fast to be in one place
                for (int i = 0; i < 3; i++) {
                    poses.pushPose();
                    poses.translate(e * 0.22, 0.40, 0.12);
                    poses.scale(e, 1, 1);
                    poses.mulPose(Axis.ZP.rotation(-0.35f + 0.55f * i + 0.12f * Mth.sin(t * 2.4f + i)));
                    poses.mulPose(Axis.YP.rotation(0.25f));
                    Things.mesh("beewing", poses, to, LightTexture.FULL_BRIGHT, 0.9f, 0.95f, 1, 0.34f);
                    poses.popPose();
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = on(this.age + pt);
            g.glow(p.x, p.y, p.z, 8 * this.size, this.m.c1(), 0.28f);
        }
    }

    static final class Honey extends Live {
        private static final int RAYS = 34, ROWS = 6;
        private final double[][] y = new double[ROWS + 1][RAYS + 1];
        private final float[] edge = new float[RAYS + 1];
        private float lit = 1;

        Honey(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            double s1 = this.r.nextDouble() * 6, s2 = this.r.nextDouble() * 6;
            for (int i = 0; i <= RAYS; i++) {
                double an = i % RAYS * Math.PI * 2 / RAYS;
                this.edge[i] = (float) (0.93 + 0.08 * Math.sin(an * 3 + s1) + 0.06 * Math.sin(an * 5 + s2) + 0.03 * Math.sin(an * 11 + s1));
                for (int j = 0; j <= ROWS; j++) {
                    double q = this.size * this.edge[i] * j / ROWS, t = top(this.a.x + Math.cos(an) * q, this.a.y + 1, this.a.z + Math.sin(an) * q);
                    this.y[j][i] = Double.isNaN(t) ? this.a.y : Mth.clamp(t, this.a.y - 2, this.a.y + 2);
                }
            }
        }

        @Override
        void tick() {
            this.lit = lit(this.a.x, this.a.y + 1, this.a.z);
            if (this.age < this.m.x() + 30) {
                for (int i = 0; i < 3; i++) {
                    Bit b = Bit.cell(Bit.DROP, this.a.x + gauss() * 0.5, this.a.y + this.r.nextDouble() * this.b.y, this.a.z + gauss() * 0.5, 24, 0xFFB428);
                    b.dim = Math.max(0.5f, this.lit);
                    add(b.go(0, -0.2, 0));
                }
            }
            if (this.age > this.m.x() && this.r.nextInt(3) == 0) {
                double an = this.r.nextDouble() * 6.28, q = this.r.nextDouble() * this.size * 0.8;
                add(Bit.cell(Bit.GLINT, this.a.x + Math.cos(an) * q, this.a.y + 0.25, this.a.z + Math.sin(an) * q, 26, 0xFFE8A0));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, on = this.m.x(), end = Mth.clamp((this.life - t) / 18, 0, 1), lit = Math.max(0.40f, this.lit);
            // what comes down: thick, and in no hurry
            float down = Math.min(1, t / on), stop = Mth.clamp((t - on - 34) / 22, 0, 1);
            if (stop < 1) {
                double y0 = this.a.y + this.b.y * (1 - stop), y1 = this.a.y + this.b.y * (1 - down * down);
                int n = 12;
                for (int pass = 0; pass < 2; pass++) {
                    for (int i = 0; i < n; i++) {
                        float u = i / (float) n, w = (i + 1) / (float) n;
                        double p = Mth.lerp(u, y0, y1), q = Mth.lerp(w, y0, y1);
                        double x0 = this.a.x + 0.16 * Math.sin(p * 0.9 + t * 0.16), x1 = this.a.x + 0.16 * Math.sin(q * 0.9 + t * 0.16), z0 = this.a.z + 0.16 * Math.cos(p * 0.8 + t * 0.13), z1 = this.a.z + 0.16 * Math.cos(q * 0.8 + t * 0.13);
                        float w0 = (0.34f + 0.10f * Mth.sin((float) p * 1.7f + t * 0.4f)) * (0.55f + 0.6f * u), w1 = (0.34f + 0.10f * Mth.sin((float) q * 1.7f + t * 0.4f)) * (0.55f + 0.6f * w);
                        if (pass == 0) {
                            int c = Pen.argb(Pen.dim(0xE8920E, lit), 0.96f);
                            g.strip(Pen.Tex.WATER, x0, p, z0, x1, q, z1, w0, w1, (float) p * 0.3f + t * 0.05f, (float) q * 0.3f + t * 0.05f, c, c);
                        } else {
                            int c = Pen.argb(0xFFE08A, 0.55f * lit);
                            g.strip(Pen.Tex.BEAM, x0 + g.lx * w0 * 0.35, p, z0 + g.lz * w0 * 0.35, x1 + g.lx * w1 * 0.35, q, z1 + g.lz * w1 * 0.35, w0 * 0.3f, w1 * 0.3f, 0, 1, c, c);
                        }
                    }
                }
            }
            if (t < on) {
                return;
            }
            float grow = Math.min(1, 0.4f + (t - on) / 24f);
            for (int j = 0; j < ROWS; j++) {
                float f0 = j / (float) ROWS, f1 = (j + 1) / (float) ROWS;
                for (int i = 0; i < RAYS; i++) {
                    double a0 = i * Math.PI * 2 / RAYS, a1 = (i + 1) * Math.PI * 2 / RAYS, r0 = this.size * grow * this.edge[i], r1 = this.size * grow * this.edge[i + 1];
                    // it stands up at the edge, as thick things do
                    double h0 = 0.05 + 0.16 * Math.sqrt(1 - f0 * f0), h1 = 0.03 + 0.16 * Math.sqrt(Math.max(0, 1 - f1 * f1));
                    double w0 = 0.03 * Math.sin(f0 * 9 - t * 0.14), w1 = 0.03 * Math.sin(f1 * 9 - t * 0.14);
                    int c0 = shade(i, f0, t, lit, end), c1 = shade(i, f1, t, lit, end), c2 = shade(i + 1, f1, t, lit, end), c3 = shade(i + 1, f0, t, lit, end);
                    double x0 = this.a.x + Math.cos(a0) * r0 * f0, z0 = this.a.z + Math.sin(a0) * r0 * f0, x1 = this.a.x + Math.cos(a0) * r0 * f1, z1 = this.a.z + Math.sin(a0) * r0 * f1, x2 = this.a.x + Math.cos(a1) * r1 * f1, z2 = this.a.z + Math.sin(a1) * r1 * f1, x3 = this.a.x + Math.cos(a1) * r1 * f0, z3 = this.a.z + Math.sin(a1) * r1 * f0;
                    g.quad(Pen.Tex.WATER, x0, this.y[j][i] + h0 + w0, z0, (float) x0 * 0.12f, (float) z0 * 0.12f, c0, x1, this.y[j + 1][i] + h1 + w1, z1, (float) x1 * 0.12f, (float) z1 * 0.12f, c1, x2, this.y[j + 1][i + 1] + h1 + w1, z2, (float) x2 * 0.12f, (float) z2 * 0.12f, c2, x3, this.y[j][i + 1] + h0 + w0, z3,
                            (float) x3 * 0.12f, (float) z3 * 0.12f, c3);
                }
            }
            // light on it, that slides about
            for (int i = 0; i < 5; i++) {
                double an = i * 1.257 + t * 0.006, q = this.size * grow * (0.30 + 0.11 * i);
                Forces.flat(g, Pen.Tex.GLOW, this.a.x + Math.cos(an) * q, this.a.y + 0.30, this.a.z + Math.sin(an) * q, 0.9f + 0.3f * Mth.sin(t * 0.07f + i), 0, Pen.argb(0xFFE8B0, end * lit * 0.34f));
            }
        }

        private static int shade(int i, float f, float t, float lit, float a) {
            float k = 0.5f + 0.5f * Mth.sin(i % RAYS * 0.74f + f * 5 + t * 0.03f) * 0.5f;
            return Pen.argb(Pen.dim(Pen.mix(0xA85206, 0xFFB01C, Mth.clamp(0.25f + 0.55f * (1 - f * f) + 0.35f * k, 0, 1)), lit), a * (f > 0.99f ? 0.72f : 0.92f));
        }
    }

    static final class Dogs extends Live {
        private double an, wasAn;
        private double[] y, yo;
        private float ph, pho;

        Dogs(FxMsg m, ClientLevel l) {
            super(m, l);
            this.y = new double[Math.max(1, m.x())];
            this.yo = new double[this.y.length];
            java.util.Arrays.fill(this.y, this.a.y);
            java.util.Arrays.fill(this.yo, this.a.y);
        }

        private double far(float t) {
            return Mth.lerp(Math.min(1, t / this.b.y), this.size, this.b.x);
        }

        @Override
        void tick() {
            this.wasAn = this.an;
            this.an += 0.62 / Math.max(2, far(this.age));
            this.pho = this.ph;
            this.ph += 0.92f;
            for (int i = 0; i < this.y.length; i++) {
                double q = this.an + i * Math.PI * 2 / this.y.length, x = this.a.x + Math.cos(q) * far(this.age), z = this.a.z + Math.sin(q) * far(this.age), t = top(x, this.y[i] + 2, z);
                this.yo[i] = this.y[i];
                if (!Double.isNaN(t)) {
                    this.y[i] += Mth.clamp(t - this.y[i], -0.6, 0.8);
                }
                Bit b = new Bit(Bit.Look.SMOKE, x + gauss() * 0.2, this.y[i] + 0.12, z + gauss() * 0.2, 20).go(Math.sin(q) * 0.05, 0.04, -Math.cos(q) * 0.05).big(0.34, 0.04).paint(dust(x, this.y[i], z), 0.45).turn(this.r.nextDouble() * 6, 0.05);
                b.dim = Math.max(0.35f, lit(x, this.y[i] + 1, z));
                add(b);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = 1.45f * smooth(t / 6) * smooth((this.life - t) / 8), p = Mth.lerp(pt, this.pho, this.ph);
            double r = far(t), base = Mth.lerp(pt, this.wasAn, this.an);
            if (k < 0.05f) {
                return;
            }
            for (int i = 0; i < this.y.length; i++) {
                double q = base + i * Math.PI * 2 / this.y.length, x = this.a.x + Math.cos(q) * r, z = this.a.z + Math.sin(q) * r, y = Mth.lerp(pt, this.yo[i], this.y[i]);
                poses.pushPose();
                poses.translate(x - cam.x, y - cam.y, z - cam.z);
                yaw(poses, new Vec3(-Math.sin(q) - Math.cos(q) * 0.10, 0, Math.cos(q) - Math.sin(q) * 0.10));
                poses.scale(k, k, k);
                // leaning into the corner
                poses.mulPose(Axis.ZP.rotation(-0.16f));
                dog(poses, to, light(this, new Vec3(x, y + 1, z), 4), p + i * 1.3f, t);
                poses.popPose();
            }
        }

        static void dog(PoseStack poses, MultiBufferSource to, int light, float ph, float t) {
            poses.pushPose();
            poses.translate(0, 0.62 + 0.07 * Mth.sin(ph + 0.7f), 0);
            poses.mulPose(Axis.XP.rotation(-0.17f * Mth.sin(ph)));
            poses.translate(0, -0.62, 0);
            Things.mesh("dogbody", poses, to, light, 1, 1, 1, 1);
            poses.pushPose();
            poses.translate(0, 0.76, -0.50);
            poses.mulPose(Axis.YP.rotation(0.3f * Mth.sin(t * 0.8f)));
            poses.mulPose(Axis.XP.rotation(0.25f + 0.18f * Mth.sin(ph + 1)));
            Things.mesh("dogtail", poses, to, light, 1, 1, 1, 1);
            poses.popPose();
            for (int l = 0; l < 4; l++) {
                boolean front = l < 2;
                float q = ph + (front ? 0 : 2.6f) + (l % 2) * 0.5f, thigh = (front ? -0.25f : 0.10f) + 1.0f * Mth.sin(q), knee = (front ? 1 : 0.85f) * Math.max(0, Mth.cos(q)) * 1.35f + 0.1f;
                poses.pushPose();
                poses.translate(l % 2 == 0 ? 0.085 : -0.085, 0.60, front ? 0.30 : -0.42);
                poses.mulPose(Axis.XP.rotation(thigh));
                Things.mesh("dogleg", poses, to, light, 1, 1, 1, 1);
                poses.translate(0, -0.26, 0);
                poses.mulPose(Axis.XP.rotation(knee));
                Things.mesh("dogshin", poses, to, light, 1, 1, 1, 1);
                poses.popPose();
            }
            poses.popPose();
        }
    }

    // --- nine women made of light --------------------------------------------------------------------------------------------

    static final class Chorus extends Live {
        private Vec3 at, was;
        private final double[] y = new double[16], yo = new double[16];

        Chorus(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a;
            java.util.Arrays.fill(this.y, this.a.y);
            java.util.Arrays.fill(this.yo, this.a.y);
        }

        private int n() {
            return Mth.clamp(this.m.x(), 1, 16);
        }

        /** How far forward this one has come: each has her turn. */
        private float turn(int i, float t) {
            float u = (t - 4 - i * 24) / 24;
            return u < 0 || u > 1.15f ? 0 : smooth(Math.min(u / 0.2f, (1.15f - u) / 0.25f));
        }

        private Vec3 on(int i, float t, Vec3 c) {
            double an = i * Math.PI * 2 / n() + t * 0.0045, r = this.size + 1.6 * turn(i, t);
            return new Vec3(c.x + Math.cos(an) * r, 0, c.z + Math.sin(an) * r);
        }

        @Override
        void tick() {
            Entity e = this.m.c2() == 0 ? null : this.level.getEntity(this.m.c2());
            this.was = this.at;
            if (e != null) {
                this.at = this.at.lerp(e.position(), 0.25);
            }
            for (int i = 0; i < n(); i++) {
                Vec3 p = on(i, this.age, this.at);
                double t = top(p.x, this.y[i] + 3, p.z);
                this.yo[i] = this.y[i];
                this.y[i] += Mth.clamp((Double.isNaN(t) ? this.at.y : t) - this.y[i], -0.5, 0.5);
                if (turn(i, this.age) > 0.3f) {
                    for (int j = 0; j < 3; j++) {
                        add(Bit.cell(j == 0 ? 20 + this.r.nextInt(2) : Bit.GLINT, p.x + gauss() * 0.6, this.y[i] + 1 + this.r.nextDouble() * 2, p.z + gauss() * 0.6, 34, j == 0 ? 0xFFE4B8 : this.m.c1()).go(gauss() * 0.02, 0.07, gauss() * 0.02));
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = smooth((this.life - t) / 14);
            Vec3 c = this.was.lerp(this.at, pt);
            for (int i = 0; i < n(); i++) {
                float in = smooth((t - i * 1.2f) / 12) * k, up = turn(i, t);
                if (in < 0.02f) {
                    continue;
                }
                Vec3 p = on(i, t, c);
                double y = Mth.lerp(pt, this.yo[i], this.y[i]);
                poses.pushPose();
                poses.translate(p.x - cam.x, y - cam.y + 0.35 * up + (1 - in) * -0.8, p.z - cam.z);
                yaw(poses, p.subtract(c));
                poses.mulPose(Axis.YP.rotation(0.12f * Mth.sin(t * 0.08f + i)));
                float s = 1.22f + 0.34f * up;
                poses.scale(s, s, s);
                Things.mesh("muse" + i % 3, poses, to, LightTexture.FULL_BRIGHT, 1, 0.93f, 0.88f, 0.84f * in);
                float g = (0.34f + 0.22f * up) * in;
                Things.burning("muse" + i % 3, poses, to, g, g * 0.80f, g * 0.72f);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = smooth((this.life - t) / 14);
            Vec3 c = this.was.lerp(this.at, pt);
            for (int i = 0; i < n(); i++) {
                float in = smooth((t - i * 1.2f) / 12) * k, up = turn(i, t);
                Vec3 p = on(i, t, c);
                double y = Mth.lerp(pt, this.yo[i], this.y[i]);
                g.glow(p.x, y + 1.4, p.z, 1.9f + up * 1.6f, i % 2 == 0 ? this.m.c1() : 0xFFE4B8, in * (0.30f + 0.4f * up));
                Forces.flat(g, Pen.Tex.GLOW, p.x, y + 0.08, p.z, 1.3f + up, 0, Pen.argb(this.m.c1(), in * 0.5f));
                if (up > 0.02f) {
                    g.shine(Pen.Tex.RAYS, p.x, y + 1.9, p.z, 3.4f * up, t * 0.02f, Pen.argb(0xFFE4B8, up * in * 0.55f));
                }
            }
        }
    }

    /** Something to dance on. */
    static final class Floor extends Live {
        private static final int RINGS = 7;
        private double[][] y;

        Floor(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private static int tiles(int ring) {
            return 6 + ring * 6;
        }

        @Override
        void start() {
            this.y = new double[RINGS][];
            for (int r = 0; r < RINGS; r++) {
                this.y[r] = new double[tiles(r)];
                for (int i = 0; i < this.y[r].length; i++) {
                    double an = (i + 0.5) * Math.PI * 2 / this.y[r].length, q = this.size * (r + 0.5) / RINGS, t = top(this.a.x + Math.cos(an) * q, this.a.y + 2, this.a.z + Math.sin(an) * q);
                    this.y[r][i] = Double.isNaN(t) ? this.a.y : t;
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            int every = Math.max(1, this.m.x());
            float t = this.age + pt, a = Math.min(1, t / 6) * Math.min(1, (this.life - t) / 8), in = t % every / every, hit = (float) Math.exp(-in * 3.2);
            int beat = (int) (t / every);
            for (int r = 0; r < RINGS; r++) {
                int n = tiles(r);
                double r0 = this.size * r / RINGS + 0.05, r1 = this.size * (r + 1) / RINGS - 0.05;
                for (int i = 0; i < n; i++) {
                    int k = Math.floorMod(i * 7 + r * 5 + beat * 3, 4), c = k == 0 ? this.m.c1() : k == 1 ? this.m.c2() : k == 2 ? 0xFFE4B8 : 0x7A9AFF;
                    boolean on = (i + r + beat) % 2 == 0;
                    float b = a * (on ? 0.30f + 0.55f * hit : 0.10f);
                    double a0 = (i + 0.04) * Math.PI * 2 / n, a1 = (i + 0.96) * Math.PI * 2 / n, h = this.y[r][i] + 0.07, c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
                    int in0 = Pen.argb(c, b * 0.30f), out = Pen.argb(c, b * 0.55f), dye = Pen.argb(Pen.mix(c, 0x2A1030, on ? 0.10f : 0.55f), a * (on ? 0.72f : 0.42f));
                    // the colour itself, so that it's still pink at noon, and then the light
                    g.quad(Pen.Tex.NIGHT, this.a.x + c0 * r0, h, this.a.z + s0 * r0, 0.5f, 0.5f, dye, this.a.x + c1 * r0, h, this.a.z + s1 * r0, 0.5f, 0.5f, dye, this.a.x + c1 * r1, h, this.a.z + s1 * r1, 0.5f, 0.5f, dye, this.a.x + c0 * r1, h, this.a.z + s0 * r1, 0.5f, 0.5f, dye);
                    g.quad(Pen.Tex.LIGHT, this.a.x + c0 * r0, h, this.a.z + s0 * r0, 0.5f, 0.5f, in0, this.a.x + c1 * r0, h, this.a.z + s1 * r0, 0.5f, 0.5f, in0, this.a.x + c1 * r1, h, this.a.z + s1 * r1, 0.5f, 0.5f, out, this.a.x + c0 * r1, h, this.a.z + s0 * r1, 0.5f, 0.5f, out);
                    if (on && hit > 0.25f && r % 2 == 1) {
                        double am = (i + 0.5) * Math.PI * 2 / n, q = (r0 + r1) / 2;
                        g.strip(Pen.Tex.BEAM, this.a.x + Math.cos(am) * q, h, this.a.z + Math.sin(am) * q, this.a.x + Math.cos(am) * q, h + 2.6 * hit, this.a.z + Math.sin(am) * q, 0.30f, 0.05f, 0, 1, Pen.argb(c, a * hit * 0.45f), Pen.argb(c, 0));
                    }
                }
            }
        }
    }

    // --- the jar, and what was in it -----------------------------------------------------------------------------------------

    static final class Jar extends Live {
        private final int open, shut;
        private float lit = 1;

        Jar(FxMsg m, ClientLevel l) {
            super(m, l);
            this.open = m.x();
            this.shut = m.c2();
        }

        /** How far off the lid is. */
        private float off(float t) {
            return smooth((t - this.open) / 9) * (1 - smooth((t - this.shut + 6) / 6));
        }

        private float shake(float t) {
            return t > this.shut && this.life - this.shut < 80 ? 0.055f * Mth.sin(t * 2.9f) * Mth.sin(t * 0.37f) : t < this.open && t > this.open - 14 ? 0.03f * Mth.sin(t * 3.1f) : 0;
        }

        @Override
        void tick() {
            this.lit = lit(this.a.x, this.a.y + 1, this.a.z);
            if (this.age < 6) {
                int c = dust(this.a.x, this.a.y, this.a.z);
                for (int i = 0; i < 8; i++) {
                    double an = this.r.nextDouble() * 6.28;
                    Bit b = new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * this.size * 0.3, this.a.y + 0.2, this.a.z + Math.sin(an) * this.size * 0.3, 26).go(Math.cos(an) * 0.10, 0.04, Math.sin(an) * 0.10).big(0.2 * this.size, 0.04).paint(c, 0.5);
                    b.dim = Math.max(0.35f, this.lit);
                    add(b);
                }
            }
            if (off(this.age) > 0.3f) {
                for (int i = 0; i < 3; i++) {
                    double an = this.r.nextDouble() * 6.28, q = this.size * 0.17 * Math.sqrt(this.r.nextDouble());
                    add(new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * q, this.a.y + this.size * 0.96, this.a.z + Math.sin(an) * q, 46).go(gauss() * 0.03, 0.09 + this.r.nextDouble() * 0.07 * Math.sqrt(this.size), gauss() * 0.03).big(0.13 * this.size, 0.05).paint(i == 0 ? 0x6A4A8A : 0x1A1220, 0.62).turn(this.r.nextDouble() * 6, 0.04));
                    add(Bit.cell(Bit.WISP, this.a.x + Math.cos(an) * q, this.a.y + this.size, this.a.z + Math.sin(an) * q, 40, 0xD0B4F0).go(gauss() * 0.05, 0.14, gauss() * 0.05));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, up = ease(Math.min(1, t / 9)), end = this.life - this.shut >= 80 ? smooth((this.life - t) / 12) : 1, q = shake(t), off = off(t);
            int light = LightTexture.pack(4, Math.max(4, (int) (this.lit * 15)));
            poses.translate(this.a.x - cam.x, this.a.y - cam.y - (1 - up * end) * this.size * 1.1, this.a.z - cam.z);
            poses.mulPose(Axis.ZP.rotation(q));
            poses.mulPose(Axis.XP.rotation(q * 0.8f));
            poses.scale(this.size, this.size, this.size);
            Things.mesh("pithos", poses, to, light, 1, 1, 1, 1);
            // it doesn't want to come off, and then it does
            float rattle = t < this.open && t > this.open - 14 ? Math.abs(Mth.sin(t * 2.3f)) * 0.03f : 0;
            poses.translate(0.62 * off, 0.985 + rattle + 0.42 * off + 0.03 * off * Mth.sin(t * 0.12f), 0.10 * off);
            poses.mulPose(Axis.ZP.rotation(-0.75f * off));
            poses.mulPose(Axis.YP.rotation(off * t * 0.03f));
            Things.mesh("jarlid", poses, to, light, 1, 1, 1, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, off = off(t);
            if (off < 0.02f) {
                return;
            }
            double y = this.a.y + this.size;
            g.glow(this.a.x, y + 0.1 * this.size, this.a.z, this.size * 0.55f, 0xD0B4F0, off * 0.8f);
            g.shine(Pen.Tex.RAYS, this.a.x, y + 0.2 * this.size, this.a.z, this.size * 0.9f, t * 0.02f, Pen.argb(0xD0B4F0, off * 0.45f));
            for (int i = 0; i < 3; i++) {
                Vec3[] p = new Vec3[18];
                for (int j = 0; j < p.length; j++) {
                    double u = j / 17.0, an = i * 2.09 + u * 5 - t * 0.11, q = this.size * (0.15 + 0.42 * u);
                    p[j] = new Vec3(this.a.x + Math.cos(an) * q, y + u * this.size * 1.2, this.a.z + Math.sin(an) * q);
                }
                g.ribbon(Pen.Tex.MIST_LIGHT, p, 1, 0.13f * this.size, 0.4f, -t * 0.02f, 0.08f, 0x9A7AD0, off * 0.5f);
            }
        }
    }

    /** Six of them, and there's nothing good to be said for any. */
    static final class Evil extends Live {
        private final List<Vec3> been = new ArrayList<>();
        private Vec3 at, was;

        Evil(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a;
        }

        @Override
        void tick() {
            Entity e = who();
            Vec3 goal = e != null ? e.position().add(0, e.getBbHeight() * 0.6, 0) : this.b;
            int left = Math.max(1, this.m.life() - this.age);
            this.was = this.at;
            // not in a straight line: it's looking at everybody on the way
            double u = this.age / (double) this.m.life(), w = Math.sin(u * Math.PI) * 0.42 * Math.min(2.4, this.size);
            this.at = this.at.add(goal.subtract(this.at).scale(1.0 / left)).add(Math.sin(this.age * 0.42 + this.m.seed() % 7) * w, Math.cos(this.age * 0.36 + this.m.seed() % 5) * w * 0.7, Math.cos(this.age * 0.39 + this.m.seed() % 11) * w);
            this.been.add(0, this.at);
            if (this.been.size() > 15) {
                this.been.remove(15);
            }
            add(new Bit(Bit.Look.SMOKE, this.at.x, this.at.y, this.at.z, 26).go(gauss() * 0.02, 0.02, gauss() * 0.02).big(0.40 * this.size, 0.02).paint(0x140E18, 0.62).turn(this.r.nextDouble() * 6, 0.05));
            for (int i = 0; i < 2; i++) {
                add(Bit.cell(this.m.c2() == 4 ? Bit.EMBER : Bit.WISP, this.at.x + gauss() * 0.25 * this.size, this.at.y + gauss() * 0.25 * this.size, this.at.z + gauss() * 0.25 * this.size, 26, this.m.c1()));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = this.was.lerp(this.at, pt), v = this.at.subtract(this.was);
            float t = this.age + pt, s = this.size;
            int c = this.m.c1();
            if (this.been.size() > 2) {
                Vec3[] q = this.been.toArray(new Vec3[0]);
                q[0] = p;
                g.ribbon(Pen.Tex.MIST, q, 1, 0.62f * s, 0.05f, t * 0.03f, 0.08f, 0x0A0610, 0.95f);
                for (int i = 0; i < 3; i++) {
                    Vec3[] o = new Vec3[q.length];
                    for (int j = 0; j < q.length; j++) {
                        double an = i * 2.09 + j * 0.6 - t * 0.5, k = 0.30 * s * Math.min(1, j / 4.0);
                        o[j] = q[j].add(Math.cos(an) * k, Math.sin(an) * k, Math.sin(an * 1.3) * k);
                    }
                    g.ribbon(Pen.Tex.MIST_LIGHT, o, 1, 0.20f * s, 0.05f, t * 0.03f, 0.10f, c, 0.8f);
                }
            }
            double dx = g.cx - p.x, dy = g.cy - p.y, dz = g.cz - p.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), k = 0.3 * s / l;
            double x = p.x + dx * k, y = p.y + dy * k, z = p.z + dz * k;
            g.glow(p.x, p.y, p.z, 1.3f * s, c, 0.55f);
            // a face, or as near as it gets
            float jaw = 0.5f + 0.5f * Mth.sin(t * 0.7f);
            cell(g, Bit.SOUL, x, y, z, 0.62f * s, 0.25f * Mth.sin(t * 0.4f), v.x * g.lx + v.z * g.lz > 0, Pen.argb(Pen.mix(c, 0xFFFFFF, 0.25f), 0.95f));
            for (int e = -1; e <= 1; e += 2) {
                g.shine(Pen.Tex.FLARE, x + g.lx * e * 0.13 * s + g.ux * 0.14 * s, y + g.uy * 0.14 * s, z + g.lz * e * 0.13 * s + g.uz * 0.14 * s, 0.30f * s, 0, Pen.argb(c, 0.9f));
            }
            soft(g, x - g.ux * 0.16 * s, y - g.uy * 0.16 * s, z - g.uz * 0.16 * s, (0.14f + 0.16f * jaw) * s, Pen.argb(0x000000, 0.95f));
        }
    }

    static final class Hope extends Live {
        private final Vec3[] been = new Vec3[16];
        private Vec3 at, was;
        private float how = 1;

        Hope(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a.add(0, 1.6, 0);
            java.util.Arrays.fill(this.been, this.at);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            double an = this.age * 0.12, h = e.getBbHeight();
            Vec3 goal = e.position().add(Math.cos(an) * 1.05 * h / 1.8, h * (0.72 + 0.22 * Math.sin(this.age * 0.07)), Math.sin(an) * 1.05 * h / 1.8);
            this.was = this.at;
            this.at = this.at.lerp(goal, 0.4);
            System.arraycopy(this.been, 0, this.been, 1, this.been.length - 1);
            this.been[0] = this.at;
            // it's brightest when there isn't much else
            this.how += ((e instanceof LivingEntity o ? 1 + 1.3f * (1 - o.getHealth() / Math.max(1, o.getMaxHealth())) : 1) - this.how) * 0.1f;
            if (this.age % 2 == 0) {
                add(Bit.cell(Bit.GLINT, this.at.x, this.at.y, this.at.z, 26, 0xFFE8B0).go(gauss() * 0.01, -0.015, gauss() * 0.01));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = this.was.lerp(this.at, pt);
            float t = this.age + pt, a = Math.min(1, t / 8) * Math.min(1, (this.life - t) / 12), s = 0.34f * this.how * (1 + 0.08f * Mth.sin(t * 0.3f));
            Vec3[] q = this.been.clone();
            q[0] = p;
            g.ribbon(Pen.Tex.BEAM, q, 1, 0.09f * this.how, 0, 0, 0.06f, 0xFFD890, a * 0.8f);
            // two small wings
            for (int e = -1; e <= 1; e += 2) {
                double w = 0.55 + 0.45 * Math.sin(t * 1.5), sx = g.lx * e * s * 0.95, sz = g.lz * e * s * 0.95;
                g.strip(Pen.Tex.BEAM, p.x, p.y, p.z, p.x + sx, p.y + s * (0.3 + w * 0.8), p.z + sz, s * 0.12f, s * 0.42f, 0, 1, Pen.argb(0xFFFFFF, a * 0.7f), Pen.argb(0xFFF2C8, 0));
            }
            g.glow(p.x, p.y, p.z, s * 3.4f, 0xFFD890, a * 0.65f);
            g.glow(p.x, p.y, p.z, s, 0xFFFFFF, a);
            g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, s * 2.4f, t * 0.03f, Pen.argb(0xFFF2C8, a * 0.8f));
            Entity e = who();
            if (e != null && !own(e)) {
                Vec3 o = e.getPosition(pt);
                Forces.flat(g, Pen.Tex.GLOW, o.x, o.y + 0.06, o.z, 1.6f * this.how, 0, Pen.argb(0xFFE0A0, a * 0.4f));
            }
        }
    }

    // --- drawn in stars ------------------------------------------------------------------------------------------------------

    static final class StarBeast extends Live {
        private static final int ARCHER = 0, BULL = 1, SCORPION = 2, BEAR = 3, DRAGON = 4;
        private final int what;
        private Vec3 at, was, way, wayo;
        private float ph, pho;
        private double y = Double.NaN, yo;

        StarBeast(FxMsg m, ClientLevel l) {
            super(m, l);
            this.what = m.c2();
            this.at = this.was = this.a;
            Vec3 d = this.what == BULL ? this.b.subtract(this.a) : this.b;
            d = d.multiply(1, 0, 1);
            this.way = this.wayo = d.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : d.normalize();
        }

        // where it stands, for the one frame that's being drawn
        private double ox, oy, oz, fx, fz, s;
        private float al;
        private int seed;

        private Vec3 at(double x, double y, double z) {
            return new Vec3(this.ox + (this.fz * x + this.fx * z) * this.s, this.oy + y * this.s, this.oz + (-this.fx * x + this.fz * z) * this.s);
        }

        /** A limb: dark enough to be seen by day, with a line of light through it and small stars all along. */
        private void limb(Pen g, Vec3 p, Vec3 q, double w0, double w1) {
            float u = (float) (w0 * this.s), v = (float) (w1 * this.s);
            double len = p.distanceTo(q);
            int m = Mth.clamp((int) (len / Math.max(0.12, (u + v) * 0.42)), 1, 16);
            for (int i = 0; i <= m; i++) {
                float k = i / (float) m, w = Mth.lerp(k, u, v);
                double x = Mth.lerp(k, p.x, q.x), y = Mth.lerp(k, p.y, q.y), z = Mth.lerp(k, p.z, q.z);
                soft(g, x, y, z, w * 2.0f, Pen.argb(0x0A1440, this.al * 0.78f));
                g.glow(x, y, z, w * (this.what == DRAGON ? 2.7f : 2.1f), this.what == DRAGON ? 0x5A86FF : 0x3E5EDC, this.al * (this.what == DRAGON ? 0.62f : 0.34f));
            }
            float w = 0.030f * (float) this.s;
            g.strip(Pen.Tex.BEAM, p.x, p.y, p.z, q.x, q.y, q.z, w, w, 0, 1, Pen.argb(this.m.c1(), this.al), Pen.argb(this.m.c1(), this.al));
            int n = Math.min(9, 2 + (int) (p.distanceTo(q) / this.s * 5));
            for (int i = 0; i < n; i++) {
                int h = (this.seed = this.seed * 1664525 + 1013904223) >>> 8;
                double k = (h & 255) / 255.0, r = ((h >> 8 & 255) / 255.0 - 0.5) * 1.5, z = ((h >> 12 & 255) / 255.0 - 0.5) * 1.5, ww = (w0 + (w1 - w0) * k) * this.s;
                float tw = 0.55f + 0.45f * Mth.sin((this.age + (h & 63)) * 0.23f);
                g.glow(Mth.lerp(k, p.x, q.x) + r * ww, Mth.lerp(k, p.y, q.y) + z * ww, Mth.lerp(k, p.z, q.z) + r * ww, (0.035f + 0.03f * (h & 3) / 3f) * (float) this.s, 0xE8F0FF, this.al * tw);
            }
        }

        private void star(Pen g, Vec3 p, double size) {
            float k = (float) (size * this.s) * (0.9f + 0.1f * Mth.sin(this.age * 0.31f + (float) p.x));
            g.glow(p.x, p.y, p.z, k * 1.6f, this.m.c1(), this.al * 0.75f);
            g.glow(p.x, p.y, p.z, k * 0.55f, 0xFFFFFF, this.al);
            g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, k * 2.0f, 0.4f, Pen.argb(0xFFFFFF, this.al * 0.8f));
        }

        private void chain(Pen g, double[] w, double[] mag, Vec3... p) {
            for (int i = 0; i < p.length; i++) {
                if (i > 0) {
                    limb(g, p[i - 1], p[i], w[Math.min(i - 1, w.length - 1)], w[Math.min(i, w.length - 1)]);
                }
                double k = mag[Math.min(i, mag.length - 1)];
                if (k > 0) {
                    star(g, p[i], k);
                }
            }
        }

        private static double[] w(double... v) {
            return v;
        }

        @Override
        void tick() {
            this.was = this.at;
            this.wayo = this.way;
            this.pho = this.ph;
            switch (this.what) {
                case BULL -> {
                    this.at = this.a.lerp(this.b, Math.min(1, (this.age + 1.0) / this.life));
                    this.ph += 0.95f;
                }
                case BEAR -> {
                    Entity e = who();
                    if (e == null || !e.isAlive()) {
                        this.life = Math.min(this.life, this.age + 6);
                    } else {
                        Vec3 f = Vec3.directionFromRotation(0, e.getYRot()), goal = e.position().add(-f.z * 2.6, 0, f.x * 2.6).subtract(f.scale(0.4)), d = goal.subtract(this.at);
                        if (this.age == 0) {
                            this.at = this.was = goal;
                        } else {
                            this.at = this.at.add(d.scale(0.22));
                        }
                        double go = d.multiply(1, 0, 1).length() * 0.22;
                        this.ph += (float) Math.min(0.8, go * 1.5);
                        Vec3 want = go > 0.05 ? d.multiply(1, 0, 1).normalize() : f;
                        this.way = this.way.lerp(want, 0.2).multiply(1, 0, 1).normalize();
                    }
                }
                default -> {
                }
            }
            if (this.what != DRAGON && this.what != ARCHER) {
                double t = top(this.at.x, (Double.isNaN(this.y) ? this.at.y : this.y) + 2.5, this.at.z);
                this.yo = Double.isNaN(this.y) ? this.at.y : this.y;
                this.y = Double.isNaN(t) ? this.yo : this.yo + Mth.clamp(t - this.yo, -0.8, 1.0);
            }
            Vec3 p = this.what == DRAGON ? this.a.add(Fx.dragon(this.age - this.r.nextDouble() * 34, this.b.x, this.b.y)) : this.at.add(0, this.size * 1.2, 0);
            for (int i = 0; i < 2; i++) {
                add(Bit.cell(Bit.GLINT, p.x + gauss() * this.size, p.y + gauss() * this.size * 0.6, p.z + gauss() * this.size, 40, 0xDCE8FF).go(0, -0.02, 0));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt;
            this.al = Math.min(1, t / 9) * Mth.clamp((this.life - t) / 10, 0, 1);
            this.seed = this.m.seed();
            this.s = this.size * (0.85 + 0.15 * smooth(t / 9));
            Vec3 p = this.was.lerp(this.at, pt), f = this.wayo.lerp(this.way, pt).normalize();
            this.ox = p.x;
            this.oy = Double.isNaN(this.y) ? p.y : Mth.lerp(pt, this.yo, this.y);
            this.oz = p.z;
            this.fx = f.x;
            this.fz = f.z;
            float q = Mth.lerp(pt, this.pho, this.ph);
            switch (this.what) {
                case ARCHER -> archer(g, t);
                case BULL -> bull(g, q);
                case SCORPION -> scorpion(g, t);
                case BEAR -> {
                    if (own(who())) {
                        this.al *= 0.75f;
                    }
                    bear(g, q, t);
                }
                default -> dragon(g, t);
            }
        }

        private void archer(Pen g, float t) {
            // how far back the string is: he lets go on the twelfth tick, and twice more
            float u = (t - 12) / 13, pull = t < 12 ? smooth(t / 10) : u < 2.05f ? smooth((u - (int) u - 0.25f) / 0.6f) : 0;
            double sway = 0.03 * Math.sin(t * 0.12);
            Vec3 hip = at(0, 1.15, -0.95), mid = at(0, 1.2, -0.3), chest = at(0, 1.25, 0.25), waist = at(0, 1.62, 0.32), neck = at(sway, 2.28, 0.30), head = at(sway, 2.62, 0.36);
            chain(g, w(0.24, 0.25, 0.27), w(0.17, 0.12, 0.20), hip, mid, chest);
            chain(g, w(0.20, 0.17, 0.21), w(0, 0.13, 0.17), chest, waist, neck);
            limb(g, neck, head, 0.07, 0.13);
            star(g, head, 0.20);
            for (int e = -1; e <= 1; e += 2) {
                chain(g, w(0.10, 0.065, 0.05), w(0, 0.11, 0.13), at(e * 0.13, 1.15, 0.28), at(e * 0.15, 0.62, 0.34 + (e > 0 ? 0.20 : 0)), at(e * 0.15, e > 0 ? 0.36 : 0, 0.30 + (e > 0 ? 0.10 : 0)));
                chain(g, w(0.13, 0.08, 0.05), w(0, 0.11, 0.13), at(e * 0.13, 1.1, -0.95), at(e * 0.15, 0.62, -0.88), at(e * 0.15, 0, -1.08));
            }
            chain(g, w(0.06, 0.05, 0.02), w(0, 0.09, 0.09), hip, at(0, 1.1, -1.35), at(0.1 * Math.sin(t * 0.2), 0.6, -1.55));
            // the arm that holds, the arm that draws
            Vec3 bow = at(-0.12, 2.12, 1.25), hand = at(0.12, 2.14, 1.12 - 0.85 * pull);
            chain(g, w(0.09, 0.06, 0.05), w(0.12, 0.08, 0.12), at(-0.24, 2.2, 0.32), at(-0.22, 2.1, 0.8), bow);
            chain(g, w(0.09, 0.06, 0.05), w(0.12, 0.10, 0.10), at(0.24, 2.2, 0.28), at(0.42, 2.02, 0.42 - 0.3 * pull), hand);
            Vec3[] arc = new Vec3[13];
            for (int i = 0; i < 13; i++) {
                double k = (i - 6) / 6.0;
                arc[i] = at(-0.12, 2.12 + 1.02 * k, 1.28 - (0.42 + 0.16 * pull) * k * k);
            }
            g.ribbon(Pen.Tex.BEAM, arc, 1, 0.055f * (float) this.s, 1, 0, 0.08f, this.m.c1(), this.al);
            star(g, arc[0], 0.12);
            star(g, arc[12], 0.12);
            g.strip(Pen.Tex.BEAM, arc[0].x, arc[0].y, arc[0].z, hand.x, hand.y, hand.z, 0.02f, 0.02f, 0, 1, Pen.argb(0xFFFFFF, this.al * 0.8f), Pen.argb(0xFFFFFF, this.al * 0.8f));
            g.strip(Pen.Tex.BEAM, arc[12].x, arc[12].y, arc[12].z, hand.x, hand.y, hand.z, 0.02f, 0.02f, 0, 1, Pen.argb(0xFFFFFF, this.al * 0.8f), Pen.argb(0xFFFFFF, this.al * 0.8f));
            if (pull > 0.05f) {
                Vec3 tip = at(-0.05, 2.14, 1.75 - 0.6 * pull);
                g.strip(Pen.Tex.BEAM, hand.x, hand.y, hand.z, tip.x, tip.y, tip.z, 0.05f, 0.09f, 0, 1, Pen.argb(0xFFFFFF, this.al * pull), Pen.argb(0xFFFFFF, this.al * pull));
                star(g, tip, 0.22 * pull);
            }
        }

        private void legs(Pen g, float q, double x, double front, double back, double hip, double w) {
            for (int l = 0; l < 4; l++) {
                boolean f = l < 2;
                double e = l % 2 == 0 ? x : -x, z = f ? front : back, k = q + (f ? 0 : 2.5) + l % 2 * 0.5, th = 0.8 * Math.sin(k), kn = 0.9 * Math.max(0, Math.cos(k)) + 0.1, up = hip * 0.52, lo = hip * 0.52;
                Vec3 a0 = at(e, hip, z), a1 = at(e, hip - up * Math.cos(th), z + up * Math.sin(th)), a2 = at(e, hip - up * Math.cos(th) - lo * Math.cos(th - kn), z + up * Math.sin(th) + lo * Math.sin(th - kn));
                chain(g, w(w * 1.5, w, w * 0.7), w(0, 0.11, 0.13), a0, a1, a2);
            }
        }

        private void bull(Pen g, float q) {
            double bob = 0.06 * Math.sin(q + 0.6), nod = 0.05 * Math.sin(q);
            this.oy += bob * this.s;
            Vec3 rump = at(0, 1.10, -0.85), back = at(0, 1.22, -0.2), hump = at(0, 1.42, 0.45), neck = at(0, 1.18, 0.85), head = at(0, 0.92 + nod, 1.22), nose = at(0, 0.66 + nod, 1.50);
            chain(g, w(0.28, 0.32, 0.38, 0.25), w(0.16, 0.12, 0.20, 0), rump, back, hump, neck);
            chain(g, w(0.24, 0.17, 0.10), w(0, 0.16, 0.12), neck, head, nose);
            for (int e = -1; e <= 1; e += 2) {
                // horns, and what's between them
                chain(g, w(0.075, 0.055, 0.015), w(0, 0.12, 0.22), at(e * 0.13, 1.06 + nod, 1.18), at(e * 0.46, 1.06 + nod, 1.36), at(e * 0.50, 1.36 + nod, 1.86));
                star(g, at(e * 0.09, 0.93 + nod, 1.36), 0.12);
            }
            legs(g, q, 0.20, 0.45, -0.82, 1.0, 0.085);
            chain(g, w(0.04, 0.03, 0.05), w(0, 0.08, 0.10), rump, at(0, 1.3, -1.25), at(0.12 * Math.sin(q), 1.45, -1.62));
        }

        private void bear(Pen g, float q, float t) {
            this.oy += 0.03 * Math.sin(q * 2) * this.s;
            double b = 0.015 * Math.sin(t * 0.09);
            Vec3 rump = at(0, 0.98 + b, -0.72), back = at(0, 1.10 + b, -0.15), sh = at(0, 1.12 + b, 0.45), neck = at(0, 1.10 + b, 0.80), head = at(0, 1.12 + b, 1.10), nose = at(0, 1.00 + b, 1.42);
            chain(g, w(0.36, 0.40, 0.38, 0.26), w(0.20, 0.13, 0.20, 0), rump, back, sh, neck);
            chain(g, w(0.24, 0.21, 0.09), w(0, 0.18, 0.13), neck, head, nose);
            for (int e = -1; e <= 1; e += 2) {
                limb(g, at(e * 0.12, 1.26 + b, 1.02), at(e * 0.17, 1.40 + b, 0.98), 0.07, 0.05);
                star(g, at(e * 0.09, 1.15 + b, 1.25), 0.08);
            }
            legs(g, q, 0.24, 0.45, -0.68, 0.90, 0.12);
            // the seven everybody knows
            chain(g, w(0.07, 0.05, 0.03), w(0, 0.15, 0.18), rump, at(0, 1.16, -1.12), at(0, 1.10, -1.55));
        }

        private void scorpion(Pen g, float t) {
            float up = smooth(t / 14);
            this.oy -= (1 - up) * this.s;
            // the tail comes down on every twelfth tick
            float u = t < 12 ? 9 : (t - 2) % 12, hit = u < 3 ? 1 - u / 3 : smooth((u - 8) / 4) * -0.25f;
            chain(g, w(0.20, 0.26, 0.25, 0.20), w(0.14, 0.20, 0.14, 0.10), at(0, 0.42, 0.85), at(0, 0.48, 0.45), at(0, 0.48, 0.0), at(0, 0.46, -0.5));
            Vec3[] tail = new Vec3[9];
            double y = 0.46, z = -0.5, an = 2.9;
            for (int i = 0; i < 9; i++) {
                tail[i] = at(0.05 * Math.sin(t * 0.1 + i * 0.5), y, z);
                an -= 0.36 + 0.05 * Math.max(0, hit) * i * 0.6 + 0.03 * Math.min(0, hit) * i;
                double l = 0.42 + 0.10 * Math.max(0, hit);
                z += Math.cos(an) * l;
                y += Math.sin(an) * l;
            }
            chain(g, w(0.17, 0.16, 0.15, 0.14, 0.13, 0.12, 0.12, 0.15, 0.03), w(0, 0.11, 0.11, 0.12, 0.13, 0.13, 0.14, 0.18, 0.30), tail);
            if (hit > 0) {
                g.glow(tail[8].x, tail[8].y, tail[8].z, 1.1f * (float) this.s, 0x9AFF8A, hit * this.al);
            }
            for (int e = -1; e <= 1; e += 2) {
                for (int i = 0; i < 4; i++) {
                    double z0 = 0.55 - i * 0.30, step = 0.10 * Math.sin(t * 0.35 + i * 1.6 + e), fz = z0 + (1.2 - i) * 0.34;
                    chain(g, w(0.06, 0.05, 0.02), w(0, 0.07, 0.07), at(e * 0.18, 0.42, z0), at(e * 0.72, 0.82 + step, (z0 + fz) / 2), at(e * 1.15, 0, fz + step));
                }
                double open = 0.16 + 0.12 * Math.sin(t * 0.5 + e), reach = 0.12 * Math.sin(t * 0.33 + e * 1.5);
                chain(g, w(0.09, 0.09, 0.15), w(0, 0.12, 0.16), at(e * 0.18, 0.44, 0.78), at(e * 0.80, 0.62, 1.10), at(e * 0.72, 0.62, 1.70 + reach));
                chain(g, w(0.10, 0.02), w(0, 0.14), at(e * 0.72, 0.62, 1.70 + reach), at(e * (0.62 + open), 0.62, 2.28 + reach));
                chain(g, w(0.10, 0.02), w(0, 0.14), at(e * 0.72, 0.62, 1.70 + reach), at(e * (0.52 - open), 0.62, 2.22 + reach));
                star(g, at(e * 0.08, 0.60, 0.88), 0.10);
            }
        }

        private void dragon(Pen g, float t) {
            this.s = 1;
            int n = 30;
            Vec3[] p = new Vec3[n];
            for (int i = 0; i < n; i++) {
                double k = t - i * 1.25;
                p[i] = this.a.add(Fx.dragon(k, this.b.x, this.b.y)).add(0, 0.9 * Math.sin(t * 0.12 - i * 0.55) * Math.min(1, i / 5.0), 0);
            }
            Vec3 f = p[0].subtract(p[1]).normalize(), side = new Vec3(-f.z, 0, f.x).normalize(), up = side.cross(f).normalize().scale(-1);
            if (up.y < 0) {
                up = up.scale(-1);
            }
            float show = Math.min(1, t / 30);
            for (int i = 1; i < n * show; i++) {
                double w0 = width(i - 1, n), w1 = width(i, n);
                limb(g, p[i - 1], p[i], w0, w1);
                if (i % 3 == 0) {
                    star(g, p[i], 0.42 + (i % 6 == 0 ? 0.2 : 0));
                }
                // spines along its back
                Vec3 q = p[i].add(0, w1 * 1.0, 0), e = q.add(0, 0.55 + w1 * 0.8, 0).subtract(p[i - 1].subtract(p[i]).normalize().scale(0.7));
                g.strip(Pen.Tex.BEAM, q.x, q.y, q.z, e.x, e.y, e.z, 0.16f, 0.01f, 0, 1, Pen.argb(this.m.c1(), this.al * 0.7f), Pen.argb(this.m.c1(), 0));
            }
            // the head: jaws, horns, and eyes
            float jaw = 0.35f + 0.25f * Mth.sin(t * 0.63f);
            Vec3 h = p[0].add(f.scale(1.3)), snout = h.add(f.scale(2.2)).add(up.scale(0.15)), chin = h.add(f.scale(1.9)).add(up.scale(-0.4 - jaw));
            chain(g, w(1.0, 0.85, 0.30), w(0, 0.75, 0.55), p[0], h, snout);
            chain(g, w(0.5, 0.18), w(0, 0.4), h.add(up.scale(-0.3)), chin);
            for (int e = -1; e <= 1; e += 2) {
                Vec3 o = h.add(side.scale(e * 0.45)).add(up.scale(0.5));
                chain(g, w(0.20, 0.13, 0.02), w(0, 0.3, 0.45), o, o.add(up.scale(0.9)).subtract(f.scale(0.8)).add(side.scale(e * 0.3)), o.add(up.scale(1.2)).subtract(f.scale(2.0)).add(side.scale(e * 0.5)));
                Vec3 eye = h.add(side.scale(e * 0.5)).add(f.scale(0.75)).add(up.scale(0.35));
                g.shine(Pen.Tex.FLARE, eye.x, eye.y, eye.z, 1.3f, t * 0.02f, Pen.argb(0xFFF0B0, this.al));
                g.glow(eye.x, eye.y, eye.z, 0.7f, 0xFFD870, this.al);
                // wings, folded back most of the time
                Vec3 r = p[5], w = r.subtract(p[6]).normalize(), sd = new Vec3(-w.z, 0, w.x).normalize().scale(e);
                double beat = Math.sin(t * 0.19);
                Vec3 tip = r.add(sd.scale(5.2)).add(0, 2.2 * beat + 1.2, 0).subtract(w.scale(1.6)), elbow = r.add(sd.scale(2.4)).add(0, 1.5 * beat + 1.8, 0).add(w.scale(0.5));
                if (show > 0.4f) {
                    chain(g, w(0.35, 0.22, 0.04), w(0, 0.45, 0.45), r, elbow, tip);
                    for (int j = 0; j < 4; j++) {
                        Vec3 u = elbow.lerp(tip, j / 3.0), v = r.subtract(w.scale(2.0 + j * 0.6)).add(sd.scale(1.0 + j * 1.15)).add(0, 0.7 * beat, 0);
                        g.strip(Pen.Tex.GLOW, u.x, u.y, u.z, v.x, v.y, v.z, 1.5f, 0.9f, 0.4f, 0.6f, Pen.argb(0x4A6ADC, this.al * 0.8f), Pen.argb(0x4A6ADC, this.al * 0.15f));
                        g.strip(Pen.Tex.BEAM, u.x, u.y, u.z, v.x, v.y, v.z, 0.05f, 0.02f, 0, 1, Pen.argb(this.m.c1(), this.al * 0.8f), Pen.argb(this.m.c1(), this.al * 0.2f));
                    }
                }
            }
            g.glow(h.x, h.y, h.z, 5, 0x6A8AFF, this.al * 0.4f);
        }

        private static double width(int i, int n) {
            double k = i / (double) (n - 1);
            return 1.15 * Math.min(1, 0.72 + k * 3) * Math.pow(1 - k, 0.75) + 0.06;
        }
    }

    // --- the right moment ----------------------------------------------------------------------------------------------------

    static final class Timing extends Live {
        Timing(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            float t = this.age + pt;
            boolean mine = own(e);
            if (mine) {
                // through his own eyes: it closes on the middle of what he's looking at
                double k = 2.2;
                Vec3 p = new Vec3(g.cx + g.fx * k, g.cy + g.fy * k, g.cz + g.fz * k);
                float u = Math.min(1, t / Math.max(1, this.m.c2()));
                circle(g, p, 0.12 + 1.5 * (1 - u), 0.012f, this.m.c1(), 0.8f * Math.min(1, (this.life - t) / 3));
                return;
            }
            Vec3 p = e != null ? e.getPosition(pt).add(0, e.getBbHeight() * 0.55, 0) : this.a;
            double r = e != null ? Math.max(0.75, e.getBbHeight() * 0.55) : 1;
            int c = this.m.c1();
            if (this.size <= 0) {
                // an opening: corners that close in on it, and a light inside
                float a = Math.min(1, t / 2) * Math.min(1, (this.life - t) / 4), k = 1 + 0.55f * (1 - ease(Math.min(1, t / 5)));
                circle(g, p, r * 0.9 * k, 0.045f, c, a);
                for (int i = 0; i < 4; i++) {
                    double q = i * Math.PI / 2 + t * 0.05, co = Math.cos(q), si = Math.sin(q);
                    Vec3 o = p.add((g.lx * co + g.ux * si) * r * 1.35 * k, (g.ly * co + g.uy * si) * r * 1.35 * k, (g.lz * co + g.uz * si) * r * 1.35 * k), i0 = p.lerp(o, 0.62);
                    g.strip(Pen.Tex.BEAM, i0.x, i0.y, i0.z, o.x, o.y, o.z, 0.01f, 0.09f, 0, 1, Pen.argb(0xFFFFFF, a), Pen.argb(this.m.c2(), a));
                }
                g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, (float) r * 1.3f, t * 0.05f, Pen.argb(c, a * 0.6f));
                g.glow(p.x, p.y, p.z, (float) r * 1.1f, c, a * 0.3f);
                return;
            }
            float when = this.m.c2(), left = (when - t) / when, near = Math.abs(t - when), now = Mth.clamp(1 - near / 4, 0, 1), a = Math.min(1, t / 4) * Math.min(1, (this.life - t) / 4);
            double far = t < when ? r + this.size * left : r * (1 - 0.35 * Math.min(1, (t - when) / 10));
            // where it has to get to
            circle(g, p, r, 0.028f, 0xFFFFFF, a * (0.45f + 0.55f * now));
            circle(g, p, far, 0.05f + 0.07f * now, now > 0.2f ? 0xFFFFFF : t > when ? 0x6A8A82 : c, a);
            for (int i = 0; i < 12; i++) {
                double q = i * Math.PI / 6 + (t < when ? left * 2.4 : 0), co = Math.cos(q), si = Math.sin(q), r1 = far * 1.02, r2 = far * (i % 3 == 0 ? 1.18 : 1.09);
                g.strip(Pen.Tex.BEAM, p.x + (g.lx * co + g.ux * si) * r1, p.y + (g.ly * co + g.uy * si) * r1, p.z + (g.lz * co + g.uz * si) * r1, p.x + (g.lx * co + g.ux * si) * r2, p.y + (g.ly * co + g.uy * si) * r2, p.z + (g.lz * co + g.uz * si) * r2, 0.03f, 0.03f, 0, 1, Pen.argb(c, a * 0.8f), Pen.argb(c, a * 0.8f));
            }
            if (now > 0) {
                g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, (float) r * 3.2f * now, 0.3f, Pen.argb(0xFFFFFF, now * a));
                g.glow(p.x, p.y, p.z, (float) r * 1.8f, c, now * a * 0.7f);
            }
        }
    }

    static final class Cut extends Live {
        private Vec3 side;

        Cut(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            Vec3 d = this.b.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : this.b.normalize(), s = new Vec3(-d.z, 0, d.x);
            s = s.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : s.normalize();
            double q = this.m.x() == 1 ? 0 : rnd(-0.7, 0.7);
            this.side = s.scale(Math.cos(q)).add(s.cross(d).scale(Math.sin(q)));
            int n = this.m.x() == 1 ? 110 : 16;
            for (int i = 0; i < n; i++) {
                Vec3 p = this.a.add(this.side.scale(rnd(-1, 1) * this.size));
                add(Bit.cell(i % 3 == 0 ? Bit.GLINT : Bit.SPARK, p.x, p.y, p.z, 14 + this.r.nextInt(20), this.m.c2()).go(gauss() * 0.05, gauss() * 0.05, gauss() * 0.05));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, in = ease(Math.min(1, t / 2.5f)), a = Mth.clamp((this.life - t) / (this.life - 2f), 0, 1), w = (this.m.x() == 1 ? 0.16f : 0.055f + this.size * 0.006f) * a;
            Vec3 p = this.a.subtract(this.side.scale(this.size)), q = p.add(this.side.scale(this.size * 2 * in)), mid = p.lerp(q, 0.5);
            // nothing but an edge
            for (int i = 0; i < 2; i++) {
                Vec3 u = i == 0 ? p : q;
                g.strip(Pen.Tex.BEAM, u.x, u.y, u.z, mid.x, mid.y, mid.z, 0, w * 3.4f, 0, 1, Pen.argb(this.m.c2(), 0), Pen.argb(this.m.c2(), a * 0.6f));
                g.strip(Pen.Tex.BEAM, u.x, u.y, u.z, mid.x, mid.y, mid.z, 0, w, 0, 1, Pen.argb(0xFFFFFF, a * 0.5f), Pen.argb(0xFFFFFF, a));
            }
            g.shine(Pen.Tex.FLARE, mid.x, mid.y, mid.z, Math.min(6, this.size * 0.4f) * (1 - Math.min(1, t / 7)) + 0.05f, 0.2f, Pen.argb(0xFFFFFF, a * 0.8f));
            if (this.m.x() == 1) {
                // and everything it went through, seen from the side
                float k = Math.min(1, t / 5), f = a * a * 0.20f;
                Vec3 d = new Vec3(-this.side.z, 0, this.side.x);
                for (int i = 0; i < 28; i++) {
                    double a0 = i * Math.PI / 14, a1 = (i + 1) * Math.PI / 14, r = this.size * k;
                    Vec3 o = this.a.add(this.side.scale(Math.cos(a0) * r)).add(d.scale(Math.sin(a0) * r)), e = this.a.add(this.side.scale(Math.cos(a1) * r)).add(d.scale(Math.sin(a1) * r));
                    int c0 = Pen.argb(this.m.c2(), f), c1 = Pen.argb(this.m.c2(), 0);
                    g.quad(Pen.Tex.LIGHT, this.a.x, this.a.y, this.a.z, 0.5f, 0.5f, c0, this.a.x, this.a.y, this.a.z, 0.5f, 0.5f, c0, e.x, e.y, e.z, 0.5f, 0.5f, c1, o.x, o.y, o.z, 0.5f, 0.5f, c1);
                }
            }
        }
    }

    // --- never full ----------------------------------------------------------------------------------------------------------

    static final class Thin extends Live {
        Thin(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            Smalls.starve(this.m.x(), this.size, this.life);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            if (this.age % 5 == 0) {
                Bit b = Bit.cell(Bit.CRUMB, e.getX() + gauss() * 0.2, e.getY() + this.r.nextDouble() * e.getBbHeight(), e.getZ() + gauss() * 0.2, 24, 0xDCE09C);
                b.dim = Math.max(0.4f, lit(e.getX(), e.getY() + 1, e.getZ()));
                add(b.go(gauss() * 0.02, 0.02, gauss() * 0.02));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e != null && e.isAlive()) {
                Vec3 p = e.getPosition(pt);
                float t = this.age + pt, a = Math.min(1, t / 10) * Math.min(1, (this.life - t) / 10);
                soft(g, p.x, p.y + e.getBbHeight() * 0.55, p.z, e.getBbHeight() * 0.8f, Pen.argb(0x2A2814, a * (0.34f + 0.08f * Mth.sin(t * 0.2f))));
            }
        }
    }

    static final class Inhale extends Live {
        private final float[] k = new float[70 * 4];

        Inhale(FxMsg m, ClientLevel l) {
            super(m, l);
            for (int i = 0; i < this.k.length; i++) {
                this.k[i] = this.r.nextFloat();
            }
        }

        private Vec3 mouth(Entity e, float pt) {
            return e.getEyePosition(pt).add(0, -0.18 * e.getBbHeight() / 1.8, 0).add(e.getViewVector(pt).scale(0.35));
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            Vec3 h = mouth(e, 1), d = e.getViewVector(1);
            for (int i = 0; i < 6; i++) {
                double s = rnd(4, this.size), w = s * 0.24;
                Vec3 p = h.add(d.scale(s)).add(gauss() * w * 0.6, gauss() * w * 0.6, gauss() * w * 0.6), v = h.subtract(p).normalize().scale(s / 13);
                int n = this.r.nextInt(4);
                Bit b = n == 0 ? new Bit(Bit.Look.SMOKE, p.x, p.y, p.z, 13).go(v.x, v.y, v.z).big(0.7, -0.05).paint(0xB8B090, 0.26).air(0, 1) : Bit.cell(n == 1 ? Bit.LEAF : n == 2 ? Bit.AUTUMN : Bit.CRUMB, p.x, p.y, p.z, 13, 0xFFFFFF).go(v.x, v.y, v.z).air(0, 1).turn(this.r.nextDouble() * 6, gauss() * 0.4);
                b.hits = false;
                b.flutter = 0;
                b.dim = Math.max(0.4f, lit(p.x, p.y, p.z));
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null) {
                return;
            }
            float t = this.age + pt, a = Math.min(1, t / 8) * Math.min(1, (this.life - t) / 5);
            Vec3 h = mouth(e, pt), d = e.getViewVector(pt), s = new Vec3(-d.z, 0, d.x).normalize(), u = s.cross(d);
            boolean mine = own(e);
            for (int i = 0; i < 70; i++) {
                // all of it goes the same way, round and in
                float v = 1 - (this.k[i * 4] + t * (0.05f + 0.04f * this.k[i * 4 + 1])) % 1, w = Math.max(0, v - 0.09f), f = Mth.sin(v * Mth.PI);
                double an = this.k[i * 4 + 2] * 6.28, wide = 0.10 + 0.30 * this.k[i * 4 + 3];
                Vec3 p = on(h, d, s, u, v, an, wide), q = on(h, d, s, u, w, an, wide);
                if (mine && v < 0.12f) {
                    continue;
                }
                g.strip(Pen.Tex.BEAM, p.x, p.y, p.z, q.x, q.y, q.z, 0.015f + 0.05f * v, 0.01f + 0.05f * w, 0, 1, Pen.argb(0xF4F0D0, 0), Pen.argb(0xF4F0D0, a * f * 0.42f));
            }
            for (int i = 0; i < 3; i++) {
                Vec3[] p = new Vec3[26];
                for (int j = 0; j < p.length; j++) {
                    p[j] = on(h, d, s, u, (j + 1) / 26f, i * 2.09 - t * 0.32, 0.26);
                }
                g.ribbon(Pen.Tex.MIST_LIGHT, p, 1, mine ? 0.5f : 0.9f, 1, t * 0.05f, 0.1f, 0xC8C49A, a * (mine ? 0.10f : 0.26f));
            }
            if (!mine) {
                soft(g, h.x, h.y, h.z, 0.30f, Pen.argb(0x000000, a));
            }
        }

        private Vec3 on(Vec3 h, Vec3 d, Vec3 s, Vec3 u, float v, double an, double wide) {
            double far = v * this.size, r = far * wide, q = an + v * 3.2;
            return h.add(d.scale(far)).add(s.scale(Math.cos(q) * r)).add(u.scale(Math.sin(q) * r));
        }
    }

    static final class Ribs extends Live {
        private static final int PAIRS = 7;
        private final double an;
        private int light;

        Ribs(FxMsg m, ClientLevel l) {
            super(m, l);
            this.an = (m.seed() & 1023) / 1023.0 * Math.PI;
        }

        private static double tall(int i) {
            return new double[] { 0.62, 0.84, 0.97, 1.0, 0.95, 0.82, 0.62 }[i];
        }

        private float up(float t) {
            return ease(Mth.clamp((t - 4) / 30, 0, 1)) * (1 - smooth((t - this.life + 24) / 24));
        }

        @Override
        void tick() {
            this.light = light(this, this.a.add(0, 3, 0), 4);
            if (this.age < 34 || this.age > this.life - 24) {
                int c = dust(this.a.x, this.a.y, this.a.z);
                for (int i = 0; i < 7; i++) {
                    Vec3 p = foot(this.r.nextInt(PAIRS), this.r.nextBoolean() ? 1 : -1);
                    Bit b = new Bit(Bit.Look.SMOKE, p.x + gauss() * 0.4, p.y + 0.2, p.z + gauss() * 0.4, 34).go(gauss() * 0.05, 0.08, gauss() * 0.05).big(0.8, 0.05).paint(c, 0.5).turn(this.r.nextDouble() * 6, 0.03);
                    b.dim = Math.max(0.35f, lit(p.x, p.y + 1, p.z));
                    add(b);
                    add(Bit.cell(Bit.CRUMB, p.x, p.y + 0.2, p.z, 34, c).go(gauss() * 0.12, 0.3 + this.r.nextDouble() * 0.2, gauss() * 0.12));
                }
            }
        }

        private Vec3 foot(int i, int e) {
            double along = (i - 3) * this.size * 0.235, out = e * this.size * 0.80 * tall(i), c = Math.cos(this.an), s = Math.sin(this.an), x = this.a.x + c * along - s * out, z = this.a.z + s * along + c * out, y = top(x, this.a.y + 3, z);
            return new Vec3(x, Double.isNaN(y) ? this.a.y : Mth.clamp(y, this.a.y - 4, this.a.y + 4), z);
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, up = up(t), when = this.m.x();
            // open like a hand, and then not
            float shut = t < when ? 0.10f * smooth((t - 34) / (when - 40)) : 1, snap = t < when - 5 ? shut : Mth.lerp(ease(Mth.clamp((t - when + 5) / 5, 0, 1)), 0.10f, 1), chew = t > when + 4 ? 0.06f * Math.max(0, Mth.sin((t - when) * 0.45f)) : 0;
            for (int i = 0; i < PAIRS; i++) {
                for (int e = -1; e <= 1; e += 2) {
                    Vec3 p = foot(i, e);
                    float s = (float) (this.size * tall(i));
                    poses.pushPose();
                    poses.translate(p.x - cam.x, p.y - cam.y - (1 - up) * s * 1.1, p.z - cam.z);
                    poses.mulPose(Axis.YP.rotation((float) (-this.an + (e > 0 ? Math.PI : 0))));
                    poses.mulPose(Axis.XP.rotation(-0.80f * (1 - snap) - chew));
                    poses.scale(s, s, s);
                    Things.mesh("rib", poses, to, this.light, 1, 1, 1, 1);
                    poses.popPose();
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = up(t);
            stain(g, this.a.x, this.a.y + 0.12, this.a.z, this.size * 1.5, Pen.argb(0x0A0804, a * 0.85f));
        }
    }

    // --- somebody laughing ---------------------------------------------------------------------------------------------------

    static final class Word extends Live {
        Word(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 on(float t) {
            float u = ease(Math.min(1, t / this.life)) * 0.35f + Math.min(1, t / this.life) * 0.65f;
            return this.a.lerp(this.b, u);
        }

        @Override
        void tick() {
            Vec3 p = on(this.age);
            add(Bit.cell(Bit.SPARK, p.x + gauss() * this.size * 0.5, p.y + gauss() * this.size * 0.3, p.z + gauss() * this.size * 0.5, 14, this.m.c1()));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size * (0.35f + 0.65f * ease(Math.min(1, t / 4))) * Mth.clamp((this.life - t) / 4, 0, 1);
            if (s < 0.02f) {
                return;
            }
            Vec3 p = on(t);
            double dx = cam.x - p.x, dy = cam.y - p.y, dz = cam.z - p.z;
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz)));
            poses.mulPose(Axis.XP.rotation((float) -Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 0.8f));
            poses.mulPose(Axis.ZP.rotation(0.22f * Mth.sin(t * 0.75f + this.m.seed() % 5)));
            // it shakes, as people do
            poses.scale(s * (1 + 0.10f * Mth.sin(t * 1.5f)), s * (1 - 0.10f * Mth.sin(t * 1.5f)), s);
            int c = this.m.c1();
            Things.mesh("wordha", poses, to, LightTexture.FULL_BRIGHT, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = on(this.age + pt);
            g.glow(p.x, p.y, p.z, this.size * 1.5f, this.m.c1(), 0.35f);
        }
    }

    static final class Fool extends Live {
        Fool(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
            } else if (this.age % 9 == 0) {
                add(Bit.cell(Bit.GLINT, e.getX() + gauss() * 0.4, e.getY() + e.getBbHeight() + 0.3, e.getZ() + gauss() * 0.4, 20, 0xFFE27A));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                return;
            }
            float t = this.age + pt, k = Math.min(1, t / 7), s = Mth.clamp(e.getBbWidth() * 0.62f, 0.26f, 2.4f) * (k < 1 ? k * (1 + 0.5f * Mth.sin(k * Mth.PI)) : 1) * Math.min(1, (this.life - t) / 6);
            if (s < 0.02f) {
                return;
            }
            Vec3 p = e.getPosition(pt);
            float small = Smalls.size(e, pt);
            poses.translate(p.x - cam.x, p.y + e.getBbHeight() * (0.985 + 0.35 * (1 - k)) - cam.y, p.z - cam.z);
            poses.mulPose(Axis.YP.rotationDegrees(-(e instanceof LivingEntity o ? Mth.rotLerp(pt, o.yHeadRotO, o.yHeadRot) : e.getYRot())));
            poses.mulPose(Axis.ZP.rotation(0.09f * Mth.sin(t * 0.33f)));
            poses.mulPose(Axis.XP.rotation(0.07f * Mth.sin(t * 0.27f)));
            poses.scale(s * Math.min(1, small + 0.2f), s, s);
            Things.mesh("foolhat", poses, to, light(this, p.add(0, 1, 0), 6), 1, 1, 1, 1);
        }
    }

    static final class Cart extends Live {
        private double y = Double.NaN, yo, tilt, tilto;
        private float lit = 1;

        Cart(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 on(float t) {
            return this.a.add(this.b.scale(Math.min(1, t / this.life)));
        }

        @Override
        void tick() {
            Vec3 p = on(this.age + 1), f = this.b.normalize(), fr = p.add(f.scale(2.4)), bk = p.subtract(f.scale(2.4));
            double h = Double.isNaN(this.y) ? this.a.y : this.y, q = top(fr.x, h + 2.5, fr.z), w = top(bk.x, h + 2.5, bk.z);
            q = Double.isNaN(q) ? h : q;
            w = Double.isNaN(w) ? h : w;
            this.yo = h;
            this.y = h + Mth.clamp((q + w) / 2 - h, -0.6, 0.7);
            this.tilto = this.tilt;
            this.tilt += (Mth.clamp(Math.atan2(q - w, 4.8), -0.5, 0.5) - this.tilt) * 0.4;
            this.lit = lit(p.x, this.y + 2, p.z);
            Vec3 s = new Vec3(-f.z, 0, f.x);
            int c = dust(p.x, this.y, p.z);
            for (int i = 0; i < 8; i++) {
                Vec3 o = bk.add(s.scale((i % 2 == 0 ? 2.6 : -2.6) + gauss() * 0.3));
                Bit b = new Bit(Bit.Look.SMOKE, o.x, this.y + 0.3, o.z, 34).go(gauss() * 0.05 - f.x * 0.05, 0.07, gauss() * 0.05 - f.z * 0.05).big(0.9, 0.07).paint(c, 0.5).turn(this.r.nextDouble() * 6, 0.03);
                b.dim = Math.max(0.35f, this.lit);
                add(b);
                add(Bit.cell(Bit.CRUMB, o.x, this.y + 0.2, o.z, 24, c).go(gauss() * 0.1 - f.x * 0.1, 0.22, gauss() * 0.1 - f.z * 0.1));
            }
            // and smoke from the chimney: somebody is still at home
            Vec3 o = p.add(s.scale(-1.2)).subtract(f.scale(1.3));
            add(new Bit(Bit.Look.SMOKE, o.x, this.y + 7.2, o.z, 40).go(gauss() * 0.02, 0.10, gauss() * 0.02).big(0.5, 0.05).paint(0xE8E8E8, 0.45).turn(this.r.nextDouble() * 6, 0.03));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (Double.isNaN(this.y)) {
                return;
            }
            float t = this.age + pt, s = this.size * smooth(t / 5) * (t > this.life - 2 ? Math.max(0.01f, (this.life - t) / 2) : 1), roll = (float) (this.b.length() * t / this.life / 1.15);
            Vec3 p = on(t);
            int light = LightTexture.pack(5, Math.max(4, (int) (this.lit * 15)));
            double jolt = 0.07 * Math.abs(Math.sin(t * 1.1)) + 0.04 * Math.sin(t * 2.3);
            poses.translate(p.x - cam.x, Mth.lerp(pt, this.yo, this.y) - cam.y, p.z - cam.z);
            yaw(poses, this.b);
            poses.scale(s, s, s);
            poses.mulPose(Axis.XP.rotation((float) -Mth.lerp(pt, this.tilto, this.tilt)));
            for (int i = 0; i < 4; i++) {
                poses.pushPose();
                poses.translate(i % 2 == 0 ? 2.72 : -2.72, 1.12, i < 2 ? 2.1 : -2.1);
                poses.scale(1.15f, 1.15f, 1.15f);
                poses.mulPose(Axis.XP.rotation(roll + i));
                Things.mesh("cartwheel", poses, to, light, 1, 1, 1, 1);
                poses.popPose();
            }
            poses.translate(0, jolt, 0);
            poses.mulPose(Axis.ZP.rotation(0.035f * Mth.sin(t * 0.9f)));
            Things.mesh("carthouse", poses, to, light, 1, 1, 1, 1);
        }
    }

    // --- things that hold together -------------------------------------------------------------------------------------------

    static final class Pattern extends Live {
        private static final int N = 620;
        private final double[] from = new double[N * 3], to = new double[N * 3];
        private final float[] glow = new float[N];
        private int n;

        Pattern(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            // sand on a drum: it can only lie still along the lines
            for (int i = 0; i < 9000 && this.n < N; i++) {
                double an = this.r.nextDouble() * 6.2832, q = Math.sqrt(this.r.nextDouble()), x = Math.cos(an) * q, z = Math.sin(an) * q, h = Math.abs(Fx.hum(x, z, this.m.x()));
                if (h > 0.10) {
                    continue;
                }
                double y = top(this.a.x + x * this.size, this.a.y + 2, this.a.z + z * this.size);
                if (Double.isNaN(y) || Math.abs(y - this.a.y) > 5) {
                    continue;
                }
                int j = this.n++ * 3;
                this.to[j] = this.a.x + x * this.size;
                this.to[j + 1] = y + 0.07;
                this.to[j + 2] = this.a.z + z * this.size;
                this.from[j] = this.to[j] + gauss() * 1.4;
                this.from[j + 1] = y + 0.07 + this.r.nextDouble() * 0.7;
                this.from[j + 2] = this.to[j + 2] + gauss() * 1.4;
                this.glow[this.n - 1] = 0.55f + 0.45f * this.r.nextFloat();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = ease(Math.min(1, t / 11)), a = Math.min(1, t / 4) * Math.min(1, (this.life - t) / 8);
            for (int i = 0; i < this.n; i++) {
                int j = i * 3;
                double x = Mth.lerp(k, this.from[j], this.to[j]), y = Mth.lerp(k, this.from[j + 1], this.to[j + 1]) + 0.03 * Math.sin(t * 2.4 + i), z = Mth.lerp(k, this.from[j + 2], this.to[j + 2]);
                float s = 0.20f + 0.16f * this.glow[i];
                Forces.flat(g, Pen.Tex.GLOW, x, y, z, s, 0, Pen.argb(i % 3 == 0 ? 0xFFFFFF : this.m.c2(), a * this.glow[i]));
                if (i % 2 == 0) {
                    Forces.flat(g, Pen.Tex.GLOW, x, y, z, s * 2.6f, 0, Pen.argb(this.m.c1(), a * 0.32f * this.glow[i]));
                }
            }
            for (int i = 0; i < 4; i++) {
                float u = (t * 0.045f + i * 0.25f) % 1;
                g.ribbon(Pen.Tex.BEAM, ring(this.a.x, this.a.y + 0.12, this.a.z, this.size * u, 44), 1, 0.10f, 1, 0, 0.1f, this.m.c1(), a * (1 - u) * 0.45f);
            }
            g.ribbon(Pen.Tex.BEAM, ring(this.a.x, this.a.y + 0.14, this.a.z, this.size, 60), 1, 0.13f, 1, 0, 0.1f, this.m.c2(), a * 0.8f);
        }
    }

    static final class Spheres extends Live {
        private static final int[] TINT = { 0xD8D8E8, 0xE8B07A, 0xFFE8B8, 0xFFB830, 0xE0603A, 0xE8C89A, 0xB8D0D8 };
        private static final double[] BIG = { 0.95, 1.15, 1.5, 2.5, 1.35, 2.1, 1.8 };

        Spheres(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 on(int i, float t) {
            double far = this.size * (0.30 + 0.10 * i), an = this.m.seed() % 9 + i * 2.4 + t * (0.052 - 0.0052 * i), k = smooth((t - this.m.x() + 44) / 40);
            // one above the other, when it's time
            Vec3 round = new Vec3(Math.cos(an) * far, 0.9 * Math.sin(an * 2 + i), Math.sin(an) * far), line = new Vec3(0, (3 - i) * 3.6 + 2, 0);
            return this.a.add(round.lerp(line, k));
        }

        @Override
        void tick() {
            for (int i = 0; i < 7; i++) {
                Vec3 p = on(i, this.age);
                add(Bit.cell(Bit.GLINT, p.x + gauss() * 0.5, p.y + gauss() * 0.5, p.z + gauss() * 0.5, 34, TINT[i]));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, a = smooth(t / 16) * smooth((this.life - t) / 16), hot = Mth.clamp((t - this.m.x()) / 6, 0, 1);
            if (a < 0.02f) {
                return;
            }
            for (int i = 0; i < 7; i++) {
                Vec3 p = on(i, t);
                float s = (float) BIG[i] * a;
                int c = TINT[i];
                float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
                poses.pushPose();
                poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                poses.mulPose(Axis.ZP.rotation(0.3f + 0.1f * i));
                poses.mulPose(Axis.YP.rotation(t * 0.03f + i));
                poses.scale(s, s, s);
                Things.mesh("sphere", poses, to, LightTexture.FULL_BRIGHT, r, g, b, 1);
                float q = i == 3 ? 0.75f : 0.10f + 0.6f * hot;
                Things.burning("sphere", poses, to, r * q, g * q, b * q);
                if (i == 5) {
                    Things.mesh("planetring", poses, to, LightTexture.FULL_BRIGHT, 1, 0.92f, 0.78f, 1);
                }
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 16) * smooth((this.life - t) / 16), k = smooth((t - this.m.x() + 44) / 40);
            for (int i = 0; i < 7; i++) {
                Vec3 p = on(i, t);
                g.glow(p.x, p.y, p.z, (float) BIG[i] * (i == 3 ? 3.6f : 2.2f), TINT[i], a * (i == 3 ? 0.7f : 0.35f));
                if (k < 1) {
                    // the glass it goes round on
                    g.ribbon(Pen.Tex.BEAM, ring(this.a.x, this.a.y, this.a.z, this.size * (0.30 + 0.10 * i), 72), 1, 0.07f, 1, 0, 0.05f, i % 2 == 0 ? this.m.c1() : this.m.c2(), a * (1 - k) * 0.65f);
                }
                if (i > 0 && k > 0.6f) {
                    Vec3 q = on(i - 1, t);
                    g.strip(Pen.Tex.BEAM, q.x, q.y, q.z, p.x, p.y, p.z, 0.25f, 0.25f, 0, 1, Pen.argb(this.m.c1(), a * (k - 0.6f) * 2), Pen.argb(this.m.c1(), a * (k - 0.6f) * 2));
                }
            }
            if (t > this.m.x()) {
                float h = Mth.clamp(1 - (t - this.m.x()) / 30, 0, 1);
                g.shine(Pen.Tex.RAYS, this.a.x, this.a.y, this.a.z, 26, t * 0.01f, Pen.argb(this.m.c1(), h * 0.7f));
            }
        }
    }

    static final class Twine extends Live {
        private int light;

        Twine(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            this.light = light(this, this.a.add(0, 1, 0), 5);
            if (this.age < 8) {
                int c = dust(this.a.x, this.a.y, this.a.z);
                for (int i = 0; i < 4; i++) {
                    double an = this.r.nextDouble() * 6.28;
                    add(Bit.cell(Bit.CRUMB, this.a.x + Math.cos(an) * this.size, this.a.y + 0.1, this.a.z + Math.sin(an) * this.size, 24, c).go(Math.cos(an) * 0.08, 0.25, Math.sin(an) * 0.08));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, when = this.m.x(), up = ease(Math.min(1, t / when)), shut = smooth((t - when + 5) / 6), end = smooth((this.life - t) / 10);
            float pulse = t > when ? 0.06f * Math.max(0, Mth.sin((t - when) * 0.52f)) : 0, r = this.size * (1.55f - 0.60f * shut - pulse);
            poses.translate(this.a.x - cam.x, this.a.y - cam.y - (1 - up * end) * 2.6 * this.size, this.a.z - cam.z);
            poses.mulPose(Axis.YP.rotation(-6.4f * up - 0.02f * t));
            poses.scale(r, Math.max(0.9f, this.size * 0.95f), r);
            Things.mesh("twine", poses, to, this.light, 1, 1, 1, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = Mth.clamp(1 - Math.abs(t - this.m.x()) / 9, 0, 1);
            g.glow(this.a.x, this.a.y + 1.1, this.a.z, 2.6f * this.size, this.m.c1(), 0.16f + 0.5f * k);
        }
    }

    static final class Collar extends Live {
        Collar(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
            } else if (this.age % 3 == 0) {
                add(Bit.cell(Bit.GLINT, e.getX() + gauss() * e.getBbWidth() * 0.5, e.getY() + e.getBbHeight() * 0.75, e.getZ() + gauss() * e.getBbWidth() * 0.5, 22, this.r.nextInt(3) == 0 ? 0xFF4A6A : 0xFFE27A));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                return;
            }
            float t = this.age + pt, k = Math.min(1, t / 8), s = Mth.clamp(e.getBbWidth() * 0.62f, 0.3f, 3) * (1 + 1.2f * (1 - ease(k))) * Math.min(1, (this.life - t) / 6);
            Vec3 p = e.getPosition(pt);
            poses.translate(p.x - cam.x, p.y + e.getBbHeight() * (0.76 + 0.6 * (1 - ease(k))) - cam.y, p.z - cam.z);
            poses.mulPose(Axis.YP.rotationDegrees(-(e instanceof LivingEntity o ? Mth.rotLerp(pt, o.yBodyRotO, o.yBodyRot) : e.getYRot())));
            poses.mulPose(Axis.XP.rotation(0.20f + 0.03f * Mth.sin(t * 0.3f)));
            poses.scale(s, s, s);
            Things.mesh("necklace", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e != null && e.isAlive()) {
                Vec3 p = e.getPosition(pt);
                float t = this.age + pt, beat = t % 24;
                g.glow(p.x, p.y + e.getBbHeight() * 0.72, p.z, e.getBbWidth() * 1.7f, beat > 9 && beat < 16 ? 0xFF3A5A : 0xFFD070, beat > 9 && beat < 16 ? 0.8f : 0.32f);
            }
        }
    }

    // --- things that don't ---------------------------------------------------------------------------------------------------

    static final class Closing extends Live {
        Closing(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private double far(float t) {
            float u = Math.min(1, t / this.life);
            return this.size * (1 - u * u);
        }

        @Override
        void tick() {
            double r = far(this.age);
            int n = (int) Math.min(46, 8 + r * 2.2);
            for (int i = 0; i < n; i++) {
                double an = this.r.nextDouble() * 6.2832, x = this.a.x + Math.cos(an) * r, z = this.a.z + Math.sin(an) * r, y = top(x, this.a.y + 3, z);
                if (Double.isNaN(y)) {
                    y = this.a.y;
                }
                double v = 0.16 + r * 0.02;
                if (i % 3 == 0) {
                    add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.EMBER : Bit.CRUMB, x, y + this.r.nextDouble() * 1.6, z, 18, dust(x, y, z)).go(-Math.cos(an) * v * 2, 0.10, -Math.sin(an) * v * 2));
                } else {
                    Bit b = new Bit(Bit.Look.SMOKE, x, y + 0.3 + this.r.nextDouble(), z, 20).go(-Math.cos(an) * v, 0.03, -Math.sin(an) * v).big(0.8 + this.size * 0.02, 0.03).paint(dust(x, y, z), 0.5).turn(this.r.nextDouble() * 6, 0.04);
                    b.dim = Math.max(0.35f, lit(x, y + 1, z));
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = Math.min(1, t / 3) * Math.min(1, (this.life - t) / 3);
            double r = far(t), in = Math.max(0, r - 1.6 - this.size * 0.07);
            int n = 52;
            for (int i = 0; i < n; i++) {
                double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n, h = 1.6 + this.size * 0.05;
                // a wall that leans the way it's going
                g.quad(Pen.Tex.MIST_LIGHT, this.a.x + Math.cos(a0) * r, this.a.y + 0.05, this.a.z + Math.sin(a0) * r, i * 0.25f, 0, Pen.argb(this.m.c1(), a * 0.9f), this.a.x + Math.cos(a0) * in, this.a.y + h, this.a.z + Math.sin(a0) * in, i * 0.25f, 0.6f, Pen.argb(this.m.c2(), 0), this.a.x + Math.cos(a1) * in, this.a.y + h, this.a.z + Math.sin(a1) * in, i * 0.25f + 0.25f, 0.6f, Pen.argb(this.m.c2(), 0),
                        this.a.x + Math.cos(a1) * r, this.a.y + 0.05, this.a.z + Math.sin(a1) * r, i * 0.25f + 0.25f, 0, Pen.argb(this.m.c1(), a * 0.9f));
                if (i % 2 == 0) {
                    double r2 = r + 2 + this.size * 0.16;
                    g.strip(Pen.Tex.BEAM, this.a.x + Math.cos(a0) * r2, this.a.y + 0.2, this.a.z + Math.sin(a0) * r2, this.a.x + Math.cos(a0) * r, this.a.y + 0.2, this.a.z + Math.sin(a0) * r, 0.02f, 0.14f, 0, 1, Pen.argb(this.m.c1(), 0), Pen.argb(this.m.c1(), a * 0.7f));
                }
            }
            g.ribbon(Pen.Tex.BEAM, ring(this.a.x, this.a.y + 0.2, this.a.z, r, 60), 1, 0.22f, 1, 0, 0.1f, 0xFFFFFF, a * 0.8f);
            g.glow(this.a.x, this.a.y + 0.8, this.a.z, 1 + this.size * 0.18f * (1 - (float) (r / this.size)), this.m.c1(), a * 0.8f);
        }
    }

    static final class Ball extends Live {
        private final Vec3[] been = new Vec3[12];

        Ball(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 on(Entity e, float t, float pt) {
            return e.getPosition(pt).add(Fx.ball(Math.max(0, t), this.life, this.size));
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            Vec3 p = on(e, this.age, 1);
            System.arraycopy(this.been, 0, this.been, 1, this.been.length - 1);
            this.been[0] = p;
            double y = top(p.x, p.y + 1, p.z);
            if (!Double.isNaN(y) && p.y - y < 2.4 * this.size) {
                int c = dust(p.x, y, p.z);
                for (int i = 0; i < 3; i++) {
                    Bit b = new Bit(Bit.Look.SMOKE, p.x + gauss() * 0.6, y + 0.2, p.z + gauss() * 0.6, 26).go(gauss() * 0.05, 0.06, gauss() * 0.05).big(0.6 * this.size, 0.05).paint(c, 0.45).turn(this.r.nextDouble() * 6, 0.04);
                    b.dim = Math.max(0.35f, lit(p.x, y + 1, p.z));
                    add(b);
                }
            }
            add(Bit.cell(Bit.EMBER, p.x + gauss() * 0.5, p.y + gauss() * 0.5, p.z + gauss() * 0.5, 22, 0xFFFFFF));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (e == null || !e.isAlive() || this.age >= this.life - 1) {
                return;
            }
            float t = this.age + pt, s = 1.15f * this.size * smooth(t / 5);
            Vec3 p = on(e, t, pt), o = e.getPosition(pt), hand = o.add(0, e.getBbHeight() * 1.13, 0);
            int light = light(this, p.add(0, 0.6, 0), 4);
            poses.pushPose();
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.mulPose(Axis.YP.rotation((float) -Math.atan2(p.z - o.z, p.x - o.x)));
            poses.mulPose(Axis.XP.rotation(t * 0.07f));
            poses.scale(s, s, s);
            Things.mesh("ironball", poses, to, light, 1, 1, 1, 1);
            poses.popPose();
            // the chain lags behind the ball a little, and hangs a little
            Vec3 d = p.subtract(hand), before = on(e, t - 3, pt).subtract(p).scale(0.16);
            double len = Math.max(0.5, d.length() - s * 0.95);
            int n = Mth.clamp((int) (len / (0.36 * this.size)), 3, 34);
            Vec3 was = hand;
            float k = (float) (len / n) * 1.38f;
            for (int i = 1; i <= n; i++) {
                double u = i / (double) n, bow = Math.sin(u * Math.PI);
                Vec3 q = hand.add(d.scale(u * len / d.length())).add(before.scale(bow)).add(0, -0.5 * this.size * bow, 0), v = q.subtract(was), c = was.add(v.scale(0.5));
                poses.pushPose();
                poses.translate(c.x - cam.x, c.y - cam.y, c.z - cam.z);
                yaw(poses, v);
                poses.mulPose(Axis.XP.rotation((float) -Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z))));
                poses.mulPose(Axis.ZP.rotation(i % 2 * Mth.HALF_PI + 0.3f));
                poses.scale(k, k, k);
                Things.mesh("chainlink", poses, to, light, 1, 1, 1, 1);
                poses.popPose();
                was = q;
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null || this.been[this.been.length - 1] == null) {
                return;
            }
            Vec3[] q = this.been.clone();
            q[0] = on(e, this.age + pt, pt);
            g.ribbon(Pen.Tex.BEAM, q, 1, 0.9f * this.size, 0.1f, 0, 0.08f, this.m.c1(), 0.38f);
            g.glow(q[0].x, q[0].y, q[0].z, 2.2f * this.size, 0xFF6A2A, 0.35f);
        }
    }

    static final class Domino extends Live {
        /** On which tick the first one goes. The same as where it's worked out whom they fall on. */
        private static final int FIRST = 16;
        private double[] y;

        Domino(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 foot(int i) {
            return this.a.add(this.b.scale(Fx.stride(i)));
        }

        @Override
        void start() {
            this.y = new double[Mth.clamp(this.m.x(), 1, 24)];
            double was = this.a.y;
            for (int i = 0; i < this.y.length; i++) {
                // up a hill, but not up on to a roof: houses don't stop them
                Vec3 p = foot(i);
                double t = top(p.x, was - 1.4, p.z);
                was = this.y[i] = Double.isNaN(t) ? was : t;
            }
        }

        /** How far over it is: slowly, and then not slowly at all. */
        private float over(int i, float t) {
            float u = Mth.clamp((t - FIRST - this.m.c2() * i) / 11, 0, 1), last = i == this.y.length - 1 ? 1.5708f : 1.38f;
            float k = u * u * u;
            // it bounces once
            float b = t - FIRST - this.m.c2() * i - 11;
            return last * k - (b > 0 ? 0.05f * Math.abs(Mth.sin(b * 0.55f)) * (float) Math.exp(-b * 0.22f) : 0);
        }

        @Override
        void tick() {
            for (int i = 0; i < this.y.length; i++) {
                int up = this.age - 2 - i, down = this.age - FIRST - this.m.c2() * i - 10;
                double h = this.size * Fx.tall(i);
                Vec3 p = foot(i), f = this.b.normalize(), s = new Vec3(-f.z, 0, f.x);
                if (up >= 0 && up < 8 || down >= 0 && down < 3) {
                    int c = dust(p.x, this.y[i], p.z);
                    for (int j = 0; j < (down >= 0 ? 16 : 3); j++) {
                        Vec3 q = p.add(s.scale(rnd(-0.32, 0.32) * h)).add(down >= 0 ? f.scale(rnd(0.1, 1.05) * h) : Vec3.ZERO);
                        Bit b = new Bit(Bit.Look.SMOKE, q.x, this.y[i] + 0.3, q.z, 34).go(gauss() * 0.09, 0.06, gauss() * 0.09).big(0.18 * h, 0.05).paint(c, 0.55).turn(this.r.nextDouble() * 6, 0.03);
                        b.dim = Math.max(0.35f, lit(q.x, this.y[i] + 1, q.z));
                        add(b);
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, end = smooth((t - this.life + 26) / 26);
            for (int i = 0; i < this.y.length; i++) {
                float h = (float) (this.size * Fx.tall(i)), up = ease(Mth.clamp((t - 2 - i) / 9, 0, 1));
                if (up <= 0) {
                    continue;
                }
                Vec3 p = foot(i);
                poses.pushPose();
                poses.translate(p.x - cam.x, this.y[i] - cam.y - (1 - up) * h * 1.05 - end * h * 0.24, p.z - cam.z);
                yaw(poses, this.b);
                // over its front edge
                poses.translate(0, 0, 0.075 * h);
                poses.mulPose(Axis.XP.rotation(over(i, t)));
                poses.translate(0, 0, -0.075 * h);
                poses.scale(h, h, h);
                Things.mesh("slab", poses, to, light(this, new Vec3(p.x, this.y[i] + 2, p.z), 4), 1, 1, 1, 1);
                poses.popPose();
            }
        }
    }

    static final class Rubble extends Live {
        private static final Map<Integer, Rubble> NOW = new HashMap<>();

        Rubble(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            NOW.values().removeIf(o -> o.age >= o.life || o.level != this.level);
            if (this.m.x() == 0) {
                NOW.remove(this.m.c2());
            } else {
                NOW.put(this.m.c2(), this);
            }
        }

        private Entity mine() {
            return this.level.getEntity(this.m.c2());
        }

        @Override
        void tick() {
            Entity e = mine();
            if (this.m.x() > 0 && (e == null || !e.isAlive() || NOW.get(this.m.c2()) != this)) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            if (this.m.x() > 0 && this.age % 2 == 0) {
                Vec3 p = on(e, this.r.nextInt(this.m.x()), this.age, 1);
                Bit b = Bit.cell(Bit.CRUMB, p.x + gauss() * 0.4, p.y - 0.4, p.z + gauss() * 0.4, 30, 0xC8BCA8);
                b.dim = Math.max(0.4f, lit(p.x, p.y, p.z));
                add(b);
            }
        }

        private Vec3 on(Entity e, int i, float t, float pt) {
            double an = i * Math.PI * 2 / Math.max(1, this.m.x()) + t * 0.062, up = smooth((t - i * 1.2f) / 14), r = this.size * (1.25 - 0.25 * up);
            return e.getPosition(pt).add(Math.cos(an) * r, (1.0 + i % 3 * 0.75 + 0.16 * Math.sin(t * 0.11 + i * 2)) * up * e.getBbHeight() / 1.8 - (1 - up) * 1.2, Math.sin(an) * r);
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = mine();
            if (e == null || !e.isAlive() || NOW.get(this.m.c2()) != this) {
                return;
            }
            float t = this.age + pt;
            for (int i = 0; i < this.m.x(); i++) {
                Vec3 p = on(e, i, t, pt);
                float s = (0.58f + 0.16f * (i * 7 % 5) / 4f) * this.size / 3.6f;
                poses.pushPose();
                poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                poses.mulPose(Axis.YP.rotation(t * 0.05f + i));
                poses.mulPose(Axis.XP.rotation(t * 0.037f + i * 2));
                poses.scale(s, s, s);
                Things.mesh("boulder", poses, to, light(this, p, 4), 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = mine();
            if (e == null || !e.isAlive() || this.m.x() == 0) {
                return;
            }
            Vec3 p = e.getPosition(pt);
            float t = this.age + pt;
            Forces.flat(g, Pen.Tex.GLOW, p.x, p.y + 0.08, p.z, this.size * 1.2f, 0, Pen.argb(this.m.c1(), 0.34f * Math.min(1, t / 10)));
        }
    }

    private Forgotten() {
    }
}
