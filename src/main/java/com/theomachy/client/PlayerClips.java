package com.theomachy.client;

import com.theomachy.Theomachy;
import com.theomachy.god.Divine;
import com.theomachy.god.God;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.joml.Quaternionf;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Moves players' bodies while they use their powers and while they fly. The movements were made from motion capture and are kept
 * tick by tick in the mod's own file; Player Animator puts them on to the player.
 */
public final class PlayerClips {
    private static final String[] PARTS = { "torso", "rightArm", "leftArm", "rightLeg", "leftLeg", "head" };

    /** One movement: for every tick and every part, where it is, which way it's turned, and how far it's bent. */
    static final class Clip {
        final String name;
        final int ticks, loop, strike;
        final float[] data;

        Clip(String name, int ticks, int loop, int strike, float[] data) {
            this.name = name;
            this.ticks = ticks;
            this.loop = loop;
            this.strike = strike;
            this.data = data;
        }

        /** The numbers for one part at some moment: place, turn, bend. */
        void at(float t, int part, float[] out) {
            if (this.loop >= 0 && t >= this.ticks - 1) {
                t = this.loop + (t - this.loop) % (this.ticks - this.loop);
            }
            int i = Mth.clamp((int) t, 0, this.ticks - 1), j = i + 1 < this.ticks ? i + 1 : this.loop >= 0 ? this.loop : i;
            float f = Mth.clamp(t - i, 0, 1);
            int a = (i * 6 + part) * 8, b = (j * 6 + part) * 8;
            for (int k = 0; k < 8; k++) {
                out[k] = Mth.lerp(f, this.data[a + k], this.data[b + k]);
            }
            float dot = 0;
            for (int k = 3; k < 7; k++) {
                dot += this.data[a + k] * this.data[b + k];
            }
            if (dot < 0) {
                for (int k = 3; k < 7; k++) {
                    out[k] = Mth.lerp(f, this.data[a + k], -this.data[b + k]);
                }
            }
            unit(out);
        }
    }

    private static void unit(float[] v) {
        float l = Mth.sqrt(v[3] * v[3] + v[4] * v[4] + v[5] * v[5] + v[6] * v[6]);
        l = l < 1.0E-6f ? 1 : l;
        for (int k = 3; k < 7; k++) {
            v[k] /= l;
        }
    }

    private static Map<String, Clip> clips;
    private static final Map<AbstractClientPlayer, Body> BODIES = new WeakHashMap<>();

    static void forget() {
        clips = null;
    }

