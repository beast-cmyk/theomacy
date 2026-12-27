package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The big ones: lightning, shock waves, bursts, water, whirlwinds, beams, suns, pillars, cracks and the wake of blades. */
final class Forces {
    /** Lightning. The path is broken in the middle again and again, and drawn afresh every other tick. */
    static final class Bolt extends Live {
        private final List<Vec3[]> paths = new ArrayList<>();
        private final List<Float> wide = new ArrayList<>();

        Bolt(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3[] path(Vec3 p, Vec3 q, double rough) {
            int n = 5;
            Vec3[] v = new Vec3[(1 << n) + 1];
            v[0] = p;
            v[v.length - 1] = q;
            double amp = p.distanceTo(q) * rough;
            for (int s = 1 << n; s > 1; s >>= 1) {
                for (int i = 0; i + s < v.length; i += s) {
                    v[i + s / 2] = v[i].add(v[i + s]).scale(0.5).add(dir().scale(amp * rnd(0.3, 1)));
                }
                amp *= 0.54;
            }
            return v;
        }

        private void draw() {
            this.paths.clear();
            this.wide.clear();
            Vec3[] main = path(this.a, this.b, 0.13);
            this.paths.add(main);
            this.wide.add(1f);
            double len = this.a.distanceTo(this.b);
            for (int i = 0; i < this.m.x(); i++) {
                int k = 3 + this.r.nextInt(main.length - 8);
                Vec3 on = this.b.subtract(this.a).normalize();
                Vec3 end = main[k].add(on.scale(len * rnd(0.12, 0.3))).add(dir().scale(len * rnd(0.08, 0.22)));
                Vec3[] br = path(main[k], end, 0.16);
                this.paths.add(br);
                this.wide.add(0.45f);
                if (this.r.nextInt(2) == 0) {
                    int j = 8 + this.r.nextInt(16);
                    this.paths.add(path(br[j], br[j].add(end.subtract(main[k]).scale(0.4)).add(dir().scale(len * 0.05)), 0.18));
                    this.wide.add(0.22f);
                }
            }
        }

        @Override
        void start() {
            draw();
            for (int i = 0; i < 10 + this.size * 8; i++) {
                Vec3 d = dir();
                add(Bit.cell(Bit.SPARK, this.b.x, this.b.y + 0.2, this.b.z, 10 + this.r.nextInt(18), this.m.c1()).go(d.x * 0.45, Math.abs(d.y) * 0.5, d.z * 0.45).big(0.05 + this.r.nextDouble() * 0.06, 0));
            }
        }

        @Override
        void tick() {
            if (this.age % 2 == 0) {
                draw();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), a = (t < 0.25f ? 1 : (1 - t) / 0.75f) * (this.age % 3 == 2 ? 0.55f : 1), w = this.size;
            for (int p = 0; p < this.paths.size(); p++) {
                Vec3[] v = this.paths.get(p);
                float s = this.wide.get(p);
                float thin = p == 0 ? 0.8f : 0.2f;
                // the light in the air round it follows it more loosely than it goes
                g.ribbon(Pen.Tex.BEAM, v, 4, w * s * 3.4f, thin, 0.4f, 0.02f, this.m.c1(), a * 0.34f);
                g.ribbon(Pen.Tex.BEAM, v, 2, w * s * 1.3f, thin, 0.4f, 0.02f, this.m.c1(), a * 0.6f);
                g.ribbon(Pen.Tex.BOLT, v, 1, w * s * 0.5f, thin, 0, 0.25f, 0xFFFFFF, a);
            }
            g.glow(this.b.x, this.b.y + 0.3, this.b.z, w * 9, this.m.c1(), a * 0.9f);
            g.glow(this.b.x, this.b.y + 0.3, this.b.z, w * 3.4f, 0xFFFFFF, a);
            g.glow(this.a.x, this.a.y, this.a.z, w * 3, this.m.c1(), a * 0.7f);
        }
    }

    /** Dust and force running out over the ground. */
    static final class Shock extends Live {
        private static final int N = 56;
        private final double[] h = new double[N + 1];
        private int dust;
        private float lit;

        Shock(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            java.util.Arrays.fill(this.h, this.a.y);
            this.dust = dust(this.a.x, this.a.y + 0.2, this.a.z);
            this.lit = lit(this.a.x, this.a.y + 1, this.a.z);
        }

        private float radius(float t) {
            return this.size * (0.06f + 0.94f * ease(t));
        }

        @Override
        void tick() {
            float rad = radius(at(1));
            for (int i = 0; i <= N; i++) {
                double an = i * Math.PI * 2 / N, y = top(this.a.x + Math.cos(an) * rad, this.h[i], this.a.z + Math.sin(an) * rad);
                if (!Double.isNaN(y)) {
                    this.h[i] += (y - this.h[i]) * 0.7;
                }
            }
            float t = at(0);
            if (t < 0.75f && this.m.x() != 1) {
                int n = (int) Math.min(16, 3 + this.size * 0.4);
                for (int k = 0; k < n; k++) {
                    double an = this.r.nextDouble() * Math.PI * 2, x = Math.cos(an), z = Math.sin(an);
                    double sp = this.size / this.life * (1 - t) * 1.6;
                    Bit b = new Bit(Bit.Look.SMOKE, this.a.x + x * rad, this.h[(int) (an / Math.PI / 2 * N)] + 0.2, this.a.z + z * rad, 26 + this.r.nextInt(22)).go(x * sp, 0.03 + this.r.nextDouble() * 0.07, z * sp).air(-0.0015, 0.87)
                            .big(0.35 + this.size * 0.035 + this.r.nextDouble() * 0.4, 0.05 + this.size * 0.002).turn(this.r.nextDouble() * 6, gauss() * 0.02).paint(this.dust, 0.42 * (1 - t));
                    b.dim = this.lit;
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), rad = radius(t), wall = this.size * 0.13f * Mth.sin(Math.min(1, t * 1.15f) * 3.1f) + 0.15f, a = (1 - t) * (1 - t);
            int c = Pen.argb(Pen.dim(this.dust, this.lit), this.m.x() == 1 ? 0 : a * 0.75f), c0 = Pen.argb(Pen.dim(this.dust, this.lit), 0), li = Pen.argb(this.m.c1(), a), l0 = Pen.argb(this.m.c1(), 0);
            float in = Math.max(0, rad - this.size * 0.16f - 0.4f), out = rad + 0.25f;
            for (int i = 0; i < N; i++) {
                double p = i * Math.PI * 2 / N, q = (i + 1) * Math.PI * 2 / N, x0 = Math.cos(p), z0 = Math.sin(p), x1 = Math.cos(q), z1 = Math.sin(q);
                double y0 = this.h[i], y1 = this.h[(i + 1) % N];
                float u0 = i * 6f / N, u1 = (i + 1) * 6f / N;
                g.quad(Pen.Tex.DUST, this.a.x + x0 * rad, y0 + wall, this.a.z + z0 * rad, u0, 0, c0, this.a.x + x0 * rad, y0 - 0.1, this.a.z + z0 * rad, u0, 1, c, this.a.x + x1 * rad, y1 - 0.1, this.a.z + z1 * rad, u1, 1, c, this.a.x + x1 * rad, y1 + wall,
                        this.a.z + z1 * rad, u1, 0, c0);
                g.quad(Pen.Tex.RING, this.a.x + x0 * in, y0 + 0.08, this.a.z + z0 * in, u0, 0, l0, this.a.x + x0 * out, y0 + 0.08, this.a.z + z0 * out, u0, 1, li, this.a.x + x1 * out, y1 + 0.08, this.a.z + z1 * out, u1, 1, li, this.a.x + x1 * in, y1 + 0.08,
                        this.a.z + z1 * in, u1, 0, l0);
            }
        }
    }

