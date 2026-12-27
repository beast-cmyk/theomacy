package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Zeus, Poseidon, Hades, Hera and Demeter. */
final class PowersOne {
    private static final int WHITE = 0xFFFFFF, SEA = 0x9FE8F0, FOAM = 0xDFF8FA;

    // --- Zeus ----------------------------------------------------------------------------------------------------------------

    static void bolt(Cast c, Vec3 from, Vec3 to, double thick, double radius, double harm) {
        c.fx(Fx.BOLT, from, to, thick, 11, 0xBFE2FF, 0, 6);
        c.fx(Fx.BLAST, to, 1.6 + radius * 0.7, 16, 4);
        c.spray(to, new Vec3(0, 1, 0), 0, 26, 0.55, 26, 0xCFE8FF);
        c.flash(to, 0.35, 7, 40, 0xDCEEFF);
        c.sound(Reg.THUNDER.get(), to, 6, 0.9 + c.r.nextDouble() * 0.35);
        c.hurt(to, radius + 1.5, harm, 0.7);
    }

    static final Power[] ZEUS = {
        Power.of("hurl", 16, 10, 16, c -> {
            Vec3 to = c.aim(110);
            bolt(c, c.hand(), to, 0.5, 3.2, 22);
            c.fx(Fx.SHOCK, c.ground(to), 6, 14);
            c.shake(to, 0.7, 10, 34);
            Ruin.crater(c.level, to, 2.7, 0.8, 8, 1);
            Vec3 last = to;
            for (LivingEntity e : Moves.first(c.foes(to, 9), 4)) {
                Vec3 n = e.position().add(0, e.getBbHeight() * 0.6, 0);
                c.fx(Fx.BOLT, last, n, 0.2, 9, 0xBFE2FF, 0, 2);
                c.hurt(e, 9);
                last = n;
            }
        }),
        Power.of("cast", 19, 16, 70, c -> {
            // it goes from one to the next
            Set<LivingEntity> done = new HashSet<>();
            Vec3[] at = { c.hand() };
            c.sound(SoundEvents.TRIDENT_THUNDER, c.p.position(), 3, 1.4);
            c.act(26, t -> {
                if (t % 2 != 0) {
                    return true;
                }
                LivingEntity next = null;
                if (done.isEmpty()) {
                    next = c.target(40, 5);
                }
                if (next == null) {
                    for (LivingEntity e : c.foes(at[0], done.isEmpty() ? 26 : 15)) {
                        if (!done.contains(e)) {
                            next = e;
                            break;
                        }
                    }
                }
                if (next == null) {
                    if (done.isEmpty()) {
                        Vec3 w = c.wall(40);
                        c.fx(Fx.BOLT, at[0], w, 0.3, 9, 0xBFE2FF, 0, 5);
                        Ruin.crater(c.level, w, 1.4, 0.8, 5, 1);
                    }
                    return false;
                }
                done.add(next);
                Vec3 n = next.position().add(0, next.getBbHeight() * 0.6, 0);
                c.fx(Fx.BOLT, at[0], n, 0.34, 10, 0xBFE2FF, 0, 4);
                c.spray(n, new Vec3(0, 1, 0), 0, 14, 0.4, 20, 0xCFE8FF);
                c.sound(Reg.THUNDER.get(), n, 2.5, 1.7);
                c.hurt(next, 16);
                c.give(next, MobEffects.MOVEMENT_SLOWDOWN, 40, 3);
                at[0] = n;
                return done.size() < 13;
            });
        }),
        Power.of("clap", 15, 18, 90, c -> {
            Vec3 at = c.p.position(), f = c.ahead();
            c.fx(Fx.SHOCK, at.add(0, 0.2, 0), 24, 18);
            c.fx(Fx.RIPPLE, at, 18, 26, 12);
            c.flash(at, 0.8, 9, 60, 0xE8F4FF);
            c.shake(at, 1.8, 22, 60);
            c.sound(Reg.THUNDER.get(), at, 9, 0.6);
            c.sound(Reg.BOOM.get(), at, 5, 1.2);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9;
                Vec3 e = c.ground(at.add(Math.cos(a) * 11, 1, Math.sin(a) * 11));
                c.fx(Fx.BOLT, at.add(0, 1.2, 0), e, 0.22, 9, 0xBFE2FF, 0, 3);
            }
            for (LivingEntity e : c.foes(at, 22)) {
                Vec3 d = e.position().subtract(at);
                double near = 1 - d.length() / 26, front = d.normalize().dot(f) > 0 ? 1.4 : 0.8;
                c.hurt(e, 20 * near * front);
                c.shove(e, d.multiply(1, 0, 1).normalize().scale(2.6 * near * front).add(0, 0.8 * near, 0));
            }
            Ruin.topple(c.level, at.add(f.scale(9)), 16, 0.62, 0.9);
        }),
        Power.of("dash", 3, 12, 34, c -> {
            Vec3 a = c.p.position().add(0, 1, 0), way = c.look();
            Vec3 b = c.wall(56).subtract(way.scale(1.2));
            c.fx(Fx.BOLT, a, b, 0.9, 12, 0xBFE2FF, 0, 9);
            c.fx(Fx.BLAST, a, 2.4, 14, 4);
            Set<LivingEntity> hit = new HashSet<>();
            for (double s = 0; s < a.distanceTo(b); s += 2) {
                hit.addAll(c.foes(a.add(way.scale(s)), 3));
            }
            hit.forEach(e -> c.hurt(e, 18));
            Divine.of(c.p).noFall = 80;
            Vec3 to = c.ground(b).distanceTo(b) < 3 ? c.ground(b) : b.subtract(0, 1, 0);
            c.p.teleportTo(to.x, to.y, to.z);
            c.p.fallDistance = 0;
            c.fx(Fx.SHOCK, to, 9, 16);
            c.fx(Fx.BLAST, to.add(0, 1, 0), 3, 16, 4);
            c.flash(to, 0.5, 8, 30, 0xDCEEFF);
            c.hurt(to, 6, 14, 1.1);
            c.sound(Reg.THUNDER.get(), to, 6, 1.3);
        }),
        Power.of("storm", 28, 60, 700, c -> c.sky(c.p.position(), 1, 300, 0x2A3440), c -> {
            Vec3 at = c.spot(90);
            c.fx(Fx.VORTEX, at.add(0, 58, 0), new Vec3(0, 10, 0), 58, 250, 0x39424E, 0x8FD0FF, 4);
            c.sound(Reg.CHOIR.get(), c.p.position(), 3, 0.8);
            c.act(210, t -> {
                if (t < 150 && t % (t < 60 ? 5 : 3) == 0) {
                    List<LivingEntity> l = c.foes(at, 42);
                    Vec3 to = !l.isEmpty() && c.r.nextInt(3) > 0 ? l.get(c.r.nextInt(l.size())).position() : c.ground(c.about(at, 40).add(0, 30, 0));
                    bolt(c, to.add(c.r.nextGaussian() * 9, 56, c.r.nextGaussian() * 9), to, 0.7, 3.4, 16);
                    c.shake(to, 0.8, 9, 50);
                    Ruin.crater(c.level, to, 2.2 + c.r.nextDouble() * 1.4, 0.8, 9, 1);
                    Ruin.topple(c.level, to, 5, 0.4, 0.6);
                }
                if (t == 185) {
                    // the last of them
                    for (int i = 0; i < 5; i++) {
                        c.fx(Fx.BOLT, at.add(c.r.nextGaussian() * 5, 62, c.r.nextGaussian() * 5), at.add(c.r.nextGaussian(), 0, c.r.nextGaussian()), 2.2, 22, 0xD8ECFF, 0, 14);
                    }
                    c.fx(Fx.PILLAR, at, new Vec3(0, 64, 0), 6, 30);
                    c.fx(Fx.SHOCK, at, 46, 34);
                    c.fx(Fx.RIPPLE, at, 34, 40, 24);
                    c.fx(Fx.CRACK, at, 20, 160);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 17, 44, 0);
                    c.flash(at, 1.4, 22, 140, WHITE);
                    c.shake(at, 4, 50, 130);
                    c.sound(Reg.THUNDER.get(), at, 16, 0.45);
                    c.sound(Reg.BOOM.get(), at, 14, 0.6);
                    c.hurt(at, 26, 80, 3);
                    Ruin.crater(c.level, at, 13, 0.7, 50, 1);
                    Ruin.topple(c.level, at, 30, 0.8, 1.4);
                }
                return true;
            });
        }) };

    // --- Poseidon ------------------------------------------------------------------------------------------------------------

    static void splash(Cast c, Vec3 at, double size) {
        c.spray(at, new Vec3(0, 1, 0), 2, (int) (22 + size * 9), 0.35 + size * 0.05, 34, SEA);
        c.spray(at, new Vec3(0, 1, 0), 3, (int) (10 + size * 4), 0.3 + size * 0.05, 26, FOAM);
        c.fx(Fx.BLAST, at, size, 24, 3);
        c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, at, 1.5 + size * 0.4, 0.8);
    }

    /** A wall of water that takes everything with it. */
    static void wave(Cast c, Vec3 from, Vec3 way, double width, double high, double far, double harm) {
        double speed = 1.05;
        int life = (int) (far / speed);
        c.fx(Fx.WAVE, from, way.scale(far), width, life, SEA, FOAM, (int) (high * 10));
        c.sound(Reg.WAVE.get(), from, 9, 0.9);
        c.shake(from, 0.9, life, 60);
        Vec3 side = new Vec3(-way.z, 0, way.x);
        Set<Integer> hit = new HashSet<>();
        c.act(life, t -> {
            Vec3 mid = c.ground(from.add(way.scale(t * speed)).add(0, 3, 0));
            for (LivingEntity e : c.foes(mid.add(0, high * 0.4, 0), width * 0.6)) {
                Vec3 d = e.position().subtract(mid);
                if (Math.abs(d.dot(way)) < 3.2 && Math.abs(d.dot(side)) < width * 0.55 && d.y < high) {
                    if (hit.add(e.getId())) {
                        c.hurt(e, harm);
                    }
                    e.setDeltaMovement(way.scale(e instanceof Titan ? 0.1 : 1.0).add(0, 0.18, 0));
                    e.hurtMarked = true;
                }
            }
            if (Ruin.allowed(c.level)) {
                double grown = Math.min(1, t / 8.0) * Math.min(1, (life - t) / 12.0);
                for (double s = -width / 2; s <= width / 2; s += 1) {
                    double edge = 1 - Math.pow(Math.abs(s) / (width / 2), 3);
                    Vec3 g = c.ground(mid.add(side.scale(s)).add(0, 4, 0));
                    int tall = (int) (high * edge * grown);
                    for (int y = 0; y < tall; y++) {
                        BlockPos q = BlockPos.containing(g.x, g.y + y, g.z);
                        BlockState b = c.level.getBlockState(q);
                        if (!b.isAir() && Ruin.gives(c.level, q, b, Ruin.built(b) ? 5 : 1.0) && b.getFluidState().isEmpty()) {
                            if (c.r.nextInt(4) == 0) {
                                Ruin.fling(c.level, q, way.scale(0.8).add(0, 0.25, 0));
                            } else {
                                Ruin.gone(c.level, q);
                            }
                        }
                    }
                    if (c.r.nextInt(5) == 0) {
                        Ruin.wet(c.level, BlockPos.containing(g), 3 + c.r.nextInt(3));
                    }
                }
            }
            return true;
        });
    }

    static final Power[] POSEIDON = {
        Power.of("hurl", 16, 10, 18, c -> {
            Vec3 a = c.hand(), to = c.aim(90);
            LivingEntity e = c.target(90, 1.2);
            c.fx(Fx.PROP, a, to, 2.2, Moves.flight(a, to, 2.6), SEA, 30, Moves.TRIDENT);
            c.sound(SoundEvents.TRIDENT_THROW, a, 2, 0.7);
            Moves.hurl(c, a, to, e, 2.6, 1.6, w -> {
                splash(c, w, 4);
                c.fx(Fx.SHOCK, c.ground(w), 7, 16);
                c.hurt(w, 4.5, 24, 1.2);
                c.shake(w, 0.7, 10, 32);
                c.sound(SoundEvents.TRIDENT_RIPTIDE_3, w, 3, 0.8);
                Ruin.crater(c.level, w, 2.6, 0.8, 8, 0);
            });
        }),
        Power.of("scoop", 13, 24, 130, c -> wave(c, c.p.position().add(c.ahead().scale(3)), c.ahead(), 28, 10, 62, 26)),
        Power.of("plant", 17, 26, 150, c -> {
            Vec3 at = c.p.position().add(c.ahead().scale(1.5));
            c.fx(Fx.RIPPLE, at, 30, 46, 22);
            c.fx(Fx.SHOCK, at, 28, 24);
            c.fx(Fx.CRACK, at, 22, 170);
            c.shake(at, 3, 60, 90);
            c.sound(Reg.QUAKE.get(), at, 10, 1);
            c.sound(Reg.BOOM.get(), at, 6, 0.8);
            Ruin.quake(c.level, at.add(c.ahead().scale(6)), 26, 9);
            c.act(40, t -> {
                double ring = t * 0.75;
                if (t % 2 == 0) {
                    for (LivingEntity e : c.foes(at, ring + 2)) {
                        if (Math.abs(e.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) - ring) < 2.2 && e.onGround()) {
                            c.hurt(e, 15);
                            c.shove(e, new Vec3(0, 0.95, 0));
                        }
                    }
                    Vec3 q = c.ground(c.about(at, ring + 1).add(0, 4, 0));
                    c.fx(Fx.DEBRIS, q, new Vec3(0, 1, 0), 0.5, 70, 0, 10, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, q)));
                }
                return true;
            });
        }),
        Power.of("dash", 2, 10, 30, c -> {
            c.sound(SoundEvents.TRIDENT_RIPTIDE_3, c.p.position(), 3, 0.9);
            Moves.dash(c, 1.9, 22, 14, 2.5, at -> {
                splash(c, at, 1.5);
                if (c.r.nextInt(3) == 0) {
                    Ruin.wet(c.level, BlockPos.containing(at), 5);
                }
            });
        }),
        Power.of("storm", 28, 60, 700, c -> c.sky(c.p.position(), 0.85, 300, 0x1E3A44), c -> {
            Vec3 at = c.spot(80);
            c.fx(Fx.VORTEX, at, new Vec3(0, 26, 0), 22, 200, SEA, FOAM, 0);
            c.sound(Reg.WAVE.get(), at, 14, 0.6);
            c.shake(at, 1.1, 200, 80);
            c.act(200, t -> {
                Moves.suck(c, at.add(0, 5, 0), 34, 0.16, 0.22);
                if (t % 8 == 0) {
                    c.hurt(at.add(0, 6, 0), 20, 9, 0);
                }
                if (t % 5 == 0) {
                    double a = t * 0.23, d = 5 + (t % 60) * 0.3;
                    Ruin.topple(c.level, c.ground(at.add(Math.cos(a) * d, 5, Math.sin(a) * d)), 6, 0.45, 1.1);
                    Ruin.crater(c.level, c.ground(at.add(Math.cos(a) * d * 0.5, 3, Math.sin(a) * d * 0.5)), 2.6, 0.7, 6, 0);
                }
                if (t == 196) {
                    // it lets go
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 3;
                        wave(c, at, new Vec3(Math.cos(a), 0, Math.sin(a)), 24, 8, 34, 16);
                    }
                    splash(c, at.add(0, 6, 0), 15);
                    c.fx(Fx.SHOCK, at, 40, 30);
                    c.sound(Reg.BOOM.get(), at, 12, 0.7);
                    Ruin.each(c.level, at, 11, 7, (q, d) -> Ruin.wet(c.level, q, 1));
                }
                return true;
            });
        }) };

    // --- Hades ---------------------------------------------------------------------------------------------------------------

    static final Power[] HADES = {
        Power.of("beam_in", 9, 14, 60, c -> {
            c.sound(Reg.GATE.get(), c.p.position(), 2, 1.5);
            com.theomachy.net.Net.clip(c.p, "beam", 44);
            Moves.stream(c, 44, 26, 2.2, 7, end -> {
                c.fx(Fx.BLAST, end, 2.6, 18, 1);
                Ruin.burn(c.level, end, 3.4, 0.6, true);
                for (LivingEntity e : c.foes(end, 3.5)) {
                    e.setSecondsOnFire(6);
                    c.give(e, MobEffects.WITHER, 60, 1);
                }
            });
        }),
        Power.of("crush", 16, 18, 90, c -> {
            Vec3 at = c.spot(40);
            List<LivingEntity> l = Moves.first(c.foes(at, 13), 9);
            c.fx(Fx.CRACK, at, 9, 110);
            c.sound(Reg.CHAINS.get(), at, 5, 0.8);
            for (LivingEntity e : l) {
                for (int i = 0; i < 3; i++) {
                    c.fx(Fx.CHAINS, c.ground(c.about(e.position(), 4).add(0, 1, 0)), Vec3.ZERO, 0.5, 80, 0x46F0C8, 0, e.getId());
                }
                c.hurt(e, 14);
                Moves.root(c, e, 80);
            }
            c.act(80, t -> {
                if (t % 10 == 9) {
                    l.forEach(e -> c.hurt(e, 6));
                }
                if (t == 78) {
                    for (LivingEntity e : l) {
                        // and pulled down
                        c.fx(Fx.BLAST, e.position(), 3, 18, 1);
                        c.hurt(e, 18);
                        Ruin.crater(c.level, e.position(), 1.8, 1.6, 6, 2);
                    }
                }
                return true;
            });
        }),
        Power.of("raise", 22, 30, 300, c -> {
            c.sound(Reg.GATE.get(), c.p.position(), 4, 0.9);
            for (int i = 0; i < 8; i++) {
                double a = c.p.getYRot() * Math.PI / 180 + Math.PI / 2 + (i - 3.5) * 0.42;
                Vec3 at = c.ground(c.p.position().add(Math.cos(a) * 5, 2, Math.sin(a) * 5));
                c.later(i * 3, () -> {
                    c.fx(Fx.CRACK, at, 2.2, 60);
                    c.fx(Fx.BLAST, at, 2, 18, 1);
                    c.spray(at, new Vec3(0, 1, 0), 12, 3, 0.12, 50, WHITE);
                    Ally.call(c.p, Ally.SHADE, at, 1200);
                });
            }
        }),
        Power.of("fan", 12, 14, 260, c -> {
            Divine d = Divine.of(c.p);
            d.veil = 400;
            c.p.setInvisible(true);
            c.fx(Fx.BLAST, c.p.position().add(0, 1, 0), 4, 30, 2);
            c.spray(c.p.position().add(0, 1, 0), new Vec3(0, 0.3, 0), 12, 9, 0.3, 50, WHITE);
            c.sound(SoundEvents.ENDERMAN_TELEPORT, c.p.position(), 1, 0.4);
            for (LivingEntity e : c.foes(c.p.position(), 40)) {
                if (e instanceof Mob m && m.getTarget() == c.p) {
                    m.setTarget(null);
                }
            }
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 400, 1);
        }),
        Power.of("judge", 33, 60, 700, c -> c.sky(c.p.position(), 0.95, 260, 0x140E22), c -> {
            Vec3 at = c.spot(70);
            c.fx(Fx.CRACK, at, 17, 220);
            c.fx(Fx.VORTEX, at, new Vec3(0, 22, 0), 13, 190, 0x46F0C8, 0x5B4A86, 3);
            c.sound(Reg.GATE.get(), at, 14, 0.6);
            c.shake(at, 2.2, 190, 90);
            Ruin.crater(c.level, at, 11, 1.5, 50, 2);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + 0.3;
                Vec3 h = at.add(Math.cos(a) * 11, -3, Math.sin(a) * 11);
                c.later(12 + i * 9, () -> {
                    c.fx(Fx.PROP, h, new Vec3(0, 12, 0), 5.5, 120, 0x46F0C8, 20, Moves.HAND + Moves.RISE);
                    c.sound(Reg.BOOM.get(), h, 5, 1.1);
                    Ruin.topple(c.level, h, 9, 0.7, 0.4);
                });
            }
            c.act(190, t -> {
                Moves.suck(c, at.add(0, -4, 0), 30, 0.2, 0.05);
                if (t % 10 == 0) {
                    c.hurt(at, 15, 13, 0);
                    c.spray(c.about(at, 9), new Vec3(0, 1, 0), 12, 3, 0.2, 60, WHITE);
                }
                if (t == 186) {
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 15, 40, 1);
                    c.fx(Fx.SHOCK, at, 34, 30);
                    c.flash(at, 0.9, 16, 80, 0x46F0C8);
                    c.sound(Reg.BOOM.get(), at, 14, 0.5);
                    c.hurt(at, 22, 60, 2);
                    Ruin.burn(c.level, at, 22, 0.35, true);
                    Ruin.topple(c.level, at, 24, 0.7, 1);
                }
                return true;
            });
        }) };

    // --- Hera ----------------------------------------------------------------------------------------------------------------

    static final Power[] HERA = {
        Power.of("fan", 12, 10, 24, c -> {
            Vec3 a = c.eye(), look = c.look(), side = c.side();
            List<LivingEntity> l = c.foes(c.aim(40), 14);
            c.sound(SoundEvents.PHANTOM_FLAP, a, 2, 1.5);
            for (int i = 0; i < 11; i++) {
                double s = (i - 5) * 0.17;
                Vec3 to = l.isEmpty() ? a.add(look.scale(40).add(side.scale(s * 40))) : null;
                LivingEntity e = l.isEmpty() ? null : l.get(i % l.size());
                Vec3 from = a.add(side.scale(s * 2.2)).add(0, 0.6 - Math.abs(s), 0), goal = e == null ? to : e.position().add(0, e.getBbHeight() * 0.5, 0);
                c.later(Math.abs(i - 5), () -> {
                    c.fx(Fx.PROP, from, goal, 1.3, Moves.flight(from, goal, 2.3), 0xF0C95A, 8, Moves.FEATHER);
                    Moves.hurl(c, from, goal, e, 2.3, 1.1, w -> {
                        c.hurt(w, 1.6, 9, 0.2);
                        c.spray(w, new Vec3(0, 1, 0), 7, 3, 0.25, 40, WHITE);
                        c.fx(Fx.BLAST, w, 1.3, 12, 4);
                        Ruin.smash(c.level, w, 1.2, 3, look);
                    });
                });
            }
        }),
        Power.of("point", 9, 20, 200, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 26, 22);
            c.fx(Fx.RIPPLE, at, 20, 26, 6);
            c.sound(Reg.CHOIR.get(), at, 4, 0.7);
            c.shake(at, 1.2, 20, 40);
            for (LivingEntity e : c.foes(at, 26)) {
                // on your knees
                c.hurt(e, 8);
                c.fx(Fx.PILLAR, e.position(), new Vec3(0, 9, 0), 0.7, 34);
                Moves.root(c, e, 120);
                c.give(e, MobEffects.WEAKNESS, 160, 3);
                c.give(e, MobEffects.DAMAGE_RESISTANCE, 1, 0);
                if (e instanceof Mob m) {
                    m.setTarget(null);
                }
                Divine.of(c.p).believe(e instanceof net.minecraft.world.entity.npc.AbstractVillager ? 2 : 0);
            }
        }),
        Power.of("crush", 16, 16, 60, c -> {
            LivingEntity e = c.target(44, 2.5);
            if (e == null) {
                Vec3 w = c.wall(30);
                c.fx(Fx.BLAST, w, 3, 18, 4);
                c.hurt(w, 4, 14, 0.4);
                return;
            }
            Vec3 at = e.position();
            c.fx(Fx.BLAST, at.add(0, 1, 0), 3.4, 24, 4);
            c.spray(at.add(0, 1, 0), new Vec3(0, 1, 0), 7, 16, 0.4, 60, WHITE);
            c.fx(Fx.PILLAR, at, new Vec3(0, 14, 0), 1.2, 30);
            c.sound(SoundEvents.ILLUSIONER_CAST_SPELL, at, 3, 0.7);
            if (e instanceof Player || e.getMaxHealth() > 130 || e instanceof com.theomachy.entity.Beast) {
                c.hurt(e, 45);
                c.give(e, MobEffects.WITHER, 200, 1);
                return;
            }
            // as she did to Io
            EntityType<?> what = switch (c.r.nextInt(5)) {
                case 0 -> EntityType.PIG;
                case 1 -> EntityType.CHICKEN;
                case 2 -> EntityType.SHEEP;
                default -> EntityType.COW;
            };
            if (what.spawn(c.level, BlockPos.containing(at), MobSpawnType.CONVERSION) != null) {
                e.discard();
            }
        }),
        Power.of("bless", 20, 20, 260, c -> {
            Divine.of(c.p).ward = 260;
            c.fx(Fx.DOME, c.p.position(), Vec3.ZERO, 6, 260, 0xF0C95A, 0x1F8A7A, c.p.getId());
            c.sound(SoundEvents.BEACON_ACTIVATE, c.p.position(), 2, 1.1);
        }),
        Power.of("ascend", 50, 60, 700, c -> c.sky(c.p.position(), 0.7, 280, 0x4A3A10), c -> {
            c.sound(Reg.CHOIR.get(), c.p.position(), 6, 1);
            // the hundred eyes of Argus
            c.fx(Fx.PROP, c.p.position().add(0, 9, 0), Vec3.ZERO, 2.4, 190, 0xF0C95A, 12, Moves.EYE + Moves.HOLD);
            c.act(180, t -> {
                if (t > 14 && t % 3 == 0) {
                    int k = (t / 3) % 12;
                    double a = k * Math.PI / 6 + t * 0.012;
                    Vec3 eye = c.p.position().add(Math.cos(a) * 9, 9 + Math.sin(t * 0.07 + k) * 1.2, Math.sin(a) * 9);
                    List<LivingEntity> l = c.foes(c.p.position(), 48);
                    Vec3 to = l.isEmpty() ? c.ground(c.about(c.p.position(), 30).add(0, 6, 0)) : l.get(c.r.nextInt(Math.min(l.size(), 10))).position();
                    c.fx(Fx.BEAM, eye, to, 0.9, 9, 0xF0C95A, 0xFFF4C8, 0);
                    c.fx(Fx.BLAST, to, 3, 18, 4);
                    c.sound(SoundEvents.GUARDIAN_ATTACK, eye, 2, 1.6);
                    c.hurt(to, 3.4, 17, 0.5);
                    c.shake(to, 0.5, 6, 24);
                    Ruin.crater(c.level, to, 2.4, 0.9, 8, 1);
                    Ruin.topple(c.level, to, 4.5, 0.6, 0.6);
                }
                return true;
            });
        }) };

    // --- Demeter -------------------------------------------------------------------------------------------------------------

    static final Power[] DEMETER = {
        Power.of("scoop", 13, 10, 24, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(f.scale(2));
            c.fx(Fx.ROOTS, at, f.scale(24), 2.4, 70, 0x7FA83A, 0x5B4326, 16);
            c.sound(SoundEvents.ROOTED_DIRT_BREAK, at, 4, 0.5);
            c.shake(at, 0.8, 24, 30);
            c.act(24, t -> {
                Vec3 q = c.ground(at.add(f.scale(t)).add(0, 3, 0));
                for (LivingEntity e : c.foes(q, 2.8)) {
                    if (e.invulnerableTime == 0 || t % 3 == 0) {
                        c.hurt(e, 7);
                        c.shove(e, new Vec3(0, 0.55, 0));
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 4);
                    }
                }
                Ruin.smash(c.level, q.add(0, 1.5, 0), 1.8, 4, new Vec3(0, 1, 0));
                return true;
            });
        }),
        Power.of("sweep", 12, 14, 50, c -> {
            Vec3 at = c.p.position().add(0, 1.1, 0), f = c.ahead();
            c.fx(Fx.PROP, at, f, 3, 16, 0xF0D27A, 6, Moves.SCYTHE + Moves.SWING);
            c.fx(Fx.SLASH, at, f, 12, 16, 0xF0D27A, 0x7FA83A, 4);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 4, 0.5);
            int n = 0;
            for (LivingEntity e : c.foes(at, 13)) {
                if (e.position().subtract(at).multiply(1, 0, 1).normalize().dot(f) > -0.1) {
                    c.hurt(e, 26);
                    c.shove(e, f.scale(0.9).add(0, 0.3, 0));
                    n++;
                }
            }
            c.mend(c.p, 4 + n * 3);
            // and the harvest is in
            Ruin.each(c.level, at, 13, 5, (q, d) -> {
                BlockState b = c.level.getBlockState(q);
                if ((b.is(BlockTags.CROPS) || b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS) || b.is(BlockTags.FLOWERS) || b.is(BlockTags.REPLACEABLE)) && Vec3.atCenterOf(q).subtract(at).multiply(1, 0, 1).normalize().dot(f) > 0) {
                    c.level.destroyBlock(q, b.is(BlockTags.CROPS) || b.is(BlockTags.LOGS) && c.r.nextInt(2) == 0, c.p);
                }
            });
        }),
        Power.of("bless", 20, 18, 160, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 24, 34, 1);
            c.fx(Fx.VORTEX, at, new Vec3(0, 8, 0), 14, 60, 0x9CCB4A, 0xF0D27A, 1);
            c.spray(at.add(0, 1, 0), new Vec3(0, 1, 0), 8, 50, 0.5, 80, WHITE);
            c.sound(Reg.LYRE.get(), at, 3, 1);
            Ruin.bloom(c.level, at, 24, 1);
            c.level.getEntitiesOfClass(LivingEntity.class, c.p.getBoundingBox().inflate(24), e -> !(e instanceof net.minecraft.world.entity.monster.Enemy)).forEach(e -> {
                e.heal(20);
                c.give(e, MobEffects.REGENERATION, 160, 1);
            });
            Divine.of(c.p).believe(3);
        }),
        Power.of("raise", 22, 26, 200, c -> {
            Vec3 at = c.p.position();
            // the winter she made when they took her daughter
            c.sky(at, 0.7, 160, 0xB8C8D8);
            c.fx(Fx.SHOCK, at, 26, 26, 1);
            c.fx(Fx.SPIKES, at, Vec3.ZERO, 22, 130, 0xDFF2FF, 0, 0);
            c.fx(Fx.VORTEX, at, new Vec3(0, 14, 0), 24, 130, 0xF0F8FF, 0xBFD8EC, 4);
            c.spray(at.add(0, 7, 0), new Vec3(0, 0, 0), 11, 130, 1.2, 130, WHITE);
            c.sound(SoundEvents.GLASS_BREAK, at, 4, 0.5);
            Ruin.freeze(c.level, at, 24);
            c.act(120, t -> {
                if (t % 12 == 0) {
                    for (LivingEntity e : c.foes(at, 25)) {
                        c.hurt(e, 7);
                        e.setTicksFrozen(260);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 5);
                        c.give(e, MobEffects.DIG_SLOWDOWN, 60, 2);
                    }
                }
                return true;
            });
        }),
        Power.of("fury", 19, 60, 700, c -> c.sky(c.p.position(), 0.5, 260, 0x24380F), c -> {
            Vec3 at = c.spot(70);
            c.sound(Reg.QUAKE.get(), at, 14, 0.7);
            c.shake(at, 2.4, 170, 100);
            c.fx(Fx.CRACK, at, 24, 220);
            c.fx(Fx.ROOTS, at, Vec3.ZERO, 26, 230, 0x7FA83A, 0x5B4326, 46);
            c.act(170, t -> {
                if (t % 5 == 0) {
                    Vec3 q = c.ground(c.about(at, 6 + t * 0.13).add(0, 6, 0));
                    c.fx(Fx.DEBRIS, q, new Vec3(0, 1, 0), 0.7, 80, 0, 14, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, q)));
                    c.sound(SoundEvents.ROOTED_DIRT_BREAK, q, 4, 0.4);
                    c.hurt(q, 7, 17, 0.6);
                    Ruin.topple(c.level, q, 8, 0.75, 0.9);
                    Ruin.crater(c.level, q, 2.2, 0.8, 5, 0);
                }
                if (t == 120) {
                    Ruin.overgrow(c.level, at, 28, 0.75, false);
                    Ruin.bloom(c.level, at, 28, 0.8);
                }
                if (t % 20 == 0) {
                    c.foes(at, 26).forEach(e -> c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                }
                return true;
            });
        }) };

    private PowersOne() {
    }
}
