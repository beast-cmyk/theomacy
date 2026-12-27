package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.theomachy.god.Fx;
import com.theomachy.net.FxMsg;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** What the oldest gods bring: figures of light, holes in the world, night with its stars, tornadoes, giant snakes and the chariot of the sun. */
final class Wonders {
    private static final float PI = (float) Math.PI;

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    // --- figures of light ----------------------------------------------------------------------------------------------------

    /** A clock, a witch's circle or a map of the stars, lying on the ground or hanging in the sky. */
    static final class Seal extends Live {
        private static final String[] HOURS = { "XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI" };
        private final Vec3 u, v;
        private float a, grown;

        Seal(FxMsg m, ClientLevel l) {
            super(m, l);
            Vec3 n = this.b.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : this.b.normalize();
            Vec3 s = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize();
            // the right way round for whoever it faces
            this.u = s.scale(-1);
            this.v = s.cross(n).normalize();
        }

        private Vec3 on(double x, double y) {
            return this.a().add(this.u.scale(x * this.size)).add(this.v.scale(y * this.size));
        }

        private Vec3 a() {
            return super.a;
        }

        private void line(Pen g, double x0, double y0, double x1, double y1, double w, int c, float al) {
            double dx = x1 - x0, dy = y1 - y0, l = Math.max(1.0E-6, Math.hypot(dx, dy)), nx = -dy / l * w, ny = dx / l * w;
            Vec3 p = on(x0 + nx, y0 + ny), q = on(x0 - nx, y0 - ny), r = on(x1 - nx, y1 - ny), s = on(x1 + nx, y1 + ny);
            int k = Pen.argb(c, al * this.a);
            float len = (float) (l / w * 0.05);
            g.quad(Pen.Tex.BEAM, p.x, p.y, p.z, 0, 0, k, q.x, q.y, q.z, 1, 0, k, r.x, r.y, r.z, 1, len, k, s.x, s.y, s.z, 0, len, k);
        }

        /** Part of a circle, from one angle to another. */
        private void arc(Pen g, double cx, double cy, double r, double w, double from, double to, int c, float al) {
            int n = Math.max(3, (int) (Math.abs(to - from) * (r * 9 + 7)));
            int k = Pen.argb(c, al * this.a);
            Vec3 p = null, q = null;
            for (int i = 0; i <= n; i++) {
                double an = from + (to - from) * i / n, x = Math.sin(an), y = Math.cos(an);
                Vec3 o = on(cx + x * (r + w), cy + y * (r + w)), e = on(cx + x * (r - w), cy + y * (r - w));
                if (p != null) {
                    float v0 = i * 0.21f, v1 = v0 + 0.21f;
                    g.quad(Pen.Tex.BEAM, p.x, p.y, p.z, 0, v0, k, q.x, q.y, q.z, 1, v0, k, e.x, e.y, e.z, 1, v1, k, o.x, o.y, o.z, 0, v1, k);
                }
                p = o;
                q = e;
            }
        }

        private void ring(Pen g, double r, double w, int c, float al) {
            arc(g, 0, 0, r, w, 0, Math.PI * 2 * this.grown, c, al);
        }

        /** A line given by how far out and which way round each end is. */
        private void ray(Pen g, double an, double r0, double r1, double off, double w, int c, float al) {
            double s = Math.sin(an), o = Math.cos(an);
            line(g, s * r0 + o * off, o * r0 - s * off, s * r1 + o * off, o * r1 - s * off, w, c, al);
        }

        private void numeral(Pen g, String t, double an, double r, double h, int c, float al) {
            double wide = 0;
            for (char k : t.toCharArray()) {
                wide += k == 'I' ? 0.32 : 0.72;
            }
            double x = -wide / 2 * h, s = Math.sin(an), o = Math.cos(an);
            for (char k : t.toCharArray()) {
                double w = (k == 'I' ? 0.32 : 0.72) * h, m = x + w / 2, e = w * 0.38;
                double[][] l = k == 'I' ? new double[][] { { m, 0, m, 1 } } : k == 'V' ? new double[][] { { m - e, 1, m, 0 }, { m + e, 1, m, 0 } } : new double[][] { { m - e, 1, m + e, 0 }, { m + e, 1, m - e, 0 } };
                for (double[] q : l) {
                    double y0 = r + (q[1] - 0.5) * h, y1 = r + (q[3] - 0.5) * h;
                    line(g, s * y0 + o * q[0], o * y0 - s * q[0], s * y1 + o * q[2], o * y1 - s * q[2], h * 0.075, c, al);
                }
                x += w;
            }
        }