    static Map<String, Clip> clips() {
        if (clips == null) {
            clips = new HashMap<>();
            ResourceLocation at = new ResourceLocation(Theomachy.ID, "clips/player.clips");
            // without bendy-lib there are no elbows or knees, and those poses are made to look right with straight limbs
            boolean bend = ModList.get().isLoaded("bendylib");
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(at)))) {
                if (in.readInt() != 0x434C4950) {
                    throw new IOException("not a clip file");
                }
                int n = in.readUnsignedShort();
                for (int i = 0; i < n; i++) {
                    byte[] name = new byte[in.readUnsignedByte()];
                    in.readFully(name);
                    int ticks = in.readUnsignedShort(), loop = in.readShort(), strike = in.readUnsignedShort();
                    float[] d = null;
                    for (int table = 0; table < 2; table++) {
                        float[] q = new float[ticks * 48];
                        for (int k = 0; k < q.length; k++) {
                            int f = k & 7;
                            q[k] = in.readShort() / (f < 3 ? 200f : f < 7 ? 32000f : 8000f);
                        }
                        if (table == (bend ? 0 : 1)) {
                            d = q;
                        }
                    }
                    String s = new String(name, java.nio.charset.StandardCharsets.US_ASCII);
                    clips.put(s, new Clip(s, ticks, loop, strike, d));
                }
            } catch (IOException e) {
                Theomachy.LOG.error("Couldn't read the players' movements", e);
            }
        }
        return clips;
    }

    public static void play(int who, String name, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(who) instanceof AbstractClientPlayer p) {
            Clip c = clips().get(name);
            if (c != null) {
                of(p).act(c, ticks);
            }
        }
    }

    static Body of(AbstractClientPlayer p) {
        return BODIES.computeIfAbsent(p, q -> {
            Body b = new Body(q);
            PlayerAnimationAccess.getPlayerAnimLayer(q).addAnimLayer(1500, b);
            return b;
        });
    }

    static void step(AbstractClientPlayer p) {
        Body b = BODIES.get(p);
        if (b != null) {
            b.step();
        }
    }

    /** Whether they're in the middle of a movement of ours, and which. */
    static String playing(AbstractClientPlayer p) {
        Body b = BODIES.get(p);
        return b == null || b.act == null ? "" : b.act.name;
    }

    /** How far into a movement of ours they are, from 0 to 1. */
    static float acting(AbstractClientPlayer p, float pt) {
        Body b = BODIES.get(p);
        return b == null ? 0 : Mth.lerp(pt, b.onO, b.on);
    }

    /** Whether what they were holding has just left their hand. */
    static boolean thrown(AbstractClientPlayer p) {
        Body b = BODIES.get(p);
        return b != null && b.act != null && b.act.name.equals("hurl") && b.t >= b.act.strike;
    }

    static boolean soaring(AbstractClientPlayer p) {
        Body b = BODIES.get(p);
        return b != null && b.base != null && b.baseOn > 0.5f && !b.base.name.equals("hover");
    }

    /** One player's body. */
    static final class Body implements IAnimation {
        private final java.lang.ref.WeakReference<AbstractClientPlayer> who;
        private Clip act, base;
        private int t, end, baseT;
        // how much each has to say, and what was showing when it was last changed
        private float on, onO, baseOn, baseOnO;
        private final float[][] from = new float[6][8], now = new float[6][8], other = new float[6][8];
        private float blend = 1, blendO = 1;
        private float frame = -1;
        private float pitch;

        Body(AbstractClientPlayer p) {
            this.who = new java.lang.ref.WeakReference<>(p);
        }

        void act(Clip c, int ticks) {
            if (this.act != null && this.on > 0.05f) {
                pose(0);
                for (int i = 0; i < 6; i++) {
                    System.arraycopy(this.now[i], 0, this.from[i], 0, 8);
                }
                this.blend = this.blendO = 0;
            } else {
                this.blend = this.blendO = 1;
            }
            this.act = c;
            this.t = 0;
            this.end = c.loop >= 0 ? Math.max(ticks, 6) : c.ticks;
            this.frame = -1;
        }

        /** Once a tick. Player Animator only ticks what's already moving, so it can't be left to that to start anything. */
        void step() {
            AbstractClientPlayer p = this.who.get();
            if (p == null) {
                return;
            }
            this.onO = this.on;
            this.baseOnO = this.baseOn;
            this.blendO = this.blend;
            this.blend = Math.min(1, this.blend + 0.3f);
            this.frame = -1;
            boolean god = ClientGods.god(p) != null;
            if (this.act != null) {
                if (++this.t >= this.end || !god && this.act.loop >= 0) {
                    this.on -= 0.2f;
                    if (this.on <= 0) {
                        this.on = 0;
                        this.act = null;
                    }
                } else {
                    this.on = Math.min(1, this.on + 0.4f);
                }
                // the body turns to where they're looking, because that's where it's going to go
                float d = Mth.wrapDegrees(p.yHeadRot - p.yBodyRot);
                p.yBodyRot += d * 0.45f;
            }
            this.pitch += (p.getXRot() - this.pitch) * 0.5f;
            // flying: standing on the air, or lying on it
            String want = null;
            if (god && ClientGods.flying(p) && !p.onGround()) {
                Vec3 v = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
                double fast = v.horizontalDistance();
                Vec3 look = Vec3.directionFromRotation(0, p.yBodyRot);
                want = fast > 0.42 && v.multiply(1, 0, 1).normalize().dot(look) > 0.4 ? "soar" : "hover";
            }
            Clip c = want == null ? null : clips().get(want);
            if (c != null && c == this.base) {
                this.baseT++;
                this.baseOn = Math.min(1, this.baseOn + 0.16f);
            } else {
                this.baseOn -= 0.2f;
                if (this.baseOn <= 0) {
                    this.baseOn = 0;
                    this.base = c;
                    this.baseT = 0;
                }
            }
        }

        @Override
        public boolean isActive() {
            return this.on > 0 || this.baseOn > 0 || this.onO > 0 || this.baseOnO > 0;
        }

        private static void mix(float[] a, float[] b, float t, float[] to) {
            float dot = a[3] * b[3] + a[4] * b[4] + a[5] * b[5] + a[6] * b[6], s = dot < 0 ? -1 : 1;
            for (int k = 0; k < 8; k++) {
                to[k] = a[k] + ((k >= 3 && k < 7 ? s * b[k] : b[k]) - a[k]) * t;
            }
            unit(to);
        }

        /** Work out where everything is at this moment. */
        private void pose(float pt) {
            if (this.frame == pt) {
                return;
            }
            this.frame = pt;
            if (this.act != null) {
                float b = Mth.lerp(pt, this.blendO, this.blend);
                for (int i = 0; i < 6; i++) {
                    this.act.at(this.t + pt, i, this.now[i]);
                    if (b < 1) {
                        mix(this.from[i], this.now[i], b * b * (3 - 2 * b), this.now[i]);
                    }
                }
            }
            if (this.base != null) {
                for (int i = 0; i < 6; i++) {
                    this.base.at(this.baseT + pt, i, this.other[i]);
                }
            }
        }

        private static final Quaternionf Q = new Quaternionf(), R = new Quaternionf();

        @Override
        public Vec3f get3DTransform(String name, TransformType type, float pt, Vec3f v) {
            int part = -1;
            for (int i = 0; i < 6; i++) {
                if (PARTS[i].equals(name)) {
                    part = i;
                }
            }
            if (part < 0) {
                return v;
            }
            pose(pt);
            float a = this.act == null ? 0 : Mth.lerp(pt, this.onO, this.on), b = this.base == null ? 0 : Mth.lerp(pt, this.baseOnO, this.baseOn);
            Vec3f out = v;
            if (b > 0) {
                out = one(part, type, this.other[part], b, out, 0);
            }
            if (a > 0) {
                // in the air, the legs go on flying
                float k = part == 3 || part == 4 ? a * (1 - b) : a;
                out = one(part, type, this.now[part], k, out, part == 1 || part == 2 ? aim() : 0);
            }
            return out;
        }

        /** How far the arms go up or down with the look, for those movements that point at something. */
        private float aim() {
            float much = switch (this.act.name) {
                case "beam", "beam_in", "bow", "point", "thrust" -> 0.9f;
                case "cast", "hurl", "wave", "fan" -> 0.6f;
                default -> 0;
            };
            float near = Mth.clamp(1 - Math.abs(this.t - this.act.strike) / 9f, 0, 1);
            return this.pitch * Mth.DEG_TO_RAD * much * (this.act.loop >= 0 ? 1 : near);
        }

        private static Vec3f one(int part, TransformType type, float[] p, float k, Vec3f v, float up) {
            switch (type) {
                case POSITION -> {
                    return new Vec3f(Mth.lerp(k, v.getX(), p[0]), Mth.lerp(k, v.getY(), p[1]), Mth.lerp(k, v.getZ(), p[2]));
                }
                case BEND -> {
                    return new Vec3f(v.getX() * (1 - k), Mth.lerp(k, v.getY(), p[7]), 0f);
                }
                case ROTATION -> {
                    if (part == 5) {
                        // the head goes on looking where they look
                        return v;
                    }
                    Q.rotationZYX(v.getZ(), v.getY(), v.getX());
                    R.set(p[3], p[4], p[5], p[6]);
                    if (up != 0) {
                        R.premul(new Quaternionf().rotationX(up));
                    }
                    Q.slerp(R, k);
                    float x = Q.x, y = Q.y, z = Q.z, w = Q.w;
                    float s = Mth.clamp(-2 * (x * z - w * y), -1, 1);
                    return new Vec3f((float) Math.atan2(2 * (y * z + w * x), 1 - 2 * (x * x + y * y)), (float) Math.asin(s), (float) Math.atan2(2 * (x * y + w * z), 1 - 2 * (y * y + z * z)));
                }
                default -> {
                    return v;
                }
            }
        }

        @Override
        public void setupAnim(float pt) {
            pose(pt);
        }

        private boolean showing() {
            return this.act != null && this.on > 0.3f;
        }

        @Override
        public FirstPersonMode getFirstPersonMode(float pt) {
            return showing() ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE;
        }

        @Override
        public FirstPersonConfiguration getFirstPersonConfiguration(float pt) {
            return new FirstPersonConfiguration(true, true, false, false);
        }
    }

    /** What a flying or raging god leaves in the air behind them. */
    static void trails(AbstractClientPlayer p) {
        God g = ClientGods.god(p);
        if (g == null || p.isInvisible() || p == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return;
        }
        double fast = Math.sqrt(Math.pow(p.getX() - p.xo, 2) + Math.pow(p.getY() - p.yo, 2) + Math.pow(p.getZ() - p.zo, 2));
        var r = p.getRandom();
        boolean fly = ClientGods.flying(p) && !p.onGround();
        if (fly && (fast > 0.15 || r.nextInt(4) == 0)) {
            int n = fast > 0.5 ? 3 : 1;
            for (int i = 0; i < n; i++) {
                double x = p.xo + (p.getX() - p.xo) * r.nextDouble() + r.nextGaussian() * 0.2, y = p.getY() + 0.1 + r.nextDouble() * 0.9, z = p.zo + (p.getZ() - p.zo) * r.nextDouble() + r.nextGaussian() * 0.2;
                int cell = switch (g) {
                    case POSEIDON -> 2;
                    case HADES -> r.nextInt(5) == 0 ? 12 : 0;
                    case DEMETER -> r.nextBoolean() ? 8 : 9;
                    case APHRODITE -> 4;
                    case HERA -> r.nextInt(4) == 0 ? 7 : 13;
                    case HERMES -> r.nextInt(3) == 0 ? 6 : 13;
                    case DIONYSUS -> r.nextInt(3) == 0 ? 10 : 5;
                    case ARES, HEPHAESTUS, HESTIA, TYPHON, TARTARUS, HELIOS, PROMETHEUS -> 1;
                    case PERSEPHONE -> r.nextInt(6) == 0 ? 12 : 4;
                    case EROS -> r.nextInt(3) == 0 ? 6 : 4;
                    case NIKE -> r.nextInt(3) == 0 ? 6 : 13;
                    case PAN -> r.nextInt(3) == 0 ? 9 : 8;
                    case OCEANUS -> 2;
                    case BOREAS -> 11;
                    case ATLAS, KRONOS -> r.nextInt(3) == 0 ? 14 : 13;
                    case HECATE, THANATOS -> r.nextInt(5) == 0 ? 12 : 13;
                    case GAIA -> r.nextInt(3) == 0 ? 14 : 8;
                    case ARTEMIS -> r.nextInt(3) == 0 ? 11 : 13;
                    default -> 13;
                };
                com.theomachy.client.fx.FxEngine.mote(cell, x, y, z, 0, -0.01, 0, 26, cell == 1 || cell >= 4 && cell <= 10 || cell == 12 ? 0xFFFFFF : g.light, 1);
            }
        }
        if (ClientGods.is(p, Divine.RAGE) && r.nextInt(2) == 0) {
            com.theomachy.client.fx.FxEngine.tongue(p.getX() + r.nextGaussian() * 0.3, p.getY() + r.nextDouble() * 1.4, p.getZ() + r.nextGaussian() * 0.3, 0.06, false, 0.25f);
        }
    }

    private PlayerClips() {
    }
}
