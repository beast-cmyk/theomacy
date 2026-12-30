package com.theomachy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theomachy.god.God;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Skirts and capes: sheets of points that hang from the body, lag behind when it moves, and stay outside the legs. Everything is in the model's own sixteenths, y downwards. */
final class Cloth {
    /** How a piece of cloth is cut: how long, what colour, which picture, and which band runs along its hem (or -1). */
    record Cut(float length, float flare, int colour, int cell, int trim, int tint) {
    }

    /** What somebody has on: a skirt, a cape, or either, and who it was cut for. */
    record Wear(Object who, Cut skirt, Cut cape) {
    }

    static final int LINEN = 4, WOOL = 5;
    private static final int W = 0xFFFFFF;
    private static final Map<God, Cut> SKIRTS = new java.util.EnumMap<>(God.class), CAPES = new java.util.EnumMap<>(God.class);
    private static final Map<God, Wear> WORN = new java.util.EnumMap<>(God.class);

    private static void cut(God g, Cut skirt, Cut cape) {
        SKIRTS.put(g, skirt);
        CAPES.put(g, cape);
    }

    static {
        cut(God.ZEUS, new Cut(10.6f, 1.3f, W, LINEN, 1, W), new Cut(17, 1.15f, 0x5C94D0, WOOL, 1, W));
        cut(God.POSEIDON, new Cut(8.4f, 1.5f, 0x3FAFC4, WOOL, 0, 0xA8F0F4), new Cut(18, 1.2f, 0x1C7C9A, WOOL, 0, 0xA8F0F4));
        cut(God.HADES, new Cut(11.6f, 1.5f, 0x34303C, WOOL, 0, 0x9A8AD8), new Cut(20, 1.35f, 0x1E1A26, WOOL, 0, 0x8A7AC8));
        cut(God.HERA, new Cut(11.8f, 1.7f, 0xF4FAF6, LINEN, 1, W), new Cut(20, 1.45f, 0x2AA898, WOOL, 2, W));
        cut(God.DEMETER, new Cut(11.6f, 1.6f, 0xF0E6C0, LINEN, 1, W), new Cut(13, 1.1f, 0x7FA83A, WOOL, 0, 0xF0D890));
        cut(God.ATHENA, new Cut(11.4f, 1.2f, 0xF2F2FA, LINEN, 0, 0x7AA8F0), new Cut(17, 1.2f, 0x3E70C8, WOOL, 1, W));
        cut(God.APOLLO, new Cut(7.6f, 1.6f, 0xFFF8E8, LINEN, 1, W), new Cut(15, 1.1f, 0xECA428, WOOL, 1, W));
        cut(God.ARTEMIS, new Cut(6.6f, 1.7f, 0xDCE6F4, LINEN, 0, 0xC0D8FF), new Cut(12, 1.05f, 0x8AA4C8, WOOL, 0, 0xC0D8FF));
        cut(God.ARES, null, new Cut(17, 1.2f, 0xB8221A, WOOL, 2, W));
        cut(God.APHRODITE, new Cut(11.8f, 1.8f, 0xFFE0EC, LINEN, 2, W), new Cut(17, 1.4f, 0xFFB4CC, LINEN, 2, W));
        cut(God.HEPHAESTUS, new Cut(6.4f, 1.0f, 0x7A6A58, WOOL, -1, W), null);
        cut(God.HERMES, new Cut(6.4f, 1.6f, 0xFFF4E0, LINEN, 1, W), new Cut(11, 1.1f, 0xE8B45A, WOOL, 1, W));
        cut(God.DIONYSUS, new Cut(10.4f, 1.5f, 0xA45AC0, WOOL, 2, W), new Cut(14, 1.15f, 0x6A3490, WOOL, 2, W));
        cut(God.HESTIA, new Cut(11.8f, 1.6f, 0xF4DCC0, LINEN, 0, 0xFFB070), new Cut(16, 1.2f, 0xD87A3A, WOOL, 0, 0xFFD890));
        cut(God.NYX, new Cut(11.8f, 1.8f, 0x3A3270, LINEN, 0, 0xB8A8FF), new Cut(21, 1.6f, 0x2C2660, WOOL, 0, 0xB8A8FF));
        cut(God.CHRONOS, new Cut(11.8f, 1.5f, 0xEFE6D0, LINEN, 1, W), new Cut(18, 1.25f, 0x2F8A7C, WOOL, 0, 0xF0D890));
        cut(God.HECATE, new Cut(11.6f, 1.6f, 0x4A3064, LINEN, 0, 0x8CFF9A), new Cut(19, 1.4f, 0x5A2A7A, WOOL, 0, 0x8CFF9A));
        cut(God.THANATOS, new Cut(11.6f, 1.4f, 0x2A2C34, WOOL, 0, 0xA8B4C4), null);
        cut(God.TYPHON, null, new Cut(15, 1.2f, 0x4A5A30, WOOL, 2, 0xC0B070));
        cut(God.GAIA, new Cut(11.4f, 1.6f, 0x7A6444, LINEN, 2, W), new Cut(17, 1.35f, 0x5E7A34, WOOL, 2, W));
        cut(God.OURANOS, new Cut(11.8f, 1.6f, 0x2E44A0, LINEN, 0, 0xDCE8FF), new Cut(21, 1.5f, 0x22306E, WOOL, 1, 0xF0E0A0));
        cut(God.TARTARUS, null, new Cut(19, 1.35f, 0x4A1216, WOOL, 0, 0xFF7A5A));
        cut(God.HELIOS, null, new Cut(18, 1.3f, 0xF08A20, WOOL, 1, W));
        cut(God.AEOLUS, new Cut(9.6f, 1.9f, 0xEAF6FA, LINEN, 1, W), new Cut(18, 1.4f, 0x9CCCDC, LINEN, 1, W));
        cut(God.PERSEPHONE, new Cut(11.8f, 1.8f, 0x6A2A50, LINEN, 2, 0xFFC0D8), new Cut(19, 1.4f, 0x34182C, WOOL, 2, 0xFFC0D8));
        cut(God.EROS, new Cut(6.6f, 1.5f, 0xFFF0EA, LINEN, 1, W), null);
        cut(God.NIKE, new Cut(11.4f, 1.9f, 0xFFF8E6, LINEN, 1, W), null);
        cut(God.NEMESIS, new Cut(11.6f, 1.4f, 0xC4CCDA, LINEN, 0, 0x7A8CB0), new Cut(18, 1.3f, 0x3A465E, WOOL, 0, 0xDCE6F4));
        cut(God.ERIS, new Cut(10.8f, 1.8f, 0x4A1A34, WOOL, 1, W), new Cut(17, 1.4f, 0x2A1220, WOOL, 1, W));
        cut(God.HYPNOS, new Cut(11.8f, 1.7f, 0x8A7CC0, LINEN, 0, 0xF0E8FF), new Cut(20, 1.6f, 0x4E4284, WOOL, 0, 0xE0D4FF));
        cut(God.PAN, null, new Cut(11, 1.1f, 0x5E7A34, WOOL, 2, W));
        cut(God.SELENE, new Cut(11.8f, 1.7f, 0xE8EEFA, LINEN, 0, 0xA8C0E8), new Cut(20, 1.5f, 0x8CA4D4, LINEN, 0, W));
        cut(God.BOREAS, new Cut(10.2f, 1.3f, 0xD8ECF6, WOOL, 0, 0x7AB8DC), new Cut(20, 1.5f, 0x4A88B0, WOOL, 0, W));
        cut(God.IRIS, new Cut(11.2f, 1.9f, 0xFFF6FC, LINEN, 1, W), new Cut(18, 1.6f, 0xC87AE0, LINEN, 0, 0x7AE0F0));
        cut(God.TYCHE, new Cut(11.8f, 1.7f, 0xF6F2DC, LINEN, 1, W), new Cut(18, 1.4f, 0x2E8A50, WOOL, 1, W));
        cut(God.KRONOS, new Cut(11.4f, 1.3f, 0xB89A5A, WOOL, 1, W), new Cut(20, 1.4f, 0x5A4418, WOOL, 1, W));
        cut(God.ATLAS, new Cut(7.6f, 1.2f, 0x8A98AE, WOOL, 1, W), null);
        cut(God.PROMETHEUS, new Cut(8.4f, 1.3f, 0xC87848, WOOL, 2, W), null);
        cut(God.HYPERION, null, new Cut(20, 1.5f, 0xFFF4CC, LINEN, 1, W));
        cut(God.OCEANUS, new Cut(11.4f, 1.5f, 0x2A7A90, WOOL, 0, 0xB8F4F0), new Cut(20, 1.5f, 0x145468, WOOL, 0, 0x9AF0E4));
        cut(God.HERACLES, new Cut(6.8f, 1.2f, 0xD8B078, LINEN, 1, W), null);
        cut(God.FURIES, new Cut(11.2f, 1.6f, 0x2A1418, WOOL, 2, 0xC04A3A), null);
        cut(God.FATES, new Cut(11.8f, 1.7f, 0xE8DEC4, LINEN, 1, W), new Cut(19, 1.4f, 0x9A8A70, WOOL, 0, 0xFFF0C8));
        cut(God.PHOBOS, null, new Cut(18, 1.35f, 0x4A1A1A, WOOL, 0, 0xFF6A3A));
        cut(God.EREBUS, new Cut(11.8f, 1.8f, 0x16101F, WOOL, 2, 0x5A4A8A), new Cut(22, 1.9f, 0x0E0A16, WOOL, 2, 0x5A4A8A));
        cut(God.TRITON, new Cut(7.4f, 1.5f, 0x2A9A98, WOOL, 0, 0xB0FFF0), new Cut(15, 1.2f, 0x16686E, WOOL, 0, 0xB0FFF0));
        cut(God.MORPHEUS, new Cut(11.8f, 1.8f, 0xE8D8F4, LINEN, 0, 0xB8A0F0), new Cut(20, 1.7f, 0x6A5AB0, WOOL, 0, 0xFFD8F4));
        cut(God.CHARON, new Cut(11.4f, 1.3f, 0x3A4A48, WOOL, 2, 0x7A8A84), new Cut(19, 1.3f, 0x232E2E, WOOL, 2, 0x7A8A84));
        cut(God.STYX, new Cut(11.8f, 1.9f, 0x1A2438, LINEN, 0, 0x9AB0E8), new Cut(20, 1.6f, 0x10182A, WOOL, 0, 0x9AB0E8));
        cut(God.WINDS, new Cut(10.4f, 2.0f, 0xEAF6E0, LINEN, 1, W), new Cut(20, 1.7f, 0xA8D8C0, LINEN, 1, W));
        cut(God.ASCLEPIUS, new Cut(11.8f, 1.5f, 0xF6F8EE, LINEN, 1, W), new Cut(15, 1.2f, 0x3E8A5E, WOOL, 1, W));
        cut(God.PROTEUS, new Cut(9.4f, 1.6f, 0x2A7A78, WOOL, 2, 0x9AE8D0), new Cut(17, 1.5f, 0x1C5458, WOOL, 2, 0x9AE8D0));
        cut(God.ANANKE, new Cut(11.8f, 1.7f, 0x6A4490, LINEN, 1, 0xFFDCA8), new Cut(21, 1.6f, 0x3A2254, WOOL, 1, 0xFFDCA8));
        cut(God.GERAS, new Cut(11.4f, 1.3f, 0xA89C84, WOOL, 2, 0x7A6E58), new Cut(16, 1.25f, 0x6E6250, WOOL, 2, 0x8A7C64));
        cut(God.CIRCE, new Cut(11.8f, 2.0f, 0x9A3A6E, LINEN, 0, 0xD8FF8A), new Cut(19, 1.6f, 0x5A1E44, WOOL, 0, 0xD8FF8A));
        cut(God.ENYO, null, new Cut(18, 1.35f, 0x8A2414, WOOL, 2, 0xFF8A3A));
        cut(God.THEMIS, new Cut(11.8f, 1.5f, 0xFFFAF0, LINEN, 1, W), new Cut(19, 1.3f, 0xE8DCC0, LINEN, 1, W));
        cut(God.MNEMOSYNE, new Cut(11.8f, 1.7f, 0x4A66A0, LINEN, 0, 0xE4ECFF), new Cut(20, 1.5f, 0x2A3C68, WOOL, 0, 0xE4ECFF));
        cut(God.EOS, new Cut(11.2f, 2.0f, 0xFFD0BC, LINEN, 1, W), null);
        cut(God.PLUTUS, new Cut(11.6f, 1.6f, 0xD8A828, WOOL, 1, W), new Cut(20, 1.6f, 0xA82A3A, WOOL, 1, W));
        cut(God.KRATOS, null, new Cut(15, 1.2f, 0x5A3428, WOOL, 0, 0xFFC4A0));
        cut(God.MUSES, new Cut(11.8f, 1.9f, 0xFFC4DC, LINEN, 1, W), new Cut(18, 1.4f, 0xB84A7E, WOOL, 1, W));
        cut(God.ARISTAEUS, new Cut(8.4f, 1.5f, 0xF4E0B0, LINEN, 0, 0xC8861A), null);
        cut(God.EPIMETHEUS, new Cut(11.2f, 1.4f, 0x6E5A86, LINEN, 0, 0xD0B4F0), null);
        cut(God.ASTRAEUS, new Cut(11.8f, 1.6f, 0x26326E, LINEN, 0, 0xC4DAFF), new Cut(21, 1.6f, 0x1A2250, WOOL, 0, 0xC4DAFF));
        cut(God.KAIROS, new Cut(6.8f, 1.6f, 0x2A9A88, LINEN, 1, W), null);
        cut(God.LIMOS, null, new Cut(14, 1.0f, 0x565034, WOOL, -1, W));
        cut(God.MOMUS, null, new Cut(12, 1.3f, 0xE8B83A, WOOL, 1, 0xD8541E));
        cut(God.HARMONIA, new Cut(11.8f, 1.8f, 0x6ABAC4, LINEN, 1, 0xF6E2FF), new Cut(19, 1.4f, 0xF0DCF4, LINEN, 1, W));
        cut(God.PHEME, new Cut(11.4f, 1.7f, 0xFFF0DC, LINEN, 0, 0x8E7AA8), null);
        cut(God.PERSES, null, new Cut(17, 1.3f, 0x5A1A12, WOOL, 0, 0xFF8A4E));
    }

