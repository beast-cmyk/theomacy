package com.theomachy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theomachy.Theomachy;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Beast;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the monsters and those who fight beside you. GeckoLib moves the bones; what hangs on them isn't blocks but one skin, every corner of
 * which follows up to four bones, so that shoulders, necks and tails bend instead of hinging.
 */
final class Monsters<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
    private static final Map<String, String[]> BONES = new HashMap<>();
    private static final Matrix4f HERE = new Matrix4f();
    private static final Matrix3f SAME = new Matrix3f();
    private static float[] at = new float[0], nor = new float[0], mats = new float[0];

    private final String name;
    private final ResourceLocation glow;
    private final boolean lit;
    private final float ghost;
    private Map<String, Integer> index;
    private String[] from;
    private int left;

    Monsters(EntityRendererProvider.Context c, String name, float shadow, boolean lit, float ghost) {
        super(c, new Bones<>(name));
        this.name = name;
        this.lit = lit;
        this.ghost = ghost;
        this.shadowRadius = shadow;
        this.glow = new ResourceLocation(Theomachy.ID, "textures/entity/" + name + "_glow.png");
    }

    static void forget() {
        BONES.clear();
    }

    /** Which files each creature is made of, and where it looks. */
    private static final class Bones<T extends LivingEntity & GeoEntity> extends GeoModel<T> {
        private final ResourceLocation model, skin, moves;

        Bones(String name) {
            this.model = new ResourceLocation(Theomachy.ID, "geo/entity/" + name + ".geo.json");
            this.skin = new ResourceLocation(Theomachy.ID, "textures/entity/" + name + ".png");
            this.moves = new ResourceLocation(Theomachy.ID, "animations/entity/" + name + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(T e) {
            return this.model;
        }

        @Override
        public ResourceLocation getTextureResource(T e) {
            return this.skin;
        }

        @Override
        public ResourceLocation getAnimationResource(T e) {
            return this.moves;
        }

        @Override
        public void setCustomAnimations(T e, long id, AnimationState<T> s) {
            EntityModelData d = s.getData(DataTickets.ENTITY_MODEL_DATA);
            if (d == null || e.deathTime > 0) {
                return;
            }
            // it looks at you, on top of whatever else it's doing
            float yaw = Mth.clamp(Mth.wrapDegrees(d.netHeadYaw()), -55, 55) * Mth.DEG_TO_RAD, pitch = Mth.clamp(d.headPitch(), -35, 35) * Mth.DEG_TO_RAD;
            for (String b : new String[] { "neck", "head", "neckM", "headM", "neckL", "neckR", "n1A", "n3A", "n1B", "n3B", "n1C", "n3C" }) {
                CoreGeoBone o = getAnimationProcessor().getBone(b);
                if (o != null) {
                    o.setRotX(o.getRotX() + pitch * 0.45f);
                    o.setRotY(o.getRotY() + yaw * 0.45f);
                }
            }
        }
    }

    private String[] bones() {
        return BONES.computeIfAbsent(this.name, n -> {
            ResourceLocation f = new ResourceLocation(Theomachy.ID, "mesh/" + n + ".bones.json");
            try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(f)) {
                JsonArray a = JsonParser.parseReader(r).getAsJsonArray();
                String[] o = new String[a.size()];
                for (int i = 0; i < o.length; i++) {
                    o[i] = a.get(i).getAsString();
                }
                return o;
            } catch (IOException e) {
                Theomachy.LOG.error("Couldn't read the bones {}", f, e);
                return new String[0];
            }
        });
    }

    @Override
    public void render(T e, float yaw, float pt, PoseStack poses, MultiBufferSource to, int light) {
        float k = Smalls.size(e, pt);
        poses.pushPose();
        poses.scale(k, Smalls.thin(e) ? 1 : k, k);
        super.render(e, yaw, pt, poses, to, light);
        poses.popPose();
    }

    @Override
    protected float getDeathMaxRotation(T e) {
        // it falls by itself
        return 0;
    }

    @Override
    public RenderType getRenderType(T e, ResourceLocation skin, MultiBufferSource to, float pt) {
        return this.ghost < 1 ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin);
    }

    @Override
    public void preRender(PoseStack poses, T e, BakedGeoModel model, MultiBufferSource to, VertexConsumer vc, boolean again, float pt, int light, int overlay, float r, float g, float b, float a) {
        super.preRender(poses, e, model, to, vc, again, pt, light, overlay, r, g, b, a);
        this.left = model.topLevelBones().size();
        String[] all = bones();
        if (this.index == null || this.from != all) {
            this.from = all;
            this.index = new HashMap<>();
            for (int i = 0; i < all.length; i++) {
                this.index.put(all[i], i);
            }
        }
        if (mats.length < all.length * 12) {
            mats = new float[all.length * 12];
        }
    }

    @Override
    public void renderRecursively(PoseStack poses, T e, GeoBone bone, RenderType type, MultiBufferSource to, VertexConsumer vc, boolean again, float pt, int light, int overlay, float r, float g, float b, float a) {
        poses.pushPose();
        RenderUtils.prepMatrixForBone(poses, bone);
        Integer i = this.index.get(bone.getName());
        if (i != null) {
            Matrix4f m = poses.last().pose();
            int k = i * 12;
            float[] o = mats;
            o[k] = m.m00();
            o[k + 1] = m.m10();
            o[k + 2] = m.m20();
            o[k + 3] = m.m30();
            o[k + 4] = m.m01();
            o[k + 5] = m.m11();
            o[k + 6] = m.m21();
            o[k + 7] = m.m31();
            o[k + 8] = m.m02();
            o[k + 9] = m.m12();
            o[k + 10] = m.m22();
            o[k + 11] = m.m32();
        }
        for (GeoBone c : bone.getChildBones()) {
            renderRecursively(poses, e, c, type, to, vc, again, pt, light, overlay, r, g, b, a);
        }
        poses.popPose();
        if (bone.getParent() == null && --this.left == 0) {
            skin(e, to, vc, light, overlay);
        }
    }

    private void skin(T e, MultiBufferSource to, VertexConsumer vc, int light, int overlay) {
        Shape s = Shape.get(this.name);
        float a = this.ghost;
        if (a < 1) {
            light = LightTexture.FULL_BRIGHT;
            // they come and go like smoke
            a *= Math.min(1, (e.tickCount + 1) / 12f) * (0.92f + 0.08f * Mth.sin(e.tickCount * 0.2f + e.getId()));
        }
        for (Shape.Part p : s.group("skin")) {
            bend(p);
            p.draw(at, nor, HERE, SAME, vc, light, overlay, 1, 1, 1, a);
            if (this.lit && e.deathTime < 30) {
                p.draw(at, nor, HERE, SAME, to.getBuffer(RenderType.eyes(this.glow)), LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
            }
        }
        java.util.List<Shape.Part> gear = s.group("gear");
        if (!gear.isEmpty()) {
            VertexConsumer g = to.getBuffer(a < 1 ? RenderType.entityTranslucent(Costume.THINGS) : RenderType.entityCutoutNoCull(Costume.THINGS));
            for (Shape.Part p : gear) {
                bend(p);
                p.draw(at, nor, HERE, SAME, g, light, overlay, 1, 1, 1, a);
            }
        }
    }

    /** Put every corner where its bones have taken it. */
    private static void bend(Shape.Part p) {
        if (at.length < p.n * 3) {
            at = new float[p.n * 3];
            nor = new float[p.n * 3];
        }
        float[] o = mats;
        for (int v = 0; v < p.n; v++) {
            float a = 0, b = 0, c = 0, d = 0, f = 0, g = 0, h = 0, i = 0, j = 0, k = 0, l = 0, m = 0;
            for (int q = v * 4; q < v * 4 + 4; q++) {
                int w = p.weight[q] & 255;
                if (w == 0) {
                    continue;
                }
                float t = w / 255f;
                int z = (p.bone[q] & 255) * 12;
                a += o[z] * t;
                b += o[z + 1] * t;
                c += o[z + 2] * t;
                d += o[z + 3] * t;
                f += o[z + 4] * t;
                g += o[z + 5] * t;
                h += o[z + 6] * t;
                i += o[z + 7] * t;
                j += o[z + 8] * t;
                k += o[z + 9] * t;
                l += o[z + 10] * t;
                m += o[z + 11] * t;
            }
            int u = v * 3;
            float x = p.pos[u], y = p.pos[u + 1], z = p.pos[u + 2];
            at[u] = a * x + b * y + c * z + d;
            at[u + 1] = f * x + g * y + h * z + i;
            at[u + 2] = j * x + k * y + l * z + m;
            x = p.nor[u];
            y = p.nor[u + 1];
            z = p.nor[u + 2];
            float nx = a * x + b * y + c * z, ny = f * x + g * y + h * z, nz = j * x + k * y + l * z, n = 1 / Math.max(1.0E-4f, (float) Math.sqrt(nx * nx + ny * ny + nz * nz));
            nor[u] = nx * n;
            nor[u + 1] = ny * n;
            nor[u + 2] = nz * n;
        }
    }

    static EntityRendererProvider<Beast> of(Beast.Kind k) {
        boolean lit = glows(k.id());
        return c -> new Monsters<>(c, k.id(), Math.min(6, k.wide * 0.62f), lit, 1);
    }

    static EntityRendererProvider<Ally> of(Ally.Kind k) {
        boolean lit = glows(k.id());
        return c -> new Monsters<>(c, k.id(), k.wide * 0.6f, lit, k == Ally.Kind.SHADE ? 0.62f : k == Ally.Kind.HOPLITE ? 0.86f : k == Ally.Kind.WOLF ? 0.8f : 1);
    }

    private static boolean glows(String name) {
        return !name.equals("cyclops");
    }
}
