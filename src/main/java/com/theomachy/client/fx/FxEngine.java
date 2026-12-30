package com.theomachy.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.theomachy.Theomachy;
import com.theomachy.net.FxMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Everything that can be seen of the powers: what's going on now, the bits in the air, and what it does to the sky, the camera and the screen. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
public final class FxEngine {
    private static final int MOST = 7000;
    private static final List<Live> ALL = new ArrayList<>();
    private static final ArrayList<Bit> BITS = new ArrayList<>();
    private static final Pen PEN = new Pen();
    private static ClientLevel level;

    // how hard the ground shakes, and from where; how bright the screen is; what colour the sky is
    private static final List<float[]> SHAKES = new ArrayList<>();
    private static float flash, flashO;
    private static int flashColour, flashLeft, flashLife;
    private static float flashTop, sky, skyO, skyTo;
    private static int skyLeft;
    private static float skyR, skyG, skyB;

    static void add(Bit b) {
        if (BITS.size() < MOST) {
            BITS.add(b);
        }
    }

    static float lit(ClientLevel l, double x, double y, double z) {
        int k = LevelRenderer.getLightColor(l, BlockPos.containing(x, y, z));
        float b = LightTexture.block(k) / 15f, s = LightTexture.sky(k) / 15f * (l.getSkyDarken(1) * 0.9f + 0.1f);
        return 0.14f + 0.86f * Math.max(b * 0.9f, s);
    }

    /** Something has happened. */
    public static void show(FxMsg m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        double far = mc.player.position().distanceTo(m.a());
        switch (m.kind()) {
            case SHAKE -> {
                float near = (float) Math.max(0, 1 - far / Math.max(1, m.b().x));
                if (near > 0) {
                    SHAKES.add(new float[] { m.size() * near * near, m.life(), m.life() });
                }
                return;
            }
            case FLASH -> {
                float near = (float) Math.max(0, 1 - far / Math.max(1, m.b().x));
                if (m.size() * near > flash) {
                    flashTop = Math.min(1, m.size() * near * 0.8f);
                    flash = flashO = flashTop;
                    flashColour = m.c1();
                    flashLeft = flashLife = Math.max(1, m.life());
                }
                return;
            }
            case SKY -> {
                skyTo = m.size();
                skyLeft = m.life();
                skyR = (m.c1() >> 16 & 255) / 255f;
                skyG = (m.c1() >> 8 & 255) / 255f;
                skyB = (m.c1() & 255) / 255f;
                return;
            }
            default -> {
            }
        }
        Live l = make(m, mc.level);
        ALL.add(l);
        l.start();
    }