    private static final int SN = 22, SR = 6, CN = 7, CR = 9;
    private static final Map<Entity, Cloth> ALL = new WeakHashMap<>();

    // the points now, a tick ago, and the way each is going
    private final float[] skirt = new float[SN * SR * 3], skirtO = new float[SN * SR * 3], skirtV = new float[SN * SR * 3];
    private final float[] cape = new float[CN * CR * 3], capeO = new float[CN * CR * 3], capeV = new float[CN * CR * 3];
    /** Where the trunk and the legs were when last drawn: place, turn, and for the legs how far they're bent. */
    private final float[][] body = { { 0, 0, 0, 0, 0, 0, 0 }, { -1.9f, 12, 0, 0, 0, 0, 0 }, { 1.9f, 12, 0, 0, 0, 0, 0 } };
    private boolean fresh = true, robed;
    private float yaw;
    private Object who;
    private int ticked = -1;

    static Wear of(God g) {
        return WORN.computeIfAbsent(g, x -> new Wear(x, SKIRTS.get(x), CAPES.get(x)));
    }

    static Cloth of(Entity e) {
        return ALL.computeIfAbsent(e, x -> new Cloth());
    }

    static void tick(LivingEntity p, Wear w) {
        Cloth c = ALL.get(p);
        if (w != null && c != null && c.ticked != p.tickCount) {
            c.ticked = p.tickCount;
            c.move(w, p);
        }
    }

