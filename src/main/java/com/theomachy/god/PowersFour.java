package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Nyx, Chronos, Hecate, Thanatos and Typhon. */
final class PowersFour {
    private static final int WHITE = 0xFFFFFF, SHADE = 0x9A7AFF, NIGHT = 0x1A1440, TIME = 0x9FF0DC, GOLD = 0xE8C060, WITCH = 0x8CFF9A, VIOLET = 0x9A4AD0, PALE = 0xC8E4F4;

    static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    /** They run from whoever did this, and think of nothing else. */
    static void terror(Cast c, List<LivingEntity> l, int ticks) {
        for (LivingEntity e : l) {
            c.give(e, MobEffects.WEAKNESS, ticks, 2);
            c.give(e, MobEffects.MOVEMENT_SPEED, ticks, 0);
            if (e instanceof Mob m && !(e instanceof Titan)) {
                Minds.lose(c, e, ticks);
                Vec3[] way = { Vec3.ZERO };
                c.act(ticks, t -> {
                    if (!m.isAlive()) {
                        return false;
                    }
                    if (t % 12 == 0) {
                        // away, without looking where
                        way[0] = m.position().subtract(c.p.position()).multiply(1, 0, 1).normalize().scale(3).add(c.r.nextGaussian(), 0.2, c.r.nextGaussian());
                    }
                    Minds.steer(m, way[0], 0.3);
                    return true;
                });
            }
        }
    }

    // --- Nyx -----------------------------------------------------------------------------------------------------------------

    /** Something dark comes down out of the sky. */
    private static void starfall(Cast c, Vec3 to, double size) {
        Vec3 from = to.add(c.r.nextGaussian() * 12, 40, c.r.nextGaussian() * 12);
        c.fx(Fx.ORB, from, to, size, 9, 0xD8D0FF, 13, 0);
        c.later(9, () -> {
            c.fx(Fx.BLAST, to.add(0, 0.6, 0), 3 + size, 26, SHADE, 0, 7);
            c.fx(Fx.SHOCK, to, 6, 14, SHADE, NIGHT, 0);
            c.sound(Reg.BOOM.get(), to, 3, 1.5 + c.r.nextDouble() * 0.3);
            c.shake(to, 0.7, 9, 34);
            c.hurt(to, 4.4, 18, 0.8);
            Ruin.crater(c.level, to, 1.8 + size * 0.5, 0.8, 9, 0);
            Ruin.topple(c.level, to, 5, 0.45, 0.7);
        });
    }

