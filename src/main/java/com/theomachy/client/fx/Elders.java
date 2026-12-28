package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.theomachy.client.ClientGods;
import com.theomachy.client.Guises;
import com.theomachy.client.Smalls;
import com.theomachy.god.God;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** What the powers of the last ten look like: other shapes, beasts, gold, a cauldron, engines, gates, coins, hands. */
final class Elders {
    private static final int LION = 0, BOAR = 1, SNAKE = 2, WATER = 3, TREE = 4, BLAZE = 5, KIND = 100;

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

    private static void yaw(PoseStack poses, Vec3 d) {
        poses.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
    }

    private static Vec3 turned(Vec3 d, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(d.x * c - d.z * s, d.y, d.x * s + d.z * c);
    }

    /** A ring of light that faces whoever is looking. */
    private static void circle(Pen g, double x, double y, double z, float r, float w, int c) {
        Vec3[] p = new Vec3[41];
        for (int i = 0; i < p.length; i++) {
            double a = i * Math.PI / 20, co = Math.cos(a) * r, si = Math.sin(a) * r;
            p[i] = new Vec3(x + g.lx * co + g.ux * si, y + g.ly * co + g.uy * si, z + g.lz * co + g.uz * si);
        }
        g.ribbon(Pen.Tex.BEAM, p, 1, w, 1, 0, 0.1f, c & 0xFFFFFF, (c >>> 24) / 255f);
    }

    // --- beasts --------------------------------------------------------------------------------------------------------------

    /** What it's made of: its own hide, or the sea. */
    private record Hide(int light, float r, float g, float b, float a, float glow, int tint) {
        void part(String name, PoseStack poses, MultiBufferSource to) {
            Things.mesh(name, poses, to, this.light, this.r, this.g, this.b, this.a);
            if (this.glow > 0) {
                Things.burning(name, poses, to, red(this.tint) * this.glow, green(this.tint) * this.glow, blue(this.tint) * this.glow);
            }
        }
    }

    /**
     * A lion or a boar, standing at the origin and facing z. go is how fast it's running, from 0 to 1, and ph where it is in its
     * stride; bite opens the mouth, and up is how far its front half has left the ground.
     */
    private static void beast(int what, PoseStack poses, MultiBufferSource to, Hide h, float ph, float go, float bite, float up, float t) {
        boolean lion = what == LION;
        float bob = go * 0.10f * Mth.sin(ph + 0.6f) + (1 - go) * 0.012f * Mth.sin(t * 0.12f), pitch = -0.13f * go * Mth.sin(ph) - up * 0.75f, bend = go * 0.10f * Mth.sin(ph + 1.2f);
        poses.pushPose();
        poses.translate(0, bob, 0);
        poses.translate(0, 0.9, -0.5);
        poses.mulPose(Axis.XP.rotation(pitch));
        poses.translate(0, -0.9, 0.5);
        poses.pushPose();
        // it breathes
        float in = 1 + 0.012f * Mth.sin(t * 0.18f);
        poses.scale(in, 1, 1);
        h.part(lion ? "lionbody" : "boarbody", poses, to);
        if (lion) {
            poses.pushPose();
            poses.translate(0, 1.38, 1.0);
            poses.mulPose(Axis.XP.rotation(bite * 0.55f));
            poses.translate(0, -1.38, -1.0);
            h.part("lionjaw", poses, to);
            poses.popPose();
            poses.pushPose();
            poses.translate(0, 1.14, -0.82);
            poses.mulPose(Axis.YP.rotation(0.32f * Mth.sin(t * 0.15f)));
            poses.mulPose(Axis.XP.rotation(0.62f * go + bend));
            h.part("liontail", poses, to);
            poses.popPose();
        }
        poses.popPose();
        for (int l = 0; l < 4; l++) {
            boolean front = l < 2;
            float q = ph + (front ? 0 : 2.5f) + (l % 2) * 0.55f, still = front ? 0.05f : 0.10f;
            float thigh = go * ((front ? -0.35f : 0.12f) + 0.85f * Mth.sin(q)) + (1 - go) * still, knee = go * ((front ? 1 : 0.9f) * Math.max(0, Mth.cos(q)) * 1.25f + 0.1f) + (1 - go) * (front ? -0.05f : -0.16f);
            if (front && up > 0) {
                // reaching for something
                thigh = Mth.lerp(up, thigh, -1.25f + 0.35f * Mth.sin(t * 0.9f + l * 2));
                knee = Mth.lerp(up, knee, 0.5f + 0.4f * Mth.sin(t * 0.9f + l * 2 + 1));
            }
            poses.pushPose();
            double x = lion ? 0.175 : 0.19, y = lion ? 0.93 : 0.70, z = lion ? front ? 0.47 : -0.56 : front ? 0.36 : -0.55;
            poses.translate(l % 2 == 0 ? x : -x, y, z);
            poses.mulPose(Axis.XP.rotation(thigh));
            h.part(lion ? "lionleg" : "boarleg", poses, to);
            poses.translate(0, lion ? -0.44 : -0.33, 0);
            poses.mulPose(Axis.XP.rotation(front ? knee : knee * 0.9f));
            h.part(lion ? "lionshin" : "boarshin", poses, to);
            poses.popPose();
        }
        poses.popPose();
    }

    // --- another shape -------------------------------------------------------------------------------------------------------

    static final class Form extends Live {
        /** What everyone is wearing now: a new one ends the last. */
        private static final Map<Integer, Form> NOW = new HashMap<>();
        private final int what;
        private Entity dummy;
        private God was;
        private Vec3 at;
        private double far;
        private float ph, pho, go, goo, yaw, yawo, lit = 1;
        private float[] shape;
        private int when = -9;

        Form(FxMsg m, ClientLevel l) {
            super(m, l);
            this.what = m.c2();
        }

        @Override
        void start() {
            NOW.values().removeIf(o -> o.age >= o.life || o.level != this.level);
            NOW.put(this.m.x(), this);
            Entity e = who();
            this.was = ClientGods.god(e);
            if (e instanceof LivingEntity o) {
                this.yaw = this.yawo = o.yBodyRot;
            }
            if (this.what >= KIND) {
                EntityType<?> k = BuiltInRegistries.ENTITY_TYPE.byId(this.what - KIND);
                this.dummy = k == null ? null : k.create(this.level);
            }
            if (e != null && e == Minecraft.getInstance().player && this.life >= 40) {
                Guises.outside(this.life);
            }
        }

        private boolean on(Entity e) {
            return e != null && e.isAlive() && NOW.get(this.m.x()) == this && ClientGods.god(e) == this.was;
        }