    // --- the shape it was cut to ------------------------------------------------------------------------------------------------

    private static void rest(Cut c, int i, int r, float[] out) {
        // round the hips, a rounded box widening as it falls
        double a = i * Math.PI * 2 / SN;
        float t = r / (float) (SR - 1), cx = (float) Math.sin(a), cz = (float) Math.cos(a);
        float bx = 4.75f + c.flare * t * 1.5f, bz = 2.75f + c.flare * t * 1.9f, k = (float) Math.pow(Math.pow(Math.abs(cx), 3.2) + Math.pow(Math.abs(cz), 3.2), -1 / 3.2);
        out[0] = cx * k * bx;
        out[1] = 11.2f + c.length * t;
        out[2] = cz * k * bz;
    }

    private static void hung(Cut c, int i, int r, float[] out) {
        float s = i / (float) (CN - 1) * 2 - 1, t = r / (float) (CR - 1);
        out[0] = s * 4.3f * (1 + (c.flare - 1) * t);
        out[1] = 0.2f + c.length * t;
        out[2] = 2.75f + 0.5f * t + 0.35f * (1 - s * s);
    }

    private static final Vector3f V = new Vector3f();

    /** From the trunk's own space into the model's. */
    private static void place(float[] b, float[] p) {
        V.set(p[0], p[1], p[2]).rotateX(b[3]).rotateY(b[4]).rotateZ(b[5]);
        p[0] = V.x + b[0];
        p[1] = V.y + b[1];
        p[2] = V.z + b[2];
    }

