package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The nine Muses, Aristaeus who keeps bees, and Epimetheus, who only ever thought of things afterwards. */
public final class PowersFifteen {
    private static final int ROSE = 0xFF9AC8, CREAM = 0xFFE4B8, PLUM = 0xB84A7E, TEARS = 0x9AC8FF, HONEY = 0xFFB428, WAX = 0xFFDC6A, DUSK = 0xD0B4F0, SHADE = 0x5E4A74, HOPE = 0xFFF2C8, WHITE = 0xFFFFFF, CLAY = 0xC87A4A;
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

    /** Which way that is, in degrees, for the things that look where they're told to. */
    static int degrees(Vec3 d) {
        return (int) Math.round(Math.toDegrees(Math.atan2(d.x, d.z)));
    }

    /** Whether they can be made to do things: not a Titan, not a person, not too big. */
    static boolean led(LivingEntity e) {
        return e instanceof Mob && !(e instanceof Titan) && PowersNine.light(e);
    }

    static void face(Mob m, Vec3 way) {
        float y = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
        m.setYRot(y);
        m.yBodyRot = y;
        m.setYHeadRot(y);
    }

    /** Carried there through the air, in one curve. */
    static void carry(Cast c, LivingEntity e, Vec3 to, int ticks, double high) {
        Vec3 from = e.position();
        c.act(ticks + 1, t -> {
            double k = Math.min(1, (t + 1.0) / ticks);
            k = k * k * (3 - 2 * k);
            Vec3 q = from.lerp(to, k).add(0, Math.sin(k * Math.PI) * high, 0);
            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0;
            if (e instanceof Mob m) {
                Minds.mute(m);
            }
            e.teleportTo(q.x, q.y, q.z);
            return e.isAlive() && t < ticks;
        });
    }

    // --- the Muses -----------------------------------------------------------------------------------------------------------

