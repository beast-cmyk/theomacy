package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Erebus, Triton and Morpheus. */
final class PowersTen {
    private static final int DARK = 0x05030A, GLOAM = 0xA88AF0, UMBER = 0x2A2038, SEA = 0x1F8A8A, FOAM = 0xB0FFF0, BRINE = 0x145A66, DREAM = 0xFFD8F4, SLEEP = 0x7A6AC0, STONE = 0xD8CCB8, WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersNine.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        return PowersNine.flat(v);
    }

    // --- Erebus --------------------------------------------------------------------------------------------------------------

    /** Every light within reach, nearest first. */
    private static List<BlockPos> lights(Cast c, Vec3 at, int radius) {
        List<BlockPos> l = new ArrayList<>();
        BlockPos o = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-radius, -radius / 2, -radius), o.offset(radius, radius / 2, radius))) {
            BlockState s = c.level.getBlockState(p);
            if (!s.isAir() && s.getLightEmission(c.level, p) > 5 && s.getFluidState().isEmpty() && !s.hasBlockEntity() && s.getDestroySpeed(c.level, p) >= 0) {
                l.add(p.immutable());
            }
        }
        l.sort((a, b) -> Double.compare(a.distToCenterSqr(at), b.distToCenterSqr(at)));
        return l;
    }

    private static void eat(Cast c) {
        Vec3 at = c.p.position();
        List<BlockPos> l = Ruin.allowed(c.level) ? lights(c, at, 18) : List.of();
        int n = Math.min(24, l.size());
        for (int i = 0; i < n; i++) {
            Vec3 q = Vec3.atCenterOf(l.get(i));
            Ruin.gone(c.level, l.get(i));
            c.fx(Fx.ORB, q, middle(c.p), 0.6, 10, 0xFFE0A0, 13, c.p.getId());
        }
        c.fx(Fx.SHOCK, at, 12 + n * 0.5, 18, GLOAM, UMBER, 1);
        c.sound(SoundEvents.CANDLE_EXTINGUISH, at, 4, 0.5);
        c.sound(SoundEvents.WARDEN_SONIC_CHARGE, at, 3, 0.7);
        if (n > 0) {
            c.mend(c.p, n * 0.8);
        }
        c.later(11, () -> {
            // and out again, as something else
            Vec3 a = c.hand(), f = c.look();
            double far = 52, wide = 0.7 + n * 0.09;
            c.fx(Fx.BEAM, a, new Vec3(far, 0, 0), wide, 16, GLOAM, DARK, c.p.getId());
            c.sound(SoundEvents.WARDEN_SONIC_BOOM, a, 4, 0.6);
            Set<LivingEntity> hit = new HashSet<>();
            double len = c.wall(far).distanceTo(c.eye());
            for (double s = 1; s < len + 2; s += 1.5) {
                hit.addAll(c.foes(c.eye().add(f.scale(s)), 1.2 + wide));
            }
            for (LivingEntity e : hit) {
                c.hurt(e, 20 + n * 2.6);
                c.shove(e, f.scale(0.8).add(0, 0.2, 0));
                c.give(e, MobEffects.BLINDNESS, 80, 0);
                Minds.lose(c, e, 40);
            }
            Vec3 end = c.eye().add(f.scale(len));
            c.fx(Fx.BLAST, end, 2.4 + n * 0.2, 28, 7);
            Ruin.smash(c.level, end, 1.6 + n * 0.12, 8, f);
        });
    }

    static final Power[] EREBUS = {
        Power.of("scoop", 11, 12, 60, PowersTen::eat),
        Power.of("raise", 22, 18, 280, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 28, 24, GLOAM, UMBER, 1);
            c.sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, at, 4, 0.5);
            int life = 200;
            for (LivingEntity e : Moves.first(c.foes(at, 28), 16)) {
                c.fx(Fx.UMBRA, e.position(), Vec3.ZERO, 1, life, GLOAM, UMBER, e.getId());
                Minds.lose(c, e, life);
                c.act(life, t -> {
                    if (!e.isAlive()) {
                        return false;
                    }
                    if (e instanceof Mob m && !(e instanceof Titan)) {
                        // it turns and turns to face what's behind it
                        Minds.mute(m);
                        double a = t * 0.05;
                        m.setYRot((float) Math.toDegrees(a) - 90);
                        m.yBodyRot = m.getYRot();
                        m.setYHeadRot(m.getYRot());
                        if (t % 15 == 8) {
                            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                    }
                    if (t % 15 == 3) {
                        // it's as strong as whoever threw it
                        c.hurt(e, 5 + Math.min(30, e.getMaxHealth() * 0.07));
                        c.spray(middle(e), UP.scale(0.05), 13, 4, 0.3, 18, GLOAM);
                        c.sound(SoundEvents.PLAYER_ATTACK_WEAK, e.position(), 1.4, 0.6);
                    }
                    return true;
                });
            }
        }),
        Power.of("fan", 6, 16, 260, c -> {
            Divine d = Divine.of(c.p);
            int life = 140;
            d.veil = life;
            d.ward = Math.max(d.ward, life);
            d.noFall = life + 80;
            c.p.setInvisible(true);
            c.fx(Fx.BLAST, c.p.position().add(0, 1, 0), 4, 34, 7);
            c.fx(Fx.UMBRA, c.p.position(), Vec3.ZERO, 3.2, life, GLOAM, UMBER, c.p.getId());
            c.sound(SoundEvents.PHANTOM_SWOOP, c.p.position(), 4, 0.4);
            List<LivingEntity> in = new ArrayList<>();
            c.act(life, t -> {
                Vec3 at = c.p.position().add(0, 1, 0), f = c.look();
                boolean out = t == life - 1 || !c.p.isAlive() || c.god != d.god();
                if (!out) {
                    // a cloud goes where it likes
                    c.p.setDeltaMovement(c.p.getDeltaMovement().scale(0.6).add(f.scale(c.p.isShiftKeyDown() ? 0 : 0.42)));
                    c.p.hurtMarked = true;
                    c.p.fallDistance = 0;
                    for (LivingEntity e : c.foes(at, 3.8)) {
                        if (in.size() < 10 && !in.contains(e) && PowersNine.light(e)) {
                            in.add(e);
                            Minds.lose(c, e, life - t);
                            c.sound(SoundEvents.SCULK_BLOCK_CHARGE, e.position(), 3, 0.5);
                        }
                    }
                    if (t % 6 == 0) {
                        Ruin.smash(c.level, at.add(f.scale(1.6)), 1.6, 1.5, f, false);
                    }
                }
                for (LivingEntity e : in) {
                    if (!e.isAlive()) {
                        continue;
                    }
                    if (out) {
                        e.setDeltaMovement(new Vec3(c.r.nextGaussian() * 0.6, 0.5, c.r.nextGaussian() * 0.6).add(f.scale(0.9)));
                        e.hurtMarked = true;
                        c.hurt(e, 16);
                        continue;
                    }
                    Vec3 to = at.add(Math.sin(t * 0.3 + e.getId()) * 1.1, Math.sin(t * 0.21 + e.getId()) * 0.7 - 0.6, Math.cos(t * 0.3 + e.getId()) * 1.1), v = to.subtract(e.position());
                    if (v.length() > 8) {
                        e.teleportTo(to.x, to.y, to.z);
                    }
                    e.setDeltaMovement(v.length() > 1.4 ? v.normalize().scale(1.4) : v);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                    if (t % 10 == 0) {
                        c.hurt(e, 6);
                        c.mend(c.p, 1);
                    }
                }
                if (out) {
                    c.fx(Fx.BLAST, at, 6, 36, 7);
                    c.fx(Fx.SHOCK, c.ground(at), 14, 18, GLOAM, UMBER, 0);
                    c.sound(Reg.BOOM.get(), at, 3, 1.2);
                    return false;
                }
                return true;
            });
        }),
        Power.of("whirl", 12, 16, 220, c -> {
            int life = 110, many = 6;
            double long_ = 17, from = Math.atan2(c.ahead().z, c.ahead().x);
            c.fx(Fx.SPOKES, c.p.position(), new Vec3(from, 0, 0), long_, life, GLOAM, many, c.p.getId());
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, c.p.position(), 4, 0.5);
            Map<Integer, Integer> had = new HashMap<>();
            c.act(life, t -> {
                Vec3 at = c.p.position();
                if (t < 6) {
                    return true;
                }
                for (LivingEntity e : c.foes(at, long_ + 1)) {
                    Vec3 q = e.position().subtract(at);
                    double d = Math.max(0.5, Math.sqrt(q.x * q.x + q.z * q.z));
                    if (Math.abs(q.y) > 5) {
                        continue;
                    }
                    // which of them it's nearest to, and how far off that is
                    double a = (Math.atan2(q.z, q.x) - from - t * Fx.SPIN) / (Math.PI * 2 / many), off = Math.abs(a - Math.round(a)) * Math.PI * 2 / many * d;
                    if (off < 1.0 + e.getBbWidth() * 0.5 && t - had.getOrDefault(e.getId(), -20) >= 12) {
                        had.put(e.getId(), t);
                        c.hurt(e, 15);
                        c.shove(e, new Vec3(-q.z / d, 0.25, q.x / d).scale(0.7));
                        c.spray(middle(e), UP.scale(0.05), 13, 8, 0.35, 22, GLOAM);
                        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, e.position(), 1.8, 0.5);
                    }
                }
                if (t % 4 == 0) {
                    for (int i = 0; i < many; i++) {
                        double a = from + i * Math.PI * 2 / many + t * Fx.SPIN, d = 4 + c.r.nextDouble() * (long_ - 5);
                        Ruin.smash(c.level, at.add(Math.cos(a) * d, 1.3, Math.sin(a) * d), 1.3, 2, new Vec3(-Math.sin(a), 0, Math.cos(a)), false);
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("storm", 28, 60, 840, c -> c.sky(c.p.position(), 0.86, 380, 0x241A3A), c -> {
            // it comes from behind, and there's nothing left when it's gone over
            Vec3 f = c.ahead(), from = c.p.position().subtract(f.scale(10));
            double far = 110, wide = 34;
            int life = 170;
            c.fx(Fx.FRONT, from, f.scale(far), wide, life, 0x08050E, 20, 0);
            c.sound(SoundEvents.WARDEN_ROAR, from, 14, 0.4);
            c.sound(Reg.CHOIR.get(), from, 12, 0.35);
            Vec3 s = new Vec3(-f.z, 0, f.x);
            Set<Integer> had = new HashSet<>();
            Vec3[] end = { from };
            c.act(life, t -> {
                double k = far * t / life;
                Vec3 at = from.add(f.scale(k));
                end[0] = c.ground(at.add(0, 6, 0));
                if (t % 3 == 0) {
                    AABB b = new AABB(at, at).inflate(wide + 4, 16, wide + 4);
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, b, c::foe)) {
                        Vec3 q = e.position().subtract(at);
                        if (Math.abs(q.dot(s)) < wide && Math.abs(q.dot(f)) < 4.5) {
                            if (had.add(e.getId())) {
                                c.hurt(e, 34);
                                c.give(e, MobEffects.BLINDNESS, 200, 0);
                                Minds.lose(c, e, 120);
                            }
                            c.hurt(e, 6);
                            c.shove(e, f.scale(0.75).add(0, 0.16, 0));
                        }
                    }
                }
                if (t % 5 == 0) {
                    for (int i = -3; i <= 3; i++) {
                        Vec3 q = c.ground(at.add(s.scale(i * wide / 3.6 + c.r.nextGaussian() * 2)).add(0, 8, 0));
                        Ruin.darken(c.level, q, 6);
                        if (k > 14) {
                            // what it goes over is worn away
                            Ruin.crater(c.level, q, 3 + c.r.nextDouble() * 1.6, 0.35, 10, 0);
                            Ruin.topple(c.level, q, 6, 0.35, 0.5);
                        }
                    }
                }
                if (t % 20 == 0) {
                    c.shake(at, 1.4, 22, 110);
                    c.sound(Reg.QUAKE.get(), at, 9, 0.5);
                }
                return true;
            });
            c.later(life + 4, () -> {
                Vec3 e = end[0];
                c.fx(Fx.VOID, e.add(0, 7, 0), 7, 70, GLOAM, UMBER, 0);
                c.act(44, t -> {
                    Moves.suck(c, e.add(0, 5, 0), 40, 0.24, 0.12);
                    return true;
                });
                c.later(48, () -> {
                    c.fx(Fx.BLAST, e.add(0, 6, 0), 20, 56, 7);
                    c.fx(Fx.SHOCK, e, 54, 36, GLOAM, UMBER, 0);
                    c.flash(e, 0.9, 20, 140, GLOAM);
                    c.shake(e, 4, 44, 140);
                    c.sound(Reg.BOOM.get(), e, 16, 0.4);
                    c.hurt(e, 28, 66, 2);
                    Ruin.crater(c.level, e, 11, 0.45, 40, 0);
                });
            });
        }) };

    // --- Triton --------------------------------------------------------------------------------------------------------------

    /** Three of them, that swim in the ground as if it were water. */
    private static void sharks(Cast c) {
        Vec3 o = c.p.position();
        c.sound(SoundEvents.DOLPHIN_SPLASH, o, 5, 0.4);
        c.sound(SoundEvents.TRIDENT_RIPTIDE_3, o, 3, 0.5);
        int life = 260, step = 6;
        for (int i = 0; i < 3; i++) {
            int n = i;
            double a = i * 2.094;
            Vec3[] at = { c.ground(o.add(Math.cos(a) * 3, 1, Math.sin(a) * 3)) };
            Vec3[] way = { new Vec3(Math.cos(a), 0, Math.sin(a)) };
            int[] busy = { 0 };
            c.act(life, t -> {
                if ((t + n * 2) % step != 0) {
                    return c.p.isAlive();
                }
                if (busy[0] > 0) {
                    busy[0] -= step;
                    return true;
                }
                List<LivingEntity> l = c.foes(at[0], 34);
                LivingEntity e = l.isEmpty() ? null : l.get(Math.min(l.size() - 1, n));
                Vec3 to = e != null ? e.position() : c.p.position().add(Math.cos(t * 0.05 + n * 2.1) * 6, 0, Math.sin(t * 0.05 + n * 2.1) * 6), d = to.subtract(at[0]).multiply(1, 0, 1);
                if (e != null && d.length() < 6.5 && Math.abs(e.getY() - at[0].y) < 7) {
                    // out of the ground, and through them
                    Vec3 f = flat(d), end = c.ground(e.position().add(f.scale(5)).add(0, 2, 0));
                    c.fx(Fx.LEAP, at[0].add(0, -0.6, 0), end.add(0, -0.8, 0), 2.1, 16, SEA, 34, Moves.SHARK);
                    c.fx(Fx.BLAST, at[0], 1.8, 18, 3);
                    c.sound(SoundEvents.DOLPHIN_JUMP, at[0], 3, 0.5);
                    c.later(8, () -> {
                        if (e.isAlive() && e.position().distanceTo(to) < 5) {
                            c.hurt(e, 24);
                            c.shove(e, f.scale(0.9).add(0, 0.5, 0));
                            c.spray(middle(e), UP.scale(0.1), 1, 16, 0.4, 26, 0xFF6A6A);
                            c.sound(SoundEvents.EVOKER_FANGS_ATTACK, e.position(), 3, 0.7);
                        }
                    });
                    c.later(16, () -> {
                        c.fx(Fx.SHOCK, end, 5, 14, FOAM, SEA, 0);
                        c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, end, 2, 0.7);
                        Ruin.crater(c.level, end, 1.3, 0.5, 6, 0);
                    });
                    at[0] = end;
                    way[0] = f;
                    busy[0] = 18;
                    return true;
                }
                // it can't turn on the spot
                Vec3 f = flat(way[0].scale(1.2).add(flat(d.lengthSqr() < 0.01 ? way[0] : d)));
                Vec3 next = c.ground(at[0].add(f.scale(e != null ? 3.8 : 2.4)).add(0, 1.5, 0));
                c.fx(Fx.FIN, at[0], next, 1.7, step + 1, SEA, FOAM, 0);
                at[0] = next;
                way[0] = f;
                return true;
            });
        }
    }

    /** One leap of a whale, from here to there. */
    private static void whale(Cast c, Vec3 a, Vec3 b, double size, int life, double harm) {
        double r = size * 0.9;
        c.fx(Fx.BLAST, a.add(0, 1, 0), size * 0.8, 40, 3);
        c.fx(Fx.SHOCK, a, size * 3, 28, FOAM, SEA, 0);
        c.fx(Fx.LEAP, a.add(0, -size * 0.9, 0), b.add(0, -size * 0.7, 0), size, life, SEA, (int) (size * 32), Moves.WHALE);
        c.sound(SoundEvents.DOLPHIN_JUMP, a, 14, 0.1);
        c.sound(Reg.WAVE.get(), a, 12, 0.5);
        c.later(life - 4, () -> {
            Vec3 f = flat(b.subtract(a));
            c.fx(Fx.SHOCK, b, size * 5, 34, FOAM, SEA, 0);
            c.fx(Fx.RIPPLE, b, size * 3, 34, (int) (size * 2.2));
            c.fx(Fx.BLAST, b.add(0, 2, 0), size * 1.6, 50, 3);
            c.fx(Fx.FLOOD, b, new Vec3(0, size * 0.32, 0), size * 3, 110, BRINE, FOAM, 0);
            c.shake(b, 1 + size * 0.28, 36, 140);
            c.sound(Reg.BOOM.get(), b, 16, 0.4);
            c.sound(Reg.WAVE.get(), b, 14, 0.6);
            c.hurt(b, r * 1.7, harm, 1.8);
            Ruin.crater(c.level, b, r, 0.35, 34, 0);
            Ruin.smash(c.level, b.add(0, r * 0.6, 0), r * 0.9, 12, f, false);
            Ruin.topple(c.level, b, r * 2.4, 0.8, 1.3);
            Ruin.rain(c.level, b, r * 2);
        });
    }

    static final Power[] TRITON = {
        Power.of("bless", 14, 9, 40, c -> {
            Vec3 a = c.eye().add(c.look().scale(1.2)), f = c.look();
            double far = 30, wide = 9;
            c.fx(Fx.SONIC, a, f.scale(far), wide, 16, FOAM, SEA, 0);
            c.fx(Fx.PROP, a.add(0, -0.3, 0), Vec3.ZERO, 0.9, 16, FOAM, 0, Moves.CONCH + Moves.HOLD);
            c.sound(Reg.HORN.get(), a, 7, 0.7);
            c.sound(Reg.HORN.get(), a, 5, 0.5);
            c.shake(a, 1.2, 14, 40);
            Set<Integer> had = new HashSet<>();
            c.act(14, t -> {
                double k = (t + 1) / 14.0, r = 1.5 + wide * k;
                Vec3 q = a.add(f.scale(far * k));
                for (LivingEntity e : c.foes(q, r)) {
                    if (had.add(e.getId())) {
                        c.hurt(e, 18);
                        c.shove(e, f.scale(1.9 - k).add(0, 0.42, 0));
                        c.give(e, MobEffects.CONFUSION, 160, 0);
                        // their ears ring too much to think
                        Minds.lose(c, e, 50);
                    }
                }
                Ruin.smash(c.level, q, r * 0.75, 0.5, f, false);
                if (t % 4 == 0) {
                    Ruin.topple(c.level, c.ground(q), r * 0.8, 0.25, 0.9);
                }
                return true;
            });
        }),
        Power.of("slam", 17, 18, 300, PowersTen::sharks),
        Power.of("toast", 14, 14, 320, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.PROP, c.eye().add(c.look().scale(1.2)), Vec3.ZERO, 0.8, 20, FOAM, 0, Moves.CONCH + Moves.HOLD);
            c.fx(Fx.SHOCK, at, 36, 50, FOAM, SEA, 1);
            c.fx(Fx.SHOCK, at, 24, 60, WHITE, SEA, 1);
            c.sound(Reg.HORN.get(), at, 5, 1.3);
            c.sound(Reg.CHOIR.get(), at, 4, 1.4);
            if (c.level.isRaining() || c.level.isThundering()) {
                c.level.setWeatherParameters(9000, 0, false, false);
            }
            Ruin.rain(c.level, at, 26);
            int life = 220;
            for (LivingEntity e : c.foes(at, 36)) {
                e.clearFire();
                Minds.lose(c, e, life);
                c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.6, life, FOAM, SEA, e.getId());
            }
            c.mend(c.p, 10);
            c.act(life, t -> {
                // nothing flies
                for (Projectile e : c.level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(36), x -> x.getOwner() != c.p && !x.onGround())) {
                    e.setDeltaMovement(0, -0.12, 0);
                    e.hurtMarked = true;
                }
                if (t % 40 == 0) {
                    c.sound(SoundEvents.AMBIENT_UNDERWATER_ENTER, c.p.position(), 1.4, 1.4);
                    for (LivingEntity e : c.foes(at, 36)) {
                        // and whoever comes late is becalmed too
                        Minds.lose(c, e, Math.min(life - t, 60));
                    }
                }
                return true;
            });
        }),
        Power.of("leap", 6, 16, 200, c -> {
            int life = 170;
            Divine d = Divine.of(c.p);
            Runnable[] me = { null };
            boolean[] off = { false };
            me[0] = () -> off[0] = true;
            c.p.getAbilities().flying = false;
            c.p.onUpdateAbilities();
            c.fx(Fx.SURF, c.p.position(), Vec3.ZERO, 3.4, life, BRINE, FOAM, c.p.getId());
            c.sound(SoundEvents.HORSE_GALLOP, c.p.position(), 4, 0.7);
            c.sound(Reg.WAVE.get(), c.p.position(), 4, 1.3);
            c.act(3, t -> {
                if (t == 2) {
                    d.again(3, me[0]);
                }
                return true;
            });
            Set<Integer> had = new HashSet<>();
            double[] up = { 0 };
            c.act(life - 6, t -> {
                if (off[0] || t > 3 && !d.waiting(3, me[0]) || !c.p.isAlive() || c.p.getAbilities().flying) {
                    d.done(3, me[0]);
                    return false;
                }
                if (t == life - 7) {
                    d.done(3, me[0]);
                }
                Vec3 f = c.ahead(), at = c.p.position(), g = c.ground(at.add(f.scale(1.6)).add(0, 1.2, 0));
                d.noFall = 60;
                // over the ground, over the sea, and up steps
                boolean wet = !c.level.getFluidState(BlockPos.containing(at.x, at.y - 0.2, at.z)).isEmpty() || c.p.isInWater();
                double want = wet ? (c.p.isInWater() ? 0.28 : 0.02) : g.y + 0.9 - at.y;
                up[0] = Mth.clamp(want * 0.4, -0.5, 0.62);
                if (c.p.horizontalCollision) {
                    up[0] = Math.max(up[0], 0.5);
                }
                c.p.setDeltaMovement(f.x * 0.95, up[0], f.z * 0.95);
                c.p.hurtMarked = true;
                c.p.fallDistance = 0;
                for (LivingEntity e : c.foes(at.add(f.scale(2.6)).add(0, 0.6, 0), 3.6)) {
                    c.shove(e, f.scale(0.5).add(0, 0.16, 0));
                    if (t % 8 == 0 || had.add(e.getId())) {
                        c.hurt(e, 12);
                    }
                }
                if (t % 3 == 0) {
                    Ruin.smash(c.level, at.add(f.scale(3)).add(0, 1.6, 0), 2.4, 3, f, false);
                }
                if (t % 14 == 0) {
                    c.sound(SoundEvents.HORSE_GALLOP, at, 2.4, 0.8);
                    c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, at, 1.6, 0.8);
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.7, 380, 0x1A4A56), c -> {
            Vec3 mid = c.spot(60), f = flat(mid.subtract(c.p.position())), s = new Vec3(-f.z, 0, f.x);
            c.sound(Reg.HORN.get(), mid, 18, 0.35);
            c.fx(Fx.FLOOD, mid, new Vec3(0, 2.2, 0), 36, 330, BRINE, FOAM, 0);
            c.act(330, t -> {
                if (t % 40 == 0 && t < 80) {
                    c.fx(Fx.RIPPLE, mid, 30, 30, 9);
                    c.sound(Reg.QUAKE.get(), mid, 10, 0.5);
                    c.shake(mid, 1.4, 30, 120);
                }
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(mid, 34)) {
                        c.hurt(e, 3);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                    }
                }
                if (t == 60 || t == 120 || t == 170) {
                    // the young ones first
                    double a = t * 0.8;
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), o = c.about(mid, 14);
                    whale(c, c.ground(o.subtract(d.scale(18)).add(0, 8, 0)), c.ground(o.add(d.scale(14)).add(0, 8, 0)), 4.6, 46, 32);
                }
                if (t == 214) {
                    c.sound(Reg.HORN.get(), mid, 18, 0.3);
                    c.sound(SoundEvents.ELDER_GUARDIAN_CURSE, mid, 14, 0.3);
                    whale(c, c.ground(mid.subtract(s.scale(48)).add(0, 10, 0)), mid, 15, 84, 96);
                }
                return true;
            });
        }) };

    // --- Morpheus ------------------------------------------------------------------------------------------------------------

    /** Whatever comes to mind, falling out of the sky. */
    private static void thing(Cast c, Vec3 at, int which) {
        int high = 24;
        switch (which) {
            case 0 -> { // somebody's hammer
                c.fx(Fx.PROP, at.add(0, high, 0), at.add(0, 1.6, 0), 3.2, 12, STONE, 24, Moves.HAMMER + Moves.FALL);
                c.later(12, () -> land(c, at, 5, 34));
            }
            case 1 -> { // time stops
                c.fx(Fx.PROP, at, new Vec3(0, 2.4, 0), 2.4, 70, DREAM, 0, 16 + Moves.RISE);
                c.sound(SoundEvents.BELL_RESONATE, at, 3, 1.5);
                c.later(8, () -> c.foes(at, 6).forEach(e -> {
                    c.hurt(e, 8);
                    if (PowersNine.light(e)) {
                        Moves.still(c, e, 70);
                    }
                }));
            }
            case 2 -> { // an apple as big as a cart
                c.fx(Fx.PROP, at.add(0, high, 0), at.add(0, 1.4, 0), 1.7, 12, 0xFFD04A, 0, 20 + Moves.FALL);
                c.later(12, () -> {
                    c.fx(Fx.BLAST, at.add(0, 1.4, 0), 5, 34, 4);
                    c.hurt(at, 5.5, 24, 0.8);
                    c.mend(c.p, 12);
                    land(c, at, 3, 8);
                });
            }
            case 3 -> { // somebody they used to love
                c.fx(Fx.PROP, at.add(0, high, 0), at.add(0, 2, 0), 1.9, 14, 0xFF7A9A, 30, 21 + Moves.FALL);
                c.later(14, () -> {
                    c.fx(Fx.BLAST, at.add(0, 2, 0), 5, 34, 6);
                    c.sound(Reg.HEART.get(), at, 4, 1);
                    c.foes(at, 6).forEach(e -> {
                        c.hurt(e, 6);
                        if (e.isAlive()) {
                            Ally.charm(c.p, e, 300);
                            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 300, 0xFFB0C8, 0xFF7A9A, e.getId());
                        }
                    });
                });
            }
            case 4 -> { // being looked at
                c.fx(Fx.PROP, at.add(0, 7, 0), Vec3.ZERO, 2.2, 46, DREAM, 0, Moves.EYE + Moves.HOLD);
                c.act(40, t -> {
                    if (t % 8 == 4) {
                        for (LivingEntity e : Moves.first(c.foes(at, 9), 6)) {
                            c.fx(Fx.BEAM, at.add(0, 7, 0), middle(e), 0.24, 8, DREAM, SLEEP, 0);
                            c.hurt(e, 8);
                        }
                    }
                    return true;
                });
            }
            case 5 -> { // being late, and stepped on
                c.fx(Fx.PROP, at.add(0, high, 0), at.add(0, 0.2, 0), 3, 10, STONE, 16, Moves.FOOT + Moves.FALL);
                c.later(10, () -> land(c, at, 6, 36));
            }
            case 6 -> { // a whale. Why not?
                c.fx(Fx.LEAP, at.add(3, high + 6, 0), at.add(0, 0.4, 0), 2.6, 18, SEA, 0, Moves.WHALE);
                c.sound(SoundEvents.DOLPHIN_AMBIENT, at.add(0, 10, 0), 6, 0.3);
                c.later(18, () -> {
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 5, 34, 3);
                    land(c, at, 6, 38);
                });
            }
            default -> { // all the stairs you ever fell down
                c.fx(Fx.PROP, at.add(0, high + 8, 0), at.add(0, 2, 0), 2.6, 16, 0xE8F2FF, 0, Moves.MOON + Moves.FALL);
                c.later(16, () -> {
                    c.fx(Fx.BLAST, at.add(0, 2, 0), 6, 36, 9);
                    land(c, at, 6, 34);
                });
            }
        }
    }

    private static final int THINGS = 8;

    private static void land(Cast c, Vec3 at, double r, double harm) {
        c.fx(Fx.SHOCK, at, r * 2.2, 18, DREAM, SLEEP, 0);
        c.fx(Fx.BLAST, at.add(0, 0.8, 0), r * 0.7, 28, 2);
        c.shake(at, 0.6 + r * 0.18, 12, 44);
        c.sound(Reg.BOOM.get(), at, 4, 1.1);
        c.hurt(at, r, harm, 1);
        Ruin.crater(c.level, at, r * 0.55, 0.6, 18, 0);
    }

    /** A maze of dream walls round everyone who's there. */
    private static void maze(Cast c) {
        Vec3 o = c.spot(44);
        int n = 8, w = n * 2 + 1, high = 4, life = 340;
        int[] grid = new int[w * w];
        java.util.Arrays.fill(grid, 1);
        // it's dug out from the middle, turning at random
        java.util.ArrayDeque<int[]> path = new java.util.ArrayDeque<>();
        path.push(new int[] { n / 2 * 2 + 1, n / 2 * 2 + 1 });
        grid[(n / 2 * 2 + 1) * w + n / 2 * 2 + 1] = 0;
        int[][] ways = { { 2, 0 }, { -2, 0 }, { 0, 2 }, { 0, -2 } };
        while (!path.isEmpty()) {
            int[] at = path.peek();
            int first = c.r.nextInt(4);
            boolean went = false;
            for (int i = 0; i < 4 && !went; i++) {
                int[] d = ways[(first + i) % 4];
                int x = at[0] + d[0], z = at[1] + d[1];
                if (x > 0 && z > 0 && x < w && z < w && grid[z * w + x] == 1) {
                    grid[z * w + x] = 0;
                    grid[(at[1] + d[1] / 2) * w + at[0] + d[0] / 2] = 0;
                    path.push(new int[] { x, z });
                    went = true;
                }
            }
            if (!went) {
                path.pop();
            }
        }
        Vec3 corner = o.subtract(w / 2.0, 0, w / 2.0);
        Map<BlockPos, BlockState> put = new LinkedHashMap<>();
        Block[] walls = { Blocks.AMETHYST_BLOCK, Blocks.PURPUR_BLOCK, Blocks.PURPUR_BLOCK, Blocks.QUARTZ_BRICKS };
        c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, o, 6, 0.5);
        c.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, o, 6, 0.6);
        c.fx(Fx.SHOCK, o, 18, 26, DREAM, SLEEP, 0);
        c.fx(Fx.FLOOD, o, new Vec3(0, 1.2, 0), 13, life, DREAM, SLEEP, 1);
        if (Ruin.allowed(c.level)) {
            // where each wall stands, looked for before there are any walls to stand on
            int[] foot = new int[w * w];
            for (int i = 0; i < foot.length; i++) {
                foot[i] = Mth.floor(c.ground(new Vec3(corner.x + i % w + 0.5, o.y + 2.5, corner.z + i / w + 0.5)).y + 0.1);
            }
            c.act(high * 4, t -> {
                if (t % 4 != 0) {
                    return true;
                }
                int y = t / 4;
                for (int i = 0; i < foot.length; i++) {
                    if (grid[i] == 0 || Math.abs(foot[i] - o.y) > 5) {
                        continue;
                    }
                    BlockPos p = new BlockPos(Mth.floor(corner.x) + i % w, foot[i] + y, Mth.floor(corner.z) + i / w);
                    if (c.level.getBlockState(p).canBeReplaced() && !c.p.getBoundingBox().intersects(new AABB(p))) {
                        BlockState b = walls[Math.floorMod(i * 7 + y * 3, walls.length)].defaultBlockState();
                        Ruin.put(c.level, p, b, 3);
                        put.put(p, b);
                    }
                }
                c.sound(SoundEvents.AMETHYST_BLOCK_PLACE, o, 4, 0.6 + y * 0.1);
                return true;
            });
        }
        double half = w / 2.0;
        c.act(life, t -> {
            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(half, 6, half), c::foe)) {
                if (t % 20 == 0) {
                    // it can't find you, or the way out
                    Minds.lose(c, e, 24);
                    c.give(e, MobEffects.CONFUSION, 60, 0);
                }
                if (t % 40 == 20) {
                    c.hurt(e, 4);
                }
            }
            return true;
        });
        Act.undo(c.level, life, () -> {
            for (Map.Entry<BlockPos, BlockState> b : put.entrySet()) {
                if (c.level.getBlockState(b.getKey()).is(b.getValue().getBlock())) {
                    Ruin.gone(c.level, b.getKey());
                }
            }
        });
        c.later(life, () -> {
            // it falls in as they wake
            c.fx(Fx.DEBRIS, o.add(0, 2, 0), UP.scale(0.2), 0.5, 60, 0, 60, Block.getId(Blocks.PURPUR_BLOCK.defaultBlockState()));
            c.fx(Fx.DEBRIS, o.add(0, 2, 0), UP.scale(0.2), 0.6, 60, 0, 40, Block.getId(Blocks.AMETHYST_BLOCK.defaultBlockState()));
            c.fx(Fx.BLAST, o.add(0, 1.5, 0), 9, 40, 9);
            c.fx(Fx.SHOCK, o, 22, 24, DREAM, SLEEP, 0);
            c.shake(o, 1.8, 24, 60);
            c.sound(SoundEvents.GLASS_BREAK, o, 6, 0.5);
            c.sound(Reg.BOOM.get(), o, 4, 1);
            c.hurt(o, half, 34, 0.5);
        });
    }

    /** One of horn, one of ivory: go in at either and come out at the other. */
    private static void doors(Cast c) {
        Divine d = Divine.of(c.p);
        Vec3 f = c.ahead(), a = c.ground(c.p.position().add(f.scale(4)).add(0, 1.5, 0));
        int life = 900;
        c.fx(Fx.DOOR, a, f.scale(-1), 3.6, life, SLEEP, DREAM, 0);
        c.sound(Reg.GATE.get(), a, 2.5, 1.6);
        c.p.displayClientMessage(Component.translatable("theomachy.door"), true);
        Vec3[] b = { null };
        int[] age = { 0 };
        Runnable[] me = { null };
        me[0] = () -> {
            b[0] = c.spot(90);
            Vec3 g = c.ahead();
            c.fx(Fx.DOOR, b[0], g.scale(-1), 3.6, life - age[0], SLEEP, DREAM, 1);
            c.fx(Fx.SHOCK, b[0], 6, 16, DREAM, SLEEP, 0);
            c.sound(Reg.GATE.get(), b[0], 3, 1.6);
        };
        c.act(3, t -> {
            if (t == 2) {
                d.again(3, me[0]);
            }
            return true;
        });
        Map<Integer, Integer> just = new HashMap<>();
        c.act(life, t -> {
            age[0] = t;
            if (b[0] == null) {
                if (t > 3 && !d.waiting(3, me[0])) {
                    return false;
                }
                if (t == 300) {
                    d.done(3, me[0]);
                    return false;
                }
                return true;
            }
            for (int i = 0; i < 2; i++) {
                Vec3 in = i == 0 ? a : b[0], out = i == 0 ? b[0] : a;
                for (Entity e : c.level.getEntities((Entity) null, new AABB(in, in).inflate(0.9, 0, 0.9).expandTowards(0, 2.6, 0), x -> !x.isSpectator() && !(x instanceof Titan))) {
                    if (t - just.getOrDefault(e.getId(), -40) < 30) {
                        continue;
                    }
                    just.put(e.getId(), t);
                    c.fx(Fx.BLAST, e.position().add(0, 1, 0), 1.6, 18, 9);
                    e.teleportTo(out.x, out.y + 0.1, out.z);
                    e.fallDistance = 0;
                    c.fx(Fx.BLAST, out.add(0, 1, 0), 1.6, 18, 9);
                    c.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, out, 2, 1.2);
                    if (e instanceof LivingEntity l && c.foe(l)) {
                        // it's a shock, to somebody who didn't mean to
                        c.hurt(l, 8);
                        Minds.lose(c, l, 40);
                    }
                }
            }
            return true;
        });
    }

    /** What the ground is made of when nobody is awake. */
    private static final Block[] CLOTH = { Blocks.PINK_WOOL, Blocks.MAGENTA_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.PURPLE_WOOL, Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_CONCRETE, Blocks.PINK_CONCRETE, Blocks.AMETHYST_BLOCK, Blocks.YELLOW_WOOL, Blocks.SNOW_BLOCK };

    static final Power[] MORPHEUS = {
        Power.of("point", 9, 9, 24, c -> {
            Vec3 at = c.spot(60);
            c.spray(c.hand(), c.look().scale(0.6), 13, 18, 0.3, 30, DREAM);
            c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, c.p.position(), 3, 0.7);
            // never the same one twice
            Divine d = Divine.of(c.p);
            int k = c.r.nextInt(THINGS - 1);
            d.combo = (k + 1 + d.combo) % THINGS;
            thing(c, at, d.combo);
        }),
        Power.of("raise", 22, 18, 420, PowersTen::maze),
        Power.of("wave", 13, 14, 220, c -> {
            Vec3 at = c.p.position(), f = c.look();
            c.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, at, 4, 1.8);
            c.fx(Fx.SHOCK, at.add(c.ahead().scale(8)), 20, 24, DREAM, SLEEP, 1);
            c.spray(c.hand(), f, 13, 50, 0.7, 40, DREAM);
            for (LivingEntity e : c.foes(at, 30)) {
                if (e.position().subtract(at).normalize().dot(f) < 0.3 && e.position().distanceTo(at) > 5) {
                    continue;
                }
                c.fx(Fx.BLAST, middle(e), 1.4 + e.getBbWidth(), 20, 9);
                if (Small.can(e)) {
                    Small.shrink(c, e, 300);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 300, 1);
                    c.sound(SoundEvents.CHICKEN_EGG, e.position(), 1.6, 1.8);
                } else {
                    c.hurt(e, 20);
                    c.give(e, MobEffects.WEAKNESS, 200, 2);
                }
            }
        }),
        Power.of("cast", 19, 14, 300, PowersTen::doors),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.8, 400, 0xC89AE0), c -> {
            Vec3 mid = c.spot(58);
            int life = 300, wide = 30;
            c.sound(Reg.CHOIR.get(), mid, 14, 1.2);
            c.sound(Reg.LYRE.get(), mid, 12, 0.5);
            Map<BlockPos, BlockState[]> was = new LinkedHashMap<>();
            for (int i = 0; i < 7; i++) {
                double a = i * 0.898;
                int[] what = { Moves.EYE, 16, 20, 21, Moves.MOON, Moves.CONCH, 27 };
                c.fx(Fx.PROP, mid.add(Math.cos(a) * 22, 15 + i % 3 * 4, Math.sin(a) * 22), Vec3.ZERO, i == 4 ? 2 : 2.6, life - 20, DREAM, 0, what[i] + Moves.HOLD);
            }
            c.act(life, t -> {
                if (t < 70 && Ruin.allowed(c.level)) {
                    // it spreads outward: the ground forgets what it was
                    double r0 = wide * t / 70.0, r1 = wide * (t + 1) / 70.0;
                    int n = Mth.ceil(r1);
                    for (int x = -n; x <= n; x++) {
                        for (int z = -n; z <= n; z++) {
                            double q = Math.sqrt(x * x + z * z);
                            if (q < r0 || q >= r1) {
                                continue;
                            }
                            int bx = Mth.floor(mid.x) + x, bz = Mth.floor(mid.z) + z;
                            BlockPos p = new BlockPos(bx, c.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) - 1, bz);
                            BlockState b = c.level.getBlockState(p);
                            if (b.isAir() || b.hasBlockEntity() || !b.getFluidState().isEmpty() || !b.isCollisionShapeFullBlock(c.level, p) || b.getDestroySpeed(c.level, p) < 0) {
                                continue;
                            }
                            double v = Math.sin(bx * 0.31) + Math.cos(bz * 0.27) + Math.sin((bx + bz) * 0.17);
                            BlockState s = CLOTH[Math.floorMod((int) Math.floor((v + 3) * 1.7), CLOTH.length)].defaultBlockState();
                            was.put(p, new BlockState[] { b, s });
                            Ruin.put(c.level, p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
                if (t % 2 == 0) {
                    for (LivingEntity e : c.foes(mid, wide)) {
                        if (t % 20 == 0) {
                            Minds.lose(c, e, 24);
                            c.hurt(e, 4);
                        }
                        if (!(e instanceof Titan)) {
                            // nothing weighs anything
                            Vec3 g = c.ground(e.position().add(0, 0.3, 0));
                            double y = g.y + 5 + Math.sin(t * 0.05 + e.getId()) * 2 - e.getY();
                            e.setDeltaMovement(Math.sin(t * 0.03 + e.getId()) * 0.10, Mth.clamp(y * 0.1, -0.2, 0.3), Math.cos(t * 0.04 + e.getId()) * 0.10);
                            e.hurtMarked = true;
                            e.fallDistance = 0;
                        }
                    }
                }
                if (t % 16 == 8 && t < 250) {
                    List<LivingEntity> l = c.foes(mid, wide);
                    Vec3 at = l.isEmpty() || c.r.nextInt(3) == 0 ? c.ground(c.about(mid, wide - 4).add(0, 14, 0)) : c.ground(l.get(c.r.nextInt(l.size())).position().add(0, 0.5, 0));
                    thing(c, at, c.r.nextInt(THINGS));
                }
                if (t % 9 == 0 && t < 260) {
                    Ruin.topple(c.level, c.ground(c.about(mid, wide - 6).add(0, 8, 0)), 5, 0.4, 0.3);
                }
                return true;
            });
            Act.undo(c.level, life + 6, () -> was.forEach((p, s) -> {
                if (c.level.getBlockState(p).is(s[1].getBlock())) {
                    Ruin.restore(c.level, p, s[0]);
                }
            }));
            // and the bits of it that were thrown about, once they've come down
            Act.undo(c.level, life + 70, () -> Ruin.sweep(c.level, mid, wide + 30, b -> java.util.Arrays.asList(CLOTH).contains(b.getBlock())));
            c.later(life, () -> {
                // and then everybody wakes up
                c.flash(mid, 1.3, 26, 150, WHITE);
                c.fx(Fx.SHOCK, mid, 60, 36, DREAM, SLEEP, 0);
                c.fx(Fx.BLAST, mid.add(0, 6, 0), 20, 50, 9);
                c.shake(mid, 4, 44, 150);
                c.sound(SoundEvents.GLASS_BREAK, mid, 16, 0.4);
                c.sound(Reg.BOOM.get(), mid, 16, 0.5);
                for (LivingEntity e : c.foes(mid, wide + 2)) {
                    c.hurt(e, 64);
                    c.shove(e, new Vec3(0, -1.6, 0));
                }
                Ruin.topple(c.level, mid, wide, 0.8, 1);
                Ruin.crater(c.level, mid, 8, 0.4, 30, 0);
            });
        }) };

    private PowersTen() {
    }
}
