package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.theomachy.Theomachy;
import com.theomachy.client.Shape;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Effects that are made of things: giant weapons, arrows that fall like rain, roots, chains, spikes, domes, and the shapes gods leave behind them. */
final class Things {
    static final ResourceLocation TEXTURE = new ResourceLocation(Theomachy.ID, "textures/entity/things.png"), BARK = new ResourceLocation(Theomachy.ID, "textures/entity/bark.png");
    // by number: see Moves
    private static final String[] NAMES = { "thunderbolt", "trident", "bident", "spear", "hammer", "sword", "arrow", "hand", "eye", "scythe", "shield", "boulder", "moon", "thyrsus", "feather", "gate", "hourglass", "reaper", "sunspear",
            "pomegranate", "apple", "heart", "trophy", "greatwheel", "icicle", "crescent", "coin", "die", "globe", "harpe", "foot", "fist", "torch", "club", "oar", "lantern", "staffgreat", "conch", "cane", "flask", "chest", "shard", "nail", "crag", "bobbin", "juror", "comedy", "tragedy", "theatre", "hive", "jester", "lips", "bier", "salpinx", "rumour", "carthouse", "ironball" };
    private static final int THUNDERBOLT = 0, EYE = 8, SHIELD = 10, BOULDER = 11, MOON = 12, FEATHER = 14, HAND = 7, GATE = 15, HOURGLASS = 16, APPLE = 20, HEART = 21, WHEEL = 23, CRESCENT = 25, COIN = 26, DIE = 27, GLOBE = 28, FOOT = 30, FIST = 31, CANE = 38, CHEST = 40, CRAG = 43, JUROR = 45, THEATRE = 48, HIVE = 49, MASK = 50, LIPS = 51, BIER = 52, RUMOUR = 54, IRONBALL = 56;

