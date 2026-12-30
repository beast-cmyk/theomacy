package com.theomachy.god;

import com.theomachy.entity.Titan;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** The shapes that powers are made of: things thrown, waves, streams, dashes, things that fall, places that hurt. */
public final class Moves {
    // the giant things that can be shown (Fx.PROP): the number, and how it moves in hundreds
    static final int THUNDERBOLT = 0, TRIDENT = 1, BIDENT = 2, SPEAR = 3, HAMMER = 4, SWORD = 5, ARROW = 6, HAND = 7, EYE = 8, SCYTHE = 9, SHIELD = 10, BOULDER = 11, MOON = 12, THYRSUS = 13, FEATHER = 14, GATE = 15, HOURGLASS = 16, REAPER = 17, SUNSPEAR = 18, POMEGRANATE = 19, APPLE = 20, HEART = 21, TROPHY = 22,
            WHEEL = 23, ICICLE = 24, CRESCENT = 25, COIN = 26, DIE = 27, GLOBE = 28, HARPE = 29, FOOT = 30, FIST = 31, TORCH = 32, CLUB = 33, OAR = 34, LANTERN = 35, STAFF = 36, CONCH = 37, CANE = 38, FLASK = 39, CHEST = 40, SHARD = 41, NAIL = 42, CRAG = 43, BOBBIN = 44, STONE = 45, COMEDY = 46, TRAGEDY = 47, THEATRE = 48, HIVE = 49, MASK = 50, LIPS = 51, BIER = 52, TRUMPET = 53, RUMOUR = 54, CARTHOUSE = 55, IRONBALL = 56;
    // those drawn in stars (Fx.STARBEAST)
    static final int ARCHER = 0, BULL = 1, SCORPION = 2, BEAR = 3, DRAGON = 4;
    // the shapes someone can go about in (Fx.FORM), and the first two are also what can be set on somebody (Fx.PACK); from KIND on it's a kind of creature, by its number
    static final int LION = 0, BOAR = 1, SNAKE = 2, WATER = 3, TREE = 4, BLAZE = 5;
    public static final int KIND = 100;
    // what stands behind an army (Fx.ENGINE)
    static final int RAM = 0, CATAPULT = 1, TOWER = 2;
    // and those that leap (Fx.LEAP)
    static final int WHALE = 0, SHARK = 1, BOAT = 2, FURY = 3;
    static final int FLY = 0, FALL = 100, RISE = 200, SWING = 300, SPIN = 400, HOLD = 500, ROLL = 600;

    /** Throw something: it goes straight, or after someone, and does this where it lands. What it passes through is given to hit; if that says so, it goes on. */
    static void hurl(Cast c, Vec3 from, Vec3 to, LivingEntity after, double speed, double fat, Consumer<Vec3> land) {
        Vec3[] at = { from };
        Vec3 way = to.subtract(from).normalize().scale(speed);
        int life = Math.max(1, Mth.ceil(to.distanceTo(from) / speed)) + (after != null ? 30 : 0);
        c.act(life + 1, t -> {
            Vec3 goal = after != null && after.isAlive() ? after.position().add(0, after.getBbHeight() * 0.5, 0) : to;
            Vec3 d = goal.subtract(at[0]);
            if (d.length() <= speed * 1.05 || t >= life) {
                land.accept(goal);
                return false;
            }
            at[0] = at[0].add(after != null ? d.normalize().scale(speed) : way);
            for (LivingEntity e : c.foes(at[0], fat)) {
                if (e != after) {
                    land.accept(e.position().add(0, e.getBbHeight() * 0.5, 0));
                    return false;
                }
            }
            return true;
        });
    }

    static int flight(Vec3 a, Vec3 b, double speed) {
        return Math.max(1, Mth.ceil(a.distanceTo(b) / speed));
    }

    /** A stream from the hands, for as long as this, that follows where they look. */
    static void stream(Cast c, int life, double range, double width, double harm, Consumer<Vec3> where) {
        c.fx(Fx.BEAM, c.hand(), new Vec3(range, 0, 0), width, life, c.god.light, c.god.main, c.p.getId());
        c.act(life, t -> {
            Vec3 e = c.eye(), d = c.look(), end = c.wall(range);
            double len = end.distanceTo(e);
            if (t % 3 == 0) {
                Set<LivingEntity> hit = new HashSet<>();
                for (double s = 1; s < len + 1; s += 1.6) {
                    hit.addAll(c.foes(e.add(d.scale(s)), 1.0 + width * 0.6 + s * 0.03));
                }
                for (LivingEntity x : hit) {
                    c.hurt(x, harm);
                    c.shove(x, d.scale(0.25));
                }
                where.accept(end);
            }
            return c.p.isAlive();
        });
    }

    /** Rush along the line of sight, through whatever is there. */
    static void dash(Cast c, double speed, int ticks, double harm, double force, Consumer<Vec3> step) {
        Vec3 d = c.look();
        Vec3 way = c.p.getAbilities().flying ? d : new Vec3(d.x, Mth.clamp(d.y, -0.2, 0.5), d.z).normalize();
        Set<Integer> hit = new HashSet<>();
        Divine.of(c.p).noFall = ticks + 60;
        c.act(ticks, t -> {
            Vec3 v = way.scale(speed);
            c.p.setDeltaMovement(v);
            c.p.hurtMarked = true;
            c.p.fallDistance = 0;
            Vec3 at = c.p.position().add(0, 1, 0);
            for (LivingEntity e : c.foes(at.add(way), 2.4)) {
                if (hit.add(e.getId())) {
                    c.hurt(e, harm);
                    c.shove(e, way.scale(1.1).add(0, 0.5, 0));
                }
            }
            if (force > 0) {
                Ruin.smash(c.level, at.add(way.scale(1.8)), 2.3, force, way);
            }
            step.accept(at);
            if (t == ticks - 1) {
                c.p.setDeltaMovement(way.scale(0.25));
                c.p.hurtMarked = true;
            }
            return c.p.isAlive();
        });
    }