        @Override
        void tick() {
            if (this.age % 2 == 0) {
                double an = this.r.nextDouble() * Math.PI * 2, d = rnd(0.5, 1);
                Vec3 p = on(Math.sin(an) * d, Math.cos(an) * d);
                add(Bit.cell(Bit.GLINT, p.x, p.y, p.z, 26, this.m.c1()).go(0, 0.05, 0).big(0.06 + this.size * 0.012, 0));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt;
            this.a = Math.min(1, t / 6) * Math.min(1, (this.life - t) / 14);
            this.grown = smooth(t / 16);
            int c = this.m.c1(), d = this.m.c2(), x = this.m.x();
            Vec3 m = a(), p0 = on(-1.15, -1.15), p1 = on(-1.15, 1.15), p2 = on(1.15, 1.15), p3 = on(1.15, -1.15);
            int k = Pen.argb(d, this.a * 0.34f);
            g.quad(Pen.Tex.GLOW, p0.x, p0.y, p0.z, 0, 0, k, p1.x, p1.y, p1.z, 0, 1, k, p2.x, p2.y, p2.z, 1, 1, k, p3.x, p3.y, p3.z, 1, 0, k);
            if (x == 1) {
                witch(g, t, c, d);
            } else if (x == 2) {
                stars(g, t, c, d);
            } else {
                clock(g, t, c, d, x);
            }
        }

        private void clock(Pen g, float t, int c, int d, int x) {
            ring(g, 1, 0.022, c, 1);
            ring(g, 0.94, 0.008, c, 0.8f);
            ring(g, 0.64, 0.012, d, 0.9f);
            ring(g, 0.16, 0.014, c, 0.9f);
            for (int i = 0; i < 60; i++) {
                if (i / 60f < this.grown) {
                    ray(g, i * Math.PI / 30, i % 5 == 0 ? 0.90 : 0.92, 0.985, 0, i % 5 == 0 ? 0.012 : 0.005, c, 0.9f);
                }
            }
            for (int i = 0; i < 12; i++) {
                if (i / 12f < this.grown) {
                    numeral(g, HOURS[i], i * Math.PI / 6, 0.785, 0.17, c, 1);
                }
            }
            // cogs behind the face
            for (int i = 0; i < 3; i++) {
                double an = i * 2.1 + 0.4, cx = Math.sin(an) * 0.38, cy = Math.cos(an) * 0.38, r = 0.13 + i * 0.03, w = (i % 2 == 0 ? 1 : -1) * turned(t, x) * 0.5 + i;
                arc(g, cx, cy, r, 0.012, 0, Math.PI * 2, d, 0.45f);
                for (int j = 0; j < 10; j++) {
                    double q = w + j * Math.PI / 5;
                    line(g, cx + Math.sin(q) * r, cy + Math.cos(q) * r, cx + Math.sin(q) * (r + 0.035), cy + Math.cos(q) * (r + 0.035), 0.012, d, 0.45f);
                }
            }
            double big = turned(t, x), small = big / 12 + 1;
            for (int i = 0; i < 2; i++) {
                double an = i == 0 ? big : small, l = i == 0 ? 0.86 : 0.56, w = i == 0 ? 0.022 : 0.034;
                ray(g, an, -0.12, l * 0.94, 0, w, 0xFFFFFF, 1);
                ray(g, an, l * 0.62, l, 0.035, w * 0.5, c, 1);
                ray(g, an, l * 0.62, l, -0.035, w * 0.5, c, 1);
            }
        }

        /** How far the long hand has gone. */
        private double turned(float t, int x) {
            if (x == 3) {
                return t * 0.12 + t * t * 0.0016;
            }
            if (x == 4) {
                return -t * 0.42;
            }
            // it slows, sticks, and trembles
            return 5.4 * (1 - Math.exp(-t / 5)) + (t > 14 ? Math.sin(t * 2.2) * 0.012 : 0);
        }

        private void witch(Pen g, float t, int c, int d) {
            ring(g, 1, 0.02, c, 1);
            ring(g, 0.80, 0.012, c, 0.9f);
            ring(g, 0.40, 0.012, d, 1);
            RandomSource r = RandomSource.create(this.m.seed());
            double slow = t * 0.012;
            // letters nobody can read any more
            for (int i = 0; i < 26; i++) {
                double an = i * Math.PI * 2 / 26 + slow, s = Math.sin(an), o = Math.cos(an);
                double px = 0, py = 0;
                int n = 3 + r.nextInt(3);
                for (int j = 0; j <= n; j++) {
                    double qx = (r.nextInt(3) - 1) * 0.035, qy = 0.90 + (r.nextInt(3) - 1) * 0.052;
                    if (j > 0 && i / 26f < this.grown) {
                        line(g, s * py + o * px, o * py - s * px, s * qy + o * qx, o * qy - s * qx, 0.0075, c, 0.95f);
                    }
                    px = qx;
                    py = qy;
                }
            }
            for (int k = 0; k < 2; k++) {
                double turn = (k == 0 ? -1 : 1) * slow * 1.6 + k * Math.PI / 3;
                for (int i = 0; i < 3; i++) {
                    double p = turn + i * Math.PI * 2 / 3, q = turn + (i + 1) * Math.PI * 2 / 3, e = this.grown;
                    double x0 = Math.sin(p) * 0.79, y0 = Math.cos(p) * 0.79, x1 = Math.sin(q) * 0.79, y1 = Math.cos(q) * 0.79;
                    line(g, x0, y0, x0 + (x1 - x0) * e, y0 + (y1 - y0) * e, 0.013, k == 0 ? c : d, 0.9f);
                    if (k == 0) {
                        // the three moons: waxing, full, waning
                        double mx = Math.sin(p) * 0.6, my = Math.cos(p) * 0.6;
                        arc(g, mx, my, 0.11, 0.012, 0, Math.PI * 2 * e, c, 1);
                        if (i == 0) {
                            arc(g, mx, my, 0.045, 0.045, 0, Math.PI * 2, c, 0.8f);
                        } else {
                            arc(g, mx + (i == 1 ? 0.035 : -0.035), my, 0.09, 0.02, i == 1 ? Math.PI * 1.1 : Math.PI * 0.1, i == 1 ? Math.PI * 1.9 : Math.PI * 0.9, c, 0.9f);
                        }
                    }
                }
            }
            for (int i = 0; i < 3; i++) {
                double an = -slow * 3 + i * Math.PI * 2 / 3;
                ray(g, an, 0.05, 0.39, 0, 0.016, c, 0.9f);
                arc(g, Math.sin(an) * 0.2, Math.cos(an) * 0.2, 0.1, 0.009, an, an + Math.PI, d, 0.9f);
            }
        }

        private void stars(Pen g, float t, int c, int d) {
            double slow = t * 0.004;
            ring(g, 1, 0.014, c, 0.9f);
            ring(g, 0.955, 0.005, c, 0.8f);
            for (int i = 1; i < 5; i++) {
                arc(g, 0.08 * Math.sin(i + slow * 3), 0.08 * Math.cos(i + slow * 3), 0.18 * i, 0.004, 0, Math.PI * 2 * this.grown, d, 0.7f);
            }
            for (int i = 0; i < 72; i++) {
                ray(g, i * Math.PI / 36 - slow * 2, i % 6 == 0 ? 0.90 : 0.94, 1, 0, 0.004, c, 0.7f);
            }
            RandomSource r = RandomSource.create(this.m.seed());
            for (int k = 0; k < 9; k++) {
                double an = k * 0.7 + r.nextDouble() * 0.5 + slow, d0 = 0.25 + 0.6 * r.nextDouble(), px = Math.sin(an) * d0, py = Math.cos(an) * d0;
                for (int j = 0; j < 4 + r.nextInt(3); j++) {
                    double go = r.nextDouble() * 6.28, l = 0.09 + 0.12 * r.nextDouble(), qx = px + Math.sin(go) * l, qy = py + Math.cos(go) * l;
                    if (Math.hypot(qx, qy) > 0.88) {
                        qx = px * 0.7;
                        qy = py * 0.7;
                    }
                    line(g, px, py, px + (qx - px) * this.grown, py + (qy - py) * this.grown, 0.004, c, 0.6f);
                    Vec3 p = on(qx, qy);
                    float s = this.size * (0.02f + 0.03f * r.nextFloat()) * (0.8f + 0.2f * Mth.sin(t * 0.3f + j * 2 + k));
                    g.glow(p.x, p.y, p.z, s * 1.8f, c, this.a);
                    g.glow(p.x, p.y, p.z, s * 0.7f, 0xFFFFFF, this.a);
                    px = qx;
                    py = qy;
                }
            }
        }
    }

