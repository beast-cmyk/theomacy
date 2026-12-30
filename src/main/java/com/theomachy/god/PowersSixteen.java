package com.theomachy.god;

import com.theomachy.Conf;
import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Astraeus, whose children are the stars; Kairos, the right moment; Limos, who's never full; and Momus, who laughed at the gods until they threw him out. */
public final class PowersSixteen {
    private static final int STAR = 0xC4DAFF, NIGHT = 0x2C3C84, RAZOR = 0xDCFFD0, SEA = 0x1E7E70, BONE = 0xDCE09C, DUST = 0x6E6844, LAUGH = 0xA0FFD0, MOTLEY = 0xD8541E, WHITE = 0xFFFFFF, STONE = 0xD8CCB8, VENOM = 0x9AFF8A;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersNine.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        return PowersNine.flat(v);
    }

    private static Vec3 turned(Vec3 d, double degrees) {
        return PowersTwelve.turned(d, degrees);
    }

    static void clear() {
        OPEN.clear();
        LAST.clear();
    }

    // --- Astraeus ------------------------------------------------------------------------------------------------------------

    private static void archer(Cast c) {
        Vec3 f = flat(c.look()), at = c.p.position().subtract(f.scale(2.6)).add(c.side().scale(-1.6)).add(0, 1.4, 0);
        double s = 1.5;
        c.fx(Fx.STARBEAST, at, c.look(), s, 60, STAR, Moves.ARCHER, 0);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 4, 0.7);
        for (int i = 0; i < 3; i++) {
            int k = i;
            c.later(12 + i * 13, () -> {
                List<LivingEntity> l = Moves.first(c.foes(c.aim(60), 14), 3);
                LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                Vec3 bow = at.add(0, 2.05 * s, 0).add(f.scale(1.1 * s)), to = e != null ? middle(e) : c.aim(60);
                c.fx(Fx.PROP, bow, to, 1.5, Moves.flight(bow, to, 3.4), STAR, 3, Moves.ARROW + Moves.FLY);
                c.sound(SoundEvents.ARROW_SHOOT, bow, 3, 0.7);
                c.sound(SoundEvents.AMETHYST_CLUSTER_HIT, bow, 3, 1.4);
                Moves.hurl(c, bow, to, e, 3.4, 0.9, w -> {
                    c.fx(Fx.BLAST, w, 2.4, 22, 9);
                    c.fx(Fx.SHOCK, w, 3, 12, STAR, NIGHT, 1);
                    c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, w, 3, 0.8);
                    for (LivingEntity o : c.foes(w, 1.9)) {
                        c.hurt(o, 17);
                        c.shove(o, flat(w.subtract(bow)).scale(0.4).add(0, 0.12, 0));
                    }
                });
            });
        }
    }

    private static void bull(Cast c) {
        Vec3 f = c.ahead(), a = c.p.position().subtract(f.scale(5)), b = c.ground(a.add(f.scale(48)).add(0, 6, 0));
        int life = 38;
        double s = 2.1;
        c.fx(Fx.STARBEAST, a, b, s, life, STAR, Moves.BULL, 0);
        c.sound(SoundEvents.RAVAGER_ROAR, a, 5, 0.8);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, a, 4, 0.5);
        Set<LivingEntity> had = new HashSet<>();
        c.act(life, t -> {
            Vec3 q = c.ground(a.lerp(b, (t + 1.0) / life).add(0, 3, 0));
            if (q.distanceTo(c.p.position()) > 3) {
                Ruin.smash(c.level, q.add(f.scale(2)).add(0, 2.2, 0), 2.6, 6, f, false);
            }
            for (LivingEntity e : c.foes(q.add(0, 1.4, 0).add(f.scale(1.5)), 3.4)) {
                if (had.add(e)) {
                    // up on the horns, and over
                    c.hurt(e, 26);
                    c.shove(e, f.scale(0.9).add(c.r.nextGaussian() * 0.2, 1.0, c.r.nextGaussian() * 0.2));
                    c.fx(Fx.BLAST, middle(e), 2.2, 20, 9);
                    PowersNine.tumble(c, e, 22, 0.7);
                }
            }
            if (t % 5 == 0) {
                c.fx(Fx.SHOCK, q, 5, 14, STAR, NIGHT, 0);
                c.shake(q, 0.6, 8, 32);
                c.sound(SoundEvents.RAVAGER_STEP, q, 4, 0.6);
            }
            return true;
        });
    }

    private static void scorpion(Cast c) {
        Vec3 at = c.spot(46), f = flat(at.subtract(c.p.position()));
        int life = 150;
        c.fx(Fx.STARBEAST, at, f, 1.7, life, STAR, Moves.SCORPION, 0);
        c.fx(Fx.SHOCK, at, 9, 18, STAR, NIGHT, 0);
        c.sound(SoundEvents.SPIDER_AMBIENT, at, 5, 0.4);
        c.act(life, t -> {
            // the tail comes down on every twelfth tick, the claws are always busy
            if (t >= 14 && t % 12 == 2) {
                List<LivingEntity> l = c.foes(at.add(0, 1, 0), 9);
                if (!l.isEmpty()) {
                    LivingEntity e = l.get(c.r.nextInt(Math.min(3, l.size())));
                    c.fx(Fx.BEAM, at.add(f.scale(0.3)).add(0, 4.4, 0), middle(e), 0.45, 8, VENOM, STAR, 0);
                    c.fx(Fx.BLAST, middle(e), 1.8, 18, 9);
                    c.sound(SoundEvents.BEE_STING, e.position(), 3, 0.5);
                    c.hurt(e, 22);
                    c.give(e, MobEffects.POISON, 120, 2);
                    if (PowersNine.light(e)) {
                        Moves.root(c, e, 24);
                    }
                }
            }
            if (t % 10 == 6) {
                for (LivingEntity e : c.foes(at.add(f.scale(2.4)).add(0, 1, 0), 4)) {
                    c.hurt(e, 11);
                    c.pull(e, at.add(f.scale(2.4)), 0.3);
                    c.fx(Fx.SLASH, middle(e), f, 1.8, 8, STAR, NIGHT, c.r.nextInt(100) - 50);
                }
            }
            return true;
        });
    }

    private static void bear(Cast c) {
        int life = 320;
        c.fx(Fx.STARBEAST, c.p.position(), c.ahead(), 1.7, life, STAR, Moves.BEAR, c.p.getId());
        c.sound(SoundEvents.POLAR_BEAR_WARNING, c.p.position(), 5, 0.6);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, c.p.position(), 4, 0.6);
        c.give(c.p, MobEffects.DAMAGE_RESISTANCE, life, 1);
        int[] next = { 10 };
        c.act(life, t -> {
            if (t >= next[0]) {
                Vec3 at = c.p.position().add(0, 1, 0);
                List<LivingEntity> l = c.foes(at, 7.5);
                if (!l.isEmpty()) {
                    // whoever comes that near is told once
                    LivingEntity e = l.get(0);
                    Vec3 d = flat(e.position().subtract(c.p.position()));
                    c.fx(Fx.SLASH, at.add(d.scale(2)).add(0, 1.2, 0), d, 5, 12, STAR, NIGHT, c.r.nextBoolean() ? 40 : -40);
                    c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 3, 0.5);
                    c.sound(SoundEvents.POLAR_BEAR_WARNING, at, 2, 0.7);
                    for (LivingEntity o : l) {
                        if (flat(o.position().subtract(c.p.position())).dot(d) > 0.2) {
                            c.hurt(o, 14);
                            c.shove(o, d.scale(1.1).add(0, 0.35, 0));
                        }
                    }
                    next[0] = t + 15;
                }
            }
            return c.p.isAlive();
        });
    }

    private static void dragon(Cast c) {
        Vec3 at = c.p.position();
        double far = 24, high = 19;
        int life = 300;
        c.fx(Fx.STARBEAST, at, new Vec3(far, high, 0), 1, life, STAR, Moves.DRAGON, 0);
        c.sound(SoundEvents.ENDER_DRAGON_GROWL, at, 14, 0.6);
        c.sound(Reg.CHOIR.get(), at, 9, 0.7);
        c.act(life, t -> {
            Vec3 head = at.add(Fx.dragon(t, far, high));
            if (t > 20 && t % 5 == 0 && t < life - 30) {
                List<LivingEntity> l = c.foes(head.add(0, -high, 0), 34);
                Vec3 to = l.isEmpty() ? c.ground(c.about(head, 9)) : middle(l.get(c.r.nextInt(Math.min(5, l.size()))));
                c.fx(Fx.BEAM, head, to, 1.0, 9, STAR, 0x6A8AFF, 0);
                c.fx(Fx.BLAST, to, 3.4, 24, 9);
                c.sound(SoundEvents.FIRECHARGE_USE, to, 4, 1.5);
                c.hurt(to, 3.6, 18, 0.5);
                if (t % 20 == 0) {
                    Ruin.crater(c.level, to, 1.8, 0.5, 8, 0);
                }
            }
            if (t % 70 == 35) {
                c.sound(SoundEvents.ENDER_DRAGON_FLAP, head, 12, 0.6);
                c.sound(SoundEvents.ENDER_DRAGON_AMBIENT, head, 10, 0.7);
            }
            if (t == life - 26) {
                c.fx(Fx.NOVA, at.add(0, 6, 0), 40, 46, STAR, NIGHT, 26);
                c.sound(SoundEvents.ENDER_DRAGON_GROWL, at, 14, 0.8);
            }
            if (t == life - 1) {
                // every star in it goes off at once
                c.flash(at, 0.8, 18, 90, STAR);
                c.shake(at, 2.6, 30, 90);
                c.fx(Fx.SHOCK, at, 42, 30, STAR, NIGHT, 0);
                c.sound(Reg.BOOM.get(), at, 14, 0.7);
                for (LivingEntity e : c.foes(at, 42)) {
                    c.fx(Fx.BLAST, middle(e), 3, 24, 9);
                    c.hurt(e, 84);
                    c.shove(e, flat(e.position().subtract(at)).scale(0.9).add(0, 0.7, 0));
                }
            }
            return true;
        });
    }

    static final Power[] ASTRAEUS = {
        Power.of("raise", 22, 10, 56, PowersSixteen::archer),
        Power.of("pound", 15, 14, 150, PowersSixteen::bull),
        Power.of("plant", 17, 16, 230, PowersSixteen::scorpion),
        Power.of("bless", 20, 18, 480, PowersSixteen::bear),
        Power.of("ascend", 50, 60, 880, c -> c.sky(c.p.position(), 0.8, 340, 0x0C1030), PowersSixteen::dragon) };

    // --- Kairos --------------------------------------------------------------------------------------------------------------

    // when they last cut, so that it's known whether this one came at the right time
    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static final int EDGE = 16;

    private static void edge(Cast c) {
        long now = c.level.getGameTime(), was = LAST.getOrDefault(c.p.getUUID(), 0L);
        // as soon as it can be done again, and not a moment later
        long late = now - was - Math.round(EDGE * Conf.WAIT.get());
        boolean right = was > 0 && late >= 0 && late <= 7;
        LAST.put(c.p.getUUID(), now);
        Divine d = Divine.of(c.p);
        d.combo = right ? Math.min(6, d.combo + 1) : 0;
        Vec3 h = c.eye().add(0, -0.4, 0), f = c.look();
        double reach = 7 + d.combo * 1.6;
        c.fx(Fx.SLASH, h.add(f.scale(1.2)), f, reach, 9, right ? WHITE : RAZOR, SEA, (d.combo % 2 == 0 ? 24 : -32) + c.r.nextInt(14));
        c.sound(SoundEvents.TRIDENT_RIPTIDE_1, h, 1.6, 1.6 + d.combo * 0.06);
        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, h, 2, 1.3);
        if (right) {
            c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), h, 2, Math.min(2, 0.9 + d.combo * 0.18));
            c.fx(Fx.CUT, h.add(f.scale(reach * 0.5)), f, reach * 0.9, 12, WHITE, RAZOR, 0);
        }
        int n = 0;
        for (LivingEntity e : c.foes(h.add(f.scale(reach * 0.5)), reach * 0.75)) {
            Vec3 q = middle(e).subtract(h);
            if (n < 8 && q.normalize().dot(f) > 0.45 && q.length() < reach + 1.5) {
                n++;
                c.hurt(e, 11 + d.combo * 5);
                c.spray(middle(e), f.scale(0.2), 13, 5, 0.2, 14, RAZOR);
            }
        }
    }

    private static void ready(Cast c) {
        Divine d = Divine.of(c.p);
        d.nick = 15;
        Vec3 at = c.p.position();
        c.fx(Fx.TIMING, at, Vec3.ZERO, 2.4, 15, RAZOR, 14, c.p.getId());
        c.sound(SoundEvents.UI_BUTTON_CLICK.value(), at, 1.5, 1.8);
        c.act(16, t -> {
            // things that fly are stopped a hand's breadth away as well
            for (Projectile q : c.level.getEntitiesOfClass(Projectile.class, new AABB(c.p.position(), c.p.position()).inflate(3.5), x -> x.getOwner() != c.p)) {
                if (d.nick > 0) {
                    nick(c.p, q.getOwner() != null ? q.getOwner() : q);
                    q.discard();
                    return false;
                }
            }
            return d.nick > 0;
        });
    }

    /** At the very last moment. The later it's left, the better it goes. */
    public static void nick(ServerPlayer p, Entity by) {
        Divine d = Divine.of(p);
        if (d.nick <= 0) {
            return;
        }
        d.nick = 0;
        d.ward = Math.max(d.ward, 14);
        Cast c = new Cast(p, God.KAIROS);
        Vec3 was = p.position();
        c.fx(Fx.GHOST, was, Vec3.ZERO, 1, 26, RAZOR, 0, p.getId());
        c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), was, 4, 2);
        c.sound(SoundEvents.PLAYER_ATTACK_NODAMAGE, was, 3, 1.6);
        c.flash(was, 0.35, 8, 14, RAZOR);
        p.displayClientMessage(Component.translatable("theomachy.nick"), true);
        // it's ready again, for the next one
        if (d.god() == God.KAIROS) {
            d.wait[1] = Math.min(d.wait[1], 10);
        }
        d.ichor = Math.min(Divine.FULL, d.ichor + 10);
        LivingEntity e = by instanceof LivingEntity o && c.foe(o) ? o : null;
        if (e == null) {
            return;
        }
        Vec3 way = flat(e.position().subtract(was));
        if (e.distanceTo(p) < 24 && !(e instanceof Titan)) {
            // he was never where they hit
            Vec3 to = c.ground(e.position().add(way.scale(1.6 + e.getBbWidth() * 0.5)).add(0, 1, 0));
            if (Math.abs(to.y - e.getY()) < 3 && c.level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(to))) {
                float y = (float) (Mth.atan2(way.x, -way.z) * Mth.RAD_TO_DEG);
                p.connection.teleport(to.x, to.y, to.z, y, 0);
            }
        }
        for (LivingEntity o : c.foes(was, 12)) {
            // everyone else is still where they were a moment ago
            if (PowersNine.light(o)) {
                Moves.still(c, o, 24);
            }
        }
        c.later(4, () -> {
            c.fx(Fx.CUT, middle(e), way, 6, 14, WHITE, RAZOR, 0);
            c.fx(Fx.BLAST, middle(e), 2.4, 20, 9);
            c.sound(SoundEvents.TRIDENT_THUNDER, e.position(), 1.2, 2);
            c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 3, 0.7);
            c.hurt(e, 66);
        });
    }

    private static void timing(Cast c) {
        LivingEntity e = c.target(46, 3);
        if (e == null) {
            List<LivingEntity> l = c.foes(c.aim(46), 9);
            if (l.isEmpty()) {
                Divine.of(c.p).wait[2] = 14;
                c.sound(SoundEvents.UI_BUTTON_CLICK.value(), c.p.position(), 1, 0.6);
                return;
            }
            e = l.get(0);
        }
        LivingEntity o = e;
        int when = 32, life = 46;
        Divine d = Divine.of(c.p);
        c.fx(Fx.TIMING, middle(o), Vec3.ZERO, 5.5, life, RAZOR, when, o.getId());
        c.p.displayClientMessage(Component.translatable("theomachy.timing"), true);
        int[] at = { 0 };
        boolean[] out = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            if (out[0]) {
                return;
            }
            out[0] = true;
            int off = Math.abs(at[0] - when);
            if (!o.isAlive()) {
                return;
            }
            boolean perfect = off <= 3, good = off <= 8;
            Vec3 q = middle(o);
            c.fx(Fx.CUT, q, c.look(), perfect ? 13 : good ? 6 : 3, 16, perfect ? WHITE : RAZOR, SEA, 0);
            c.sound(perfect ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.PLAYER_ATTACK_SWEEP, q, 4, perfect ? 2 : 1.2);
            c.hurt(o, perfect ? 115 : good ? 46 : 14);
            if (perfect) {
                c.p.displayClientMessage(Component.translatable("theomachy.perfect"), true);
                c.fx(Fx.NOVA, q, 7, 18, RAZOR, SEA, 1);
                c.fx(Fx.SHOCK, o.position(), 9, 16, RAZOR, SEA, 1);
                c.flash(q, 0.5, 10, 40, WHITE);
                c.shake(q, 1.2, 12, 40);
                c.sound(SoundEvents.TRIDENT_THUNDER, q, 2, 1.8);
                for (LivingEntity x : c.foes(q, 6)) {
                    if (x != o) {
                        c.hurt(x, 34);
                    }
                }
            }
        };
        c.later(1, () -> {
            d.again(2, me[0]);
            d.wait[2] = 3;
        });
        c.act(life, t -> {
            at[0] = t;
            if (t < when && t % 8 == 0) {
                c.sound(SoundEvents.NOTE_BLOCK_HAT.value(), middle(o), 3, 0.8 + t * 0.02);
            }
            if (t == when) {
                c.sound(SoundEvents.NOTE_BLOCK_PLING.value(), middle(o), 3, 1.6);
            }
            if (t > 2 && !out[0] && (t >= life - 1 || !o.isAlive() || !d.waiting(2, me[0]))) {
                // it came, and it went
                d.done(2, me[0]);
                me[0].run();
            }
            return !out[0];
        });
    }

    // who can be caught off guard: from when, and until when
    private static final Map<UUID, long[]> OPEN = new HashMap<>();
    private static final int ROUND = 46, GAP = 18;

    /** Whether this is the moment to hit them. */
    static boolean open(LivingEntity e) {
        long[] o = OPEN.isEmpty() ? null : OPEN.get(e.getUUID());
        long now = e.level().getGameTime();
        return o != null && now < o[1] && now >= o[0] && (now - o[0]) % ROUND < GAP;
    }

    /** How much more it hurts them than it should, for whatever reason. Asked whenever anyone at all is hurt. */
    public static float exposed(LivingEntity e, Entity by) {
        float k = PowersFifteen.bare(e);
        if (by instanceof ServerPlayer p && open(e)) {
            k *= 3;
            Fx.CUT.at(p.serverLevel(), middle(e), p.getLookAngle(), 3.4, 12, WHITE, RAZOR, 0);
            p.level().playSound(null, e.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, net.minecraft.sounds.SoundSource.PLAYERS, 1.6f, 1.6f);
        }
        return k;
    }

    private static void openings(Cast c) {
        Vec3 at = c.p.position();
        int life = 300;
        long now = c.level.getGameTime();
        OPEN.values().removeIf(o -> o[1] < now);
        List<LivingEntity> l = Moves.first(c.foes(at, 30), 16);
        c.fx(Fx.SHOCK, at, 30, 24, RAZOR, SEA, 1);
        c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), at, 4, 1);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 4, 1.4);
        for (int i = 0; i < l.size(); i++) {
            LivingEntity e = l.get(i);
            // one after the other, so that there's always somebody
            long first = now + 8 + i * 11 % ROUND;
            OPEN.put(e.getUUID(), new long[] { first, now + life });
            c.hurt(e, 6);
            c.act(life, t -> {
                long n = c.level.getGameTime();
                if (n >= first && (n - first) % ROUND == 0) {
                    c.fx(Fx.TIMING, middle(e), Vec3.ZERO, 0, GAP, WHITE, 0, e.getId());
                    c.give(e, MobEffects.GLOWING, GAP, 0);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, GAP, 4);
                    c.sound(SoundEvents.NOTE_BLOCK_PLING.value(), e.position(), 1.4, 1.8);
                }
                return e.isAlive();
            });
        }
    }

    private static void moment(Cast c) {
        Vec3 at = c.p.position();
        int when = 76;
        double wide = 46;
        List<LivingEntity> l = c.foes(at, wide);
        c.sound(SoundEvents.BEACON_DEACTIVATE, at, 9, 0.5);
        c.sound(Reg.HEART.get(), at, 9, 0.7);
        c.fx(Fx.SHOCK, at, wide, 30, RAZOR, SEA, 1);
        int n = 0;
        for (LivingEntity e : l) {
            if (e instanceof Titan || !(e instanceof Mob)) {
                c.give(e, MobEffects.MOVEMENT_SLOWDOWN, when, 6);
            } else {
                Minds.lose(c, e, when + 30);
                Moves.still(c, e, when);
            }
            if (n++ < 22) {
                c.fx(Fx.TIMING, middle(e), Vec3.ZERO, 7, when + 4, RAZOR, when, e.getId());
            }
        }
        // whatever is in the air stays there
        List<Projectile> air = c.level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(wide), x -> x.getOwner() != c.p);
        c.act(when + 1, t -> {
            for (Projectile q : air) {
                q.setDeltaMovement(Vec3.ZERO);
                q.hurtMarked = true;
            }
            if (t % 20 == 0 && t < when) {
                c.sound(Reg.HEART.get(), c.p.position(), 7, 0.6 + t * 0.006);
            }
            if (t == when) {
                // now
                Vec3 q = c.p.position();
                air.forEach(Entity::discard);
                c.fx(Fx.CUT, at.add(0, 1.5, 0), turned(c.ahead(), 24), wide, 30, WHITE, RAZOR, 1);
                c.fx(Fx.CUT, at.add(0, 1.5, 0), turned(c.ahead(), -38), wide, 30, WHITE, RAZOR, 1);
                c.flash(q, 0.9, 12, 80, WHITE);
                c.shake(at, 2.2, 22, 80);
                c.sound(SoundEvents.TRIDENT_THUNDER, q, 10, 1.6);
                c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, q, 10, 0.5);
                c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), q, 8, 2);
                for (LivingEntity e : c.foes(at, wide + 3)) {
                    c.hurt(e, 125);
                    c.shove(e, new Vec3(c.r.nextGaussian() * 0.15, 0.5, c.r.nextGaussian() * 0.15));
                }
                // as thin as a hair, through trees and houses, and it's a moment before they notice
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                int r = 30, y = Mth.floor(at.y) + 2;
                if (Ruin.allowed(c.level)) {
                    for (int x = -r; x <= r; x++) {
                        for (int z = -r; z <= r; z++) {
                            if (x * x + z * z > r * r) {
                                continue;
                            }
                            BlockState b = c.level.getBlockState(p.set(Mth.floor(at.x) + x, y, Mth.floor(at.z) + z));
                            if (!b.isAir() && (Ruin.built(b) || b.is(BlockTags.LOGS) || b.is(BlockTags.LEAVES)) && Ruin.gives(c.level, p, b, 8)) {
                                Ruin.job(c.level, p.immutable(), k -> Ruin.gone(c.level, k));
                            }
                        }
                    }
                }
                c.later(16, () -> Ruin.topple(c.level, at, 28, 0.35, 0.3));
            }
            return true;
        });
    }

    static final Power[] KAIROS = {
        Power.of("snap", 4, 6, EDGE, PowersSixteen::edge),
        Power.of("poise", 1, 6, 60, PowersSixteen::ready),
        Power.of("point", 9, 14, 130, PowersSixteen::timing),
        Power.of("fan", 12, 16, 420, PowersSixteen::openings),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.75, 140, 0x8AA8A0), PowersSixteen::moment) };

    // --- Limos ---------------------------------------------------------------------------------------------------------------

    /** There's less and less of them. */
    static void hollow(Cast c, LivingEntity e, int ticks, double harm) {
        c.fx(Fx.THIN, e.position(), Vec3.ZERO, 0.5, ticks, 0, 0, e.getId());
        c.give(e, MobEffects.WEAKNESS, ticks, 2);
        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 1);
        c.act(ticks, t -> {
            if (t % 20 == 19) {
                c.hurt(e, harm);
                c.mend(c.p, harm * 0.25);
                c.fx(Fx.ORB, middle(e), c.p.position().add(0, 1.1, 0), 0.4, 14, BONE, 15, c.p.getId());
            }
            return e.isAlive();
        });
    }

    private static void gaunt(Cast c) {
        Vec3 h = c.hand(), at = c.aim(42);
        LivingEntity e = c.target(42, 3);
        c.fx(Fx.ORB, h, at, 1.1, Moves.flight(h, at, 2.0), BONE, 15, e == null ? 0 : e.getId());
        c.sound(SoundEvents.HUSK_AMBIENT, h, 2, 0.6);
        Moves.hurl(c, h, at, e, 2.0, 1.1, w -> {
            c.fx(Fx.BLAST, w, 2, 22, 2);
            c.sound(SoundEvents.SKELETON_HURT, w, 2, 0.6);
            for (LivingEntity o : Moves.first(c.foes(w, 3), 4)) {
                c.hurt(o, 10);
                hollow(c, o, 140, 5);
            }
        });
    }

    private static void eaten(Cast c) {
        Vec3 at = c.p.position();
        int life = 260;
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : Moves.first(c.foes(at, 30), 20)) {
            c.hurt(e, 8);
            if (e instanceof Mob && !(e instanceof Titan)) {
                l.add(e);
            } else {
                hollow(c, e, 160, 7);
            }
        }
        c.fx(Fx.SHOCK, at, 30, 26, BONE, DUST, 0);
        c.sound(SoundEvents.RAVAGER_AMBIENT, at, 5, 0.5);
        c.sound(SoundEvents.WOLF_GROWL, at, 5, 0.6);
        if (l.size() == 1) {
            hollow(c, l.get(0), 200, 9);
            return;
        }
        LivingEntity[] food = { null };
        c.act(life, t -> {
            l.removeIf(e -> !e.isAlive());
            if (l.size() < 2) {
                if (l.size() == 1) {
                    burst(c, l.get(0));
                }
                return false;
            }
            if (food[0] == null || !food[0].isAlive()) {
                // whoever is weakest
                food[0] = l.stream().min(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(l.get(0));
                c.fx(Fx.SHOCK, food[0].position(), 3.4, 16, BONE, DUST, 1);
                c.give(food[0], MobEffects.GLOWING, 80, 0);
                c.sound(SoundEvents.WOLF_GROWL, food[0].position(), 3, 0.7);
            }
            LivingEntity o = food[0];
            for (LivingEntity e : l) {
                if (e == o || !(e instanceof Mob m)) {
                    continue;
                }
                if (t % 10 == 0 && !Minds.spites(m, o)) {
                    Minds.spite(c, m, o, life - t);
                }
                double d = e.position().distanceTo(o.position());
                if (d > 2.6 && PowersNine.light(e)) {
                    Minds.steer(m, o.position().subtract(e.position()), 0.27);
                } else if ((t + e.getId()) % 16 == 0 && d < 4) {
                    m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    c.hurt(o, 8);
                    e.heal(2);
                    c.fx(Fx.SLASH, middle(o), flat(o.position().subtract(e.position())), 1.4, 7, WHITE, BONE, c.r.nextInt(120) - 60);
                    c.sound(SoundEvents.GENERIC_EAT, o.position(), 2.4, 0.6 + c.r.nextDouble() * 0.3);
                }
            }
            if (o.isAlive() && o instanceof Mob m) {
                Minds.lose(c, m, 6);
            }
            if (t == life - 1) {
                for (LivingEntity e : l) {
                    Minds.lose(c, e, 40);
                }
            }
            return c.p.isAlive();
        });
    }

    /** The last one left has eaten everybody else. It wasn't a good idea. */
    private static void burst(Cast c, LivingEntity e) {
        int swell = 40;
        Minds.lose(c, e, swell + 4);
        Moves.root(c, e, swell);
        c.fx(Fx.BLOAT, e.position(), Vec3.ZERO, 2.0, swell, BONE, 0, e.getId());
        c.sound(SoundEvents.PLAYER_BURP, e.position(), 4, 0.5);
        c.later(swell, () -> {
            if (e.isAlive()) {
                Vec3 q = middle(e);
                c.fx(Fx.BLAST, q, 4, 28, 2);
                c.fx(Fx.SHOCK, q, 7, 16, BONE, DUST, 0);
                c.sound(SoundEvents.PLAYER_BURP, q, 5, 0.7);
                c.sound(Reg.BOOM.get(), q, 4, 1.4);
                c.hurt(e, 70);
                c.hurt(q, 6, 24, 0.8);
            }
        });
    }

    private static boolean edible(BlockState b) {
        return b.is(BlockTags.LEAVES) || b.is(BlockTags.CROPS) || b.is(BlockTags.FLOWERS) || b.is(BlockTags.SAPLINGS) || b.is(Blocks.GRASS) || b.is(Blocks.TALL_GRASS) || b.is(Blocks.FERN) || b.is(Blocks.LARGE_FERN) || b.is(Blocks.VINE)
                || b.is(Blocks.HAY_BLOCK) || b.is(Blocks.MELON) || b.is(Blocks.PUMPKIN) || b.is(Blocks.CAKE) || b.is(Blocks.SUGAR_CANE) || b.is(Blocks.SWEET_BERRY_BUSH) || b.is(Blocks.BROWN_MUSHROOM) || b.is(Blocks.RED_MUSHROOM);
    }

    private static void breathe(Cast c) {
        int life = 76;
        double far = 26;
        c.fx(Fx.INHALE, c.p.position(), Vec3.ZERO, far, life, BONE, DUST, c.p.getId());
        c.sound(SoundEvents.ELYTRA_FLYING, c.p.position(), 3, 0.6);
        int[] had = { 0 };
        c.act(life, t -> {
            Vec3 h = c.eye(), d = c.look();
            if (t == 20 || t == 50) {
                c.sound(SoundEvents.ELYTRA_FLYING, h, 3, 0.5);
            }
            Set<LivingEntity> near = new HashSet<>();
            for (double s = 2; s < far; s += 3) {
                near.addAll(c.foes(h.add(d.scale(s)), 1.6 + s * 0.24));
            }
            for (LivingEntity e : near) {
                Vec3 in = h.add(0, -0.7, 0).subtract(e.position());
                double k = in.length();
                if (k > 2.8) {
                    if (e instanceof Mob m && PowersNine.light(e)) {
                        Minds.mute(m);
                        e.setDeltaMovement(in.normalize().scale(0.62).add(0, 0.05, 0));
                        e.hurtMarked = true;
                    } else {
                        c.shove(e, in.normalize().scale(0.12));
                    }
                } else if (t % 8 == 0) {
                    // a bite, while they're here
                    c.hurt(e, 16);
                    c.mend(c.p, 4);
                    c.p.getFoodData().eat(2, 0.6f);
                    c.sound(SoundEvents.GENERIC_EAT, h, 3, 0.5);
                    c.fx(Fx.SLASH, middle(e), d, 1.8, 8, BONE, DUST, c.r.nextInt(120) - 60);
                    had[0]++;
                }
            }
            if (Ruin.allowed(c.level)) {
                for (int i = 0; i < 44; i++) {
                    double s = 1.5 + c.r.nextDouble() * far;
                    Vec3 q = h.add(d.scale(s)).add(c.r.nextGaussian() * s * 0.14, c.r.nextGaussian() * s * 0.14, c.r.nextGaussian() * s * 0.14);
                    BlockPos p = BlockPos.containing(q);
                    BlockState b = c.level.getBlockState(p);
                    if (!b.isAir() && edible(b) && Ruin.gives(c.level, p, b, 3)) {
                        Ruin.gone(c.level, p);
                        had[0]++;
                        if (i % 4 == 0) {
                            c.fx(Fx.DEBRIS, Vec3.atCenterOf(p), h.subtract(q).normalize(), 0.8, 24, 0, 6, net.minecraft.world.level.block.Block.getId(b));
                        }
                    }
                }
            }
            if (t == life - 1) {
                // and it has to go somewhere
                c.sound(SoundEvents.PLAYER_BURP, h, 6, 0.4);
                c.sound(Reg.BOOM.get(), h, 3, 1.5);
                c.fx(Fx.SONIC, h.add(0, -0.2, 0), d.scale(18), 5, 20, BONE, DUST, 0);
                c.shake(h, 1, 12, 34);
                double harm = 22 + Math.min(40, had[0] * 0.6);
                for (LivingEntity e : c.foes(h, 18)) {
                    if (middle(e).subtract(h).normalize().dot(d) > 0.55 || e.distanceTo(c.p) < 3) {
                        c.hurt(e, harm);
                        c.shove(e, d.scale(1.3).add(0, 0.35, 0));
                    }
                }
            }
            return c.p.isAlive();
        });
    }

    private static void locusts(Cast c) {
        Vec3 at = c.spot(50), h = c.hand();
        int fly = Mth.clamp((int) (h.distanceTo(at) / 1.2), 6, 45), life = 200;
        double wide = 11;
        c.fx(Fx.SWARM, h, at.add(0, 2.4, 0), 6.5, fly + life, BONE, 1, 0);
        c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, h, 6, 1.7);
        c.act(fly + life, t -> {
            if (t < fly) {
                return true;
            }
            if (t % 12 == 0) {
                c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, at, 5, 1.8);
                c.sound(SoundEvents.CROP_BREAK, at, 5, 0.7 + c.r.nextDouble() * 0.4);
                for (LivingEntity e : c.foes(at.add(0, 1, 0), wide)) {
                    c.hurt(e, 7);
                    c.give(e, MobEffects.BLINDNESS, 40, 0);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1);
                    c.spray(middle(e), UP.scale(0.03), 14, 5, 0.4, 16, 0x8A8A3A);
                    if (e instanceof Mob) {
                        Minds.lose(c, e, 14);
                    }
                }
            }
            if (t % 8 == 0) {
                // they leave nothing. The ground, perhaps
                Ruin.each(c.level, c.about(at.add(0, 4, 0), wide * 0.7), 4.5, 7, (p, d) -> {
                    BlockState b = c.level.getBlockState(p);
                    if (edible(b) && Ruin.gives(c.level, p, b, 3) && c.r.nextInt(3) > 0) {
                        Ruin.gone(c.level, p);
                    } else if (b.is(Blocks.GRASS_BLOCK) && c.r.nextInt(5) == 0) {
                        Ruin.put(c.level, p, Blocks.DIRT.defaultBlockState(), 2);
                    }
                });
            }
            return true;
        });
    }

    private static void year(Cast c) {
        Vec3 at = c.spot(46);
        int shut = 90, life = 190;
        double wide = 34, high = 11;
        c.fx(Fx.RIBS, at, Vec3.ZERO, high, life, BONE, DUST, shut);
        c.fx(Fx.SHOCK, at, wide, 40, BONE, DUST, 0);
        c.fx(Fx.CRACK, at, 12, 240, DUST, 0, 0);
        c.shake(at, 1.4, 60, 70);
        c.sound(Reg.QUAKE.get(), at, 12, 0.6);
        c.sound(SoundEvents.HUSK_AMBIENT, at, 12, 0.3);
        c.act(life, t -> {
            if (t % 6 == 0 && t < shut) {
                // nothing will grow here for a long time
                double r = wide * (t + 6.0) / shut;
                for (int i = 0; i < 4; i++) {
                    Vec3 q = c.ground(at.add(turned(new Vec3(r * (0.5 + c.r.nextDouble() * 0.5), 0, 0), c.r.nextInt(360))).add(0, 12, 0));
                    Ruin.wither(c.level, q, 5, 0.9);
                    Ruin.parch(c.level, q, 5, 0.5);
                }
            }
            if (t % 20 == 10) {
                for (LivingEntity e : Moves.first(c.foes(at, wide), 26)) {
                    if (t == 10) {
                        c.fx(Fx.THIN, e.position(), Vec3.ZERO, 0.4, life + 60, 0, 0, e.getId());
                    }
                    c.give(e, MobEffects.WEAKNESS, 60, 3);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
                    c.hurt(e, 7);
                    c.mend(c.p, 2);
                }
            }
            if (t < shut && t > 16) {
                for (LivingEntity e : c.foes(at, wide)) {
                    Vec3 d = at.subtract(e.position()).multiply(1, 0, 1);
                    if (PowersFifteen.led(e) && d.length() > 3.4) {
                        // it's the smell of food. There isn't any
                        Minds.lose(c, e, 6);
                        Minds.steer((Mob) e, d, 0.30);
                    } else if (!PowersFifteen.led(e) && d.length() > 5) {
                        c.shove(e, flat(d).scale(0.05));
                    }
                }
            }
            if (t == shut) {
                c.fx(Fx.SHOCK, at, 20, 24, BONE, DUST, 0);
                c.fx(Fx.BLAST, at.add(0, 2, 0), 8, 40, 2);
                c.shake(at, 3, 26, 80);
                c.sound(SoundEvents.SKELETON_DEATH, at, 14, 0.4);
                c.sound(Reg.BOOM.get(), at, 12, 0.7);
                for (LivingEntity e : c.foes(at.add(0, 2, 0), high * 0.85)) {
                    c.hurt(e, 120);
                    if (PowersNine.light(e)) {
                        Moves.root(c, e, 60);
                    }
                }
                Ruin.crater(c.level, at, 4, 0.5, 20, 0);
            }
            if (t > shut && t % 14 == 0) {
                c.sound(SoundEvents.GENERIC_EAT, at, 8, 0.3);
                for (LivingEntity e : c.foes(at.add(0, 2, 0), high * 0.8)) {
                    c.hurt(e, 15);
                    c.mend(c.p, 4);
                }
            }
            return true;
        });
    }

    static final Power[] LIMOS = {
        Power.of("point", 9, 8, 34, PowersSixteen::gaunt),
        Power.of("pull", 13, 18, 320, PowersSixteen::eaten),
        Power.of("breathe", 10, 14, 170, PowersSixteen::breathe),
        Power.of("scatter", 11, 16, 250, PowersSixteen::locusts),
        Power.of("ascend", 50, 60, 880, c -> c.sky(c.p.position(), 0.55, 230, 0x8A8248), PowersSixteen::year) };

    // --- Momus ---------------------------------------------------------------------------------------------------------------

    /** Whatever they meant to do to somebody, it's been done to them. */
    public static void backfire(Mob by, UUID lord, float amount) {
        if (!(by.level() instanceof net.minecraft.server.level.ServerLevel level) || level.getServer().getPlayerList().getPlayer(lord) == null) {
            return;
        }
        Cast c = new Cast(level.getServer().getPlayerList().getPlayer(lord), God.MOMUS);
        Vec3 at = middle(by);
        c.fx(Fx.WORD, at.add(0, 1.2, 0), at.add(c.r.nextGaussian(), 3.4, c.r.nextGaussian()), 0.9, 26, LAUGH, MOTLEY, 0);
        c.fx(Fx.BLAST, at, 1.6, 16, 2);
        c.sound(SoundEvents.WITCH_CELEBRATE, at, 2, 1.3);
        c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, at, 2, 1.2);
        c.shove(by, new Vec3(-by.getLookAngle().x * 0.6, 0.45, -by.getLookAngle().z * 0.6));
        c.hurt(by, Math.max(12, amount * 3));
    }

    private static void ha(Cast c) {
        for (int i = 0; i < 3; i++) {
            int k = i;
            c.later(i * 6, () -> {
                Vec3 h = c.eye().add(0, -0.1, 0), to = c.aim(38);
                LivingEntity e = c.target(38, 2.4);
                int fly = Moves.flight(h, to, 1.7);
                c.fx(Fx.WORD, h.add(c.look().scale(0.9)), to, 1.0 + k * 0.25, fly + 4, k % 2 == 0 ? LAUGH : 0xFFB06A, MOTLEY, 0);
                c.sound(SoundEvents.WITCH_CELEBRATE, h, 2.4, 0.9 + k * 0.15);
                Moves.hurl(c, h, to, e, 1.7, 1.3, w -> {
                    c.fx(Fx.SHOCK, w, 3 + k, 12, LAUGH, MOTLEY, 1);
                    c.sound(SoundEvents.SLIME_BLOCK_HIT, w, 3, 0.8 + k * 0.2);
                    for (LivingEntity o : c.foes(w, 2.4 + k * 0.4)) {
                        c.hurt(o, 8 + k * 3);
                        c.shove(o, flat(w.subtract(h)).scale(0.35).add(0, 0.3, 0));
                    }
                });
            });
        }
    }

    private static void fools(Cast c) {
        Vec3 at = c.aim(34);
        int life = 280;
        List<LivingEntity> l = Moves.first(c.foes(at, 16), 16);
        c.fx(Fx.BEAM, c.hand(), at, 0.5, 12, LAUGH, MOTLEY, 0);
        c.fx(Fx.SHOCK, c.ground(at), 16, 20, LAUGH, MOTLEY, 1);
        c.sound(SoundEvents.WITCH_CELEBRATE, at, 5, 0.7);
        for (LivingEntity e : l) {
            c.hurt(e, 7);
            if (!(e instanceof Mob m)) {
                c.give(e, MobEffects.CONFUSION, 200, 0);
                c.give(e, MobEffects.WEAKNESS, 200, 2);
                continue;
            }
            Minds.fool(c, e, life);
            c.fx(Fx.FOOL, e.position(), Vec3.ZERO, 1, life, MOTLEY, LAUGH, e.getId());
        }
    }

    private static void house(Cast c) {
        // past his elbow, and then at whatever he's looking at
        Vec3 a = c.ground(c.p.position().subtract(c.ahead().scale(9)).add(c.side().scale(-4)).add(0, 3, 0)), to = c.aim(60).subtract(a).multiply(1, 0, 1), f = to.length() > 16 ? to.normalize() : c.ahead(), way = f.scale(58);
        int life = 62;
        c.fx(Fx.CART, a, way, 1, life, MOTLEY, LAUGH, 0);
        c.sound(SoundEvents.MINECART_RIDING, a, 6, 0.5);
        c.sound(SoundEvents.WITCH_CELEBRATE, c.p.position(), 4, 0.8);
        Set<LivingEntity> had = new HashSet<>();
        c.act(life, t -> {
            Vec3 q = c.ground(a.add(way.scale((t + 1.0) / life)).add(0, 3, 0));
            if (t % 2 == 0) {
                Ruin.smash(c.level, q.add(f.scale(3.4)).add(0, 3.2, 0), 3.4, 7, f, false);
            }
            for (LivingEntity e : c.foes(q.add(0, 1.6, 0).add(f.scale(1.2)), 4.4)) {
                if (had.add(e)) {
                    c.hurt(e, 42);
                    c.shove(e, f.scale(1.3).add(c.side().scale(c.r.nextBoolean() ? 0.7 : -0.7)).add(0, 0.7, 0));
                    c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, e.position(), 3, 0.6);
                    PowersNine.tumble(c, e, 16, 0.6);
                }
            }
            if (t % 9 == 0) {
                c.sound(SoundEvents.WOOD_BREAK, q, 4, 0.7);
                c.shake(q, 0.6, 9, 34);
                c.fx(Fx.SHOCK, q, 5, 14, STONE, 0, 0);
            }
            if (t == life - 1) {
                // he never said it had brakes
                Vec3 m = q.add(0, 2.4, 0);
                c.fx(Fx.BLAST, m, 6, 36, 2);
                c.fx(Fx.SHOCK, q, 13, 20, STONE, 0, 0);
                c.fx(Fx.DEBRIS, m, UP.scale(1), 0.8, 60, 0, 60, net.minecraft.world.level.block.Block.getId(Blocks.BRICKS.defaultBlockState()));
                c.fx(Fx.DEBRIS, m, UP.scale(1), 0.9, 60, 0, 50, net.minecraft.world.level.block.Block.getId(Blocks.OAK_PLANKS.defaultBlockState()));
                c.shake(q, 1.8, 18, 60);
                c.sound(Reg.BOOM.get(), q, 7, 1);
                c.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, q, 7, 0.6);
                c.hurt(m, 7, 38, 1.2);
                Ruin.crater(c.level, q, 2.6, 0.4, 10, 0);
            }
            return true;
        });
    }

    /** They can't stop laughing, and they can't do anything else either. */
    private static void helpless(Cast c, LivingEntity e, int ticks, double harm) {
        if (!PowersFifteen.led(e)) {
            c.give(e, MobEffects.WEAKNESS, ticks, 2);
            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
            c.hurt(e, harm * 3);
            return;
        }
        Minds.lose(c, e, ticks);
        int off = c.r.nextInt(8);
        c.act(ticks, t -> {
            if (!(e instanceof Mob m) || !e.isAlive()) {
                return false;
            }
            Minds.mute(m);
            e.setDeltaMovement(0, (t + off) % 8 == 0 && e.onGround() ? 0.24 : e.getDeltaMovement().y, 0);
            e.hurtMarked = true;
            m.setXRot((t + off) % 16 < 8 ? 38 : -24);
            if ((t + off) % 12 == 0) {
                c.hurt(e, harm);
                c.sound(SoundEvents.WITCH_CELEBRATE, e.position(), 1.2, 0.8 + c.r.nextDouble() * 0.9);
                if (c.r.nextInt(3) == 0) {
                    Vec3 h = e.position().add(0, e.getBbHeight() + 0.3, 0);
                    c.fx(Fx.WORD, h, h.add(c.r.nextGaussian() * 0.8, 1.6, c.r.nextGaussian() * 0.8), 0.45, 22, LAUGH, MOTLEY, 0);
                }
            }
            return true;
        });
    }

    private static void stock(Cast c) {
        LivingEntity e = c.target(44, 3);
        if (e == null) {
            List<LivingEntity> n = c.foes(c.aim(44), 10);
            e = n.isEmpty() ? null : n.get(0);
        }
        Vec3 at = e != null ? e.position() : c.spot(40);
        LivingEntity o = e;
        c.fx(Fx.PROP, at.add(0, 16, 0), at.add(0, 1.6, 0), 1.7, 16, LAUGH, 40, Moves.MASK + Moves.FALL);
        c.sound(SoundEvents.WITCH_CELEBRATE, at, 5, 0.6);
        c.later(16, () -> {
            c.fx(Fx.SHOCK, at, 7, 16, LAUGH, MOTLEY, 0);
            c.sound(SoundEvents.ANVIL_LAND, at, 3, 1.4);
            c.sound(SoundEvents.SLIME_BLOCK_FALL, at, 5, 0.6);
            c.shake(at, 0.8, 10, 30);
            c.hurt(at.add(0, 0.6, 0), 2.6, 24, 0.3);
            if (o != null && o.isAlive() && Small.can(o)) {
                // they've never felt so small
                Small.shrink(c, o, 220);
                c.sound(SoundEvents.PUFFER_FISH_BLOW_OUT, o.position(), 4, 1.4);
                if (PowersFifteen.led(o)) {
                    // it would rather be anywhere else
                    c.act(200, t -> {
                        Minds.lose(c, o, 6);
                        if (t > 20) {
                            Minds.steer((Mob) o, o.position().subtract(c.p.position()).add(0.01, 0, 0), 0.22);
                        }
                        return o.isAlive();
                    });
                }
            }
            // and everyone saw
            for (LivingEntity x : Moves.first(c.foes(at, 18), 16)) {
                if (x != o) {
                    helpless(c, x, 130, 4);
                }
            }
        });
    }

    private static double claws(LivingEntity e) {
        AttributeInstance a = e.getAttribute(Attributes.ATTACK_DAMAGE);
        return a == null ? 4 : Mth.clamp(a.getValue(), 3, 26);
    }

    private static void last(Cast c) {
        Vec3 f = c.ahead(), at = c.ground(c.p.position().add(f.scale(17)).add(0, 6, 0)), up = at.add(0, 11, 0);
        int every = 20, times = 9, life = 20 + every * times;
        double wide = 46;
        c.fx(Fx.PROP, up, Vec3.ZERO, 6.5, life + 2, LAUGH, 0, Moves.MASK + Moves.HOLD);
        c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 4, 40, LAUGH, MOTLEY, 0);
        c.sound(Reg.GATE.get(), at, 6, 0.8);
        c.act(life + 16, t -> {
            if (t > 20 && t < life + 12) {
                // they'd like to know what's so funny
                for (LivingEntity e : c.foes(at, wide)) {
                    Vec3 d = at.subtract(e.position()).multiply(1, 0, 1);
                    if (PowersFifteen.led(e) && d.length() > 7 && e.onGround()) {
                        Minds.steer((Mob) e, d, 0.17);
                    }
                }
            }
            if (t >= 20 && t < life && (t - 20) % every == 0) {
                int n = (t - 20) / every;
                c.sound(SoundEvents.WITCH_CELEBRATE, up, 14, 0.5 + n * 0.04);
                c.shake(up, 0.8, 10, 70);
                c.fx(Fx.SHOCK, at, wide, 22, n % 2 == 0 ? LAUGH : 0xFFB06A, MOTLEY, 1);
                for (int i = 0; i < 6; i++) {
                    Vec3 d = turned(new Vec3(24, 0, 0), i * 60 + n * 22);
                    c.fx(Fx.WORD, up.add(d.scale(0.15)), up.add(d).add(0, c.r.nextInt(8) - 5, 0), 3.2, 30, (i + n) % 2 == 0 ? LAUGH : 0xFFB06A, MOTLEY, 0);
                }
                for (LivingEntity e : Moves.first(c.foes(at, wide), 26)) {
                    // everything they've ever done to anybody
                    if (e instanceof Mob m) {
                        Minds.lose(c, e, every + 2);
                        m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    }
                    c.hurt(e, 5 + claws(e) * 1.4);
                    c.shove(e, new Vec3(c.r.nextGaussian() * 0.25, 0.42, c.r.nextGaussian() * 0.25));
                    c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, e.position(), 1.4, 1.1);
                }
            }
            if (t == life) {
                c.fx(Fx.PROP, up, at.add(0, 3, 0), 6.5, 14, LAUGH, 60, Moves.MASK + Moves.FALL);
            }
            if (t == life + 14) {
                c.fx(Fx.BLAST, at.add(0, 2, 0), 11, 44, 2);
                c.fx(Fx.SHOCK, at, 30, 28, LAUGH, MOTLEY, 0);
                c.fx(Fx.CRACK, at, 9, 200, MOTLEY, 0, 0);
                c.shake(at, 3, 28, 90);
                c.sound(Reg.BOOM.get(), at, 13, 0.6);
                c.sound(SoundEvents.WITCH_CELEBRATE, at, 13, 0.4);
                c.hurt(at.add(0, 1, 0), 16, 120, 1.6);
                for (LivingEntity e : c.foes(at, wide)) {
                    if (e.position().distanceTo(at) > 16) {
                        c.hurt(e, 40);
                    }
                }
                Ruin.crater(c.level, at, 6, 0.6, 24, 0);
            }
            return true;
        });
    }

    static final Power[] MOMUS = {
        Power.of("laugh", 10, 9, 36, PowersSixteen::ha),
        Power.of("point", 9, 16, 300, PowersSixteen::fools),
        Power.of("sweep", 12, 16, 210, PowersSixteen::house),
        Power.of("laugh", 10, 18, 280, PowersSixteen::stock),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.4, 240, 0xD87A3A), PowersSixteen::last) };

    private PowersSixteen() {
    }
}