        @Override
        void tick() {
            Entity e = who();
            if (!on(e)) {
                if (NOW.get(this.m.x()) == this) {
                    NOW.remove(this.m.x());
                    if (e != null && e == Minecraft.getInstance().player) {
                        Guises.inside();
                    }
                }
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            if (this.age < this.life - 1) {
                Guises.hide(e.getId());
            } else {
                splash(e, 22);
            }
            Vec3 p = e.position(), v = this.at == null ? Vec3.ZERO : p.subtract(this.at);
            this.at = p;
            double fast = v.multiply(1, 0, 1).length();
            this.goo = this.go;
            this.go += ((float) Math.min(1, fast / 0.35) - this.go) * 0.35f;
            this.pho = this.ph;
            this.ph += (float) Math.min(0.75, 0.10 * this.go + fast * 0.62);
            this.yawo = this.yaw;
            float want = fast > 0.06 && (this.what == LION || this.what == BOAR) ? (float) Math.toDegrees(Math.atan2(-v.x, v.z)) : e instanceof LivingEntity o ? o.yBodyRot : e.getYRot();
            this.yaw += Mth.wrapDegrees(want - this.yaw) * 0.4f;
            this.lit = lit(p.x, p.y + 1, p.z);
            if (this.dummy != null) {
                Entity d = this.dummy;
                d.tickCount++;
                d.setPos(p.x, p.y, p.z);
                d.xo = p.x;
                d.yo = p.y;
                d.zo = p.z;
                d.setOnGround(e.onGround());
                d.setYRot(e.getYRot());
                d.yRotO = e.getYRot();
                d.xRotO = d.getXRot();
                d.setXRot(e.getXRot());
                if (d instanceof LivingEntity o) {
                    o.yBodyRotO = this.yawo;
                    o.yBodyRot = this.yaw;
                    o.yHeadRotO = o.yHeadRot;
                    o.yHeadRot = e.getYHeadRot();
                    o.walkAnimation.update((float) Math.min(1, fast * 4), 0.4f);
                }
            }
            if (own(e)) {
                return;
            }
            if (this.what == WATER) {
                for (int i = 0; i < 4; i++) {
                    Vec3 q = p.add(gauss() * 0.35, this.r.nextDouble() * 1.9, gauss() * 0.35);
                    Bit b = Bit.cell(i == 0 ? Bit.SPLASH : Bit.DROP, q.x, q.y, q.z, 18, 0xD8FFF4).go(-v.x * 0.2, 0.02, -v.z * 0.2);
                    b.dim = Math.max(0.5f, this.lit);
                    add(b);
                }
            } else if (this.what == BLAZE) {
                for (int i = 0; i < 7; i++) {
                    Vec3 q = p.add(gauss() * 0.30, this.r.nextDouble() * 1.8, gauss() * 0.30);
                    add(new Bit(i % 2 == 0 ? Bit.Look.FIRE : Bit.Look.FLAME, q.x, q.y, q.z, 16).go(0, 0.07, 0).big(0.42, 0.01).turn(this.r.nextDouble() * 6, 0.04));
                }
                add(Bit.cell(Bit.EMBER, p.x + gauss() * 0.4, p.y + 1.4, p.z + gauss() * 0.4, 30, 0xFFFFFF).go(gauss() * 0.05, 0.12, gauss() * 0.05));
            } else if (this.what < KIND && this.r.nextInt(2) == 0) {
                // it leaves wet footprints
                Bit b = Bit.cell(Bit.DROP, p.x + gauss() * 0.5, p.y + 0.3 + this.r.nextDouble(), p.z + gauss() * 0.5, 18, 0xD8FFF4).go(0, -0.02, 0);
                b.dim = Math.max(0.5f, this.lit);
                add(b);
            }
        }

        private void splash(Entity e, int n) {
            for (int i = 0; i < n; i++) {
                Vec3 q = e.position().add(gauss() * 0.4, this.r.nextDouble() * 1.7, gauss() * 0.4);
                Bit b = Bit.cell(Bit.DROP, q.x, q.y, q.z, 26, 0xD8FFF4).go(gauss() * 0.10, 0.12, gauss() * 0.10);
                b.dim = Math.max(0.5f, this.lit);
                add(b);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (!on(e) || own(e)) {
                return;
            }
            float t = this.age + pt, k = smooth(t / 5) * smooth((this.life - t) / 3), s = this.size * (0.55f + 0.45f * k), ya = Mth.rotLerp(pt, this.yawo, this.yaw);
            Vec3 p = e.getPosition(pt);
            int light = LightTexture.pack(4, Math.max(4, (int) (this.lit * 15)));
            if (this.what == WATER || this.what == BLAZE) {
                if (this.age - this.when >= 1) {
                    this.when = this.age;
                    Guises.look(true);
                    try {
                        this.shape = Things.Ghost.shape(e, pt);
                    } finally {
                        Guises.look(false);
                    }
                }
                return;
            }
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.scale(s, s, s);
            if (this.dummy != null) {
                Minecraft.getInstance().getEntityRenderDispatcher().render(this.dummy, 0, 0, 0, ya, pt, poses, to, light);
                return;
            }
            poses.mulPose(Axis.YP.rotationDegrees(-ya));
            // its own hide, and wet
            Hide sea = new Hide(light, 1, 1, 1, 1, this.what == SNAKE ? 0.10f : 0.045f, this.m.c1());
            switch (this.what) {
                case LION, BOAR -> {
                    boolean air = this.what == LION && !e.onGround();
                    beast(this.what, poses, to, sea, Mth.lerp(pt, this.pho, this.ph), air ? 0.3f : Mth.lerp(pt, this.goo, this.go), this.what == LION ? 0.75f + 0.25f * Mth.sin(t * 0.5f) : 0, air ? 0.55f : 0, t);
                }
                case SNAKE -> {
                    // it sways, and strikes
                    float strike = (t % 13) / 13;
                    poses.mulPose(Axis.YP.rotation(0.35f * Mth.sin(t * 0.16f)));
                    poses.mulPose(Axis.XP.rotation(strike < 0.3f ? 0.35f * smooth(strike / 0.3f) : 0.35f * (1 - smooth((strike - 0.3f) / 0.5f))));
                    sea.part("snakecoil", poses, to);
                }
                default -> {
                    float grow = ease(Math.min(1, t / 9));
                    poses.scale(0.6f + 0.4f * grow, grow, 0.6f + 0.4f * grow);
                    poses.mulPose(Axis.ZP.rotation(0.025f * Mth.sin(t * 0.17f)));
                    Things.mesh("treeman", poses, to, light, 1, 1, 1, 1);
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (!on(e) || own(e)) {
                return;
            }
            Vec3 o = e.getPosition(pt);
            float t = this.age + pt, k = smooth(t / 5) * smooth((this.life - t) / 3);
            if (this.shape != null && (this.what == WATER || this.what == BLAZE)) {
                boolean wet = this.what == WATER;
                double vx = g.cx - o.x, vy = g.cy - o.y - 1, vz = g.cz - o.z, vl = Math.max(0.01, Math.sqrt(vx * vx + vy * vy + vz * vz));
                int c1 = this.m.c1();
                float[] q = this.shape;
                for (int i = 0; i + 24 <= q.length; i += 24) {
                    // clear in the middle, and bright where it turns away
                    float f = 1 - (float) Math.abs((q[i + 3] * vx + q[i + 4] * vy + q[i + 5] * vz) / vl);
                    double[] w = new double[12];
                    for (int j = 0; j < 4; j++) {
                        double y = q[i + j * 6 + 1], sway = 0.05 * Math.sin(t * 0.35 + y * 5) * (wet ? 1 : 0.5);
                        w[j * 3] = o.x + q[i + j * 6] * 1.05 + sway;
                        w[j * 3 + 1] = o.y + y + 0.03 * Math.sin(t * 0.27 + q[i + j * 6] * 9);
                        w[j * 3 + 2] = o.z + q[i + j * 6 + 2] * 1.05 + 0.05 * Math.cos(t * 0.31 + y * 6);
                    }
                    float u = (float) (w[0] * 0.4 + w[2] * 0.4 + t * 0.02), v = (float) (w[1] * 0.5 - t * 0.05);
                    if (wet) {
                        int c = Pen.argb(Pen.mix(0x2A9A9A, 0xE8FFFA, f * 0.8f), k * (0.42f + 0.40f * f));
                        g.quad(Pen.Tex.WATER, w[0], w[1], w[2], u, v, c, w[3], w[4], w[5], u + 0.3f, v, c, w[6], w[7], w[8], u + 0.3f, v + 0.3f, c, w[9], w[10], w[11], u, v + 0.3f, c);
                    }
                    int c = Pen.argb(wet ? c1 : 0xFF8A2A, k * (wet ? 0.10f + 0.30f * f : 0.35f + 0.45f * f));
                    g.quad(Pen.Tex.LIGHT, w[0], w[1], w[2], 0.5f, 0.5f, c, w[3], w[4], w[5], 0.5f, 0.5f, c, w[6], w[7], w[8], 0.5f, 0.5f, c, w[9], w[10], w[11], 0.5f, 0.5f, c);
                }
                g.glow(o.x, o.y + 1, o.z, wet ? 1.6f : 2.8f, wet ? c1 : 0xFF7A2A, k * (wet ? 0.35f : 0.8f));
            } else if (this.what < KIND) {
                g.glow(o.x, o.y + 1 * this.size, o.z, 1.8f * this.size, this.m.c1(), k * 0.22f);
            }
            // the moment it happens
            if (t < 7) {
                g.glow(o.x, o.y + 1, o.z, 1.2f + t * 0.4f, this.m.c1(), (1 - t / 7) * 0.9f);
                circle(g, o.x, o.y + 1, o.z, 0.5f + t * 0.42f, 0.16f, Pen.argb(this.m.c1(), 1 - t / 7));
            }
        }
    }

    // --- something set on somebody -------------------------------------------------------------------------------------------

    static final class Pack extends Live {
        private final int run;
        private double y = Double.NaN, yo;
        private float lit = 1;

        Pack(FxMsg m, ClientLevel l) {
            super(m, l);
            this.run = Math.max(1, m.life() - 40);
        }

        private Vec3 on(float t) {
            Vec3 p = this.a.lerp(this.b, Math.min(1, t / this.run));
            Entity e = who();
            if (e != null && t > this.run * 0.5f) {
                // it goes after them, wherever they've got to
                double k = smooth((t - this.run * 0.5f) / (this.run * 0.5f));
                p = p.lerp(e.position(), k);
            }
            return p;
        }

        @Override
        void tick() {
            Vec3 p = on(this.age + 1);
            double q = top(p.x, (Double.isNaN(this.y) ? this.a.y : this.y) + 2, p.z);
            this.yo = Double.isNaN(this.y) ? this.a.y : this.y;
            this.y = Double.isNaN(q) ? this.yo : this.yo + Mth.clamp(q - this.yo, -0.6, 0.8);
            this.lit = lit(p.x, this.y + 1, p.z);
            int c = dust(p.x, this.y, p.z);
            for (int i = 0; i < (this.age < this.run ? 2 : 1); i++) {
                Bit b = new Bit(Bit.Look.SMOKE, p.x + gauss() * 0.4, this.y + 0.15, p.z + gauss() * 0.4, 22).go(gauss() * 0.02, 0.04, gauss() * 0.02).big(0.4 * this.size, 0.04).paint(c, 0.42).turn(this.r.nextDouble() * 6, 0.03);
                b.dim = Math.max(0.35f, this.lit);
                add(b);
            }
            if (this.age >= this.life - 1 && who() == null || this.age == this.life - 1) {
                for (int i = 0; i < 12; i++) {
                    add(Bit.cell(Bit.GLINT, p.x + gauss() * 0.5, this.y + this.r.nextDouble() * 1.4, p.z + gauss() * 0.5, 30, 0xFF9AD0).go(gauss() * 0.04, 0.05, gauss() * 0.04));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (Double.isNaN(this.y)) {
                return;
            }
            float t = this.age + pt, s = this.size * smooth(t / 5) * smooth((this.life - t) / 6);
            if (s < 0.05f) {
                return;
            }
            Entity e = who();
            boolean there = t >= this.run;
            Vec3 p = on(t), d = on(t + 0.5f).subtract(on(Math.max(0, t - 0.5f))).multiply(1, 0, 1);
            if (d.lengthSqr() < 1.0E-4) {
                d = this.b.subtract(this.a).multiply(1, 0, 1);
            }
            double y = Mth.lerp(pt, this.yo, this.y);
            float up = 0;
            if (there && e != null) {
                // on top of them
                float k = smooth((t - this.run) / 5);
                p = p.subtract(d.normalize().scale(0.75 * this.size * k));
                y = Mth.lerp(k, y, e.getPosition(pt).y + e.getBbHeight() * 0.30);
                up = k * 0.85f;
            } else {
                // the last few strides are one leap
                float k = Mth.clamp((t - this.run + 7) / 7, 0, 1);
                y += Math.sin(k * Math.PI) * 1.3 * this.size;
                up = (float) Math.sin(k * Math.PI) * 0.6f;
            }
            poses.translate(p.x - cam.x, y - cam.y, p.z - cam.z);
            yaw(poses, d);
            poses.scale(s, s, s);
            if (there && e != null) {
                poses.mulPose(Axis.YP.rotation(0.16f * Mth.sin(t * 1.3f)));
            }
            int c = this.m.c2();
            Hide h = new Hide(LightTexture.pack(3, Math.max(4, (int) (this.lit * 15))), 1, 1, 1, 1, 0, 0);
            beast(c, poses, to, h, t * 0.62f, there && e != null ? 0.12f : 1, there ? 0.5f + 0.5f * Mth.sin(t * 0.85f) : 0.35f, up, t);
        }
    }

    // --- solid metal ---------------------------------------------------------------------------------------------------------

    static final class Gild extends Live {
        private float[] shape;
        private float yaw;
        private boolean tried;

        Gild(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            Guises.hide(e.getId());
            if (this.m.c1() == 0xFFD84A && this.r.nextInt(3) == 0) {
                Vec3 p = e.position().add(gauss() * e.getBbWidth() * 0.6, this.r.nextDouble() * e.getBbHeight(), gauss() * e.getBbWidth() * 0.6);
                add(Bit.cell(Bit.GLINT, p.x, p.y, p.z, 20, 0xFFF4C0));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                return;
            }
            if (!this.tried) {
                this.tried = true;
                Guises.look(true);
                try {
                    this.shape = Things.Ghost.shape(e, pt);
                } finally {
                    Guises.look(false);
                }
            }
            if (this.shape == null) {
                return;
            }
            Vec3 p = e.getPosition(pt);
            float t = this.age + pt;
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            poses.scale(1.015f, 1.01f, 1.015f);
            boolean gold = this.m.c1() == 0xFFD84A;
            float l = gold ? 1 : 0.9f, r = gold ? 1 : red(this.m.c1()) * l, gr = gold ? 1 : green(this.m.c1()) * l, b = gold ? 1 : blue(this.m.c1()) * l;
            VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(Things.TEXTURE));
            Matrix4f m = poses.last().pose();
            Matrix3f k = poses.last().normal();
            float[] q = this.shape;
            int light = gold ? LightTexture.pack(8, 15) : LightTexture.pack(2, 14);
            for (int i = 0; i + 6 <= q.length; i += 6) {
                float nx = q[i + 3], ny = q[i + 4], nz = q[i + 5];
                float qx = k.m00() * nx + k.m10() * ny + k.m20() * nz, qy = k.m01() * nx + k.m11() * ny + k.m21() * nz, qz = k.m02() * nx + k.m12() * ny + k.m22() * nz;
                float ql = Math.max(0.001f, Mth.sqrt(qx * qx + qy * qy + qz * qz)), u, v;
                if (gold) {
                    // what it reflects goes by which way it faces, and flat sides aren't quite flat
                    float w = 0.10f * Mth.sin(q[i] * 7 + q[i + 1] * 5);
                    u = 0.125f + (qx / ql + w) * 0.105f;
                    v = 0.125f - (qy / ql + w * 0.7f) * 0.105f;
                } else {
                    int j = i / 6 % 4;
                    u = 0.02f + (j == 1 || j == 2 ? 0.2f : 0);
                    v = 0.52f + (j >= 2 ? 0.2f : 0);
                }
                vc.vertex(m.m00() * q[i] + m.m10() * q[i + 1] + m.m20() * q[i + 2] + m.m30(), m.m01() * q[i] + m.m11() * q[i + 1] + m.m21() * q[i + 2] + m.m31(), m.m02() * q[i] + m.m12() * q[i + 1] + m.m22() * q[i + 2] + m.m32(),
                        r, gr, b, 1, u, v, OverlayTexture.NO_OVERLAY, light, qx / ql, qy / ql, qz / ql);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null || this.m.c1() != 0xFFD84A) {
                return;
            }
            float t = this.age + pt;
            Vec3 p = e.getPosition(pt).add(0, e.getBbHeight() * 0.5, 0);
            if (t < 12) {
                g.glow(p.x, p.y, p.z, e.getBbHeight() * 1.4f, 0xFFE08A, 1 - t / 12);
            }
            // a gleam goes over it now and then
            float k = (t % 46) / 10;
            if (k < 1) {
                g.shine(Pen.Tex.FLARE, p.x + (k - 0.5) * e.getBbWidth(), p.y + e.getBbHeight() * (0.35 - k * 0.3), p.z, 0.7f * (1 - Math.abs(k * 2 - 1)), 0.4f, Pen.argb(0xFFF6D8, 1));
            }
        }
    }

    // --- somebody being blown up like a skin of wine -------------------------------------------------------------------------

    static final class Bloat extends Live {
        Bloat(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            Smalls.swell(this.m.x(), this.size, this.life);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e != null && this.r.nextInt(2) == 0) {
                double s = Smalls.size(e, 0) * 0.5;
                add(Bit.cell(Bit.GLINT, e.getX() + gauss() * s * e.getBbWidth(), e.getY() + this.r.nextDouble() * e.getBbHeight() * s, e.getZ() + gauss() * s * e.getBbWidth(), 24, this.m.c1()).go(0, -0.03, 0));
            }
        }
    }

    // --- the spindle ---------------------------------------------------------------------------------------------------------

    static final class Spindle extends Live {
        private static final double[] RINGS = { 6, 11, 16, 21, 26 };

        Spindle(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private float up(float t) {
            return ease(Math.min(1, t / 34));
        }

        private double close(float t) {
            return t < this.m.x() ? 1 : Math.max(0.03, 1 - (t - this.m.x()) / 20.0);
        }

        private float gone(float t) {
            return smooth((this.life - t) / 24);
        }

        @Override
        void tick() {
            float u = up(this.age);
            for (int i = 0; i < 6; i++) {
                double an = this.r.nextDouble() * 6.28, d = RINGS[this.r.nextInt(5)] * close(this.age);
                Bit b = Bit.cell(Bit.GLINT, this.a.x + Math.cos(an) * d, this.a.y + this.r.nextDouble() * 14 * u, this.a.z + Math.sin(an) * d, 40, i % 2 == 0 ? this.m.c1() : this.m.c2()).go(0, 0.06, 0);
                b.size *= 1.6f;
                add(b);
            }
            if (this.age < 36) {
                int c = dust(this.a.x, this.a.y, this.a.z);
                for (int i = 0; i < 8; i++) {
                    double an = this.r.nextDouble() * 6.28;
                    add(new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * 3, this.a.y + 0.4, this.a.z + Math.sin(an) * 3, 40).go(Math.cos(an) * 0.10, 0.07, Math.sin(an) * 0.10).big(1.6, 0.06).paint(c, 0.6).turn(an, 0.02));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, u = up(t), k = gone(t);
            if (k < 0.03f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            poses.pushPose();
            poses.translate(0, -this.size * (1 - u) - this.size * 0.04, 0);
            poses.mulPose(Axis.YP.rotation(t * 0.09f));
            poses.scale(this.size * 1.5f * k, this.size, this.size * 1.5f * k);
            Things.mesh("worldspindle", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
            Things.burning("worldspindle", poses, to, 0.32f, 0.25f, 0.20f);
            poses.popPose();
            for (int i = 0; i < 5; i++) {
                float in = ease(Mth.clamp((t - 14 - i * 5) / 22, 0, 1));
                float r = (float) (RINGS[i] * close(t)) * in * k;
                if (r < 0.2f) {
                    continue;
                }
                poses.pushPose();
                poses.translate(0, 3.7 + i * 2.4, 0);
                poses.mulPose(Axis.XP.rotation(0.03f * Mth.sin(t * 0.03f + i * 2)));
                poses.mulPose(Axis.ZP.rotation(0.03f * Mth.cos(t * 0.027f + i * 1.7f)));
                poses.mulPose(Axis.YP.rotation((float) ((i % 2 == 0 ? -1 : 1) * t * (0.085 - i * 0.010))));
                poses.scale(r, 4 + r * 0.32f, r);
                Things.mesh("whorl", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
                Things.burning("whorl", poses, to, 0.40f, 0.32f, 0.24f);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = up(t) * gone(t);
            g.strip(Pen.Tex.BEAM, this.a.x, this.a.y, this.a.z, this.a.x, this.a.y + this.size * 3, this.a.z, 4.5f, 3, 0, 1, Pen.argb(this.m.c2(), k * 0.5f), Pen.argb(this.m.c2(), 0));
            g.strip(Pen.Tex.BEAM, this.a.x, this.a.y, this.a.z, this.a.x, this.a.y + this.size * 3, this.a.z, 1.3f, 0.7f, 0, 1, Pen.argb(this.m.c1(), k * 0.8f), Pen.argb(this.m.c1(), 0));
            g.glow(this.a.x, this.a.y + this.size * 0.97, this.a.z, 7, this.m.c1(), k * 0.9f);
            g.shine(Pen.Tex.RAYS, this.a.x, this.a.y + this.size * 0.97, this.a.z, 12, t * 0.01f, Pen.argb(this.m.c1(), k * 0.5f));
            for (int i = 0; i < 5; i++) {
                float in = ease(Mth.clamp((t - 14 - i * 5) / 22, 0, 1)) * k;
                double r = RINGS[i] * close(t) * in, y = this.a.y + 3.7 + i * 2.4;
                int n = 40;
                for (int j = 0; j < n && in > 0.05f; j++) {
                    double a0 = j * Math.PI * 2 / n, a1 = (j + 1) * Math.PI * 2 / n;
                    float w = 0.35f + 0.65f * Math.max(0, Mth.sin((float) (a0 * 2 + (i % 2 == 0 ? 1 : -1) * t * 0.17)));
                    int c = Pen.argb(i % 2 == 0 ? this.m.c1() : this.m.c2(), in * w * 0.8f);
                    g.strip(Pen.Tex.BEAM, this.a.x + Math.cos(a0) * r, y, this.a.z + Math.sin(a0) * r, this.a.x + Math.cos(a1) * r, y, this.a.z + Math.sin(a1) * r, 0.8f, 0.8f, 0, 1, c, c);
                }
                // each hangs by three threads from the top
                for (int j = 0; j < 3; j++) {
                    double an = j * 2.094 + (i % 2 == 0 ? 1 : -1) * t * (0.085 - i * 0.010);
                    g.strip(Pen.Tex.LIGHT, this.a.x, this.a.y + this.size * 0.93, this.a.z, this.a.x + Math.cos(an) * r, y, this.a.z + Math.sin(an) * r, 0.05f, 0.09f, 0.4f, 0.6f, Pen.argb(0xFFFFFF, in * 0.5f), Pen.argb(this.m.c1(), in * 0.8f));
                }
            }
        }
    }

    // --- a curtain -----------------------------------------------------------------------------------------------------------

    static final class Hoop extends Live {
        private final double[] h;
        private final int n;
        private final boolean fire;

        Hoop(FxMsg m, ClientLevel l) {
            super(m, l);
            this.n = Mth.clamp((int) (this.size * 6.28 / 1.15), 24, 150);
            this.h = new double[this.n + 1];
            java.util.Arrays.fill(this.h, this.a.y);
            this.fire = m.c1() == 0xFF7A2A;
        }

        @Override
        void tick() {
            if (this.age % 10 == 0) {
                for (int i = 0; i <= this.n; i++) {
                    double an = i * Math.PI * 2 / this.n, y = top(this.a.x + Math.cos(an) * this.size, this.h[i] + 2, this.a.z + Math.sin(an) * this.size);
                    this.h[i] = Double.isNaN(y) ? this.a.y : Mth.clamp(y, this.a.y - 6, this.a.y + 6);
                }
                this.h[this.n] = this.h[0];
            }
            for (int i = 0; i < (this.fire ? 18 : 6); i++) {
                int j = this.r.nextInt(this.n);
                double an = (j + this.r.nextDouble()) * Math.PI * 2 / this.n, x = this.a.x + Math.cos(an) * this.size, z = this.a.z + Math.sin(an) * this.size;
                if (this.fire) {
                    add(new Bit(i % 2 == 0 ? Bit.Look.FIRE : Bit.Look.FLAME, x, this.h[j] + this.r.nextDouble() * this.b.y * 0.6, z, 20).go(0, 0.10, 0).big(1.1, 0.04).turn(this.r.nextDouble() * 6, 0.03));
                } else {
                    add(Bit.cell(Bit.GLINT, x, this.h[j] + this.r.nextDouble() * this.b.y, z, 30, this.m.c1()).go(0, 0.04, 0));
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 12) * smooth((this.life - t) / 14);
            double high = this.b.y * smooth(t / 16);
            for (int i = 0; i < this.n; i++) {
                double a0 = i * Math.PI * 2 / this.n, a1 = (i + 1) * Math.PI * 2 / this.n;
                double x0 = this.a.x + Math.cos(a0) * this.size, z0 = this.a.z + Math.sin(a0) * this.size, x1 = this.a.x + Math.cos(a1) * this.size, z1 = this.a.z + Math.sin(a1) * this.size;
                float f0 = 0.55f + 0.45f * Mth.sin((float) (a0 * 7 + t * 0.06)), f1 = 0.55f + 0.45f * Mth.sin((float) (a1 * 7 + t * 0.06));
                int c0 = Pen.argb(this.m.c1(), a * 0.40f * f0), c1 = Pen.argb(this.m.c1(), a * 0.40f * f1), no = Pen.argb(this.m.c2(), 0);
                float u = i * 0.13f;
                g.quad(Pen.Tex.MIST_LIGHT, x0, this.h[i], z0, u, t * 0.014f, c0, x1, this.h[i + 1], z1, u + 0.13f, t * 0.014f, c1, x1, this.h[i + 1] + high, z1, u + 0.13f, t * 0.014f + 0.8f, no, x0, this.h[i] + high, z0, u, t * 0.014f + 0.8f, no);
                if (!this.fire) {
                    // threads, and they never stop moving
                    double an = a0 + Math.sin(t * 0.03 + i * 1.3) * 0.02, tall = high * (0.55 + 0.45 * Math.sin(i * 2.4 + t * 0.05) * 0.5 + 0.2), x = this.a.x + Math.cos(an) * this.size, z = this.a.z + Math.sin(an) * this.size;
                    g.strip(Pen.Tex.LIGHT, x, this.h[i], z, x, this.h[i] + tall, z, 0.05f, 0.02f, 0.4f, 0.6f, Pen.argb(0xFFFFFF, a * 0.8f), Pen.argb(this.m.c1(), a * 0.1f));
                    g.strip(Pen.Tex.BEAM, x, this.h[i], z, x, this.h[i] + tall, z, 0.18f, 0.08f, 0, 1, Pen.argb(this.m.c1(), a * 0.5f), Pen.argb(this.m.c1(), 0));
                }
                g.strip(Pen.Tex.BEAM, x0, this.h[i] + 0.08, z0, x1, this.h[i + 1] + 0.08, z1, this.fire ? 0.5f : 0.22f, this.fire ? 0.5f : 0.22f, 0, 1, Pen.argb(this.m.c1(), a * f0), Pen.argb(this.m.c1(), a * f1));
            }
        }
    }

    // --- the cauldron --------------------------------------------------------------------------------------------------------

    static final class Cauldron extends Live {
        Cauldron(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        /** How far out of the ground it is. */
        private float up(float t) {
            return ease(Math.min(1, t / 26)) * smooth((this.life - t) / 34);
        }

        private double base(float t) {
            return this.a.y - this.size * 1.1 * (1 - up(t));
        }

        @Override
        void tick() {
            double y = base(this.age), s = this.size, top = y + s * 0.84;
            boolean over = this.age >= this.m.x();
            for (int i = 0; i < (over ? 16 : 7); i++) {
                double an = this.r.nextDouble() * 6.28, d = Math.sqrt(this.r.nextDouble()) * s * 0.85, x = this.a.x + Math.cos(an) * d, z = this.a.z + Math.sin(an) * d;
                Bit b = new Bit(Bit.Look.SMOKE, x, top, z, 44).go(gauss() * 0.02, 0.07 + this.r.nextDouble() * 0.05, gauss() * 0.02).big(s * 0.18, 0.05).paint(i % 3 == 0 ? this.m.c2() : this.m.c1(), 0.30).turn(this.r.nextDouble() * 6, 0.02);
                b.hits = false;
                add(b);
                Bit q = Bit.cell(i % 2 == 0 ? Bit.DROP : Bit.GLINT, x, top + 0.2, z, 26, this.m.c1()).go(gauss() * 0.06, 0.18 + this.r.nextDouble() * 0.16, gauss() * 0.06);
                q.size *= 2;
                add(q);
            }
            if (this.age < 30 || over && this.age < this.m.x() + 40) {
                int c = over ? this.m.c1() : dust(this.a.x + s, this.a.y, this.a.z);
                for (int i = 0; i < 10; i++) {
                    double an = this.r.nextDouble() * 6.28;
                    add(new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * s, this.a.y + 0.5, this.a.z + Math.sin(an) * s, 40).go(Math.cos(an) * 0.12, 0.08, Math.sin(an) * 0.12).big(1.8, 0.07).paint(c, 0.55).turn(an, 0.02));
                }
            }
            if (this.age % 2 == 0) {
                // somebody's lit it
                double an = this.r.nextDouble() * 6.28, d = this.r.nextDouble() * s * 0.7;
                add(new Bit(Bit.Look.SOUL, this.a.x + Math.cos(an) * d, this.a.y + 0.2, this.a.z + Math.sin(an) * d, 18).go(0, 0.06, 0).big(1.2, 0.02));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, s = this.size;
            if (up(t) < 0.02f) {
                return;
            }
            poses.translate(this.a.x - cam.x, base(t) - cam.y, this.a.z - cam.z);
            boolean over = t >= this.m.x();
            if (!over) {
                // it rocks on its feet as it comes to the boil
                float w = 0.012f + 0.05f * smooth((t - this.m.x() + 60) / 60);
                poses.mulPose(Axis.ZP.rotation(w * Mth.sin(t * 0.8f)));
                poses.mulPose(Axis.XP.rotation(w * Mth.cos(t * 0.73f)));
            }
            poses.pushPose();
            poses.scale(s, s, s);
            Things.mesh("cauldron", poses, to, LightTexture.pack(9, 13), 1, 1, 1, 1);
            poses.popPose();
            // round and round
            float an = -t * 0.11f;
            poses.translate(Math.cos(an) * s * 0.5, s * 0.72, Math.sin(an) * s * 0.5);
            poses.mulPose(Axis.YP.rotation(-an));
            poses.mulPose(Axis.ZP.rotation(-0.42f));
            poses.scale(s * 1.05f, s * 1.05f, s * 1.05f);
            Things.mesh("ladle", poses, to, LightTexture.pack(9, 13), 1, 1, 1, 1);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = up(t), s = this.size;
            if (k < 0.05f) {
                return;
            }
            double y = base(t) + s * (0.82 + (t >= this.m.x() ? 0.12 : 0.012 * Math.sin(t * 0.4)));
            int n = 28;
            for (int i = 0; i < n; i++) {
                double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
                for (int j = 0; j < 4; j++) {
                    double r0 = j / 4.0 * s * 0.92, r1 = (j + 1) / 4.0 * s * 0.92;
                    // the middle turns faster than the sides
                    float w0 = (float) (t * 0.05 * (1.8 - j * 0.35)), w1 = (float) (t * 0.05 * (1.8 - (j + 1) * 0.35));
                    double sag0 = -(1 - j / 4.0) * s * 0.10, sag1 = -(1 - (j + 1) / 4.0) * s * 0.10;
                    int c = Pen.argb(Pen.dim(this.m.c1(), 0.45f), k * 0.98f), h = Pen.argb(i % 7 < 2 ? this.m.c2() : this.m.c1(), k * (0.35f + 0.2f * Mth.sin(t * 0.2f + i + j * 2)));
                    double x00 = this.a.x + Math.cos(a0) * r0, z00 = this.a.z + Math.sin(a0) * r0, x01 = this.a.x + Math.cos(a1) * r0, z01 = this.a.z + Math.sin(a1) * r0, x10 = this.a.x + Math.cos(a0) * r1, z10 = this.a.z + Math.sin(a0) * r1, x11 = this.a.x + Math.cos(a1) * r1, z11 = this.a.z + Math.sin(a1) * r1;
                    float u0 = (float) (Math.cos(a0 + w0) * r0 * 0.09), v0 = (float) (Math.sin(a0 + w0) * r0 * 0.09), u1 = (float) (Math.cos(a1 + w0) * r0 * 0.09), v1 = (float) (Math.sin(a1 + w0) * r0 * 0.09);
                    float u2 = (float) (Math.cos(a1 + w1) * r1 * 0.09), v2 = (float) (Math.sin(a1 + w1) * r1 * 0.09), u3 = (float) (Math.cos(a0 + w1) * r1 * 0.09), v3 = (float) (Math.sin(a0 + w1) * r1 * 0.09);
                    g.quad(Pen.Tex.WATER, x00, y + sag0, z00, u0, v0, c, x01, y + sag0, z01, u1, v1, c, x11, y + sag1, z11, u2, v2, c, x10, y + sag1, z10, u3, v3, c);
                    g.quad(Pen.Tex.MIST_LIGHT, x00, y + sag0 + 0.05, z00, u0, v0, h, x01, y + sag0 + 0.05, z01, u1, v1, h, x11, y + sag1 + 0.05, z11, u2, v2, h, x10, y + sag1 + 0.05, z10, u3, v3, h);
                }
            }
            g.glow(this.a.x, y + s * 0.2, this.a.z, s * 1.5f, this.m.c1(), k * 0.45f);
            g.glow(this.a.x, this.a.y + s * 0.12, this.a.z, s * 1.2f, 0x5AFFC8, k * 0.35f);
        }
    }

    // --- her fingers ---------------------------------------------------------------------------------------------------------

    static final class Fingers extends Live {
        Fingers(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 hand(Entity e, float pt) {
            Vec3 s = Vec3.directionFromRotation(0, e.getViewYRot(pt) + 90);
            return e.getEyePosition(pt).add(e.getViewVector(pt).scale(0.9)).add(s.scale(0.4)).add(0, -0.25, 0);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null) {
                this.life = Math.min(this.life, this.age + 1);
                return;
            }
            Vec3 h = hand(e, 0), d = e.getViewVector(1);
            for (int i = -2; i <= 2; i++) {
                Vec3 p = h.add(turned(d, Math.toRadians(i * 8)).scale(this.r.nextDouble() * this.size));
                add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.PETAL : Bit.GLINT, p.x + gauss() * 0.3, p.y + gauss() * 0.3, p.z + gauss() * 0.3, 34, this.r.nextBoolean() ? this.m.c1() : 0xFFF0D8).go(gauss() * 0.02, 0.02, gauss() * 0.02));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null) {
                return;
            }
            float t = this.age + pt, a = smooth(t / 5) * smooth((this.life - t) / 8), o = ease(Math.min(1, t / 9));
            Vec3 h = hand(e, pt), d = e.getViewVector(pt);
            for (int i = -2; i <= 2; i++) {
                Vec3 f = turned(d, Math.toRadians(i * 8 * o));
                double l = this.size * o * (1 - Math.abs(i) * 0.05);
                net.minecraft.world.phys.BlockHitResult hit = this.level.clip(new net.minecraft.world.level.ClipContext(h, h.add(f.scale(l)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
                Vec3 q = hit.getLocation();
                float w = 0.85f + 0.15f * Mth.sin(t * 0.5f + i * 2);
                g.strip(Pen.Tex.BEAM, h.x, h.y, h.z, q.x, q.y, q.z, 0.35f, 2.0f * w, 0, 1, Pen.argb(this.m.c2(), a * 0.8f), Pen.argb(this.m.c2(), a * 0.35f));
                g.strip(Pen.Tex.BEAM, h.x, h.y, h.z, q.x, q.y, q.z, 0.18f, 0.9f * w, 0, 1, Pen.argb(this.m.c1(), a), Pen.argb(this.m.c1(), a * 0.7f));
                g.strip(Pen.Tex.BEAM, h.x, h.y, h.z, q.x, q.y, q.z, 0.07f, 0.25f * w, 0, 1, Pen.argb(0xFFFFFF, a), Pen.argb(0xFFF4E8, a * 0.8f));
                g.glow(q.x, q.y, q.z, 2.4f * w, this.m.c1(), a * 0.8f);
            }
            g.glow(h.x, h.y, h.z, 1.2f, 0xFFE8D8, a);
            g.shine(Pen.Tex.FLARE, h.x, h.y, h.z, 1.6f, t * 0.03f, Pen.argb(this.m.c1(), a * 0.8f));
        }
    }

    // --- the gates -----------------------------------------------------------------------------------------------------------

    static final class Gates extends Live {
        private final Vec3 f, s;

        Gates(FxMsg m, ClientLevel l) {
            super(m, l);
            this.f = this.b.multiply(1, 0, 1).normalize();
            this.s = new Vec3(this.f.z, 0, -this.f.x);
        }

        private float up(float t) {
            return ease(Math.min(1, t / 13)) * smooth((this.life - t) / 14);
        }

        private float open(float t) {
            return smooth((t - this.m.x() + 12) / 22) * smooth((this.life - 8 - t) / 16);
        }

        @Override
        void tick() {
            float o = open(this.age);
            if (o < 0.1f) {
                return;
            }
            for (int i = 0; i < 5; i++) {
                Vec3 p = this.a.add(this.s.scale(rnd(-0.38, 0.38) * this.size)).add(0, rnd(0.05, 0.8) * this.size, 0);
                double v = rnd(0.35, 0.9);
                Bit b = Bit.cell(i == 0 ? Bit.PETAL : Bit.GLINT, p.x, p.y, p.z, 46, i % 2 == 0 ? this.m.c1() : this.m.c2()).go(this.f.x * v + gauss() * 0.05, gauss() * 0.03, this.f.z * v + gauss() * 0.05).air(0, 0.985);
                b.size *= 1.4f;
                b.hits = false;
                add(b);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, u = up(t), s = this.size;
            if (u < 0.03f) {
                return;
            }
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            yaw(poses, this.f);
            poses.scale(s, s * u, s);
            Things.mesh("dawnframe", poses, to, LightTexture.pack(13, 15), 1, 1, 1, 1);
            float o = open(t) * 1.95f;
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                // hung on the pillars, and they open towards you
                poses.translate(-0.44 * i, 0.01, 0);
                poses.scale(i, 1, 1);
                poses.mulPose(Axis.YP.rotation(-o));
                Things.mesh("dawnleaf", poses, to, LightTexture.pack(13, 15), 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, o = open(t), s = this.size;
            if (o < 0.02f) {
                return;
            }
            double w = s * 0.43 * Math.min(1, o * 1.4), h = s * 0.88;
            Vec3 l = this.a.subtract(this.s.scale(w)), r = this.a.add(this.s.scale(w));
            // the morning itself, on the other side
            int lo = Pen.argb(this.m.c1(), o), hi = Pen.argb(this.m.c2(), o);
            g.quad(Pen.Tex.LIGHT, l.x, l.y, l.z, 0.5f, 0.5f, lo, r.x, r.y, r.z, 0.5f, 0.5f, lo, r.x, r.y + h, r.z, 0.5f, 0.5f, hi, l.x, l.y + h, l.z, 0.5f, 0.5f, hi);
            Vec3 c = this.a.add(0, s * 0.42, 0);
            g.glow(c.x, c.y, c.z, s * 1.1f, 0xFFF4E0, o * 0.9f);
            g.shine(Pen.Tex.RAYS, c.x, c.y, c.z, s * 1.8f, t * 0.004f, Pen.argb(this.m.c1(), o * 0.6f));
            // and what comes through
            double far = Math.min(46, Math.max(0, (t - this.m.x()) * 3 + 4));
            for (int i = 0; i < 11; i++) {
                double k = i / 5.0 - 1, sway = Math.sin(t * 0.05 + i * 1.9) * 0.02;
                Vec3 p = this.a.add(this.s.scale(k * w * 0.85)).add(0, s * (0.25 + 0.4 * ((i * 7) % 5) / 5.0), 0), d = turned(this.f, -(k * 0.42 + sway)).scale(far).add(0, -s * 0.22 + (i % 3 - 1) * 1.2, 0), q = p.add(d);
                float a = o * (0.30f + 0.14f * Mth.sin(t * 0.13f + i * 2.3f));
                g.strip(Pen.Tex.BEAM, p.x, p.y, p.z, q.x, q.y, q.z, s * 0.14f, s * 0.55f, 0, 1, Pen.argb(i % 2 == 0 ? this.m.c1() : this.m.c2(), a), Pen.argb(this.m.c1(), 0));
            }
            // on the ground
            double y = this.a.y + 0.12;
            for (int i = 0; i < 8; i++) {
                double n0 = i / 8.0 * far, n1 = (i + 1) / 8.0 * far, w0 = w + n0 * 0.42, w1 = w + n1 * 0.42;
                float a0 = o * 0.5f * (1 - i / 8f), a1 = o * 0.5f * (1 - (i + 1) / 8f);
                for (int j = 0; j < 4; j++) {
                    double e0 = j / 2.0 - 1, e1 = (j + 1) / 2.0 - 1;
                    float b0 = 1 - (float) (e0 * e0), b1 = 1 - (float) (e1 * e1);
                    Vec3 p0 = this.a.add(this.f.scale(n0)).add(this.s.scale(e0 * w0)), p1 = this.a.add(this.f.scale(n0)).add(this.s.scale(e1 * w0)), p2 = this.a.add(this.f.scale(n1)).add(this.s.scale(e1 * w1)), p3 = this.a.add(this.f.scale(n1)).add(this.s.scale(e0 * w1));
                    g.quad(Pen.Tex.LIGHT, p0.x, y, p0.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a0 * b0), p1.x, y, p1.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a0 * b1), p2.x, y, p2.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a1 * b1), p3.x, y, p3.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a1 * b0));
                }
            }
        }
    }

    // --- the first light -----------------------------------------------------------------------------------------------------

    static final class Dawn extends Live {
        private static final int N = 24;
        private final Vec3 f, s;
        private final double run;
        private final double[] h = new double[N + 1];
        private double y = Double.NaN, yo;

        Dawn(FxMsg m, ClientLevel l) {
            super(m, l);
            this.run = this.b.length();
            this.f = this.b.normalize();
            this.s = new Vec3(-this.f.z, 0, this.f.x);
            java.util.Arrays.fill(this.h, this.a.y);
        }

        private Vec3 spot(float t, double w) {
            return this.a.add(this.f.scale(this.run * t / this.life - w * w * 0.004)).add(this.s.scale(w));
        }

        private Vec3 team(float t) {
            return this.a.add(this.f.scale(this.run * t / this.life + 9));
        }

        @Override
        void tick() {
            for (int i = 0; i <= N; i++) {
                Vec3 p = spot(this.age, (i / (double) N * 2 - 1) * this.size);
                double y = top(p.x, this.h[i] + 1, p.z);
                if (!Double.isNaN(y)) {
                    this.h[i] += Mth.clamp((y - this.h[i]) * 0.4, -0.5, 1);
                }
            }
            Vec3 q = team(this.age + 1);
            double u = top(q.x, (Double.isNaN(this.y) ? this.a.y : this.y) + 2, q.z);
            this.yo = Double.isNaN(this.y) ? this.a.y : this.y;
            this.y = Double.isNaN(u) ? this.yo : this.yo + Mth.clamp(u + 1.6 - this.yo, -0.25, 0.5);
            for (int i = 0; i < 14; i++) {
                double w = rnd(-1, 1);
                Vec3 p = spot(this.age, w * this.size);
                int j = (int) ((w + 1) / 2 * N);
                Bit b = Bit.cell(i % 4 == 0 ? Bit.PETAL : Bit.GLINT, p.x, this.h[j] + this.r.nextDouble() * 9, p.z, 50, i % 2 == 0 ? this.m.c1() : this.m.c2()).go(this.f.x * 0.2, 0.05, this.f.z * 0.2);
                b.size *= 1.8f;
                add(b);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (Double.isNaN(this.y)) {
                return;
            }
            float t = this.age + pt, k = smooth(t / 14) * smooth((this.life - t) / 12);
            Vec3 p = team(t);
            double y = Mth.lerp(pt, this.yo, this.y);
            float cr = 1, cg = 0.86f, cb = 0.84f, gl = 0.34f;
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                Vec3 q = p.add(this.s.scale(i * 2.0));
                poses.translate(q.x - cam.x, y - cam.y, q.z - cam.z);
                yaw(poses, this.f);
                float z = 2.1f * k, ph = t * 0.52f + i;
                poses.scale(z, z, z);
                poses.translate(0, 0.12 + 0.14 * Mth.sin(ph + 0.6f), 0);
                poses.mulPose(Axis.XP.rotation(-0.10f * Mth.sin(ph)));
                part("horse", poses, to, cr, cg, cb, gl);
                for (int l = 0; l < 4; l++) {
                    boolean front = l < 2;
                    float w = ph + (front ? 0 : 2.5f) + (l % 2) * 0.55f, thigh = (front ? -0.35f : 0.15f) + 0.85f * Mth.sin(w), knee = (front ? 1 : 0.9f) * Math.max(0, Mth.cos(w)) * 1.25f + 0.1f;
                    poses.pushPose();
                    poses.translate(l % 2 == 0 ? 0.16 : -0.16, 1.08, front ? 0.46 : -0.58);
                    poses.mulPose(Axis.XP.rotation(thigh));
                    part("horseleg", poses, to, cr, cg, cb, gl);
                    poses.translate(0, -0.5, 0);
                    poses.mulPose(Axis.XP.rotation(front ? knee : knee * 0.9f));
                    part("horseshin", poses, to, cr, cg, cb, gl);
                    poses.popPose();
                }
                for (int w = -1; w <= 1; w += 2) {
                    poses.pushPose();
                    poses.translate(0.14 * w, 1.42, 0.22);
                    poses.scale(1.15f * w, 1.15f, 1.15f);
                    poses.mulPose(Axis.ZP.rotation(0.35f + 0.55f * Mth.sin(t * 0.42f + i)));
                    poses.mulPose(Axis.YP.rotation(0.55f));
                    part("greatwing", poses, to, 1, 0.76f, 0.78f, 0.26f);
                    poses.popPose();
                }
                poses.popPose();
            }
        }

        private static void part(String n, PoseStack poses, MultiBufferSource to, float r, float g, float b, float glow) {
            Things.mesh(n, poses, to, LightTexture.FULL_BRIGHT, r, g, b, 1);
            Things.burning(n, poses, to, r * glow, g * glow * 0.8f, b * glow * 0.8f);
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 14) * smooth((this.life - t) / 18), high = this.m.c2();
            for (int layer = 0; layer < 3; layer++) {
                double back = layer * 5.5;
                float tall = high * (0.42f + layer * 0.30f), al = a * (0.70f - layer * 0.17f);
                int low = layer == 0 ? 0xFFF4E4 : layer == 1 ? this.m.c1() : this.m.c2();
                for (int i = 0; i < N; i++) {
                    double w0 = i / (double) N * 2 - 1, w1 = (i + 1) / (double) N * 2 - 1;
                    float e0 = smooth((1 - (float) Math.abs(w0)) * 4), e1 = smooth((1 - (float) Math.abs(w1)) * 4);
                    Vec3 p = spot(t, w0 * this.size).subtract(this.f.scale(back)), q = spot(t, w1 * this.size).subtract(this.f.scale(back));
                    float s0 = 0.75f + 0.25f * Mth.sin((float) (w0 * 14 + t * 0.09 + layer * 2)), s1 = 0.75f + 0.25f * Mth.sin((float) (w1 * 14 + t * 0.09 + layer * 2));
                    int no = Pen.argb(this.m.c2(), 0);
                    // brightest where it touches the ground, and it has streaks in it like the sky has
                    g.quad(Pen.Tex.LIGHT, p.x, this.h[i] - 1, p.z, 0.5f, 0.5f, Pen.argb(low, al * e0 * s0), q.x, this.h[i + 1] - 1, q.z, 0.5f, 0.5f, Pen.argb(low, al * e1 * s1), q.x, this.h[i + 1] + tall * s1, q.z, 0.5f, 0.5f, no, p.x, this.h[i] + tall * s0, p.z, 0.5f, 0.5f, no);
                    float u = i * 0.2f + layer * 0.31f, v = t * 0.008f * (layer + 1);
                    g.quad(Pen.Tex.MIST_LIGHT, p.x, this.h[i], p.z, u, v, Pen.argb(this.m.c1(), al * e0 * 0.7f), q.x, this.h[i + 1], q.z, u + 0.2f, v, Pen.argb(this.m.c1(), al * e1 * 0.7f), q.x, this.h[i + 1] + tall, q.z, u + 0.2f, v + 0.6f, no, p.x, this.h[i] + tall, p.z, u, v + 0.6f, no);
                    if (layer == 0) {
                        // it lies along the ground behind
                        Vec3 pb = p.subtract(this.f.scale(24)), qb = q.subtract(this.f.scale(24));
                        g.quad(Pen.Tex.LIGHT, p.x, this.h[i] + 0.15, p.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a * e0 * 0.55f), q.x, this.h[i + 1] + 0.15, q.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a * e1 * 0.55f), qb.x, this.h[i + 1] + 0.15, qb.z, 0.5f, 0.5f, no, pb.x, this.h[i] + 0.15, pb.z, 0.5f, 0.5f, no);
                    }
                }
            }
            // the sun isn't up yet, but you can see where it's going to be
            Vec3 c = spot(t, 0).subtract(this.f.scale(10));
            g.glow(c.x, this.h[N / 2] + 3, c.z, high * 0.9f, 0xFFF0D8, a * 0.8f);
            g.shine(Pen.Tex.RAYS, c.x, this.h[N / 2] + 3, c.z, high * 1.9f, t * 0.003f, Pen.argb(this.m.c1(), a * 0.7f));
            if (!Double.isNaN(this.y)) {
                Vec3 p = team(t);
                double y = Mth.lerp(pt, this.yo, this.y) + 2.6;
                for (int i = -1; i <= 1; i += 2) {
                    // the reins go back into the light
                    Vec3 q = p.add(this.s.scale(i * 2.0));
                    g.strip(Pen.Tex.BEAM, q.x, y, q.z, c.x + this.s.x * i * 3, y + 1, c.z + this.s.z * i * 3, 0.5f, 1.6f, 0, 1, Pen.argb(0xFFF0E0, a * 0.8f), Pen.argb(this.m.c1(), a * 0.3f));
                    g.glow(q.x, y, q.z, 4, this.m.c1(), a * 0.45f);
                }
            }
        }
    }

    // --- dew -----------------------------------------------------------------------------------------------------------------

    static final class Dew extends Live {
        private final double[][] d;

        Dew(FxMsg m, ClientLevel l) {
            super(m, l);
            this.d = new double[Math.min(160, Math.max(1, m.x()))][];
            for (int i = 0; i < this.d.length; i++) {
                double an = this.r.nextDouble() * 6.28, far = Math.sqrt(this.r.nextDouble()) * this.size, x = this.a.x + Math.cos(an) * far, z = this.a.z + Math.sin(an) * far, y = top(x, this.a.y + 1, z);
                this.d[i] = new double[] { x, (Double.isNaN(y) ? this.a.y : y) + 0.25 + this.r.nextDouble() * 3.4, z, rnd(0.10, 0.24), this.r.nextDouble() * 6.28 };
            }
        }

        @Override
        void tick() {
            if (this.age == this.life - 2) {
                for (double[] q : this.d) {
                    if (this.r.nextInt(2) == 0) {
                        add(Bit.cell(Bit.SPARK, q[0], q[1], q[2], 22, this.m.c1()).go(gauss() * 0.12, 0.06 + this.r.nextDouble() * 0.1, gauss() * 0.12));
                    }
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth(t / 26), last = smooth((t - this.life + 9) / 7);
            Bit.Look l = Bit.Look.CELL;
            float u0 = (l.x + Bit.DROP % 8 * 64 + 0.5f) / 2048f, v0 = (l.y + Bit.DROP / 8 * 64 + 0.5f) / 3072f;
            for (double[] q : this.d) {
                double y = q[1] + Math.sin(t * 0.05 + q[4]) * 0.10;
                float s = (float) q[3] * a, k = 0.5f + 0.5f * Mth.sin((float) (t * 0.21 + q[4] * 3));
                g.sprite(Pen.Tex.SPRITES, q[0], y, q[2], s * 1.3f, 0, u0, v0, u0 + 63 / 2048f, v0 + 63 / 3072f, Pen.argb(0xF4FCFF, a * 0.95f));
                g.glow(q[0], y, q[2], s * (2.2f + last * 9), last > 0 ? 0xFFF0D8 : this.m.c1(), a * (0.25f + 0.35f * k * k + last * 0.7f));
                // each has a small sun in it
                g.glow(q[0] - s * 0.3, y + s * 0.4, q[2], s * 0.5f, 0xFFFFFF, a * (0.5f + 0.5f * k));
                if (last > 0.05f) {
                    g.shine(Pen.Tex.FLARE, q[0], y, q[2], s * 7 * last, (float) q[4], Pen.argb(this.m.c2(), last));
                }
            }
        }
    }

    // --- money ---------------------------------------------------------------------------------------------------------------

    static final class Coins extends Live {
        /** x y z, where they were, how fast, how they turn, how long they've lain there. */
        private final double[][] c;
        private final boolean rain;
        private float lit = 1;

        Coins(FxMsg m, ClientLevel l) {
            super(m, l);
            this.rain = m.c2() != 0;
            this.c = new double[Math.min(110, Math.max(1, m.x()))][];
            for (int i = 0; i < this.c.length; i++) {
                this.c[i] = fresh(i);
            }
        }

        private double[] fresh(int i) {
            double x, y, z, vx, vy, vz;
            if (this.rain) {
                double an = this.r.nextDouble() * 6.28, d = Math.sqrt(this.r.nextDouble()) * this.size;
                x = this.a.x + Math.cos(an) * d;
                z = this.a.z + Math.sin(an) * d;
                y = this.a.y + this.b.y + this.r.nextDouble() * 12;
                vx = gauss() * 0.03;
                vz = gauss() * 0.03;
                vy = -rnd(1.1, 1.6);
            } else {
                x = this.a.x;
                y = this.a.y;
                z = this.a.z;
                double k = rnd(0.7, 1.15);
                vx = this.b.x * k + gauss() * this.size * 0.6;
                vy = this.b.y * k + gauss() * this.size * 0.4;
                vz = this.b.z * k + gauss() * this.size * 0.6;
            }
            return new double[] { x, y, z, x, y, z, vx, vy, vz, this.r.nextDouble() * 6.28, rnd(0.3, 0.9), 0, this.r.nextDouble() * 6.28 };
        }

        @Override
        void tick() {
            if (this.age % 5 == 0) {
                this.lit = Math.max(0.45f, lit(this.a.x, this.a.y + 1, this.a.z));
            }
            for (int i = 0; i < this.c.length; i++) {
                double[] q = this.c[i];
                q[3] = q[0];
                q[4] = q[1];
                q[5] = q[2];
                if (q[11] > 0) {
                    if (++q[11] > 7 && this.rain && this.age < this.life - 26) {
                        this.c[i] = fresh(i);
                    }
                    continue;
                }
                if (!this.rain) {
                    q[7] -= 0.055;
                }
                net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.containing(q[0] + q[6], q[1] + q[7], q[2] + q[8]);
                if (!this.level.getBlockState(p).getCollisionShape(this.level, p).isEmpty()) {
                    if (q[7] < -0.2 && !this.rain || this.rain && q[10] > 0.6 && q[7] < -0.9) {
                        // it bounces, and it rings
                        q[7] = -q[7] * 0.32;
                        q[6] = q[6] * 0.5 + gauss() * 0.05;
                        q[8] = q[8] * 0.5 + gauss() * 0.05;
                        if (this.r.nextInt(3) == 0) {
                            add(Bit.cell(Bit.SPARK, q[0], q[1], q[2], 12, this.m.c1()).go(gauss() * 0.06, 0.1, gauss() * 0.06));
                        }
                    } else {
                        q[1] = p.getY() + 1.03;
                        q[11] = 1;
                        q[10] = 0;
                        continue;
                    }
                }
                q[0] += q[6];
                q[1] += q[7];
                q[2] += q[8];
                q[9] += q[10];
            }
            if (this.rain) {
                for (int i = 0; i < 9 && this.age < this.life - 20; i++) {
                    double an = this.r.nextDouble() * 6.28, d = Math.sqrt(this.r.nextDouble()) * this.size;
                    Bit b = Bit.cell(Bit.GLINT, this.a.x + Math.cos(an) * d, this.a.y + this.r.nextDouble() * this.b.y, this.a.z + Math.sin(an) * d, 16, i % 2 == 0 ? this.m.c1() : 0xFFF6D0).go(0, -1.1, 0);
                    b.stretch = i % 3 == 0;
                    b.size *= 1.7f;
                    add(b);
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float left = smooth((this.life - this.age - pt) / 10), big = this.rain ? 0.95f : 0.34f;
            int light = LightTexture.pack(10, (int) (this.lit * 15));
            for (double[] q : this.c) {
                poses.pushPose();
                poses.translate(Mth.lerp(pt, q[3], q[0]) - cam.x, Mth.lerp(pt, q[4], q[1]) - cam.y, Mth.lerp(pt, q[5], q[2]) - cam.z);
                if (q[11] > 0) {
                    poses.mulPose(Axis.YP.rotation((float) q[12]));
                    poses.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                } else {
                    float w = (float) (q[9] + q[10] * pt);
                    poses.mulPose(new Quaternionf().rotationYXZ((float) q[12] + w * 0.4f, w, w * 0.3f));
                }
                float s = big * left;
                poses.scale(s, s, s);
                Things.mesh("drachma", poses, to, light, 1, 1, 1, 1);
                Things.burning("drachma", poses, to, 0.16f, 0.12f, 0.04f);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            if (!this.rain) {
                return;
            }
            float t = this.age + pt, a = smooth(t / 14) * smooth((this.life - t) / 20);
            g.glow(this.a.x, this.a.y + this.b.y, this.a.z, this.size * 1.6f, this.m.c1(), a * 0.9f);
            g.shine(Pen.Tex.RAYS, this.a.x, this.a.y + this.b.y, this.a.z, this.size * 2.6f, t * 0.01f, Pen.argb(0xFFF0B0, a * 0.7f));
            for (int i = 0; i < 9; i++) {
                double an = i * 0.7, d = this.size * (0.3 + 0.6 * ((i * 5) % 9) / 9.0), x = this.a.x + Math.cos(an) * d, z = this.a.z + Math.sin(an) * d;
                float v = -(t * 0.05f + i * 0.3f) % 1;
                g.strip(Pen.Tex.BEAM, x, this.a.y + this.b.y, z, x, this.a.y, z, 0.9f, 1.4f, v, v + 1, Pen.argb(this.m.c1(), a * 0.40f), Pen.argb(this.m.c1(), a * 0.22f));
            }
        }
    }

    // --- engines -------------------------------------------------------------------------------------------------------------

    static final class Engine extends Live {
        private final int what, when;
        private final Vec3 f;
        private float lit = 1;

        Engine(FxMsg m, ClientLevel l) {
            super(m, l);
            this.what = m.x();
            this.when = Math.max(1, m.c2());
            this.f = this.b.multiply(1, 0, 1).normalize();
        }

        @Override
        void tick() {
            this.lit = lit(this.a.x, this.a.y + 2, this.a.z);
            if (this.age < 8 || this.what == 0 && this.age == this.when || this.what == 1 && this.age == this.when) {
                int c = dust(this.a.x, this.a.y, this.a.z);
                for (int i = 0; i < 7; i++) {
                    double an = this.r.nextDouble() * 6.28, d = this.size * (this.what == 2 ? 1 : 0.9);
                    Bit b = new Bit(Bit.Look.SMOKE, this.a.x + Math.cos(an) * d, this.a.y + 0.2, this.a.z + Math.sin(an) * d, 30).go(Math.cos(an) * 0.05, 0.05, Math.sin(an) * 0.05).big(0.6 * this.size, 0.05).paint(c, 0.5).turn(an, 0.03);
                    b.dim = Math.max(0.35f, this.lit);
                    add(b);
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = ease(Math.min(1, t / (this.what == 2 ? 26 : 6))), out = smooth((this.life - t) / (this.what == 2 ? 20 : 7)), s = this.size;
            if (k * out < 0.03f) {
                return;
            }
            int light = LightTexture.pack(5, Math.max(4, (int) (this.lit * 15)));
            poses.translate(this.a.x - cam.x, this.a.y - cam.y, this.a.z - cam.z);
            yaw(poses, this.f);
            if (this.what == 2) {
                // it's wheeled up out of the smoke
                poses.translate(0, -(1 - k * out) * s * 2.6, 0);
                poses.mulPose(Axis.ZP.rotation(0.014f * Mth.sin(t * 0.22f)));
                poses.scale(s * 1.6f, s * 1.6f, s * 1.6f);
                Things.mesh("siegetower", poses, to, light, 1, 1, 1, 1);
                return;
            }
            poses.scale(s * k * out, s * k * out, s * k * out);
            if (this.what == 0) {
                poses.translate(0, 0.62, 0.4);
                // back, and then forward with everything behind it, and then it swings until it's done
                float z = t < this.when - 3 ? -0.95f * smooth(t / (this.when - 3f)) : t < this.when ? Mth.lerp((t - this.when + 3) / 3, -0.95f, 1.15f) : 1.15f * (float) (Math.cos((t - this.when) * 0.42) * Math.exp(-(t - this.when) * 0.10));
                float kick = t > this.when ? (float) (0.05 * Math.sin((t - this.when) * 1.7) * Math.exp(-(t - this.when) * 0.25)) : 0;
                poses.mulPose(Axis.XP.rotation(-kick));
                Things.mesh("ramframe", poses, to, light, 1, 1, 1, 1);
                poses.translate(0, 0.02 + 0.16 * z * z, z);
                Things.mesh("ramlog", poses, to, light, 1, 1, 1, 1);
                return;
            }
            float kick = t > this.when ? (float) (0.09 * Math.sin((t - this.when) * 1.1) * Math.exp(-(t - this.when) * 0.22)) : 0;
            poses.mulPose(Axis.XP.rotation(kick));
            Things.mesh("catbase", poses, to, light, 1, 1, 1, 1);
            poses.translate(0, 0.42, 0.05);
            float a = t < this.when - 2 ? -1.35f * smooth(t / Math.max(1, this.when - 5f)) - 0.02f : t < this.when ? Mth.lerp((t - this.when + 2) / 2, -1.37f, 0.06f) : 0.06f + 0.16f * (float) (Math.sin((t - this.when) * 1.2) * Math.exp(-(t - this.when) * 0.3));
            poses.mulPose(Axis.XP.rotation(a));
            Things.mesh("catarm", poses, to, light, 1, 1, 1, 1);
            if (t < this.when) {
                poses.translate(0, 1.82, -0.02);
                float q = 0.24f;
                poses.scale(q, q, q);
                Things.mesh("boulder", poses, to, LightTexture.pack(14, 15), 1, 0.7f, 0.5f, 1);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt;
            if (this.what == 0 && t > this.when - 3 && t < this.when + 6) {
                Vec3 p = this.a.add(this.f.scale(this.size * 2.6)).add(0, this.size * 0.62, 0);
                float a = 1 - Math.abs(t - this.when) / 6;
                g.glow(p.x, p.y, p.z, this.size * 2.4f, this.m.c1(), a);
                g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, this.size * 2.2f, 0.3f, Pen.argb(0xFFF0D0, a));
            }
        }
    }

    // --- two hands -----------------------------------------------------------------------------------------------------------

    static final class Clap extends Live {
        private final Vec3 s;
        private final double wide;

        Clap(FxMsg m, ClientLevel l) {
            super(m, l);
            this.wide = this.b.length();
            this.s = this.b.normalize();
        }

        private double gap(float t) {
            double u = Mth.clamp((t - 8) / (this.m.x() - 8.0), 0, 1), back = Math.max(0, t - this.m.x() - 4) * 0.55;
            return Math.max(this.size * 0.16, this.wide * (1 - u * u)) + back;
        }

        @Override
        void tick() {
            double w = gap(this.age);
            for (int i = -1; i <= 1; i += 2) {
                Vec3 p = this.a.add(this.s.scale(i * w));
                for (int j = 0; j < 4; j++) {
                    Vec3 q = p.add(gauss() * this.size * 0.3, this.r.nextDouble() * this.size, gauss() * this.size * 0.3);
                    Bit b = Bit.cell(Bit.GLINT, q.x, q.y, q.z, 24, this.m.c1()).go(-this.s.x * i * 0.2, 0, -this.s.z * i * 0.2);
                    b.size *= 2;
                    add(b);
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            float t = this.age + pt, k = smooth(t / 9) * smooth((this.life - t) / 9);
            if (k < 0.03f) {
                return;
            }
            double w = gap(t);
            for (int i = -1; i <= 1; i += 2) {
                poses.pushPose();
                Vec3 p = this.a.add(this.s.scale(i * w));
                poses.translate(p.x - cam.x, p.y - cam.y - this.size * 0.35 * (1 - k) + this.size * 0.30, p.z - cam.z);
                // palm to palm, fingers up
                yaw(poses, this.s.scale(-i));
                poses.scale(this.size * i, this.size * 1.15f, this.size * 1.15f);
                boolean his = i > 0;
                Things.mesh("openhand", poses, to, LightTexture.FULL_BRIGHT, his ? 0.98f : 1, his ? 0.68f : 0.86f, his ? 0.50f : 0.86f, 0.98f * k);
                Things.burning("openhand", poses, to, 0.13f * k, (his ? 0.08f : 0.11f) * k, (his ? 0.04f : 0.11f) * k);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, k = smooth(t / 9) * smooth((this.life - t) / 9), hit = 1 - Math.abs(t - this.m.x() - 1) / 6;
            double w = gap(t);
            for (int i = -1; i <= 1; i += 2) {
                Vec3 p = this.a.add(this.s.scale(i * w)).add(0, this.size * 0.55, 0);
                g.glow(p.x, p.y, p.z, this.size * 1.0f, this.m.c1(), k * 0.35f);
            }
            if (hit > 0) {
                Vec3 p = this.a.add(0, this.size * 0.5, 0);
                g.glow(p.x, p.y, p.z, this.size * 2.4f * hit, 0xFFE8D0, hit);
                circle(g, p.x, p.y, p.z, this.size * (1 + Math.max(0, t - this.m.x()) * 0.45f), this.size * 0.16f, Pen.argb(this.m.c1(), hit));
                g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, this.size * 2.2f, 0.2f, Pen.argb(0xFFFFFF, hit));
            }
        }
    }

    // --- things that happened once -------------------------------------------------------------------------------------------

    static final class Mirrors extends Live {
        /** Every one of them was a different day. */
        private static final int[] DAYS = { 0xFFC890, 0x9AD0FF, 0xFFA8C8, 0xB0F0B8, 0xD0B8FF, 0xFFE89A, 0x9AF0E4 };

        Mirrors(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        private Vec3 mid(float pt) {
            Entity e = this.m.c2() > 0 ? this.level.getEntity(this.m.c2()) : null;
            return e == null ? this.a : e.getPosition(pt);
        }

        private boolean mine() {
            return this.m.c2() > 0 && own(this.level.getEntity(this.m.c2())) && this.size < 5;
        }

        private float scale() {
            return Math.min(2.4f, 0.55f + this.size * 0.22f);
        }

        @Override
        void tick() {
            Vec3 o = mid(0);
            double an = this.r.nextDouble() * 6.28;
            add(Bit.cell(Bit.GLINT, o.x + Math.cos(an) * this.size, o.y + 0.4 + this.r.nextDouble() * 1.8, o.z + Math.sin(an) * this.size, 26, this.m.c1()).go(0, 0.03, 0));
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            if (mine()) {
                return;
            }
            float t = this.age + pt, k = ease(Math.min(1, t / 10)) * smooth((this.life - t) / 9), s = scale() * k;
            if (k < 0.03f) {
                return;
            }
            Vec3 o = mid(pt);
            int n = Math.max(1, this.m.x());
            for (int i = 0; i < n; i++) {
                double an = i * Math.PI * 2 / n + t * 0.022, y = o.y + 1.15 * Math.max(1, scale()) + 0.12 * Math.sin(t * 0.07 + i * 2);
                poses.pushPose();
                poses.translate(o.x + Math.cos(an) * this.size - cam.x, y - cam.y, o.z + Math.sin(an) * this.size - cam.z);
                poses.mulPose(Axis.YP.rotation((float) (Math.PI / 2 - an)));
                poses.mulPose(Axis.XP.rotation(0.08f * Mth.sin(t * 0.05f + i)));
                poses.scale(s, s, s);
                Things.mesh("pane", poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            if (mine()) {
                return;
            }
            float t = this.age + pt, k = ease(Math.min(1, t / 10)) * smooth((this.life - t) / 9), s = scale() * k;
            Vec3 o = mid(pt);
            int n = Math.max(1, this.m.x());
            for (int i = 0; i < n; i++) {
                double an = i * Math.PI * 2 / n + t * 0.022, y = o.y + 1.15 * Math.max(1, scale()) + 0.12 * Math.sin(t * 0.07 + i * 2), x = o.x + Math.cos(an) * this.size, z = o.z + Math.sin(an) * this.size;
                int day = Pen.mix(this.m.c1(), DAYS[i % DAYS.length], 0.8f);
                Vec3 side = new Vec3(-Math.sin(an), 0, Math.cos(an)).scale(0.26 * s), out = new Vec3(Math.cos(an), 0, Math.sin(an)).scale(0.03 * s);
                double h = 0.45 * s;
                for (int j = -1; j <= 1; j += 2) {
                    double px = x + out.x * j, pz = z + out.z * j;
                    float u = i * 0.37f + t * 0.004f, v = i * 0.21f - t * 0.007f, f = 0.55f + 0.35f * Mth.sin(t * 0.11f + i * 1.7f);
                    int c = Pen.argb(day, k * f), d = Pen.argb(Pen.mix(day, 0xFFFFFF, 0.4f), k * f * 0.9f);
                    // lit from inside
                    g.quad(Pen.Tex.LIGHT, px - side.x, y - h, pz - side.z, 0.5f, 0.5f, Pen.argb(day, k * 0.15f), px + side.x, y - h, pz + side.z, 0.5f, 0.5f, Pen.argb(day, k * 0.15f), px + side.x, y + h, pz + side.z, 0.5f, 0.5f, Pen.argb(day, k * 0.5f), px - side.x, y + h, pz - side.z, 0.5f, 0.5f, Pen.argb(day, k * 0.5f));
                    g.quad(Pen.Tex.MIST_LIGHT, px - side.x, y - h, pz - side.z, u, v, c, px + side.x, y - h, pz + side.z, u + 0.3f, v, c, px + side.x, y + h, pz + side.z, u + 0.3f, v + 0.5f, d, px - side.x, y + h, pz - side.z, u, v + 0.5f, d);
                    // somebody in it, moving
                    double w = Math.sin(t * 0.09 + i * 2.6) * 0.45;
                    g.strip(Pen.Tex.BEAM, px + side.x * w, y - h * 0.75, pz + side.z * w, px + side.x * w * 0.8, y + h * 0.15, pz + side.z * w * 0.8, 0.10f * s, 0.12f * s, 0, 1, Pen.argb(0xFFFFFF, k * 0.7f), Pen.argb(0xFFFFFF, k * 0.8f));
                    g.glow(px + side.x * w * 0.8, y + h * 0.32, pz + side.z * w * 0.8, 0.11f * s, 0xFFFFFF, k * 0.9f);
                }
                g.glow(x, y, z, s * 0.9f, day, k * 0.30f);
            }
        }
    }

    // --- a cut ---------------------------------------------------------------------------------------------------------------

    static final class Cleft extends Live {
        private final int n;
        private final double[] h;

        Cleft(FxMsg m, ClientLevel l) {
            super(m, l);
            this.n = Mth.clamp((int) (this.a.distanceTo(this.b) / 2), 2, 60);
            this.h = new double[this.n + 1];
            Vec3 d = this.b.subtract(this.a), s = new Vec3(-d.z, 0, d.x).normalize().scale(this.size + 1.5);
            double y = this.a.y;
            for (int i = 0; i <= this.n; i++) {
                Vec3 p = this.a.add(d.scale((double) i / this.n)).add(s);
                double q = top(p.x, y + 2, p.z);
                y = Double.isNaN(q) ? y : q;
                this.h[i] = y;
            }
        }

        private float run(float t) {
            return Math.min(1, t / 9);
        }

        @Override
        void tick() {
            Vec3 d = this.b.subtract(this.a);
            for (int i = 0; i < 9; i++) {
                double k = this.r.nextDouble() * run(this.age);
                Vec3 p = this.a.add(d.scale(k)).add(gauss() * this.size * 0.4, 0, gauss() * this.size * 0.4);
                Bit b = Bit.cell(Bit.GLINT, p.x, this.h[(int) (k * this.n)] - 4 + this.r.nextDouble() * 5, p.z, 44, i % 2 == 0 ? this.m.c1() : this.m.c2()).go(0, 0.14, 0);
                b.size *= 1.7f;
                b.hits = false;
                add(b);
            }
        }

        @Override
        void draw(Pen g, float pt) {
            float t = this.age + pt, a = smooth((this.life - t) / 60), first = smooth(1 - t / 26);
            Vec3 d = this.b.subtract(this.a), s = new Vec3(-d.z, 0, d.x).normalize();
            double tall = 9 + 26 * first;
            for (int i = 0; i < this.n; i++) {
                double k0 = (double) i / this.n, k1 = (double) (i + 1) / this.n;
                if (k0 > run(t)) {
                    break;
                }
                Vec3 p = this.a.add(d.scale(k0)), q = this.a.add(d.scale(k1));
                float f0 = 0.7f + 0.3f * Mth.sin(t * 0.1f + i * 0.8f), f1 = 0.7f + 0.3f * Mth.sin(t * 0.1f + (i + 1) * 0.8f);
                int no = Pen.argb(this.m.c2(), 0);
                g.quad(Pen.Tex.LIGHT, p.x, this.h[i] - 10, p.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a * f0 * 0.9f), q.x, this.h[i + 1] - 10, q.z, 0.5f, 0.5f, Pen.argb(this.m.c1(), a * f1 * 0.9f), q.x, this.h[i + 1] + tall * f1, q.z, 0.5f, 0.5f, no, p.x, this.h[i] + tall * f0, p.z, 0.5f, 0.5f, no);
                g.quad(Pen.Tex.MIST_LIGHT, p.x, this.h[i] - 6, p.z, i * 0.1f, t * 0.01f, Pen.argb(this.m.c2(), a * 0.6f), q.x, this.h[i + 1] - 6, q.z, i * 0.1f + 0.1f, t * 0.01f, Pen.argb(this.m.c2(), a * 0.6f), q.x, this.h[i + 1] + tall * 0.8, q.z, i * 0.1f + 0.1f, t * 0.01f + 0.6f, no, p.x, this.h[i] + tall * 0.8, p.z, i * 0.1f, t * 0.01f + 0.6f, no);
                // both edges, as straight as they were drawn
                for (int j = -1; j <= 1; j += 2) {
                    double x = s.x * j * this.size * 0.55, z = s.z * j * this.size * 0.55;
                    g.strip(Pen.Tex.BEAM, p.x + x, this.h[i] + 0.1, p.z + z, q.x + x, this.h[i + 1] + 0.1, q.z + z, 0.35f, 0.35f, 0, 1, Pen.argb(this.m.c1(), a), Pen.argb(this.m.c1(), a));
                }
            }
        }
    }

    private Elders() {
    }
}
