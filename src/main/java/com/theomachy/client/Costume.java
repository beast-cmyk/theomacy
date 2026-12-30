package com.theomachy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.theomachy.Theomachy;
import com.theomachy.god.God;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.core.util.Pair;
import dev.kosmx.playerAnim.impl.IAnimatedPlayer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Map;

/**
 * What a god wears, over the player's own skin: crowns and helmets, robes, armour, sandals, and what they hold. It's kept as if it
 * were a hand-held thing, because those are the only layers Player Animator lets through when it shows your own arms to you.
 */
public final class Costume extends PlayerItemInHandLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation THINGS = new ResourceLocation(Theomachy.ID, "textures/entity/things.png");
    private static final String[] BONES = { "head", "body", "right_arm", "left_arm", "right_leg", "left_leg" }, ANIM = { "head", "torso", "rightArm", "leftArm", "rightLeg", "leftLeg" };
    private static Boolean bendy;

    public Costume(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> on, ItemInHandRenderer hands) {
        super(on, hands);
    }

    /** What's in each hand: name, how big, and how it's held (0 a staff, 1 something short, 2 a bow, 3 a shield, 4 kept upright). */
    private record Held(String name, float size, int how) {
    }

    private static Held main(God g) {
        return switch (g) {
            case ZEUS -> new Held("thunderbolt", 0.62f, 1);
            case POSEIDON -> new Held("trident", 0.95f, 0);
            case HADES -> new Held("bident", 0.92f, 0);
            case HERA -> new Held("sceptre", 0.9f, 0);
            case DEMETER -> new Held("scythe", 0.85f, 0);
            case ATHENA -> new Held("spear", 0.85f, 0);
            case ARES -> new Held("sword", 0.72f, 1);
            case HEPHAESTUS -> new Held("hammer", 0.82f, 1);
            case HERMES -> new Held("caduceus", 0.8f, 1);
            case DIONYSUS -> new Held("thyrsus", 0.9f, 0);
            case HESTIA -> new Held("torch", 0.75f, 1);
            case NYX -> new Held("moonstaff", 0.92f, 0);
            case CHRONOS -> new Held("timestaff", 0.92f, 0);
            case HECATE -> new Held("witchtorch", 0.75f, 1);
            case THANATOS -> new Held("reaper", 0.88f, 0);
            case GAIA -> new Held("rootstaff", 0.92f, 0);
            case OURANOS -> new Held("starstaff", 0.92f, 0);
            case HELIOS -> new Held("sunspear", 0.86f, 0);
            case PERSEPHONE -> new Held("flowerstaff", 0.92f, 0);
            case NIKE -> new Held("palm", 0.9f, 0);
            case NEMESIS -> new Held("sword", 0.7f, 1);
            case HYPNOS -> new Held("poppywand", 0.85f, 1);
            case PAN -> new Held("crook", 0.92f, 0);
            case SELENE -> new Held("crescentblade", 0.8f, 1);
            case BOREAS -> new Held("icestaff", 0.92f, 0);
            case IRIS -> new Held("herald", 0.9f, 0);
            case KRONOS -> new Held("sickle", 0.95f, 1);
            case PROMETHEUS -> new Held("brand", 0.95f, 0);
            case HYPERION -> new Held("lightspear", 0.9f, 0);
            case OCEANUS -> new Held("seastaff", 0.95f, 0);
            case HERACLES -> new Held("club", 0.9f, 1);
            case FURIES -> new Held("scourge", 0.95f, 1);
            case FATES -> new Held("spindle", 0.9f, 1);
            case PHOBOS -> new Held("spear", 0.88f, 0);
            case EREBUS -> new Held("darkstaff", 0.95f, 0);
            case TRITON -> new Held("shelltrident", 0.92f, 0);
            case MORPHEUS -> new Held("dreamstaff", 0.92f, 0);
            case CHARON -> new Held("oar", 0.95f, 0);
            case STYX -> new Held("jug", 0.9f, 4);
            case ASCLEPIUS -> new Held("snakestaff", 0.92f, 0);
            case PROTEUS -> new Held("sealstaff", 0.92f, 0);
            case ANANKE -> new Held("bobbin", 0.85f, 1);
            case GERAS -> new Held("oldstick", 0.92f, 0);
            case CIRCE -> new Held("wand", 0.85f, 1);
            case ENYO -> new Held("sword", 0.76f, 1);
            case THEMIS -> new Held("sword", 0.74f, 1);
            case MNEMOSYNE -> new Held("shard", 0.62f, 1);
            case PLUTUS -> new Held("goldstaff", 0.92f, 0);
            case KRATOS -> new Held("maul", 0.9f, 1);
            case MUSES -> new Held("aulos", 0.9f, 1);
            case ARISTAEUS -> new Held("crookcomb", 0.92f, 0);
            case ASTRAEUS -> new Held("armillary", 0.92f, 0);
            case KAIROS -> new Held("razor", 0.85f, 1);
            case LIMOS -> new Held("bonestaff", 0.95f, 0);
            case MOMUS -> new Held("marotte", 0.95f, 1);
            case PHEME -> new Held("salpinx", 0.62f, 1);
            case PERSES -> new Held("flail", 0.9f, 1);
            default -> null;
        };
    }

    private static Held off(God g) {
        return switch (g) {
            case APOLLO, ARTEMIS, EROS -> new Held("bow", 0.85f, 2);
            case NIKE -> new Held("shield", 0.7f, 3);
            case NEMESIS -> new Held("balance", 0.9f, 4);
            case ERIS -> new Held("discord", 0.9f, 4);
            case TYCHE -> new Held("plenty", 0.95f, 4);
            case FATES -> new Held("handshears", 0.9f, 1);
            case FURIES -> new Held("torch", 0.72f, 1);
            case PHOBOS -> new Held("fearshield", 0.8f, 3);
            case CHARON -> new Held("handlamp", 0.9f, 4);
            case WINDS -> new Held("windhorn", 0.95f, 4);
            case CIRCE -> new Held("cup", 0.95f, 4);
            case ENYO -> new Held("wartorch", 0.8f, 1);
            case THEMIS -> new Held("balance", 0.9f, 4);
            case MNEMOSYNE -> new Held("scroll", 0.8f, 4);
            case EOS -> new Held("ewer", 0.95f, 4);
            case PLUTUS -> new Held("purse", 0.9f, 4);
            case KRATOS -> new Held("shackles", 0.85f, 4);
            case MUSES -> new Held("facestick", 0.95f, 4);
            case ARISTAEUS -> new Held("comb", 0.95f, 4);
            case EPIMETHEUS -> new Held("smalljar", 0.8f, 4);
            case KAIROS -> new Held("balance", 0.8f, 4);
            case LIMOS -> new Held("bowl", 0.95f, 4);
            case HARMONIA -> new Held("goldlyre", 0.9f, 4);
            case ATHENA, ARES -> new Held("shield", 0.82f, 3);
            case DIONYSUS -> new Held("cup", 0.95f, 4);
            case HECATE -> new Held("witchtorch", 0.75f, 1);
            default -> null;
        };
    }

    private static boolean bendy() {
        if (bendy == null) {
            bendy = ModList.get().isLoaded("bendylib");
        }
        return bendy;
    }

    static float bend(AbstractClientPlayer p, int part) {
        if (!bendy() || !(p instanceof IAnimatedPlayer a) || !a.playerAnimator_getAnimation().isActive()) {
            return 0;
        }
        Pair<Float, Float> b = a.playerAnimator_getAnimation().getBend(ANIM[part]);
        return b == null ? 0 : b.getRight();
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource to, int light, AbstractClientPlayer p, float swing, float much, float pt, float age, float yaw, float pitch) {
        God g = ClientGods.god(p);
        if (g == null || p.isInvisible() || p.isSpectator()) {
            return;
        }
        boolean first = FirstPersonMode.isFirstPersonPass();
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        float[] bends = { 0, 0, bend(p, 2), bend(p, 3), bend(p, 4), bend(p, 5) };
        draw(g, m, bends, poses, to, light, first ? 0b001100 : 0b111111);
        if (!first) {
            Cloth c = Cloth.of(p);
            c.see(m, bends[4], bends[5]);
            poses.pushPose();
            poses.scale(1 / 16f, 1 / 16f, 1 / 16f);
            c.draw(Cloth.of(g), poses, to.getBuffer(RenderType.entityCutoutNoCull(THINGS)), light, pt);
            poses.popPose();
        }
        String clip = PlayerClips.playing(p);
        float act = Math.max(PlayerClips.acting(p, pt), PlayerClips.soaring(p) ? 1 : 0);
        act = Math.max(act, p.getAttackAnim(pt) > 0 ? 0.8f : 0);
        Held a = main(g), b = off(g);
        boolean right = p.getMainArm() == HumanoidArm.RIGHT;
        if (a != null && p.getItemInHand(InteractionHand.MAIN_HAND).isEmpty() && !PlayerClips.thrown(p) && !busy(clip, a)) {
            hold(a, right ? m.rightArm : m.leftArm, right, right ? bends[2] : bends[3], act, poses, to, light);
        }
        if (clip.equals("lyre") && g == God.APOLLO) {
            b = new Held("lyre", 1.15f, 4);
        }
        if (clip.equals("pipes")) {
            b = new Held("pipes", 1.2f, 4);
        }
        if (b != null && p.getItemInHand(InteractionHand.OFF_HAND).isEmpty()) {
            hold(b, right ? m.leftArm : m.rightArm, !right, right ? bends[3] : bends[2], act, poses, to, light);
        }
    }

    /** Whether both hands are wanted for this. */
    private static boolean busy(String clip, Held h) {
        return switch (clip) {
            case "clap", "beam", "beam_in", "lyre", "pipes", "bear", "crush" -> true;
            case "pound" -> !h.name.equals("hammer");
            default -> false;
        };
    }

    // --- drawing ---------------------------------------------------------------------------------------------------------------

    static ModelPart bone(HumanoidModel<?> m, int i) {
        return switch (i) {
            case 0 -> m.head;
            case 1 -> m.body;
            case 2 -> m.rightArm;
            case 3 -> m.leftArm;
            case 4 -> m.rightLeg;
            default -> m.leftLeg;
        };
    }

    /** Everything stiff: which is a bit for each part of the body. */
    static void draw(God g, HumanoidModel<?> m, float[] bends, PoseStack poses, MultiBufferSource to, int light, int which) {
        VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(THINGS));
        Map<String, java.util.List<Shape.Part>> all = Shape.get("costumes").groups();
        for (int i = 0; i < 6; i++) {
            java.util.List<Shape.Part> l = (which >> i & 1) == 0 ? null : all.get(g.id() + "/" + BONES[i]);
            if (l == null) {
                continue;
            }
            poses.pushPose();
            bone(m, i).translateAndRotate(poses);
            poses.scale(1 / 16f, 1 / 16f, 1 / 16f);
            for (Shape.Part p : l) {
                draw(p, i >= 2 ? bends[i] : 0, i < 4 ? 4 : 6, poses.last().pose(), poses.last().normal(), vc, light, 1);
            }
            poses.popPose();
        }
    }

    private static float[] tp = new float[0], tn = new float[0];

    /** One piece, bent where the limb under it bends. */
    private static void draw(Shape.Part p, float bend, float joint, Matrix4f m, Matrix3f k, VertexConsumer vc, int light, float dim) {
        if (Math.abs(bend) < 0.01f) {
            p.draw(p.pos, p.nor, m, k, vc, light, OverlayTexture.NO_OVERLAY, dim, dim, dim, 1);
            return;
        }
        if (tp.length < p.pos.length) {
            tp = new float[p.pos.length * 2];
            tn = new float[p.pos.length * 2];
        }
        for (int i = 0; i < p.n * 3; i += 3) {
            float y = p.pos[i + 1] - joint, z = p.pos[i + 2], t = Mth.clamp((y + 1.6f) / 3.2f, 0, 1);
            t = t * t * (3 - 2 * t) * bend;
            float c = Mth.cos(t), s = Mth.sin(t);
            tp[i] = p.pos[i];
            tp[i + 1] = joint + y * c - z * s;
            tp[i + 2] = y * s + z * c;
            tn[i] = p.nor[i];
            tn[i + 1] = p.nor[i + 1] * c - p.nor[i + 2] * s;
            tn[i + 2] = p.nor[i + 1] * s + p.nor[i + 2] * c;
        }
        p.draw(tp, tn, m, k, vc, light, OverlayTexture.NO_OVERLAY, dim, dim, dim, 1);
    }

    private static final Quaternionf UP = new Quaternionf().rotationX(Mth.PI);

    static void hold(Held h, ModelPart arm, boolean right, float bend, float act, PoseStack poses, MultiBufferSource to, int light) {
        poses.pushPose();
        arm.translateAndRotate(poses);
        poses.translate(right ? -1 / 16f : 1 / 16f, 4 / 16f, 0);
        poses.mulPose(new Quaternionf().rotationX(bend));
        poses.translate(0, (h.how == 3 ? 2.2f : 5.4f) / 16f, h.how == 3 ? 0 : -0.6f / 16f);
        // which way is up, from here
        Quaternionf level = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).mul(new Quaternionf().rotationX(bend)).conjugate();
        Quaternionf q;
        float lift = 0;
        switch (h.how) {
            case 0 -> {
                q = new Quaternionf(level).mul(new Quaternionf().rotationX(Mth.PI - 0.06f)).slerp(new Quaternionf().rotationX(-1.75f), act);
                lift = 0.38f * (1 - act);
            }
            case 1 -> {
                q = new Quaternionf().rotationX(-1.45f).slerp(new Quaternionf().rotationX(-1.85f), act);
                lift = h.name.equals("thunderbolt") ? 0 : 0.12f;
            }
            case 2 -> q = new Quaternionf().rotationZ(Mth.PI).slerp(new Quaternionf().rotationX(-Mth.HALF_PI).rotateY(Mth.PI), act);
            case 3 -> {
                q = new Quaternionf().rotationY(right ? -Mth.HALF_PI : Mth.HALF_PI).rotateZ(Mth.PI);
                poses.translate(right ? -0.2f : 0.2f, 0, 0);
            }
            default -> q = new Quaternionf(level).mul(UP);
        }
        poses.mulPose(q);
        poses.scale(h.size, h.size, h.size);
        poses.translate(0, lift, h.how == 2 ? 0.26f : 0);
        java.util.List<Shape.Part> l = Shape.get("things").groups().get(h.name);
        if (l != null) {
            boolean lit = h.name.equals("thunderbolt");
            VertexConsumer vc = to.getBuffer(RenderType.entityCutoutNoCull(THINGS));
            for (Shape.Part p : l) {
                p.draw(poses.last(), vc, lit ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            }
        }
        poses.popPose();
    }

    /** What a statue holds. */
    static void arm(God g, HumanoidModel<?> m, PoseStack poses, MultiBufferSource to, int light) {
        Held a = main(g), b = off(g);
        if (a != null) {
            hold(a, m.rightArm, true, 0, 0, poses, to, light);
        }
        if (b != null) {
            hold(b, m.leftArm, false, 0, 0, poses, to, light);
        }
    }

    /** Your own arm, when it's all you see of yourself. */
    static void firstPerson(AbstractClientPlayer p, PoseStack poses, MultiBufferSource to, int light, boolean right, HumanoidModel<?> m) {
        God g = ClientGods.god(p);
        if (g == null || p.isInvisible()) {
            return;
        }
        ModelPart a = right ? m.rightArm : m.leftArm;
        float x = a.x, y = a.y, z = a.z, xr = a.xRot, yr = a.yRot, zr = a.zRot;
        a.setPos(right ? -5 : 5, 2, 0);
        a.setRotation(0, 0, right ? 0.05f : -0.05f);
        draw(g, m, new float[6], poses, to, light, right ? 0b000100 : 0b001000);
        Held h = main(g);
        boolean main = (p.getMainArm() == HumanoidArm.RIGHT) == right;
        if (main && h != null && p.getItemInHand(InteractionHand.MAIN_HAND).isEmpty() && !PlayerClips.thrown(p)) {
            hold(h, a, right, 0, 1, poses, to, light);
        }
        a.setPos(x, y, z);
        a.setRotation(xr, yr, zr);
    }
}