    void see(HumanoidModel<?> m, float bendR, float bendL) {
        see(this.body[0], m.body, 0);
        see(this.body[1], m.rightLeg, bendR);
        see(this.body[2], m.leftLeg, bendL);
    }

    private static void see(float[] b, ModelPart p, float bend) {
        b[0] = p.x;
        b[1] = p.y;
        b[2] = p.z;
        b[3] = p.xRot;
        b[4] = p.yRot;
        b[5] = p.zRot;
        b[6] = bend;
    }

    // --- one tick --------------------------------------------------------------------------------------------------------------

    private void move(Wear g, LivingEntity e) {
        if (g.who != this.who) {
            this.who = g.who;
            this.fresh = true;
        }
        this.robed = g.skirt != null;
        System.arraycopy(this.skirt, 0, this.skirtO, 0, this.skirt.length);
        System.arraycopy(this.cape, 0, this.capeO, 0, this.cape.length);
        float turn = Mth.wrapDegrees(e.yBodyRot - this.yaw) * Mth.DEG_TO_RAD, y = e.yBodyRot * Mth.DEG_TO_RAD;
        this.yaw = e.yBodyRot;
        // how the body moved, seen from itself: x to its left... the model looks along -z and hangs head down
        double dx = e.getX() - e.xo, dy = e.getY() - e.yo, dz = e.getZ() - e.zo;
        float f = (float) (-Mth.sin(y) * dx + Mth.cos(y) * dz), s = (float) (Mth.cos(y) * dx + Mth.sin(y) * dz);
        float mx = Mth.clamp(s * 16, -14, 14), my = Mth.clamp((float) -dy * 16, -14, 14), mz = Mth.clamp(-f * 16, -14, 14);
        float gust = Mth.sin(e.tickCount * 0.11f) * 0.05f + Mth.sin(e.tickCount * 0.043f + 1) * 0.06f;
        sheet(g.skirt, this.skirt, this.skirtV, SN, SR, true, mx, my, mz, turn, gust, e.tickCount);
        sheet(g.cape, this.cape, this.capeV, CN, CR, false, mx, my, mz, turn, gust, e.tickCount);
        this.fresh = false;
    }

