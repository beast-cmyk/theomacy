package com.theomachy.entity;

import net.minecraft.world.entity.LivingEntity;

/** One of the things a creature does in a fight: the clip, how long it is, when it lands, how near or far it's for, and how long before it's done again. */
record Blow(String clip, int ticks, int[] strikes, double min, double max, int again, Hit hit) {
    interface Hit {
        /** n is which of its strikes this is. */
        void land(Beast by, LivingEntity at, int n);
    }

    static Blow of(String clip, int ticks, int strike, double min, double max, int wait, Hit hit) {
        return new Blow(clip, ticks, new int[] { strike }, min, max, wait, hit);
    }
}
