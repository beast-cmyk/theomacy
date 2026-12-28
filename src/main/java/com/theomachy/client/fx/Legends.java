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
import net.minecraft.world.phys.Vec3;

/** What the newest gods' powers look like: threads, great beasts that leap, shears, faces, rivers of the dead, walls of darkness. */
final class Legends {
    static final String[] LEAPERS = { "whale", "shark", "boat", "fury" };
    private static final int WHALE = 0, SHARK = 1, BOAT = 2, FURY = 3;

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

    private static boolean own(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        return e != null && e == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    /** Turns whatever is drawn next so that its front, z, goes along d. */
    private static void face(PoseStack poses, Vec3 d) {
        poses.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
        poses.mulPose(Axis.XP.rotation((float) -Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    }

    // --- threads -------------------------------------------------------------------------------------------------------------

    static final class Thread extends Live {
        private Vec3 from, to;
        private boolean lost;

        Thread(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 mid(Entity e, float pt, double k) {
            return e.getPosition(pt).add(0, e.getBbHeight() * k, 0);
        }

        private boolean ends(float pt) {
            int c2 = this.m.c2();
            Entity e = who(), o = c2 > 0 ? this.level.getEntity(c2) : null;
            if (this.m.x() != 0 && e == null || c2 > 0 && o == null) {
                // whoever was on the end of it is gone: it hangs where it was, and fades
                this.lost |= this.from != null;
                return this.from != null;
            }
            if (e != null && c2 > 0) {
                // out of the hand
                Vec3 side = Vec3.directionFromRotation(0, e.getViewYRot(pt) + 90);
                this.from = own(e) ? e.getEyePosition(pt).add(side.scale(0.4)).add(0, -0.35, 0) : mid(e, pt, 0.62).add(side.scale(0.35));
            } else {
                this.from = e != null ? mid(e, pt, c2 < 0 ? 1 : 0.6) : this.a;
            }
            double high = c2 == -1 ? this.b.y * (1 - at(pt)) : this.b.y;
            this.to = o != null ? mid(o, pt, 0.6) : c2 < 0 ? this.from.add(0, high, 0) : this.b;
            return true;
        }

        @Override
        void tick() {
            if (this.lost && this.life > this.age + 8) {
                this.life = this.age + 8;
            }
            if (this.to != null && this.m.c2() == -1) {
                add(Bit.cell(Bit.SPARK, this.to.x, this.to.y, this.to.z, 12, this.m.c1()).go(gauss() * 0.05, 0.04, gauss() * 0.05));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            if (!ends(pt)) {
                return;
            }
            float t = this.age + pt, a = smooth(t / 5) * smooth((this.life - t) / 7);
            Vec3 d = this.to.subtract(this.from);
            double l = d.length();
            if (l < 0.05) {
                return;
            }
            int n = Mth.clamp((int) (l / 1.4), 2, 26);
            double slack = this.m.c2() < 0 || this.m.x() == 0 ? 0 : Math.min(1.6, l * 0.06);
            Vec3 was = this.from;
            for (int i = 1; i <= n; i++) {
                double k = (double) i / n;
                Vec3 p = this.from.add(d.scale(k)).add(Math.sin(t * 0.13 + k * 9) * 0.05, -Math.sin(k * Math.PI) * slack + Math.sin(t * 0.17 + k * 7) * 0.04, Math.cos(t * 0.11 + k * 8) * 0.05);
                g.strip(Pen.Tex.BEAM, was.x, was.y, was.z, p.x, p.y, p.z, this.size * 2.2f, this.size * 2.2f, 0, 1, Pen.argb(this.m.c1(), a * 0.55f), Pen.argb(this.m.c1(), a * 0.55f));
                g.strip(Pen.Tex.LIGHT, was.x, was.y, was.z, p.x, p.y, p.z, this.size * 0.5f, this.size * 0.5f, 0.4f, 0.6f, Pen.argb(0xFFFFFF, a), Pen.argb(0xFFFFFF, a));
                was = p;
            }
            // something runs along it
            double k = (t * 0.045) % 1;
            Vec3 p = this.from.add(d.scale(1 - k)).add(0, -Math.sin(k * Math.PI) * slack, 0);
            g.glow(p.x, p.y, p.z, this.size * 6, this.m.c1(), a * 0.9f);
        }
    }

    // --- things that leap ----------------------------------------------------------------------------------------------------

    static final class Leap extends Live {
        private final int what;
        private float lit = 1;

        Leap(FxMsg m, ClientLevel l) {
            super(m, l);
            this.what = Mth.clamp(m.x(), 0, LEAPERS.length - 1);
        }

        private Vec3 on(float k) {
            Vec3 p = this.a.lerp(this.b, k);
            return this.what == BOAT ? p.add(0, Math.sin(k * this.life * 0.16) * 0.08 * this.size, 0) : p.add(0, Math.sin(k * Math.PI) * this.m.c2() / 10.0, 0);
        }

        @Override
        void tick() {
            Vec3 p = on(at(0));
            this.lit = Math.max(0.3f, lit(p.x, p.y + 1, p.z));
            Vec3 way = this.b.subtract(this.a).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
            if (this.what == WHALE) {
                for (int i = 0; i < 12; i++) {
                    Vec3 q = p.add(dir().scale(this.size * 0.7)).add(way.scale(-this.size * this.r.nextDouble()));
                    Bit b = Bit.cell(i % 3 == 0 ? Bit.SPLASH : Bit.DROP, q.x, q.y - this.size * 0.2, q.z, 34, Pen.mix(this.m.c1(), 0xFFFFFF, 0.6f)).go(way.x * 0.1, 0.02, way.z * 0.1);
                    b.size *= 2.2f;
                    b.dim = this.lit;
                    add(b);
                }
            } else if (this.what == SHARK) {
                for (int i = 0; i < 4; i++) {
                    add(Bit.cell(Bit.DROP, p.x + gauss() * 0.4, p.y, p.z + gauss() * 0.4, 20, 0xBFE8F0).go(gauss() * 0.05, 0.05, gauss() * 0.05));
                }
            } else if (this.what == BOAT) {
                for (int i = 0; i < 2; i++) {
                    Vec3 q = p.add(way.scale(rnd(-1.2, 0.4) * this.size)).add(side.scale((i % 2 * 2 - 1) * this.size * 0.55));
                    Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y + 0.1, q.z, 40).go(side.x * (i % 2 * 2 - 1) * 0.04, 0.012, side.z * (i % 2 * 2 - 1) * 0.04).big(0.4 + this.size * 0.12, 0.02).paint(this.m.c1(), 0.22).turn(this.r.nextDouble() * 6, 0.01);
                    b.dim = Math.max(0.6f, this.lit);
                    add(b);
                }
                add(Bit.cell(Bit.SOUL, p.x + gauss() * this.size, p.y + this.size * 0.7, p.z + gauss() * this.size, 40, this.m.c1()).go(-way.x * 0.05, 0.05, -way.z * 0.05));
            } else {
                for (int i = 0; i < 2 + this.size; i++) {
                    Vec3 q = p.add(dir().scale(this.size * 0.5));
                    Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 18).go(-way.x * 0.05, 0, -way.z * 0.05).big(this.size * 0.4, 0.02).paint(i % 2 == 0 ? 0x1A1014 : this.m.c1(), 0.45).turn(this.r.nextDouble() * 6, 0.03);
                    b.hits = false;
                    add(b);
                }
                add(Bit.cell(Bit.EMBER, p.x, p.y + this.size * 0.6, p.z, 22, 0xFF8A4A).go(gauss() * 0.03, 0.03, gauss() * 0.03));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = Math.min(1, t / this.life), s = this.size, a = 1;
            if (this.what == BOAT) {
                a = smooth(t / 14) * smooth((this.life - t) / 14);
            } else if (this.what == FURY) {
                s *= smooth(t / 3) * smooth((this.life - t) / 3);
            }
            if (s < 0.03f || a < 0.03f) {
                return;
            }
            Vec3 p = on(k), d = on(Math.min(1, k + 0.01f)).subtract(on(Math.max(0, k - 0.01f)));
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            if (this.what == BOAT) {
                face(poses, d.multiply(1, 0, 1));
                poses.mulPose(Axis.ZP.rotation(0.04f * Mth.sin(t * 0.09f)));
                poses.mulPose(Axis.XP.rotation(0.03f * Mth.sin(t * 0.13f)));
            } else {
                face(poses, d);
            }
            if (this.what == WHALE) {
                poses.mulPose(Axis.ZP.rotation(0.5f * smooth(k * 1.4f - 0.2f)));
            }
            poses.scale(s, s, s);
            int light = this.what == BOAT || this.what == FURY ? LightTexture.FULL_BRIGHT : LightTexture.pack(4, (int) (this.lit * 15));
            float r = 1, g = 1, b = 1;
            if (this.what == BOAT) {
                // there, and not there
                r = 0.55f + red(this.m.c1()) * 0.4f;
                g = 0.55f + green(this.m.c1()) * 0.4f;
                b = 0.55f + blue(this.m.c1()) * 0.4f;
            }
            Things.mesh(LEAPERS[this.what], poses, to, light, r, g, b, this.what == BOAT ? a * 0.86f : 1);
            if (this.what == WHALE || this.what == SHARK) {
                // the tail goes up and down, or from side to side
                float bend = this.what == WHALE ? -0.5f * Mth.cos(k * Mth.PI) : 0.45f * Mth.sin(t * 0.8f);
                poses.pushPose();
                poses.translate(0, 0, -0.62);
                poses.mulPose((this.what == WHALE ? Axis.XP : Axis.YP).rotation(bend));
                Things.mesh(LEAPERS[this.what] + "tail", poses, to, light, 1, 1, 1, 1);
                poses.popPose();
            } else if (this.what == FURY) {
                float beat = 0.35f + 0.75f * Mth.sin(t * 0.95f);
                for (int i = -1; i <= 1; i += 2) {
                    poses.pushPose();
                    poses.translate(0.10 * i, 0.42, -0.14);
                    poses.scale(i, 1, 1);
                    poses.mulPose(Axis.ZP.rotation(beat));
                    Things.mesh("furywing", poses, to, light, 1, 1, 1, 1);
                    poses.popPose();
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = on(at(pt));
            float t = this.age + pt;
            if (this.what == BOAT) {
                float a = smooth(t / 14) * smooth((this.life - t) / 14);
                g.glow(p.x, p.y + this.size * 0.8, p.z, this.size * 2.6f, this.m.c1(), a * 0.35f);
            } else if (this.what == FURY) {
                Vec3 q = on(Math.max(0, at(pt) - 3f / this.life));
                g.strip(Pen.Tex.BEAM, q.x, q.y + this.size * 0.4, q.z, p.x, p.y + this.size * 0.4, p.z, 0, this.size * 0.5f, 0, 1, Pen.argb(this.m.c1(), 0), Pen.argb(this.m.c1(), 0.5f));
                g.glow(p.x, p.y + this.size * 0.5, p.z, this.size * 1.2f, this.m.c1(), 0.35f);
            }
        }
    }

    // --- a fin in the ground -------------------------------------------------------------------------------------------------

    static final class Fin extends Live {
        private double y = Double.NaN, was;

        Fin(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Vec3 p = this.a.lerp(this.b, Math.min(1, (this.age + 1f) / this.life));
            double q = top(p.x, (Double.isNaN(this.y) ? this.a.y : this.y) + 2, p.z);
            this.was = Double.isNaN(this.y) ? this.a.y : this.y;
            this.y = Double.isNaN(q) ? this.was : this.was + Mth.clamp(q - this.was, -0.6, 0.8);
            Vec3 d = this.b.subtract(this.a).normalize();
            int c = dust(p.x, this.y, p.z);
            for (int i = -1; i <= 1; i += 2) {
                Bit b = new Bit(Bit.Look.SMOKE, p.x, this.y + 0.1, p.z, 22).go(-d.z * i * 0.08, 0.05, d.x * i * 0.08).big(0.35 * this.size, 0.04).paint(c, 0.5).turn(this.r.nextDouble() * 6, 0.03);
                b.dim = Math.max(0.35f, lit(p.x, this.y + 1, p.z));
                add(b);
                add(Bit.cell(Bit.CRUMB, p.x, this.y + 0.1, p.z, 22, c).go(-d.z * i * 0.12, 0.16, d.x * i * 0.12));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (Double.isNaN(this.y)) {
                return;
            }
            Vec3 p = this.a.lerp(this.b, Math.min(1, (this.age + pt) / this.life));
            poses.translate(p.x - cam.x, Mth.lerp(pt, this.was, this.y) - cam.y, p.z - cam.z);
            face(poses, this.b.subtract(this.a).multiply(1, 0, 1));
            poses.scale(this.size, this.size, this.size);
            Things.mesh("sharkfin", poses, to, LightTexture.pack(4, 15), 1, 1, 1, 1);
        }
    }

    // --- the shears ----------------------------------------------------------------------------------------------------------

    static final class Shears extends Live {
        Shears(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private float open(float t) {
            float k = t / Math.max(1, this.m.x());
            return k < 1 ? 0.15f + 0.6f * smooth(k * 1.6f) - 0.75f * smooth((k - 0.86f) / 0.14f) : 0;
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size * smooth(t / 10) * smooth((this.life - t) / 10);
            if (s < 0.05f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            face(poses, this.b);
            float o = open(t);
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                poses.mulPose(Axis.YP.rotation(o * i));
                poses.scale(s * i, s, s);
                Things.mesh("shearblade", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 10) * smooth((this.life - t) / 10);
            g.glow(this.a.x, this.a.y, this.a.z, this.size * 0.9f, this.m.c1(), a * 0.4f);
            float cut = 1 - Math.abs(t - this.m.x()) / 5;
            if (cut > 0) {
                Vec3 d = this.b.normalize(), p = this.a, q = this.a.add(d.scale(this.size * 1.25));
                g.strip(Pen.Tex.BEAM, p.x, p.y, p.z, q.x, q.y, q.z, this.size * 0.10f, this.size * 0.10f, 0, 1, Pen.argb(0xFFFFFF, cut), Pen.argb(0xFFFFFF, cut));
                g.shine(Pen.Tex.FLARE, q.x, q.y, q.z, this.size * 0.5f, 0.4f, Pen.argb(this.m.c1(), cut));
            }
        }
    }

    // --- a face --------------------------------------------------------------------------------------------------------------

    static final class Face extends Live {
        private final Vec3 d;

        Face(FxMsg m, ClientLevel l) {
            super(m, l);
            this.d = this.b.normalize();
        }

        private float open(float t) {
            float k = t / Math.max(1, this.m.x());
            return k < 1 ? 0.12f + 0.88f * smooth(k * 1.5f) : smooth(1 - (t - this.m.x()) / 2.2f);
        }

        /** It goes forward as it bites. */
        private Vec3 pos(float t) {
            return this.a.add(this.d.scale(this.size * 0.9 * smooth((t - this.m.x() + 5) / 6)));
        }

        @Override
        void tick() {
            Vec3 p = pos(this.age);
            for (int i = 0; i < 3 + Math.min(12, this.size); i++) {
                Vec3 q = p.add(dir().scale(this.size * rnd(0.7, 1.05))).subtract(this.d.scale(this.size * 0.5));
                Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 26).go(-this.d.x * 0.05, 0.05, -this.d.z * 0.05).big(this.size * 0.34, 0.03).paint(this.m.c2(), 0.5).turn(this.r.nextDouble() * 6, 0.02);
                b.hits = false;
                b.fadeIn = 0.3f;
                add(b);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, a = smooth(t / 6) * smooth((this.life - t) / 7), s = this.size * (0.7f + 0.3f * smooth(t / 8));
            if (a < 0.03f) {
                return;
            }
            Vec3 p = pos(t);
            float o = open(t);
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            face(poses, this.d);
            poses.scale(s, s, s);
            poses.pushPose();
            poses.translate(0, 0.10, -0.30);
            poses.mulPose(Axis.XP.rotation(-0.34f * o));
            poses.translate(0, -0.10, 0.30);
            Things.mesh("fearface", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, a);
            poses.popPose();
            poses.pushPose();
            poses.translate(0, -0.12, -0.30);
            poses.mulPose(Axis.XP.rotation(0.62f * o));
            poses.translate(0, 0.12, 0.30);
            Things.mesh("fearjaw", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, a);
            poses.popPose();
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 6) * smooth((this.life - t) / 7);
            Vec3 p = pos(t), side = this.d.cross(Math.abs(this.d.y) > 0.9 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0)).normalize(), up = side.cross(this.d);
            for (int i = -1; i <= 1; i += 2) {
                Vec3 e = p.add(side.scale(this.size * 0.31 * i)).add(up.scale(this.size * (0.40 + 0.33 * open(t)))).add(this.d.scale(this.size * (0.76 - 0.12 * open(t))));
                float f = 0.8f + 0.2f * Mth.sin(t * 0.9f + i);
                g.glow(e.x, e.y, e.z, this.size * 0.42f, this.m.c1(), a * f);
                g.glow(e.x, e.y, e.z, this.size * 0.16f, 0xFFFFFF, a * f * 0.8f);
            }
            g.glow(p.x, p.y, p.z, this.size * 1.7f, this.m.c1(), a * 0.28f);
        }
    }

    // --- rivers of the dead --------------------------------------------------------------------------------------------------

    static final class River extends Live {
        private final int n;
        private final boolean ring;
        private final double[] h;
        private float lit = 1;

        River(FxMsg m, ClientLevel l) {
            super(m, l);
            this.ring = m.x() != 0;
            this.n = this.ring ? 52 : Mth.clamp((int) (this.a.distanceTo(this.b) / 1.6), 4, 72);
            this.h = new double[this.n + 1];
            java.util.Arrays.fill(this.h, this.a.y);
        }

        /** The middle of it, this far along. */
        private Vec3 on(int i, float t) {
            double k = (double) i / this.n;
            if (this.ring) {
                double an = k * Math.PI * 2, d = far(t);
                return new Vec3(this.a.x + Math.cos(an) * d, 0, this.a.z + Math.sin(an) * d);
            }
            Vec3 d = this.b.subtract(this.a), s = new Vec3(-d.z, 0, d.x).normalize();
            return this.a.add(d.scale(k)).add(s.scale(Math.sin(k * d.length() * 0.09 + this.a.x) * this.size * 0.16));
        }

        private double far(float t) {
            return Mth.lerp(smooth(t / this.life), this.m.x(), this.b.x) / 10;
        }

        private boolean aloft() {
            return this.ring && Math.abs(this.b.y) > 0.01;
        }

        @Override
        void start() {
            heights(1);
        }

        private void heights(double quick) {
            for (int i = 0; i <= this.n; i++) {
                Vec3 p = on(i, this.age);
                double y = aloft() ? this.a.y + this.b.y * at(0) : top(p.x, this.h[i] + 1, p.z);
                if (!Double.isNaN(y)) {
                    this.h[i] += aloft() ? y - this.h[i] : Mth.clamp(y - this.h[i], -1.2, 1.2) * quick;
                }
            }
        }

        @Override
        void tick() {
            if (aloft() || this.age % 3 == 0) {
                heights(aloft() ? 1 : 0.6);
            }
            if (this.age % 10 == 0) {
                Vec3 p = on(this.n / 2, this.age);
                this.lit = Math.max(0.35f, lit(p.x, this.h[this.n / 2] + 2, p.z));
            }
            float head = this.ring ? 1 : Math.min(1, this.age / 22f);
            for (int i = 0; i < (this.ring ? Mth.clamp((int) (far(this.age) * 0.3 + this.r.nextDouble()), 0, 9) : Math.min(14, 2 + this.n / 5)); i++) {
                int j = this.r.nextInt(Math.max(1, (int) (this.n * head)));
                Vec3 p = on(j, this.age);
                double w = this.size * 0.45;
                if (i % 6 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, p.x + gauss() * w * 0.6, this.h[j] + 0.4, p.z + gauss() * w * 0.6, 34).go(gauss() * 0.02, 0.02, gauss() * 0.02).big(0.4 + Math.min(1.2, this.size * 0.08), 0.02).paint(this.m.c2(), 0.2).turn(this.r.nextDouble() * 6, 0.01);
                    b.dim = Math.max(0.55f, this.lit);
                    add(b);
                } else {
                    add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.SOUL : Bit.DROP, p.x + gauss() * w * 0.6, this.h[j] + 0.3, p.z + gauss() * w * 0.6, 24, this.m.c2()).go(gauss() * 0.02, 0.10, gauss() * 0.02));
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, on = smooth(t / 9) * smooth((this.life - t) / 22);
            int deep = Pen.dim(this.m.c1(), Math.max(0.5f, this.lit)), pale = Pen.dim(this.m.c2(), Math.max(0.6f, this.lit));
            Vec3[] p = new Vec3[this.n + 1], s = new Vec3[this.n + 1];
            for (int i = 0; i <= this.n; i++) {
                p[i] = on(i, t);
            }
            for (int i = 0; i <= this.n; i++) {
                Vec3 q = p[Math.min(this.n, i + 1)].subtract(p[Math.max(0, i - 1)]);
                if (this.ring) {
                    double an = i * Math.PI * 2 / this.n;
                    q = new Vec3(-Math.sin(an), 0, Math.cos(an));
                }
                s[i] = new Vec3(-q.z, 0, q.x).normalize();
            }
            float head = this.ring ? 9 : t / 22;
            double[] across = { -0.5, -0.36, 0, 0.36, 0.5 };
            float[] al = { 0, 0.92f, 0.96f, 0.92f, 0 };
            for (int i = 0; i < this.n; i++) {
                float k0 = (float) i / this.n, k1 = (float) (i + 1) / this.n;
                float a0 = on * smooth((head - k0) * 7) * (this.ring ? 1 : smooth(k0 * 12) * smooth((1 - k0) * 9)), a1 = on * smooth((head - k1) * 7) * (this.ring ? 1 : smooth(k1 * 12) * smooth((1 - k1) * 9));
                if (a0 <= 0 && a1 <= 0) {
                    continue;
                }
                for (int layer = 0; layer < 2; layer++) {
                    double lift = 0.13 + layer * 0.05;
                    float run = t * (layer == 0 ? 0.035f : 0.05f), len = 0.3f;
                    for (int j = 0; j < 4; j++) {
                        double y0 = this.h[i] + lift + wave(i, j, t), y1 = this.h[i + 1] + lift + wave(i + 1, j, t), z0 = this.h[i] + lift + wave(i, j + 1, t), z1 = this.h[i + 1] + lift + wave(i + 1, j + 1, t);
                        double w0 = across[j] * this.size, w1 = across[j + 1] * this.size;
                        float f = layer == 0 ? 1 : 0.42f;
                        int c = layer == 0 ? deep : pale, c0 = Pen.argb(c, al[j] * a0 * f), c1 = Pen.argb(c, al[j] * a1 * f), c2 = Pen.argb(c, al[j + 1] * a1 * f), c3 = Pen.argb(c, al[j + 1] * a0 * f);
                        float u0 = (float) across[j] * this.size * 0.16f, u1 = (float) across[j + 1] * this.size * 0.16f;
                        g.quad(layer == 0 ? Pen.Tex.WATER : Pen.Tex.FOAM, p[i].x + s[i].x * w0, y0, p[i].z + s[i].z * w0, u0, i * len - run, c0, p[i + 1].x + s[i + 1].x * w0, y1, p[i + 1].z + s[i + 1].z * w0, u0, (i + 1) * len - run, c1,
                                p[i + 1].x + s[i + 1].x * w1, z1, p[i + 1].z + s[i + 1].z * w1, u1, (i + 1) * len - run, c2, p[i].x + s[i].x * w1, z0, p[i].z + s[i].z * w1, u1, i * len - run, c3);
                    }
                }
            }
        }

        private double wave(int i, int j, float t) {
            return j == 0 || j == 4 ? 0 : 0.10 + Math.sin((this.ring ? i * Math.PI * 12 / this.n : i * 0.9) - t * 0.28 + j) * 0.07;
        }
    }

    // --- a wall that rolls over the land -------------------------------------------------------------------------------------

    static final class Front extends Live {
        private static final int N = 26, ROWS = 6;
        private final Vec3 f, s;
        private final double run;
        private final double[] h = new double[N + 1];
        private final float high;
        private float lit = 1;

        Front(FxMsg m, ClientLevel l) {
            super(m, l);
            this.run = this.b.length();
            this.f = this.b.normalize();
            this.s = new Vec3(-this.f.z, 0, this.f.x);
            this.high = Math.max(2, m.c2());
            java.util.Arrays.fill(this.h, this.a.y);
        }

        private Vec3 spot(float k, double w) {
            return this.a.add(this.f.scale(k * this.run - w * w * 0.10 / Math.max(3, this.size) * 2)).add(this.s.scale(w));
        }

        @Override
        void tick() {
            float k = at(0);
            for (int i = 0; i <= N; i++) {
                Vec3 p = spot(k, (i / (double) N * 2 - 1) * this.size);
                double y = top(p.x, this.h[i] + 1, p.z);
                if (!Double.isNaN(y)) {
                    this.h[i] += Mth.clamp((y - this.h[i]) * 0.4, -0.5, 1);
                }
            }
            if (this.age % 6 == 0) {
                Vec3 p = spot(k, 0);
                this.lit = Math.max(0.4f, lit(p.x, p.y + this.high, p.z));
            }
            float on = smooth(this.age / 12f) * smooth((this.life - this.age) / 16f);
            double sp = this.run / this.life;
            for (int i = 0; i < 26; i++) {
                double w = rnd(-1, 1);
                int j = (int) ((w + 1) / 2 * N);
                double up = this.r.nextDouble();
                Vec3 p = spot(k, w * this.size).add(this.f.scale((1 - up) * this.high * 0.25));
                Bit b = new Bit(Bit.Look.SMOKE, p.x, this.h[j] + up * this.high * 0.92, p.z, 24).go(this.f.x * sp * 0.92, 0.05, this.f.z * sp * 0.92).big(this.high * rnd(0.16, 0.30), 0.04).paint(Pen.mix(this.m.c1(), this.r.nextBoolean() ? 0xFFFFFF : 0, 0.10f), 0.62 * on)
                        .turn(this.r.nextDouble() * 6, gauss() * 0.02);
                b.hits = false;
                b.fadeIn = 0.25f;
                b.dim = this.lit;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = at(pt), on = smooth(t / 12) * smooth((this.life - t) / 16);
            int c = Pen.dim(this.m.c1(), this.lit);
            boolean dark = red(this.m.c1()) + green(this.m.c1()) + blue(this.m.c1()) < 0.7f;
            for (int layer = 0; layer < 3; layer++) {
                double back = layer * this.high * 0.22;
                for (int i = 0; i < N; i++) {
                    double w0 = i / (double) N * 2 - 1, w1 = (i + 1) / (double) N * 2 - 1;
                    float e0 = smooth((1 - (float) Math.abs(w0)) * 5), e1 = smooth((1 - (float) Math.abs(w1)) * 5);
                    Vec3 p = spot(k, w0 * this.size).subtract(this.f.scale(back)), q = spot(k, w1 * this.size).subtract(this.f.scale(back));
                    for (int j = 0; j < ROWS; j++) {
                        float v0 = (float) j / ROWS, v1 = (float) (j + 1) / ROWS;
                        // it leans over at the top
                        double l0 = lean(v0), l1 = lean(v1), y0 = v0 * this.high, y1 = v1 * this.high;
                        float a0 = on * (1 - smooth((v0 - 0.55f) / 0.45f)) * 0.8f, a1 = on * (1 - smooth((v1 - 0.55f) / 0.45f)) * 0.8f;
                        float u0 = i * 0.24f + layer * 0.37f, u1 = u0 + 0.24f, w = t * 0.012f * (layer + 1);
                        if (dark) {
                            g.quad(Pen.Tex.NIGHT, p.x + this.f.x * l0, this.h[i] + y0, p.z + this.f.z * l0, 0.5f, 0.5f, Pen.argb(c, a0 * e0), q.x + this.f.x * l0, this.h[i + 1] + y0, q.z + this.f.z * l0, 0.5f, 0.5f, Pen.argb(c, a0 * e1), q.x + this.f.x * l1,
                                    this.h[i + 1] + y1, q.z + this.f.z * l1, 0.5f, 0.5f, Pen.argb(c, a1 * e1), p.x + this.f.x * l1, this.h[i] + y1, p.z + this.f.z * l1, 0.5f, 0.5f, Pen.argb(c, a1 * e0));
                        } else {
                            g.quad(Pen.Tex.MIST, p.x + this.f.x * l0, this.h[i] + y0, p.z + this.f.z * l0, u0, v0 - w, Pen.argb(c, a0 * e0), q.x + this.f.x * l0, this.h[i + 1] + y0, q.z + this.f.z * l0, u1, v0 - w, Pen.argb(c, a0 * e1), q.x + this.f.x * l1,
                                    this.h[i + 1] + y1, q.z + this.f.z * l1, u1, v1 - w, Pen.argb(c, a1 * e1), p.x + this.f.x * l1, this.h[i] + y1, p.z + this.f.z * l1, u0, v1 - w, Pen.argb(c, a1 * e0));
                        }
                    }
                }
            }
        }

        private double lean(float v) {
            return v * v * this.high * 0.35;
        }
    }

    // --- their own shadows ---------------------------------------------------------------------------------------------------

    static final class Umbra extends Live {
        private float[] p;
        private int when = -9;
        private final boolean cloud;

        Umbra(FxMsg m, ClientLevel l) {
            super(m, l);
            this.cloud = m.size() > 1.5f;
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 2);
                return;
            }
            Vec3 c = e.position().add(0, 1, 0);
            for (int i = 0; i < (this.cloud ? 9 : 1); i++) {
                boolean in = this.cloud && own(e);
                Vec3 d = this.cloud ? dir().scale(this.size * (in ? 1.1 : 0.55)) : stand(0).add(gauss() * 0.3, -0.7, gauss() * 0.3).subtract(e.position());
                if (in && (i > 5 || d.dot(e.getLookAngle()) > 0.45 * this.size)) {
                    // whoever is inside has to see out
                    continue;
                }
                Bit b = new Bit(Bit.Look.SMOKE, c.x + d.x, c.y + d.y * 0.6, c.z + d.z, this.cloud ? 16 : 22).go(gauss() * 0.02, 0.02, gauss() * 0.02).big(this.cloud ? this.size * 0.42 : 0.5, 0.03).paint(i % 4 == 0 ? 0x2A1E40 : 0x07040D, in ? 0.4 : this.cloud ? 0.8 : 0.45)
                        .turn(this.r.nextDouble() * 6, gauss() * 0.03);
                b.hits = false;
                add(b);
            }
        }

        /** Where it stands: on the far side of whoever threw it, and a little nearer each time it strikes. */
        private Vec3 stand(float pt) {
            Entity e = who();
            float t = this.age + pt, beat = (t % 15) / 15, hit = beat < 0.25f ? smooth(beat / 0.25f) : 1 - smooth((beat - 0.25f) / 0.6f);
            double an = t * 0.05, d = (1.3 + e.getBbWidth() * 0.8) * (1 - hit * 0.42);
            return e.getPosition(pt).add(Math.cos(an) * d, 0, Math.sin(an) * d);
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (!this.cloud && e != null && e.isAlive() && this.age - this.when >= 2) {
                this.when = this.age;
                this.p = Things.Ghost.shape(e, pt);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                return;
            }
            float t = this.age + pt, a = smooth(t / 12) * smooth((this.life - t) / 10);
            Vec3 o = e.getPosition(pt);
            if (this.cloud) {
                Vec3 f = Vec3.directionFromRotation(e.getViewXRot(pt), e.getViewYRot(pt)), s = new Vec3(-f.z, 0, f.x).normalize();
                for (int i = -1; i <= 1 && !own(e); i += 2) {
                    Vec3 q = o.add(0, 1.4, 0).add(f.scale(this.size * 0.45)).add(s.scale(0.45 * i));
                    g.glow(q.x, q.y, q.z, 0.5f, this.m.c1(), a);
                }
                return;
            }
            if (this.p == null) {
                return;
            }
            Vec3 at = stand(pt), in = o.subtract(at);
            // turned to face them, whichever way they're facing themselves
            double turn = Math.atan2(in.x, in.z) - Math.atan2(-Math.sin(Math.toRadians(e.getViewYRot(pt))), Math.cos(Math.toRadians(e.getViewYRot(pt)))), co = Math.cos(turn) * 1.06, si = Math.sin(turn) * 1.06;
            float[] q = this.p;
            int c = Pen.argb(0x04020A, a * 0.94f);
            for (int i = 0; i + 24 <= q.length; i += 24) {
                g.quad(Pen.Tex.NIGHT, at.x + q[i] * co + q[i + 2] * si, at.y + q[i + 1] * 1.06, at.z - q[i] * si + q[i + 2] * co, 0.5f, 0.5f, c, at.x + q[i + 6] * co + q[i + 8] * si, at.y + q[i + 7] * 1.06, at.z - q[i + 6] * si + q[i + 8] * co, 0.5f, 0.5f, c,
                        at.x + q[i + 12] * co + q[i + 14] * si, at.y + q[i + 13] * 1.06, at.z - q[i + 12] * si + q[i + 14] * co, 0.5f, 0.5f, c, at.x + q[i + 18] * co + q[i + 20] * si, at.y + q[i + 19] * 1.06, at.z - q[i + 18] * si + q[i + 20] * co, 0.5f, 0.5f, c);
            }
            Vec3 d = in.multiply(1, 0, 1).normalize(), s = new Vec3(-d.z, 0, d.x);
            double w = e.getBbWidth(), hi = e.getEyeHeight() * 1.06;
            for (int i = -1; i <= 1; i += 2) {
                Vec3 k = at.add(0, hi, 0).add(d.scale(w * 0.5)).add(s.scale(w * 0.18 * i));
                g.glow(k.x, k.y, k.z, (float) (0.10 + w * 0.12), this.m.c1(), a);
            }
            // tied to its feet
            g.strip(Pen.Tex.NIGHT, o.x, o.y + 0.06, o.z, at.x, at.y + 0.06, at.z, (float) w * 0.5f, (float) w * 0.5f, 0.3f, 0.7f, Pen.argb(0, a * 0.8f), Pen.argb(0, a * 0.8f));
        }
    }

    // --- blades of shadow ----------------------------------------------------------------------------------------------------

    static final class Spokes extends Live {
        private static final int N = 9;
        private double[][] h;

        Spokes(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 mid(float pt) {
            Entity e = who();
            return e == null ? this.a : e.getPosition(pt);
        }

        private double turn(int i, float t) {
            return this.b.x + i * Math.PI * 2 / Math.max(1, this.m.c2()) + t * Fx.SPIN;
        }

        private double far(int j, float t) {
            return this.size * smooth(t / 12) * j / N;
        }

        @Override
        void tick() {
            int many = Math.max(1, this.m.c2());
            if (this.h == null) {
                this.h = new double[many][N + 1];
            }
            Vec3 c = mid(0);
            for (int i = 0; i < many; i++) {
                double an = turn(i, this.age);
                for (int j = 0; j <= N; j++) {
                    double d = far(j, this.age), y = top(c.x + Math.cos(an) * d, c.y + 2, c.z + Math.sin(an) * d);
                    this.h[i][j] = Double.isNaN(y) ? c.y : Mth.clamp(y, c.y - 4, c.y + 4);
                }
                double d = far(N, this.age) * this.r.nextDouble();
                Bit b = new Bit(Bit.Look.SMOKE, c.x + Math.cos(an) * d, this.h[i][(int) (N * 0.5)] + 0.5, c.z + Math.sin(an) * d, 20).go(-Math.sin(an) * 0.1, 0.04, Math.cos(an) * 0.1).big(0.7, 0.04).paint(0x0C0814, 0.6).turn(this.r.nextDouble() * 6, 0.02);
                b.hits = false;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            if (this.h == null) {
                return;
            }
            float t = this.age + pt, a = smooth(t / 10) * smooth((this.life - t) / 14);
            Vec3 c = mid(pt);
            for (int i = 0; i < this.h.length; i++) {
                double an = turn(i, t), x = Math.cos(an), z = Math.sin(an);
                for (int j = 0; j < N; j++) {
                    double d0 = far(j, t), d1 = far(j + 1, t);
                    float w0 = 0.35f + 1.0f * j / N, w1 = 0.35f + 1.0f * (j + 1) / N, f0 = a * (j == N - 1 ? 0.9f : 1), f1 = a * (j == N - 1 ? 0 : 1);
                    // lying on the ground, and standing up a little out of it
                    double y0 = this.h[i][j] + 0.07, y1 = this.h[i][j + 1] + 0.07;
                    int k0 = Pen.argb(0x030208, f0), k1 = Pen.argb(0x030208, f1), z0 = Pen.argb(0x030208, 0);
                    for (int s = -1; s <= 1; s += 2) {
                        g.quad(Pen.Tex.NIGHT, c.x + x * d0, y0, c.z + z * d0, 0.5f, 0.5f, k0, c.x + x * d1, y1, c.z + z * d1, 0.5f, 0.5f, k1, c.x + x * d1 - z * w1 * s, y1, c.z + z * d1 + x * w1 * s, 0.5f, 0.5f, z0, c.x + x * d0 - z * w0 * s, y0,
                                c.z + z * d0 + x * w0 * s, 0.5f, 0.5f, z0);
                    }
                    double up = 1.5 + 0.3 * Math.sin(t * 0.3 + j);
                    g.quad(Pen.Tex.NIGHT, c.x + x * d0, y0, c.z + z * d0, 0.5f, 0.5f, k0, c.x + x * d1, y1, c.z + z * d1, 0.5f, 0.5f, k1, c.x + x * d1, y1 + up, c.z + z * d1, 0.5f, 0.5f, z0, c.x + x * d0, y0 + up, c.z + z * d0, 0.5f, 0.5f, z0);
                    g.strip(Pen.Tex.BEAM, c.x + x * d0, y0 + 0.1, c.z + z * d0, c.x + x * d1, y1 + 0.1, c.z + z * d1, 0.10f, 0.10f, 0, 1, Pen.argb(this.m.c1(), f0 * 0.5f), Pen.argb(this.m.c1(), f1 * 0.5f));
                }
            }
        }
    }

    // --- sound ---------------------------------------------------------------------------------------------------------------

    static final class Sonic extends Live {
        Sonic(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Vec3 d = this.b.normalize();
            float k = at(0);
            Vec3 p = this.a.add(this.b.scale(k));
            for (int i = 0; i < 6; i++) {
                Vec3 q = p.add(dir().scale(this.size * k * 0.9));
                Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 14).go(d.x * 0.3, d.y * 0.3 + 0.02, d.z * 0.3).big(0.4 + this.size * k * 0.12, 0.05).paint(0xF0FAFF, 0.28).turn(this.r.nextDouble() * 6, 0.03);
                b.dim = Math.max(0.5f, lit(q.x, q.y, q.z));
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 d = this.b.normalize(), side = d.cross(Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(d);
            int n = 40;
            for (int i = 0; i < 6; i++) {
                float k = at(pt) * 1.35f - i * 0.07f;
                if (k <= 0 || k >= 1) {
                    continue;
                }
                double s1 = 0.5 + this.size * k, s0 = s1 * 0.80 - 0.1;
                Vec3 p = this.a.add(this.b.scale(k)), q = p.subtract(d.scale(0.5 + k));
                int c = Pen.argb(this.m.c1(), (1 - k) * smooth(k * 10) * 0.9f), o = Pen.argb(this.m.c1(), 0);
                Vec3 was = side;
                for (int t = 1; t <= n; t++) {
                    Vec3 now = side.scale(Math.cos(t * Math.PI * 2 / n)).add(up.scale(Math.sin(t * Math.PI * 2 / n)));
                    Vec3 a0 = q.add(was.scale(s0)), a1 = q.add(now.scale(s0)), b0 = p.add(was.scale(s1)), b1 = p.add(now.scale(s1));
                    g.quad(Pen.Tex.LIGHT, a0.x, a0.y, a0.z, 0.5f, 0.5f, o, a1.x, a1.y, a1.z, 0.5f, 0.5f, o, b1.x, b1.y, b1.z, 0.5f, 0.5f, c, b0.x, b0.y, b0.z, 0.5f, 0.5f, c);
                    was = now;
                }
            }
        }
    }

    // --- riding the sea ------------------------------------------------------------------------------------------------------

    static final class Surf extends Live {
        private static final float[][] SHAPE = { { -2.4f, 0 }, { -1.6f, 0.22f }, { -0.9f, 0.55f }, { -0.3f, 0.86f }, { 0.2f, 1.0f }, { 0.55f, 0.86f }, { 0.75f, 0.52f }, { 0.95f, 0.16f }, { 1.25f, 0 } };
        private float yaw = Float.NaN, was;
        private double y = Double.NaN, wasY;
        private float lit = 1;

        Surf(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 mid(float pt) {
            Entity e = who();
            return e == null ? this.a : e.getPosition(pt);
        }

        @Override
        void tick() {
            Entity e = who();
            Vec3 p = mid(1);
            float to = e == null ? 0 : e.getYRot();
            this.was = Float.isNaN(this.yaw) ? to : this.yaw;
            this.yaw = Float.isNaN(this.yaw) ? to : this.yaw + Mth.wrapDegrees(to - this.yaw) * 0.35f;
            double t = top(p.x, p.y + 1, p.z);
            this.wasY = Double.isNaN(this.y) ? p.y : this.y;
            this.y = Double.isNaN(t) ? this.wasY + (p.y - this.wasY) * 0.4 : this.wasY + (t - this.wasY) * 0.5;
            this.lit = Math.max(0.35f, lit(p.x, p.y + 1, p.z));
            Vec3 f = Vec3.directionFromRotation(0, this.yaw), s = new Vec3(-f.z, 0, f.x);
            for (int i = 0; i < 16; i++) {
                double w = rnd(-1, 1) * this.size;
                Vec3 q = new Vec3(p.x, this.y + rnd(0.1, 1.2), p.z).add(s.scale(w)).add(f.scale(rnd(-2.2, 1.3)));
                if (i % 3 == 0) {
                    Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 24).go(-f.x * 0.05, 0.03, -f.z * 0.05).big(0.6, 0.05).paint(Pen.mix(this.m.c2(), 0xFFFFFF, 0.6f), 0.4).turn(this.r.nextDouble() * 6, 0.02);
                    b.dim = this.lit;
                    add(b);
                } else {
                    Bit b = Bit.cell(i % 2 == 0 ? Bit.SPLASH : Bit.DROP, q.x, q.y, q.z, 22, Pen.mix(this.m.c2(), 0xFFFFFF, 0.4f)).go(s.x * w * 0.03, 0.16, s.z * w * 0.03);
                    b.dim = this.lit;
                    add(b);
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (Float.isNaN(this.yaw)) {
                return;
            }
            float t = this.age + pt, k = smooth(t / 8) * smooth((this.life - t) / 8), turn = this.was + (this.yaw - this.was) * pt;
            if (k < 0.03f) {
                return;
            }
            Vec3 p = mid(pt);
            int light = LightTexture.pack(8, 15);
            float r = 0.62f, g = 0.92f, b = 0.96f;
            for (int i = -1; i <= 1; i += 2) {
                float ph = t * 0.55f + i;
                poses.pushPose();
                poses.translate(p.x - cam.x, Mth.lerp(pt, this.wasY, this.y) - cam.y, p.z - cam.z);
                poses.mulPose(Axis.YP.rotationDegrees(-turn));
                poses.translate(i * 0.95, 0.35 + 0.18 * Mth.sin(ph + 0.6f), 3.1);
                poses.mulPose(Axis.XP.rotation(-0.22f - 0.14f * Mth.sin(ph)));
                poses.scale(k * 1.05f, k * 1.05f, k * 1.05f);
                Things.mesh("horse", poses, to, light, r, g, b, 1);
                poses.pushPose();
                poses.translate(0, 1.15, -0.72);
                poses.mulPose(Axis.YP.rotation(0.25f * Mth.sin(ph * 0.7f)));
                Things.mesh("fishtail", poses, to, light, 1, 1, 1, 1);
                poses.popPose();
                for (int l = 0; l < 2; l++) {
                    float q = ph + l * 0.8f;
                    poses.pushPose();
                    poses.translate(l == 0 ? 0.16 : -0.16, 1.08, 0.46);
                    poses.mulPose(Axis.XP.rotation(-0.6f + 0.8f * Mth.sin(q)));
                    Things.mesh("horseleg", poses, to, light, r, g, b, 1);
                    poses.translate(0, -0.5, 0);
                    poses.mulPose(Axis.XP.rotation(Math.max(0, Mth.cos(q)) * 1.3f + 0.2f));
                    Things.mesh("horseshin", poses, to, light, r, g, b, 1);
                    poses.popPose();
                }
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            if (Float.isNaN(this.yaw)) {
                return;
            }
            float t = this.age + pt, k = smooth(t / 8) * smooth((this.life - t) / 8), hi = 1.5f * k;
            Vec3 p = mid(pt), f = Vec3.directionFromRotation(0, this.was + (this.yaw - this.was) * pt), s = new Vec3(-f.z, 0, f.x);
            double y = Mth.lerp(pt, this.wasY, this.y) + 0.03;
            int deep = Pen.dim(this.m.c1(), this.lit), pale = Pen.dim(this.m.c2(), this.lit);
            int n = 12;
            for (int i = 0; i < n; i++) {
                double w0 = (i / (double) n * 2 - 1), w1 = ((i + 1) / (double) n * 2 - 1);
                double e0 = Math.sqrt(1 - Math.pow(Math.abs(w0), 3)) * hi, e1 = Math.sqrt(1 - Math.pow(Math.abs(w1), 3)) * hi;
                for (int j = 0; j < SHAPE.length - 1; j++) {
                    Vec3 q0 = p.add(s.scale(w0 * this.size)), q1 = p.add(s.scale(w1 * this.size));
                    float u0 = i * 0.2f, u1 = (i + 1) * 0.2f, v0 = j * 0.16f - t * 0.05f, v1 = (j + 1) * 0.16f - t * 0.05f;
                    for (int layer = 0; layer < 2; layer++) {
                        double l = layer * 0.04;
                        float o0 = k * smooth((1 - (float) Math.abs(w0)) * 3.2f), o1 = k * smooth((1 - (float) Math.abs(w1)) * 3.2f), b0 = Math.min(1, j * 0.9f), b1 = Math.min(1, (SHAPE.length - 2 - j) * 1.1f), l0 = 0.85f * b0, l1 = 0.85f * b1;
                        int m0 = Pen.mix(deep, pale, SHAPE[j][1]), m1 = Pen.mix(deep, pale, SHAPE[j + 1][1]), w = Pen.mix(pale, 0xFFFFFF, 0.7f);
                        if (layer == 1) {
                            m0 = m1 = w;
                            l0 = (j > 2 ? 0.8f : 0.35f) * b0;
                            l1 = (j > 1 ? 0.8f : 0.35f) * b1;
                        }
                        int c0 = Pen.argb(m0, l0 * o0), c1 = Pen.argb(m1, l1 * o0), c2 = Pen.argb(m1, l1 * o1), c3 = Pen.argb(m0, l0 * o1);
                        g.quad(layer == 0 ? Pen.Tex.WATER : Pen.Tex.FOAM, q0.x + f.x * SHAPE[j][0], y + l + SHAPE[j][1] * e0, q0.z + f.z * SHAPE[j][0], u0, v0, c0, q0.x + f.x * SHAPE[j + 1][0], y + l + SHAPE[j + 1][1] * e0, q0.z + f.z * SHAPE[j + 1][0], u0, v1,
                                c1, q1.x + f.x * SHAPE[j + 1][0], y + l + SHAPE[j + 1][1] * e1, q1.z + f.z * SHAPE[j + 1][0], u1, v1, c2, q1.x + f.x * SHAPE[j][0], y + l + SHAPE[j][1] * e1, q1.z + f.z * SHAPE[j][0], u1, v0, c3);
                    }
                }
            }
        }
    }

    // --- a door --------------------------------------------------------------------------------------------------------------

    static final class Door extends Live {
        private final Vec3 d, s;

        Door(FxMsg m, ClientLevel l) {
            super(m, l);
            this.d = this.b.multiply(1, 0, 1).normalize();
            this.s = new Vec3(-this.d.z, 0, this.d.x);
        }

        private float up(float t) {
            return ease(Math.min(1, t / 14)) * smooth((this.life - t) / 14);
        }

        @Override
        void tick() {
            Vec3 p = this.a.add(this.s.scale(gauss() * this.size * 0.16)).add(0, this.size * rnd(0.05, 0.8), 0);
            add(Bit.cell(Bit.GLINT, p.x, p.y, p.z, 40, this.m.c1()).go(this.d.x * gauss() * 0.04, 0.02, this.d.z * gauss() * 0.04));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float u = up(this.age + pt);
            if (u < 0.03f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            face(poses, this.d);
            poses.scale(this.size, this.size * u, this.size);
            boolean ivory = this.m.x() == 1;
            Things.mesh("dreamdoor", poses, to, LightTexture.pack(11, 15), ivory ? 1 : 0.62f, ivory ? 0.97f : 0.46f, ivory ? 0.90f : 0.30f, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, u = up(t);
            double w = this.size * 0.27, h = this.size * 0.84 * u;
            for (int layer = 0; layer < 2; layer++) {
                float o = t * 0.006f * (layer * 2 - 1);
                int c = Pen.argb(layer == 0 ? this.m.c1() : this.m.c2(), layer == 0 ? 0.95f : 0.8f), hi = c;
                Pen.Tex tex = layer == 0 ? Pen.Tex.NIGHT : Pen.Tex.MIST_LIGHT;
                float u0 = layer == 0 ? 0.5f : o, u1 = layer == 0 ? 0.5f : o + 0.5f, v0 = layer == 0 ? 0.5f : o * 1.7f, v1 = layer == 0 ? 0.5f : o * 1.7f + 0.9f;
                double z = layer * 0.02;
                for (int side = -1; side <= 1; side += layer == 0 ? 3 : 2) {
                    g.quad(tex, this.a.x - this.s.x * w + this.d.x * z * side, this.a.y + 0.02, this.a.z - this.s.z * w + this.d.z * z * side, u0, v1, c, this.a.x + this.s.x * w + this.d.x * z * side, this.a.y + 0.02, this.a.z + this.s.z * w + this.d.z * z * side, u1, v1,
                            c, this.a.x + this.s.x * w + this.d.x * z * side, this.a.y + h, this.a.z + this.s.z * w + this.d.z * z * side, u1, v0, hi, this.a.x - this.s.x * w + this.d.x * z * side, this.a.y + h, this.a.z - this.s.z * w + this.d.z * z * side, u0, v0, hi);
                }
            }
            g.glow(this.a.x, this.a.y + this.size * 0.45, this.a.z, this.size * 0.9f, this.m.c2(), 0.4f * u);
        }
    }

    // --- made small ----------------------------------------------------------------------------------------------------------

    /** Nothing of its own to see: it tells the one who draws creatures how big this one is. */
    static final class Tiny extends Live {
        Tiny(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            Smalls.shrink(this.m.x(), this.size, this.life);
        }
    }

    // --- a road of wind ------------------------------------------------------------------------------------------------------

    static final class Road extends Live {
        Road(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Vec3 d = this.b.subtract(this.a), f = d.normalize();
            for (int i = 0; i < 7; i++) {
                double k = this.r.nextDouble();
                Vec3 p = this.a.add(d.scale(k)).add(dir().scale(this.size * 0.9));
                Bit b = this.r.nextInt(3) == 0 ? Bit.cell(this.r.nextBoolean() ? Bit.LEAF : Bit.PETAL, p.x, p.y, p.z, 26, 0xFFFFFF) : Bit.cell(Bit.GLINT, p.x, p.y, p.z, 18, this.m.c1());
                b.go(f.x * 1.1, f.y * 1.1, f.z * 1.1);
                b.drag = 0.99f;
                b.fall = 0;
                b.hits = false;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 12) * smooth((this.life - t) / 16);
            Vec3 d = this.b.subtract(this.a), f = d.normalize(), s = f.cross(Math.abs(f.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), u = s.cross(f);
            double l = d.length();
            int n = Mth.clamp((int) (l * 2.4), 16, 130);
            for (int i = 0; i < 7; i++) {
                Vec3[] p = new Vec3[n + 1];
                for (int j = 0; j <= n; j++) {
                    double k = (double) j / n, an = i * 0.898 + k * l * 0.16 - t * 0.30, w = this.size * (0.75 + 0.25 * Math.sin(i * 2.1 + k * 9 + t * 0.07)) * (0.5 + 0.5 * smooth((float) Math.min(k, 1 - k) * 8));
                    p[j] = this.a.add(d.scale(k)).add(s.scale(Math.cos(an) * w)).add(u.scale(Math.sin(an) * w));
                }
                g.ribbon(Pen.Tex.LIGHT, p, 1, 0.05f + 0.03f * (i % 3), 0.7f, 0.5f, 0, this.m.c1(), a * 0.75f);
            }
        }
    }

    private Legends() {
    }
}