    private void sheet(Cut c, float[] p, float[] v, int n, int rows, boolean ring, float mx, float my, float mz, float turn, float gust, int time) {
        if (c == null) {
            return;
        }
        float[] q = new float[3];
        float cos = Mth.cos(turn), sin = Mth.sin(turn);
        for (int r = 0; r < rows; r++) {
            float t = r / (float) (rows - 1);
            for (int i = 0; i < n; i++) {
                int k = (r * n + i) * 3;
                if (ring) {
                    rest(c, i, r, q);
                } else {
                    hung(c, i, r, q);
                }
                place(this.body[0], q);
                if (r == 0 || this.fresh) {
                    p[k] = q[0];
                    p[k + 1] = q[1];
                    p[k + 2] = q[2];
                    v[k] = v[k + 1] = v[k + 2] = 0;
                    continue;
                }
                // the body has gone on and turned; the cloth hasn't yet
                float lag = ring ? 0.30f * t : 0.55f * t;
                float x = p[k] - mx * lag, z = p[k + 2] - mz * lag, yy = p[k + 1] - my * lag;
                float rx = x * cos + z * sin, rz = -x * sin + z * cos, l2 = ring ? 0.45f * t : 0.6f * t;
                x += (rx - x) * l2;
                z += (rz - z) * l2;
                // it wants to hang the way it was cut, more so near the top; a cape is freer
                float hold = ring ? 0.34f - 0.20f * t : 0.24f - 0.17f * t;
                float down = ring ? 0.10f : 0.55f;
                v[k] = v[k] * 0.72f + (q[0] - x) * hold + Mth.sin(time * 0.13f + i * 0.9f + r * 0.5f) * 0.05f * t;
                v[k + 1] = v[k + 1] * 0.72f + (q[1] - yy) * hold + down * t * 0.3f;
                v[k + 2] = v[k + 2] * 0.72f + (q[2] - z) * hold + gust * t * 2;
                p[k] = x + Mth.clamp(v[k], -4, 4);
                p[k + 1] = yy + Mth.clamp(v[k + 1], -4, 4);
                p[k + 2] = z + Mth.clamp(v[k + 2], -4, 4);
            }
        }
        // as long as it was cut, never longer; and not through the legs or the back, nor a cape through the skirt
        float len = c.length / (rows - 1);
        boolean under = !ring && this.robed;
        for (int pass = 0; pass < 4; pass++) {
            for (int r = 1; r < rows; r++) {
                for (int i = 0; i < n; i++) {
                    int k = (r * n + i) * 3, u = k - n * 3;
                    fit(p, k, u, len, 1);
                    if (!ring && i > 0) {
                        fit(p, k, k - 3, 8.6f / (n - 1) * (1 + (c.flare - 1) * r / (rows - 1)), 0.5f);
                    }
                    clear(p, k, ring);
                    if (!ring && under) {
                        over(p, k);
                    }
                }
            }
        }
    }

