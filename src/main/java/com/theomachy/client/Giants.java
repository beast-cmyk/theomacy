package com.theomachy.client;

import com.theomachy.Theomachy;
import com.theomachy.god.Divine;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;

/** Titans at their proper size, as they're seen: the body, how big it is to the game, and a camera that stands far enough back. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
public final class Giants {
    /** How big each player is drawn now, and was a tick ago, and which size the game thinks they are. */
    private static final Map<AbstractClientPlayer, float[]> SIZES = new WeakHashMap<>();
    private static Method place;
    private static boolean sought;

    static void tick(AbstractClientPlayer p) {
        float to = ClientGods.is(p, Divine.GIANT) ? Divine.TITAN : 1;
        float[] s = SIZES.get(p);
        if (s == null) {
            if (to == 1) {
                return;
            }
            SIZES.put(p, s = new float[] { 1, 1, 1 });
        }
        if (s[2] != to) {
            s[2] = to;
            p.refreshDimensions();
        }
        s[1] = s[0];
        s[0] += (to - s[0]) * 0.16f;
        if (Math.abs(s[0] - to) < 0.004f) {
            s[0] = to;
        }
    }

    /** How much bigger than a man they look. */
    public static float size(net.minecraft.world.entity.Entity p, float pt) {
        float[] s = p instanceof AbstractClientPlayer a ? SIZES.get(a) : null;
        return s == null ? 1 : Mth.lerp(pt, s[1], s[0]);
    }

    @SubscribeEvent
    public static void body(EntityEvent.Size e) {
        if (e.getEntity() instanceof AbstractClientPlayer p) {
            float[] s = SIZES.get(p);
            if (s != null && s[2] != 1) {
                e.setNewSize(e.getNewSize().scale(s[2]));
                e.setNewEyeHeight(e.getNewEyeHeight() * s[2]);
            }
        }
    }

    private static float drawn(RenderPlayerEvent e) {
        // not in the inventory or the god menu, where there's only so much room
        return e.getPackedLight() == LightTexture.FULL_BRIGHT && e.getPartialTick() == 1 || ClientGods.dressing ? 1 : size(e.getEntity(), e.getPartialTick());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderPlayerEvent.Pre e) {
        float k = drawn(e);
        if (k != 1) {
            e.getPoseStack().pushPose();
            e.getPoseStack().scale(k, k, k);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderPlayerEvent.Post e) {
        if (drawn(e) != 1) {
            e.getPoseStack().popPose();
        }
    }

    /** From behind, a man is seen from four blocks away. That's inside a Titan. */
    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        Camera c = e.getCamera();
        if (!c.isDetached() || !(c.getEntity() instanceof AbstractClientPlayer p)) {
            return;
        }
        float pt = (float) e.getPartialTick(), k = size(p, pt);
        if (k <= 1.01f) {
            return;
        }
        Vec3 eye = p.getEyePosition(pt), look = new Vec3(c.getLookVector().x(), c.getLookVector().y(), c.getLookVector().z());
        double far = 4.0 * k;
        // eight lines, so that no corner of the screen looks into a hill
        for (int i = 0; i < 8; i++) {
            Vec3 o = new Vec3((i & 1) * 0.2 - 0.1, (i >> 1 & 1) * 0.2 - 0.1, (i >> 2 & 1) * 0.2 - 0.1), a = eye.add(o);
            Vec3 h = p.level().clip(new ClipContext(a, a.subtract(look.scale(far)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getLocation();
            far = Math.min(far, h.distanceTo(a));
        }
        put(c, eye.subtract(look.scale(Math.max(1, far - 0.2))));
    }

    /** The camera keeps to itself how it's moved, so its one method that takes a place is looked for by what it takes. */
    private static void put(Camera c, Vec3 at) {
        try {
            if (!sought) {
                sought = true;
                for (Method m : Camera.class.getDeclaredMethods()) {
                    if (m.getReturnType() == void.class && !Modifier.isStatic(m.getModifiers()) && Arrays.equals(m.getParameterTypes(), new Class<?>[] { Vec3.class })) {
                        m.setAccessible(true);
                        place = m;
                        break;
                    }
                }
            }
            if (place != null) {
                place.invoke(c, at);
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            Theomachy.LOG.warn("The camera can't be moved back for a Titan", x);
            place = null;
        }
    }

    static void clear() {
        SIZES.clear();
    }

    private Giants() {
    }
}
