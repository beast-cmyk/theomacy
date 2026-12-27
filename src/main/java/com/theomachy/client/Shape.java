package com.theomachy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theomachy.Theomachy;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** A model kept in the mod's own small format: named parts made of four-cornered faces, some of them bound to bones. */
public final class Shape {
    public static final class Part {
        public final String name;
        public final int n, faces;
        /** What colour it's given, and, for polished metal, which picture of a shining ball it takes its light from (or -1). */
        public final int tint, shine;
        /** x y z of each corner, then its normal, then its place in the picture. */
        public final float[] pos, nor, uv;
        /** How much light gets to each corner: less in folds and hollows. */
        public final float[] shade;
        /** Four bones for each corner and how much each has to say, or null. */
        public final byte[] bone, weight;
        public final int[] face;

        Part(String name, int n, int faces, boolean skin, int tint, int shine) {
            this.name = name;
            this.n = n;
            this.faces = faces;
            this.tint = tint;
            this.shine = shine;
            this.pos = new float[n * 3];
            this.nor = new float[n * 3];
            this.uv = new float[n * 2];
            this.shade = new float[n];
            this.bone = skin ? new byte[n * 4] : null;
            this.weight = skin ? new byte[n * 4] : null;
            this.face = new int[faces * 4];
        }

        /** Draw it where it is, as it is. */
        public void draw(PoseStack.Pose at, VertexConsumer to, int light, int overlay, float r, float g, float b, float a) {
            Matrix4f m = at.pose();
            Matrix3f k = at.normal();
            draw(this.pos, this.nor, m, k, to, light, overlay, r, g, b, a);
        }

        /** The same, with its corners somewhere else for now. */
        public void draw(float[] p, float[] o, Matrix4f m, Matrix3f k, VertexConsumer to, int light, int overlay, float r, float g, float b, float a) {
            r *= (this.tint >> 16 & 255) / 255f;
            g *= (this.tint >> 8 & 255) / 255f;
            b *= (this.tint & 255) / 255f;
            for (int f = 0; f < this.face.length; f++) {
                int c = this.face[f], i = c * 3, j = c * 2;
                float x = p[i], y = p[i + 1], z = p[i + 2], nx = o[i], ny = o[i + 1], nz = o[i + 2], d = this.shade[c];
                float qx = k.m00() * nx + k.m10() * ny + k.m20() * nz, qy = k.m01() * nx + k.m11() * ny + k.m21() * nz, qz = k.m02() * nx + k.m12() * ny + k.m22() * nz;
                float u = this.uv[j], v = this.uv[j + 1];
                if (this.shine >= 0) {
                    // the way it faces, as seen from here, says what it would be reflecting
                    float l = 0.118f / Math.max(0.001f, (float) Math.sqrt(qx * qx + qy * qy + qz * qz));
                    u = this.shine % 4 * 0.25f + 0.125f + qx * l;
                    v = this.shine / 4 * 0.25f + 0.125f - qy * l;
                }
                to.vertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(), r * d, g * d, b * d, a, u, v, overlay, light, qx, qy, qz);
            }
        }
    }

    private static final Map<String, Shape> ALL = new HashMap<>();
    private static final Shape NOTHING = new Shape();
    private final Map<String, java.util.List<Part>> parts = new LinkedHashMap<>();

    public static void forget() {
        ALL.clear();
    }

    public static Shape get(String name) {
        return ALL.computeIfAbsent(name, n -> {
            ResourceLocation at = new ResourceLocation(Theomachy.ID, "mesh/" + n + ".mesh");
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(at), 1 << 16))) {
                return read(in);
            } catch (IOException e) {
                Theomachy.LOG.error("Couldn't read the model {}", at, e);
                return NOTHING;
            }
        });
    }

    /** The pieces that make up each named thing: one for each stuff it's made of. */
    public Map<String, java.util.List<Part>> groups() {
        return this.parts;
    }

    public java.util.List<Part> group(String name) {
        return this.parts.getOrDefault(name, java.util.List.of());
    }

    static Shape read(DataInputStream in) throws IOException {
        if (in.readInt() != 0x544D5348) {
            throw new IOException("not a model");
        }
        Shape s = new Shape();
        int parts = in.readUnsignedShort();
        for (int i = 0; i < parts; i++) {
            byte[] name = new byte[in.readUnsignedByte()];
            in.readFully(name);
            boolean skin = in.readUnsignedByte() == 1;
            int tint = in.readInt(), shine = in.readByte();
            int n = in.readInt(), q = in.readInt();
            float[] lo = new float[3], big = new float[3];
            for (int k = 0; k < 3; k++) {
                lo[k] = in.readFloat();
            }
            for (int k = 0; k < 3; k++) {
                big[k] = in.readFloat();
            }
            Part p = new Part(new String(name, java.nio.charset.StandardCharsets.US_ASCII), n, q, skin, tint, shine);
            for (int v = 0; v < n; v++) {
                for (int k = 0; k < 3; k++) {
                    p.pos[v * 3 + k] = lo[k] + in.readUnsignedShort() / 65535f * big[k];
                }
                for (int k = 0; k < 3; k++) {
                    p.nor[v * 3 + k] = in.readByte() / 127f;
                }
                p.shade[v] = in.readUnsignedByte() / 255f;
                // how many times round the picture, up to four
                p.uv[v * 2] = in.readUnsignedShort() / 16384f;
                p.uv[v * 2 + 1] = in.readUnsignedShort() / 16384f;
                if (skin) {
                    in.readFully(p.bone, v * 4, 4);
                    in.readFully(p.weight, v * 4, 4);
                }
            }
            boolean wide = n > 65535;
            for (int f = 0; f < q * 4; f++) {
                p.face[f] = wide ? in.readInt() : in.readUnsignedShort();
            }
            s.parts.computeIfAbsent(p.name, k -> new java.util.ArrayList<>()).add(p);
        }
        return s;
    }
}