    /** Keep a corner of the cape behind the skirt: further back than whatever of it hangs at this height and side. */
    private void over(float[] p, int k) {
        float x = p[k], y = p[k + 1], z = -99, near = 9;
        for (int i = 0; i < SN; i++) {
            for (int r = 1; r < SR; r++) {
                int b = (r * SN + i) * 3, a = b - SN * 3;
                float y0 = this.skirt[a + 1], y1 = this.skirt[b + 1];
                if (y < Math.min(y0, y1) - 0.4f || y > Math.max(y0, y1) + 0.4f) {
                    continue;
                }
                float t = Mth.clamp((y - y0) / Math.max(0.2f, Math.abs(y1 - y0)), 0, 1), sx = Mth.lerp(t, this.skirt[a], this.skirt[b]), sz = Mth.lerp(t, this.skirt[a + 2], this.skirt[b + 2]), d = Math.abs(sx - x);
                if (sz > this.body[0][2] && d < 2.2f && d - sz * 0.2f < near) {
                    near = d - sz * 0.2f;
                    z = sz;
                }
            }
        }
        if (z > -99 && p[k + 2] < z + 1.35f) {
            p[k + 2] = z + 1.35f;
        }
    }

    /** Bring k to within this far of j. */
    private static void fit(float[] p, int k, int j, float len, float how) {
        float x = p[k] - p[j], y = p[k + 1] - p[j + 1], z = p[k + 2] - p[j + 2], d = Mth.sqrt(x * x + y * y + z * z);
        if (d > 1.0E-4f && (d > len * 1.04f || d < len * 0.9f)) {
            float w = (1 - len / d) * how;
            p[k] -= x * w;
            p[k + 1] -= y * w;
            p[k + 2] -= z * w;
        }
    }

    private void clear(float[] p, int k, boolean ring) {
        for (int l = 1; l <= 2; l++) {
            // into the leg's own space, and out through whichever side of it is nearest
            float[] b = this.body[l];
            V.set(p[k] - b[0], p[k + 1] - b[1], p[k + 2] - b[2]).rotateZ(-b[5]).rotateY(-b[4]).rotateX(-b[3]);
            float bend = 0;
            if (V.y > 6 && Math.abs(b[6]) > 0.05f) {
                bend = b[6];
                V.sub(0, 6, 0).rotateX(-bend);
                V.add(0, 6, 0);
            }
            if (V.y < -1 || V.y > 13) {
                continue;
            }
            float w = 2.75f, ax = Math.abs(V.x), az = Math.abs(V.z);
            if (ax < w && az < w) {
                if (!ring) {
                    V.z = w;
                } else if (w - az < w - ax + 1.2f) {
                    V.z = V.z < 0 ? -w : w;
                } else {
                    V.x = V.x < 0 ? -w : w;
                }
                if (bend != 0) {
                    V.sub(0, 6, 0).rotateX(bend);
                    V.add(0, 6, 0);
                }
                V.rotateX(b[3]).rotateY(b[4]).rotateZ(b[5]);
                p[k] = V.x + b[0];
                p[k + 1] = V.y + b[1];
                p[k + 2] = V.z + b[2];
            }
        }
        if (!ring) {
            // and behind the back
            float[] b = this.body[0];
            V.set(p[k] - b[0], p[k + 1] - b[1], p[k + 2] - b[2]).rotateZ(-b[5]).rotateY(-b[4]).rotateX(-b[3]);
            if (V.y < 12.5f && V.y > -1 && V.z < 2.9f && Math.abs(V.x) < 7) {
                V.z = 2.9f;
                V.rotateX(b[3]).rotateY(b[4]).rotateZ(b[5]);
                p[k] = V.x + b[0];
                p[k + 1] = V.y + b[1];
                p[k + 2] = V.z + b[2];
            }
        }
    }

