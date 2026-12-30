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
    /** a burst at a: size, x 0 fire 1 soul fire 2 dust 3 steam 4 golden 5 wine 6 rose 7 shadow 8 witchfire 9 starlight */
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
    GHOST,
    /** a great figure drawn in light about a, facing along b or lying flat: size radius, x 0 a clock that stops 1 a witch's circle 2 the stars 3 a clock running wild 4 a clock running backwards 5 the moon in front of the sun */
    SEAL,
    /** a hole in the world at a: size radius */
    VOID,
    /** a dome of night over a, or going about with entity x, with stars in it: size radius */
    NIGHT,
    /** a tornado that wanders from a by b.x and b.z, b.y high, or is led by where entity x looks: size radius at the top */
    TORNADO,
    /** a giant snake out of the ground at a that strikes at b: size how thick, x the tick it strikes at */
    SERPENT,
    /** the chariot of the sun, with entity x in it, or going from a to b: size scale */
    CHARIOT,
    /** seven stars over entity x */
    STARS,
    /** a giant flower that opens at a and shuts at tick x (0: it stays open): size how big */
    FLOWER,
    /** a ray out of the sky at a, that begins at b and goes where entity x looks: size how wide */
    LANCE,
    /** a rainbow from a to b: size how wide the band is, x how high it goes in tenths */
    RAINBOW,
    /** the water rises over a, b.y deep, and goes down again: size radius, x 1 for a sea of mist */
    FLOOD,
    /** a star bursts at a: size how far, x the tick it goes at */
    NOVA,
    /** a blizzard round a, or going about with entity x, blowing along b: size radius */
    SNOW,
    /** a pair of great wings at a, facing along b, that beat every x ticks: size how wide */
    WINGS,
    /** a pair of scales hung from a, that come down on one side by tick x: size how big */
    SCALES,
    /** a wheel of fortune at a, facing along b, that stops on x at tick 80: size how big */
    FORTUNE,
    /** x stags running from a along b: size how big */
    HERD,
    /** a ball of water round entity x: size radius */
    BUBBLE,
    /** a glowing thread from entity x, or a, to entity c2, or b if that's 0. If c2 is -1 it goes b.y straight up and gets shorter until it's gone; -2, it stays that long: size how thick */
    THREAD,
    /** something that goes from a to b in one leap, nose first, x which (0 whale 1 shark 2 boat 3 fury), second colour how high in tenths: size scale */
    LEAP,
    /** a fin that cuts through the ground from a to b: size scale */
    FIN,
    /** great shears over a, across b, that close at tick x: size how long */
    SHEARS,
    /** a face at a that looks along b, opens its mouth and bites at tick x: size how big */
    FACE,
    /** dark water running over the ground from a to b, size wide. If x isn't 0 it's a ring round a instead, x across at first and b.x at last (both in tenths), going up by b.y */
    RIVER,
    /** a wall that rolls over the land from a along b, second colour high: size half as wide as it is */
    FRONT,
    /** entity x's own shadow, stood up and fighting it; or, if the size is over 1.5, a black cloud that big about them */
    UMBRA,
    /** second colour blades of darkness going round on the ground about entity x, or a: size how long, b.x where they begin */
    SPOKES,
    /** rings of sound from a along b: size how wide at the far end */
    SONIC,
    /** a wave with entity x on it, drawn by horses of the sea: size how wide */
    SURF,
    /** a door standing at a, facing along b, x 0 of horn 1 of ivory: size how high */
    DOOR,
    /** entity x is this much smaller for as long as this */
    TINY,
    /** a road of wind through the air from a to b: size how wide */
    ROAD,
    /** entity x goes about in another shape, second colour which (see Moves): size scale. A new one takes the place of the last */
    FORM,
    /** a beast, second colour which, runs from a to b, and for the last 40 ticks it's on top of entity x: size scale */
    PACK,
    /** entity x turned to solid metal of this colour, as they stood */
    GILD,
    /** entity x swells up, slowly, to this many times its size */
    BLOAT,
    /** the spindle that the world turns on, standing at a, with rings about it that go round by turns this way and that: size how high, x the tick the rings begin to close at */
    SPINDLE,
    /** a curtain of threads hung in a ring round a, b.y high: size radius */
    HOOP,
    /** a cauldron at a, with a ladle going round in it, that boils over at tick x: size radius */
    CAULDRON,
    /** five rays of light from the hand of entity x, spread like fingers: size how long */
    FINGERS,
    /** a pair of gates standing at a, facing along b, that are open by tick x and let the light out: size how high */
    GATES,
    /** the first light of the day going over the land from a along b, with her horses in front: size half as wide as it is, second colour high */
    DAWN,
    /** drops hanging in the air round a, that all catch the light at the end: size radius, x how many */
    DEW,
    /** x coins from a along b, size how widely; or, if second colour isn't 0, falling out of the sky over a, b.y up, all through its life, size radius */
    COINS,
    /** something to bring a wall down with, x which (see Moves), standing at a, facing along b, that goes off at tick second colour: size scale */
    ENGINE,
    /** two hands at a, b to either side of it, that come together at tick x: size scale */
    CLAP,
    /** x panes of glass standing in a ring round a, or going about with entity c2, with something that happened once in each: size radius */
    MIRRORS,
    /** the ground cut clean through from a to b, and light coming up out of it: size how wide */
    CLEFT,
    /** a cloud of small wings that goes from a to entity x and stays with it, or from a to b if x is 0; second colour 0 bees 1 locusts: size how widely */
    SWARM,
    /** x women made of light standing in a ring round a, or going about with entity c2: size radius */
    CHORUS,
    /** honey, or something like it, poured from b.y above a and lying there: size radius */
    HONEY,
    /** x dogs running round a, size away at first and b.x away after b.y ticks */
    DOGS,
    /** the queen of the bees over a, who stings what's at b at tick x: size scale */
    QUEEN,
    /** something that was in the jar, on its way from a to entity x, or b if that's 0: size scale */
    EVIL,
    /** the jar itself at a, whose lid comes off at tick x, and goes back on at tick second colour: size how high */
    JAR,
    /** a small light that keeps entity x company */
    HOPE,
    /** a creature drawn in stars, second colour which (see Moves). The archer stands at a, facing along b; the bull runs from a to b; the scorpion stands at a, facing along b; the bear goes about with entity x; the dragon flies round a, b.x away and b.y up: size scale */
    STARBEAST,
    /** a ring that closes on entity x, and is there at tick second colour: size how far off it begins */
    TIMING,
    /** one cut, as thin as anything, through everything about a: size how far it reaches, b which way it's drawn */
    CUT,
    /** entity x is only this much as wide as it was */
    THIN,
    /** everything in front of entity x being breathed in: size how far */
    INHALE,
    /** ribs that come up out of the ground round a and close at tick x: size how high */
    RIBS,
    /** somebody laughing out loud, in letters, from a to b: size scale */
    WORD,
    /** a house on wheels, from a along b: size scale */
    CART,
    /** the shape the ground takes when it hums, round a, x how high the note is: size radius. See hum */
    PATTERN,
    /** seven worlds going round over a, that come into line at tick x: size how far out */
    SPHERES,
    /** two serpents winding up round a, that tighten at tick x: size radius */
    TWINE,
    /** a necklace that somebody shouldn't have put on: entity x */
    COLLAR,
    /** a ring of force running back in over the ground to a: size radius */
    CLOSING,
    /** an iron ball on a chain that entity x swings about: see ball. Size scale */
    BALL,
    /** x slabs standing in a row from a, b from each to the next, that go over one after another, second colour ticks between them: size how high the first is */
    DOMINO,
    /** x rocks going round entity c2: size how far out. 0 of them: they've been thrown */
    RUBBLE,
    /** entity x has been made a fool of, and has the hat to show for it */
    FOOL,
    /** a floor of light round a, whose tiles change places every x ticks: size radius */
    FLOOR;

    /** How much taller each slab in a row is than the first, and how many steps along it stands. */
    public static double tall(int i) {
        return 1 + 0.22 * i;
    }

    public static double stride(double i) {
        return i + 0.10 * i * i;
    }

    /** Where the ball is after so many ticks of its life, from whoever swings it. */
    public static Vec3 ball(double t, double life, double size) {
        double k = Math.min(1, t / life), r = (2.4 + 8.6 * k) * size, a = t * 0.16 + t * t * 0.0011;
        return new Vec3(Math.cos(a) * r, 0.9 * size + 0.25 * Math.sin(t * 0.3) * size, Math.sin(a) * r);
    }

    /** How hard the ground shakes at this place when it hums: 0 along the lines where the sand gathers. x and z are how far from the middle, as a part of the whole. */
    public static double hum(double x, double z, int note) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
        return Math.sin(r * Math.PI * (note * 0.5 + 0.5)) * Math.cos(a * note) * 1.15 + 0.35 * Math.cos(r * Math.PI * note);
    }

    /** Where the head of the dragon is after so many ticks, from the middle of what it flies round. */
    public static Vec3 dragon(double t, double far, double high) {
        double a = t * 0.047;
        return new Vec3(Math.cos(a) * far, high + 2.6 * Math.sin(t * 0.06), Math.sin(a) * far);
    }

    /** How fast the blades of darkness go round, in a tick. */
    public static final double SPIN = 0.055;

    public static final Fx[] ALL = values();
    /** Where the seven stars stand, from whoever they are over. */
    public static final double[][] SEVEN = { { -3.1, 4.3, 0.4 }, { -2.1, 4.9, -0.3 }, { -1.1, 4.7, 0.2 }, { -0.1, 4.3, -0.2 }, { 0.3, 3.4, 0.3 }, { 1.7, 3.3, -0.3 }, { 2.0, 4.5, 0.2 } };

    /** Where the foot of a tornado is after so many ticks of its life. The game that draws it and the one that decides what it hits both work it out this way. */
    public static Vec3 roam(Vec3 a, Vec3 b, double t, double life) {
        double k = t / life, w = Math.min(1, t / 20) * 5;
        return a.add(b.x * k + Math.sin(t * 0.061 + a.x) * w, 0, b.z * k + Math.cos(t * 0.047 + a.z * 1.3) * w);
    }

    /** How fast a ray out of the sky goes after a look. */
    public static final double CHASE = 0.85;

    /** Where a ray out of the sky goes next, if it's here and they're looking there. */
    public static Vec3 chase(Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at);
        return d.length() <= CHASE ? to : at.add(d.normalize().scale(CHASE));
    }

    public void at(ServerLevel level, Vec3 a, Vec3 b, double size, int life, int c1, int c2, int x) {
        Net.near(level, a, 190, new FxMsg(this, a, b, (float) size, life, c1, c2, x, level.random.nextInt()));
    }

    public void at(ServerLevel level, Vec3 a, double size, int life, int c1) {
        at(level, a, Vec3.ZERO, size, life, c1, 0, 0);
    }
}