    private static void masks(Cast c) {
        LivingEntity e = c.target(44, 2);
        Vec3 h = c.hand(), to = e != null ? middle(e) : c.aim(44), s = c.side();
        c.sound(SoundEvents.TRIDENT_THROW, h, 2, 1.2);
        for (int i = 0; i < 2; i++) {
            boolean sad = i == 1;
            c.later(i * 5, () -> {
                Vec3 a = c.hand().add(s.scale(sad ? -0.9 : 0)), b = e != null && e.isAlive() ? middle(e) : to;
                c.fx(Fx.PROP, a, b, 0.62, Moves.flight(a, b, 2.1), sad ? TEARS : CREAM, 0, (sad ? Moves.TRAGEDY : Moves.COMEDY) + Moves.SPIN);
                Moves.hurl(c, a, b, e, 2.1, 0.9, w -> {
                    c.fx(Fx.BLAST, w, 1.6, 18, sad ? 3 : 6);
                    c.sound(sad ? SoundEvents.NOTE_BLOCK_BASS.value() : SoundEvents.NOTE_BLOCK_BELL.value(), w, 3, sad ? 0.6 : 1.7);
                    for (LivingEntity o : c.foes(w, 2.2)) {
                        c.hurt(o, 9);
                        if (sad) {
                            // everything is too much to bear, and it's raining, but only on them
                            c.give(o, MobEffects.MOVEMENT_SLOWDOWN, 100, 3);
                            c.give(o, MobEffects.WEAKNESS, 100, 2);
                            c.act(80, t -> {
                                if (t % 4 == 0) {
                                    c.spray(o.position().add(0, o.getBbHeight() + 0.9, 0), new Vec3(0, -0.12, 0), 2, 5, 0.35, 16, TEARS);
                                }
                                if (t % 20 == 19) {
                                    c.hurt(o, 3);
                                }
                                return o.isAlive();
                            });
                        } else if (PowersNine.light(o)) {
                            // they laugh until their sides hurt, and hop about while they do it
                            for (int k = 0; k < 4; k++) {
                                c.later(4 + k * 12, () -> {
                                    if (o.isAlive()) {
                                        o.setDeltaMovement(c.r.nextGaussian() * 0.12, 0.44, c.r.nextGaussian() * 0.12);
                                        o.hurtMarked = true;
                                        c.hurt(o, 4);
                                        c.spray(middle(o).add(0, 0.6, 0), UP.scale(0.14), 13, 6, 0.3, 20, CREAM);
                                        c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), o.position(), 1.6, 1.2 + c.r.nextDouble() * 0.7);
                                    }
                                });
                            }
                        }
                    }
                });
            });
        }
    }

    // the tune they dance to: which note on each half beat
    private static final double[] TUNE = { 0.75, 1.0, 1.19, 1.0, 1.33, 1.19, 1.5, 1.19, 1.33, 1.0, 1.19, 0.89, 1.0, 1.19, 1.5, 2.0 };

    /** One beat of a dance: everybody does the same step at the same time. */
    static void step(Cast c, List<LivingEntity> l, Vec3 f, int t, int beat) {
        Vec3 s = new Vec3(-f.z, 0, f.x);
        int bar = t / beat % 8, in = t % beat;
        for (LivingEntity e : l) {
            if (!e.isAlive() || !(e instanceof Mob m)) {
                continue;
            }
            Minds.mute(m);
            Vec3 way = switch (bar) {
                case 0, 4 -> s;
                case 1, 5 -> s.scale(-1);
                case 2 -> f;
                case 6 -> f.scale(-1);
                default -> Vec3.ZERO;
            };
            double go = 0.34 * Math.sin(Math.PI * (in + 0.5) / beat);
            boolean turn = bar == 3 || bar == 7;
            Vec3 v = e.getDeltaMovement();
            // a hop on every beat, a high one with the turn
            e.setDeltaMovement(way.x * go, in == 0 && e.onGround() ? turn ? 0.42 : 0.20 : v.y, way.z * go);
            e.hurtMarked = true;
            face(m, turn ? turned(f, 360.0 * in / beat) : turned(f, 16 * Math.sin(Math.PI * 2 * in / beat)));
        }
    }

    private static void dance(Cast c) {
        Vec3 at = c.p.position(), f = c.ahead().scale(-1);
        int beat = 10, life = 176;
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : c.foes(at, 20)) {
            if (led(e)) {
                Moves.rouse(e);
                Moves.wake(e);
                Minds.lose(c, e, life + 6);
                l.add(e);
            } else {
                c.hurt(e, 18);
                c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 3);
                c.give(e, MobEffects.WEAKNESS, 120, 2);
            }
        }
        c.fx(Fx.FLOOR, at, Vec3.ZERO, 15, life, ROSE, PLUM, beat);
        c.act(life, t -> {
            step(c, l, f, t, beat);
            if (t % (beat / 2) == 0) {
                c.sound(Reg.LYRE.get(), at, 3, TUNE[t / (beat / 2) % TUNE.length]);
            }
            if (t % beat == 0) {
                c.sound(t / beat % 2 == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM.value() : SoundEvents.NOTE_BLOCK_HAT.value(), at, 4, 1);
                c.fx(Fx.SHOCK, at, 16, 14, t / beat % 2 == 0 ? ROSE : CREAM, PLUM, 1);
                for (LivingEntity e : l) {
                    if (!e.isAlive()) {
                        continue;
                    }
                    // nobody can stop, and nobody can keep it up for ever
                    c.hurt(e, 1.4 + t * 0.022);
                    if (t % (beat * 2) == 0) {
                        c.spray(e.position().add(0, e.getBbHeight() + 0.5, 0), UP.scale(0.10), 20 + c.r.nextInt(2), 1, 0.2, 26, CREAM);
                    }
                }
            }
            if (t == life - 1) {
                c.sound(SoundEvents.NOTE_BLOCK_PLING.value(), at, 5, 1);
                c.fx(Fx.SHOCK, at, 22, 18, WHITE, ROSE, 1);
                for (LivingEntity e : l) {
                    if (e.isAlive()) {
                        c.fx(Fx.BLAST, middle(e), 1.8, 18, 6);
                        c.hurt(e, 22);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 4);
                    }
                }
            }
            return c.p.isAlive();
        });
    }

    private static void sing(Cast c) {
        Vec3 at = c.aim(40);
        List<LivingEntity> l = Moves.first(c.foes(at, 13), 8);
        c.sound(Reg.CHOIR.get(), at, 5, 1.5);
        c.fx(Fx.BEAM, c.hand(), at, 0.4, 12, ROSE, CREAM, 0);
        int every = 14, life = every * 8;
        for (int i = 0; i < l.size(); i++) {
            LivingEntity e = l.get(i);
            int part = i;
            Minds.lose(c, e, life + 4);
            c.act(life, t -> {
                if (!e.isAlive()) {
                    return false;
                }
                if (e instanceof Mob m && led(e)) {
                    // hands on their hearts, chins up
                    Minds.mute(m);
                    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                    m.setXRot(-28);
                }
                if (t % every != part % 4 * 2) {
                    return true;
                }
                List<LivingEntity> near = c.foes(e.position(), 9);
                near.remove(e);
                Vec3 h = e.position().add(0, e.getBbHeight() * 0.86, 0), d = near.isEmpty() ? turned(new Vec3(0, 0, 1), c.r.nextInt(360)) : middle(near.get(c.r.nextInt(near.size()))).subtract(h).normalize();
                if (e instanceof Mob m && led(e)) {
                    face(m, flat(d));
                }
                c.fx(Fx.SONIC, h, d.scale(9), 2.0, 14, part % 2 == 0 ? ROSE : CREAM, PLUM, 0);
                c.sound(part % 2 == 0 ? SoundEvents.NOTE_BLOCK_FLUTE.value() : SoundEvents.NOTE_BLOCK_CHIME.value(), h, 3, TUNE[(t / every * 2 + part * 2) % TUNE.length]);
                c.spray(h.add(0, 0.4, 0), UP.scale(0.10), 20 + c.r.nextInt(2), 1, 0.2, 28, CREAM);
                for (LivingEntity o : near) {
                    if (middle(o).subtract(h).normalize().dot(d) > 0.6) {
                        c.hurt(o, 8);
                        c.shove(o, d.scale(0.18));
                    }
                }
                c.hurt(e, 5);
                return true;
            });
        }
    }

    private static void play(Cast c) {
        Vec3 at = c.spot(40), f = flat(at.subtract(c.p.position())), s = new Vec3(-f.z, 0, f.x);
        int life = 210, on = 20;
        List<LivingEntity> cast = new ArrayList<>();
        for (LivingEntity e : c.foes(at.add(0, 1, 0), 15)) {
            if (led(e) && cast.size() < 10) {
                cast.add(e);
            } else {
                c.hurt(e, 22);
            }
        }
        // the front of the stage is towards whoever paid for it
        c.fx(Fx.PROP, at, UP.scale(5.6), 1, life, degrees(f.scale(-1)), 0, Moves.THEATRE + Moves.RISE);
        c.fx(Fx.SHOCK, at, 9, 20, CREAM, PLUM, 0);
        c.shake(at, 0.8, 16, 40);
        c.sound(Reg.QUAKE.get(), at, 3, 1.5);
        c.sound(Reg.HORN.get(), at, 4, 1.4);
        Vec3 front = at.subtract(f.scale(1.6));
        Vec3[] mark = new Vec3[cast.size()];
        for (int i = 0; i < cast.size(); i++) {
            // two sides, facing each other
            mark[i] = c.ground(front.add(s.scale((i % 2 == 0 ? -1 : 1) * (2.0 + i / 2 * 0.35))).subtract(f.scale(i / 2 * 1.5 - 1.2)).add(0, 1, 0));
            Moves.rouse(cast.get(i));
            Moves.wake(cast.get(i));
            Minds.lose(c, cast.get(i), life);
            carry(c, cast.get(i), mark[i], on, 3);
        }
        c.act(life - 20, t -> {
            if (t < on) {
                return true;
            }
            int turn = (t - on) / 14, in = (t - on) % 14;
            for (int i = 0; i < cast.size(); i++) {
                LivingEntity e = cast.get(i);
                if (!e.isAlive() || !(e instanceof Mob m)) {
                    continue;
                }
                int other = i % 2 == 0 ? i + 1 : i - 1;
                LivingEntity o = other < cast.size() && cast.get(other).isAlive() ? cast.get(other) : null;
                Vec3 foe = s.scale(i % 2 == 0 ? 1 : -1);
                boolean mine = (turn + i) % 2 == 0;
                Minds.mute(m);
                face(m, foe);
                // step in, strike, step back: they've rehearsed it
                double k = mine ? Math.sin(Math.PI * in / 14) * 1.1 : 0;
                Vec3 q = mark[i].add(foe.scale(k));
                e.setDeltaMovement(new Vec3(q.x - e.getX(), Math.min(0.1, Math.max(-0.4, q.y - e.getY())), q.z - e.getZ()).scale(0.6));
                e.hurtMarked = true;
                if (mine && in == 7) {
                    m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    LivingEntity hit = o != null ? o : e;
                    c.fx(Fx.SLASH, middle(hit), foe, 1.6, 8, WHITE, ROSE, c.r.nextInt(120) - 60);
                    c.sound(SoundEvents.PLAYER_ATTACK_STRONG, hit.position(), 1.6, 1);
                    // it isn't a real sword, but it is a real fight; and whoever has nobody to fight dies all the same, at length
                    c.hurt(hit, 13);
                }
            }
            if ((t - on) % 28 == 0) {
                c.sound(Reg.LYRE.get(), at, 3, 0.8 + 0.1 * (turn % 5));
            }
            if (t == life - 21) {
                c.sound(SoundEvents.PLAYER_LEVELUP, at, 3, 0.8);
                c.sound(Reg.CHOIR.get(), at, 5, 1.6);
                // flowers for the actors. With the pots
                for (int k = 0; k < 5; k++) {
                    c.spray(at.add(s.scale(k * 2 - 4)).add(0, 6, 0), new Vec3(0, -0.1, 0), 4, 26, 1.2, 60, WHITE);
                }
                for (LivingEntity e : cast) {
                    if (e.isAlive()) {
                        c.fx(Fx.BLAST, middle(e), 2.4, 24, 6);
                        c.hurt(e, 34);
                        c.shove(e, new Vec3(c.r.nextGaussian() * 0.2, 0.5, c.r.nextGaussian() * 0.2));
                    }
                }
            }
            return true;
        });
    }

    private static void nine(Cast c) {
        int every = 24, life = every * 9 + 30;
        c.fx(Fx.CHORUS, c.p.position(), Vec3.ZERO, 5.2, life, ROSE, c.p.getId(), 9);
        c.sound(Reg.CHOIR.get(), c.p.position(), 12, 1.2);
        for (int i = 0; i < 9; i++) {
            int k = i;
            c.later(6 + i * every, () -> {
                Vec3 at = c.p.position();
                List<LivingEntity> l = Moves.first(c.foes(at, 34), 18);
                c.sound(Reg.LYRE.get(), at, 6, TUNE[k]);
                c.fx(Fx.SHOCK, at, 34, 20, k % 2 == 0 ? ROSE : CREAM, PLUM, 1);
                switch (k) {
                    // Calliope, whose poems are long and full of spears
                    case 0 -> l.forEach(e -> {
                        Vec3 a = middle(e).add(c.r.nextGaussian() * 3, 22, c.r.nextGaussian() * 3);
                        c.fx(Fx.PROP, a, middle(e), 1.4, 12, CREAM, 14, Moves.SPEAR + Moves.FALL);
                        c.later(12, () -> {
                            c.hurt(e, 22);
                            c.fx(Fx.SHOCK, e.position(), 3, 12, CREAM, 0, 0);
                            c.sound(SoundEvents.TRIDENT_HIT_GROUND, e.position(), 2, 0.8);
                        });
                    });
                    // Clio, who writes it all down, and reads it back to them
                    case 1 -> l.forEach(e -> {
                        c.fx(Fx.GHOST, e.position(), Vec3.ZERO, 1, 24, CREAM, 0, e.getId());
                        c.later(8, () -> c.hurt(e, 22));
                        c.sound(SoundEvents.BOOK_PAGE_TURN, e.position(), 3, 0.8);
                    });
                    // Euterpe, with two flutes
                    case 2 -> {
                        for (int j = 0; j < 8; j++) {
                            c.fx(Fx.SONIC, at.add(0, 1.4, 0), turned(new Vec3(26, 0, 0), j * 45), 4, 18, ROSE, CREAM, 0);
                        }
                        c.sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), at, 8, 1.6);
                        for (LivingEntity e : l) {
                            c.hurt(e, 18);
                            c.shove(e, flat(e.position().subtract(at)).scale(0.8).add(0, 0.3, 0));
                        }
                    }
                    // Thalia, who's funny
                    case 3 -> l.forEach(e -> {
                        c.hurt(e, 16);
                        c.shove(e, new Vec3(c.r.nextGaussian() * 0.15, 1.05, c.r.nextGaussian() * 0.15));
                        c.sound(SoundEvents.SLIME_JUMP, e.position(), 2, 0.8);
                        c.spray(middle(e), UP.scale(0.2), 13, 8, 0.3, 24, CREAM);
                    });
                    // Melpomene, who isn't
                    case 4 -> l.forEach(e -> {
                        c.hurt(e, 24);
                        e.setDeltaMovement(0, -1.6, 0);
                        e.hurtMarked = true;
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 5);
                        c.fx(Fx.CRACK, e.position(), 1.8, 70, TEARS, 0, 0);
                        c.spray(middle(e).add(0, 1.6, 0), new Vec3(0, -0.15, 0), 2, 14, 0.5, 24, TEARS);
                    });
                    // Terpsichore
                    case 5 -> {
                        List<LivingEntity> d = new ArrayList<>();
                        for (LivingEntity e : l) {
                            if (led(e)) {
                                Minds.lose(c, e, 50);
                                d.add(e);
                            } else {
                                c.hurt(e, 20);
                            }
                        }
                        Vec3 f = c.ahead().scale(-1);
                        c.act(48, t -> {
                            step(c, d, f, t, 6);
                            if (t % 12 == 0) {
                                d.forEach(e -> c.hurt(e, 6));
                                c.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), at, 4, 1);
                            }
                            return true;
                        });
                    }
                    // Erato: it hurts
                    case 6 -> l.forEach(e -> {
                        c.fx(Fx.PROP, middle(e).add(0, 1.4, 0), Vec3.ZERO, 0.8, 22, ROSE, 0, Moves.HEART + Moves.HOLD);
                        c.sound(Reg.HEART.get(), e.position(), 3, 1);
                        c.later(20, () -> {
                            c.fx(Fx.BLAST, middle(e), 2.4, 20, 6);
                            c.hurt(e, 24);
                        });
                    });
                    // Polyhymnia, who sings to the gods. That's you
                    case 7 -> {
                        c.fx(Fx.PILLAR, at, new Vec3(0, 34, 0), 2.4, 34, CREAM, ROSE, 0);
                        c.sound(Reg.CHOIR.get(), at, 8, 1);
                        c.mend(c.p, 60);
                        Divine d = Divine.of(c.p);
                        d.ichor = Math.min(Divine.FULL, d.ichor + 30);
                        l.forEach(e -> c.hurt(e, 14));
                    }
                    // Urania has the last word, and it comes from a long way up
                    default -> {
                        c.sky(at, 0.4, 60, 0x2A2450);
                        for (int j = 0; j < Math.max(6, l.size()); j++) {
                            LivingEntity e = l.isEmpty() ? null : l.get(j % l.size());
                            c.later(j * 2, () -> {
                                Vec3 b = e != null ? e.position() : c.ground(c.about(at, 24).add(0, 10, 0)), a = b.add(14, 40, c.r.nextGaussian() * 9);
                                c.fx(Fx.ORB, a, b, 1.6, 14, CREAM, 13, 0);
                                c.later(14, () -> {
                                    c.fx(Fx.NOVA, b.add(0, 1, 0), 5, 18, CREAM, ROSE, 1);
                                    c.fx(Fx.SHOCK, b, 6, 14, ROSE, CREAM, 0);
                                    c.hurt(b.add(0, 1, 0), 4, 36, 0.8);
                                    c.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, b, 5, 0.8);
                                    Ruin.crater(c.level, b, 2, 0.5, 8, 0);
                                });
                            });
                        }
                    }
                }
            });
        }
    }

    static final Power[] MUSES = {
        Power.of("fan", 12, 8, 32, PowersFifteen::masks),
        Power.of("dance", 10, 18, 260, PowersFifteen::dance),
        Power.of("conduct", 12, 14, 170, PowersFifteen::sing),
        Power.of("raise", 22, 18, 300, PowersFifteen::play),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.35, 270, 0xC87AA8), PowersFifteen::nine) };

    // --- Aristaeus -----------------------------------------------------------------------------------------------------------

    // who has honey on them, and until when: bees go for them first, and harder
    private static final Map<UUID, Long> STICKY = new HashMap<>();

    static void clear() {
        STICKY.clear();
        BARE.clear();
    }

    private static boolean sticky(LivingEntity e) {
        Long t = STICKY.get(e.getUUID());
        return t != null && t > e.level().getGameTime();
    }

    private static void smear(Cast c, LivingEntity e, int ticks) {
        long now = c.level.getGameTime();
        STICKY.values().removeIf(t -> t < now);
        STICKY.put(e.getUUID(), now + ticks);
    }

    /** Bees, on their way to somebody. When there's nothing left of them to sting, they find somebody else. */
    static void bees(Cast c, Vec3 from, LivingEntity e, double size, int stay, int hops) {
        int fly = Mth.clamp((int) (from.distanceTo(middle(e)) / 1.1), 4, 50);
        c.fx(Fx.SWARM, from, middle(e), size, fly + stay, HONEY, 0, e.getId());
        c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, from, 3, 1);
        boolean[] on = { true };
        c.act(fly + stay, t -> {
            if (!on[0]) {
                return false;
            }
            if (!e.isAlive() || e.position().distanceTo(c.p.position()) > 120) {
                on[0] = false;
                if (hops > 0) {
                    List<LivingEntity> l = c.foes(e.position(), 24);
                    l.remove(e);
                    l.sort((a, b) -> Boolean.compare(sticky(b), sticky(a)));
                    if (!l.isEmpty()) {
                        bees(c, middle(e), l.get(0), size, stay, hops - 1);
                    }
                }
                return false;
            }
            if (t >= fly && (t - fly) % 9 == 0) {
                c.hurt(e, sticky(e) ? 9 : 5);
                c.give(e, MobEffects.POISON, 60, 1);
                c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1);
                c.sound(SoundEvents.BEE_STING, e.position(), 1.2, 0.9 + c.r.nextDouble() * 0.3);
                if (e instanceof Mob m && led(e) && (t - fly) % 27 == 0) {
                    // it isn't easy to think about anything else
                    Minds.lose(c, m, 14);
                    c.shove(e, turned(new Vec3(0.3, 0.1, 0), c.r.nextInt(360)));
                }
            }
            if (t % 30 == 0) {
                c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, e.position(), 2, 1);
            }
            return true;
        });
    }

    private static void swarm(Cast c) {
        LivingEntity e = c.target(48, 3);
        Vec3 h = c.hand(), at = c.aim(48);
        if (e == null) {
            List<LivingEntity> l = c.foes(at, 12);
            e = l.isEmpty() ? null : l.get(0);
        }
        if (e != null) {
            bees(c, h, e, 1.0, 110, 4);
        } else {
            c.fx(Fx.SWARM, h, at, 1.0, 60, HONEY, 0, 0);
            c.sound(SoundEvents.BEE_LOOP, h, 3, 1);
        }
    }

    private static void honey(Cast c) {
        Vec3 at = c.spot(42);
        double wide = 7;
        int fall = 16, life = 220;
        c.fx(Fx.HONEY, at, new Vec3(0, 11, 0), wide, life, HONEY, WAX, fall);
        c.sound(SoundEvents.HONEY_BLOCK_SLIDE, at, 5, 0.6);
        c.act(life, t -> {
            if (t < fall) {
                return true;
            }
            if (t == fall) {
                c.sound(SoundEvents.HONEY_BLOCK_BREAK, at, 6, 0.6);
                c.fx(Fx.SHOCK, at, wide, 14, HONEY, WAX, 1);
                c.hurt(at.add(0, 0.5, 0), wide, 14, 0);
            }
            double r = wide * Math.min(1, 0.4 + (t - fall) / 24.0);
            for (LivingEntity e : c.foes(at.add(0, 0.8, 0), r)) {
                smear(c, e, 100);
                if (e.getY() - at.y < 2.2) {
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 24, 6);
                    c.give(e, MobEffects.JUMP, 24, 200);
                    if (!(e instanceof Titan)) {
                        // every step takes as long as three
                        Vec3 v = e.getDeltaMovement();
                        e.setDeltaMovement(v.x * 0.35, Math.min(0, v.y), v.z * 0.35);
                    }
                }
                if (t % 20 == 0) {
                    c.hurt(e, 5);
                    c.spray(middle(e), new Vec3(0, -0.03, 0), 2, 5, 0.3, 26, HONEY);
                    c.sound(SoundEvents.HONEY_BLOCK_STEP, e.position(), 1.4, 0.8);
                }
            }
            if (t % 10 == 0 && c.p.position().distanceTo(at) < wide + 1) {
                // it's good for you
                c.mend(c.p, 2);
                c.p.getFoodData().eat(1, 0.3f);
            }
            return true;
        });
    }

    private static void dogs(Cast c) {
        Vec3 at = c.spot(44);
        double from = 21, to = 4.2;
        int in = 70, life = 100;
        c.fx(Fx.DOGS, at, new Vec3(to, in, 0), from, life, WAX, 0, 6);
        c.sound(SoundEvents.WOLF_GROWL, at, 5, 1);
        c.sound(Reg.HORN.get(), c.p.position(), 3, 1.7);
        c.act(life, t -> {
            double r = Mth.lerp(Math.min(1, t / (double) in), from, to);
            for (LivingEntity e : c.foes(at, from + 2)) {
                Vec3 d = at.subtract(e.position()).multiply(1, 0, 1);
                if (led(e)) {
                    if (d.length() > r - 1.5) {
                        // back with the others
                        Minds.lose(c, e, 6);
                        Minds.steer((Mob) e, d, d.length() > r + 1 ? 0.40 : 0.24);
                    } else {
                        Minds.lose(c, e, 6);
                    }
                } else if (d.length() > r) {
                    c.shove(e, flat(d).scale(0.07));
                }
                if (t % 12 == 0 && Math.abs(d.length() - r) < 2.6) {
                    c.hurt(e, 6);
                    c.sound(SoundEvents.WOLF_HURT, e.position(), 1.2, 0.8);
                }
            }
            if (t % 11 == 0) {
                c.sound(SoundEvents.WOLF_AMBIENT, at.add(turned(new Vec3(r, 0, 0), c.r.nextInt(360))), 3, 0.9 + c.r.nextDouble() * 0.3);
            }
            if (t >= in && t % 10 == 0) {
                for (LivingEntity e : c.foes(at.add(0, 0.8, 0), to + 2)) {
                    c.hurt(e, 14);
                    c.fx(Fx.SLASH, middle(e), turned(new Vec3(1, 0, 0), c.r.nextInt(360)), 1.6, 8, WHITE, WAX, c.r.nextInt(120) - 60);
                    c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 1.4, 0.8);
                }
            }
            return true;
        });
    }

    private static void hive(Cast c) {
        Vec3 h = c.hand(), at = c.aim(46);
        int fly = Moves.flight(h, at, 1.5);
        c.fx(Fx.PROP, h, at, 1.15, fly, WAX, 0, Moves.HIVE + Moves.SPIN);
        c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, h, 3, 0.6);
        c.sound(SoundEvents.BEEHIVE_WORK, h, 4, 0.8);
        Moves.hurl(c, h, at, null, 1.5, 1.2, w -> {
            c.fx(Fx.BLAST, w, 4, 28, 4);
            c.spray(w, UP.scale(0.2), 2, 40, 0.8, 50, HONEY);
            c.spray(w, UP.scale(0.25), 14, 30, 0.6, 50, 0xD8A048);
            c.sound(SoundEvents.BEEHIVE_EXIT, w, 6, 0.8);
            c.sound(SoundEvents.WOOD_BREAK, w, 5, 0.7);
            c.shake(w, 0.7, 10, 30);
            c.hurt(w, 5, 24, 0.8);
            List<LivingEntity> l = Moves.first(c.foes(w, 24), 9);
            for (LivingEntity e : l) {
                smear(c, e, 200);
                bees(c, w, e, 0.9, 130, 1);
            }
            for (int i = l.size(); i < 3; i++) {
                c.fx(Fx.SWARM, w, w.add(c.r.nextGaussian() * 5, 3, c.r.nextGaussian() * 5), 0.9, 90, HONEY, 0, 0);
            }
        });
    }

    private static void queen(Cast c) {
        Vec3 at = c.spot(52);
        int when = 56, life = 120;
        c.fx(Fx.QUEEN, at.add(0, 17, 0).subtract(c.ahead().scale(7)), at, 1, life, HONEY, WAX, when);
        c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, at, 14, 0.4);
        c.act(life, t -> {
            if (t % 14 == 0) {
                c.sound(SoundEvents.BEE_LOOP_AGGRESSIVE, at, 12, 0.4);
                c.shake(at, 0.25, 14, 40);
            }
            if (t < when && t % 2 == 0) {
                // the wind from her wings holds them down
                for (LivingEntity e : c.foes(at, 13)) {
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 10, 4);
                }
            }
            if (t == when) {
                c.fx(Fx.SHOCK, at, 24, 26, WAX, HONEY, 0);
                c.fx(Fx.BLAST, at.add(0, 1, 0), 9, 40, 4);
                c.fx(Fx.CRACK, at, 7, 160, HONEY, 0, 0);
                c.fx(Fx.RIPPLE, at, 14, 26, 8);
                c.shake(at, 2.6, 26, 70);
                c.sound(Reg.BOOM.get(), at, 10, 0.8);
                c.sound(SoundEvents.BEE_STING, at, 10, 0.4);
                c.hurt(at.add(0, 1, 0), 9, 130, 1.5);
                Ruin.crater(c.level, at, 5.5, 0.8, 30, 0);
                for (LivingEntity e : c.foes(at, 20)) {
                    c.give(e, MobEffects.POISON, 200, 3);
                    c.give(e, MobEffects.WITHER, 100, 1);
                }
            }
            if (t == when + 6) {
                // and she hasn't come alone
                List<LivingEntity> l = Moves.first(c.foes(at, 44), 16);
                for (LivingEntity e : l) {
                    smear(c, e, 240);
                    bees(c, at.add(c.r.nextGaussian() * 6, 14, c.r.nextGaussian() * 6), e, 1.3, 180, 2);
                }
            }
            return true;
        });
    }

    static final Power[] ARISTAEUS = {
        Power.of("point", 9, 9, 44, PowersFifteen::swarm),
        Power.of("cast", 19, 14, 180, PowersFifteen::honey),
        Power.of("blow", 12, 14, 170, PowersFifteen::dogs),
        Power.of("hurl", 16, 18, 250, PowersFifteen::hive),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.4, 200, 0xE0A030), PowersFifteen::queen) };

    // --- Epimetheus ----------------------------------------------------------------------------------------------------------

    // what was in it, and what colour it is
    private static final int[] EVILS = { 0x9AD04A, 0xFF4A5A, 0xA89878, 0xB07AFF, 0xFF8A2A, 0x4AE0A0 };

    /** One of the evils, on its way to somebody. */
    static void evil(Cast c, int what, Vec3 from, LivingEntity e, double size, double harm) {
        int fly = Mth.clamp((int) (from.distanceTo(middle(e)) / 1.0), 6, 60);
        c.fx(Fx.EVIL, from, middle(e), size, fly, EVILS[what], what, e.getId());
        c.later(fly, () -> {
            if (!e.isAlive()) {
                return;
            }
            Vec3 at = middle(e);
            c.fx(Fx.BLAST, at, 1.6 + size * 0.5, 20, 7);
            c.spray(at, UP.scale(0.06), 15, 10, 0.4, 34, EVILS[what]);
            c.sound(SoundEvents.VEX_CHARGE, at, 2, 0.7 + what * 0.12);
            c.hurt(e, harm);
            if (!e.isAlive()) {
                return;
            }
            switch (what) {
                // sickness, and whoever stands near them gets it as well
                case 0 -> c.act(140, t -> {
                    if (t % 20 == 0) {
                        for (LivingEntity o : Moves.first(c.foes(e.position(), 3.5), 5)) {
                            c.hurt(o, 5);
                            c.give(o, MobEffects.WITHER, 40, 1);
                            c.spray(middle(o), UP.scale(0.05), 15, 5, 0.3, 26, EVILS[0]);
                        }
                    }
                    return e.isAlive();
                });
                // spite
                case 1 -> {
                    List<LivingEntity> l = c.foes(e.position(), 16);
                    l.remove(e);
                    if (e instanceof Mob m && !l.isEmpty()) {
                        LivingEntity o = l.get(0);
                        Minds.spite(c, m, o, 140);
                        c.fx(Fx.THREAD, at, middle(o), 0.05, 30, EVILS[1], o.getId(), e.getId());
                        c.act(140, t -> {
                            if (t % 16 == 8 && o.isAlive() && e.position().distanceTo(o.position()) < 3.5) {
                                c.hurt(o, 9);
                                c.fx(Fx.SLASH, middle(o), flat(o.position().subtract(e.position())), 1.5, 8, WHITE, EVILS[1], 30);
                            }
                            return e.isAlive() && o.isAlive();
                        });
                    } else {
                        c.hurt(e, harm * 0.6);
                    }
                }
                // toil: as if they had a mountain on their back
                case 2 -> {
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 160, 5);
                    c.give(e, MobEffects.WEAKNESS, 160, 2);
                    c.act(120, t -> {
                        if (t % 24 == 12) {
                            c.hurt(e, 6);
                            c.sound(SoundEvents.CHAIN_STEP, e.position(), 1.6, 0.6);
                        }
                        return e.isAlive();
                    });
                }
                // fear: anywhere but here
                case 3 -> c.act(80, t -> {
                    if (led(e)) {
                        Minds.lose(c, e, 6);
                        Minds.steer((Mob) e, e.position().subtract(c.p.position()).add(0.01, 0, 0), 0.34);
                    }
                    if (t % 20 == 10) {
                        c.hurt(e, 5);
                    }
                    return e.isAlive();
                });
                // fever
                case 4 -> {
                    e.setSecondsOnFire(7);
                    c.act(130, t -> {
                        if (t % 16 == 0) {
                            c.hurt(e, 5);
                        }
                        return e.isAlive();
                    });
                }
                // envy: they'd rather have what you have, and it's you who has what they had
                default -> {
                    c.give(e, MobEffects.WEAKNESS, 160, 3);
                    c.fx(Fx.ORB, at, c.p.position().add(0, 1.2, 0), 0.7, 18, EVILS[5], 13, c.p.getId());
                    c.hurt(e, harm * 0.7);
                    c.mend(c.p, 8);
                }
            }
        });
    }

    private static void oneOut(Cast c) {
        LivingEntity e = c.target(46, 3);
        int what = c.r.nextInt(6);
        Vec3 h = c.hand();
        c.sound(SoundEvents.DECORATED_POT_BREAK, h, 2, 1.3);
        c.sound(SoundEvents.VEX_AMBIENT, h, 2, 0.8);
        c.p.displayClientMessage(Component.translatable("theomachy.evil." + what), true);
        if (e == null) {
            Vec3 to = c.aim(46);
            int fly = Mth.clamp((int) h.distanceTo(to), 6, 60);
            c.fx(Fx.EVIL, h, to, 1, fly, EVILS[what], what, 0);
            c.later(fly, () -> {
                c.fx(Fx.BLAST, to, 2, 20, 7);
                c.hurt(to, 3, 14, 0.4);
            });
            return;
        }
        evil(c, what, h, e, 1, 15);
    }

    // who has had everything taken off them that they were given to look after themselves with, and until when
    private static final Map<UUID, Long> BARE = new HashMap<>();

    /** How much harder it hits them for having no hide to speak of. */
    public static float bare(LivingEntity e) {
        Long t = BARE.isEmpty() ? null : BARE.get(e.getUUID());
        return t != null && t > e.level().getGameTime() ? 1.75f : 1;
    }

    private static void takeBack(Cast c) {
        Vec3 at = c.p.position();
        int life = 240;
        List<LivingEntity> l = Moves.first(c.foes(at, 26), 16);
        c.fx(Fx.SHOCK, at, 26, 24, DUSK, SHADE, 1);
        c.sound(SoundEvents.ILLUSIONER_CAST_SPELL, at, 4, 0.8);
        long now = c.level.getGameTime();
        BARE.values().removeIf(t -> t < now);
        for (LivingEntity e : l) {
            BARE.put(e.getUUID(), now + life);
            c.hurt(e, 10);
            c.give(e, MobEffects.WEAKNESS, life, 3);
            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, life, 2);
            // claws, hide and speed: three things they won't be needing
            for (int k = 0; k < 3; k++) {
                int n = k;
                c.later(3 + k * 5, () -> c.fx(Fx.ORB, middle(e).add(0, 0.3 * n, 0), c.p.position().add(0, 1.2, 0), 0.5, 20, n == 0 ? 0xFF9A6A : n == 1 ? 0xC8B89A : 0x9AE8FF, 13, c.p.getId()));
            }
            c.act(life, t -> {
                if (t % 16 == 0) {
                    c.spray(middle(e), new Vec3(0, -0.02, 0), 14, 3, 0.3, 24, 0xC8B89A);
                }
                return e.isAlive();
            });
        }
        if (!l.isEmpty()) {
            int n = Math.min(3, (l.size() - 1) / 3);
            c.give(c.p, MobEffects.DAMAGE_BOOST, life, n);
            c.give(c.p, MobEffects.DAMAGE_RESISTANCE, life, Math.min(2, n));
            c.give(c.p, MobEffects.MOVEMENT_SPEED, life, 1 + n);
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.2, life, DUSK, SHADE, c.p.getId());
            c.mend(c.p, l.size() * 2);
        }
    }

    private static void trap(Cast c) {
        Vec3 at = c.spot(40);
        int open = 14, shut = 110, burst = 156;
        c.fx(Fx.JAR, at, Vec3.ZERO, 3.0, burst, CLAY, shut, open);
        c.sound(SoundEvents.DECORATED_POT_PLACE, at, 5, 0.6);
        c.fx(Fx.SHOCK, at, 4, 12, DUSK, 0, 0);
        List<LivingEntity> in = new ArrayList<>();
        Set<LivingEntity> gone = new HashSet<>();
        c.act(burst + 1, t -> {
            if (t == open) {
                c.sound(SoundEvents.DECORATED_POT_HIT, at, 5, 0.6);
                c.fx(Fx.PILLAR, at.add(0, 2.6, 0), new Vec3(0, 7, 0), 0.5, shut - open, DUSK, SHADE, 0);
            }
            if (t >= open && t < shut) {
                for (LivingEntity e : c.foes(at, 22)) {
                    if (gone.contains(e)) {
                        continue;
                    }
                    Vec3 d = at.subtract(e.position()).multiply(1, 0, 1);
                    if (!led(e)) {
                        if (t % 20 == 0 && d.length() < 8) {
                            c.hurt(e, 9);
                        }
                        continue;
                    }
                    if (d.length() > 2.6) {
                        // there's no harm in just looking
                        Minds.lose(c, e, 6);
                        Minds.steer((Mob) e, d, 0.27);
                        continue;
                    }
                    if (in.size() >= 12 || shut - t < 14) {
                        continue;
                    }
                    gone.add(e);
                    in.add(e);
                    int left = burst - t + 4;
                    Minds.lose(c, e, left);
                    c.fx(Fx.TINY, e.position(), 0.16, left, 0, 0, e.getId());
                    c.sound(SoundEvents.ENDERMAN_TELEPORT, at, 3, 0.7);
                    c.spray(at.add(0, 3, 0), new Vec3(0, -0.1, 0), 15, 10, 0.5, 20, DUSK);
                    Vec3 mouth = at.add(0, 3.1, 0), from = e.position();
                    c.act(left, k -> {
                        if (!e.isAlive() || burst - t - k <= 0) {
                            return false;
                        }
                        if (e instanceof Mob m) {
                            Minds.mute(m);
                        }
                        // over the edge, and down
                        Vec3 q = k < 9 ? from.lerp(mouth, k / 9.0).add(0, Math.sin(k / 9.0 * Math.PI) * 0.9, 0) : at.add(0, 0.9 + Math.max(0, 2.2 - (k - 9) * 0.5), 0);
                        e.setDeltaMovement(Vec3.ZERO);
                        e.fallDistance = 0;
                        e.teleportTo(q.x, q.y, q.z);
                        return true;
                    });
                }
            }
            if (t == shut) {
                c.sound(SoundEvents.DECORATED_POT_HIT, at, 6, 0.4);
                c.sound(SoundEvents.CHEST_LOCKED, at, 5, 0.6);
            }
            if (t > shut && t < burst && t % 6 == 0) {
                c.sound(SoundEvents.DECORATED_POT_HIT, at, 4, 0.6 + c.r.nextDouble() * 0.5);
                for (LivingEntity e : in) {
                    c.hurt(e, 6);
                }
            }
            if (t == burst) {
                c.fx(Fx.BLAST, at.add(0, 1.6, 0), 5.5, 34, 7);
                c.fx(Fx.SHOCK, at, 13, 20, DUSK, SHADE, 0);
                c.spray(at.add(0, 1.6, 0), UP.scale(0.3), 14, 60, 0.8, 60, CLAY);
                c.shake(at, 1.4, 16, 44);
                c.sound(SoundEvents.DECORATED_POT_BREAK, at, 7, 0.6);
                c.sound(Reg.BOOM.get(), at, 5, 1.2);
                for (LivingEntity e : in) {
                    if (e.isAlive()) {
                        e.teleportTo(at.x, at.y + 1.8, at.z);
                        e.setDeltaMovement(turned(new Vec3(0.75, 0.75, 0), c.r.nextInt(360)));
                        e.hurtMarked = true;
                        PowersNine.tumble(c, e, 30, 0.8);
                    }
                }
                c.hurt(at.add(0, 1, 0), 6, 24, 0.9);
            }
            return true;
        });
    }

    private static void openIt(Cast c) {
        Vec3 f = c.ahead(), at = c.ground(c.p.position().add(f.scale(12)).add(0, 4, 0));
        int open = 34, shut = 250, life = 300;
        double high = 7.5;
        c.fx(Fx.JAR, at, Vec3.ZERO, high, life, CLAY, shut, open);
        c.sound(Reg.QUAKE.get(), at, 6, 0.8);
        c.shake(at, 1.2, 30, 60);
        c.act(life, t -> {
            Vec3 mouth = at.add(0, high * 1.02, 0);
            if (t == open) {
                c.fx(Fx.PILLAR, mouth, new Vec3(0, 50, 0), 3, shut - open, DUSK, SHADE, 0);
                c.fx(Fx.SHOCK, at, 40, 30, DUSK, SHADE, 0);
                c.shake(at, 2.6, 40, 90);
                c.flash(at, 0.5, 14, 60, DUSK);
                c.sound(Reg.BOOM.get(), at, 12, 0.5);
                c.sound(SoundEvents.WITHER_SPAWN, at, 8, 0.7);
                c.hurt(at.add(0, 2, 0), 12, 30, 1.4);
            }
            if (t >= open && t < shut) {
                if ((t - open) % 4 == 0) {
                    List<LivingEntity> l = c.foes(at, 52);
                    int k = (t - open) / 4;
                    if (!l.isEmpty()) {
                        // there's enough for everybody
                        evil(c, k % 6, mouth, l.get(k % l.size()), 1.7, 15);
                    }
                    if (k % 2 == 0) {
                        // and the rest go off to find somebody
                        Vec3 to = mouth.add(turned(new Vec3(40, 14 + c.r.nextInt(18), 0), c.r.nextInt(360)));
                        c.fx(Fx.EVIL, mouth, to, 1.7, 46, EVILS[k % 6], k % 6, 0);
                    }
                }
                if (t % 18 == 0) {
                    c.sound(SoundEvents.VEX_CHARGE, mouth, 8, 0.5 + c.r.nextDouble() * 0.5);
                    c.shake(at, 0.4, 18, 60);
                    Ruin.wither(c.level, c.ground(c.about(at, 30).add(0, 10, 0)), 6, 0.6);
                }
                if (t % 60 == 30) {
                    Ruin.topple(c.level, at, 26, 0.18, 0.4);
                }
            }
            if (t == shut) {
                // too late, as usual. But there was one left at the bottom
                c.sound(SoundEvents.DECORATED_POT_HIT, at, 9, 0.4);
                c.sound(Reg.CHOIR.get(), at, 9, 1.5);
                c.fx(Fx.SHOCK, at, 46, 26, HOPE, DUSK, 1);
                c.flash(at, 0.6, 16, 60, HOPE);
                for (LivingEntity e : c.foes(at, 46)) {
                    c.fx(Fx.PILLAR, e.position(), new Vec3(0, 14, 0), 0.7, 22, HOPE, DUSK, 0);
                    c.hurt(e, 60);
                }
                c.mend(c.p, 60);
                hope(c, 300);
            }
            return true;
        });
    }

    private static void hope(Cast c, int ticks) {
        Divine d = Divine.of(c.p);
        d.hope = Math.max(d.hope, ticks);
        c.fx(Fx.HOPE, c.p.position(), Vec3.ZERO, 1, ticks, HOPE, WAX, c.p.getId());
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, c.p.position(), 3, 1.6);
        c.act(ticks, t -> {
            if (d.hope <= 0) {
                return false;
            }
            if (t % 10 == 0) {
                // the worse it gets, the more of it there is
                double left = c.p.getHealth() / c.p.getMaxHealth();
                c.mend(c.p, 0.5 + 7 * (1 - left) * (1 - left));
            }
            return c.p.isAlive();
        });
    }

    static final Power[] EPIMETHEUS = {
        Power.of("lid", 12, 9, 36, PowersFifteen::oneOut),
        Power.of("pull", 13, 16, 260, PowersFifteen::takeBack),
        Power.of("plant", 17, 18, 260, PowersFifteen::trap),
        Power.of("bless", 20, 20, 520, c -> hope(c, 440)),
        Power.of("ascend", 50, 60, 900, c -> c.sky(c.p.position(), 0.65, 330, 0x3A2A4E), PowersFifteen::openIt) };

    private PowersFifteen() {
    }
}