    private static Quaternionf turn(Vec3 up) {
        return new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) up.x, (float) up.y, (float) up.z));
    }

    static void mesh(String name, PoseStack poses, MultiBufferSource to, int light, float r, float g, float b, float a) {
        VertexConsumer vc = to.getBuffer(a < 0.99f ? RenderType.entityTranslucent(TEXTURE) : RenderType.entityCutoutNoCull(TEXTURE));
        for (Shape.Part p : Shape.get("things").group(name)) {
            p.draw(poses.last(), vc, light, OverlayTexture.NO_OVERLAY, r, g, b, a);
        }
    }

    /** The same thing again, laid over itself as light, so that it burns whichever way it's turned. */
    static void burning(String name, PoseStack poses, MultiBufferSource to, float r, float g, float b) {
        VertexConsumer vc = to.getBuffer(RenderType.eyes(TEXTURE));
        for (Shape.Part p : Shape.get("things").group(name)) {
            p.draw(poses.last(), vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, 1);
        }
    }

    /** One giant thing. */
    static final class Prop extends Live {
        private final int what, how, go;
        private final Vec3 way;
        private int lit;

        Prop(FxMsg m, ClientLevel l) {
            super(m, l);
            this.what = Mth.clamp(m.x() % 100, 0, NAMES.length - 1);
            this.how = m.x() / 100;
            this.go = Math.max(1, m.life());
            // what's left over is how long it stays once it's there
            this.life = this.how == 3 ? this.go + 5 : this.go + Math.max(0, m.c2());
            Vec3 d = this.b.subtract(this.a);
            this.way = this.how == 3 ? this.b.normalize() : this.how == 2 || this.how == 5 ? new Vec3(0, 1, 0) : d.lengthSqr() < 1.0E-6 ? new Vec3(0, -1, 0) : d.normalize();
        }

        /** Things with nothing magic about them but their size: they don't glow, and leave no light behind them. */
        private boolean plain() {
            return this.what == BOULDER || this.what == FOOT || this.what == FIST || this.what == WHEEL || this.what == DIE || this.what == GLOBE || this.what == CANE || this.what == CHEST || this.what == CRAG || this.what == JUROR || this.what == THEATRE || this.what == HIVE || this.what == BIER || this.what == RUMOUR || this.what == IRONBALL;
        }

        /** How far the middle of it is off the ground when it rolls. */
        private double half() {
            return this.size * (this.what == DIE ? 0.5 : this.what == WHEEL ? 0.98 : 1);
        }

        private double rolled = Double.NaN, was;

        private Vec3 rolling(float pt) {
            float t = Math.min(1, (this.age + pt) / this.go), k = this.what == DIE ? ease(t) : t;
            Vec3 p = this.a.lerp(this.b, k);
            double hop = this.what == DIE ? Math.abs(Math.sin(k * Math.PI * 5)) * (1 - k) * this.size * 1.2 : 0;
            return new Vec3(p.x, (Double.isNaN(this.rolled) ? this.a.y : Mth.lerp(pt, this.was, this.rolled)) + half() + hop, p.z);
        }

        private boolean tower() {
            return this.how == 3 && this.size > 12;
        }

        private float gone(float pt) {
            float left = this.life - this.age - pt;
            return Math.min(1, left / 8f);
        }

        private Vec3 pos(float pt) {
            float t = Math.min(1, (this.age + pt) / this.go);
            return switch (this.how) {
                case 1 -> {
                    // it falls faster and faster, but the moon comes down slowly
                    float f = this.what == MOON || this.what == GLOBE ? t * t * (3 - 2 * t) : t * t * t * 0.7f + t * 0.3f;
                    yield this.a.lerp(this.b, f);
                }
                case 2 -> this.a.add(this.b.scale(ease(Math.min(1, (this.age + pt) / 16f)) - 1));
                // one as big as a tower is swung by a hand as high as a roof
                case 3 -> tower() ? this.a.add(0, this.size * 0.48, 0) : this.a;
                case 5 -> {
                    Entity e = this.what == SHIELD ? near() : null;
                    // through its owner's own eyes it's held lower, so that they can see over it
                    Minecraft mc = Minecraft.getInstance();
                    boolean own = e != null && mc.player == e && mc.options.getCameraType().isFirstPerson();
                    Vec3 p = e != null ? e.getPosition(pt).add(0, e.getBbHeight() * (own ? 0.16 : 0.55), 0).add(Vec3.directionFromRotation(0, e.getViewYRot(pt)).scale(own ? 1.9 : 1.5)) : this.a;
                    yield p.add(0, this.what == EYE ? Math.sin((this.age + pt) * 0.08) * 0.35 : 0, 0);
                }
                case 6 -> rolling(pt);
                default -> this.what == BOULDER ? this.a.lerp(this.b, t).add(0, Math.sin(t * Math.PI) * this.a.distanceTo(this.b) * 0.16, 0) : this.a.lerp(this.b, t);
            };
        }

        /** Whoever it was made for: the nearest player to where it began. */
        private Entity near() {
            return this.level.getNearestPlayer(this.a.x, this.a.y, this.a.z, 40, false);
        }

        @Override
        void tick() {
            if (this.how == 6) {
                Vec3 q = this.a.lerp(this.b, this.what == DIE ? ease(Math.min(1, (this.age + 1f) / this.go)) : Math.min(1, (this.age + 1f) / this.go));
                double y = top(q.x, (Double.isNaN(this.rolled) ? this.a.y : this.rolled) + 2, q.z);
                this.was = Double.isNaN(this.rolled) ? this.a.y : this.rolled;
                this.rolled = Double.isNaN(y) ? this.was - 0.25 : this.was + Mth.clamp(y - this.was, -0.5, 0.7);
                if (this.age < this.go) {
                    int c = dust(q.x, this.rolled, q.z);
                    for (int i = 0; i < 4 + this.size; i++) {
                        Vec3 d = dir().scale(this.size * 0.5);
                        Bit b = new Bit(Bit.Look.SMOKE, q.x + d.x, this.rolled + 0.3, q.z + d.z, 30).go(d.x * 0.04, 0.06, d.z * 0.04).big(0.5 + this.size * 0.2, 0.05).paint(c, 0.5).turn(this.r.nextDouble() * 6, 0.03);
                        b.dim = lit(q.x, this.rolled + 1, q.z);
                        add(b);
                        add(Bit.cell(Bit.CRUMB, q.x + d.x, this.rolled + 0.3, q.z + d.z, 26, c).go(d.x * 0.1, 0.2 + this.r.nextDouble() * 0.2, d.z * 0.1));
                    }
                }
            }
            Vec3 p = pos(0);
            this.lit = LevelRenderer.getLightColor(this.level, BlockPos.containing(p.x, p.y + 0.5, p.z));
            boolean moving = this.age < this.go && (this.how == 0 || this.how == 1 || this.how == 4);
            if (moving && this.what != MOON) {
                boolean rock = plain();
                int n = (int) Math.min(9, 2 + this.size);
                for (int i = 0; i < n; i++) {
                    Vec3 q = p.add(dir().scale(this.size * 0.35)), v = this.way.scale(-0.12);
                    if (rock && this.m.c1() == 0xFF8A2A) {
                        add(new Bit(i % 2 == 0 ? Bit.Look.FIRE : Bit.Look.FLAME, q.x, q.y, q.z, 20).go(v.x, v.y + 0.04, v.z).big(this.size * 0.42, 0.02).turn(this.r.nextDouble() * 6, 0.04));
                    } else if (rock) {
                        Bit b = new Bit(Bit.Look.SMOKE, q.x, q.y, q.z, 22).go(v.x, v.y, v.z).big(this.size * 0.3, 0.02).paint(0xA89C88, 0.4);
                        b.dim = lit(q.x, q.y, q.z);
                        add(b);
                    } else {
                        add(Bit.cell(i % 3 == 0 ? Bit.GLINT : Bit.SPARK, q.x, q.y, q.z, 16, this.m.c1()).go(v.x + gauss() * 0.03, v.y + gauss() * 0.03, v.z + gauss() * 0.03).big(0.07 + this.size * 0.025, 0));
                    }
                }
            } else if (this.what == MOON && this.age % 2 == 0) {
                Vec3 q = p.add(dir().scale(this.size * 1.05));
                add(Bit.cell(Bit.GLINT, q.x, q.y, q.z, 40, this.m.c1()).go(0, -0.05, 0).big(0.4, 0));
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Vec3 p = pos(pt);
            boolean link = this.what == CRESCENT && this.how == 4;
            // one throw of many, so it doesn't grow or fade
            float t = this.age + pt, a = link ? 1 : gone(pt), s = this.size * (link ? 1 : Math.min(1, 0.3f + t * 0.25f));
            poses.pushPose();
            poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
            // most of it glows a little of itself, so it can be seen at night
            int light = plain() || this.what == HAND || this.what == GATE ? Math.max(this.lit, LightTexture.pack(6, 0)) : LightTexture.FULL_BRIGHT;
            float r = 1, g = 1, b = 1;
            switch (this.how) {
                case 0 -> {
                    if (this.what == LIPS) {
                        // they go where they're going, but it's you they talk to
                        poses.mulPose(Axis.YP.rotation((float) Math.atan2(cam.x - p.x, cam.z - p.z)));
                    } else {
                        poses.mulPose(turn(this.way));
                    }
                }
                case 1 -> {
                    if (this.what == APPLE || this.what == HEART || this.what == GLOBE) {
                        poses.mulPose(Axis.YP.rotation(t * 0.02f + this.m.seed() % 7));
                    } else if (this.what == MASK) {
                        // the right way up, and looking at whoever looks
                        poses.mulPose(Axis.YP.rotation((float) Math.atan2(cam.x - p.x, cam.z - p.z)));
                        poses.mulPose(Axis.XP.rotation(this.age < this.go ? 0.35f : -0.12f));
                    } else if (this.what != MOON) {
                        poses.mulPose(turn(this.way));
                    } else {
                        poses.mulPose(Axis.YP.rotation(t * 0.01f));
                    }
                }
                case 3 -> {
                    // a swing: from one side to the other, or from over the head to the ground
                    double tilt = Math.toRadians(this.m.c2());
                    Vec3 side = new Vec3(-this.way.z, 0, this.way.x).normalize(), up = side.cross(this.way), s2 = side.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
                    float q = Mth.clamp(t / (this.go * 0.66f), 0, 1);
                    q = q * q * (3 - 2 * q);
                    boolean chop = Math.abs(this.m.c2()) > 60;
                    double an = Math.toRadians(chop ? Mth.lerp(q, tower() ? 128 : 150, tower() ? -19 : -4) : Mth.lerp(q, -115, 115));
                    Vec3 d = this.way.scale(Math.cos(an)).add(s2.scale(Math.sin(an)));
                    // the flat of the blade lies in the plane it moves in
                    Vec3 n = this.way.cross(s2).normalize(), e = d.cross(n);
                    poses.last().pose().mul(new Matrix4f((float) e.x, (float) e.y, (float) e.z, 0, (float) d.x, (float) d.y, (float) d.z, 0, (float) n.x, (float) n.y, (float) n.z, 0, 0, 0, 0, 1));
                    poses.last().normal().mul(new org.joml.Matrix3f((float) e.x, (float) e.y, (float) e.z, (float) d.x, (float) d.y, (float) d.z, (float) n.x, (float) n.y, (float) n.z));
                }
                case 4 -> {
                    if (this.what == CRESCENT) {
                        // flat, like a thing skimmed over water: many short throws make one curve, so it turns by the clock on the wall
                        poses.mulPose(Axis.YP.rotation((float) ((this.level.getGameTime() % 1000 + pt) * 0.9)));
                        poses.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                    } else if (this.what == BOULDER) {
                        poses.mulPose(Axis.XP.rotation(t * 0.22f));
                        poses.mulPose(Axis.YP.rotation(t * 0.17f));
                    } else {
                        // end over end, along the way it's going
                        Vec3 side = new Vec3(-this.way.z, 0, this.way.x);
                        poses.mulPose(new Quaternionf().rotationAxis(-t * 0.85f, new Vector3f((float) side.x, 0.0001f, (float) side.z).normalize()));
                    }
                }
                case 5 -> {
                    Entity e = this.what == SHIELD ? near() : null;
                    if (e != null) {
                        poses.mulPose(Axis.YP.rotationDegrees(-e.getViewYRot(pt)));
                    } else {
                        // it looks at whoever is looking
                        poses.mulPose(Axis.YP.rotation((float) Math.atan2(cam.x - p.x, cam.z - p.z)));
                    }
                }
                case 6 -> {
                    double far = this.a.multiply(1, 0, 1).distanceTo(this.b.multiply(1, 0, 1)), k = Math.min(1, t / this.go), left = far * (1 - (this.what == DIE ? ease((float) k) : k));
                    poses.mulPose(Axis.YP.rotation((float) Math.atan2(this.b.x - this.a.x, this.b.z - this.a.z)));
                    poses.mulPose(Axis.XP.rotation((float) (-left / half())));
                    if (this.what == DIE) {
                        // whichever side was asked for ends on top
                        switch (this.m.c1()) {
                            case 1 -> poses.mulPose(Axis.XP.rotation(0));
                            case 2 -> poses.mulPose(Axis.XP.rotation(-Mth.HALF_PI));
                            case 3 -> poses.mulPose(Axis.ZP.rotation(Mth.HALF_PI));
                            case 4 -> poses.mulPose(Axis.ZP.rotation(-Mth.HALF_PI));
                            case 5 -> poses.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                            default -> poses.mulPose(Axis.XP.rotation(Mth.PI));
                        }
                    }
                }
                default -> {
                    // these look where they're told to
                    poses.mulPose(Axis.YP.rotation(this.what == CRAG || this.what == JUROR || this.what == THEATRE || this.what == BIER || this.what == RUMOUR ? this.m.c1() * Mth.DEG_TO_RAD : this.m.seed() % 7));
                    if (this.what == HOURGLASS) {
                        // it's turned over, and the sand runs the other way
                        poses.mulPose(Axis.ZP.rotation(Mth.PI * ease(Mth.clamp((t - 12) / 26, 0, 1))));
                    }
                }
            }
            if (this.what == HEART && this.how == 5) {
                // it beats
                float q = (t % 30) / 30;
                s *= 1 + 0.16f * (float) (Math.exp(-q * 14) + 0.6 * Math.exp(-Math.abs(q - 0.22f) * 20));
            }
            if (this.what == LIPS) {
                // never still
                poses.scale(1 - 0.06f * Mth.sin(t * 1.3f), 1 + 0.20f * Mth.sin(t * 1.3f) + 0.10f * Mth.sin(t * 2.9f), 1);
            }
            if (this.what == MASK && this.how == 5 && this.size > 3) {
                // the whole of it shakes
                poses.translate(0, 0.07 * s * Math.abs(Math.sin(t * 0.63)), 0);
                poses.mulPose(Axis.ZP.rotation(0.07f * Mth.sin(t * 0.47f)));
                poses.mulPose(Axis.XP.rotation(-0.10f + 0.10f * Mth.sin(t * 0.63f)));
            }
            poses.scale(s, s, s);
            if (this.what == FEATHER) {
                poses.popPose();
                return;
            }
            if (this.what == HEART || this.what == APPLE || this.what == COIN) {
                // it shines with a light of its own
                burning(NAMES[this.what], poses, to, 0.34f * a, 0.30f * a, 0.28f * a);
            }
            mesh(NAMES[this.what], poses, to, light, r, g, b, this.how == 3 ? Mth.clamp((this.life - t) / 5f, 0, 1) : a);
            poses.popPose();
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = pos(pt);
            float t = this.age + pt, a = gone(pt), s = this.size;
            int c = this.m.c1();
            if (this.what == FEATHER) {
                Bit.Look l = Bit.Look.CELL;
                int cell = c == 0xD8D0C0 ? Bit.DOVE : Bit.PEACOCK;
                float u0 = (l.x + cell % 8 * 64 + 0.5f) / 2048f, v0 = (l.y + cell / 8 * 64 + 0.5f) / 3072f;
                Vec3 q = p.subtract(this.way.scale(s * 0.9));
                g.strip(Pen.Tex.SPRITES, p.x, p.y, p.z, q.x, q.y, q.z, s * 0.45f, s * 0.45f, 0, 1, 0, 0);
                double sx = this.way.z * s * 0.4, sz = -this.way.x * s * 0.4;
                int k = Pen.argb(0xFFFFFF, a);
                g.quad(Pen.Tex.SPRITES, p.x + sx, p.y, p.z + sz, u0, v0, k, q.x + sx, q.y, q.z + sz, u0, v0 + 63 / 3072f, k, q.x - sx, q.y, q.z - sz, u0 + 63 / 2048f, v0 + 63 / 3072f, k, p.x - sx, p.y, p.z - sz, u0 + 63 / 2048f, v0, k);
                g.glow(p.x, p.y, p.z, s * 0.8f, c, a * 0.7f);
                return;
            }
            if (plain()) {
                if (this.what == GLOBE) {
                    g.glow(p.x, p.y, p.z, s * 1.8f, c, a * 0.3f);
                }
                if (c == 0xFF8A2A) {
                    g.glow(p.x, p.y, p.z, s * 2.6f, 0xFF7A2A, a * 0.8f);
                }
                return;
            }
            if (this.what == MOON) {
                g.glow(p.x, p.y, p.z, s * 2.6f, c, a * 0.55f);
                g.glow(p.x, p.y, p.z, s * 6, 0x6A8AC8, a * 0.4f);
                g.shine(Pen.Tex.RAYS, p.x, p.y, p.z, s * 4, t * 0.004f, Pen.argb(c, a * 0.22f));
                return;
            }
            float all = this.how == 3 ? a * 0.5f : this.what == APPLE || this.what == HEART || this.what == COIN ? a * 0.6f : a;
            if (this.how == 0 || this.how == 1) {
                boolean fly = this.age < this.go;
                Vec3 tail = p.subtract(this.way.scale(s * (fly ? 7 : 2.4) * Math.min(1, t / 4)));
                Vec3 tip = p.add(this.way.scale(s * 1.3));
                if (fly) {
                    g.strip(Pen.Tex.BEAM, tail.x, tail.y, tail.z, tip.x, tip.y, tip.z, 0, s * 0.4f, -t * 0.2f, 1 - t * 0.2f, Pen.argb(c, 0), Pen.argb(c, 0.8f));
                }
                g.glow(tip.x, tip.y, tip.z, s * 1.2f, c, all * 0.8f);
            }
            g.glow(p.x, p.y + (this.how == 2 ? s : 0), p.z, s * (this.what == EYE ? 1.6f : 2.2f), c, all * 0.4f);
            if (this.what == EYE) {
                g.shine(Pen.Tex.RAYS, p.x, p.y, p.z, s * 2.6f, t * 0.01f, Pen.argb(c, a * 0.4f));
            }
            if (this.what == THUNDERBOLT && this.r.nextInt(2) == 0) {
                g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, s * 2.2f, this.r.nextFloat() * 3, Pen.argb(c, a));
            }
        }
    }

    /** Many small things flung out together. */
    static final class Spray extends Live {
        Spray(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            int n = Math.min(120, this.m.c2()), cell = Mth.clamp(this.m.x(), 0, 23);
            float lit = lit(this.a.x, this.a.y + 0.3, this.a.z);
            for (int i = 0; i < n; i++) {
                Vec3 d = dir().scale(this.size * rnd(0.2, 1));
                Bit b = Bit.cell(cell, this.a.x + d.x, this.a.y + d.y, this.a.z + d.z, (int) (this.life * rnd(0.6, 1.2)), this.m.c1());
                b.go(this.b.x * rnd(0.4, 1.1) + d.x * 0.8, this.b.y * rnd(0.4, 1.1) + d.y * 0.8, this.b.z * rnd(0.4, 1.1) + d.z * 0.8).turn(this.r.nextDouble() * 6.28, gauss() * 0.12);
                b.size *= (float) rnd(0.7, 1.35);
                if (b.glow == 0) {
                    b.dim = Math.max(0.3f, lit);
                }
                add(b);
            }
            this.life = 1;
        }
    }

    /** Light about someone. */
    static final class Aura extends Live {
        Aura(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void tick() {
            Entity e = who();
            if (e == null || !e.isAlive()) {
                this.age = this.life;
                return;
            }
            boolean own = e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            if (own && this.age % 4 != 0) {
                return;
            }
            double an = this.r.nextDouble() * 6.28, d = e.getBbWidth() * rnd(0.6, 1.1);
            boolean rose = this.m.c1() == 0xFF9CC0 || this.m.c1() == 0xFF6A9C, fire = this.m.c1() == 0xFF8A2A || this.m.c1() == 0xFF6A2A || this.m.c1() == 0xFFC87A;
            Bit b = rose && this.r.nextInt(2) == 0 ? Bit.cell(Bit.PETAL, 0, 0, 0, 30, 0xFFFFFF) : Bit.cell(fire ? Bit.EMBER : Bit.GLINT, 0, 0, 0, 24, fire ? 0xFFFFFF : this.m.c1());
            b.x = b.ox = e.getX() + Math.cos(an) * d;
            b.y = b.oy = e.getY() + this.r.nextDouble() * e.getBbHeight() * 0.8;
            b.z = b.oz = e.getZ() + Math.sin(an) * d;
            b.hits = false;
            b.size *= 0.6f + this.size * 0.3f;
            add(b.go(0, 0.03 + this.r.nextDouble() * 0.05, 0).air(-0.002, 0.96));
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null || e == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                return;
            }
            float t = this.age + pt, a = Math.min(1, t / 8) * Math.min(1, (this.life - t) / 12) * (0.85f + 0.15f * Mth.sin(t * 0.3f)) * 0.42f;
            Vec3 p = e.getPosition(pt);
            float h = e.getBbHeight();
            g.glow(p.x, p.y + h * 0.55, p.z, h * 0.85f * this.size, this.m.c1(), a);
            Forces.flat(g, Pen.Tex.GLOW, p.x, p.y + 0.06, p.z, e.getBbWidth() * 1.8f * this.size, 0, Pen.argb(this.m.c2(), a));
        }
    }

    /** Roots or vines coming up out of the ground. */
    static final class Roots extends Live {
        private static final int SIDES = 6;

        private final class One {
            Vec3[] p;
            float w;
            int from;
        }

        private final List<One> all = new ArrayList<>();
        private int light;

        Roots(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            this.light = LevelRenderer.getLightColor(this.level, BlockPos.containing(this.a.x, this.a.y + 1, this.a.z));
            boolean line = this.b.lengthSqr() > 0.1;
            for (int i = 0; i < this.m.x(); i++) {
                One o = new One();
                double x, z;
                Vec3 lean;
                if (line) {
                    double t = i / (double) this.m.x();
                    Vec3 q = this.a.add(this.b.scale(t));
                    x = q.x + gauss() * this.size * 0.4;
                    z = q.z + gauss() * this.size * 0.4;
                    lean = this.b.normalize().scale(0.6).add(dir().multiply(1, 0, 1).scale(0.7));
                    o.from = (int) (t * this.m.life() * 0.45);
                } else {
                    double an = this.r.nextDouble() * 6.283, d = Math.sqrt(this.r.nextDouble()) * this.size;
                    x = this.a.x + Math.cos(an) * d;
                    z = this.a.z + Math.sin(an) * d;
                    lean = new Vec3(-Math.cos(an), 0, -Math.sin(an)).scale(rnd(0, 1.1)).add(dir().multiply(1, 0, 1).scale(0.5));
                    o.from = (int) (d / this.size * 14);
                }
                double y = top(x, this.a.y, z);
                if (Double.isNaN(y)) {
                    y = this.a.y;
                }
                double len = (1.6 + this.size * 0.16) * rnd(0.6, 1.5);
                int n = 11;
                o.p = new Vec3[n];
                o.w = (float) (0.10 + len * 0.045);
                Vec3 q = new Vec3(x, y - 0.4, z), v = new Vec3(0, 1, 0);
                for (int k = 0; k < n; k++) {
                    o.p[k] = q;
                    float f = k / (float) n;
                    // up, and then over, and curling at the end
                    v = v.add(lean.scale(0.16 + f * 0.25)).add(dir().scale(0.13)).add(0, -f * 0.30, 0).normalize();
                    q = q.add(v.scale(len / n * 1.5));
                }
                this.all.add(o);
            }
        }

        private float grown(One o, float pt) {
            float t = this.age + pt - o.from;
            return ease(Mth.clamp(t / 13f, 0, 1)) * Mth.clamp((this.life - this.age - pt) / 16f, 0, 1);
        }

        @Override
        void tick() {
            for (One o : this.all) {
                if (this.age == o.from + 1) {
                    int c = dust(o.p[0].x, this.a.y, o.p[0].z);
                    for (int i = 0; i < 5; i++) {
                        Vec3 d = dir();
                        add(Bit.cell(Bit.CRUMB, o.p[1].x, o.p[1].y + 0.3, o.p[1].z, 26, c).go(d.x * 0.14, 0.2 + Math.abs(d.y) * 0.16, d.z * 0.14));
                    }
                }
                if (this.r.nextInt(50) == 0 && grown(o, 0) > 0.9f) {
                    Vec3 e = o.p[4 + this.r.nextInt(6)];
                    add(Bit.cell(this.r.nextInt(3) == 0 ? Bit.VINE : Bit.LEAF, e.x, e.y, e.z, 60, 0xFFFFFF).turn(this.r.nextDouble() * 6, gauss() * 0.1));
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(BARK));
            Matrix4f m = poses.last().pose();
            for (One o : this.all) {
                float k = grown(o, pt);
                if (k <= 0.02f) {
                    continue;
                }
                float end = k * (o.p.length - 1);
                float[][] ring = null;
                for (int i = 0; i < o.p.length; i++) {
                    float at = Math.min(i, end);
                    int j = Math.min(o.p.length - 2, (int) at);
                    Vec3 c = o.p[j].lerp(o.p[j + 1], at - j), d = o.p[j + 1].subtract(o.p[j]).normalize();
                    float w = o.w * (1 - at / (o.p.length - 0.6f)) * Math.min(1, (end - at) * 0.7f + 0.12f) * (0.5f + 0.5f * k);
                    Vec3 s = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : d.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(d);
                    float[][] now = new float[SIDES][];
                    for (int q = 0; q < SIDES; q++) {
                        double an = q * Math.PI * 2 / SIDES;
                        float nx = (float) (s.x * Math.cos(an) + u.x * Math.sin(an)), ny = (float) (s.y * Math.cos(an) + u.y * Math.sin(an)), nz = (float) (s.z * Math.cos(an) + u.z * Math.sin(an));
                        now[q] = new float[] { (float) (c.x - cam.x) + nx * w, (float) (c.y - cam.y) + ny * w, (float) (c.z - cam.z) + nz * w, nx, ny, nz };
                    }
                    if (ring != null) {
                        float g0 = (i - 1f) / o.p.length, g1 = i / (float) o.p.length;
                        int c0 = Pen.mix(Pen.mix(this.m.c2(), 0xFFFFFF, 0.45f), Pen.mix(this.m.c1(), 0xFFFFFF, 0.25f), g0), c1 = Pen.mix(Pen.mix(this.m.c2(), 0xFFFFFF, 0.45f), Pen.mix(this.m.c1(), 0xFFFFFF, 0.25f), g1);
                        for (int q = 0; q < SIDES; q++) {
                            int p = (q + 1) % SIDES;
                            float u0 = q / (float) SIDES, u1 = (q + 1) / (float) SIDES;
                            v(vc, m, ring[q], u0, g0 * 3, c0);
                            v(vc, m, ring[p], u1, g0 * 3, c0);
                            v(vc, m, now[p], u1, g1 * 3, c1);
                            v(vc, m, now[q], u0, g1 * 3, c1);
                        }
                    }
                    ring = now;
                    if (at >= end) {
                        break;
                    }
                }
            }
        }

        private void v(VertexConsumer vc, Matrix4f m, float[] p, float u, float v, int c) {
            vc.vertex(m, p[0], p[1], p[2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(this.light).normal(p[3], p[4], p[5]).endVertex();
        }
    }

    /** Chains from the ground to someone. */
    static final class Chains extends Live {
        private final Vec3[] from = new Vec3[5];

        Chains(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            for (int i = 0; i < this.from.length; i++) {
                double an = i * Math.PI * 2 / this.from.length + rnd(-0.4, 0.4), d = rnd(2, 4);
                Entity e = who();
                Vec3 c = e == null ? this.a : e.position();
                double x = c.x + Math.cos(an) * d, z = c.z + Math.sin(an) * d, y = top(x, c.y, z);
                this.from[i] = new Vec3(x, (Double.isNaN(y) ? c.y : y) - 0.2, z);
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (e == null) {
                return;
            }
            float t = this.age + pt, k = ease(Math.min(1, t / 7)) * Math.min(1, (this.life - t) / 8);
            Vec3 c = e.getPosition(pt).add(0, e.getBbHeight() * 0.55, 0);
            float s = 0.28f + e.getBbWidth() * 0.12f;
            for (int i = 0; i < this.from.length; i++) {
                Vec3 f = this.from[i], d = c.subtract(f);
                double len = d.length() * k;
                int n = (int) (len / (s * 0.78));
                Vec3 u = d.normalize();
                for (int j = 0; j < Math.min(40, n); j++) {
                    double at = j * s * 0.78;
                    // they hang a little, and shake
                    double sag = Math.sin(at / Math.max(0.1, d.length()) * Math.PI) * (-0.25 + 0.06 * Math.sin(t * 1.3 + i * 2 + j));
                    Vec3 p = f.add(u.scale(at)).add(0, sag, 0);
                    poses.pushPose();
                    poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                    poses.mulPose(turn(u));
                    poses.mulPose(Axis.YP.rotationDegrees(j % 2 * 90 + i * 20));
                    poses.scale(s, s, s);
                    mesh("link", poses, to, LightTexture.pack(12, 8), 1, 1, 1, 1);
                    poses.popPose();
                }
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            if (e == null) {
                return;
            }
            float a = Math.min(1, (this.life - this.age - pt) / 8) * 0.35f;
            Vec3 c = e.getPosition(pt).add(0, e.getBbHeight() * 0.55, 0);
            for (Vec3 f : this.from) {
                g.strip(Pen.Tex.BEAM, f.x, f.y, f.z, c.x, c.y, c.z, 0.5f, 0.5f, -this.age * 0.1f, 1 - this.age * 0.1f, Pen.argb(this.m.c1(), a), Pen.argb(this.m.c1(), a));
                Forces.flat(g, Pen.Tex.GLOW, f.x, f.y + 0.26, f.z, 1.1f, 0, Pen.argb(this.m.c1(), a * 1.6f));
            }
        }
    }

    /** Spikes: of ice, of rock, of thorn. */
    static final class Spikes extends Live {
        private static final class One {
            double x, y, z;
            float h, w, turn;
            Vec3 up;
            int from, sides, light;
        }

        private final List<One> all = new ArrayList<>();

        Spikes(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        @Override
        void start() {
            boolean line = this.b.lengthSqr() > 0.1;
            int n = (int) Math.min(150, line ? this.b.length() * 3 : this.size * this.size * 0.42 + 10);
            for (int i = 0; i < n; i++) {
                One o = new One();
                double d;
                if (line) {
                    double t = i / (double) n;
                    Vec3 q = this.a.add(this.b.scale(t));
                    o.x = q.x + gauss() * this.size * 0.5;
                    o.z = q.z + gauss() * this.size * 0.5;
                    d = t * this.b.length();
                    o.from = (int) (d / 1.4);
                    o.h = (float) (this.size * rnd(0.6, 1.7));
                } else {
                    double an = this.r.nextDouble() * 6.283;
                    d = Math.sqrt(this.r.nextDouble()) * this.size;
                    o.x = this.a.x + Math.cos(an) * d;
                    o.z = this.a.z + Math.sin(an) * d;
                    o.from = (int) (d * 0.8);
                    o.h = (float) ((1 + this.size * 0.14) * rnd(0.4, 1.5) * (1.15 - d / this.size * 0.6));
                }
                o.y = top(o.x, this.a.y, o.z);
                if (Double.isNaN(o.y)) {
                    continue;
                }
                o.w = o.h * (float) rnd(0.13, 0.24);
                o.turn = this.r.nextFloat() * 6;
                Vec3 out = new Vec3(o.x - this.a.x, 0, o.z - this.a.z).normalize().scale(rnd(0, 0.5));
                o.up = new Vec3(out.x + gauss() * 0.12, 1, out.z + gauss() * 0.12).normalize();
                o.light = LevelRenderer.getLightColor(this.level, BlockPos.containing(o.x, o.y + 0.5, o.z));
                this.all.add(o);
            }
        }

        @Override
        void tick() {
            for (One o : this.all) {
                if (this.age == o.from + 1 && this.r.nextInt(2) == 0) {
                    for (int i = 0; i < 3; i++) {
                        add(Bit.cell(this.m.x() == 0 ? Bit.SNOW : Bit.CRUMB, o.x, o.y + 0.3, o.z, 24, this.m.x() == 0 ? 0xFFFFFF : dust(o.x, o.y, o.z)).go(gauss() * 0.1, 0.15 + this.r.nextDouble() * 0.2, gauss() * 0.1));
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            String tex = this.m.x() == 0 ? "block/packed_ice" : this.m.x() == 1 ? "block/blackstone" : "block/stripped_dark_oak_log";
            TextureAtlasSprite s = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation(tex));
            VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
            for (One o : this.all) {
                float t = this.age + pt - o.from, k = Mth.clamp(t / 4, 0, 1);
                k = k * (1.3f - 0.3f * k) * Mth.clamp((this.life - this.age - pt) / 14, 0, 1);
                if (k <= 0.01f) {
                    continue;
                }
                poses.pushPose();
                poses.translate(o.x - cam.x, o.y - cam.y - 0.15, o.z - cam.z);
                poses.mulPose(turn(o.up));
                poses.mulPose(Axis.YP.rotation(o.turn));
                Matrix4f m = poses.last().pose();
                org.joml.Matrix3f nm = poses.last().normal();
                int n = 6;
                float h = o.h * k, w = o.w * (0.4f + 0.6f * k);
                float[][] lv = { { 0, w }, { h * 0.55f, w * 0.72f }, { h, 0.004f } };
                for (int j = 0; j < 2; j++) {
                    for (int i = 0; i < n; i++) {
                        double p = i * Math.PI * 2 / n, q = (i + 1) * Math.PI * 2 / n, mid = (p + q) / 2;
                        float x0 = (float) Math.cos(p), z0 = (float) Math.sin(p), x1 = (float) Math.cos(q), z1 = (float) Math.sin(q), nx = (float) Math.cos(mid), nz = (float) Math.sin(mid);
                        float u0 = s.getU((i % 2) * 8), u1 = s.getU((i % 2) * 8 + 8), v0 = s.getV(16 - j * 8), v1 = s.getV(8 - j * 8);
                        // each side its own shade, like cut stone
                        float b = 0.78f + 0.22f * ((i * 5 + j * 3) % 4) / 3f;
                        v(vc, m, nm, x0 * lv[j][1], lv[j][0], z0 * lv[j][1], u0, v0, b, o.light, nx, nz);
                        v(vc, m, nm, x1 * lv[j][1], lv[j][0], z1 * lv[j][1], u1, v0, b, o.light, nx, nz);
                        v(vc, m, nm, x1 * lv[j + 1][1], lv[j + 1][0], z1 * lv[j + 1][1], u1, v1, b, o.light, nx, nz);
                        v(vc, m, nm, x0 * lv[j + 1][1], lv[j + 1][0], z0 * lv[j + 1][1], u0, v1, b, o.light, nx, nz);
                    }
                }
                poses.popPose();
            }
        }

        private static void v(VertexConsumer vc, Matrix4f m, org.joml.Matrix3f n, float x, float y, float z, float u, float v, float b, int light, float nx, float nz) {
            vc.vertex(m, x, y, z).color(b, b, b, 1).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, 0.25f, nz).endVertex();
        }
    }

    /** Arrows, spears or burning rock, coming down like rain. */
    static final class Rain extends Live {
        private static final class One {
            Vec3 at;
            int land;
            float s, lean, turn;
        }

        private final List<One> all = new ArrayList<>();
        private static final int FALL = 9, STAY = 34;

        Rain(FxMsg m, ClientLevel l) {
            super(m, l);
            this.life += FALL + STAY;
        }

        @Override
        void start() {
            int n = Math.min(600, this.m.c2());
            for (int i = 0; i < n; i++) {
                One o = new One();
                double an = this.r.nextDouble() * 6.283, d = Math.sqrt(this.r.nextDouble()) * this.size, x = this.a.x + Math.cos(an) * d, z = this.a.z + Math.sin(an) * d, y = top(x, this.a.y + 3, z);
                o.at = new Vec3(x, Double.isNaN(y) ? this.a.y : y, z);
                o.land = FALL + this.r.nextInt(Math.max(1, this.m.life()));
                o.s = this.m.x() == 3 ? (float) rnd(0.7, 2.2) : this.m.x() == 2 ? (float) rnd(1.3, 1.9) : (float) rnd(0.9, 1.3);
                o.lean = (float) rnd(0.05, 0.3);
                o.turn = this.r.nextFloat() * 6.28f;
                this.all.add(o);
            }
        }

        private Vec3 way(One o) {
            return new Vec3(Math.cos(1 + this.m.seed() % 3) * o.lean, -1, Math.sin(1 + this.m.seed() % 3) * o.lean).normalize();
        }

        @Override
        void tick() {
            int silver = this.m.x();
            int c = 0;
            for (One o : this.all) {
                if (this.age == o.land && c++ < 9) {
                    for (int i = 0; i < 3; i++) {
                        add(Bit.cell(i == 0 ? Bit.CRUMB : Bit.SPARK, o.at.x, o.at.y + 0.1, o.at.z, 16, i == 0 ? 0xB8A890 : this.m.c1()).go(gauss() * 0.09, 0.12 + this.r.nextDouble() * 0.14, gauss() * 0.09));
                    }
                    if (silver == 3 || silver == 2 && this.r.nextInt(3) == 0) {
                        add(new Bit(silver == 3 ? Bit.Look.FIRE : Bit.Look.SMOKE, o.at.x, o.at.y + 0.5, o.at.z, 24).big(o.s * 0.8, 0.05).paint(silver == 3 ? 0xFFFFFF : 0xC8BCA8, 0.6).turn(this.r.nextDouble() * 6, 0.02).go(0, 0.04, 0));
                    }
                }
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            String n = this.m.x() == 3 ? "boulder" : this.m.x() == 2 ? "spear" : "arrow";
            for (One o : this.all) {
                float t = this.age + pt - o.land;
                if (t < -FALL || t > STAY || this.m.x() == 3 && t > 0) {
                    continue;
                }
                Vec3 w = way(o);
                double back = t < 0 ? -t * 4.4 : 0;
                Vec3 p = o.at.subtract(w.scale(back + (this.m.x() == 2 ? 0.7 : 0.4) * o.s));
                poses.pushPose();
                poses.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
                poses.mulPose(turn(w));
                poses.mulPose(Axis.YP.rotation(o.turn));
                // it shivers when it strikes
                if (t > 0 && t < 8) {
                    poses.mulPose(Axis.ZP.rotation(Mth.sin(t * 3) * 0.09f * (1 - t / 8)));
                }
                float s = o.s * Mth.clamp((STAY - t) / 7, 0, 1);
                poses.scale(s, s, s);
                mesh(n, poses, to, LightTexture.FULL_BRIGHT, 1, 1, 1, 1);
                poses.popPose();
            }
        }

        @Override
        void draw(Pen g, float pt) {
            for (One o : this.all) {
                float t = this.age + pt - o.land;
                if (t < -FALL || t > 5) {
                    continue;
                }
                Vec3 w = way(o);
                if (t < 0) {
                    Vec3 p = o.at.subtract(w.scale(-t * 4.4)), q = p.subtract(w.scale(4 + o.s * 2));
                    g.strip(Pen.Tex.BEAM, q.x, q.y, q.z, p.x, p.y, p.z, 0.02f, 0.22f * o.s, 0, 1, Pen.argb(this.m.c1(), 0), Pen.argb(this.m.c1(), 0.85f));
                } else {
                    g.glow(o.at.x, o.at.y + 0.1, o.at.z, 0.9f * o.s, this.m.c1(), 1 - t / 5);
                }
            }
        }
    }

    /** A missile of light. */
    static final class Orb extends Live {
        private Vec3 at, was;

        Orb(FxMsg m, ClientLevel l) {
            super(m, l);
            this.at = this.was = this.a;
            this.life += 3;
        }

        @Override
        void tick() {
            this.was = this.at;
            int left = this.m.life() - this.age;
            Entity e = who();
            Vec3 goal = e != null ? e.position().add(0, e.getBbHeight() * 0.6, 0) : this.b;
            if (left <= 0) {
                this.at = goal;
                return;
            }
            this.at = this.at.add(goal.subtract(this.at).scale(1.0 / left));
            Vec3 d = this.at.subtract(this.was);
            for (int i = 0; i < 4; i++) {
                double t = this.r.nextDouble();
                Bit b = Bit.cell(Mth.clamp(this.m.c2(), 0, 15), this.was.x + d.x * t, this.was.y + d.y * t, this.was.z + d.z * t, 20 + this.r.nextInt(12), this.m.c2() == Bit.PETAL || this.m.c2() == Bit.EMBER ? 0xFFFFFF : this.m.c1());
                b.hits = false;
                b.size *= 0.7f + this.size * 0.5f;
                add(b.go(gauss() * 0.03, gauss() * 0.03, gauss() * 0.03).turn(this.r.nextDouble() * 6, gauss() * 0.1));
            }
            if (this.m.c2() == Bit.EMBER) {
                add(new Bit(Bit.Look.FIRE, this.at.x, this.at.y, this.at.z, 14).big(this.size * 0.5, 0.02).turn(this.r.nextDouble() * 6, 0.05));
            }
        }

        @Override
        void draw(Pen g, float pt) {
            Vec3 p = this.was.lerp(this.at, pt), d = this.at.subtract(this.was), q = p.subtract(d.scale(Math.min(3, this.age)));
            float a = this.age >= this.m.life() ? Math.max(0, 1 - (this.age + pt - this.m.life()) / 3) : 1, s = this.size;
            if (this.m.x() != 0 && who() == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                // on its way into their own eyes: it fades before it gets there
                a *= Mth.clamp((float) (p.distanceTo(new Vec3(g.cx, g.cy, g.cz)) - 1.5) / 7, 0, 1);
            }
            g.strip(Pen.Tex.BEAM, q.x, q.y, q.z, p.x, p.y, p.z, 0, s * 0.45f, -this.age * 0.2f, 1 - this.age * 0.2f, Pen.argb(this.m.c1(), 0), Pen.argb(this.m.c1(), a));
            g.glow(p.x, p.y, p.z, s * 1.9f, this.m.c1(), a * 0.9f);
            g.glow(p.x, p.y, p.z, s * 0.75f, 0xFFFFFF, a);
            g.shine(Pen.Tex.FLARE, p.x, p.y, p.z, s * 2.2f, (this.age + pt) * 0.13f, Pen.argb(this.m.c1(), a * 0.6f));
        }
    }

    /** A dome of light. */
    static final class Dome extends Live {
        Dome(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        /** The same light all over, by using only the middle of the picture. */
        private static void ball(Pen g, Vec3 c, float s, Forces.Shade shade) {
            Forces.ball(g, Pen.Tex.LIGHT, c, s, 32, 16, 0.5f, 0, shade);
        }

        @Override
        void draw(Pen g, float pt) {
            Entity e = who();
            Vec3 c = e != null ? e.getPosition(pt) : this.a;
            float t = this.age + pt, on = ease(Math.min(1, t / 14)) * Math.min(1, (this.life - t) / 14), s = this.size * (0.35f + 0.65f * ease(Math.min(1, t / 14)));
            Forces.ball(g, Pen.Tex.MIST_LIGHT, c, s, 32, 16, t * 0.0012f, 1.5f, (n, v) -> Pen.argb(this.m.c1(), on * 0.55f * (float) Math.pow(1 - Math.min(1, Math.abs(n)), 1.6)));
            ball(g, c, s * 0.995f, (n, v) -> Pen.argb(this.m.c2(), on * 0.30f * (float) Math.pow(1 - Math.min(1, Math.abs(n)), 3)));
            // where it meets the ground
            for (int i = 0; i < 48; i++) {
                double p = i * Math.PI * 2 / 48, q = (i + 1) * Math.PI * 2 / 48;
                int k = Pen.argb(this.m.c1(), on * 0.85f), k0 = Pen.argb(this.m.c1(), 0);
                double x0 = c.x + Math.cos(p) * s, z0 = c.z + Math.sin(p) * s, x1 = c.x + Math.cos(q) * s, z1 = c.z + Math.sin(q) * s;
                g.quad(Pen.Tex.RING, x0, c.y + 1.4, z0, i / 8f, 0, k0, x0, c.y - 0.1, z0, i / 8f, 1, k, x1, c.y - 0.1, z1, (i + 1) / 8f, 1, k, x1, c.y + 1.4, z1, (i + 1) / 8f, 0, k0);
            }
        }
    }

    /** Someone's shape, left where they were: taken from how the game drew them, so it has everything they wear. */
    static final class Ghost extends Live {
        private float[] p;
        private int n;
        private boolean tried;

        Ghost(FxMsg m, ClientLevel l) {
            super(m, l);
        }

        /** Listens to a model being drawn and keeps its corners. */
        /** Someone's own shape, as they are now: six numbers for each corner. How many there are is the last of them. */
        static float[] shape(Entity e, float pt) {
            Listen l = new Listen();
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).render(e, e.getViewYRot(pt), pt, new PoseStack(), t -> t.format() == DefaultVertexFormat.NEW_ENTITY ? l : new Listen(), LightTexture.FULL_BRIGHT);
            return java.util.Arrays.copyOf(l.v, Math.min(l.n, 6 * 4 * 1600));
        }

        private static final class Listen implements VertexConsumer {
            float[] v = new float[6 * 4096];
            int n;

            @Override
            public VertexConsumer vertex(double x, double y, double z) {
                if (this.n + 6 > this.v.length) {
                    this.v = java.util.Arrays.copyOf(this.v, this.v.length * 2);
                }
                this.v[this.n] = (float) x;
                this.v[this.n + 1] = (float) y;
                this.v[this.n + 2] = (float) z;
                return this;
            }

            @Override
            public VertexConsumer color(int r, int g, int b, int a) {
                return this;
            }

            @Override
            public VertexConsumer uv(float u, float v) {
                return this;
            }

            @Override
            public VertexConsumer overlayCoords(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer uv2(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer normal(float x, float y, float z) {
                this.v[this.n + 3] = x;
                this.v[this.n + 4] = y;
                this.v[this.n + 5] = z;
                return this;
            }

            @Override
            public void endVertex() {
                this.n += 6;
            }

            @Override
            public void defaultColor(int r, int g, int b, int a) {
            }

            @Override
            public void unsetDefaultColor() {
            }
        }

        @Override
        void solid(PoseStack poses, MultiBufferSource to, Vec3 cam, float pt) {
            Entity e = who();
            if (this.tried || e == null) {
                return;
            }
            this.tried = true;
            Listen l = new Listen();
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).render(e, e.getViewYRot(pt), pt, new PoseStack(), t -> t.format() == DefaultVertexFormat.NEW_ENTITY ? l : new Listen(), LightTexture.FULL_BRIGHT);
            this.p = l.v;
            this.n = Math.min(l.n, 6 * 4 * 6000);
        }

        @Override
        void draw(Pen g, float pt) {
            if (this.p == null) {
                return;
            }
            float t = at(pt), a = (1 - t) * (1 - t) * 0.5f;
            double vx = g.cx - this.a.x, vy = g.cy - this.a.y - 1, vz = g.cz - this.a.z, vl = Math.max(0.01, Math.sqrt(vx * vx + vy * vy + vz * vz));
            if (vl < 1.2) {
                return;
            }
            for (int i = 0; i + 24 <= this.n; i += 24) {
                // brightest where it turns away
                float f = (float) Math.abs((this.p[i + 3] * vx + this.p[i + 4] * vy + this.p[i + 5] * vz) / vl);
                int c = Pen.argb(this.m.c1(), a * (0.25f + 0.75f * (1 - f)));
                double x = this.a.x, y = this.a.y, z = this.a.z;
                g.quad(Pen.Tex.LIGHT, x + this.p[i], y + this.p[i + 1], z + this.p[i + 2], 0.5f, 0.5f, c, x + this.p[i + 6], y + this.p[i + 7], z + this.p[i + 8], 0.5f, 0.5f, c, x + this.p[i + 12], y + this.p[i + 13], z + this.p[i + 14], 0.5f, 0.5f, c, x + this.p[i + 18],
                        y + this.p[i + 19], z + this.p[i + 20], 0.5f, 0.5f, c);
            }
        }
    }

    private Things() {
    }
}