    /** Draw everything loose towards a place. */
    static void suck(Cast c, Vec3 to, double radius, double force, double turn) {
        for (LivingEntity e : c.foes(to, radius)) {
            Vec3 d = to.subtract(e.position());
            double far = Math.max(1, d.length());
            Vec3 in = d.normalize(), round = new Vec3(-in.z, 0, in.x);
            c.shove(e, in.scale(force * (1.15 - far / radius * 0.6)).add(round.scale(turn)));
        }
        for (Entity e : c.level.getEntities((Entity) null, new AABB(to, to).inflate(radius), x -> !(x instanceof LivingEntity) && x.position().distanceTo(to) < radius)) {
            Vec3 in = to.subtract(e.position()).normalize();
            e.setDeltaMovement(e.getDeltaMovement().scale(0.9).add(in.scale(force)).add(-in.z * turn, 0.04, in.x * turn));
            e.hurtMarked = true;
        }
    }

    /** Hold someone where they are. */
    static void root(Cast c, LivingEntity e, int ticks) {
        Vec3 at = e.position();
        if (e instanceof Titan) {
            ticks /= 4;
        }
        c.give(e, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, ticks, 9);
        c.give(e, net.minecraft.world.effect.MobEffects.JUMP, ticks, 200);
        int n = ticks;
        c.act(ticks, t -> {
            if (!e.isAlive() || e.position().distanceTo(at) > 6) {
                return false;
            }
            e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            if (e.position().distanceToSqr(at) > 0.09) {
                e.teleportTo(at.x, e.getY(), at.z);
            }
            return t < n;
        });
    }

    private static final String HELD = "theomachyHeld";

    /** Stop someone altogether: they don't move, turn or think until it's over. */
    static void still(Cast c, LivingEntity e, int ticks) {
        Vec3 at = e.position();
        float yaw = e.getYRot(), head = e.getYHeadRot(), pitch = e.getXRot();
        if (e instanceof net.minecraft.world.entity.Mob m && !m.isNoAi()) {
            m.setNoAi(true);
            // written on them too, in case the world is closed before it's over
            m.getPersistentData().putBoolean(HELD, true);
            Act.run(c.level, e, ticks + 1, t -> {
                if (t >= ticks) {
                    wake(e);
                }
                return true;
            });
        }
        Act.run(c.level, e, ticks, t -> {
            e.setDeltaMovement(Vec3.ZERO);
            e.hurtMarked = true;
            if (e.position().distanceToSqr(at) > 1.0E-4) {
                e.teleportTo(at.x, at.y, at.z);
            }
            e.setYRot(yaw);
            e.setXRot(pitch);
            e.setYHeadRot(head);
            e.yBodyRot = yaw;
            return e.isAlive();
        });
    }

    // who is asleep, and until when
    private static final java.util.Map<java.util.UUID, Long> ASLEEP = new java.util.HashMap<>();

    static boolean asleep(LivingEntity e) {
        Long t = ASLEEP.get(e.getUUID());
        return t != null && t > e.level().getGameTime();
    }

    /** They fall down where they are and sleep, until it's over or something hurts them. */
    static void sleep(Cast c, LivingEntity e, int ticks) {
        if (e instanceof Titan || !(e instanceof net.minecraft.world.entity.Mob m)) {
            c.give(e, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, ticks / 2, 6);
            c.give(e, net.minecraft.world.effect.MobEffects.BLINDNESS, ticks / 2, 0);
            c.give(e, net.minecraft.world.effect.MobEffects.WEAKNESS, ticks, 3);
            return;
        }
        long now = c.level.getGameTime();
        boolean already = asleep(e);
        ASLEEP.values().removeIf(t -> t < now);
        ASLEEP.put(e.getUUID(), now + ticks);
        if (already) {
            return;
        }
        m.setTarget(null);
        m.getNavigation().stop();
        if (!m.isNoAi()) {
            m.setNoAi(true);
            m.getPersistentData().putBoolean(HELD, true);
        }
        e.setPose(net.minecraft.world.entity.Pose.SLEEPING);
        Act.run(c.level, e, 1200, t -> {
            if (!asleep(e) || !e.isAlive()) {
                e.setPose(net.minecraft.world.entity.Pose.STANDING);
                wake(e);
                return false;
            }
            // whoever can't move by themselves has to be let down to the ground
            if (!e.onGround()) {
                e.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0, -0.3, 0));
            }
            if (t % 14 == e.getId() % 14) {
                c.spray(e.position().add(0, 0.7, 0), new Vec3(0, 0.07, 0), 13, 2, 0.12, 40, 0xE0D4FF);
            }
            return t < 1199;
        });
    }

    static void rouse(LivingEntity e) {
        ASLEEP.remove(e.getUUID());
    }

    /** Whoever was stopped goes on. */
    public static void wake(Entity e) {
        if (e instanceof net.minecraft.world.entity.Mob m && m.getPersistentData().getBoolean(HELD)) {
            m.getPersistentData().remove(HELD);
            m.setNoAi(false);
        }
    }

    static List<LivingEntity> first(List<LivingEntity> l, int n) {
        return l.size() > n ? l.subList(0, n) : l;
    }

    private Moves() {
    }
}