    private static Live make(FxMsg m, ClientLevel l) {
        return switch (m.kind()) {
            case BOLT -> new Forces.Bolt(m, l);
            case SHOCK -> new Forces.Shock(m, l);
            case RIPPLE -> new Forces.Ripple(m, l);
            case DEBRIS -> new Forces.Debris(m, l);
            case BLAST -> new Forces.Blast(m, l);
            case WAVE -> new Forces.Wave(m, l);
            case VORTEX -> new Forces.Vortex(m, l);
            case BEAM -> new Forces.Beam(m, l);
            case SUN -> new Forces.Sun(m, l);
            case PILLAR -> new Forces.Pillar(m, l);
            case CRACK -> new Forces.Crack(m, l);
            case SLASH -> new Forces.Slash(m, l);
            case PROP -> new Things.Prop(m, l);
            case AURA -> new Things.Aura(m, l);
            case ROOTS -> new Things.Roots(m, l);
            case CHAINS -> new Things.Chains(m, l);
            case SPIKES -> new Things.Spikes(m, l);
            case RAIN -> new Things.Rain(m, l);
            case ORB -> new Things.Orb(m, l);
            case DOME -> new Things.Dome(m, l);
            case GHOST -> new Things.Ghost(m, l);
            case SEAL -> m.x() == 5 ? new Marvels.Eclipse(m, l) : new Wonders.Seal(m, l);
            case VOID -> new Wonders.Hole(m, l);
            case NIGHT -> new Wonders.Night(m, l);
            case TORNADO -> new Wonders.Tornado(m, l);
            case SERPENT -> new Wonders.Serpent(m, l);
            case CHARIOT -> new Wonders.Chariot(m, l);
            case STARS -> new Wonders.Seven(m, l);
            case FLOWER -> new Marvels.Flower(m, l);
            case LANCE -> new Marvels.Lance(m, l);
            case RAINBOW -> new Marvels.Rainbow(m, l);
            case FLOOD -> new Marvels.Flood(m, l);
            case NOVA -> new Marvels.Nova(m, l);
            case SNOW -> new Marvels.Snow(m, l);
            case WINGS -> new Marvels.Wings(m, l);
            case SCALES -> new Marvels.Scales(m, l);
            case FORTUNE -> new Marvels.Fortune(m, l);
            case HERD -> new Marvels.Herd(m, l);
            case BUBBLE -> new Marvels.Bubble(m, l);
            case THREAD -> new Legends.Thread(m, l);
            case LEAP -> new Legends.Leap(m, l);
            case FIN -> new Legends.Fin(m, l);
            case SHEARS -> new Legends.Shears(m, l);
            case FACE -> new Legends.Face(m, l);
            case RIVER -> new Legends.River(m, l);
            case FRONT -> new Legends.Front(m, l);
            case UMBRA -> new Legends.Umbra(m, l);
            case SPOKES -> new Legends.Spokes(m, l);
            case SONIC -> new Legends.Sonic(m, l);
            case SURF -> new Legends.Surf(m, l);
            case DOOR -> new Legends.Door(m, l);
            case TINY -> new Legends.Tiny(m, l);
            case ROAD -> new Legends.Road(m, l);
            case FORM -> new Elders.Form(m, l);
            case PACK -> new Elders.Pack(m, l);
            case GILD -> new Elders.Gild(m, l);
            case BLOAT -> new Elders.Bloat(m, l);
            case SPINDLE -> new Elders.Spindle(m, l);
            case HOOP -> new Elders.Hoop(m, l);
            case CAULDRON -> new Elders.Cauldron(m, l);
            case FINGERS -> new Elders.Fingers(m, l);
            case GATES -> new Elders.Gates(m, l);
            case DAWN -> new Elders.Dawn(m, l);
            case DEW -> new Elders.Dew(m, l);
            case COINS -> new Elders.Coins(m, l);
            case ENGINE -> new Elders.Engine(m, l);
            case CLAP -> new Elders.Clap(m, l);
            case MIRRORS -> new Elders.Mirrors(m, l);
            case CLEFT -> new Elders.Cleft(m, l);
            case SWARM -> new Forgotten.Swarm(m, l);
            case CHORUS -> new Forgotten.Chorus(m, l);
            case HONEY -> new Forgotten.Honey(m, l);
            case DOGS -> new Forgotten.Dogs(m, l);
            case QUEEN -> new Forgotten.Queen(m, l);
            case EVIL -> new Forgotten.Evil(m, l);
            case JAR -> new Forgotten.Jar(m, l);
            case HOPE -> new Forgotten.Hope(m, l);
            case STARBEAST -> new Forgotten.StarBeast(m, l);
            case TIMING -> new Forgotten.Timing(m, l);
            case CUT -> new Forgotten.Cut(m, l);
            case THIN -> new Forgotten.Thin(m, l);
            case INHALE -> new Forgotten.Inhale(m, l);
            case RIBS -> new Forgotten.Ribs(m, l);
            case WORD -> new Forgotten.Word(m, l);
            case CART -> new Forgotten.Cart(m, l);
            case PATTERN -> new Forgotten.Pattern(m, l);
            case SPHERES -> new Forgotten.Spheres(m, l);
            case TWINE -> new Forgotten.Twine(m, l);
            case COLLAR -> new Forgotten.Collar(m, l);
            case CLOSING -> new Forgotten.Closing(m, l);
            case BALL -> new Forgotten.Ball(m, l);
            case DOMINO -> new Forgotten.Domino(m, l);
            case RUBBLE -> new Forgotten.Rubble(m, l);
            case FOOL -> new Forgotten.Fool(m, l);
            case FLOOR -> new Forgotten.Floor(m, l);
            default -> new Things.Spray(m, l);
        };
    }

    /** A small thing in the air, from outside this package: what a flying god leaves behind, for one. */
    public static void mote(int cell, double x, double y, double z, double vx, double vy, double vz, int life, int tint, float size) {
        Bit b = Bit.cell(cell, x, y, z, life, tint).go(vx, vy, vz);
        b.size *= size;
        b.hits = false;
        add(b);
    }

