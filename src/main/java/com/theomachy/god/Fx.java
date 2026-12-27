package com.theomachy.god;

import com.theomachy.net.FxMsg;
import com.theomachy.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Everything that can be seen of a power, by kind. The server only says what happens, where, how big and for how long;
 * each player's game draws it. What the numbers mean for each kind is written beside it.
 */
public enum Fx {
    /** lightning from a to b: size thickness, x branches */
    BOLT,
    /** a ring of force and dust running out over the ground from a: size radius, x 1 for one that raises no dust */
    SHOCK,
    /** the ground itself heaving outward from a: size radius, x height in tenths */
    RIPPLE,
    /** pieces of the block x thrown from a, along b: size speed, second colour how many */
    DEBRIS,
    /** a burst at a: size, x 0 fire 1 soul fire 2 dust 3 steam 4 golden 5 wine 6 rose */
    BLAST,
    /** a wall of water from a, along b for its length: size width, x height in tenths */
    WAVE,
    /** something turning about a, b.y high: size radius, x 0 water 1 petals 2 fire 3 souls 4 storm 5 vines */
    VORTEX,
    /** a stream of force from the hands of entity x along where it looks, b.x long; or from a to b if x is 0: size width */
    BEAM,
    /** a small sun coming down from a to b: size radius */
    SUN,
    /** a column of light over a, b.y high: size radius, x 0 light 1 fire */
    PILLAR,
    /** cracks opening in the ground round a: size radius */
    CRACK,
    /** the wake of a great blade about a, facing b: size radius, x tilt in degrees */
    SLASH,
    /** a giant thing, x which one (see Prop), going from a to b: size scale */
    PROP,
    /** second colour many small things flung from a along b: size spread, x which (see the bits picture) */
    SPRAY,
    /** light and motes round entity x: size how strong */
    AURA,
    /** the sky and the air take on a colour: size how much */
    SKY,
    /** the screen flashes: size how bright, b.x how far it reaches */
    FLASH,
    /** the ground shakes: size how hard, b.x how far it reaches */
    SHAKE,
    /** roots or vines grow up round a: size radius, x how many, b which way if they run in a line */
    ROOTS,
    /** chains from the ground at a to entity x */
    CHAINS,
    /** spikes stand up round a: size radius, x 0 ice 1 rock 2 thorn, b which way if they run in a line */
    SPIKES,
    /** things raining on a: size radius, x 0 gold arrows 1 silver arrows 2 spears 3 burning rock, second colour how many */
    RAIN,
    /** a missile from a to b, or after entity x: size, second colour which bit picture */
    ORB,
    /** a dome over a, or going about with entity x: size radius */
    DOME,
    /** where someone was a moment ago: entity x */
    GHOST;

    public static final Fx[] ALL = values();

    public void at(ServerLevel level, Vec3 a, Vec3 b, double size, int life, int c1, int c2, int x) {
        Net.near(level, a, 190, new FxMsg(this, a, b, (float) size, life, c1, c2, x, level.random.nextInt()));
    }

    public void at(ServerLevel level, Vec3 a, double size, int life, int c1) {
        at(level, a, Vec3.ZERO, size, life, c1, 0, 0);
    }
}
