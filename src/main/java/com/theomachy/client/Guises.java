package com.theomachy.client;

import com.theomachy.Theomachy;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Whoever isn't drawn as themselves, because something else is being drawn in their place. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
public final class Guises {
    /** Who, and until when: whatever stands in for them says so again every tick. */
    private static final Map<Integer, Long> HIDDEN = new HashMap<>();
    private static Object level;
    /** Set while somebody's own shape is being looked at, to make the thing that stands in for them out of. */
    private static boolean looking;
    // seen from behind for a while, because there's something to see
    private static long outside;
    private static boolean turned;

    public static void hide(int id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (level != mc.level) {
            level = mc.level;
            HIDDEN.clear();
        }
        HIDDEN.put(id, mc.level.getGameTime() + 2);
    }

    public static boolean hidden(Entity e) {
        if (looking || HIDDEN.isEmpty() || e.level() != level) {
            return false;
        }
        Long t = HIDDEN.get(e.getId());
        return t != null && t >= e.level().getGameTime();
    }

    public static void look(boolean on) {
        looking = on;
    }

    /** Whoever sees through their own eyes sees themselves from behind for this long. */
    public static void outside(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            turned = true;
        }
        outside = mc.level.getGameTime() + ticks;
    }

    public static void inside() {
        outside = 0;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (turned && (mc.level == null || mc.level.getGameTime() >= outside)) {
            turned = false;
            // unless they've changed it themselves since
            if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
        if (!HIDDEN.isEmpty() && mc.level != null) {
            long now = mc.level.getGameTime();
            HIDDEN.values().removeIf(t -> t < now - 1);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void player(RenderPlayerEvent.Pre e) {
        if (!ClientGods.dressing && hidden(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void living(RenderLivingEvent.Pre<?, ?> e) {
        if (!ClientGods.dressing && hidden(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && hidden(mc.player)) {
            e.setCanceled(true);
        }
    }

    private Guises() {
    }
}
