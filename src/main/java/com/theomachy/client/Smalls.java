package com.theomachy.client;

import com.theomachy.Theomachy;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Creatures that have been made small, as they're seen. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
public final class Smalls {
    private record One(float size, long from, long until, boolean swells, boolean thin) {
    }

    private static final Map<Integer, One> ALL = new HashMap<>();
    private static Object level;

    public static void shrink(int id, float size, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (level != mc.level) {
            level = mc.level;
            ALL.clear();
        }
        long now = mc.level.getGameTime();
        ALL.values().removeIf(o -> o.until + 20 < now);
        One was = ALL.get(id);
        ALL.put(id, new One(size, was != null && was.until > now ? was.from : now, now + ticks, false, false));
        Entity e = mc.level.getEntity(id);
        if (e != null) {
            e.refreshDimensions();
        }
    }

    /** Bigger and bigger, all through that time, and then it's over at once. */
    public static void swell(int id, float size, int ticks) {
        shrink(id, size, ticks);
        One o = ALL.get(id);
        if (o != null) {
            ALL.put(id, new One(size, o.from, o.until, true, false));
        }
    }

    /** As tall as ever, but there's nothing left of them. */
    public static void starve(int id, float wide, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (level != mc.level) {
                level = mc.level;
                ALL.clear();
            }
            long now = mc.level.getGameTime();
            ALL.put(id, new One(wide, now, now + ticks, false, true));
        }
    }

    static boolean thin(Entity e) {
        One o = ALL.isEmpty() ? null : ALL.get(e.getId());
        return o != null && o.thin;
    }

    /** How big this one looks now, next to how big it is. */
    public static float size(Entity e, float pt) {
        One o = ALL.isEmpty() || !(e instanceof Mob) ? null : ALL.get(e.getId());
        if (o == null) {
            return 1;
        }
        if (o.swells) {
            float u = Math.min(1, Math.max(0, (e.level().getGameTime() + pt - o.from) / Math.max(1, o.until - o.from)));
            // in gulps
            return 1 + (o.size - 1) * (u * u * 0.6f + u * 0.4f) + 0.05f * net.minecraft.util.Mth.sin(u * 40) * u;
        }
        float t = e.level().getGameTime() + pt, k = Math.min(1, Math.max(0, Math.min((t - o.from) / 9, (o.until - t) / 9)));
        return 1 + (o.size - 1) * k * k * (3 - 2 * k);
    }

    @SubscribeEvent
    public static void body(EntityEvent.Size e) {
        if (e.getEntity() instanceof Mob m && m.level().isClientSide && m.level() == level) {
            One o = ALL.get(m.getId());
            if (o != null && !o.swells && !o.thin && o.until > m.level().getGameTime()) {
                e.setNewSize(e.getNewSize().scale(o.size));
                e.setNewEyeHeight(e.getNewEyeHeight() * o.size);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> e) {
        float k = size(e.getEntity(), e.getPartialTick());
        if (k != 1) {
            e.getPoseStack().pushPose();
            e.getPoseStack().scale(k, thin(e.getEntity()) ? 1.03f : k, k);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> e) {
        if (size(e.getEntity(), e.getPartialTick()) != 1) {
            e.getPoseStack().popPose();
        }
    }

    /** Once a tick: whoever has their size back takes up as much room as before. */
    static void tick() {
        if (ALL.isEmpty() || level == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            ALL.clear();
            return;
        }
        long now = mc.level.getGameTime();
        ALL.entrySet().removeIf(o -> {
            if (o.getValue().until > now) {
                return false;
            }
            Entity e = mc.level.getEntity(o.getKey());
            if (e != null) {
                e.refreshDimensions();
            }
            return true;
        });
    }

    private Smalls() {
    }
}