    public static void tongue(double x, double y, double z, double vy, boolean soul, float size) {
        Bit b = new Bit(soul ? Bit.Look.SOUL : Bit.Look.FLAME, x, y, z, 12).go(0, vy, 0).air(0, 0.9).big(size, 0);
        b.cell = (int) (x * 57 + z * 91) & 31;
        add(b);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        if (mc.level != level) {
            level = mc.level;
            ALL.clear();
            BITS.clear();
            SHAKES.clear();
            flash = flashO = sky = skyO = skyTo = 0;
            skyLeft = flashLeft = 0;
        }
        if (level == null) {
            return;
        }
        for (int i = ALL.size() - 1; i >= 0; i--) {
            Live l = ALL.get(i);
            boolean on = true;
            try {
                l.tick();
            } catch (RuntimeException x) {
                Theomachy.LOG.error("An effect went wrong and was dropped: {}", l.m.kind(), x);
                on = false;
            }
            if (++l.age >= l.life || !on) {
                ALL.remove(i);
            }
        }
        int keep = 0;
        for (int i = 0; i < BITS.size(); i++) {
            Bit b = BITS.get(i);
            if (b.tick(level)) {
                BITS.set(keep++, b);
            }
        }
        if (keep < BITS.size()) {
            BITS.subList(keep, BITS.size()).clear();
        }
        SHAKES.removeIf(s -> --s[1] <= 0);
        flashO = flash;
        flash = flashLeft > 0 ? flashTop * --flashLeft / flashLife * (flashLeft / (float) flashLife) : 0;
        skyO = sky;
        if (skyLeft > 0) {
            skyLeft--;
        }
        sky += ((skyLeft > 0 ? skyTo : 0) - sky) * 0.07f;
        if (sky < 0.002f) {
            sky = 0;
        }
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent e) {
        if (level == null || ALL.isEmpty() && BITS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float pt = mc.isPaused() ? 0 : e.getPartialTick();
        PoseStack poses = e.getPoseStack();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            Vec3 cam = e.getCamera().getPosition();
            MultiBufferSource.BufferSource to = mc.renderBuffers().bufferSource();
            for (int i = 0; i < ALL.size(); i++) {
                Live l = ALL.get(i);
                poses.pushPose();
                try {
                    l.solid(poses, to, cam, pt);
                } catch (RuntimeException x) {
                    Theomachy.LOG.error("An effect couldn't be drawn: {}", l.m.kind(), x);
                    l.age = l.life;
                }
                poses.popPose();
            }
            to.endBatch();
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            PEN.begin(e.getCamera());
            for (int i = 0; i < ALL.size(); i++) {
                Live l = ALL.get(i);
                try {
                    l.draw(PEN, pt);
                } catch (RuntimeException x) {
                    Theomachy.LOG.error("An effect couldn't be drawn: {}", l.m.kind(), x);
                    l.age = l.life;
                }
            }
            for (int i = 0; i < BITS.size(); i++) {
                BITS.get(i).draw(PEN, pt);
            }
            PEN.draw(poses.last().pose());
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles e) {
        float s = 0;
        for (float[] k : SHAKES) {
            float t = k[1] / k[2];
            s += k[0] * t * t;
        }
        if (s <= 0.01f || Minecraft.getInstance().isPaused()) {
            return;
        }
        s = Math.min(s, 5) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        double t = (System.nanoTime() & 0xffffffffffL) / 1.0E9;
        e.setYaw(e.getYaw() + s * 0.62f * (float) (Math.sin(t * 71) + Math.sin(t * 113 + 1.3)));
        e.setPitch(e.getPitch() + s * 0.62f * (float) (Math.sin(t * 83 + 2.1) + Math.sin(t * 127)));
        e.setRoll(e.getRoll() + s * 0.5f * (float) Math.sin(t * 61 + 0.7));
    }

    @SubscribeEvent
    public static void sky(ViewportEvent.ComputeFogColor e) {
        float a = Mth.lerp((float) e.getPartialTick(), skyO, sky);
        if (a > 0.003f) {
            e.setRed(Mth.lerp(a, e.getRed(), skyR));
            e.setGreen(Mth.lerp(a, e.getGreen(), skyG));
            e.setBlue(Mth.lerp(a, e.getBlue(), skyB));
        }
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog e) {
        float a = Mth.lerp((float) e.getPartialTick(), skyO, sky);
        if (a > 0.003f) {
            // the air thickens, so the colour reaches the land and not only the sky
            e.setNearPlaneDistance(Mth.lerp(a, e.getNearPlaneDistance(), e.getNearPlaneDistance() * 0.12f));
            e.setFarPlaneDistance(Mth.lerp(a * 0.45f, e.getFarPlaneDistance(), Math.min(e.getFarPlaneDistance(), 130)));
            e.setCanceled(true);
        }
    }

    /** What the screen is covered with now, or 0. */
    public static int flash(float pt) {
        float a = Mth.lerp(pt, flashO, flash);
        return a < 0.01f ? 0 : (int) (a * 255) << 24 | flashColour & 0xffffff;
    }

    public static boolean idle() {
        return ALL.isEmpty();
    }

    private FxEngine() {
    }
}