    // --- drawing ---------------------------------------------------------------------------------------------------------------

    void draw(Wear g, PoseStack poses, VertexConsumer to, int light, float pt) {
        if (this.fresh || g.who != this.who) {
            // never been worn: hang it as it was cut
            this.who = g.who;
            this.robed = g.skirt != null;
            this.fresh = true;
            sheet(g.skirt, this.skirt, this.skirtV, SN, SR, true, 0, 0, 0, 0, 0, 0);
            sheet(g.cape, this.cape, this.capeV, CN, CR, false, 0, 0, 0, 0, 0, 0);
            System.arraycopy(this.skirt, 0, this.skirtO, 0, this.skirt.length);
            System.arraycopy(this.cape, 0, this.capeO, 0, this.cape.length);
            this.fresh = false;
        }
        sheet(g.skirt, this.skirt, this.skirtO, SN, SR, true, poses, to, light, pt);
        sheet(g.cape, this.cape, this.capeO, CN, CR, false, poses, to, light, pt);
    }

    private void sheet(Cut c, float[] p, float[] o, int n, int rows, boolean ring, PoseStack poses, VertexConsumer to, int light, float pt) {
        if (c == null) {
            return;
        }
        // twice as many columns are drawn as are worked out, and the ones between are pushed out or in: folds
        int cols = ring ? n * 2 : n * 2 - 1;
        float[] at = new float[cols * rows * 3], q = new float[3];
        for (int i = 0; i < n; i++) {
            if (ring) {
                rest(c, i, 0, q);
            } else {
                hung(c, i, 0, q);
            }
            place(this.body[0], q);
            float ox = q[0] - Mth.lerp(pt, o[i * 3], p[i * 3]), oy = q[1] - Mth.lerp(pt, o[i * 3 + 1], p[i * 3 + 1]), oz = q[2] - Mth.lerp(pt, o[i * 3 + 2], p[i * 3 + 2]);
            for (int r = 0; r < rows; r++) {
                // the top goes exactly where the body is at this moment, and pulls the rest a little
                float k = 1 - r / (float) (rows - 1);
                int a = (r * n + i) * 3, b = (r * cols + i * 2) * 3;
                at[b] = Mth.lerp(pt, o[a], p[a]) + ox * k;
                at[b + 1] = Mth.lerp(pt, o[a + 1], p[a + 1]) + oy * k;
                at[b + 2] = Mth.lerp(pt, o[a + 2], p[a + 2]) + oz * k;
            }
        }
        float[] nor = new float[at.length];
        for (int r = 0; r < rows; r++) {
            float t = r / (float) (rows - 1), deep = (ring ? 0.20f + 0.62f * t : 0.15f + 0.55f * t) * (c.cell == LINEN ? 1 : 0.85f);
            for (int i = 1; i < cols; i += 2) {
                int b = (r * cols + i) * 3, l = b - 3, m = (r * cols + (i + 1) % cols) * 3;
                float x = (at[l] + at[m]) / 2, y = (at[l + 1] + at[m + 1]) / 2, z = (at[l + 2] + at[m + 2]) / 2, tx = at[m] - at[l], tz = at[m + 2] - at[l + 2], d = Math.max(0.001f, Mth.sqrt(tx * tx + tz * tz));
                at[b] = x - tz / d * deep;
                at[b + 1] = y;
                at[b + 2] = z + tx / d * deep;
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int i = 0; i < cols; i++) {
                int b = (r * cols + i) * 3, l = (r * cols + (ring ? (i + cols - 1) % cols : Math.max(0, i - 1))) * 3, m = (r * cols + (ring ? (i + 1) % cols : Math.min(cols - 1, i + 1))) * 3, u = Math.max(0, r - 1) * cols * 3 + i * 3, w = Math.min(rows - 1, r + 1) * cols * 3 + i * 3;
                float ax = at[m] - at[l], ay = at[m + 1] - at[l + 1], az = at[m + 2] - at[l + 2], bx = at[w] - at[u], by = at[w + 1] - at[u + 1], bz = at[w + 2] - at[u + 2];
                float x = az * by - ay * bz, y = ax * bz - az * bx, z = ay * bx - ax * by, d = Math.max(1.0E-5f, Mth.sqrt(x * x + y * y + z * z));
                nor[b] = -x / d;
                nor[b + 1] = -y / d;
                nor[b + 2] = -z / d;
            }
        }
        Matrix4f m = poses.last().pose();
        Matrix3f k = poses.last().normal();
        int last = ring ? cols : cols - 1;
        float cu = c.cell % 4 * 0.25f, cv = c.cell / 4 * 0.25f;
        float hem = c.trim >= 0 ? Math.min(0.9f, 1.25f / (c.length / (rows - 1))) : 0;
        for (int r = 0; r < rows - 1; r++) {
            for (int i = 0; i < last; i++) {
                int a = (r * cols + i) * 3, b = (r * cols + (i + 1) % cols) * 3, e = ((r + 1) * cols + (i + 1) % cols) * 3, d = ((r + 1) * cols + i) * 3;
                float u0 = cu + 0.004f + (i % 8) / 8f * 0.242f, u1 = u0 + 0.242f / 8, v0 = cv + 0.004f + r / (float) (rows - 1) * 0.242f, v1 = cv + 0.004f + (r + 1) / (float) (rows - 1) * 0.242f;
                float s0 = i % 2 == 0 ? 0.74f : 1, s1 = i % 2 == 0 ? 1 : 0.74f;
                boolean low = r == rows - 2 && hem > 0;
                float cutAt = low ? 1 - hem : 1;
                v(to, m, k, at, nor, a, d, 0, u0, v0, c.colour, s0, light);
                v(to, m, k, at, nor, a, d, cutAt, u0, Mth.lerp(cutAt, v0, v1), c.colour, s0, light);
                v(to, m, k, at, nor, b, e, cutAt, u1, Mth.lerp(cutAt, v0, v1), c.colour, s1, light);
                v(to, m, k, at, nor, b, e, 0, u1, v0, c.colour, s1, light);
                if (low) {
                    // the band along the hem: a part of the trim picture, four patterns to its width
                    float w0 = 0.25f + 0.002f + (i % 8) / 8f * 0.246f, w1 = w0 + 0.246f / 8, z0 = 0.5f + (c.trim + 0.03f) / 16f, z1 = 0.5f + (c.trim + 0.97f) / 16f;
                    v(to, m, k, at, nor, a, d, cutAt, w0, z0, c.tint, s0, light);
                    v(to, m, k, at, nor, a, d, 1.02f, w0, z1, c.tint, s0, light);
                    v(to, m, k, at, nor, b, e, 1.02f, w1, z1, c.tint, s1, light);
                    v(to, m, k, at, nor, b, e, cutAt, w1, z0, c.tint, s1, light);
                }
            }
        }
    }

    private static void v(VertexConsumer to, Matrix4f m, Matrix3f k, float[] p, float[] n, int a, int b, float t, float u, float v, int c, float s, int light) {
        float x = Mth.lerp(t, p[a], p[b]), y = Mth.lerp(t, p[a + 1], p[b + 1]), z = Mth.lerp(t, p[a + 2], p[b + 2]);
        to.vertex(m, x, y, z).color((int) ((c >> 16 & 255) * s), (int) ((c >> 8 & 255) * s), (int) ((c & 255) * s), 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(k, Mth.lerp(t, n[a], n[b]), Mth.lerp(t, n[a + 1], n[b + 1]), Mth.lerp(t, n[a + 2], n[b + 2])).endVertex();
    }
}