    // --- a hole in the world -------------------------------------------------------------------------------------------------

    /** Black, with everything that's falling into it burning round the edge. */
    static final class Hole extends Live {
        Hole(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private float big(float pt) {
            float t = this.age + pt;
            return this.size * (0.04f + 0.96f * smooth(t / 34)) * Mth.clamp((this.life - t) / 9, 0.02f, 1) * (1 + 0.02f * Mth.sin(t * 0.7f));
        }

        @Override
        void tick() {
            float s = big(0);
            for (int i = 0; i < 12; i++) {
                double an = this.r.nextDouble() * Math.PI * 2, d = s * rnd(3, 7), y = gauss() * s * 0.7;
                Vec3 p = this.a.add(Math.cos(an) * d, y, Math.sin(an) * d), in = this.a.subtract(p).scale(rnd(0.035, 0.06)), go = in.add(Math.sin(an) * -d * 0.045, 0, Math.cos(an) * d * 0.045);
                Bit b = i % 4 == 0 ? new Bit(Bit.Look.SMOKE, p.x, p.y, p.z, 22).big(s * 0.28, -s * 0.008).paint(0x1A1012, 0.6) : Bit.cell(i % 4 == 1 ? Bit.CRUMB : Bit.SPARK, p.x, p.y, p.z, 20, i % 4 == 1 ? 0x8A7A6A : this.m.c1());
                b.hits = false;
                b.fall = 0;
                b.size *= i % 4 == 0 ? 1 : 1 + s * 0.12f;
                add(b.go(go.x, go.y, go.z).air(0, 1.02).turn(this.r.nextDouble() * 6, gauss() * 0.2));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float s = big(pt);
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            poses.scale(s, s, s);
            Things.mesh("moon", poses, to, LightTexture.FULL_BRIGHT, 0, 0, 0, 1);
        }

        /** A flat ring round the middle, in the plane of two directions. */
        private void ring(Pen g, Pen.Tex tex, Vec3 u, Vec3 v, float r0, float r1, float slide, int sides, Forces.Shade in, Forces.Shade out) {
            for (int i = 0; i < sides; i++) {
                float p = i * 2 * PI / sides, q = (i + 1) * 2 * PI / sides, u0 = i * 4f / sides + slide, u1 = (i + 1) * 4f / sides + slide;
                Vec3 a = u.scale(Mth.cos(p)).add(v.scale(Mth.sin(p))), b = u.scale(Mth.cos(q)).add(v.scale(Mth.sin(q)));
                int ca = in.at(p, 0), cb = in.at(q, 0), da = out.at(p, 1), db = out.at(q, 1);
                boolean flat = tex == Pen.Tex.LIGHT;
                g.quad(tex, this.a.x + a.x * r0, this.a.y + a.y * r0, this.a.z + a.z * r0, flat ? 0.5f : u0, flat ? 0.5f : 0.1f, ca, this.a.x + a.x * r1, this.a.y + a.y * r1, this.a.z + a.z * r1, flat ? 0.5f : u0, flat ? 0.5f : 0.6f, da, this.a.x + b.x * r1, this.a.y + b.y * r1,
                        this.a.z + b.z * r1, flat ? 0.5f : u1, flat ? 0.5f : 0.6f, db, this.a.x + b.x * r0, this.a.y + b.y * r0, this.a.z + b.z * r0, flat ? 0.5f : u1, flat ? 0.5f : 0.1f, cb);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, s = big(pt), on = Math.min(1, t / 10);
            int hot = this.m.c1(), far = this.m.c2();
            Vec3 l = new Vec3(g.lx, g.ly, g.lz), up = new Vec3(g.ux, g.uy, g.uz), look = this.a.subtract(g.cx, g.cy, g.cz).normalize();
            // the disc: brighter on the side that's coming towards you
            Vec3 n = new Vec3(0.26, 1, 0.12).normalize(), u = n.cross(new Vec3(0, 0, 1)).normalize(), v = n.cross(u);
            float[] at = { 1.32f, 1.62f, 2.05f, 2.7f, 3.7f };
            float[] al = { 0.55f, 1, 0.85f, 0.45f, 0 };
            int[] co = { 0xFFFFFF, Pen.mix(hot, 0xFFFFFF, 0.55f), hot, Pen.mix(hot, far, 0.6f), far };
            for (int k = 0; k < 4; k++) {
                int j = k;
                for (int layer = 0; layer < 2; layer++) {
                    ring(g, layer == 0 ? Pen.Tex.MIST_LIGHT : Pen.Tex.LIGHT, u, v, s * at[k], s * at[k + 1], -t * (0.05f - k * 0.008f) * (1 + layer * 0.3f), 64, (p, w) -> shade(co[j], al[j], p, u, v, look, on), (p, w) -> shade(co[j + 1], al[j + 1], p, u, v, look, on));
                }
            }
            // the light from behind it, bent up over the top and round the edge
            ring(g, Pen.Tex.LIGHT, l, up, s * 1.0f, s * 1.10f, 0, 64, (p, w) -> Pen.argb(0xFFFFFF, on), (p, w) -> Pen.argb(hot, on * 0.75f));
            ring(g, Pen.Tex.LIGHT, l, up, s * 1.10f, s * 1.9f, 0, 64, (p, w) -> Pen.argb(hot, on * (0.28f + 0.5f * Math.max(0, Mth.sin(p)))), (p, w) -> Pen.argb(far, 0));
            g.shine(Pen.Tex.GLOW, this.a.x, this.a.y, this.a.z, s * 7, 0, Pen.argb(far, on * 0.4f));
        }

        private static int shade(int c, float al, float p, Vec3 u, Vec3 v, Vec3 look, float on) {
            Vec3 way = u.scale(-Mth.sin(p)).add(v.scale(Mth.cos(p)));
            float near = (float) -way.dot(look);
            return Pen.argb(c, on * al * (0.62f + 0.48f * near));
        }
    }

    // --- night ---------------------------------------------------------------------------------------------------------------

    /** A dome that it's night in, whatever the time is outside. */
    static final class Night extends Live {
        private final float[][] stars = new float[130][];

        Night(FxMsg m, ClientLevel l) {
            super(m, l);
            for (int i = 0; i < this.stars.length; i++) {
                Vec3 d = dir();
                // most of them lie along one band
                if (i % 3 != 0) {
                    d = new Vec3(d.x, d.y * 0.25 + d.x * 0.7, d.z).normalize();
                }
                this.stars[i] = new float[] { (float) d.x, (float) Math.abs(d.y) + 0.02f, (float) d.z, (float) rnd(0.35, 1.2) * (i % 11 == 0 ? 2 : 1), this.r.nextFloat() * 6 };
            }
        }

        private Vec3 mid(float pt) {
            Entity e = who();
            return e != null ? e.getPosition(pt) : this.a;
        }

        @Override
        void tick() {
            Vec3 c = mid(0);
            float s = this.size;
            for (int i = 0; i < 5; i++) {
                double an = this.r.nextDouble() * Math.PI * 2, d = Math.sqrt(this.r.nextDouble()) * s;
                Bit b = new Bit(Bit.Look.SMOKE, c.x + Math.cos(an) * d, c.y + rnd(0, 1.4), c.z + Math.sin(an) * d, 40).big(1.1 + s * 0.05, 0.02).paint(Pen.mix(this.m.c2(), 0x000000, 0.3f), 0.5).go(-Math.sin(an) * 0.05, 0.01, Math.cos(an) * 0.05);
                b.fadeIn = 0.4f;
                add(b);
            }
            if (this.age % 14 == 5) {
                float[] k = this.stars[this.r.nextInt(this.stars.length)];
                Bit b = Bit.cell(Bit.GLINT, c.x + k[0] * s * 0.9, c.y + k[1] * s * 0.9, c.z + k[2] * s * 0.9, 16, 0xFFFFFF).go(gauss() * 0.5, -0.35, gauss() * 0.5).big(0.1 + s * 0.012, 0);
                b.hits = false;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 c = mid(pt);
            float t = this.age + pt, on = ease(Math.min(1, t / 14)) * Math.min(1, (this.life - t) / 16), s = this.size * (0.2f + 0.8f * ease(Math.min(1, t / 18)));
            double dx = g.cx - c.x, dy = g.cy - c.y, dz = g.cz - c.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
            boolean in = far < s;
            Forces.ball(g, Pen.Tex.NIGHT, c, s, 40, 20, 0.5f, 0, (n, v) -> Pen.argb(Pen.mix(this.m.c2(), 0x04030C, in ? 0.55f : 0.25f + 0.6f * Math.min(1, Math.abs(n))), on * (in ? 0.95f : 0.90f + 0.1f * Math.abs(n))));
            if (!in) {
                Forces.ball(g, Pen.Tex.MIST_LIGHT, c, s * 1.004f, 40, 20, t * 0.001f, 1.5f, (n, v) -> Pen.argb(this.m.c1(), on * 0.6f * (float) Math.pow(1 - Math.min(1, Math.abs(n)), 1.4)));
            }
            for (float[] k : this.stars) {
                double x = c.x + k[0] * s * 0.985, y = c.y + k[1] * s * 0.985, z = c.z + k[2] * s * 0.985;
                if (!in && k[0] * dx + k[1] * dy + k[2] * dz < s) {
                    continue;
                }
                if (!in) {
                    x = c.x + k[0] * s * 1.01;
                    y = c.y + k[1] * s * 1.01;
                    z = c.z + k[2] * s * 1.01;
                }
                float w = k[3] * (0.16f + s * 0.011f) * (0.75f + 0.25f * Mth.sin(t * 0.17f + k[4]));
                g.sprite(Pen.Tex.GLOW, x, y, z, w * 1.7f, 0, 0, 0, 1, 1, Pen.argb(this.m.c1(), on * 0.8f));
                g.sprite(Pen.Tex.GLOW, x, y, z, w * 0.6f, 0, 0, 0, 1, 1, Pen.argb(0xFFFFFF, on));
            }
        }
    }

    // --- a tornado -----------------------------------------------------------------------------------------------------------

    static final class Tornado extends Live {
        private Vec3 at, was;
        private float lit = 1;
        private int earth;
        private final boolean fire;

        Tornado(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a;
            this.fire = (m.c2() & 0xff0000) > 0xd00000;
            this.earth = dust(this.a.x, this.a.y, this.a.z);
        }

        private float wide(float h) {
            return this.size * (0.10f + 0.10f * h + 0.80f * (float) Math.pow(h, 2.1));
        }

        private double sway(float h, float t, int k) {
            return (Math.sin(t * 0.09 + h * 3.4 + k * 1.7) * 0.5 + Math.sin(t * 0.041 + h * 1.9 + k) * 0.7) * this.size * 0.42 * h * (1.4 - h * 0.7);
        }

        @Override
        void tick() {
            this.was = this.at;
            Entity e = who();
            if (e != null) {
                Vec3 eye = e.getEyePosition(), to = this.level.clip(new ClipContext(eye, eye.add(e.getViewVector(1).scale(70)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation();
                Vec3 d = to.subtract(this.at).multiply(1, 0, 1);
                this.at = this.at.add(d.length() > 0.6 ? d.normalize().scale(0.6) : d);
            } else {
                Vec3 q = Fx.roam(this.a, this.b, this.age, this.life);
                this.at = new Vec3(q.x, this.at.y, q.z);
            }
            double y = top(this.at.x, this.at.y + 2, this.at.z);
            if (!Double.isNaN(y)) {
                this.at = new Vec3(this.at.x, this.at.y + Mth.clamp(y - this.at.y, -0.5, 0.5), this.at.z);
            }
            if (this.age % 5 == 0) {
                this.lit = Math.max(0.35f, lit(this.at.x, this.at.y + 2, this.at.z));
                this.earth = dust(this.at.x, this.at.y, this.at.z);
            }
            float on = Math.min(1, this.age / 15f) * Math.min(1, (this.life - this.age) / 20f);
            // earth and dust torn up at the foot
            for (int i = 0; i < 9 * on; i++) {
                double an = this.r.nextDouble() * 6.283, d = this.size * rnd(0.12, 0.5), v = 0.16 + d * 0.09;
                Bit b = new Bit(Bit.Look.SMOKE, this.at.x + Math.cos(an) * d, this.at.y + rnd(0, 1.2), this.at.z + Math.sin(an) * d, 26).big(0.5 + this.size * 0.11, 0.05).paint(this.fire ? 0x5A4038 : this.earth, 0.5).turn(this.r.nextDouble() * 6, 0.05)
                        .go(-Math.sin(an) * v - Math.cos(an) * 0.08, 0.05 + this.r.nextDouble() * 0.1, Math.cos(an) * v - Math.sin(an) * 0.08);
                b.dim = this.lit;
                add(b);
            }
            for (int i = 0; i < 12 * on; i++) {
                float h = (float) Math.pow(this.r.nextDouble(), 0.8);
                double an = this.r.nextDouble() * 6.283, d = wide(h) * rnd(0.9, 1.35) + 0.4, v = 0.35 + d * 0.13;
                double x = this.at.x + sway(h, this.age, 0) + Math.cos(an) * d, z = this.at.z + sway(h, this.age, 1) + Math.sin(an) * d, yy = this.at.y + h * this.b.y;
                Bit b;
                if (i % 3 == 0) {
                    b = new Bit(Bit.Look.SMOKE, x, yy, z, 16).big(0.5 + d * 0.32, 0.03).paint(Pen.mix(this.m.c1(), this.earth, 0.5f * (1 - h)), 0.42);
                    b.dim = this.lit;
                } else if (this.fire && i % 3 == 1) {
                    b = new Bit(Bit.Look.FIRE, x, yy, z, 14).big(0.4 + d * 0.18, 0.02);
                } else {
                    b = Bit.cell(i % 2 == 0 ? Bit.CRUMB : Bit.LEAF, x, yy, z, 20, i % 2 == 0 ? this.earth : 0xFFFFFF);
                    b.size *= 1.4f;
                    b.dim = this.lit;
                    b.fall = 0;
                }
                b.hits = false;
                add(b.go(-Math.sin(an) * v - Math.cos(an) * 0.12, 0.10 + this.b.y * 0.004, Math.cos(an) * v - Math.sin(an) * 0.12).turn(this.r.nextDouble() * 6, gauss() * 0.3));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = this.was.lerp(this.at, pt);
            float t = this.age + pt, on = Math.min(1, t / 18) * Math.min(1, (this.life - t) / 22), up = (float) this.b.y * (0.3f + 0.7f * smooth(t / 24));
            int sides = 30, rows = 16;
            for (int layer = 0; layer < 5; layer++) {
                boolean glow = layer == 4, core = layer == 0;
                if (glow && !this.fire) {
                    break;
                }
                // a dark heart, three sheets of dust going round it at different speeds, and fire inside if there's any
                float big = glow ? 0.55f : core ? 0.62f : 1.42f - layer * 0.26f, sp = t * (0.05f + layer * 0.022f), al = on * (glow ? 0.55f : core ? 0.62f : 0.95f);
                Pen.Tex tex = glow ? Pen.Tex.MIST_LIGHT : core ? Pen.Tex.NIGHT : Pen.Tex.MIST;
                for (int j = 0; j < rows; j++) {
                    float h0 = (float) j / rows, h1 = (float) (j + 1) / rows, w0 = wide(h0) * big, w1 = wide(h1) * big;
                    int c0 = Pen.argb(glow ? 0xFF8A30 : colour(h0, layer), al * Math.min(1, 0.55f + h0 * 4) * top(h0, core)), c1 = Pen.argb(glow ? 0xFF5A1C : colour(h1, layer), al * Math.min(1, 0.55f + h1 * 4) * top(h1, core));
                    double sx0 = p.x + sway(h0, t, 0), sz0 = p.z + sway(h0, t, 1), sx1 = p.x + sway(h1, t, 0), sz1 = p.z + sway(h1, t, 1), y0 = p.y + h0 * up, y1 = p.y + h1 * up;
                    for (int i = 0; i < sides; i++) {
                        double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides, ca = Math.cos(a), za = Math.sin(a), cb = Math.cos(b), zb = Math.sin(b);
                        float u0 = core ? 0.5f : i * 2f / sides + sp + h0 * 1.6f, u1 = core ? 0.5f : (i + 1) * 2f / sides + sp + h0 * 1.6f, k = core ? 0 : (h1 - h0) * 1.6f, v0 = core ? 0.5f : h0 * 2.4f - t * 0.014f, v1 = core ? 0.5f : h1 * 2.4f - t * 0.014f;
                        g.quad(tex, sx0 + ca * w0, y0, sz0 + za * w0, u0, v0, thin(g, c0, sx0 + ca * w0, sz0 + za * w0, ca, za), sx1 + ca * w1, y1, sz1 + za * w1, u0 + k, v1, thin(g, c1, sx1 + ca * w1, sz1 + za * w1, ca, za), sx1 + cb * w1, y1, sz1 + zb * w1, u1 + k, v1,
                                thin(g, c1, sx1 + cb * w1, sz1 + zb * w1, cb, zb), sx0 + cb * w0, y0, sz0 + zb * w0, u1, v0, thin(g, c0, sx0 + cb * w0, sz0 + zb * w0, cb, zb));
                    }
                }
            }
        }

        private int colour(float h, int layer) {
            return Pen.dim(Pen.mix(this.earth, this.m.c1(), Math.min(1, h * 2.2f)), this.lit * (layer == 0 ? 0.40f : 0.50f + 0.13f * layer));
        }

        /** It's lost in the cloud at the top. */
        private static float top(float h, boolean core) {
            return core ? Mth.clamp((0.8f - h) * 2.2f, 0, 1) : Mth.clamp((1 - h) * 4, 0, 1);
        }

        /** It thins out where it turns away. */
        private static int thin(Pen g, int c, double x, double z, double nx, double nz) {
            double vx = g.cx - x, vz = g.cz - z, l = Math.max(0.01, Math.sqrt(vx * vx + vz * vz));
            float f = smooth((float) (Math.abs(vx * nx + vz * nz) / l) / 0.55f);
            return (int) ((c >>> 24) * f) << 24 | c & 0xffffff;
        }
    }

    // --- a snake as thick as a tree ------------------------------------------------------------------------------------------

    static final class Serpent extends Live {
        private static final int RINGS = 26, SIDES = 14;
        private final Vec3 to;
        private Vec3[] eyes = {};
        private int light;

        Serpent(FxMsg m, ClientLevel l) {
            super(m, l);
            Vec3 d = this.b.subtract(this.a).multiply(1, 0, 1);
            this.to = d.length() < 0.3 ? new Vec3(1, 0, 0) : d.normalize();
        }

        /** How far into its strike it is: 0 drawn back, 1 all the way out. */
        private float struck(float t) {
            float k = t - this.m.x();
            return k < 0 ? 0 : k < 4 ? k * k / 16 : Math.max(0, 1 - smooth((k - 6) / 14));
        }

        private float up(float t) {
            return ease(Math.min(1, t / 13)) * smooth((this.life - t) / 14);
        }

        private Vec3 head(float t) {
            float h = this.size * 5.6f * up(t), back = this.size * (0.6f + 1.5f * smooth((t - this.m.x() + 9) / 8));
            Vec3 side = new Vec3(-this.to.z, 0, this.to.x);
            Vec3 rest = this.a.add(this.to.scale(this.size * 1.3 - back)).add(side.scale(Math.sin(t * 0.13 + this.m.seed() % 5) * this.size * 0.8)).add(0, h + Math.sin(t * 0.17) * this.size * 0.25, 0);
            return rest.lerp(this.b, struck(t) * up(t));
        }

        @Override
        void tick() {
            this.light = Math.max(LevelRenderer.getLightColor(this.level, BlockPos.containing(this.a.x, this.a.y + this.size * 3, this.a.z)), LightTexture.pack(5, 0));
            if (this.age < 14 || this.life - this.age < 14) {
                for (int i = 0; i < 5; i++) {
                    double an = this.r.nextDouble() * 6.283;
                    int c = dust(this.a.x, this.a.y, this.a.z);
                    add(new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * this.size * 0.7, this.a.y + 0.3, this.a.z + Math.sin(an) * this.size * 0.7, 26).go(Math.cos(an) * 0.08, 0.05, Math.sin(an) * 0.08).big(this.size * 0.4, 0.04).paint(c, 0.6));
                    add(Bit.cell(Bit.CRUMB, this.a.x + Math.cos(an) * this.size * 0.5, this.a.y + 0.3, this.a.z + Math.sin(an) * this.size * 0.5, 26, c).go(Math.cos(an) * 0.2, 0.35 + this.r.nextDouble() * 0.3, Math.sin(an) * 0.2));
                }
            }
        }

        private Vec3 on(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double s) {
            double q = 1 - s;
            return p0.scale(q * q * q).add(p1.scale(3 * q * q * s)).add(p2.scale(3 * q * s * s)).add(p3.scale(s * s * s));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size, up = up(t);
            if (up < 0.02f) {
                return;
            }
            Vec3 h = head(t), face = this.b.subtract(h);
            face = (face.length() < s * 1.2 ? this.to.add(0, -0.5, 0) : face.normalize()).lerp(this.to.add(0, -0.1, 0).normalize(), 0.4 * (1 - struck(t))).normalize();
            Vec3 p0 = this.a.subtract(0, s * 1.6, 0), p1 = this.a.add(this.to.scale(-s * 1.2)).add(0, s * 5.2 * up, 0), p2 = h.subtract(face.scale(s * 2.6)).add(0, s * 0.9 * up, 0);
            float r = (this.m.c1() >> 16 & 255) / 255f, g = (this.m.c1() >> 8 & 255) / 255f, b = (this.m.c1() & 255) / 255f;
            VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(Things.TEXTURE));
            Matrix4f m = poses.last().pose();
            float[][] ring = null;
            Vec3 x = new Vec3(-this.to.z, 0, this.to.x), was = null;
            for (int i = 0; i <= RINGS; i++) {
                double k = i / (double) RINGS;
                Vec3 c = on(p0, p1, p2, h, k), d = on(p0, p1, p2, h, Math.min(1, k + 0.02)).subtract(on(p0, p1, p2, h, Math.max(0, k - 0.02))).normalize();
                // carry the side along without letting it roll
                x = x.subtract(d.scale(x.dot(d))).normalize();
                Vec3 z = x.cross(d);
                double w = s * (0.60 - 0.22 * k + 0.05 * Math.sin(k * 9 - t * 0.12)) * (k > 0.92 ? 1 - (k - 0.92) * 0.6 : 1);
                float[][] now = new float[SIDES + 1][];
                for (int j = 0; j <= SIDES; j++) {
                    double an = j * Math.PI * 2 / SIDES, co = Math.cos(an), si = Math.sin(an);
                    Vec3 n = x.scale(co).add(z.scale(si));
                    // the belly is paler, and faces the way it strikes
                    float belly = Mth.clamp((float) (n.dot(this.to) - 0.35) * 2.2f, 0, 1);
                    now[j] = new float[] { (float) (c.x + n.x * w - cam.x), (float) (c.y + n.y * w - cam.y), (float) (c.z + n.z * w - cam.z), (float) n.x, (float) n.y, (float) n.z, belly };
                }
                if (ring != null) {
                    float v0 = 0.7515f + ((i - 1) % 3) / 3f * 0.247f, v1 = v0 + 0.247f / 3;
                    for (int j = 0; j < SIDES; j++) {
                        float u0 = 0.5015f + (j % 7) / 7f * 0.247f, u1 = u0 + 0.247f / 7;
                        corner(vc, m, ring[j], u0, v1, r, g, b);
                        corner(vc, m, now[j], u0, v0, r, g, b);
                        corner(vc, m, now[j + 1], u1, v0, r, g, b);
                        corner(vc, m, ring[j + 1], u1, v1, r, g, b);
                    }
                }
                ring = now;
            }
            // the head: up along its neck, the crown of it away from the ground
            Vec3 crown = new Vec3(0, 1, 0).subtract(face.scale(face.y)).normalize(), side = face.cross(crown), brow = h.add(face.scale(s * 0.70)).add(crown.scale(s * 0.27));
            this.eyes = new Vec3[] { brow.add(side.scale(s * 0.5)), brow.subtract(side.scale(s * 0.5)) };
            poses.translate(h.x - cam.x, h.y - cam.y, h.z - cam.z);
            poses.last().pose().mul(new Matrix4f((float) side.x, (float) side.y, (float) side.z, 0, (float) face.x, (float) face.y, (float) face.z, 0, (float) crown.x, (float) crown.y, (float) crown.z, 0, 0, 0, 0, 1));
            poses.last().normal().mul(new Matrix3f((float) side.x, (float) side.y, (float) side.z, (float) face.x, (float) face.y, (float) face.z, (float) crown.x, (float) crown.y, (float) crown.z));
            poses.scale(s, s, s);
            Things.mesh("serpent", poses, to, this.light, r, g, b, 1);
            float k = t - this.m.x(), open = k < -9 ? 0.16f + 0.05f * Mth.sin(t * 0.2f) : k < 3 ? 0.16f + 0.85f * smooth((k + 9) / 7) : k < 5 ? 1.0f - 0.42f * (k - 3) : 0.16f + 0.1f * Mth.sin(t * 0.2f);
            poses.mulPose(Axis.XP.rotation(-open));
            Things.mesh("serpentjaw", poses, to, this.light, r, g, b, 1);
        }

        private void corner(VertexConsumer vc, Matrix4f m, float[] q, float u, float v, float r, float g, float b) {
            float k = q[6], d = 0.62f + 0.38f * Mth.clamp(q[4] * 0.6f + 0.6f, 0, 1);
            // the ones that live in the sea keep more of their blue
            boolean sea = b > r;
            float cr = Mth.lerp(k, r * 0.48f, 0.78f) * d, cg = Mth.lerp(k, g * (sea ? 0.80f : 0.54f), 0.74f) * d, cb = Mth.lerp(k, b * (sea ? 0.95f : 0.35f), sea ? 0.80f : 0.52f) * d;
            vc.vertex(m.m00() * q[0] + m.m10() * q[1] + m.m20() * q[2] + m.m30(), m.m01() * q[0] + m.m11() * q[1] + m.m21() * q[2] + m.m31(), m.m02() * q[0] + m.m12() * q[1] + m.m22() * q[2] + m.m32(), cr, cg, cb, 1, u, v, OverlayTexture.NO_OVERLAY, this.light, q[3], q[4], q[5]);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt;
            if (up(t) > 0.3f) {
                for (Vec3 e : this.eyes) {
                    g.sprite(Pen.Tex.GLOW, e.x, e.y, e.z, this.size * 0.34f, 0, 0, 0, 1, 1, Pen.argb(this.m.c2(), up(t) * 0.9f));
                }
            }
        }
    }

    // --- the chariot of the sun ----------------------------------------------------------------------------------------------

    static final class Chariot extends Live {
        private Vec3 at, was, way;

        Chariot(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a;
            Vec3 d = this.b.subtract(this.a);
            this.way = m.x() != 0 || d.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : d.normalize();
        }

        @Override
        void tick() {
            this.was = this.at;
            Entity e = who();
            if (e != null) {
                this.at = e.position();
                Vec3 v = this.at.subtract(this.was);
                Vec3 to = v.length() > 0.12 && this.age > 1 ? v.normalize() : e.getViewVector(1);
                this.way = this.way.scale(0.6).add(to.scale(0.4)).normalize();
            } else {
                // down out of the sky, flattening as it comes
                float k = Math.min(1, (this.age + 1f) / this.life);
                Vec3 q = this.a.lerp(this.b, k);
                this.at = new Vec3(q.x, this.b.y + (this.a.y - this.b.y) * (1 - k) * (1 - k), q.z);
                this.way = this.at.subtract(this.was).normalize();
            }
            float s = this.size;
            Vec3 side = new Vec3(-this.way.z, 0, this.way.x).normalize();
            for (int i = 0; i < 12; i++) {
                // manes, tails and hooves
                double row = (this.r.nextInt(4) - 1.5) * 0.86, along = 2.55 + rnd(-0.9, 1.1);
                Vec3 p = this.was.lerp(this.at, this.r.nextDouble()).add(side.scale(-row * s)).add(this.way.scale(along * s)).add(0, (along > 3 ? rnd(1.5, 2.0) : i % 3 == 0 ? 0.1 : rnd(1.0, 1.3)) * s, 0);
                Bit b = new Bit(Bit.Look.FLAME, p.x, p.y, p.z, 9 + this.r.nextInt(8)).big(s * rnd(0.16, 0.34), 0.01).go(this.way.x * -0.1 + gauss() * 0.02, 0.05, this.way.z * -0.1 + gauss() * 0.02);
                b.cell = this.r.nextInt(32);
                add(b);
            }
            for (int i = 0; i < 12; i++) {
                double k = this.r.nextDouble();
                Vec3 p = this.was.lerp(this.at, k).add(side.scale(gauss() * s * 0.7)).add(this.way.scale(rnd(-2.6, 0.2) * s)).add(0, rnd(0.2, 1.5) * s, 0), v = this.way.scale(-0.12 - 0.1 * this.r.nextDouble());
                Bit b = i % 4 == 0 ? Bit.cell(Bit.EMBER, p.x, p.y, p.z, 40, 0xFFFFFF) : new Bit(i % 2 == 0 ? Bit.Look.FIRE : Bit.Look.FLAME, p.x, p.y, p.z, 16 + this.r.nextInt(14)).big(s * rnd(0.22, 0.5), 0.02);
                b.cell = i % 4 == 0 ? Bit.EMBER : this.r.nextInt(32);
                if (i % 4 == 0) {
                    b.size *= 1 + s * 0.5f;
                }
                add(b.go(v.x + gauss() * 0.03, v.y + 0.05, v.z + gauss() * 0.03).turn(this.r.nextDouble() * 6, gauss() * 0.04));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            Vec3 p = e != null ? e.getPosition(pt) : this.was.lerp(this.at, pt);
            float t = this.age + pt, s = this.size * smooth(t / 7) * smooth((this.life - t) / 6);
            if (s < 0.02f) {
                return;
            }
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.mulPose(Axis.YP.rotation((float) Math.atan2(this.way.x, this.way.z)));
            poses.mulPose(Axis.XP.rotation((float) -Math.asin(Mth.clamp(this.way.y, -1, 1)) * 0.7f));
            poses.scale(s, s, s);
            poses.translate(0, -0.34, 0);
            int full = LightTexture.FULL_BRIGHT;
            Things.mesh("chariot", poses, to, full, 1, 1, 1, 1);
            Things.burning("chariot", poses, to, 0.42f, 0.28f, 0.10f);
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                poses.translate(i * 0.86, 0.46, -0.05);
                poses.mulPose(Axis.XP.rotation(t * 0.7f));
                Things.mesh("wheel", poses, to, full, 1, 1, 1, 1);
                Things.burning("wheel", poses, to, 0.42f, 0.28f, 0.10f);
                poses.popPose();
            }
            for (int h = 0; h < 4; h++) {
                float ph = t * 0.55f + h * 1.7f;
                poses.pushPose();
                poses.translate((h - 1.5) * 0.86, 0.10 + 0.14 * Mth.sin(ph + 0.6f), 2.55 + (h % 3 == 0 ? 0 : 0.22));
                poses.mulPose(Axis.XP.rotation(-0.10f * Mth.sin(ph)));
                Things.mesh("horse", poses, to, full, 1, 1, 1, 1);
                Things.burning("horse", poses, to, 0.85f, 0.50f, 0.18f);
                for (int l = 0; l < 4; l++) {
                    boolean front = l < 2;
                    // a gallop: the front ones together, then the back ones
                    float q = ph + (front ? 0 : 2.5f) + (l % 2) * 0.55f, thigh = (front ? -0.35f : 0.15f) + 0.85f * Mth.sin(q), knee = (front ? 1 : 0.9f) * Math.max(0, Mth.cos(q)) * 1.25f + 0.1f;
                    poses.pushPose();
                    poses.translate((l % 2 == 0 ? 0.16 : -0.16), 1.08, front ? 0.46 : -0.58);
                    poses.mulPose(Axis.XP.rotation(thigh));
                    Things.mesh("horseleg", poses, to, full, 1, 1, 1, 1);
                    Things.burning("horseleg", poses, to, 0.85f, 0.50f, 0.18f);
                    poses.translate(0, -0.5, 0);
                    poses.mulPose(Axis.XP.rotation(front ? knee : knee * 0.9f));
                    Things.mesh("horseshin", poses, to, full, 1, 1, 1, 1);
                    Things.burning("horseshin", poses, to, 0.85f, 0.50f, 0.18f);
                    poses.popPose();
                }
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            Vec3 p = (e != null ? e.getPosition(pt) : this.was.lerp(this.at, pt)).add(0, this.size, 0);
            float t = this.age + pt, a = smooth(t / 7) * smooth((this.life - t) / 6), s = this.size;
            boolean own = e != null && e == net.minecraft.client.Minecraft.getInstance().player && net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson();
            Vec3 h = p.add(this.way.scale(s * 2.7)), b = p.subtract(this.way.scale(s * 1.2));
            Vec3 side = new Vec3(-this.way.z, 0, this.way.x).normalize();
            for (int i = 0; i < 4; i++) {
                double x = (i - 1.5) * 0.86 * s;
                g.glow(h.x + side.x * x, h.y + s * 0.3, h.z + side.z * x, s * 1.5f, this.m.c2(), a * (own ? 0.2f : 0.6f));
            }
            if (!own) {
                g.glow(b.x, b.y, b.z, s * 4.5f, this.m.c2(), a * 0.6f);
                g.glow(p.x, p.y, p.z, s * 9, this.m.c2(), a * 0.4f);
                g.shine(Pen.Tex.RAYS, b.x, b.y, b.z, s * 5.5f, t * 0.02f, Pen.argb(this.m.c1(), a * 0.5f));
            }
            Vec3 tail = p.subtract(this.way.scale(s * 9 * Math.min(1, t / 8)));
            g.strip(Pen.Tex.BEAM, tail.x, tail.y, tail.z, b.x, b.y, b.z, 0, s * 1.6f, -t * 0.15f, 1 - t * 0.15f, Pen.argb(this.m.c2(), 0), Pen.argb(this.m.c1(), a * (own ? 0 : 0.7f)));
        }
    }

    // --- seven stars ---------------------------------------------------------------------------------------------------------

    static final class Seven extends Live {
        Seven(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null) {
                return;
            }
            Vec3 p = e.getPosition(pt), was = null;
            float t = this.age + pt, a = Math.min(1, (this.life - t) / 14);
            for (int i = 0; i < Fx.SEVEN.length; i++) {
                float on = a * smooth((t - i * 2) / 8);
                Vec3 q = p.add(Fx.SEVEN[i][0], Fx.SEVEN[i][1], Fx.SEVEN[i][2]);
                float tw = 0.85f + 0.15f * Mth.sin(t * 0.4f + i * 2);
                g.glow(q.x, q.y, q.z, 0.75f * tw, this.m.c1(), on);
                g.glow(q.x, q.y, q.z, 0.26f * tw, 0xFFFFFF, on);
                g.shine(Pen.Tex.FLARE, q.x, q.y, q.z, 0.95f * tw, 0.4f + t * 0.01f, Pen.argb(this.m.c1(), on * 0.8f));
                if (was != null) {
                    g.strip(Pen.Tex.BEAM, was.x, was.y, was.z, q.x, q.y, q.z, 0.05f, 0.05f, -t * 0.02f, 1 - t * 0.02f, Pen.argb(this.m.c1(), on * 0.6f), Pen.argb(this.m.c1(), on * 0.6f));
                }
                was = q;
            }
        }
    }

    private Wonders() {
    }
}
