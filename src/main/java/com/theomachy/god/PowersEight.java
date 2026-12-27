package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import com.theomachy.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The Titans: Kronos, Atlas, Prometheus, Hyperion and Oceanus. What they do is bigger when they are. */
final class PowersEight {
    private static final int WHITE = 0xFFFFFF, GOLD = 0xFFE08A, OLD = 0xA8842A, STONE = 0xCFE0F4, SLATE = 0x6A7486, FIRE = 0xFFC27A, EMBER = 0xFF6A2A, LIGHT = 0xFFFBE0, DAWN = 0xFFD04A, SEA = 0x2A8AA8, FOAM = 0xC8F8F4;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersFour.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 d = v.multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : d.normalize();
    }

    /** How much bigger things are for someone as tall as a house. */
    private static double grown(Cast c) {
        return Math.sqrt(Divine.big(c.p));
    }

    // --- Kronos --------------------------------------------------------------------------------------------------------------

    /** Everything above the cut slides off. */
    private static void reap(Cast c, Vec3 at, Vec3 f, double reach, double harm, int tilt) {
        c.fx(Fx.SLASH, at, f, reach, 15, GOLD, OLD, tilt);
        c.fx(Fx.SLASH, at.add(0, 0.4, 0), f, reach * 0.8, 13, WHITE, GOLD, tilt);
        for (LivingEntity e : c.foes(at, reach)) {
            if (e.position().subtract(at).normalize().dot(f) > -0.2 || e.distanceTo(c.p) < 4) {
                c.hurt(e, harm);
                c.shove(e, f.scale(0.8).add(0, 0.35, 0));
            }
        }
        Vec3 mid = at.add(f.scale(reach * 0.5));
        Ruin.topple(c.level, mid.add(0, 2.5, 0), reach * 0.7, 0.7, 0.9);
        Ruin.smash(c.level, mid, Math.min(9, reach * 0.6), 2.2, f, false);
    }

    /** A foot out of the sky, as big as this. */
    private static void tread(Cast c, Vec3 at, double size, double harm) {
        c.fx(Fx.PROP, at.add(0, 40 + size * 4, 0), at, size, 13, 0xE8D8B0, 26, Moves.FOOT + Moves.FALL);
        c.sound(SoundEvents.PHANTOM_SWOOP, at, 4 + size, 0.4);
        c.later(13, () -> {
            c.fx(Fx.SHOCK, at, 8 + size * 3.4, 22, GOLD, OLD, 0);
            c.fx(Fx.RIPPLE, at, 5 + size * 2.2, 26, (int) (5 + size * 1.6));
            c.fx(Fx.BLAST, at.add(0, 1, 0), 3 + size * 1.4, 34, 2);
            c.fx(Fx.CRACK, at, 4 + size * 1.6, 140, GOLD, 0, 0);
            c.shake(at, 1.2 + size * 0.24, 20 + (int) size * 2, 50 + size * 7);
            c.sound(Reg.BOOM.get(), at, 6 + size, 0.95 - size * 0.04);
            c.sound(Reg.STEP.get(), at, 6 + size, 0.7);
            c.hurt(at, 2 + size * 1.5, harm, 1.3);
            Ruin.crater(c.level, at, 1 + size * 1.2, 0.35, 50, 0);
            Ruin.topple(c.level, at, 4 + size * 2.2, 0.75, 0.9);
        });
    }

    static final Power[] KRONOS = {
        Power.of("sweep", 12, 10, 26, c -> {
            double k = grown(c);
            Vec3 f = c.ahead(), at = c.p.position().add(0, 1.3 * Divine.big(c.p), 0);
            c.fx(Fx.PROP, at, f, 5.5 * k, 14, GOLD, c.r.nextBoolean() ? 5 : -5, Moves.HARPE + Moves.SWING);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 5, 0.35);
            c.sound(SoundEvents.TRIDENT_THROW, at, 4, 0.5);
            c.later(4, () -> {
                reap(c, at, f, 11 * k, 30, 3);
                c.shake(at, 1 * k, 12, 50);
                c.sound(Reg.BOOM.get(), at, 4, 1.1);
            });
        }),
        Power.of("beam_in", 9, 14, 110, c -> {
            // the way he did with his children
            Vec3 mouth = c.eye().add(c.look().scale(0.7 * Divine.big(c.p)));
            LivingEntity e = c.target(26 * grown(c), 3.4);
            CompoundTag s = Divine.store(c.p);
            c.sound(Reg.ROAR.get(), mouth, 3, 0.8);
            if (e == null) {
                return;
            }
            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 5);
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 20, GOLD, OLD, e.getId());
            c.act(26, t -> {
                if (!e.isAlive()) {
                    return false;
                }
                Vec3 to = c.eye().add(c.look().scale(0.8 * Divine.big(c.p)));
                Vec3 d = to.subtract(middle(e));
                boolean big = e instanceof Titan || e.getBbHeight() > 5.5 * Divine.big(c.p) / 1.8;
                if (d.length() < 1.8 * Divine.big(c.p) || t == 25 || big && t > 10) {
                    c.sound(SoundEvents.PLAYER_BURP, to, 4, 0.5);
                    c.sound(SoundEvents.GENERIC_EAT, to, 4, 0.5);
                    c.fx(Fx.BLAST, to, 1.6 * grown(c), 18, 4);
                    float had = e.getHealth();
                    boolean gone = !big && had <= 120 * c.might;
                    c.hurt(e, gone ? 4000 : 46);
                    if (gone) {
                        s.putInt("eaten", Math.min(12, s.getInt("eaten") + 1));
                        c.p.displayClientMessage(Component.translatable("theomachy.eaten", s.getInt("eaten")), true);
                    }
                    c.mend(c.p, Math.min(40, had * 0.5));
                    c.p.getFoodData().eat(8, 1);
                    c.give(c.p, MobEffects.DAMAGE_BOOST, 200, 1);
                    return false;
                }
                if (!big) {
                    e.setDeltaMovement(d.normalize().scale(Math.min(1.7, 0.4 + t * 0.12)));
                    e.hurtMarked = true;
                }
                return true;
            });
        }),
        Power.of("stomp", 17, 16, 90, c -> tread(c, c.spot(64), 5 * grown(c), 42)),
        Power.of("fury", 19, 18, 130, c -> {
            // up they come: first the stone they gave him, and then everyone else
            CompoundTag s = Divine.store(c.p);
            int n = s.getInt("eaten");
            s.putInt("eaten", 0);
            Vec3 a = c.eye().add(c.look().scale(Divine.big(c.p))), to = c.aim(80);
            double size = 2.4 * grown(c) + n * 0.45;
            c.sound(Reg.ROAR.get(), a, 8, 0.7);
            c.sound(SoundEvents.PLAYER_BURP, a, 6, 0.35);
            c.shake(a, 1.2, 14, 40);
            c.fx(Fx.PROP, a, to, size, Moves.flight(a, to, 2.1), WHITE, 0, Moves.BOULDER + Moves.SPIN);
            Moves.hurl(c, a, to, null, 2.1, 1 + size * 0.4, w -> {
                c.fx(Fx.BLAST, w, 4 + size * 1.5, 32, 2);
                c.fx(Fx.SHOCK, c.ground(w), 8 + size * 2.4, 20, GOLD, OLD, 0);
                c.shake(w, 1 + size * 0.2, 18, 60);
                c.sound(Reg.BOOM.get(), w, 7, 0.9);
                c.hurt(w, 3 + size * 1.1, 28 + n * 8, 1.5);
                Ruin.crater(c.level, w, 1.6 + size * 0.7, 0.8, 24, 0);
                Ruin.topple(c.level, w, 6 + size * 1.4, 0.6, 1.1);
            });
            for (int i = 0; i < n; i++) {
                c.later(4 + i * 3, () -> {
                    Vec3 b = c.eye().add(c.look().scale(Divine.big(c.p)));
                    List<LivingEntity> l = c.foes(c.aim(60), 16);
                    LivingEntity e = l.isEmpty() ? null : l.get(c.r.nextInt(l.size()));
                    Vec3 q = e != null ? middle(e) : c.aim(70).add(c.r.nextGaussian() * 4, c.r.nextGaussian(), c.r.nextGaussian() * 4);
                    c.fx(Fx.ORB, b, q, 1.3, Moves.flight(b, q, 2.3), GOLD, 12, e != null ? e.getId() : 0);
                    c.sound(SoundEvents.SOUL_ESCAPE, b, 5, 0.8);
                    Moves.hurl(c, b, q, e, 2.3, 1.4, w -> {
                        c.fx(Fx.BLAST, w, 4, 24, 4);
                        c.sound(SoundEvents.GENERIC_EXPLODE, w, 3, 1);
                        c.hurt(w, 3.6, 24, 0.9);
                        Ruin.crater(c.level, w, 2, 0.7, 8, 0);
                    });
                });
            }
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.85, 420, 0x4A3A14), c -> {
            Vec3 at = c.spot(80), f = c.ahead(), s = c.side();
            double wide = 38;
            c.sound(Reg.HORN.get(), at, 14, 0.4);
            c.sound(Reg.ROAR.get(), at, 14, 0.4);
            c.act(330, t -> {
                if (t > 6 && t < 210 && t % 16 == 0) {
                    // he walks across it
                    List<LivingEntity> l = c.foes(at, wide);
                    tread(c, c.ground(!l.isEmpty() && c.r.nextInt(3) > 0 ? l.get(c.r.nextInt(l.size())).position() : c.about(at, wide * 0.9).add(0, 20, 0)), 6 + c.r.nextDouble() * 5, 34);
                }
                if (t > 20 && t < 230 && t % 11 == 5) {
                    Vec3 q = c.ground(c.about(at, wide).add(0, 20, 0)), from = at.add(flat(q.subtract(at)).scale(-70)).add(0, 40, 0);
                    PowersThree.bomb(c, from, q, 2 + c.r.nextDouble() * 2);
                }
                for (int i = 0; i < 3; i++) {
                    int n = 226 + i * 28;
                    Vec3 way = i == 1 ? f.scale(-1) : f, mid = at.subtract(way.scale(16));
                    if (t == n) {
                        c.fx(Fx.PROP, mid.add(0, 3 + i * 2, 0), way, 24, 32, GOLD, i == 1 ? -4 : 4, Moves.HARPE + Moves.SWING);
                        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 16, 0.3);
                        c.sound(Reg.WAVE.get(), at, 14, 0.6);
                    }
                    if (t == n + 11) {
                        reap(c, mid.add(0, 3 + i, 0), way, 50, 44, i == 1 ? -4 : 4);
                        c.fx(Fx.SHOCK, at, 50, 28, GOLD, OLD, 0);
                        c.flash(at, 0.9, 14, 120, 0xFFF4C8);
                        c.shake(at, 3.4, 34, 130);
                        c.sound(Reg.BOOM.get(), at, 16, 0.5);
                        Ruin.topple(c.level, at.add(0, 3, 0), wide, 0.6, 1.4);
                    }
                }
                if (t == 312) {
                    tread(c, at, 17, 90);
                }
                return true;
            });
        }) };

    // --- Atlas ---------------------------------------------------------------------------------------------------------------

    /** The heavens go rolling over everything, from here to there. */
    private static void roll(Cast c, Vec3 a, Vec3 f, double far, double size, int life, double harm) {
        c.fx(Fx.PROP, a, a.add(f.scale(far)), size, life, STONE, 10, Moves.GLOBE + Moves.ROLL);
        Set<Integer> had = new HashSet<>();
        c.act(life, t -> {
            Vec3 q = c.ground(a.add(f.scale(far * (t + 1) / life)).add(0, 8, 0));
            for (LivingEntity e : c.foes(q.add(0, size * 0.6, 0), size + 0.6)) {
                if (had.add(e.getId())) {
                    c.hurt(e, harm);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 100, 4);
                    c.shove(e, f.scale(0.5).add(0, -0.6, 0));
                }
            }
            Ruin.smash(c.level, q.add(0, size, 0), size * 0.95, 8, f, false);
            if (t % 2 == 0) {
                // it leaves a road
                Ruin.crater(c.level, q, size * 0.62, 0.22, 20, 0);
            }
            if (t % 5 == 0) {
                c.fx(Fx.SHOCK, q, size * 2.4, 16, STONE, SLATE, 0);
                c.shake(q, 0.8 + size * 0.14, 10, 50 + size * 4);
                c.sound(Reg.BOOM.get(), q, 4 + size * 0.5, 0.8);
                Ruin.topple(c.level, q, size * 1.7, 0.4, 0.8);
            }
            return true;
        });
    }

    static final Power[] ATLAS = {
        Power.of("pound", 15, 11, 30, c -> {
            Vec3 at = c.spot(48);
            double size = 3.6 * grown(c);
            c.fx(Fx.PROP, at.add(0, 34, 0), at.add(0, size * 0.55, 0), size, 9, STONE, 18, Moves.FIST + Moves.FALL);
            c.later(9, () -> {
                c.fx(Fx.SHOCK, at, 8 + size * 2.6, 18, STONE, SLATE, 0);
                c.fx(Fx.BLAST, at.add(0, 1, 0), 3 + size, 28, 2);
                c.fx(Fx.CRACK, at, 4 + size * 1.2, 110, STONE, 0, 0);
                c.fx(Fx.RIPPLE, at, 5 + size * 1.6, 20, 9);
                c.shake(at, 1.2 + size * 0.2, 18, 60);
                c.sound(Reg.BOOM.get(), at, 7, 0.85);
                c.sound(SoundEvents.ANVIL_LAND, at, 3, 0.5);
                c.hurt(at, 2.6 + size * 1.1, 36, 1.4);
                Ruin.crater(c.level, at, 1.6 + size * 0.8, 0.6, 24, 0);
                Ruin.topple(c.level, at, 4 + size * 1.8, 0.6, 1);
            });
        }),
        Power.of("fan", 6, 18, 340, c -> {
            Net.clip(c.p, "bear", 114);
            Divine d = Divine.of(c.p);
            d.bear = 120;
            d.borne = 0;
            Vec3 at = c.p.position();
            c.sound(SoundEvents.IRON_GOLEM_REPAIR, at, 4, 0.4);
            c.sound(Reg.QUAKE.get(), at, 5, 1.2);
            c.fx(Fx.DOME, at, Vec3.ZERO, 2.6 * Divine.big(c.p), 120, STONE, SLATE, c.p.getId());
            c.fx(Fx.CRACK, at, 6, 130, STONE, 0, 0);
            c.give(c.p, MobEffects.MOVEMENT_SLOWDOWN, 116, 2);
            c.act(121, t -> {
                Vec3 q = c.p.position();
                if (t % 20 == 0 && t < 120) {
                    c.fx(Fx.SHOCK, q, 9, 16, STONE, SLATE, 0);
                    c.sound(SoundEvents.WARDEN_HEARTBEAT, q, 4, 0.5 + t * 0.003);
                    for (LivingEntity e : c.foes(q, 26)) {
                        // they can't help going for him
                        if (e instanceof Mob m) {
                            m.setTarget(c.p);
                        }
                    }
                }
                if (t == 120) {
                    // and he gives it all back
                    double had = Math.min(120, d.borne), k = 1 + had / 40;
                    d.bear = 0;
                    c.fx(Fx.SHOCK, q, 20 * k, 26, STONE, SLATE, 0);
                    c.fx(Fx.RIPPLE, q, 13 * k, 30, (int) (10 * k));
                    c.fx(Fx.BLAST, q.add(0, 2, 0), 7 * k, 36, 9);
                    c.flash(q, 0.5 * k, 14, 60, STONE);
                    c.shake(q, 1.6 * k, 28, 80);
                    c.sound(Reg.BOOM.get(), q, 10, 0.7);
                    c.hurt(q, 13 * k, 28 + had, 2.2);
                    Ruin.topple(c.level, q, 15 * k, 0.6, 1.5);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("raise", 22, 16, 110, c -> {
            Vec3 at = c.spot(50);
            List<LivingEntity> l = c.foes(at, 12);
            c.sound(Reg.QUAKE.get(), at, 8, 1);
            c.shake(at, 1.5, 50, 60);
            for (int i = 0; i < 9; i++) {
                double a = i * 2.4;
                Vec3 q = c.ground(i < l.size() ? l.get(i).position().add(0, 1, 0) : i == 0 ? at : c.about(at, 11).add(0, 6, 0));
                int high = 9 + c.r.nextInt(8);
                c.later(i * 3, () -> {
                    c.fx(Fx.DEBRIS, q, UP, 0.8, 80, 0, 24, Block.getId(Blocks.STONE.defaultBlockState()));
                    c.fx(Fx.SHOCK, q, 8, 14, STONE, SLATE, 0);
                    c.fx(Fx.CRACK, q, 3.4, 100, STONE, 0, 0);
                    c.sound(Reg.BOOM.get(), q, 5, 1.1);
                    c.hurt(q, 3, 24, 0.4);
                    c.foes(q, 3).forEach(e -> c.shove(e, UP.scale(1.9)));
                    if (!Ruin.allowed(c.level)) {
                        c.fx(Fx.SPIKES, q, 2.4, 160, STONE, SLATE, 1);
                    }
                    Ruin.pillar(c.level, q, high);
                });
            }
        }),
        Power.of("scoop", 13, 20, 170, c -> {
            Vec3 f = c.ahead();
            double size = 3.6 * grown(c);
            c.sound(Reg.QUAKE.get(), c.p.position(), 9, 0.8);
            roll(c, c.ground(c.p.position().add(f.scale(size + 2)).add(0, 4, 0)), f, 66, size, 62, 48);
        }),
        Power.of("slam", 17, 60, 900, c -> c.sky(c.p.position(), 0.9, 420, 0x101A38), c -> {
            Vec3 at = c.spot(80), f = c.ahead();
            int fall = 110;
            c.fx(Fx.SEAL, at.add(0, 60, 0), DOWN, 50, 120, STONE, 0x3A5AC8, 2);
            c.fx(Fx.PROP, at.add(0, 130, 0), at.add(0, 15, 0), 16, fall, STONE, 6, Moves.GLOBE + Moves.FALL);
            c.sound(Reg.CHOIR.get(), at, 14, 0.4);
            c.sound(Reg.QUAKE.get(), at, 14, 0.5);
            c.act(300, t -> {
                if (t < fall) {
                    if (t % 10 == 0) {
                        // everything under it feels it coming
                        double k = t / (double) fall;
                        c.shake(at, 0.6 + k * 1.8, 14, 110);
                        c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 14, 0.4);
                        for (LivingEntity e : c.foes(at, 34)) {
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 5);
                            c.hurt(e, 4);
                            c.shove(e, DOWN.scale(0.6));
                        }
                        Ruin.topple(c.level, at.add(0, 8, 0), 26, 0.16 + k * 0.2, 0.1);
                    }
                    if (t % 7 == 0) {
                        Vec3 q = c.ground(c.about(at, 44).add(0, 30, 0)), up = q.add(c.r.nextGaussian() * 9, 56, c.r.nextGaussian() * 9);
                        c.fx(Fx.ORB, up, q, 1.6, 12, STONE, 13, 0);
                        c.later(12, () -> {
                            c.fx(Fx.BLAST, q.add(0, 0.6, 0), 4, 24, 9);
                            c.sound(Reg.BOOM.get(), q, 3, 1.4);
                            c.hurt(q, 4, 16, 0.8);
                            Ruin.crater(c.level, q, 2, 0.8, 10, 0);
                        });
                    }
                }
                if (t == fall) {
                    c.fx(Fx.SHOCK, at, 66, 42, STONE, SLATE, 0);
                    c.fx(Fx.RIPPLE, at, 40, 46, 32);
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 24, 60, 2);
                    c.fx(Fx.CRACK, at, 28, 300, STONE, 0, 0);
                    c.flash(at, 1.3, 24, 160, 0xE8F2FF);
                    c.shake(at, 5, 60, 160);
                    c.sound(Reg.BOOM.get(), at, 20, 0.35);
                    c.hurt(at, 36, 84, 2.4);
                    Ruin.crater(c.level, at, 17, 0.28, 60, 0);
                    Ruin.topple(c.level, at, 44, 0.8, 1.4);
                }
                if (t == fall + 8) {
                    // and it doesn't stop there
                    roll(c, at, f, 110, 15, 120, 60);
                }
                return true;
            });
        }) };

    // --- Prometheus ----------------------------------------------------------------------------------------------------------

    /** Fire that passes itself on. */
    private static void pass(Cast c, Vec3 at, int left, Set<Integer> had) {
        c.fx(Fx.BLAST, at, 3.2, 24, 0);
        c.sound(SoundEvents.FIRECHARGE_USE, at, 3, 0.7);
        c.hurt(at, 3.2, 15, 0.6);
        c.foes(at, 3.4).forEach(e -> {
            e.setSecondsOnFire(9);
            had.add(e.getId());
        });
        Ruin.burn(c.level, at, 3.6, 0.6, false);
        Ruin.crater(c.level, at, 1.6, 0.7, 6, 1);
        if (left <= 0) {
            return;
        }
        int n = 0;
        for (LivingEntity e : c.foes(at, 15)) {
            if (n < 2 && had.add(e.getId())) {
                n++;
                c.fx(Fx.ORB, at, middle(e), 0.8, Moves.flight(at, middle(e), 1.5), FIRE, 1, e.getId());
                Moves.hurl(c, at, middle(e), e, 1.5, 1, w -> pass(c, w, left - 1, had));
            }
        }
    }

    static final Power[] PROMETHEUS = {
        Power.of("hurl", 16, 9, 20, c -> {
            Vec3 a = c.hand(), to = c.aim(64);
            LivingEntity e = c.target(64, 1.8);
            c.fx(Fx.PROP, a, to, 1.6 * grown(c), Moves.flight(a, to, 2), EMBER, 0, Moves.TORCH + Moves.SPIN);
            c.sound(SoundEvents.BLAZE_SHOOT, a, 2, 0.8);
            Moves.hurl(c, a, to, e, 2, 1.5, w -> {
                c.fx(Fx.SHOCK, c.ground(w), 8, 16, FIRE, EMBER, 0);
                c.fx(Fx.PILLAR, c.ground(w), new Vec3(0, 9, 0), 1.6, 40, 0xFFB04A, 0xFF5A1C, 1);
                c.shake(w, 0.7, 9, 34);
                pass(c, w, 3, new HashSet<>());
            });
        }),
        Power.of("raise", 22, 26, 420, c -> {
            Vec3 at = c.p.position().add(c.ahead().scale(4));
            c.sound(SoundEvents.MUD_BRICKS_PLACE, at, 5, 0.5);
            c.sound(SoundEvents.GRAVEL_BREAK, at, 5, 0.5);
            Vec3 f = c.ahead(), s = c.side();
            for (int i = 0; i < 8; i++) {
                Vec3 q = c.ground(at.add(s.scale((i % 4 - 1.5) * 2.4)).add(f.scale(i / 4 * 2.6)).add(0, 3, 0));
                c.later(i * 2, () -> {
                    c.fx(Fx.DEBRIS, q, UP, 0.4, 70, 0, 14, Block.getId(Blocks.TERRACOTTA.defaultBlockState()));
                    c.fx(Fx.CRACK, q, 1.6, 60, EMBER, 0, 0);
                    // a spark for each of them
                    c.fx(Fx.ORB, c.hand(), q.add(0, 1.4, 0), 0.4, 8, FIRE, 1, 0);
                    c.sound(SoundEvents.MUD_BREAK, q, 3, 0.6);
                    Ally.call(c.p, Ally.CLAY, q, 1500);
                });
            }
        }),
        Power.of("cast", 19, 16, 380, c -> {
            Divine.of(c.p).foresight = 240;
            Vec3 at = c.p.position();
            c.fx(Fx.PROP, at.add(0, 2.6 * Divine.big(c.p), 0), new Vec3(0, 0.02, 0), 0.8, 60, FIRE, 0, Moves.EYE + Moves.HOLD);
            c.fx(Fx.SHOCK, at, 40, 40, FIRE, EMBER, 1);
            c.sound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, at, 3, 1.4);
            c.sound(Reg.CHOIR.get(), at, 2, 1.8);
            c.act(240, t -> {
                if (t % 20 == 0) {
                    c.foes(c.p.position(), 48).forEach(e -> c.give(e, MobEffects.GLOWING, 30, 0));
                }
                return c.p.isAlive();
            });
        }),
        Power.of("fury", 19, 18, 170, c -> {
            // the chains that held him to the rock
            Vec3 at = c.p.position();
            double wide = 20 * grown(c);
            List<LivingEntity> l = Moves.first(c.foes(at, wide), 14);
            c.sound(Reg.CHAINS.get(), at, 8, 0.6);
            c.sound(Reg.ROAR.get(), at, 5, 1);
            l.forEach(e -> {
                c.fx(Fx.CHAINS, e.position(), Vec3.ZERO, 1, 44, EMBER, OLD, e.getId());
                c.fx(Fx.BEAM, at.add(0, 1.2 * Divine.big(c.p), 0), middle(e), 0.3, 30, 0xC8B8A0, EMBER, 0);
            });
            c.act(42, t -> {
                Vec3 q = c.p.position();
                if (t > 6 && t < 34) {
                    l.forEach(e -> {
                        if (e.isAlive() && e.position().distanceTo(q) > 4 * Divine.big(c.p)) {
                            c.pull(e, q, 0.26);
                        }
                    });
                }
                if (t % 10 == 0) {
                    c.sound(Reg.CHAINS.get(), q, 5, 0.7 + t * 0.01);
                    l.forEach(e -> c.hurt(e, 5));
                }
                if (t == 38) {
                    c.p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    c.p.removeEffect(MobEffects.WEAKNESS);
                    c.fx(Fx.BLAST, q.add(0, 1.4, 0), 8 * grown(c), 34, 0);
                    c.fx(Fx.SHOCK, q, wide * 1.2, 22, FIRE, EMBER, 0);
                    c.fx(Fx.RIPPLE, q, wide * 0.7, 24, 10);
                    c.fx(Fx.DEBRIS, q.add(0, 1, 0), UP, 1, 80, 0, 50, Block.getId(Blocks.IRON_BLOCK.defaultBlockState()));
                    c.flash(q, 0.7, 12, 60, FIRE);
                    c.shake(q, 2, 22, 70);
                    c.sound(Reg.BOOM.get(), q, 9, 0.8);
                    c.sound(SoundEvents.ANVIL_DESTROY, q, 6, 0.6);
                    c.hurt(q, wide * 0.6, 42, 2.4);
                    c.foes(q, wide * 0.6).forEach(e -> e.setSecondsOnFire(7));
                    Ruin.crater(c.level, q.add(c.ahead().scale(2)), 4, 0.4, 12, 1);
                    Ruin.topple(c.level, q, wide * 0.8, 0.5, 1.4);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("storm", 28, 60, 820, c -> c.sky(c.p.position(), 0.9, 400, 0x4A1E0A), c -> {
            Vec3[] at = { c.spot(76) };
            int life = 290;
            c.fx(Fx.TORNADO, at[0], new Vec3(0, 58, 0), 16, life, 0x5A3A2A, 0xFF7A2A, c.p.getId());
            c.sound(Reg.ROAR.get(), at[0], 14, 0.5);
            c.sound(SoundEvents.FIRECHARGE_USE, at[0], 14, 0.4);
            c.shake(at[0], 1.4, life, 100);
            c.act(life + 1, t -> {
                Vec3 d = c.wall(100).subtract(at[0]).multiply(1, 0, 1);
                at[0] = at[0].add(d.length() > 0.6 ? d.normalize().scale(0.6) : d);
                Vec3 g = c.ground(at[0].add(0, 6, 0));
                at[0] = new Vec3(at[0].x, g.y, at[0].z);
                if (t < life) {
                    PowersFive.twist(c, at[0], 15, 58, t);
                }
                if (t % 4 == 0) {
                    Ruin.burn(c.level, g, 12, 0.22, false);
                    c.foes(g.add(0, 4, 0), 15).forEach(e -> {
                        e.setSecondsOnFire(8);
                        c.hurt(e, 4);
                    });
                    c.fx(Fx.PILLAR, c.ground(c.about(g, 10).add(0, 6, 0)), new Vec3(0, 12 + c.r.nextInt(14), 0), 2.2, 26, 0xFFB04A, 0xFF5A1C, 1);
                }
                if (t % 9 == 0) {
                    // it throws fire about
                    Vec3 q = c.ground(c.about(g, 38).add(0, 24, 0));
                    PowersThree.bomb(c, g.add(0, 30, 0), q, 1.2 + c.r.nextDouble());
                }
                if (t == life) {
                    c.fx(Fx.BLAST, g.add(0, 5, 0), 23, 56, 0);
                    c.fx(Fx.PILLAR, g, new Vec3(0, 70, 0), 8, 44, 0xFFB04A, 0xFF5A1C, 1);
                    c.fx(Fx.SHOCK, g, 52, 36, FIRE, EMBER, 0);
                    c.fx(Fx.RIPPLE, g, 32, 40, 22);
                    c.fx(Fx.CRACK, g, 22, 260, 0xFF7A1C, 0, 0);
                    c.flash(g, 1.2, 22, 140, 0xFFE0B0);
                    c.shake(g, 4, 48, 130);
                    c.sound(Reg.BOOM.get(), g, 18, 0.45);
                    c.hurt(g, 32, 74, 2.8);
                    c.foes(g, 34).forEach(e -> e.setSecondsOnFire(12));
                    Ruin.crater(c.level, g, 11, 0.7, 50, 1);
                    Ruin.topple(c.level, g, 34, 0.8, 1.6);
                    Ruin.burn(c.level, g, 26, 0.35, false);
                }
                return c.p.isAlive();
            });
        }) };

    // --- Hyperion ------------------------------------------------------------------------------------------------------------

    static final Power[] HYPERION = {
        Power.of("point", 9, 9, 24, c -> {
            // straight through everything there is
            Vec3 a = c.hand(), d = c.look();
            double far = 90, wide = 1.1 * grown(c);
            Vec3 b = c.eye().add(d.scale(far));
            c.fx(Fx.BEAM, a, b, wide * 1.5, 13, LIGHT, DAWN, 0);
            c.flash(a, 0.3, 6, 20, LIGHT);
            c.sound(SoundEvents.BEACON_DEACTIVATE, a, 4, 1.9);
            c.sound(SoundEvents.WARDEN_SONIC_BOOM, a, 2, 1.7);
            Set<LivingEntity> hit = new HashSet<>();
            for (double s = 1; s < far; s += 2) {
                Vec3 q = c.eye().add(d.scale(s));
                hit.addAll(c.foes(q, wide + 0.8));
                if (Cast.solid(c.level, BlockPos.containing(q))) {
                    c.fx(Fx.BLAST, q, 2.2 * grown(c), 16, 4);
                    Ruin.smash(c.level, q, 1.1 + wide, 24, d);
                }
            }
            hit.forEach(e -> {
                c.hurt(e, e.getMobType() == MobType.UNDEAD ? 44 : 26);
                e.setSecondsOnFire(5);
                c.fx(Fx.BLAST, middle(e), 1.8, 14, 4);
            });
        }),
        Power.of("dash", 2, 14, 90, c -> {
            // there and gone before the light gets there
            List<LivingEntity> l = Moves.first(c.foes(c.p.position().add(c.look().scale(14)), 30), 12);
            Divine v = Divine.of(c.p);
            v.noFall = 90;
            Vec3 home = c.p.position();
            if (l.isEmpty()) {
                Vec3 b = c.ground(c.wall(70).subtract(c.look().scale(1.5)));
                c.fx(Fx.BEAM, home.add(0, 1, 0), b.add(0, 1, 0), 1.2, 16, LIGHT, DAWN, 0);
                c.fx(Fx.BLAST, b.add(0, 1, 0), 4, 20, 4);
                c.p.teleportTo(b.x, b.y, b.z);
                c.sound(SoundEvents.FIREWORK_ROCKET_BLAST_FAR, b, 5, 1.6);
                c.hurt(b, 5, 20, 1);
                return;
            }
            Vec3[] at = { home };
            c.act(l.size() * 2 + 4, t -> {
                if (t % 2 == 0 && t / 2 < l.size()) {
                    LivingEntity e = l.get(t / 2);
                    if (e.isAlive()) {
                        Vec3 m = middle(e), w = flat(m.subtract(at[0])), b = m.add(w.scale(1.4));
                        c.fx(Fx.BEAM, at[0].add(0, 1, 0), b, 0.9, 20, LIGHT, DAWN, 0);
                        c.fx(Fx.BLAST, m, 2.6, 16, 4);
                        c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, m, 3, 1.4 + t * 0.02);
                        c.hurt(e, 20);
                        c.shove(e, w.scale(0.5).add(0, 0.3, 0));
                        Vec3 g = Cast.solid(c.level, BlockPos.containing(b)) ? e.position() : b.subtract(0, 1, 0);
                        c.p.teleportTo(g.x, g.y, g.z);
                        at[0] = g;
                        Ruin.smash(c.level, m, 1.6, 4, w, false);
                    }
                }
                if (t == l.size() * 2 + 2) {
                    c.fx(Fx.SHOCK, c.p.position(), 9, 14, LIGHT, DAWN, 1);
                }
                c.p.fallDistance = 0;
                return c.p.isAlive();
            });
        }),
        Power.of("fan", 12, 16, 130, c -> {
            Vec3 at = c.p.position().add(0, 1.2 * Divine.big(c.p), 0);
            c.sound(SoundEvents.BEACON_ACTIVATE, at, 5, 1.8);
            for (int i = 0; i < 3; i++) {
                int tilt = new int[] { 0, 16, -16 }[i];
                c.later(i * 9, () -> {
                    Set<Integer> had = new HashSet<>();
                    double far = 26 * grown(c);
                    c.sound(SoundEvents.TRIDENT_THROW, at, 5, 0.8);
                    c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, at, 5, 1.7);
                    c.act(14, t -> {
                        double r = 2 + (t + 1) / 14.0 * far;
                        // a ring that cuts at the height of a man's chest
                        for (int q = 0; q < 4 && t % 2 == 0; q++) {
                            double a = q * Math.PI / 2 + t * 0.2 + tilt;
                            c.fx(Fx.SLASH, at, new Vec3(Math.cos(a), 0, Math.sin(a)), r, 7, LIGHT, DAWN, tilt);
                        }
                        for (LivingEntity e : c.foes(at, r + 1)) {
                            double d = Math.hypot(e.getX() - at.x, e.getZ() - at.z);
                            if (d > r - 3.4 && Math.abs(e.getY() + e.getBbHeight() * 0.5 - at.y) < 3 + r * 0.3 && had.add(e.getId())) {
                                c.hurt(e, 19);
                                c.shove(e, flat(e.position().subtract(at)).scale(0.8).add(0, 0.25, 0));
                            }
                        }
                        for (int q = 0; q < 10; q++) {
                            double a = q * 0.628 + t;
                            Ruin.smash(c.level, at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.6, 3, new Vec3(Math.cos(a), 0, Math.sin(a)), false);
                        }
                        return true;
                    });
                });
            }
            c.fx(Fx.SHOCK, c.p.position(), 28, 26, LIGHT, DAWN, 1);
        }),
        Power.of("bless", 20, 18, 380, c -> {
            Divine d = Divine.of(c.p);
            Vec3 at = c.p.position();
            c.fx(Fx.AURA, at, Vec3.ZERO, 2, 220, LIGHT, DAWN, c.p.getId());
            c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 2.4, 40, LIGHT, DAWN, 0);
            c.flash(at, 0.9, 14, 60, LIGHT);
            c.sound(Reg.CHOIR.get(), at, 5, 1.5);
            d.ward = Math.max(d.ward, 40);
            c.give(c.p, MobEffects.DAMAGE_RESISTANCE, 220, 3);
            c.act(220, t -> {
                Vec3 me = c.p.getEyePosition();
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(me, 34)) {
                        // whoever looks at him
                        Vec3 to = me.subtract(e.getEyePosition());
                        boolean sees = e.getLookAngle().dot(to.normalize()) > 0.55 && e.hasLineOfSight(c.p);
                        if (sees || to.length() < 6 * Divine.big(c.p) / 2) {
                            c.hurt(e, e.getMobType() == MobType.UNDEAD ? 20 : 9);
                            e.setSecondsOnFire(4);
                            c.give(e, MobEffects.BLINDNESS, 60, 0);
                            c.fx(Fx.BEAM, me, e.getEyePosition(), 0.22, 7, LIGHT, DAWN, 0);
                        }
                    }
                    c.fx(Fx.SHOCK, c.p.position(), 7, 12, LIGHT, DAWN, 1);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.95, 130, 0x060608), c -> {
            Vec3 at = c.spot(74), heart = at.add(0, 16, 0);
            int go = 116;
            c.fx(Fx.NOVA, heart, Vec3.ZERO, 46, go + 74, LIGHT, DAWN, go);
            c.sound(Reg.GATE.get(), at, 14, 1.4);
            c.sound(Reg.CHOIR.get(), at, 14, 0.8);
            Ruin.darken(c.level, at, 44);
            c.act(go + 60, t -> {
                if (t < go) {
                    // first it draws everything in
                    Moves.suck(c, heart, 40, 0.05 + t * 0.0008, 0.04);
                    if (t % 12 == 0) {
                        c.sound(SoundEvents.BEACON_AMBIENT, heart, 14, 0.6 + t * 0.012);
                        c.shake(at, 0.5 + t * 0.012, 14, 110);
                        c.foes(heart, 9).forEach(e -> c.hurt(e, 9));
                    }
                }
                if (t == go) {
                    c.sky(at, 1, 60, 0xFFF8E0);
                    c.flash(at, 2, 44, 220, WHITE);
                    c.fx(Fx.SHOCK, at, 72, 40, LIGHT, DAWN, 0);
                    c.fx(Fx.RIPPLE, at, 42, 46, 30);
                    c.fx(Fx.CRACK, at, 26, 260, DAWN, 0, 0);
                    c.shake(at, 5, 66, 170);
                    c.sound(Reg.BOOM.get(), at, 20, 0.35);
                    c.sound(Reg.THUNDER.get(), at, 16, 0.5);
                    Ruin.crater(c.level, at, 14, 0.55, 60, 1);
                }
                if (t >= go && t < go + 24 && t % 3 == 0) {
                    // the front of it goes out over the land
                    double r = 10 + (t - go) * 1.6;
                    for (LivingEntity e : c.foes(heart, r + 10)) {
                        c.hurt(e, 24);
                        e.setSecondsOnFire(10);
                        c.give(e, MobEffects.BLINDNESS, 160, 0);
                        c.shove(e, flat(e.position().subtract(at)).scale(0.9).add(0, 0.25, 0));
                    }
                    Ruin.topple(c.level, at, r + 4, 0.5, 1.9);
                    Ruin.parch(c.level, at, r, 0.3);
                    Ruin.burn(c.level, at, r, 0.06, false);
                }
                return true;
            });
        }) };

    // --- Oceanus -------------------------------------------------------------------------------------------------------------

    static final Power[] OCEANUS = {
        Power.of("scoop", 13, 11, 44, c -> {
            Vec3 aim = c.aim(50);
            LivingEntity first = c.target(50, 3);
            List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(first != null ? first.position() : aim, 8), 5));
            c.sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, aim, 5, 0.7);
            c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, aim, 4, 0.6);
            for (LivingEntity e : l) {
                boolean big = e instanceof Titan;
                double y = e.getY();
                c.fx(Fx.BUBBLE, e.position(), Vec3.ZERO, Math.max(1.2, e.getBbHeight() * 0.72), 90, SEA, FOAM, e.getId());
                c.act(90, t -> {
                    if (!e.isAlive()) {
                        return false;
                    }
                    if (!big) {
                        e.setDeltaMovement(e.getDeltaMovement().multiply(0.4, 0, 0.4).add(0, Math.max(-0.1, Math.min(0.2, (y + 4 + Math.sin(t * 0.1 + e.getId()) * 0.5 - e.getY()) * 0.1)), 0));
                        e.hurtMarked = true;
                        e.fallDistance = 0;
                    }
                    if (t % 12 == 6) {
                        c.hurt(e, 7);
                        c.sound(SoundEvents.DROWNED_HURT_WATER, e.position(), 1.4, 0.8);
                    }
                    if (t == 88) {
                        PowersOne.splash(c, middle(e), 4);
                        c.hurt(e, 14);
                        c.shove(e, DOWN.scale(1.4));
                        Ruin.wet(c.level, BlockPos.containing(c.ground(e.position())), 3);
                    }
                    return true;
                });
            }
            if (l.isEmpty()) {
                PowersOne.splash(c, aim, 4);
            }
        }),
        Power.of("pound", 15, 15, 100, c -> {
            Vec3 at = c.spot(50);
            List<LivingEntity> l = c.foes(at, 13);
            c.sound(Reg.QUAKE.get(), at, 6, 1.4);
            c.shake(at, 1.1, 60, 50);
            for (int i = 0; i < 8; i++) {
                int k = i;
                c.later(i * 5, () -> {
                    Vec3 q = c.ground(k < l.size() && l.get(k).isAlive() ? l.get(k).position().add(0, 1, 0) : c.about(at, 11).add(0, 6, 0));
                    c.fx(Fx.VORTEX, q, new Vec3(0, 17, 0), 2, 44, SEA, FOAM, 0);
                    PowersOne.splash(c, q.add(0, 1, 0), 6);
                    c.spray(q.add(0, 1, 0), UP.scale(1.3), 2, 40, 0.5, 50, FOAM);
                    c.fx(Fx.SHOCK, q, 7, 14, FOAM, SEA, 0);
                    c.sound(Reg.WAVE.get(), q, 5, 1.5);
                    c.hurt(q, 3.4, 22, 0.4);
                    c.foes(q, 3.4).forEach(e -> c.shove(e, UP.scale(2)));
                    Ruin.crater(c.level, q, 2, 1.2, 14, 0);
                    Ruin.topple(c.level, q, 5, 0.6, 1.2);
                    c.later(10, () -> Ruin.wet(c.level, BlockPos.containing(c.ground(q.add(0, 1, 0))), 1));
                });
            }
        }),
        Power.of("raise", 22, 20, 150, c -> {
            // what lives at the bottom
            c.sound(Reg.ROAR.get(), c.p.position(), 6, 0.6);
            for (int i = 0; i < 3; i++) {
                c.later(i * 24, () -> {
                    LivingEntity e = c.target(64, 4);
                    Vec3 to = e != null ? middle(e) : c.spot(64).add(0, 0.8, 0);
                    double a = c.r.nextDouble() * 6.28, thick = 2.6 * Math.sqrt(grown(c));
                    Vec3 base = c.ground(to.add(Math.cos(a) * thick * 4.4, 6, Math.sin(a) * thick * 4.4));
                    c.fx(Fx.SERPENT, base, to, thick, 60, 0x6AC8D8, 0xA8FFF0, 20);
                    c.fx(Fx.VORTEX, base, new Vec3(0, 3, 0), thick * 1.7, 58, SEA, FOAM, 0);
                    PowersOne.splash(c, base.add(0, 1, 0), 7);
                    c.fx(Fx.CRACK, base, thick * 1.8, 90, FOAM, 0, 0);
                    Ruin.crater(c.level, base, 1 + thick * 0.6, 0.9, 20, 0);
                    c.later(14, () -> c.sound(Reg.ROAR.get(), base, 8, 0.9));
                    c.later(24, () -> {
                        PowersOne.splash(c, to, 9);
                        c.fx(Fx.SHOCK, c.ground(to), 15, 18, FOAM, SEA, 0);
                        c.shake(to, 1.8, 16, 60);
                        c.sound(Reg.BOOM.get(), to, 7, 0.9);
                        c.hurt(to, 2.4 + thick, 36, 1.2);
                        Ruin.crater(c.level, c.ground(to), 3.2, 0.7, 16, 0);
                        Ruin.topple(c.level, to, 9, 0.6, 1.1);
                    });
                });
            }
        }),
        Power.of("whirl", 12, 16, 320, c -> {
            // the river that runs round the world
            Vec3 at = c.p.position();
            double wide = 8 * grown(c);
            c.fx(Fx.VORTEX, at, new Vec3(0, 4.5, 0), wide, 230, SEA, FOAM, 0);
            c.fx(Fx.SHOCK, at, wide * 1.6, 20, FOAM, SEA, 1);
            c.sound(Reg.WAVE.get(), at, 7, 0.8);
            c.act(230, t -> {
                if (t % 3 == 0) {
                    for (LivingEntity e : c.foes(at.add(0, 2, 0), wide + 3)) {
                        Vec3 d = e.position().subtract(at), o = flat(d), round = new Vec3(-o.z, 0, o.x);
                        if (Math.abs(d.multiply(1, 0, 1).length() - wide) < 3) {
                            c.shove(e, round.scale(0.5).add(o.scale(0.24)).add(0, 0.1, 0));
                            if (t % 12 == 0) {
                                c.hurt(e, 8);
                            }
                        }
                    }
                    // nothing thrown gets across it
                    for (net.minecraft.world.entity.projectile.Projectile x : c.level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, new net.minecraft.world.phys.AABB(at, at).inflate(wide + 2, 7, wide + 2), x -> x.getOwner() != c.p)) {
                        x.discard();
                    }
                }
                if (t % 20 == 0) {
                    c.sound(SoundEvents.WATER_AMBIENT, at, 5, 0.7);
                    if (c.p.position().distanceTo(at) < wide) {
                        c.mend(c.p, 4);
                        c.p.clearFire();
                    }
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.85, 440, 0x1A3A48), c -> {
            Vec3 at = c.spot(76);
            double wide = 44;
            int high = 9, life = 330;
            c.fx(Fx.FLOOD, at, new Vec3(0, high, 0), wide, life, 0x1E6A84, 0xB8ECF0, 0);
            c.sound(Reg.WAVE.get(), at, 16, 0.4);
            c.sound(Reg.HORN.get(), at, 14, 0.5);
            c.shake(at, 1.3, life, 110);
            c.act(life + 1, t -> {
                double k = Math.min(1, t / 60.0) * Math.min(1, (life - t) / 50.0), top = at.y + high * k;
                if (t % 2 == 0) {
                    for (LivingEntity e : c.foes(at, wide)) {
                        Vec3 d = e.position().subtract(at).multiply(1, 0, 1), o = flat(d), round = new Vec3(-o.z, 0, o.x);
                        if (e.getY() < top) {
                            // round and round, and under
                            e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(round.scale(e instanceof Titan ? 0.01 : 0.17)).add(o.scale(-0.05)).add(0, Math.sin(t * 0.08 + e.getId()) * 0.08, 0));
                            e.hurtMarked = true;
                            if (t % 14 == 0) {
                                c.hurt(e, 7);
                            }
                        }
                    }
                }
                if (t % 7 == 0 && t < life - 60) {
                    // houses don't float, but they try
                    Vec3 q = c.ground(c.about(at, wide * 0.9).add(0, 24, 0));
                    Ruin.topple(c.level, q.add(0, 2, 0), 8, 0.42, 0.7);
                    if (q.y < top) {
                        PowersOne.splash(c, new Vec3(q.x, top, q.z), 6);
                    }
                }
                if (t % 46 == 40 && t < life - 50) {
                    double a = c.r.nextDouble() * 6.28;
                    Vec3 w = new Vec3(Math.cos(a), 0, Math.sin(a));
                    PowersOne.wave(c, c.ground(at.subtract(w.scale(wide * 0.8)).add(0, 14, 0)), w, 30, high + 5, wide * 1.5, 30);
                }
                if (t % 40 == 0) {
                    c.sound(Reg.WAVE.get(), at, 15, 0.45 + c.r.nextDouble() * 0.2);
                }
                if (t == life - 44) {
                    c.fx(Fx.VORTEX, at, new Vec3(0, 40, 0), 20, 46, SEA, FOAM, 0);
                }
                if (t >= life - 44) {
                    Moves.suck(c, at.add(0, 2, 0), wide, 0.24, 0.1);
                }
                if (t == life) {
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 25, 56, 3);
                    c.fx(Fx.SHOCK, at, 58, 38, FOAM, SEA, 0);
                    c.fx(Fx.RIPPLE, at, 34, 40, 22);
                    c.flash(at, 0.8, 16, 120, 0xE8FFFF);
                    c.shake(at, 4, 48, 130);
                    c.sound(Reg.BOOM.get(), at, 17, 0.5);
                    PowersOne.splash(c, at.add(0, 3, 0), 16);
                    c.hurt(at, wide, 66, 2.6);
                    Ruin.crater(c.level, at, 11, 0.6, 50, 0);
                    Ruin.topple(c.level, at, wide * 0.8, 0.7, 1.5);
                }
                return true;
            });
        }) };

    private PowersEight() {
    }
}