    static final Power[] NYX = {
        Power.of("hurl", 16, 10, 20, c -> {
            Vec3 aim = c.aim(64);
            LivingEntity t = c.target(64, 2.2);
            List<LivingEntity> l = Moves.first(c.foes(aim, 13), 5);
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, c.p.position(), 1.2, 1.8);
            for (int i = 0; i < 5; i++) {
                int k = i;
                c.later(i * 2, () -> {
                    Vec3 a = c.eye().add(c.side().scale((k - 2) * 0.8)).add(0, 1.0 - Math.abs(k - 2) * 0.28, 0);
                    LivingEntity e = k == 2 && t != null || l.isEmpty() ? t : l.get(k % l.size());
                    Vec3 to = e != null ? middle(e) : aim.add(c.r.nextGaussian() * 1.4, c.r.nextGaussian() * 0.6, c.r.nextGaussian() * 1.4);
                    c.fx(Fx.ORB, a, to, 0.85, Moves.flight(a, to, 2.2), SHADE, 13, e != null ? e.getId() : 0);
                    c.sound(SoundEvents.PHANTOM_SWOOP, a, 1.4, 0.6 + k * 0.08);
                    Moves.hurl(c, a, to, e, 2.2, 1.2, w -> {
                        c.fx(Fx.BLAST, w, 2.6, 20, SHADE, 0, 7);
                        c.hurt(w, 2.2, 12, 0.4);
                        c.foes(w, 2.6).forEach(x -> {
                            c.give(x, MobEffects.BLINDNESS, 100, 0);
                            c.give(x, MobEffects.DARKNESS, 140, 0);
                        });
                        Ruin.smash(c.level, w, 1.3, 2, c.look());
                    });
                });
            }
        }),
        Power.of("fan", 12, 16, 320, c -> {
            Vec3 at = c.p.position();
            Divine d = Divine.of(c.p);
            d.veil = 230;
            c.p.setInvisible(true);
            c.fx(Fx.NIGHT, at, 16, 230, 0xD8D0FF, NIGHT, 0);
            c.fx(Fx.SHOCK, at, 16, 22, SHADE, NIGHT, 1);
            c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 4, 0.6);
            c.sound(Reg.CHOIR.get(), at, 2, 0.55);
            Ruin.darken(c.level, at, 16);
            c.act(230, t -> {
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(at, 16)) {
                        c.give(e, MobEffects.BLINDNESS, 60, 0);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                        if (e instanceof Mob m && m.getTarget() == c.p) {
                            m.setTarget(null);
                        }
                        if (t % 20 == 0) {
                            c.hurt(e, 5);
                        }
                    }
                    if (c.p.position().distanceTo(at) < 16) {
                        c.mend(c.p, 1);
                    }
                }
                return true;
            });
        }),
        Power.of("cast", 19, 14, 150, c -> {
            List<LivingEntity> l = Moves.first(c.foes(c.aim(40), 13), 16);
            c.sound(SoundEvents.ELDER_GUARDIAN_CURSE, c.p.position(), 1.6, 0.5);
            c.sound(SoundEvents.WARDEN_NEARBY_CLOSEST, c.p.position(), 2, 0.7);
            c.fx(Fx.SHOCK, c.ground(c.aim(40)), 13, 24, SHADE, NIGHT, 1);
            List<LivingEntity> runs = new ArrayList<>(), fights = new ArrayList<>();
            for (int i = 0; i < l.size(); i++) {
                LivingEntity e = l.get(i);
                (i % 2 == 0 ? fights : runs).add(e);
                c.give(e, MobEffects.DARKNESS, 200, 0);
                c.hurt(e, 8);
                c.fx(Fx.BLAST, middle(e), 1.8, 24, SHADE, 0, 7);
                if (i < 6) {
                    // it stands over them, and looks at them
                    c.fx(Fx.PROP, e.position().add(0, e.getBbHeight() + 1.6, 0), Vec3.ZERO, 1.3, 90, SHADE, 0, Moves.EYE + Moves.HOLD);
                }
            }
            terror(c, runs, 160);
            PowersTwo.turn(c, fights.size() > 1 ? fights : l, 160);
        }),
        Power.of("dash", 3, 8, 24, c -> {
            Vec3 a = c.p.position(), way = c.look(), b = c.wall(48).subtract(way.scale(1.2));
            c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 20, SHADE, 0, c.p.getId());
            c.fx(Fx.BLAST, a.add(0, 1, 0), 2.6, 24, SHADE, 0, 7);
            Vec3 to = c.ground(b).distanceTo(b) < 3 ? c.ground(b) : b.subtract(0, 1, 0);
            Divine.of(c.p).noFall = 80;
            c.p.teleportTo(to.x, to.y, to.z);
            c.p.fallDistance = 0;
            c.fx(Fx.BLAST, to.add(0, 1, 0), 3.4, 26, SHADE, 0, 7);
            c.fx(Fx.SHOCK, to, 7, 14, SHADE, NIGHT, 1);
            c.sound(SoundEvents.ENDERMAN_TELEPORT, to, 1.6, 0.45);
            c.hurt(to, 5, 16, 0.6);
            c.foes(to, 5).forEach(e -> c.give(e, MobEffects.BLINDNESS, 80, 0));
        }),
        Power.of("storm", 28, 60, 760, c -> c.sky(c.p.position(), 1, 430, 0x05040F), c -> {
            Vec3 at = c.spot(76);
            // it's midnight, wherever the sun was
            long now = c.level.getDayTime(), day = now % 24000;
            c.level.setDayTime(now - day + (day > 18000 ? 42000 : 18000));
            c.fx(Fx.SEAL, at.add(0, 44, 0), new Vec3(0, -1, 0), 34, 300, 0xD8D0FF, 0x5A4AC0, 2);
            c.fx(Fx.NIGHT, at, 40, 300, 0xE4DCFF, NIGHT, 0);
            c.sound(Reg.CHOIR.get(), at, 12, 0.5);
            c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 10, 0.5);
            Ruin.darken(c.level, at, 46);
            c.act(296, t -> {
                if (t % 20 == 0) {
                    c.foes(at, 42).forEach(e -> {
                        c.give(e, MobEffects.BLINDNESS, 60, 0);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
                    });
                }
                if (t > 24 && t < 262 && t % 3 == 0) {
                    List<LivingEntity> l = c.foes(at, 38);
                    starfall(c, !l.isEmpty() && c.r.nextInt(3) > 0 ? l.get(c.r.nextInt(l.size())).position() : c.ground(c.about(at, 37).add(0, 26, 0)), 1.1 + c.r.nextDouble());
                }
                if (t == 262) {
                    Vec3 top = at.add(0, 40, 0);
                    c.fx(Fx.VOID, top, 6, 40, 0xB8A8FF, 0x4A3AB0, 0);
                    c.sound(Reg.GATE.get(), at, 14, 0.7);
                }
                if (t == 290) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 46, 0), 7, 30, 0xD8D0FF, 0x5A4AC0, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 19, 46, SHADE, 0, 7);
                    c.fx(Fx.SHOCK, at, 46, 34, SHADE, NIGHT, 0);
                    c.fx(Fx.RIPPLE, at, 32, 40, 22);
                    c.flash(at, 1.1, 18, 130, 0xD8D0FF);
                    c.shake(at, 3.6, 46, 120);
                    c.sound(Reg.BOOM.get(), at, 16, 0.5);
                    c.hurt(at, 30, 66, 2.6);
                    Ruin.crater(c.level, at, 10, 0.7, 50, 0);
                    Ruin.topple(c.level, at, 32, 0.75, 1.3);
                }
                return true;
            });
        }) };

    // --- Chronos -------------------------------------------------------------------------------------------------------------

    static final Power[] CHRONOS = {
        Power.of("beam_in", 9, 14, 60, c -> {
            c.sound(SoundEvents.BEACON_AMBIENT, c.p.position(), 4, 1.8);
            c.sound(SoundEvents.CONDUIT_ACTIVATE, c.p.position(), 3, 0.6);
            Moves.stream(c, 46, 44, 0.9, 6, end -> {
                Ruin.age(c.level, end, 3.4, 0.9);
                c.spray(end, new Vec3(0, 0.3, 0), 14, 8, 0.25, 40, 0xC8B890);
                for (LivingEntity e : c.foes(end, 3)) {
                    c.give(e, MobEffects.WITHER, 80, 1);
                    c.give(e, MobEffects.WEAKNESS, 200, 1);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 100, 2);
                }
            });
        }),
        Power.of("clap", 15, 26, 420, c -> {
            Vec3 at = c.p.position();
            int long_ = 130;
            c.fx(Fx.SEAL, at.add(0, 0.25, 0), 17, long_ + 10, TIME, GOLD, 0);
            c.fx(Fx.SHOCK, at, 34, 20, TIME, GOLD, 1);
            c.fx(Fx.RIPPLE, at, 16, 20, 4);
            c.flash(at, 0.7, 12, 50, 0xD8FFF4);
            c.sky(at, 0.6, long_, 0x3A5450);
            c.sound(SoundEvents.BELL_BLOCK, at, 6, 0.5);
            c.sound(SoundEvents.BEACON_DEACTIVATE, at, 5, 0.6);
            for (LivingEntity e : c.foes(at, 34)) {
                Moves.still(c, e, e instanceof Titan ? long_ / 4 : long_);
            }
            // whatever was flying hangs where it was
            Map<Projectile, Vec3> held = new HashMap<>();
            c.act(long_, t -> {
                for (Projectile x : c.level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(34), x -> x.getOwner() != c.p)) {
                    held.putIfAbsent(x, x.getDeltaMovement());
                    x.setDeltaMovement(Vec3.ZERO);
                    x.hurtMarked = true;
                }
                if (t % 20 == 0) {
                    c.sound(SoundEvents.UI_BUTTON_CLICK.value(), c.p.position(), 0.7, t % 40 == 0 ? 0.7 : 0.55);
                }
                if (t == long_ - 1) {
                    held.forEach((x, v) -> {
                        x.setDeltaMovement(v);
                        x.hurtMarked = true;
                    });
                    c.sound(SoundEvents.BELL_BLOCK, at, 6, 0.9);
                    c.fx(Fx.SHOCK, at, 34, 18, TIME, GOLD, 1);
                }
                return true;
            });
        }),
        Power.of("fan", 6, 14, 160, c -> {
            Divine d = Divine.of(c.p);
            double[] then = d.past(120);
            Vec3 a = c.p.position();
            c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 40, TIME, 0, c.p.getId());
            c.fx(Fx.SEAL, a.add(0, 0.2, 0), 3.4, 44, TIME, GOLD, 4);
            c.sound(SoundEvents.PORTAL_TRAVEL, a, 0.5, 1.9);
            if (then == null) {
                return;
            }
            Vec3 b = new Vec3(then[0], then[1], then[2]), last = a;
            // back along the way they came
            for (int i = 12; i <= 120; i += 12) {
                double[] p = d.past(i);
                if (p != null) {
                    Vec3 q = new Vec3(p[0], p[1], p[2]);
                    c.fx(Fx.BEAM, last.add(0, 1, 0), q.add(0, 1, 0), 0.45, 16, TIME, GOLD, 0);
                    c.spray(q.add(0, 1, 0), Vec3.ZERO, 13, 6, 0.12, 40, TIME);
                    last = q;
                }
            }
            d.noFall = 60;
            c.p.teleportTo(b.x, b.y, b.z);
            c.p.setDeltaMovement(Vec3.ZERO);
            c.p.hurtMarked = true;
            c.p.fallDistance = 0;
            c.p.setHealth((float) Math.min(c.p.getMaxHealth(), Math.max(c.p.getHealth(), then[3])));
            c.p.clearFire();
            c.fx(Fx.SEAL, b.add(0, 0.2, 0), 3.4, 44, TIME, GOLD, 4);
            c.fx(Fx.PROP, b.add(0, 3.6, 0), new Vec3(0, 0.02, 0), 1.7, 30, TIME, 26, Moves.HOURGLASS + Moves.RISE);
            c.sound(SoundEvents.BELL_BLOCK, b, 2, 1.7);
        }),
        Power.of("raise", 22, 20, 200, c -> {
            Vec3 at = c.p.position();
            List<Map.Entry<BlockPos, BlockState>> l = Ruin.changed(c.level, at, 72);
            c.p.displayClientMessage(l.isEmpty() ? Component.translatable("theomachy.nothing") : Component.translatable("theomachy.turned", l.size()), true);
            c.fx(Fx.SEAL, at.add(0, 0.3, 0), 20, 130, TIME, GOLD, 4);
            c.fx(Fx.PROP, c.ground(at.add(c.ahead().scale(9))).add(0, 5, 0), new Vec3(0, 0.02, 0), 7, 100, TIME, 30, Moves.HOURGLASS + Moves.RISE);
            c.fx(Fx.SHOCK, at, 40, 60, TIME, GOLD, 1);
            c.sound(SoundEvents.PORTAL_TRIGGER, at, 1.2, 1.5);
            c.sound(Reg.CHOIR.get(), at, 4, 1.1);
            Ruin.each(c.level, at, 60, 30, (q, d) -> {
                if (c.level.getBlockState(q).is(BlockTags.FIRE)) {
                    Ruin.restore(c.level, q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
            });
            int[] done = { 0 };
            c.act(112, t -> {
                int upto = (int) Math.min(l.size(), (long) l.size() * (t - 10) / 96);
                for (int n = 0; done[0] < upto; done[0]++, n++) {
                    Map.Entry<BlockPos, BlockState> e = l.get(done[0]);
                    Ruin.restore(c.level, e.getKey(), e.getValue());
                    if (n % 60 == 0 && n < 420) {
                        c.spray(Vec3.atCenterOf(e.getKey()), new Vec3(0, 0.15, 0), 13, 5, 0.2, 34, n % 120 == 0 ? TIME : GOLD);
                    }
                }
                if (t % 8 == 0 && done[0] > 0) {
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, c.about(at, 14), 3, 0.6 + t * 0.012);
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 800, c -> c.sky(c.p.position(), 0.8, 380, 0x3A4038), c -> {
            Vec3 at = c.spot(76);
            c.fx(Fx.SEAL, at.add(0, 48, 0), new Vec3(0, -1, 0), 42, 292, TIME, GOLD, 3);
            c.fx(Fx.SEAL, at.add(0, 0.4, 0), 28, 292, TIME, GOLD, 3);
            c.fx(Fx.PROP, at.add(0, 22, 0), new Vec3(0, 0.02, 0), 16, 100, TIME, 190, Moves.HOURGLASS + Moves.RISE);
            c.sound(Reg.CHOIR.get(), at, 12, 0.7);
            c.act(284, t -> {
                if (t % 20 == 10 && t < 260) {
                    // the clock strikes
                    double wide = 16 + t * 0.12;
                    c.sound(SoundEvents.BELL_BLOCK, at, 16, 0.5);
                    c.sound(Reg.BOOM.get(), at, 8, 0.5);
                    c.fx(Fx.SHOCK, at, wide + 8, 20, TIME, GOLD, 0);
                    c.shake(at, 1.3, 14, 90);
                    c.level.setDayTime(c.level.getDayTime() + 6000);
                    Ruin.age(c.level, at, wide, 0.42);
                    for (LivingEntity e : c.foes(at, wide + 4)) {
                        c.hurt(e, 7 + (e instanceof Titan ? 0 : e.getMaxHealth() * 0.06));
                        c.give(e, MobEffects.WITHER, 60, 1);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
                    }
                }
                if (t == 276) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 50, 0), 8, 34, 0xE8FFF8, GOLD, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 19, 44, GOLD, 0, 4);
                    c.fx(Fx.SHOCK, at, 50, 34, TIME, GOLD, 0);
                    c.fx(Fx.RIPPLE, at, 34, 40, 20);
                    c.flash(at, 1.3, 22, 140, 0xF0FFFA);
                    c.shake(at, 3.6, 46, 120);
                    c.sound(SoundEvents.BELL_BLOCK, at, 18, 0.5);
                    c.sound(Reg.BOOM.get(), at, 16, 0.45);
                    c.hurt(at, 32, 64, 2);
                    Ruin.age(c.level, at, 38, 0.9);
                }
                return true;
            });
        }) };

    // --- Hecate --------------------------------------------------------------------------------------------------------------

    private static void witchfire(Cast c, Vec3 from, LivingEntity e, Vec3 to, Set<Integer> had, int left) {
        c.fx(Fx.ORB, from, to, 0.95, Moves.flight(from, to, 1.9), WITCH, 13, e != null ? e.getId() : 0);
        Moves.hurl(c, from, to, e, 1.9, 1.5, w -> {
            c.fx(Fx.BLAST, w, 4, 26, WITCH, 0, 8);
            c.sound(SoundEvents.BLAZE_SHOOT, w, 2.4, 0.6);
            c.sound(SoundEvents.SOUL_ESCAPE, w, 4, 0.8);
            c.hurt(w, 3.6, 17, 0.5);
            c.foes(w, 3.6).forEach(x -> {
                x.setSecondsOnFire(6);
                had.add(x.getId());
            });
            Ruin.crater(c.level, w, 1.6, 0.8, 5, 2);
            Ruin.burn(c.level, w, 3.5, 0.4, true);
            if (left > 0) {
                for (LivingEntity n : c.foes(w, 15)) {
                    if (had.add(n.getId())) {
                        witchfire(c, w, n, middle(n), had, left - 1);
                        break;
                    }
                }
            }
        });
    }

    static final Power[] HECATE = {
        Power.of("hurl", 16, 9, 14, c -> {
            LivingEntity e = c.target(70, 1.8);
            c.sound(SoundEvents.EVOKER_CAST_SPELL, c.p.position(), 1.5, 1.2);
            witchfire(c, c.hand(), e, e != null ? middle(e) : c.aim(70), new HashSet<>(), 4);
        }),
        Power.of("crush", 16, 16, 110, c -> {
            Vec3 at = c.spot(50);
            c.fx(Fx.SEAL, at.add(0, 0.25, 0), 9, 100, WITCH, VIOLET, 1);
            c.sound(SoundEvents.EVOKER_PREPARE_WOLOLO, at, 4, 0.6);
            c.sound(SoundEvents.ENCHANTMENT_TABLE_USE, at, 5, 0.5);
            List<LivingEntity> l = c.foes(at, 9);
            l.forEach(e -> {
                c.give(e, MobEffects.WEAKNESS, 300, 2);
                c.give(e, MobEffects.GLOWING, 160, 0);
                c.give(e, MobEffects.WITHER, 100, 1);
            });
            c.act(74, t -> {
                if (t < 50) {
                    for (LivingEntity e : l) {
                        if (!(e instanceof Titan)) {
                            double want = at.y + 6.5 + Math.sin(t * 0.2 + e.getId()) * 0.5;
                            e.setDeltaMovement(e.getDeltaMovement().multiply(0.6, 0, 0.6).add(0, Math.max(-0.1, Math.min(0.42, (want - e.getY()) * 0.12)), 0));
                            e.hurtMarked = true;
                            e.fallDistance = 0;
                        }
                    }
                } else if (t == 50) {
                    l.forEach(e -> c.shove(e, new Vec3(0, -2.6, 0)));
                    c.sound(SoundEvents.WARDEN_SONIC_BOOM, at, 4, 0.7);
                } else if (t == 56) {
                    for (int i = 0; i < 6; i++) {
                        Vec3 q = c.ground(c.about(at, 8).add(0, 4, 0));
                        c.fx(Fx.BOLT, at.add(0, 30, 0), q, 0.5, 11, WITCH, 0, 5);
                    }
                    c.fx(Fx.PILLAR, at, new Vec3(0, 30, 0), 3.2, 24, WITCH, VIOLET, 0);
                    c.fx(Fx.BLAST, at.add(0, 1.4, 0), 9, 32, WITCH, 0, 8);
                    c.fx(Fx.SHOCK, at, 15, 18, WITCH, VIOLET, 0);
                    c.shake(at, 1.7, 18, 60);
                    c.sound(Reg.THUNDER.get(), at, 6, 1.1);
                    c.hurt(at, 9.5, 30, 0.8);
                    Ruin.crater(c.level, at, 5, 0.4, 10, 2);
                    Ruin.topple(c.level, at, 11, 0.6, 0.8);
                    return false;
                }
                return true;
            });
        }),
        Power.of("raise", 22, 18, 220, c -> {
            c.sound(SoundEvents.SOUL_ESCAPE, c.p.position(), 5, 0.6);
            c.sound(Reg.CHOIR.get(), c.p.position(), 2, 1.3);
            c.fx(Fx.SEAL, c.p.position().add(0, 0.2, 0), 4, 60, WITCH, VIOLET, 1);
            int[] back = new int[9];
            c.act(260, t -> {
                Vec3 p = c.p.position().add(0, 1.3, 0);
                boolean go = t > 20 && t % 9 == 0;
                for (int i = 0; i < 9; i++) {
                    if (back[i] > 0) {
                        back[i]--;
                        continue;
                    }
                    double a = t * 0.13 + i * Math.PI * 2 / 9, wide = 2.4 + Math.sin(t * 0.09 + i) * 0.4;
                    Vec3 q = p.add(Math.cos(a) * wide, Math.sin(t * 0.16 + i * 2) * 0.6, Math.sin(a) * wide);
                    if (t % 2 == i % 2) {
                        c.spray(q, Vec3.ZERO, i % 3 == 0 ? 12 : 13, 1, 0.02, 9, i % 3 == 0 ? WHITE : WITCH);
                    }
                    if (go) {
                        List<LivingEntity> l = c.foes(p, 28);
                        if (!l.isEmpty()) {
                            LivingEntity e = l.get(c.r.nextInt(Math.min(4, l.size())));
                            c.fx(Fx.ORB, q, middle(e), 0.6, Moves.flight(q, middle(e), 1.5), WITCH, 12, e.getId());
                            c.sound(SoundEvents.VEX_CHARGE, q, 1.2, 0.7);
                            Moves.hurl(c, q, middle(e), e, 1.5, 1, w -> {
                                c.fx(Fx.BLAST, w, 2, 18, WITCH, 0, 8);
                                c.hurt(w, 1.6, 12, 0.3);
                            });
                            back[i] = 46;
                            go = false;
                        }
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("fan", 12, 10, 60, c -> {
            CompoundTag t = Divine.store(c.p);
            Vec3 at = c.p.position();
            if (c.p.isShiftKeyDown()) {
                t.putDouble("crossX", at.x);
                t.putDouble("crossY", at.y);
                t.putDouble("crossZ", at.z);
                t.putString("crossIn", c.level.dimension().location().toString());
                c.fx(Fx.SEAL, at.add(0, 0.15, 0), 3, 160, WITCH, VIOLET, 1);
                c.sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, at, 2, 0.6);
                c.p.displayClientMessage(Component.translatable("theomachy.marked"), true);
                return;
            }
            ServerLevel to = t.contains("crossIn") ? c.p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(t.getString("crossIn")))) : null;
            if (to == null) {
                c.p.displayClientMessage(Component.translatable("theomachy.unmarked"), true);
                return;
            }
            Vec3 b = new Vec3(t.getDouble("crossX"), t.getDouble("crossY"), t.getDouble("crossZ"));
            c.fx(Fx.GHOST, at, Vec3.ZERO, 1, 26, WITCH, 0, c.p.getId());
            c.fx(Fx.SEAL, at.add(0, 0.15, 0), 3, 50, WITCH, VIOLET, 1);
            c.fx(Fx.BLAST, at.add(0, 1, 0), 3.4, 26, WITCH, 0, 8);
            c.sound(SoundEvents.CHORUS_FRUIT_TELEPORT, at, 2, 0.6);
            Divine.of(c.p).noFall = 80;
            c.p.teleportTo(to, b.x, b.y, b.z, c.p.getYRot(), c.p.getXRot());
            c.p.fallDistance = 0;
            Fx.SEAL.at(to, b.add(0, 0.15, 0), Vec3.ZERO, 3, 60, WITCH, VIOLET, 1);
            Fx.PILLAR.at(to, b, new Vec3(0, 10, 0), 1.2, 24, WITCH, VIOLET, 0);
            Fx.BLAST.at(to, b.add(0, 1, 0), Vec3.ZERO, 3.4, 26, WITCH, 0, 8);
            to.playSound(null, b.x, b.y, b.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 2, 0.8f);
        }),
        Power.of("storm", 28, 60, 760, c -> c.sky(c.p.position(), 0.95, 390, 0x142018), c -> {
            Vec3 at = c.spot(70);
            c.fx(Fx.SEAL, at.add(0, 0.4, 0), 30, 300, WITCH, VIOLET, 1);
            c.fx(Fx.SEAL, at.add(0, 40, 0), new Vec3(0, -1, 0), 24, 300, VIOLET, WITCH, 1);
            c.fx(Fx.VORTEX, at, new Vec3(0, 26, 0), 27, 280, WITCH, VIOLET, 3);
            c.sound(Reg.CHOIR.get(), at, 12, 0.6);
            c.sound(SoundEvents.WITCH_CELEBRATE, at, 8, 0.5);
            c.act(296, t -> {
                if (t % 26 == 6 && t < 230) {
                    Vec3 q = c.ground(c.about(at, 20).add(0, 6, 0));
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 3, 28, WITCH, 0, 8);
                    c.sound(SoundEvents.ZOMBIE_VILLAGER_CURE, q, 2, 0.6);
                    Ally.call(c.p, Ally.SHADE, q, 900);
                }
                if (t % 20 == 0) {
                    for (LivingEntity e : c.foes(at, 32)) {
                        // the dead know who she is
                        if (e.getMobType() == MobType.UNDEAD && e instanceof Mob) {
                            Ally.charm(c.p, e, 1200);
                        } else {
                            c.hurt(e, 5);
                            c.give(e, MobEffects.WITHER, 50, 1);
                        }
                    }
                }
                if (t > 16 && t < 262 && t % 5 == 0) {
                    List<LivingEntity> l = c.foes(at, 30);
                    Vec3 to = !l.isEmpty() && c.r.nextInt(3) > 0 ? l.get(c.r.nextInt(l.size())).position() : c.ground(c.about(at, 29).add(0, 24, 0));
                    c.fx(Fx.BOLT, to.add(c.r.nextGaussian() * 6, 40, c.r.nextGaussian() * 6), to, 0.6, 11, WITCH, 0, 7);
                    c.fx(Fx.BLAST, to, 4, 22, WITCH, 0, 8);
                    c.sound(Reg.THUNDER.get(), to, 5, 1.2 + c.r.nextDouble() * 0.3);
                    c.shake(to, 0.8, 9, 44);
                    c.hurt(to, 4.4, 17, 0.7);
                    Ruin.crater(c.level, to, 2.4, 0.8, 9, 2);
                    Ruin.topple(c.level, to, 6, 0.45, 0.7);
                }
                if (t > 262) {
                    Moves.suck(c, at.add(0, 1, 0), 34, 0.32, 0.12);
                }
                if (t == 290) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 8, 34, WITCH, VIOLET, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 19, 46, WITCH, 0, 8);
                    c.fx(Fx.SHOCK, at, 44, 34, WITCH, VIOLET, 0);
                    c.fx(Fx.CRACK, at, 18, 200, WITCH, 0, 0);
                    c.flash(at, 1.1, 18, 130, 0xC8FFD0);
                    c.shake(at, 3.6, 44, 120);
                    c.sound(Reg.BOOM.get(), at, 16, 0.55);
                    c.sound(SoundEvents.WARDEN_SONIC_BOOM, at, 12, 0.5);
                    c.hurt(at, 26, 70, 2.2);
                    Ruin.crater(c.level, at, 11, 0.6, 50, 2);
                    Ruin.topple(c.level, at, 30, 0.75, 1.2);
                    Ruin.burn(c.level, at, 24, 0.25, true);
                }
                return true;
            });
        }) };

    // --- Thanatos ------------------------------------------------------------------------------------------------------------

    /** Those who are nearly gone, go. */
    private static void reap(Cast c, LivingEntity e, double harm) {
        boolean last = !(e instanceof Titan) && e.getHealth() < e.getMaxHealth() * 0.35;
        c.hurt(e, last ? 400 : harm);
        if (last) {
            Vec3 m = middle(e);
            c.spray(m, new Vec3(0, 0.25, 0), 12, 5, 0.14, 60, WHITE);
            c.fx(Fx.ORB, m, c.p.position().add(0, 1.2, 0), 0.5, 18, PALE, 12, c.p.getId());
            c.later(18, () -> c.mend(c.p, 4));
        }
    }

    static final Power[] THANATOS = {
        Power.of("sweep", 12, 10, 20, c -> {
            Vec3 d = c.look(), from = c.eye().add(0, -0.4, 0);
            Set<Integer> had = new HashSet<>();
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, from, 4, 0.45);
            c.sound(SoundEvents.PHANTOM_FLAP, from, 2, 0.5);
            c.act(17, t -> {
                Vec3 q = from.add(d.scale(1.6 + t * 1.75));
                if (Cast.solid(c.level, BlockPos.containing(q)) && t > 1) {
                    Ruin.smash(c.level, q, 2.4, 4, d);
                }
                c.fx(Fx.SLASH, q, d, 4.4, 8, PALE, 0x5A7A9A, (t % 2 == 0 ? 7 : -7));
                for (LivingEntity e : c.foes(q, 3.9)) {
                    if (had.add(e.getId())) {
                        reap(c, e, 24);
                        c.shove(e, d.scale(0.8).add(0, 0.25, 0));
                    }
                }
                Ruin.smash(c.level, q, 2, 0.6, d, false);
                return true;
            });
        }),
        Power.of("point", 9, 16, 130, c -> {
            LivingEntity e = c.target(50, 3);
            c.sound(SoundEvents.WARDEN_HEARTBEAT, c.p.position(), 3, 0.7);
            if (e == null) {
                c.fx(Fx.BLAST, c.hand(), 1.2, 16, PALE, 0, 3);
                return;
            }
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 64, PALE, 0x3A4450, e.getId());
            c.fx(Fx.BEAM, c.hand(), middle(e), 0.4, 12, PALE, 0x3A4450, 0);
            c.give(e, MobEffects.GLOWING, 70, 0);
            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 70, 2);
            c.act(70, t -> {
                if (!e.isAlive()) {
                    return false;
                }
                if (t % 20 == 0 && t < 60) {
                    c.sound(SoundEvents.BELL_BLOCK, e.position(), 3, 0.5 + t * 0.002);
                    c.fx(Fx.SHOCK, e.position(), 4, 16, PALE, 0x3A4450, 1);
                }
                if (t == 50) {
                    // it stands behind them, and it's bigger than a house
                    c.fx(Fx.PROP, e.position().add(0, e.getBbHeight() * 0.5, 0), c.ahead(), 4.5, 16, PALE, 12, Moves.REAPER + Moves.SWING);
                }
                if (t == 60) {
                    double most = e instanceof Titan ? 90 : Math.max(45, e.getMaxHealth() * 0.6);
                    c.hurt(e, most);
                    c.fx(Fx.SLASH, middle(e), c.ahead(), 6, 12, PALE, 0x5A7A9A, 12);
                    c.fx(Fx.BLAST, middle(e), 4, 30, PALE, 0, 9);
                    c.spray(middle(e), new Vec3(0, 0.3, 0), 12, 14, 0.2, 80, WHITE);
                    c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 4, 0.5);
                    c.sound(Reg.BOOM.get(), e.position(), 5, 0.7);
                    c.shake(e.position(), 1.2, 14, 40);
                    return false;
                }
                return true;
            });
        }),
        Power.of("leap", 6, 10, 40, c -> {
            LivingEntity prey = c.target(44, 3);
            Vec3 to = prey != null ? prey.position() : c.spot(40);
            c.p.setDeltaMovement(c.look().multiply(0.5, 0, 0.5).add(0, 1.75, 0));
            c.p.hurtMarked = true;
            Divine.of(c.p).noFall = 100;
            c.spray(c.p.position().add(0, 1, 0), new Vec3(0, 0.2, 0), 6, 26, 0.4, 60, 0x2A2C34);
            c.fx(Fx.SHOCK, c.p.position(), 7, 14, PALE, 0x3A4450, 0);
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, c.p.position(), 3, 0.7);
            c.act(60, t -> {
                if (t > 11) {
                    Vec3 d = to.subtract(c.p.position());
                    if (d.length() < 2.6 || t > 16 && c.p.onGround() || t == 59) {
                        Vec3 w = c.p.position();
                        c.p.setDeltaMovement(Vec3.ZERO);
                        c.p.hurtMarked = true;
                        c.fx(Fx.SHOCK, w, 14, 18, PALE, 0x3A4450, 0);
                        c.fx(Fx.CRACK, w, 6, 80, PALE, 0, 0);
                        c.fx(Fx.BLAST, w.add(0, 1, 0), 5, 26, 2);
                        c.fx(Fx.SLASH, w.add(0, 1, 0), c.ahead(), 7, 12, PALE, 0x5A7A9A, 0);
                        c.spray(w.add(0, 1, 0), new Vec3(0, 0.3, 0), 6, 30, 0.5, 60, 0x2A2C34);
                        c.shake(w, 1.6, 16, 44);
                        c.sound(Reg.BOOM.get(), w, 6, 0.9);
                        c.foes(w, 7).forEach(x -> {
                            reap(c, x, 28);
                            c.shove(x, x.position().subtract(w).multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.5, 0));
                        });
                        Ruin.crater(c.level, w, 3.4, 0.6, 8, 0);
                        Ruin.topple(c.level, w, 7, 0.5, 0.9);
                        return false;
                    }
                    c.p.setDeltaMovement(d.normalize().scale(Math.min(2.6, d.length())));
                    c.p.hurtMarked = true;
                }
                c.p.fallDistance = 0;
                return c.p.isAlive();
            });
        }),
        Power.of("crush", 16, 18, 170, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 20, 24, PALE, 0x3A4450, 1);
            c.fx(Fx.VORTEX, at, new Vec3(0, 7, 0), 17, 70, PALE, 0x4A6A7A, 3);
            c.sound(SoundEvents.SOUL_ESCAPE, at, 6, 0.5);
            c.sound(SoundEvents.WARDEN_NEARBY_CLOSER, at, 3, 0.6);
            c.act(64, t -> {
                if (t % 6 == 0) {
                    List<LivingEntity> l = Moves.first(c.foes(c.p.position(), 20), 14);
                    for (LivingEntity e : l) {
                        c.hurt(e, 5);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                        c.fx(Fx.ORB, middle(e), c.p.position().add(0, 1.2, 0), 0.42, 12, PALE, 12, c.p.getId());
                        c.mend(c.p, 1.2);
                    }
                    if (!l.isEmpty()) {
                        c.give(c.p, MobEffects.ABSORPTION, 700, Math.min(7, l.size() / 2 + t / 12));
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("whirl", 12, 60, 760, c -> c.sky(c.p.position(), 0.9, 320, 0x5E686E), c -> {
            Vec3 at = c.p.position(), f = c.ahead();
            c.sound(Reg.CHOIR.get(), at, 12, 0.45);
            c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 10, 0.5);
            c.act(270, t -> {
                double wide = Math.min(46, 5 + t * 0.26);
                if (t % 4 == 0 && t < 230) {
                    // the fog, and what's in it
                    Vec3 q = c.ground(c.about(at, wide).add(0, 5, 0));
                    if (q.distanceTo(c.p.position()) > 9) {
                        c.fx(Fx.BLAST, q.add(0, 0.8, 0), 5, 80, 0xC8D4D8, 0, 3);
                    }
                    if (t % 12 == 0) {
                        c.spray(q.add(0, 1, 0), new Vec3(0, 0.12, 0), 12, 2, 0.1, 70, WHITE);
                    }
                }
                if (t % 20 == 0 && t < 220) {
                    Ruin.wither(c.level, at, wide, 0.42);
                    for (LivingEntity e : c.foes(at, wide)) {
                        c.hurt(e, 6);
                        c.give(e, MobEffects.WITHER, 60, 1);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
                    }
                    c.sound(SoundEvents.SOUL_ESCAPE, c.about(at, wide), 6, 0.5);
                }
                for (int k = 0; k < 2; k++) {
                    int n = 206 + k * 34;
                    Vec3 d = k == 0 ? f : f.scale(-1);
                    if (t == n) {
                        c.fx(Fx.PROP, at.add(0, 3.5, 0), d, 15, 34, PALE, k == 0 ? 6 : -6, Moves.REAPER + Moves.SWING);
                        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 14, 0.4);
                    }
                    if (t == n + 11) {
                        c.fx(Fx.SLASH, at.add(0, 3, 0), d, 34, 16, PALE, 0x5A7A9A, k == 0 ? 4 : -4);
                        c.fx(Fx.SHOCK, at, 44, 26, PALE, 0x3A4450, 0);
                        c.flash(at, 0.9, 14, 110, 0xE8F6FF);
                        c.shake(at, 3, 30, 110);
                        c.sound(Reg.BOOM.get(), at, 14, 0.5);
                        for (LivingEntity e : c.foes(at, 38)) {
                            reap(c, e, 40);
                            c.shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.2).add(0, 0.4, 0));
                        }
                        Ruin.topple(c.level, at.add(0, 3, 0).add(d.scale(14)), 26, 0.7, 1.3);
                    }
                }
                return true;
            });
        }) };

    // --- Typhon --------------------------------------------------------------------------------------------------------------

    /** Out of the ground, up, and down on them. */
    static void serpent(Cast c, Vec3 base, Vec3 to, double thick, double harm) {
        c.fx(Fx.SERPENT, base, to, thick, 60, WHITE, 0xFFB040, 20);
        c.fx(Fx.DEBRIS, base, new Vec3(0, 1, 0), 0.5 + thick * 0.1, 90, 0, (int) (10 + thick * 6), net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, base)));
        c.fx(Fx.CRACK, base, 2.5 + thick * 1.6, 90, 0xFF7A2A, 0, 0);
        c.sound(Reg.QUAKE.get(), base, 3 + thick, 1.5);
        Ruin.crater(c.level, base, 0.9 + thick * 0.6, 0.9, 20, 0);
        c.later(14, () -> c.sound(Reg.ROAR.get(), base, 3 + thick, 1.7 - thick * 0.2));
        c.later(24, () -> {
            c.fx(Fx.SHOCK, c.ground(to), 4 + thick * 3, 14, 0xFFB46A, 0x6A5A3A, 0);
            c.fx(Fx.BLAST, to, 1.6 + thick, 22, 2);
            c.shake(to, 0.8 + thick * 0.4, 12, 44);
            c.sound(Reg.BOOM.get(), to, 4 + thick, 1.2);
            c.hurt(to, 2.2 + thick, harm, 0.9);
            c.foes(to, 2.2 + thick).forEach(e -> c.give(e, MobEffects.POISON, 120, 1));
            Ruin.smash(c.level, to, 1.6 + thick, 8, new Vec3(0, 0.4, 0));
            Ruin.topple(c.level, to, 4 + thick * 2, 0.5, 0.8);
        });
    }

    static final Power[] TYPHON = {
        Power.of("scoop", 13, 12, 40, c -> {
            LivingEntity e = c.target(46, 3);
            Vec3 to = e != null ? e.position() : c.spot(46);
            List<LivingEntity> l = c.foes(to, 12);
            for (int i = 0; i < 3; i++) {
                int k = i;
                double a = i * Math.PI * 2 / 3 + c.r.nextDouble();
                c.later(i * 5, () -> {
                    Vec3 goal = k < l.size() && l.get(k).isAlive() ? middle(l.get(k)) : to.add(0, 0.8, 0);
                    serpent(c, c.ground(goal.add(Math.cos(a) * 5.5, 3, Math.sin(a) * 5.5)), goal, 1.25, 20);
                });
            }
        }),
        Power.of("beam_in", 9, 16, 70, c -> {
            c.sound(Reg.ROAR.get(), c.p.position(), 4, 1.3);
            c.sound(SoundEvents.ENDER_DRAGON_SHOOT, c.p.position(), 3, 0.6);
            int[] n = { 0 };
            Moves.stream(c, 62, 34, 1.7, 6, end -> {
                Vec3 e = c.eye(), d = c.look();
                double len = end.distanceTo(e);
                c.fx(Fx.BLAST, end, 3.6, 20, 0);
                for (double s = 4; s < len; s += 5) {
                    c.fx(Fx.BLAST, e.add(d.scale(s)), 1.2 + s * 0.07, 14, 0);
                }
                c.foes(end, 4).forEach(x -> x.setSecondsOnFire(9));
                Ruin.burn(c.level, end, 4.5, 0.5, false);
                if (n[0]++ % 4 == 0) {
                    Ruin.crater(c.level, end, 1.9, 0.7, 6, 1);
                    c.sound(SoundEvents.FIRECHARGE_USE, end, 3, 0.6);
                }
            });
        }),
        Power.of("raise", 22, 24, 130, c -> {
            // out of the ground behind them, and over their head
            Vec3 to = c.aim(80), hole = c.ground(c.p.position().subtract(c.ahead().scale(9)).add(0, 3, 0)), up = hole.add(0, 11, 0);
            Ruin.crater(c.level, hole, 5, 0.6, 50, 0);
            c.fx(Fx.PROP, up, new Vec3(0, 12, 0), 8.5, 20, WHITE, 0, Moves.BOULDER + Moves.RISE);
            c.sound(Reg.QUAKE.get(), hole, 8, 0.8);
            c.shake(hole, 1.6, 26, 50);
            c.later(18, () -> {
                int life = Moves.flight(up, to, 1.9);
                c.fx(Fx.PROP, up, to, 8.5, life, WHITE, 0, Moves.BOULDER + Moves.SPIN);
                c.sound(Reg.ROAR.get(), up, 6, 0.8);
                c.later(life, () -> {
                    c.fx(Fx.BLAST, to.add(0, 2, 0), 13, 44, 2);
                    c.fx(Fx.SHOCK, c.ground(to), 28, 26);
                    c.fx(Fx.RIPPLE, c.ground(to), 18, 30, 18);
                    c.fx(Fx.CRACK, c.ground(to), 13, 160, 0xFF7A2A, 0, 0);
                    c.flash(to, 0.6, 10, 70, 0xFFD8A8);
                    c.shake(to, 3, 34, 90);
                    c.sound(Reg.BOOM.get(), to, 14, 0.6);
                    c.hurt(to, 11, 48, 2);
                    Ruin.crater(c.level, to, 7.5, 0.7, 50, 0);
                    Ruin.topple(c.level, to, 20, 0.75, 1.3);
                });
            });
        }),
        Power.of("fury", 19, 16, 140, c -> {
            Vec3 at = c.p.position();
            c.sound(Reg.ROAR.get(), at, 12, 0.6);
            c.sound(SoundEvents.ENDER_DRAGON_GROWL, at, 8, 0.6);
            c.shake(at, 2.4, 40, 70);
            for (int i = 0; i < 3; i++) {
                c.later(i * 5, () -> c.fx(Fx.SHOCK, c.p.position(), 32, 20, 0xFFB46A, 0x6A5A3A, 0));
            }
            for (LivingEntity e : c.foes(at, 30)) {
                Vec3 d = e.position().subtract(at).multiply(1, 0, 1);
                c.hurt(e, 14);
                c.shove(e, d.normalize().scale(2.4 * (1.1 - d.length() / 34)).add(0, 0.6, 0));
            }
            terror(c, c.foes(at, 34), 140);
            Ruin.topple(c.level, at.add(c.ahead().scale(8)), 14, 0.35, 1.1);
            // every window for a mile
            Ruin.each(c.level, at, 44, 20, (q, d) -> {
                BlockState b = c.level.getBlockState(q);
                if (b.is(Tags.Blocks.GLASS) || b.is(Tags.Blocks.GLASS_PANES)) {
                    Ruin.gone(c.level, q);
                    if (c.r.nextInt(6) == 0) {
                        c.sound(SoundEvents.GLASS_BREAK, Vec3.atCenterOf(q), 2, 0.8 + c.r.nextDouble() * 0.4);
                    }
                } else if (b.is(BlockTags.LEAVES) && c.r.nextInt(3) == 0 && d < 0.6) {
                    Ruin.gone(c.level, q);
                }
            });
        }),
        Power.of("storm", 28, 60, 800, c -> c.sky(c.p.position(), 0.9, 380, 0x3A2414), c -> {
            Vec3 at = c.spot(76);
            c.fx(Fx.TORNADO, at, new Vec3(0, 52, 0), 17, 290, 0x6A5A50, 0xFF7A2A, 0);
            c.fx(Fx.CRACK, at, 24, 300, 0xFF7A1C, 0, 0);
            c.sound(Reg.ROAR.get(), at, 16, 0.5);
            c.sound(Reg.QUAKE.get(), at, 14, 0.6);
            c.shake(at, 1.8, 290, 110);
            c.act(292, t -> {
                Vec3 eye = Fx.roam(at, Vec3.ZERO, t, 290);
                PowersFive.twist(c, eye, 15, 52, t);
                if (t % 11 == 4 && t < 240) {
                    List<LivingEntity> l = c.foes(at, 40);
                    Vec3 to = !l.isEmpty() && c.r.nextInt(4) > 0 ? middle(l.get(c.r.nextInt(l.size()))) : c.ground(c.about(at, 34).add(0, 10, 0));
                    double a = c.r.nextDouble() * 6.28, size = 1.7 + c.r.nextDouble() * 1.6;
                    serpent(c, c.ground(to.add(Math.cos(a) * size * 4, 6, Math.sin(a) * size * 4)), to, size, 24);
                }
                if (t % 13 == 0 && t < 260) {
                    Vec3 q = c.ground(c.about(at, 38).add(0, 24, 0));
                    PowersThree.bomb(c, eye.add(0, 40, 0), q, 1.3 + c.r.nextDouble());
                }
                if (t % 17 == 0) {
                    Vec3 q = c.ground(c.about(at, 34).add(0, 24, 0));
                    PowersOne.bolt(c, q.add(c.r.nextGaussian() * 6, 50, c.r.nextGaussian() * 6), q, 0.7, 3.4, 18);
                }
                if (t % 40 == 20) {
                    c.sound(Reg.ROAR.get(), c.about(at, 20), 14, 0.7 + c.r.nextDouble() * 0.5);
                }
                if (t == 288) {
                    c.fx(Fx.BLAST, eye.add(0, 6, 0), 20, 50, 0);
                    c.fx(Fx.SHOCK, eye, 46, 34);
                    c.flash(eye, 1, 18, 130, 0xFFC08A);
                    c.shake(eye, 3.6, 44, 120);
                    c.sound(Reg.BOOM.get(), eye, 16, 0.5);
                    c.hurt(eye, 28, 60, 2.6);
                    Ruin.crater(c.level, eye, 11, 0.7, 50, 1);
                    Ruin.topple(c.level, eye, 32, 0.8, 1.5);
                }
                return true;
            });
        }) };

    private PowersFour() {
    }
}
