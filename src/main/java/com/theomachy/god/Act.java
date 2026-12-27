package com.theomachy.god;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/** Something a power has set going, that carries on by itself for a while. */
public final class Act {
    private static final List<Act> ALL = new ArrayList<>(), NEW = new ArrayList<>();
    private final ServerLevel level;
    private final LivingEntity by;
    private final int life;
    private final IntPredicate step;
    private int age;

    private Act(ServerLevel level, LivingEntity by, int life, IntPredicate step) {
        this.level = level;
        this.by = by;
        this.life = life;
        this.step = step;
    }

    /** Do this every tick for so long, or until it says no. It's told how old it is, from 0. */
    public static void run(ServerLevel level, LivingEntity by, int life, IntPredicate step) {
        NEW.add(new Act(level, by, life, step));
    }

    /** Do this once, in a while. */
    public static void later(ServerLevel level, LivingEntity by, int ticks, Runnable what) {
        if (ticks <= 0) {
            what.run();
            return;
        }
        run(level, by, ticks + 1, t -> {
            if (t >= ticks) {
                what.run();
                return false;
            }
            return true;
        });
    }

    public static void tick() {
        ALL.addAll(NEW);
        NEW.clear();
        for (int i = ALL.size() - 1; i >= 0; i--) {
            Act a = ALL.get(i);
            boolean on = false;
            try {
                on = a.age < a.life && (a.by == null || !a.by.isRemoved() && a.by.level() == a.level) && a.step.test(a.age++);
            } catch (RuntimeException e) {
                com.theomachy.Theomachy.LOG.error("A power went wrong and was stopped", e);
            }
            if (!on) {
                ALL.remove(i);
            }
        }
    }

    public static void clear() {
        ALL.clear();
        NEW.clear();
    }
}
