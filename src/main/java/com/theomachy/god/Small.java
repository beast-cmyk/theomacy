package com.theomachy.god;

import com.theomachy.entity.Titan;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Creatures that are, for now, no bigger than a cat. */
public final class Small {
    public static final float SIZE = 0.3f;
    private static final Map<UUID, Long> SMALL = new HashMap<>();

    public static void clear() {
        SMALL.clear();
    }

    /** The game asks this even while a creature is still being made. */
    public static boolean is(Entity e) {
        if (SMALL.isEmpty()) {
            return false;
        }
        Long t = SMALL.get(e.getUUID());
        return t != null && t > e.level().getGameTime();
    }

    static boolean can(LivingEntity e) {
        return e instanceof Mob && !(e instanceof Titan);
    }

    static void shrink(Cast c, LivingEntity e, int ticks) {
        boolean already = is(e);
        SMALL.put(e.getUUID(), c.level.getGameTime() + ticks);
        c.fx(Fx.TINY, e.position(), SIZE, ticks, 0, 0, e.getId());
        e.refreshDimensions();
        if (already) {
            return;
        }
        Act.run(c.level, e, 6000, t -> {
            if (is(e)) {
                return true;
            }
            SMALL.remove(e.getUUID());
            e.refreshDimensions();
            return false;
        });
    }

    private Small() {
    }
}