    /** The ground lifting and falling as the wave goes through it: the real blocks, drawn again a little higher. */
    static final class Ripple extends Live {
        private record Col(int x, int y, int z, float d, BlockState s) {
        }

        private final List<Col> cols = new ArrayList<>();

        Ripple(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            int n = Mth.ceil(this.size);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    float d = Mth.sqrt(x * x + z * z);
                    if (d > this.size || d > 14 && (x + z & 1) != 0 && this.size > 24) {
                        continue;
                    }
                    double h = top(this.a.x + x, this.a.y, this.a.z + z);
                    if (Double.isNaN(h)) {
                        continue;
                    }
                    p.set(Mth.floor(this.a.x) + x, (int) h - 1, Mth.floor(this.a.z) + z);
                    BlockState s = this.level.getBlockState(p);
                    if (!s.isAir() && !s.hasBlockEntity()) {
                        this.cols.add(new Col(p.getX(), p.getY(), p.getZ(), d, s));
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float front = this.size * 1.12f * at(pt), high = this.m.x() / 10f;
            int left = 420;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (Col c : this.cols) {
                float k = front - c.d;
                if (k < 0 || k > 5) {
                    continue;
                }
                float up = Mth.sin(k / 5 * Mth.PI) * high * (1 - c.d / this.size * 0.75f);
                if (up < 0.05f || left-- < 0 || cam.distanceToSqr(c.x, c.y, c.z) > 4900) {
                    continue;
                }
                poses.pushPose();
                poses.translate(c.x - cam.x + 0.5, c.y - cam.y + up, c.z - cam.z + 0.5);
                float tip = Mth.cos(k / 5 * Mth.PI) * 0.28f * high / 2;
                double an = Math.atan2(c.z + 0.5 - this.a.z, c.x + 0.5 - this.a.x);
                poses.mulPose(Axis.ZP.rotation((float) (-Math.cos(an) * tip)));
                poses.mulPose(Axis.XP.rotation((float) (Math.sin(an) * tip)));
                poses.translate(-0.5, 0, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(c.s, poses, to, LevelRenderer.getLightColor(this.level, p.set(c.x, c.y + 1, c.z)), OverlayTexture.NO_OVERLAY);
                poses.popPose();
            }
        }
    }

    /** Broken pieces of the world, thrown up and coming down again. */
    static final class Debris extends Live {
        private static final class Piece {
            double x, y, z, ox, oy, oz, vx, vy, vz;
            float s, rx, ry, wx, wy;
            boolean still;
        }

        private final Piece[] all;
        private final BlockState s;
        private int light;

        Debris(FxMsg m, ClientLevel l) {
            super(m, l);
            this.all = new Piece[Math.min(90, Math.max(1, m.c2()))];
            this.s = Block.stateById(m.x());
        }

        @Override
        void start() {
            this.light = LevelRenderer.getLightColor(this.level, BlockPos.containing(this.a.x, this.a.y + 1.5, this.a.z));
            for (int i = 0; i < this.all.length; i++) {
                Piece p = this.all[i] = new Piece();
                Vec3 d = this.b.add(dir().scale(0.62));
                double v = this.size * rnd(0.35, 1.15);
                p.x = p.ox = this.a.x + gauss() * this.size * 0.9;
                p.y = p.oy = this.a.y + this.r.nextDouble() * 0.5;
                p.z = p.oz = this.a.z + gauss() * this.size * 0.9;
                p.vx = d.x * v;
                p.vy = d.y * v;
                p.vz = d.z * v;
                p.s = (float) (0.10 + this.r.nextDouble() * this.r.nextDouble() * (0.3 + this.size * 0.45));
                p.wx = (float) gauss() * 0.3f;
                p.wy = (float) gauss() * 0.3f;
            }
        }

        @Override
        void tick() {
            for (Piece p : this.all) {
                p.ox = p.x;
                p.oy = p.y;
                p.oz = p.z;
                if (p.still) {
                    continue;
                }
                p.vy -= 0.045;
                p.vx *= 0.985;
                p.vz *= 0.985;
                p.x += p.vx;
                p.y += p.vy;
                p.z += p.vz;
                p.rx += p.wx;
                p.ry += p.wy;
                BlockPos q = BlockPos.containing(p.x, p.y, p.z);
                if (p.vy < 0 && solid(this.level, q)) {
                    p.y = q.getY() + 1.001;
                    if (p.vy < -0.22) {
                        p.vy *= -0.32;
                        p.vx *= 0.55;
                        p.vz *= 0.55;
                        p.wx *= 0.5f;
                        p.wy *= 0.5f;
                    } else {
                        p.still = true;
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = at(pt), k = t > 0.85f ? (1 - t) / 0.15f : 1;
            for (Piece p : this.all) {
                double x = Mth.lerp(pt, p.ox, p.x), y = Mth.lerp(pt, p.oy, p.y), z = Mth.lerp(pt, p.oz, p.z);
                poses.pushPose();
                poses.translate(x - cam.x, y - cam.y + p.s * 0.5, z - cam.z);
                poses.mulPose(Axis.XP.rotation(p.rx + (p.still ? 0 : p.wx * pt)));
                poses.mulPose(Axis.YP.rotation(p.ry + (p.still ? 0 : p.wy * pt)));
                poses.scale(p.s * k, p.s * k, p.s * k);
                poses.translate(-0.5, -0.5, -0.5);
                Minecraft.getInstance().getBlockRenderer().renderSingleBlock(this.s, poses, to, this.light, OverlayTexture.NO_OVERLAY);
                poses.popPose();
            }
        }
    }

    /** A burst: a white heart, a ball of fire or whatever it is, sparks, and what hangs in the air afterwards. */
    static final class Blast extends Live {
        private static final int[] HOT = { 0xFFB060, 0x46F0C8, 0xD8CCB8, 0xF0F6FA, 0xFFE08A, 0xD05A9A, 0xFF9CC0, 0x9A7AFF, 0x6CFF7A, 0xBFD4FF };

        Blast(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            int k = Mth.clamp(this.m.x(), 0, 9);
            float s = this.size, lit = lit(this.a.x, this.a.y + 0.5, this.a.z);
            boolean fire = k != 2 && k != 3, dark = k == 1 || k == 7 || k == 8;
            int n = (int) Math.min(46, 7 + s * 2.2);
            int earth = k == 2 ? dust(this.a.x, this.a.y, this.a.z) : 0;
            for (int i = 0; i < n; i++) {
                Vec3 d = dir();
                double out = s * 0.34 * this.r.nextDouble();
                Bit b = new Bit(k == 0 ? Bit.Look.FIRE : fire ? Bit.Look.PLAIN : Bit.Look.SMOKE, this.a.x + d.x * out, this.a.y + d.y * out * 0.7, this.a.z + d.z * out, (int) (this.life * rnd(0.6, 1.2)));
                double v = s * 0.045 * rnd(0.4, 1.3);
                b.go(d.x * v, d.y * v * 0.8 + s * 0.008, d.z * v).air(fire ? -0.002 : 0.0005, 0.89).big(s * rnd(0.16, 0.34), s * 0.022).turn(this.r.nextDouble() * 6.28, gauss() * 0.03);
                b.fadeIn = 0.02f;
                b.fadeOut = 0.35f;
                if (k == 0) {
                    b.paint(0xFFFFFF, 0.95);
                } else if (fire) {
                    // soul fire burns down to darkness; gold, wine and roses only fade
                    b.paint(HOT[k], dark ? 0.92 : 0.8);
                    b.to = dark ? Pen.dim(HOT[k], 0.35f) : Pen.mix(HOT[k], 0xFFFFFF, 0.55f);
                    if (!dark) {
                        b.fadeOut = 0.8f;
                        b.life = Math.max(8, (int) (b.life * 0.6));
                    }
                } else {
                    b.paint(k == 2 ? earth : 0xFFFFFF, k == 2 ? 0.62 : 0.5);
                    b.dim = lit;
                }
                add(b);
            }
            if (fire) {
                for (int i = 0; i < Math.min(80, 8 + s * 5); i++) {
                    Vec3 d = dir();
                    double v = rnd(0.15, 0.5) * (0.6 + s * 0.12);
                    int cell = k == 6 ? i % 3 == 0 ? Bit.GLINT : Bit.PETAL : k == 5 ? i % 3 == 0 ? Bit.WINE : Bit.DROP : k == 1 ? i % 5 == 0 ? Bit.SOUL : Bit.SPARK : k == 4 || k > 6 ? i % 2 == 0 ? Bit.GLINT : Bit.SPARK : Bit.EMBER;
                    Bit b = Bit.cell(cell, this.a.x, this.a.y, this.a.z, 18 + this.r.nextInt(34), cell == Bit.PETAL || cell == Bit.WINE || cell == Bit.EMBER ? 0xFFFFFF : HOT[k]).go(d.x * v, Math.abs(d.y) * v + 0.1, d.z * v).turn(this.r.nextDouble() * 6.28, gauss() * 0.2);
                    b.size *= 0.8f + s * 0.07f;
                    add(b);
                }
                for (int i = 0; i < Math.min(16, s * 1.3); i++) {
                    Vec3 d = dir();
                    Bit b = new Bit(Bit.Look.SMOKE, this.a.x + d.x * s * 0.3, this.a.y + s * 0.2, this.a.z + d.z * s * 0.3, (int) (this.life * rnd(1.2, 2.2))).go(d.x * s * 0.012, 0.03 + s * 0.006, d.z * s * 0.012).air(-0.0012, 0.95).big(s * 0.24, s * 0.012)
                            .turn(this.r.nextDouble() * 6.28, gauss() * 0.012).paint(k == 0 ? 0x4A4440 : k == 1 ? 0x2A4A48 : k == 7 ? 0x1E1638 : k == 8 ? 0x203A28 : Pen.mix(HOT[k], 0xFFFFFF, 0.35f), k > 1 ? 0.24 : 0.4);
                    b.dim = Math.max(0.35f, lit);
                    b.fadeIn = 0.35f;
                    add(b);
                }
            } else {
                for (int i = 0; i < Math.min(40, 4 + s * 3); i++) {
                    Vec3 d = dir();
                    double v = rnd(0.1, 0.4) * (0.6 + s * 0.08);
                    Bit b = Bit.cell(k == 2 ? Bit.CRUMB : Bit.DROP, this.a.x, this.a.y, this.a.z, 20 + this.r.nextInt(26), k == 2 ? earth : 0xFFFFFF).go(d.x * v, Math.abs(d.y) * v + 0.12, d.z * v).turn(this.r.nextDouble() * 6.28, gauss() * 0.3);
                    b.dim = lit;
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            int k = Mth.clamp(this.m.x(), 0, 9);
            if (k == 2 || k == 3) {
                return;
            }
            float t = (this.age + pt) / Math.min(this.life, 14f);
            if (t < 1) {
                float a = (1 - t) * (1 - t);
                g.glow(this.a.x, this.a.y, this.a.z, this.size * (1.2f + t * 1.5f), HOT[k], a);
                g.glow(this.a.x, this.a.y, this.a.z, this.size * (0.6f + t * 0.5f), 0xFFFFFF, a);
                if (k != 0 && k != 1) {
                    g.shine(Pen.Tex.RAYS, this.a.x, this.a.y, this.a.z, this.size * (1 + t * 1.6f), this.m.seed() % 7 + t * 0.3f, Pen.argb(HOT[k], a * 0.8f));
                }
            }
        }
    }

    /** A wall of water, curling over as it comes. */
    static final class Wave extends Live {
        // the shape from the back foot, up and over, to the lip: along and up, as parts of the height
        private static final float[][] SHAPE = { { -2.6f, 0 }, { -1.8f, 0.16f }, { -1.15f, 0.42f }, { -0.62f, 0.74f }, { -0.18f, 0.95f }, { 0.22f, 1.0f }, { 0.55f, 0.92f }, { 0.74f, 0.74f }, { 0.70f, 0.58f }, { 0.36f, 0.60f }, { 0.14f, 0.42f }, { 0.12f, 0.2f }, { 0.34f, 0 } };
        private static final int N = 22;
        private final Vec3 f, s;
        private final double run;
        private final double[] h = new double[N + 1];
        private float lit;

        Wave(FxMsg m, ClientLevel l) {
            super(m, l);
            this.run = this.b.length();
            this.f = this.b.normalize();
            this.s = new Vec3(-this.f.z, 0, this.f.x);
        }

        @Override
        void start() {
            java.util.Arrays.fill(this.h, this.a.y);
            this.lit = lit(this.a.x, this.a.y + 2, this.a.z);
        }

        private Vec3 spot(float t, double w) {
            // the middle runs a little ahead of the ends
            return this.a.add(this.f.scale(t * this.run - w * w * 0.10 / Math.max(3, this.size) * 2)).add(this.s.scale(w));
        }

        private float high(float t) {
            return this.m.x() / 10f * Mth.sin(Math.min(1, t * 3.2f) * Mth.HALF_PI) * (t > 0.72f ? Math.max(0, (1 - t) / 0.28f) : 1);
        }

        @Override
        void tick() {
            float t = at(0);
            float hi = high(t);
            for (int i = 0; i <= N; i++) {
                Vec3 p = spot(t, (i / (double) N * 2 - 1) * this.size);
                double y = top(p.x, this.h[i], p.z);
                if (!Double.isNaN(y)) {
                    // up quickly, down slowly: a hole it has dug itself doesn't swallow it
                    this.h[i] += Mth.clamp((y - this.h[i]) * 0.5, -0.12, 2);
                }
            }
            for (int pass = 0; pass < 3; pass++) {
                double was = this.h[0];
                for (int i = 1; i < N; i++) {
                    double now = this.h[i];
                    this.h[i] = now * 0.5 + (was + this.h[i + 1]) * 0.25;
                    was = now;
                }
            }
            int n = (int) Math.min(38, 8 + this.size * 1.7);
            for (int k = 0; k < n; k++) {
                double w = rnd(-1, 1);
                int i = (int) ((w + 1) / 2 * N);
                Vec3 p = spot(t, w * this.size).add(this.f.scale(hi * 0.6));
                double sp = this.run / this.life;
                if (k % 3 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, p.x, this.h[i] + hi * (k % 2 == 0 ? 0.9 : 0.15), p.z, 16 + this.r.nextInt(14)).go(this.f.x * sp * 0.8, 0.06, this.f.z * sp * 0.8).air(0.004, 0.92).big(0.5 + hi * 0.10, 0.06).turn(this.r.nextDouble() * 6, gauss() * 0.04)
                            .paint(Pen.mix(this.m.c2(), 0xFFFFFF, 0.6f), 0.55);
                    b.dim = Math.max(0.3f, this.lit);
                    add(b);
                } else {
                    Bit b = Bit.cell(k % 5 == 0 ? Bit.SPLASH : Bit.DROP, p.x, this.h[i] + hi * rnd(0.5, 1.05), p.z, 16 + this.r.nextInt(18), Pen.mix(this.m.c2(), 0xFFFFFF, 0.4f)).go(this.f.x * sp * 1.2 + gauss() * 0.09, 0.1 + this.r.nextDouble() * 0.16, this.f.z * sp * 1.2 + gauss() * 0.09);
                    b.size *= 0.8f + hi * 0.12f;
                    b.dim = Math.max(0.3f, this.lit);
                    add(b);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), time = this.age + pt;
            float dim = Math.max(0.28f, this.lit);
            int deep = Pen.dim(this.m.c1(), dim * 0.85f), pale = Pen.dim(this.m.c2(), dim);
            Vec3[][] p = new Vec3[N + 1][SHAPE.length];
            for (int i = 0; i <= N; i++) {
                double w = i / (double) N * 2 - 1;
                float side = (float) Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(w), 5)));
                float hi = high(t) * side * (0.88f + 0.12f * Mth.sin(i * 1.7f + time * 0.18f));
                Vec3 o = spot(t, w * this.size);
                for (int j = 0; j < SHAPE.length; j++) {
                    p[i][j] = new Vec3(o.x + this.f.x * SHAPE[j][0] * hi, this.h[i] + 0.04 + SHAPE[j][1] * hi, o.z + this.f.z * SHAPE[j][0] * hi);
                }
            }
            for (int i = 0; i < N; i++) {
                for (int j = 0; j < SHAPE.length - 1; j++) {
                    float u0 = i * 0.16f * this.size / 8, u1 = (i + 1) * 0.16f * this.size / 8, v0 = j * 0.13f - time * 0.03f, v1 = (j + 1) * 0.13f - time * 0.03f;
                    float h0 = SHAPE[j][1], h1 = SHAPE[j + 1][1];
                    int c0 = Pen.argb(Pen.mix(deep, pale, h0 * h0), j == 0 ? 0.1f : 0.9f), c1 = Pen.argb(Pen.mix(deep, pale, h1 * h1), j == SHAPE.length - 2 ? 0.6f : 0.9f);
                    Vec3 q = p[i][j], r = p[i][j + 1], s = p[i + 1][j + 1], v = p[i + 1][j];
                    g.quad(Pen.Tex.WATER, q.x, q.y, q.z, u0, v0, c0, r.x, r.y, r.z, u0, v1, c1, s.x, s.y, s.z, u1, v1, c1, v.x, v.y, v.z, u1, v0, c0);
                    float fo = j >= 3 && j <= 8 ? 0.95f : j >= 10 ? 0.8f : 0.25f;
                    int w = Pen.argb(Pen.dim(Pen.mix(this.m.c2(), 0xFFFFFF, 0.75f), dim), fo * Math.min(1, high(t)));
                    float lift = 0.05f;
                    g.quad(Pen.Tex.FOAM, q.x + this.f.x * lift, q.y + lift, q.z + this.f.z * lift, u0 * 1.4f, v0 * 1.4f + time * 0.015f, w, r.x + this.f.x * lift, r.y + lift, r.z + this.f.z * lift, u0 * 1.4f, v1 * 1.4f + time * 0.015f, w, s.x + this.f.x * lift,
                            s.y + lift, s.z + this.f.z * lift, u1 * 1.4f, v1 * 1.4f + time * 0.015f, w, v.x + this.f.x * lift, v.y + lift, v.z + this.f.z * lift, u1 * 1.4f, v0 * 1.4f + time * 0.015f, w);
                }
            }
        }
    }

    /** Something turning: a waterspout, petals, fire, the dead, a storm, or vines. */
    static final class Vortex extends Live {
        Vortex(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private float wide(float h) {
            // narrow at the foot, if it's tall
            return this.b.y > this.size * 1.2 ? 0.28f + 0.72f * (float) Math.pow(h, 0.8) : 0.8f + 0.2f * h;
        }

        @Override
        void tick() {
            int k = this.m.x();
            float t = at(0), on = Math.min(1, t * 6) * Math.min(1, (1 - t) * 6);
            int n = (int) Math.min(26, 4 + this.size * 1.1);
            float lit = lit(this.a.x, this.a.y + 1, this.a.z);
            for (int i = 0; i < n * on; i++) {
                double an = this.r.nextDouble() * Math.PI * 2, h = this.r.nextDouble(), rad = this.size * wide((float) h) * rnd(0.55, 1.05);
                double x = this.a.x + Math.cos(an) * rad, z = this.a.z + Math.sin(an) * rad, y = this.a.y + h * this.b.y, v = 0.10 + rad * 0.075;
                double vx = -Math.sin(an) * v - Math.cos(an) * 0.05, vz = Math.cos(an) * v - Math.sin(an) * 0.05, vy = this.b.y * 0.012;
                Bit b;
                switch (k) {
                    case 0 -> b = i % 4 == 0 ? smoke(x, y, z, Pen.mix(this.m.c2(), 0xFFFFFF, 0.5f), 0.4, lit) : Bit.cell(i % 5 == 0 ? Bit.SPLASH : Bit.DROP, x, y, z, 20, Pen.mix(this.m.c1(), 0xFFFFFF, 0.6f));
                    case 1 -> b = Bit.cell(i % 6 == 0 ? Bit.GLINT : (this.m.c1() == 0xFFFFFF ? Bit.DOVE : Bit.PETAL), x, y, z, 34, i % 6 == 0 ? this.m.c2() : 0xFFFFFF);
                    case 2 -> b = i % 2 == 0 ? new Bit(Bit.Look.FLAME, x, y, z, 18).big(0.5 + this.size * 0.08, 0.02) : Bit.cell(Bit.EMBER, x, y, z, 26, 0xFFFFFF);
                    case 3 -> b = i % 3 == 0 ? Bit.cell(Bit.SOUL, x, y, z, 34, 0xFFFFFF) : i % 3 == 1 ? smoke(x, y, z, 0x2E5A5A, 0.35, 0.8f) : Bit.cell(Bit.SPARK, x, y, z, 22, this.m.c1());
                    case 5 -> b = Bit.cell(i % 4 == 0 ? Bit.WINE : i % 4 == 1 ? Bit.GLINT : i % 2 == 0 ? Bit.VINE : Bit.LEAF, x, y, z, 34, i % 4 == 1 ? this.m.c2() : 0xFFFFFF);
                    default -> b = i % 5 == 0 ? Bit.cell(this.m.x() == 4 ? Bit.CRUMB : Bit.LEAF, x, y, z, 26, 0xB8A890) : (this.m.c1() >> 8 & 255) > 180 ? smoke(x, y, z, Pen.mix(this.m.c1(), 0xFFFFFF, 0.6f), 0.26, 1.25f) : smoke(x, y, z, Pen.mix(this.m.c1(), 0x808890, 0.4f), 0.45, lit);
                }
                b.go(vx, vy, vz).air(0, 0.975).turn(this.r.nextDouble() * 6.28, gauss() * 0.15);
                b.fadeIn = 0.2f;
                add(b);
            }
        }

        private static float edge(Pen g, double x, double y, double z, double nx, double nz) {
            double vx = g.cx - x, vz = g.cz - z, l = Math.max(0.01, Math.sqrt(vx * vx + vz * vz));
            float f = Mth.clamp((float) (Math.abs(vx * nx + vz * nz) / l - 0.04) / 0.5f, 0, 1);
            return f * f * (3 - 2 * f);
        }

        private static int faint(int c, float f) {
            return (int) ((c >>> 24) * f) << 24 | c & 0xffffff;
        }

        private Bit smoke(double x, double y, double z, int c, double a, float lit) {
            Bit b = new Bit(Bit.Look.SMOKE, x, y, z, 22 + this.r.nextInt(14)).big(0.6 + this.size * 0.12, 0.04).paint(c, a);
            b.dim = Math.max(0.3f, lit);
            return b;
        }

        @Override
        void draw(Pen g, float pt) {
            int k = this.m.x();
            float t = at(pt), on = Math.min(1, t * 6) * Math.min(1, (1 - t) * 6), time = this.age + pt;
            int sides = 36, rows = this.b.y > this.size * 1.2 ? 10 : 4;
            boolean water = k == 0;
            float lit = water || k == 4 ? Math.max(0.3f, lit(this.a.x, this.a.y + 1, this.a.z)) : 1;
            for (int layer = 0; layer < 3; layer++) {
                float big = 1 - layer * 0.2f, sp = time * (0.045f + layer * 0.02f) * (k == 4 ? 1.6f : 1);
                float al = on * (water ? 0.5f : k == 1 || k == 5 ? 0.10f : 0.26f);
                Pen.Tex tex = water ? layer == 0 ? Pen.Tex.FOAM : Pen.Tex.WATER : k == 4 ? Pen.Tex.MIST : Pen.Tex.MIST_LIGHT;
                int col = Pen.dim(layer % 2 == 0 ? this.m.c2() : this.m.c1(), lit);
                for (int j = 0; j < rows; j++) {
                    float h0 = j / (float) rows, h1 = (j + 1) / (float) rows, w0 = this.size * wide(h0) * big, w1 = this.size * wide(h1) * big;
                    int c0 = Pen.argb(col, al * (j == 0 ? 0.6f : 1)), c1 = Pen.argb(col, j == rows - 1 ? 0 : al);
                    double sway0 = Math.sin(time * 0.06 + h0 * 3) * this.size * 0.12 * h0, sway1 = Math.sin(time * 0.06 + h1 * 3) * this.size * 0.12 * h1;
                    for (int i = 0; i < sides; i++) {
                        double p = i * Math.PI * 2 / sides, q = (i + 1) * Math.PI * 2 / sides;
                        float u0 = i * 3f / sides + sp + h0 * 0.8f, u1 = (i + 1) * 3f / sides + sp + h0 * 0.8f, k0 = h1 * 0.8f - h0 * 0.8f;
                        double cp = Math.cos(p), zp = Math.sin(p), cq = Math.cos(q), zq = Math.sin(q);
                        double x0 = this.a.x + sway0, x1 = this.a.x + sway1, y0 = this.a.y + h0 * this.b.y, y1 = this.a.y + h1 * this.b.y;
                        // it thins out where it turns away, so that it has no outline
                        float fp0 = edge(g, x0 + cp * w0, y0, this.a.z + zp * w0, cp, zp), fp1 = edge(g, x1 + cp * w1, y1, this.a.z + zp * w1, cp, zp), fq0 = edge(g, x0 + cq * w0, y0, this.a.z + zq * w0, cq, zq), fq1 = edge(g, x1 + cq * w1, y1, this.a.z + zq * w1, cq, zq);
                        g.quad(tex, x0 + cp * w0, y0, this.a.z + zp * w0, u0, h0 * 2 - time * 0.01f, faint(c0, fp0), x1 + cp * w1, y1, this.a.z + zp * w1, u0 + k0, h1 * 2 - time * 0.01f, faint(c1, fp1), x1 + cq * w1, y1, this.a.z + zq * w1, u1 + k0, h1 * 2 - time * 0.01f,
                                faint(c1, fq1), x0 + cq * w0, y0, this.a.z + zq * w0, u1, h0 * 2 - time * 0.01f, faint(c0, fq0));
                    }
                }
            }
        }
    }

    /** A stream of force: from someone's hands along where they look, or from one place to another. */
    static final class Beam extends Live {
        private Vec3 end;

        Beam(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3[] ends(float pt) {
            Entity e = who();
            if (e == null) {
                return new Vec3[] { this.a, this.b };
            }
            Vec3 eye = e.getEyePosition(pt), d = e.getViewVector(pt), s = new Vec3(-d.z, 0, d.x).normalize();
            Vec3 stop = this.level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(d.scale(this.b.x)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getLocation();
            boolean own = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            double k = com.theomachy.client.Giants.size(e, pt);
            return new Vec3[] { eye.add(d.scale((own ? 0.9 : 0.8) * k)).add(0, (own ? -0.32 : -0.28) * k, 0).add(s.scale(own ? 0.05 : 0)), stop };
        }

        @Override
        void tick() {
            Vec3[] e = ends(1);
            this.end = e[1];
            for (int i = 0; i < 3 + this.size * 3; i++) {
                Vec3 d = dir();
                add(Bit.cell(Bit.SPARK, e[1].x, e[1].y, e[1].z, 8 + this.r.nextInt(12), this.m.c1()).go(d.x * 0.3, d.y * 0.3 + 0.08, d.z * 0.3));
            }
            Vec3 d = e[1].subtract(e[0]);
            for (int i = 0; i < 4; i++) {
                double t = this.r.nextDouble();
                add(Bit.cell(Bit.GLINT, e[0].x + d.x * t, e[0].y + d.y * t, e[0].z + d.z * t, 12, this.m.c1()).go(gauss() * 0.04, gauss() * 0.04, gauss() * 0.04).big(0.05 + this.size * 0.05, 0));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3[] e = ends(pt);
            float t = this.age + pt, a = Math.min(1, Math.min(t / 3 + (this.life < 8 ? 1 : 0), (this.life - t) / 4)), w = this.size * (0.9f + 0.1f * Mth.sin(t * 2.1f)), len = (float) e[0].distanceTo(e[1]);
            for (int k = 0; k < 3; k++) {
                float wd = w * (k == 0 ? 1.5f : k == 1 ? 0.8f : 0.34f), v0 = -t * (0.16f + k * 0.05f), v1 = v0 + len * 0.08f;
                int c = k == 0 ? Pen.argb(this.m.c2(), a * 0.75f) : k == 1 ? Pen.argb(this.m.c1(), a) : Pen.argb(0xFFFFFF, a);
                g.strip(Pen.Tex.BEAM, e[0].x, e[0].y, e[0].z, e[1].x, e[1].y, e[1].z, wd * 0.5f, wd, v0, v1, c, c);
            }
            g.glow(e[0].x, e[0].y, e[0].z, w * 1.5f, this.m.c1(), a * 0.8f);
            g.glow(e[1].x, e[1].y, e[1].z, w * 3.2f, this.m.c1(), a);
            g.glow(e[1].x, e[1].y, e[1].z, w * 1.4f, 0xFFFFFF, a);
            g.shine(Pen.Tex.FLARE, e[1].x, e[1].y, e[1].z, w * 4, t * 0.1f, Pen.argb(this.m.c1(), a * 0.7f));
        }
    }

    /** A sun, close enough to see its face move. */
    static final class Sun extends Live {
        Sun(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 pos(float t) {
            float f = Mth.clamp((t - 0.08f) / 0.62f, 0, 1);
            return this.a.lerp(this.b, f * f * (3 - 2 * f));
        }

        private float big(float t) {
            return this.size * Mth.clamp(t * 7, 0.02f, 1) * (t > 0.93f ? 1 + (t - 0.93f) * 6 : 1);
        }

        @Override
        void tick() {
            float t = at(0), s = big(t);
            Vec3 c = pos(t);
            for (int i = 0; i < 9; i++) {
                Vec3 d = dir();
                Bit b = i % 3 == 0 ? new Bit(Bit.Look.FIRE, c.x + d.x * s, c.y + d.y * s, c.z + d.z * s, 26).big(s * 0.16, s * 0.012) : Bit.cell(Bit.EMBER, c.x + d.x * s, c.y + d.y * s, c.z + d.z * s, 36, 0xFFFFFF);
                b.hits = false;
                b.size *= i % 3 == 0 ? 1 : 2.5f;
                add(b.go(d.x * s * 0.03, d.y * s * 0.03, d.z * s * 0.03).air(-0.001, 0.97).turn(this.r.nextDouble() * 6, 0.02));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), s = big(t), time = this.age + pt;
            Vec3 c = pos(t);
            ball(g, Pen.Tex.SUN, c, s, 22, 14, time * 0.004f, 1.6f, (n, v) -> Pen.argb(Pen.mix(this.m.c2(), 0xFFFFFF, 0.4f + 0.6f * v), 1));
            ball(g, Pen.Tex.SUN, c, s * 1.02f, 22, 14, -time * 0.007f + 0.37f, 2.7f, (n, v) -> Pen.argb(this.m.c1(), 0.55f));
            g.glow(c.x, c.y, c.z, s * 1.7f, 0xFFFFFF, 0.55f);
            g.glow(c.x, c.y, c.z, s * 3.6f, this.m.c1(), 0.9f);
            g.glow(c.x, c.y, c.z, s * 8.5f, this.m.c2(), 0.5f);
            g.shine(Pen.Tex.RAYS, c.x, c.y, c.z, s * 5.2f, time * 0.006f, Pen.argb(this.m.c1(), 0.5f));
            g.shine(Pen.Tex.RAYS, c.x, c.y, c.z, s * 4.1f, -time * 0.009f, Pen.argb(this.m.c2(), 0.5f));
        }
    }

    interface Shade {
        /** n is how much it faces the camera, v how far round it's lit from within. */
        int at(float n, float v);
    }

    /** A ball in any picture. */
    static void ball(Pen g, Pen.Tex tex, Vec3 c, float s, int sides, int rows, float slide, float rep, Shade shade) {
        double dx = g.cx - c.x, dy = g.cy - c.y, dz = g.cz - c.z, dl = Math.max(1.0E-4, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double[] cu = new double[sides + 1], su = new double[sides + 1];
        for (int i = 0; i <= sides; i++) {
            cu[i] = Math.cos(i * Math.PI * 2 / sides);
            su[i] = Math.sin(i * Math.PI * 2 / sides);
        }
        for (int j = 0; j < rows; j++) {
            double p = Math.PI * j / rows, q = Math.PI * (j + 1) / rows, y0 = Math.cos(p), r0 = Math.sin(p), y1 = Math.cos(q), r1 = Math.sin(q);
            float v0 = rep == 0 ? 0.5f : j / (float) rows * rep, v1 = rep == 0 ? 0.5f : (j + 1) / (float) rows * rep;
            for (int i = 0; i < sides; i++) {
                double mx = (cu[i] + cu[i + 1]) * 0.5 * (r0 + r1) * 0.5, my = (y0 + y1) * 0.5, mz = (su[i] + su[i + 1]) * 0.5 * (r0 + r1) * 0.5;
                if (dl > s && mx * dx + my * dy + mz * dz < s * 0.6 - dl * 0.25) {
                    continue;
                }
                float u0 = (float) i / sides * rep * 2 + slide, u1 = (float) (i + 1) / sides * rep * 2 + slide;
                int c00 = shade.at((float) ((cu[i] * r0 * dx + y0 * dy + su[i] * r0 * dz) / dl), 0.5f), c01 = shade.at((float) ((cu[i] * r1 * dx + y1 * dy + su[i] * r1 * dz) / dl), 0.5f),
                        c11 = shade.at((float) ((cu[i + 1] * r1 * dx + y1 * dy + su[i + 1] * r1 * dz) / dl), 0.5f), c10 = shade.at((float) ((cu[i + 1] * r0 * dx + y0 * dy + su[i + 1] * r0 * dz) / dl), 0.5f);
                g.quad(tex, c.x + cu[i] * r0 * s, c.y + y0 * s, c.z + su[i] * r0 * s, u0, v0, c00, c.x + cu[i] * r1 * s, c.y + y1 * s, c.z + su[i] * r1 * s, u0, v1, c01, c.x + cu[i + 1] * r1 * s, c.y + y1 * s, c.z + su[i + 1] * r1 * s, u1, v1, c11,
                        c.x + cu[i + 1] * r0 * s, c.y + y0 * s, c.z + su[i + 1] * r0 * s, u1, v0, c10);
            }
        }
    }

    /** A column of light from the sky, or of fire from the ground. */
    static final class Pillar extends Live {
        Pillar(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            float t = at(0), on = Math.min(1, t * 5) * Math.min(1, (1 - t) * 4);
            if (this.m.x() == 1) {
                int n = (int) Math.min(22, 2 + this.size * 2.4);
                for (int i = 0; i < n * on; i++) {
                    double an = this.r.nextDouble() * 6.283, d = Math.sqrt(this.r.nextDouble()) * this.size * 0.9;
                    Bit b;
                    if (i % 4 == 3) {
                        b = Bit.cell(Bit.EMBER, this.a.x + Math.cos(an) * d, this.a.y + 0.4, this.a.z + Math.sin(an) * d, 30 + this.r.nextInt(30), 0xFFFFFF).air(0.002, 0.98);
                        b.hits = false;
                        b.size *= 1 + this.size * 0.25f;
                    } else {
                        b = new Bit(i % 2 == 0 ? Bit.Look.FLAME : Bit.Look.FIRE, this.a.x + Math.cos(an) * d, this.a.y + 0.2, this.a.z + Math.sin(an) * d, (int) (this.b.y * rnd(0.6, 1) / (0.5 + this.b.y * 0.016)) + 8).big(this.size * rnd(0.35, 0.7), this.size * 0.012).air(-0.012, 0.985)
                                .turn(this.r.nextDouble() * 6, gauss() * 0.03);
                        b.cell = this.r.nextInt(40);
                    }
                    add(b.go(-Math.sin(an) * 0.05 * this.size, 0.35 + this.b.y * 0.011 + this.r.nextDouble() * 0.2, Math.cos(an) * 0.05 * this.size));
                }
            } else if (this.r.nextFloat() < on) {
                for (int i = 0; i < 1 + this.size; i++) {
                    double an = this.r.nextDouble() * 6.283, d = this.size * rnd(0.2, 1.3);
                    add(Bit.cell(Bit.GLINT, this.a.x + Math.cos(an) * d, this.a.y + this.r.nextDouble() * Math.min(6, this.b.y), this.a.z + Math.sin(an) * d, 30, this.m.c1()).go(0, 0.06 + this.r.nextDouble() * 0.1, 0).air(-0.003, 0.97).big(0.06 + this.size * 0.03, 0));
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), time = this.age + pt, on = Math.min(1, t * 6) * Math.min(1, (1 - t) * 3.5f), w = this.size * (0.55f + 0.45f * on);
            boolean fire = this.m.x() == 1;
            // the column turns to face them, but only about the upright
            double dx = this.a.x - g.cx, dz = this.a.z - g.cz, l = Math.max(0.01, Math.sqrt(dx * dx + dz * dz)), sx = -dz / l, sz = dx / l;
            float up = (float) this.b.y * (fire ? Math.min(1, t * 5) : 1);
            for (int k = 0; k < 4; k++) {
                float wd = w * (k == 0 ? 2.6f : k == 1 ? 1.5f : k == 2 ? 0.8f : 0.35f), v0 = (fire ? 1 : -1) * time * (0.03f + k * 0.012f), v1 = v0 + up * 0.03f;
                int col = k == 0 ? this.m.c2() : k == 1 ? this.m.c1() : k == 2 ? Pen.mix(this.m.c1(), 0xFFFFFF, 0.5f) : 0xFFFFFF;
                float al = on * (k == 0 ? 0.4f : k == 1 ? 0.6f : 0.8f) * (fire ? 0.75f : 1);
                int lo = Pen.argb(col, al), hi = Pen.argb(col, 0);
                Pen.Tex tex = k == 0 ? Pen.Tex.LIGHT : Pen.Tex.BEAM;
                float tv0 = k == 0 ? 0.5f : v0, tv1 = k == 0 ? 0.5f : v1;
                double y0 = this.a.y, y1 = this.a.y + up * 0.45, y2 = this.a.y + up;
                if (this.size > 4) {
                    // a wide one has no straight edge along the ground: it comes up out of the glow round its foot
                    double foot = Math.min(up * 0.3, wd * 0.8);
                    float tvf = tv0 + (tv1 - tv0) * (float) (foot / up);
                    for (int q = 0; q < 3; q++) {
                        double f0 = q / 3.0, f1 = (q + 1) / 3.0, w0 = wd * (0.35 + 0.65 * Math.sqrt(f0)), w1 = wd * (0.35 + 0.65 * Math.sqrt(f1));
                        float t0 = tv0 + (tvf - tv0) * (float) f0, t1 = tv0 + (tvf - tv0) * (float) f1;
                        int c0 = Pen.argb(col, al * (float) (f0 * f0)), c1 = Pen.argb(col, al * (float) (f1 * f1));
                        g.quad(tex, this.a.x + sx * w0, y0 + foot * f0, this.a.z + sz * w0, 0, t0, c0, this.a.x - sx * w0, y0 + foot * f0, this.a.z - sz * w0, 1, t0, c0, this.a.x - sx * w1, y0 + foot * f1, this.a.z - sz * w1, 1, t1, c1, this.a.x + sx * w1, y0 + foot * f1, this.a.z + sz * w1, 0, t1, c1);
                    }
                    y0 += foot;
                    tv0 = tvf;
                }
                g.quad(tex, this.a.x + sx * wd, y0, this.a.z + sz * wd, 0, tv0, lo, this.a.x - sx * wd, y0, this.a.z - sz * wd, 1, tv0, lo, this.a.x - sx * wd, y1, this.a.z - sz * wd, 1, (tv0 + tv1) * 0.5f, lo, this.a.x + sx * wd, y1, this.a.z + sz * wd, 0, (tv0 + tv1) * 0.5f, lo);
                g.quad(tex, this.a.x + sx * wd, y1, this.a.z + sz * wd, 0, (tv0 + tv1) * 0.5f, lo, this.a.x - sx * wd, y1, this.a.z - sz * wd, 1, (tv0 + tv1) * 0.5f, lo, this.a.x - sx * wd, y2, this.a.z - sz * wd, 1, tv1, hi, this.a.x + sx * wd, y2, this.a.z + sz * wd, 0, tv1,
                        hi);
            }
            g.glow(this.a.x, this.a.y + 0.5, this.a.z, w * 4.5f, this.m.c1(), on * 0.8f);
            flat(g, Pen.Tex.GLOW, this.a.x, this.a.y + 0.1, this.a.z, w * 3.4f, 0, Pen.argb(this.m.c1(), on * 0.9f));
        }
    }

    /** A picture lying on the ground. */
    static void flat(Pen g, Pen.Tex t, double x, double y, double z, float s, float turn, int c) {
        double co = Math.cos(turn) * s, si = Math.sin(turn) * s;
        g.quad(t, x - co + si, y, z - si - co, 0, 0, c, x - co - si, y, z - si + co, 0, 1, c, x + co - si, y, z + si + co, 1, 1, c, x + co + si, y, z + si - co, 1, 0, c);
    }

    /** Cracks, laid over whatever shape the ground is, with light in them. */
    static final class Crack extends Live {
        private final Map<Long, Double> tops = new HashMap<>();
        private final float turn;
        // for the great ones: each way it runs, as places, and how wide it is at each
        private final List<double[]> runs = new ArrayList<>();

        Crack(FxMsg m, ClientLevel l) {
            super(m, l);
            this.turn = (m.seed() & 1023) / 1023f * 6.283f;
        }

        @Override
        void start() {
            if (this.size <= 7) {
                look();
                return;
            }
            int n = 6 + (int) (this.size / 4);
            for (int i = 0; i < n; i++) {
                run(this.a.x, this.a.z, this.turn + i * 6.283 / n + gauss() * 0.16, this.size * rnd(0.65, 1), 0.20 + this.size * 0.010, 0, 0);
            }
        }

        /** One crack, and those that leave it: x, how high, z, half its width, and how far it is from where it all began. */
        private void run(double x, double z, double an, double left, double wide, double gone, int deep) {
            int n = Math.min(90, (int) (left / 0.55));
            if (n < 2) {
                return;
            }
            double[] o = new double[(n + 1) * 5];
            double y = this.a.y, bend = 0;
            for (int i = 0; i <= n; i++) {
                double t = top(x, y + 0.6, z);
                y = Double.isNaN(t) ? y : t;
                o[i * 5] = x;
                o[i * 5 + 1] = Double.isNaN(t) ? Double.NaN : t + 0.014;
                o[i * 5 + 2] = z;
                o[i * 5 + 3] = i == n ? 0 : wide * Math.pow(1 - i / (double) n, 0.75) * rnd(0.45, 1.25);
                o[i * 5 + 4] = gone + i * 0.55;
                if (i > 1 && deep < 2 && i < n - 3 && this.r.nextInt(deep == 0 ? 6 : 8) == 0) {
                    run(x, z, an + (this.r.nextBoolean() ? 1 : -1) * rnd(0.45, 1.05), (n - i) * 0.55 * rnd(0.3, 0.75), wide * (1 - i / (double) n) * 0.62, gone + i * 0.55, deep + 1);
                }
                bend = bend * 0.55 + gauss() * 0.24;
                double w = an + bend;
                x += Math.cos(w) * 0.55;
                z += Math.sin(w) * 0.55;
            }
            this.runs.add(o);
        }

        private void great(Pen g, float a, float hot, float far) {
            int dark = Pen.argb(0x060404, a * 0.96f), deep = this.m.c1() == 0 ? 0 : Pen.argb(this.m.c1(), hot * 0.8f), air = Pen.argb(this.m.c1(), hot * 0.20f);
            for (double[] o : this.runs) {
                for (int i = 0; i + 5 < o.length; i += 5) {
                    if (o[i + 4] > far) {
                        break;
                    }
                    double x = o[i], y = o[i + 1], z = o[i + 2], q = o[i + 5], r = o[i + 6], s = o[i + 7];
                    if (Double.isNaN(y) || Double.isNaN(r) || Math.abs(y - r) > 0.55) {
                        continue;
                    }
                    int b = Math.max(0, i - 5), e = Math.min(o.length - 5, i + 10);
                    double ax = q - o[b], az = s - o[b + 2], al = Math.max(1.0E-4, Math.sqrt(ax * ax + az * az)), bx = o[e] - x, bz = o[e + 2] - z, bl = Math.max(1.0E-4, Math.sqrt(bx * bx + bz * bz));
                    double nx = -az / al, nz = ax / al, mx = -bz / bl, mz = bx / bl, w = o[i + 3], v = o[i + 8];
                    side(g, Pen.Tex.CRACK, x, y, z, nx, nz, w, q, r, s, mx, mz, v, 0.5f, 0.5f, dark);
                    if (deep != 0) {
                        side(g, Pen.Tex.BEAM, x, y + 0.004, z, nx, nz, w * 0.72, q, r + 0.004, s, mx, mz, v * 0.72, 0, 1, deep);
                        side(g, Pen.Tex.BEAM, x, y + 0.05, z, nx, nz, w * 3.4 + 0.2, q, r + 0.05, s, mx, mz, v * 3.4 + 0.2, 0, 1, air);
                    }
                }
            }
        }

        private static void side(Pen g, Pen.Tex t, double x, double y, double z, double nx, double nz, double w, double q, double r, double s, double mx, double mz, double v, float u0, float u1, int c) {
            g.quad(t, x + nx * w, y, z + nz * w, u0, 0.5f, c, x - nx * w, y, z - nz * w, u1, 0.5f, c, q - mx * v, r, s - mz * v, u1, 0.5f, c, q + mx * v, r, s + mz * v, u0, 0.5f, c);
        }

        @Override
        void tick() {
            if (this.size <= 7 && (this.age == 3 || this.age == 8 || this.age % 20 == 0)) {
                look();
            }
            if (this.m.c1() != 0 && this.r.nextInt(3) == 0 && at(0) < 0.7f) {
                double an = this.r.nextDouble() * 6.28, d = this.r.nextDouble() * this.size * 0.7, x = this.a.x + Math.cos(an) * d, z = this.a.z + Math.sin(an) * d, y = top(x, this.a.y, z);
                if (!Double.isNaN(y)) {
                    add(Bit.cell(Bit.SPARK, x, y + 0.1, z, 26, this.m.c1()).go(0, 0.06 + this.r.nextDouble() * 0.1, 0).air(-0.001, 0.97).big(0.05, 0));
                }
            }
        }

        private void look() {
            this.tops.clear();
            int n = Mth.ceil(this.size), x0 = Mth.floor(this.a.x), z0 = Mth.floor(this.a.z);
            for (int x = x0 - n; x <= x0 + n; x++) {
                for (int z = z0 - n; z <= z0 + n; z++) {
                    double y = top(x + 0.5, this.a.y + 1, z + 0.5);
                    if (!Double.isNaN(y)) {
                        this.tops.put(BlockPos.asLong(x, 0, z), y);
                    }
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), grow = ease(Math.min(1, (this.age + pt) / 9)), a = t > 0.7f ? (1 - t) / 0.3f : 1, hot = a * (0.35f + 0.65f * (float) Math.exp(-t * 3)) * (0.9f + 0.1f * Mth.sin(this.age * 0.4f));
            if (this.size > 7) {
                great(g, a, hot, this.size * 1.1f * grow);
                return;
            }
            float s = this.size * (0.2f + 0.8f * grow), co = Mth.cos(this.turn) / (2 * s), si = Mth.sin(this.turn) / (2 * s);
            int dark = Pen.argb(0xFFFFFF, a), li = Pen.argb(this.m.c1(), hot), wh = Pen.argb(Pen.mix(this.m.c1(), 0xFFFFFF, 0.7f), hot * 0.6f);
            for (Map.Entry<Long, Double> e : this.tops.entrySet()) {
                int x = BlockPos.getX(e.getKey()), z = BlockPos.getZ(e.getKey());
                double y = e.getValue() + 0.012, rx = x - this.a.x, rz = z - this.a.z;
                if (Math.max(Math.abs(rx), Math.abs(rz)) > s * 1.42 + 1) {
                    continue;
                }
                float u0 = (float) (rx * co - rz * si) + 0.5f, v0 = (float) (rx * si + rz * co) + 0.5f, u1 = u0 - si, v1 = v0 + co, u2 = u0 + co - si, v2 = v0 + si + co, u3 = u0 + co, v3 = v0 + si;
                if (Math.max(Math.max(u0, u1), Math.max(u2, u3)) < 0 || Math.min(Math.min(u0, u1), Math.min(u2, u3)) > 1 || Math.max(Math.max(v0, v1), Math.max(v2, v3)) < 0 || Math.min(Math.min(v0, v1), Math.min(v2, v3)) > 1 || u0 < -0.03f && u2 < 0
                        || u0 > 1.03f && u2 > 1) {
                    continue;
                }
                u0 = Mth.clamp(u0, 0, 1);
                u1 = Mth.clamp(u1, 0, 1);
                u2 = Mth.clamp(u2, 0, 1);
                u3 = Mth.clamp(u3, 0, 1);
                v0 = Mth.clamp(v0, 0, 1);
                v1 = Mth.clamp(v1, 0, 1);
                v2 = Mth.clamp(v2, 0, 1);
                v3 = Mth.clamp(v3, 0, 1);
                g.quad(Pen.Tex.CRACK, x, y, z, u0, v0, dark, x, y, z + 1, u1, v1, dark, x + 1, y, z + 1, u2, v2, dark, x + 1, y, z, u3, v3, dark);
                if (this.m.c1() != 0) {
                    g.quad(Pen.Tex.CRACK_GLOW, x, y + 0.01, z, u0, v0, li, x, y + 0.01, z + 1, u1, v1, li, x + 1, y + 0.01, z + 1, u2, v2, li, x + 1, y + 0.01, z, u3, v3, li);
                    if (hot > 0.5f) {
                        g.quad(Pen.Tex.CRACK_GLOW, x, y + 0.02, z, u0, v0, wh, x, y + 0.02, z + 1, u1, v1, wh, x + 1, y + 0.02, z + 1, u2, v2, wh, x + 1, y + 0.02, z, u3, v3, wh);
                    }
                }
            }
        }
    }

    /** What a great blade leaves in the air. */
    static final class Slash extends Live {
        private final Vec3 f, s, up;

        Slash(FxMsg m, ClientLevel l) {
            super(m, l);
            Vec3 d = this.b.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : this.b.normalize();
            Vec3 side = new Vec3(-d.z, 0, d.x);
            side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 u = side.cross(d).normalize();
            double a = Math.toRadians(m.x());
            this.f = d;
            this.s = side.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            this.up = this.s.cross(d);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = at(pt), head = ease(Math.min(1, t * 2.2f)), a = t < 0.35f ? 1 : (1 - t) / 0.65f;
            int n = 26;
            for (int layer = 0; layer < 3; layer++) {
                float out = this.size * (1 + layer * 0.015f), in = this.size * (0.34f + layer * 0.18f);
                int c = layer == 0 ? this.m.c2() : layer == 1 ? this.m.c1() : 0xFFFFFF;
                float al = a * (layer == 2 ? 0.85f : 0.8f);
                for (int i = 0; i < n; i++) {
                    float p = i / (float) n * head, q = (i + 1) / (float) n * head;
                    double x = Math.toRadians(-112 + 224 * p), y = Math.toRadians(-112 + 224 * q);
                    float back = Math.max(0, head - 0.75f - (t > 0.35f ? 0 : 0.2f));
                    float k0 = Mth.clamp((p - back) * 3, 0, 1), k1 = Mth.clamp((q - back) * 3, 0, 1);
                    Vec3 d0 = this.f.scale(Math.cos(x)).add(this.s.scale(Math.sin(x))), d1 = this.f.scale(Math.cos(y)).add(this.s.scale(Math.sin(y)));
                    float u0 = p / Math.max(0.01f, head), u1 = q / Math.max(0.01f, head);
                    int c0 = Pen.argb(c, al * k0), c1 = Pen.argb(c, al * k1);
                    g.quad(Pen.Tex.SLASH, this.a.x + d0.x * in, this.a.y + d0.y * in, this.a.z + d0.z * in, u0, 0, c0, this.a.x + d0.x * out, this.a.y + d0.y * out, this.a.z + d0.z * out, u0, 1, c0, this.a.x + d1.x * out, this.a.y + d1.y * out, this.a.z + d1.z * out, u1, 1,
                            c1, this.a.x + d1.x * in, this.a.y + d1.y * in, this.a.z + d1.z * in, u1, 0, c1);
                }
            }
        }
    }

    private Forces() {
    }
}
