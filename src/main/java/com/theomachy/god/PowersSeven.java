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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Hypnos, Pan, Selene, Boreas, Iris and Tyche. */
final class PowersSeven {
    private static final int WHITE = 0xFFFFFF, DREAM = 0xE0D4FF, DUSK = 0x6A5AA0, GREEN = 0xD4E88A, WOOD = 0x5E7A3A, MOON = 0xF0F6FF, NIGHT = 0x7A94C8, ICE = 0xE8FAFF, COLD = 0x5AA0C8, LUCK = 0xFFE27A, CLOVER = 0x3A9A5A;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);
    /** Red to violet. */
    static final int[] BOW = { 0xFF4A3A, 0xFF9A2A, 0xFFE83A, 0x4AE05A, 0x3ACCF4, 0x4A6AFF, 0xC45AFF };

    private static Vec3 middle(LivingEntity e) {
        return PowersFour.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 d = v.multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : d.normalize();
    }

    // --- Hypnos --------------------------------------------------------------------------------------------------------------

    static final Power[] HYPNOS = {
        Power.of("wave", 13, 10, 50, c -> {
            Vec3 a = c.eye(), f = c.look();
            c.sound(SoundEvents.ILLUSIONER_CAST_SPELL, a, 2, 0.6);
            c.sound(Reg.LYRE.get(), a, 3, 0.6);
            Set<Integer> had = new HashSet<>();
            c.act(18, t -> {
                Vec3 q = a.add(f.scale(1.5 + t * 1.5));
                double w = 1.4 + t * 0.26;
                c.fx(Fx.BLAST, q, w, 40, 0xE0D4FF, 0, 3);
                c.spray(q, f.scale(0.12), 13, 5, w * 0.3, 50, DREAM);
                for (LivingEntity e : c.foes(q, w + 1)) {
                    if (had.add(e.getId())) {
                        if (Moves.asleep(e)) {
                            // already sleeping: this time it's a nightmare
                            c.hurt(e, 14);
                        }
                        Moves.sleep(c, e, 200);
                    }
                }
                return !Cast.solid(c.level, BlockPos.containing(q));
            });
        }),
        Power.of("scoop", 13, 16, 260, c -> {
            Vec3 at = c.spot(44);
            double wide = 11;
            c.sound(Reg.CHOIR.get(), at, 4, 0.8);
            c.sound(SoundEvents.FLOWERING_AZALEA_PLACE, at, 5, 0.5);
            c.fx(Fx.SHOCK, at, wide + 2, 30, 0xFF6A5A, DUSK, 1);
            for (int i = 0; i < 5; i++) {
                Vec3 q = c.ground(i == 0 ? at : at.add(Math.cos(i * 1.57) * wide * 0.62, 4, Math.sin(i * 1.57) * wide * 0.62));
                if (q.distanceTo(c.p.position()) < 4) {
                    continue;
                }
                c.later(i * 3, () -> c.fx(Fx.FLOWER, q, Vec3.ZERO, 2.4, 240, 0xE0302A, 0x2A1A2A, 0));
            }
            Ruin.poppies(c.level, at, wide, 0.4);
            c.act(240, t -> {
                if (t % 10 == 5) {
                    for (LivingEntity e : c.foes(at, wide)) {
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                        if (t > 24) {
                            Moves.sleep(c, e, 120);
                        }
                    }
                    if (c.p.position().distanceTo(at) < wide) {
                        c.mend(c.p, 2.5);
                    }
                    c.spray(c.about(at, wide).add(0, 0.6, 0), UP.scale(0.06), 4, 3, 0.4, 70, 0xFF5A4A);
                    c.spray(c.about(at, wide).add(0, 0.6, 0), UP.scale(0.05), 13, 4, 0.5, 60, DREAM);
                }
                return true;
            });
        }),
        Power.of("raise", 22, 16, 160, c -> {
            // whoever's asleep near here gets up, and doesn't wake
            Vec3 at = c.p.position();
            int n = 0;
            c.fx(Fx.SHOCK, at, 34, 30, DREAM, DUSK, 1);
            c.sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, at, 3, 0.6);
            for (LivingEntity e : c.foes(at, 36)) {
                if (Moves.asleep(e) && n < 24) {
                    n++;
                    Moves.rouse(e);
                    c.later(3, () -> {
                        if (e.isAlive()) {
                            Ally.charm(c.p, e, 800);
                            c.give(e, MobEffects.DAMAGE_BOOST, 800, 2);
                            c.give(e, MobEffects.DAMAGE_RESISTANCE, 800, 2);
                            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 800, DREAM, DUSK, e.getId());
                            c.fx(Fx.PROP, e.position().add(0, e.getBbHeight() + 0.9, 0), Vec3.ZERO, 0.7, 40, DREAM, 0, Moves.MOON + Moves.HOLD);
                        }
                    });
                }
            }
            if (n == 0) {
                // nobody to wake, so somebody has to be put to sleep
                Moves.first(c.foes(c.aim(36), 9), 6).forEach(e -> Moves.sleep(c, e, 260));
            }
        }),
        Power.of("fan", 6, 14, 300, c -> {
            Divine d = Divine.of(c.p);
            d.ward = Math.max(d.ward, 120);
            d.veil = 120;
            c.p.setInvisible(true);
            Vec3 at = c.p.position();
            c.fx(Fx.BLAST, at.add(0, 1, 0), 4, 44, 0xE0D4FF, 0, 3);
            c.fx(Fx.GHOST, at, Vec3.ZERO, 1, 40, DREAM, 0, c.p.getId());
            c.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, at, 3, 0.7);
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 120, 2);
            for (LivingEntity e : c.foes(at, 30)) {
                if (e instanceof Mob m && m.getTarget() == c.p) {
                    m.setTarget(null);
                }
            }
            c.act(120, t -> {
                Vec3 p = c.p.position().add(0, 1, 0);
                if (t % 3 == 0) {
                    c.spray(p, new Vec3(0, 0.02, 0), 13, 3, 0.5, 40, DREAM);
                }
                if (t % 10 == 0) {
                    c.mend(c.p, 3);
                    c.foes(p, 3.4).forEach(e -> Moves.sleep(c, e, 140));
                }
                return c.p.isAlive();
            });
        }),
        Power.of("storm", 28, 60, 800, c -> c.sky(c.p.position(), 0.9, 420, 0x2A2050), c -> {
            Vec3 at = c.spot(70);
            double wide = 38;
            c.sound(Reg.CHOIR.get(), at, 12, 0.6);
            c.sound(Reg.LYRE.get(), at, 12, 0.5);
            c.fx(Fx.FLOOD, at, new Vec3(0, 6, 0), wide + 4, 320, 0xB8A8E8, 0xF0E8FF, 1);
            c.fx(Fx.PROP, at.add(0, 52, 0), new Vec3(0, 0.02, 0), 11, 320, DREAM, 0, Moves.MOON + Moves.HOLD);
            Ruin.darken(c.level, at, wide);
            c.act(322, t -> {
                double now = Math.min(wide, 6 + t * 0.6);
                if (t % 10 == 0 && t < 296) {
                    c.foes(at, now).forEach(e -> Moves.sleep(c, e, 340 - t));
                }
                if (t % 4 == 0 && t < 290) {
                    c.spray(c.ground(c.about(at, now).add(0, 14, 0)).add(0, 4, 0), UP.scale(0.1), t % 8 == 0 ? 12 : 13, 3, 0.8, 80, DREAM);
                }
                if (t > 60 && t < 284 && t % 9 == 0) {
                    // and then the dreams begin
                    List<LivingEntity> l = c.foes(at, now);
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(c.r.nextInt(l.size()));
                        c.fx(Fx.PROP, e.position().add(0, e.getBbHeight() + 2.4, 0), Vec3.ZERO, 2.4, 24, 0xB080FF, 0, Moves.EYE + Moves.HOLD);
                        c.later(16, () -> {
                            c.fx(Fx.BLAST, middle(e), 3.4, 24, 0x9A7AFF, 0, 7);
                            c.sound(SoundEvents.WARDEN_HEARTBEAT, e.position(), 5, 0.6);
                            c.hurt(e, 13);
                        });
                    }
                }
                if (t == 300) {
                    // the end of the night
                    c.foes(at, wide + 4).forEach(e -> c.hurt(e, 30));
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 22, 60, 0x9A7AFF, 0, 7);
                    c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 8, 36, DREAM, DUSK, 0);
                    c.fx(Fx.SHOCK, at, 54, 36, DREAM, DUSK, 0);
                    c.fx(Fx.RIPPLE, at, 32, 40, 18);
                    c.flash(at, 1.2, 24, 140, 0xF4ECFF);
                    c.shake(at, 3.4, 44, 120);
                    c.sound(SoundEvents.GLASS_BREAK, at, 14, 0.4);
                    c.sound(Reg.BOOM.get(), at, 16, 0.5);
                    c.hurt(at, wide, 26, 2);
                    Ruin.crater(c.level, at, 9, 0.6, 50, 0);
                    Ruin.topple(c.level, at, 34, 0.7, 1.3);
                }
                return true;
            });
        }) };

    // --- Pan -----------------------------------------------------------------------------------------------------------------

    /** A herd goes by, and through. */
    static void stampede(Cast c, Vec3 from, Vec3 way, int many, double size, double far, double harm) {
        int life = (int) (far / 0.95);
        c.fx(Fx.HERD, from, way.scale(far), size, life, 0xE8F4B0, 0x8ABF4A, many);
        c.sound(SoundEvents.HORSE_GALLOP, from, 6, 0.7);
        c.sound(Reg.QUAKE.get(), from, 4, 1.7);
        double wide = 1.6 + many * 0.45 * size;
        Vec3 side = new Vec3(-way.z, 0, way.x);
        Set<Integer> had = new HashSet<>();
        c.act(life, t -> {
            Vec3 q = c.ground(from.add(way.scale(0.95 * t)).add(0, 4, 0));
            for (LivingEntity e : c.foes(q.add(0, 1, 0), wide + 1)) {
                Vec3 d = e.position().subtract(q);
                if (Math.abs(d.dot(way)) < 3 + size && Math.abs(d.dot(side)) < wide) {
                    if (had.add(e.getId())) {
                        c.hurt(e, harm);
                    }
                    c.shove(e, way.scale(0.5).add(0, 0.22, 0));
                }
            }
            if (t % 2 == 0) {
                for (int i = -1; i <= 1; i++) {
                    Ruin.smash(c.level, q.add(side.scale(i * wide * 0.6)).add(0, 1.6 * size, 0), 1.5 + size * 0.6, 3, way, false);
                }
            }
            if (t % 10 == 0) {
                c.shake(q, 0.8, 12, 44);
                c.sound(SoundEvents.HORSE_GALLOP, q, 5, 0.6 + c.r.nextDouble() * 0.4);
            }
            return true;
        });
    }

    static final Power[] PAN = {
        Power.of("scoop", 13, 12, 60, c -> {
            Vec3 f = c.ahead();
            c.sound(Reg.HORN.get(), c.p.position(), 4, 1.5);
            stampede(c, c.p.position().add(f.scale(-3)), f, 8, 1.35, 48, 26);
        }),
        Power.of("fury", 19, 14, 150, c -> {
            Vec3 at = c.p.position();
            c.sound(SoundEvents.GOAT_SCREAMING_PREPARE_RAM, at, 8, 0.6);
            c.sound(SoundEvents.GOAT_SCREAMING_AMBIENT, at, 10, 0.5);
            c.sound(SoundEvents.WARDEN_ROAR, at, 3, 1.5);
            c.shake(at, 1.4, 24, 50);
            for (int i = 0; i < 3; i++) {
                c.later(i * 4, () -> c.fx(Fx.SHOCK, c.p.position(), 30, 20, GREEN, WOOD, 1));
            }
            List<LivingEntity> l = c.foes(at, 34);
            for (LivingEntity e : l) {
                c.hurt(e, 9);
                if (e instanceof Mob m && !(e instanceof Titan)) {
                    // they drop whatever they're holding
                    ItemStack s = m.getMainHandItem();
                    if (!s.isEmpty()) {
                        m.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        c.level.addFreshEntity(new ItemEntity(c.level, e.getX(), e.getY() + 1, e.getZ(), s));
                    }
                }
            }
            // something was behind them
            Moves.first(l, 14).forEach(e -> {
                c.spray(middle(e), UP.scale(0.15), 8, 16, 0.9, 50, WHITE);
                c.fx(Fx.PROP, e.position().add(0, e.getBbHeight() + 1.4, 0), Vec3.ZERO, 0.8, 30, GREEN, 0, Moves.EYE + Moves.HOLD);
            });
            PowersFour.terror(c, l, 200);
            c.act(200, t -> {
                if (t % 10 == 0) {
                    for (LivingEntity e : l) {
                        // and they don't look where they're going
                        if (e.isAlive() && e.horizontalCollision) {
                            c.hurt(e, 8);
                            c.spray(middle(e), UP.scale(0.1), 14, 6, 0.3, 24, 0xA89C88);
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("fan", 5, 16, 260, c -> {
            Net.clip(c.p, "pipes", 200);
            Vec3 at = c.p.position();
            List<LivingEntity> l = Moves.first(c.foes(at, 34), 30);
            c.fx(Fx.SHOCK, at, 34, 40, GREEN, WOOD, 1);
            l.forEach(e -> {
                c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.8, 200, GREEN, WOOD, e.getId());
                c.give(e, MobEffects.WEAKNESS, 220, 4);
            });
            float[] tune = { 1, 1.19f, 1.33f, 1.5f, 1.33f, 1.19f, 0.89f, 1, 0.75f, 0.89f, 1.19f, 1.33f };
            c.act(210, t -> {
                if (t % 5 == 0) {
                    c.sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), c.p.position(), 4, tune[t / 5 % tune.length]);
                    c.spray(c.p.getEyePosition().add(c.look()), UP.scale(0.1), 8, 2, 0.3, 50, WHITE);
                }
                if (t % 6 == 0) {
                    // wherever you look, they go
                    Vec3 to = c.ground(c.aim(60));
                    for (LivingEntity e : l) {
                        if (e instanceof Mob m && e.isAlive() && !(e instanceof Titan)) {
                            m.setTarget(null);
                            Vec3 d = to.subtract(e.position());
                            if (d.length() > 1.6) {
                                // straight on, whatever is in the way: the sea, or a cliff
                                Vec3 w = flat(d);
                                e.setYRot((float) Math.toDegrees(Math.atan2(-w.x, w.z)));
                                e.yBodyRot = e.getYRot();
                                e.setYHeadRot(e.getYRot());
                                c.shove(e, w.scale(0.2).add(0, e.horizontalCollision && e.onGround() ? 0.46 : 0, 0));
                            }
                        }
                    }
                    if (t % 24 == 0) {
                        c.spray(to.add(0, 0.3, 0), UP.scale(0.2), 13, 8, 0.4, 30, GREEN);
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("leap", 6, 5, 12, c -> {
            Vec3 f = c.look();
            Divine.of(c.p).noFall = 80;
            c.p.setDeltaMovement(f.multiply(1.7, 0, 1.7).add(0, 0.75 + Math.max(0, f.y) * 0.9, 0));
            c.p.hurtMarked = true;
            c.sound(SoundEvents.GOAT_LONG_JUMP, c.p.position(), 3, 0.9);
            c.fx(Fx.SHOCK, c.p.position(), 5, 12, GREEN, WOOD, 0);
            c.spray(c.p.position(), UP.scale(0.1), 8, 14, 0.5, 50, WHITE);
            c.act(50, t -> {
                c.p.fallDistance = 0;
                if (t > 5 && c.p.onGround()) {
                    Vec3 at = c.p.position();
                    c.fx(Fx.SHOCK, at, 8, 14, GREEN, WOOD, 0);
                    c.spray(at.add(0, 0.4, 0), UP.scale(0.25), 8, 24, 0.7, 60, WHITE);
                    c.sound(SoundEvents.GOAT_RAM_IMPACT, at, 3, 0.7);
                    c.shake(at, 0.8, 9, 30);
                    c.hurt(at, 4.6, 16, 1.1);
                    Ruin.bloom(c.level, at, 5, 0.7);
                    return false;
                }
                return c.p.isAlive();
            });
        }),
        Power.of("slam", 17, 60, 820, c -> c.sky(c.p.position(), 0.6, 340, 0x5A7040), c -> {
            Vec3 at = c.spot(70);
            double wide = 34;
            c.sound(Reg.HORN.get(), at, 14, 0.6);
            c.sound(Reg.QUAKE.get(), at, 14, 0.8);
            c.shake(at, 1.6, 200, 110);
            Ruin.overgrow(c.level, at, wide, 0.35, false);
            Ruin.bloom(c.level, at, wide, 0.6);
            c.act(310, t -> {
                if (t < 200 && t % 6 == 0) {
                    // up through the floors
                    List<LivingEntity> l = c.foes(at, wide);
                    Vec3 q = c.ground(!l.isEmpty() && c.r.nextInt(3) == 0 ? l.get(c.r.nextInt(l.size())).position().add(0, 1, 0) : c.about(at, wide).add(0, 1, 0));
                    int high = 9 + c.r.nextInt(12);
                    c.fx(Fx.CRACK, q, 3, 70, GREEN, 0, 0);
                    c.fx(Fx.ROOTS, q, 3.6, 120, 9);
                    c.fx(Fx.DEBRIS, q, UP, 0.6, 80, 0, 16, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, q)));
                    c.sound(SoundEvents.WOOD_BREAK, q, 5, 0.5);
                    c.sound(Reg.BOOM.get(), q, 3, 1.5);
                    c.hurt(q, 3.6, 18, 0.5);
                    c.foes(q, 3.6).forEach(e -> c.shove(e, UP.scale(1.2)));
                    Ruin.topple(c.level, q.add(0, 3, 0), 5, 0.6, 0.9);
                    Ruin.tree(c.level, q, high);
                }
                if (t % 50 == 25) {
                    c.sound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), at, 14, 0.7);
                    c.sound(SoundEvents.NOTE_BLOCK_FLUTE.value(), at, 12, 0.6);
                }
                if (t >= 200 && t <= 260 && t % 15 == 5) {
                    double a = (t - 205) / 15 * Math.PI / 2 + 0.4;
                    Vec3 w = new Vec3(Math.cos(a), 0, Math.sin(a));
                    stampede(c, c.ground(at.subtract(w.scale(wide)).add(0, 10, 0)), w, 12, 2.1, wide * 2, 34);
                }
                if (t == 292) {
                    c.fx(Fx.SHOCK, at, 48, 34, GREEN, WOOD, 0);
                    c.fx(Fx.RIPPLE, at, 30, 36, 16);
                    c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 6, 34, 0xF4FFC8, 0x8ABF4A, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 18, 44, 2);
                    c.flash(at, 0.8, 16, 110, 0xF4FFD8);
                    c.shake(at, 3.4, 40, 120);
                    c.sound(Reg.BOOM.get(), at, 16, 0.55);
                    c.hurt(at, wide, 54, 2);
                }
                return true;
            });
        }) };

    // --- Selene --------------------------------------------------------------------------------------------------------------

    /** A ray from the sky that goes where they look. */
    private static void lance(Cast c, Vec3 top, Vec3 at, double wide, int life, int c1, int c2, double harm, boolean mends) {
        Vec3[] q = { at };
        c.fx(Fx.LANCE, top, at, wide, life, c1, c2, c.p.getId());
        c.act(life, t -> {
            q[0] = Fx.chase(q[0], c.wall(100));
            Vec3 g = q[0];
            if (t > 4 && t % 3 == 0) {
                for (LivingEntity e : c.foes(g, wide + 1.2)) {
                    c.hurt(e, harm);
                    e.setSecondsOnFire(3);
                    c.shove(e, flat(e.position().subtract(g)).scale(0.2));
                }
                Ruin.crater(c.level, g, wide * 0.85, 0.7, 7 + wide * 3, 1);
                Ruin.topple(c.level, g, wide * 1.8 + 1, 0.3, 0.7);
                if (mends && c.p.position().distanceTo(g) < wide + 3) {
                    c.mend(c.p, 3);
                }
            }
            if (t % 12 == 0) {
                c.sound(SoundEvents.BEACON_AMBIENT, g, 5, 1.6);
                c.shake(g, 0.4 + wide * 0.16, 14, 50);
            }
            return c.p.isAlive();
        });
    }

    static final Power[] SELENE = {
        Power.of("sweep", 12, 9, 26, c -> {
            // out in a curve, and back to the hand
            Vec3 a = c.p.position().add(0, 1.1, 0), f = c.look(), s = c.side();
            int life = 34;
            Vec3[] was = { a };
            Set<Integer> had = new HashSet<>();
            c.sound(SoundEvents.TRIDENT_THROW, a, 3, 1.3);
            c.act(life + 1, t -> {
                double k = Math.min(1, (t + 2.0) / life), out = Math.sin(k * Math.PI) * 27, bow = Math.sin(k * Math.PI * 2) * 8;
                Vec3 q = a.lerp(c.p.position().add(0, 1.1, 0), k).add(f.scale(out)).add(s.scale(bow));
                if (t % 2 == 0) {
                    c.fx(Fx.PROP, was[0], q, 2.6, 2, MOON, 0, Moves.CRESCENT + Moves.SPIN);
                    was[0] = q;
                }
                if (t % 4 == 0) {
                    c.fx(Fx.SLASH, q, f, 3, 8, MOON, NIGHT, 0);
                }
                for (LivingEntity e : c.foes(q, 3)) {
                    // once on the way out and once on the way home
                    if (had.add(e.getId() * 2 + (t > life / 2 ? 1 : 0))) {
                        c.hurt(e, 17);
                        c.fx(Fx.BLAST, middle(e), 1.8, 16, 9);
                        c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, q, 2, 1.2);
                    }
                }
                Ruin.smash(c.level, q, 2, 3, f, false);
                return true;
            });
        }),
        Power.of("point", 9, 16, 180, c -> {
            Vec3 at = c.wall(80);
            c.sound(SoundEvents.BEACON_ACTIVATE, at, 5, 1.7);
            c.sound(Reg.CHOIR.get(), at, 3, 1.6);
            lance(c, at.add(0, 70, 0).add(c.ahead().scale(-10)), at, 2.2, 110, MOON, NIGHT, 7, true);
        }),
        Power.of("crush", 16, 16, 160, c -> {
            // the tide goes out, and comes in
            Vec3 at = c.spot(46);
            c.fx(Fx.FLOOD, at, new Vec3(0, 2.6, 0), 17, 84, 0x5A7AB8, 0xE0EEFF, 0);
            c.fx(Fx.PROP, at.add(0, 22, 0), new Vec3(0, 0.02, 0), 4, 84, MOON, 0, Moves.MOON + Moves.HOLD);
            c.sound(Reg.WAVE.get(), at, 6, 0.7);
            c.act(84, t -> {
                for (LivingEntity e : c.foes(at.add(0, 2, 0), 17)) {
                    if (t < 48) {
                        c.pull(e, at.add(0, 1, 0), 0.17);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 3);
                    }
                    if (t % 10 == 0) {
                        c.hurt(e, 5);
                    }
                }
                if (t == 52) {
                    c.fx(Fx.SHOCK, at, 24, 22, MOON, NIGHT, 1);
                    c.fx(Fx.BLAST, at.add(0, 1.5, 0), 9, 34, 3);
                    c.sound(Reg.WAVE.get(), at, 9, 1.1);
                    c.sound(Reg.BOOM.get(), at, 6, 0.9);
                    c.shake(at, 1.8, 20, 60);
                    c.hurt(at, 18, 26, 2.8);
                    Ruin.topple(c.level, at, 17, 0.5, 1.6);
                    PowersOne.splash(c, at.add(0, 1, 0), 9);
                }
                return true;
            });
        }),
        Power.of("bless", 20, 14, 200, c -> {
            // one after another, as they come round
            CompoundTag k = Divine.store(c.p);
            int phase = k.getInt("moon") % 3;
            k.putInt("moon", phase + 1);
            Vec3 at = c.p.position();
            Divine d = Divine.of(c.p);
            c.p.displayClientMessage(Component.translatable("theomachy.moon." + phase), true);
            c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, at, 4, 0.7 + phase * 0.25);
            c.fx(Fx.PROP, at.add(0, 4, 0), new Vec3(0, 0.02, 0), 0.9 + phase * 0.5, 50, phase == 0 ? 0x3A4A7A : MOON, 0, (phase == 1 ? Moves.CRESCENT : Moves.MOON) + Moves.HOLD);
            if (phase == 0) {
                d.veil = 200;
                c.p.setInvisible(true);
                c.give(c.p, MobEffects.MOVEMENT_SPEED, 200, 2);
                c.fx(Fx.BLAST, at.add(0, 0.2, 0), 1.6, 18, 7);
                c.foes(at, 34).forEach(e -> {
                    if (e instanceof Mob m && m.getTarget() == c.p) {
                        m.setTarget(null);
                    }
                });
            } else if (phase == 1) {
                c.fx(Fx.PILLAR, at, new Vec3(0, 26, 0), 1.8, 40, MOON, NIGHT, 0);
                for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, c.p.getBoundingBox().inflate(18), x -> c.mine(x) || x instanceof Player)) {
                    c.mend(e, 30);
                    c.give(e, MobEffects.REGENERATION, 160, 2);
                    e.clearFire();
                }
            } else {
                d.rage = 260;
                c.fx(Fx.AURA, at, Vec3.ZERO, 1.4, 260, MOON, NIGHT, c.p.getId());
                c.fx(Fx.SHOCK, at, 18, 22, MOON, NIGHT, 1);
                c.flash(at, 0.4, 10, 30, MOON);
                c.give(c.p, MobEffects.DAMAGE_RESISTANCE, 260, 1);
            }
        }),
        Power.of("ascend", 50, 60, 800, c -> c.sky(c.p.position(), 0.95, 400, 0x0C1024), c -> {
            Vec3 at = c.spot(90), top = at.add(c.ahead().scale(34)).add(0, 78, 0);
            // in front of the sun
            c.fx(Fx.SEAL, top, at.subtract(top), 17, 300, MOON, 0xFFB45A, 5);
            c.sound(Reg.CHOIR.get(), at, 14, 0.5);
            c.sound(SoundEvents.BEACON_DEACTIVATE, at, 14, 0.5);
            Ruin.darken(c.level, at, 40);
            c.later(46, () -> {
                c.sound(Reg.GATE.get(), at, 14, 1.3);
                c.flash(at, 0.8, 14, 120, MOON);
                lance(c, top, at, 6.5, 230, 0xF8FAFF, 0x8AA8E8, 15, true);
            });
            c.later(280, () -> {
                Vec3 q = c.ground(c.wall(100));
                c.fx(Fx.BLAST, q.add(0, 3, 0), 20, 50, 9);
                c.fx(Fx.PILLAR, q, new Vec3(0, 90, 0), 10, 36, 0xF8FAFF, 0x8AA8E8, 0);
                c.fx(Fx.SHOCK, q, 48, 34, MOON, NIGHT, 0);
                c.fx(Fx.RIPPLE, q, 30, 38, 22);
                c.flash(q, 1.3, 22, 140, 0xF8FAFF);
                c.shake(q, 4, 46, 130);
                c.sound(Reg.BOOM.get(), q, 17, 0.5);
                c.hurt(q, 28, 70, 2.6);
                Ruin.crater(c.level, q, 11, 0.7, 50, 0);
                Ruin.topple(c.level, q, 30, 0.75, 1.5);
            });
        }) };

    // --- Boreas --------------------------------------------------------------------------------------------------------------

    private static void shard(Cast c, Vec3 a, Vec3 to, LivingEntity e, double size, double harm) {
        c.fx(Fx.PROP, a, to, size, Moves.flight(a, to, 2.7), ICE, 0, Moves.ICICLE + Moves.FLY);
        Moves.hurl(c, a, to, e, 2.7, 1.1, w -> {
            c.fx(Fx.BLAST, w, 1.4 + size, 18, 9);
            c.fx(Fx.DEBRIS, w, UP, 0.4, 60, 0, 8, net.minecraft.world.level.block.Block.getId(Blocks.PACKED_ICE.defaultBlockState()));
            c.sound(SoundEvents.GLASS_BREAK, w, 2, 0.8 + c.r.nextDouble() * 0.4);
            c.hurt(w, 1.4 + size * 0.5, harm, 0.4);
            c.foes(w, 2 + size * 0.5).forEach(x -> {
                c.give(x, MobEffects.MOVEMENT_SLOWDOWN, 90, 3);
                x.setTicksFrozen(Math.max(x.getTicksFrozen(), 240));
            });
            Ruin.smash(c.level, w, 1 + size * 0.4, 2.5, c.look());
        });
    }

    static final Power[] BOREAS = {
        Power.of("hurl", 16, 9, 20, c -> {
            Vec3 aim = c.aim(64);
            List<LivingEntity> l = Moves.first(c.foes(aim, 9), 6);
            c.sound(SoundEvents.PLAYER_HURT_FREEZE, c.p.position(), 2, 0.7);
            for (int i = 0; i < 6; i++) {
                int k = i;
                c.later(i * 2, () -> {
                    double an = k * Math.PI / 5;
                    Vec3 a = c.eye().add(c.side().scale(Math.cos(an) * 1.7)).add(0, Math.sin(an) * 1.3 + 0.2, 0);
                    LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                    shard(c, a, e != null ? middle(e) : aim.add(c.r.nextGaussian() * 0.8, c.r.nextGaussian() * 0.5, c.r.nextGaussian() * 0.8), e, 0.9, 11);
                });
            }
        }),
        Power.of("wave", 13, 16, 190, c -> {
            Vec3 a = c.eye(), f = c.look();
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, a, 3, 0.5);
            c.sound(SoundEvents.GLASS_PLACE, a, 5, 0.5);
            for (int i = 1; i < 8; i++) {
                Vec3 q = a.add(f.scale(i * 2.4));
                double w = 1 + i * 0.6;
                c.later(i, () -> {
                    c.fx(Fx.BLAST, q, w * 1.3, 26, 3);
                    c.spray(q, f.scale(0.5), 11, 14, w * 0.4, 40, WHITE);
                });
            }
            c.later(4, () -> {
                int n = 0;
                for (LivingEntity e : c.foes(a.add(f.scale(10)), 12)) {
                    Vec3 d = middle(e).subtract(a);
                    if (d.normalize().dot(f) < 0.72 || n++ > 12) {
                        continue;
                    }
                    c.hurt(e, 8);
                    int long_ = e instanceof Titan ? 24 : 110;
                    Moves.still(c, e, long_);
                    e.setTicksFrozen(300);
                    List<BlockPos> ice = e instanceof Titan ? List.of() : Ruin.encase(c.level, e.getBoundingBox());
                    c.fx(Fx.SPIKES, e.position(), 1.4 + e.getBbWidth(), long_, ICE, COLD, 0);
                    c.later(long_, () -> {
                        Vec3 m = middle(e);
                        for (BlockPos q : ice) {
                            if (c.level.getBlockState(q).is(Blocks.PACKED_ICE) || c.level.getBlockState(q).is(Blocks.ICE)) {
                                Ruin.gone(c.level, q);
                            }
                        }
                        c.fx(Fx.DEBRIS, m, UP, 0.7, 70, 0, 26, net.minecraft.world.level.block.Block.getId(Blocks.PACKED_ICE.defaultBlockState()));
                        c.fx(Fx.BLAST, m, 3.4, 24, 9);
                        c.sound(SoundEvents.GLASS_BREAK, m, 5, 0.5);
                        c.hurt(e, 34);
                    });
                }
                Ruin.freeze(c.level, c.ground(a.add(f.scale(10))), 9);
            });
        }),
        Power.of("whirl", 12, 18, 320, c -> {
            c.fx(Fx.SNOW, c.p.position(), new Vec3(0.6, -0.08, 0.35), 18, 240, ICE, COLD, c.p.getId());
            c.sound(Reg.WAVE.get(), c.p.position(), 6, 0.5);
            c.sound(SoundEvents.POWDER_SNOW_STEP, c.p.position(), 5, 0.5);
            c.act(240, t -> {
                Vec3 at = c.p.position();
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(at, 18)) {
                        c.hurt(e, 5);
                        c.give(e, MobEffects.BLINDNESS, 50, 0);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 3);
                        e.setTicksFrozen(Math.max(e.getTicksFrozen(), 200));
                        c.shove(e, new Vec3(0.28, 0.05, 0.16));
                        if (e instanceof Mob m && m.getTarget() == c.p && c.r.nextInt(3) == 0) {
                            m.setTarget(null);
                        }
                    }
                }
                if (t % 40 == 0) {
                    Ruin.freeze(c.level, at, 14);
                    c.sound(Reg.WAVE.get(), at, 5, 0.45);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("slam", 17, 18, 170, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(f.scale(4));
            int life = 46;
            c.fx(Fx.WAVE, at, f.scale(48), 13, life, 0xD0E4F0, 0xFFFFFF, 62);
            c.sound(Reg.QUAKE.get(), at, 8, 1.1);
            c.sound(Reg.WAVE.get(), at, 8, 0.5);
            c.shake(at, 1.5, life, 60);
            Set<Integer> had = new HashSet<>();
            Vec3 s = c.side();
            c.act(life, t -> {
                Vec3 q = c.ground(at.add(f.scale(48.0 * t / life)).add(0, 4, 0));
                for (LivingEntity e : c.foes(q.add(0, 2, 0), 9)) {
                    Vec3 d = e.position().subtract(q);
                    if (Math.abs(d.dot(f)) < 4) {
                        if (had.add(e.getId())) {
                            c.hurt(e, 28);
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 160, 4);
                            e.setTicksFrozen(300);
                        }
                        c.shove(e, f.scale(0.4).add(0, 0.1, 0));
                    }
                }
                for (int i = -2; i <= 2; i++) {
                    Vec3 w = q.add(s.scale(i * 2.7));
                    Ruin.smash(c.level, w.add(0, 2.4, 0), 2.3, 3.5, f, false);
                    if (t % 3 == 0) {
                        c.later(7, () -> Ruin.drift(c.level, w, 2.2));
                        c.fx(Fx.BLAST, w.add(0, 1.4, 0), 4, 34, 3);
                    }
                }
                return true;
            });
        }),
        Power.of("storm", 28, 60, 800, c -> c.sky(c.p.position(), 0.95, 400, 0xC8D8E4), c -> {
            Vec3 at = c.spot(70);
            double wide = 38;
            c.fx(Fx.SNOW, at, new Vec3(0.9, -0.16, 0.5), wide + 8, 320, ICE, COLD, 0);
            c.sound(Reg.HORN.get(), at, 14, 0.5);
            c.sound(Reg.WAVE.get(), at, 14, 0.4);
            c.act(320, t -> {
                if (t % 60 == 10) {
                    Ruin.freeze(c.level, at, wide);
                    c.sound(Reg.WAVE.get(), at, 14, 0.4 + c.r.nextDouble() * 0.2);
                }
                if (t % 20 == 0) {
                    for (LivingEntity e : c.foes(at, wide)) {
                        c.hurt(e, 6);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 4);
                        c.give(e, MobEffects.BLINDNESS, 60, 0);
                        e.setTicksFrozen(300);
                    }
                }
                if (t > 30 && t < 280 && t % 8 == 0) {
                    List<LivingEntity> l = c.foes(at, wide);
                    Vec3 q = c.ground(!l.isEmpty() && c.r.nextInt(3) > 0 ? l.get(c.r.nextInt(l.size())).position() : c.about(at, wide * 0.9).add(0, 20, 0));
                    if (c.r.nextInt(3) == 0) {
                        c.fx(Fx.PROP, q.add(c.r.nextGaussian() * 6, 44, c.r.nextGaussian() * 6), q.add(0, 2, 0), 5, 13, ICE, 30, Moves.ICICLE + Moves.FALL);
                        c.later(13, () -> burst(c, q, 5, 26));
                    } else {
                        c.fx(Fx.SPIKES, q, 5, 130, ICE, COLD, 0);
                        Ruin.ice(c.level, q, 5 + c.r.nextInt(8));
                        burst(c, q, 4, 18);
                    }
                }
                if (t == 300) {
                    // all of it goes at once
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 24, 54, 9);
                    c.fx(Fx.SPIKES, at, 22, 60, ICE, COLD, 0);
                    c.fx(Fx.SHOCK, at, 56, 36, ICE, COLD, 0);
                    c.fx(Fx.RIPPLE, at, 34, 40, 20);
                    c.flash(at, 1.2, 22, 140, 0xF4FCFF);
                    c.shake(at, 3.8, 46, 130);
                    c.sound(SoundEvents.GLASS_BREAK, at, 18, 0.4);
                    c.sound(Reg.BOOM.get(), at, 17, 0.5);
                    c.hurt(at, wide, 68, 2.2);
                    Ruin.topple(c.level, at, wide, 0.7, 1.5);
                    Ruin.crater(c.level, at, 9, 0.6, 50, 0);
                }
                return true;
            });
        }) };

    private static void burst(Cast c, Vec3 q, double size, double harm) {
        c.fx(Fx.BLAST, q.add(0, 1, 0), size, 26, 9);
        c.fx(Fx.SHOCK, q, size * 2, 14, ICE, COLD, 0);
        c.fx(Fx.DEBRIS, q, UP, 0.6, 70, 0, 20, net.minecraft.world.level.block.Block.getId(Blocks.PACKED_ICE.defaultBlockState()));
        c.sound(SoundEvents.GLASS_BREAK, q, 6, 0.5);
        c.sound(Reg.BOOM.get(), q, 3, 1.4);
        c.shake(q, 0.8, 9, 44);
        c.hurt(q, size, harm, 0.8);
        c.foes(q, size).forEach(e -> c.shove(e, UP.scale(0.6)));
        Ruin.topple(c.level, q, size + 2, 0.4, 0.9);
    }

    // --- Iris ----------------------------------------------------------------------------------------------------------------

    /** What each colour does to whoever it touches. */
    private static void colour(Cast c, int k, Vec3 at, double wide, double harm) {
        for (LivingEntity e : c.foes(at, wide)) {
            c.hurt(e, harm);
            switch (k) {
                case 0 -> e.setSecondsOnFire(8);
                case 1 -> c.shove(e, flat(e.position().subtract(at)).scale(1.4).add(0, 0.5, 0));
                case 2 -> c.give(e, MobEffects.BLINDNESS, 120, 0);
                case 3 -> c.give(e, MobEffects.POISON, 160, 2);
                case 4 -> {
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 5);
                    e.setTicksFrozen(260);
                }
                case 5 -> c.give(e, MobEffects.LEVITATION, 40, 3);
                default -> PowersTwo.turn(c, List.of(e), 120);
            }
        }
    }

    static final Power[] IRIS = {
        Power.of("cast", 19, 10, 26, c -> {
            Vec3 aim = c.aim(64);
            List<LivingEntity> l = Moves.first(c.foes(aim, 12), 7);
            c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, c.p.position(), 3, 1.4);
            for (int i = 0; i < 7; i++) {
                int k = i;
                c.later(i, () -> {
                    double an = Math.PI * (0.08 + 0.84 * k / 6);
                    Vec3 a = c.eye().add(c.side().scale(-Math.cos(an) * 1.9)).add(0, Math.sin(an) * 1.5 - 0.2, 0).add(c.look().scale(0.7));
                    LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                    Vec3 to = e != null ? middle(e) : aim;
                    c.fx(Fx.ORB, a, to, 0.75, Moves.flight(a, to, 1.8), BOW[k], 13, e != null ? e.getId() : 0);
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, a, 2, 0.7 + k * 0.14);
                    Moves.hurl(c, a, to, e, 1.8, 1.1, w -> {
                        c.fx(Fx.PILLAR, c.ground(w), new Vec3(0, 7, 0), 0.6, 16, BOW[k], BOW[k], 0);
                        c.spray(w, UP.scale(0.1), 13, 16, 0.45, 30, BOW[k]);
                        c.fx(Fx.SHOCK, c.ground(w), 5, 12, BOW[k], WHITE, 1);
                        colour(c, k, w, 2.6, 8);
                        Ruin.smash(c.level, w, 1.4, 2.5, c.look());
                    });
                });
            }
        }),
        Power.of("fan", 6, 10, 60, c -> {
            // up one side and down the other
            Vec3 a = c.p.position(), b = c.ground(c.wall(110).subtract(c.look().scale(1.5)));
            double far = a.distanceTo(b), high = Math.max(6, far * 0.34);
            int life = ticks(far / 2.1);
            c.fx(Fx.RAINBOW, a, b, 2.6, life + 90, WHITE, 0, (int) (high * 10));
            c.sound(Reg.CHOIR.get(), a, 4, 1.7);
            c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, a, 4, 1.7);
            Divine.of(c.p).noFall = life + 80;
            c.act(life + 1, t -> {
                double k = Math.min(1, (t + 1.0) / life);
                Vec3 q = a.lerp(b, k).add(0, Math.sin(k * Math.PI) * high + 0.3, 0);
                c.p.teleportTo(q.x, q.y, q.z);
                c.p.fallDistance = 0;
                c.p.setDeltaMovement(Vec3.ZERO);
                c.spray(q, Vec3.ZERO, 13, 4, 0.5, 30, BOW[t % 7]);
                if (t % 4 == 0) {
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, q, 2, 0.7 + (t / 4 % 7) * 0.14);
                }
                if (k >= 1) {
                    for (int i = 0; i < 7; i++) {
                        c.fx(Fx.SHOCK, b, 4 + i * 1.7, 14 + i * 2, BOW[i], WHITE, 1);
                    }
                    c.fx(Fx.BLAST, b.add(0, 1, 0), 4, 24, 9);
                    c.sound(Reg.BOOM.get(), b, 4, 1.4);
                    c.hurt(b, 7, 22, 1.2);
                    return false;
                }
                return c.p.isAlive();
            });
        }),
        Power.of("clap", 15, 16, 240, c -> {
            // which of them is you?
            Vec3 at = c.p.position();
            Divine d = Divine.of(c.p);
            d.ward = Math.max(d.ward, 30);
            d.veil = 100;
            c.p.setInvisible(true);
            c.sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, at, 4, 1.3);
            c.sound(SoundEvents.GLASS_BREAK, at, 3, 1.5);
            c.foes(at, 34).forEach(e -> {
                if (e instanceof Mob m) {
                    m.setTarget(null);
                }
            });
            double turn = c.r.nextDouble() * 6.28;
            for (int i = 0; i < 7; i++) {
                double a = turn + i * Math.PI * 2 / 7;
                int k = i;
                Vec3 q = c.ground(at.add(Math.cos(a) * 6.5, 3, Math.sin(a) * 6.5));
                c.fx(Fx.GHOST, q, UP, 1, 84, BOW[k], 1, c.p.getId());
                c.fx(Fx.PILLAR, q, new Vec3(0, 5, 0), 0.7, 80, BOW[k], BOW[k], 0);
                c.later(70 + i * 3, () -> {
                    c.fx(Fx.PILLAR, q, new Vec3(0, 22, 0), 2.2, 18, BOW[k], WHITE, 0);
                    c.fx(Fx.SHOCK, q, 9, 16, BOW[k], WHITE, 0);
                    c.spray(q.add(0, 1, 0), UP.scale(0.2), 13, 40, 0.7, 40, BOW[k]);
                    c.shake(q, 0.7, 8, 34);
                    c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, q, 4, 0.6 + k * 0.12);
                    colour(c, k, q.add(0, 1, 0), 5.5, 17);
                    Ruin.topple(c.level, q, 6, 0.35, 0.8);
                });
            }
            c.act(70, t -> {
                // they go for the ones that aren't there
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(at, 26)) {
                        if (e instanceof Mob m) {
                            double a = turn + (e.getId() % 7) * Math.PI * 2 / 7;
                            m.setTarget(null);
                            m.getNavigation().moveTo(at.x + Math.cos(a) * 6.5, at.y, at.z + Math.sin(a) * 6.5, 1.4);
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("raise", 22, 16, 320, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.RAINBOW, c.ground(at.add(c.side().scale(-16)).add(0, 6, 0)), c.ground(at.add(c.side().scale(16)).add(0, 6, 0)), 2.4, 220, WHITE, 0, 150);
            c.sound(Reg.CHOIR.get(), at, 5, 1.5);
            c.sound(SoundEvents.WEATHER_RAIN_ABOVE, at, 4, 1.2);
            c.act(210, t -> {
                Vec3 q = c.about(at, 14).add(0, 9 + c.r.nextInt(4), 0);
                for (int i = 0; i < 3; i++) {
                    c.spray(c.about(at, 14).add(0, 8 + c.r.nextInt(5), 0), new Vec3(0, -0.55, 0), 2, 14, 1.8, 24, BOW[c.r.nextInt(7)]);
                }
                c.spray(q, new Vec3(0, -0.5, 0), 2, 14, 1.6, 26, 0xD8F0FF);
                if (t % 4 == 0) {
                    c.spray(c.about(at, 14).add(0, 3, 0), new Vec3(0, -0.05, 0), 13, 4, 1.2, 40, BOW[t / 4 % 7]);
                }
                if (t % 10 == 0) {
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(15), x -> c.mine(x) || x instanceof Player)) {
                        c.mend(e, 3);
                        e.clearFire();
                        for (net.minecraft.world.effect.MobEffect bad : new net.minecraft.world.effect.MobEffect[] { MobEffects.POISON, MobEffects.WITHER, MobEffects.BLINDNESS, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DARKNESS, MobEffects.CONFUSION }) {
                            e.removeEffect(bad);
                        }
                    }
                }
                if (t % 40 == 0) {
                    Ruin.rain(c.level, at, 14);
                    c.sound(SoundEvents.WEATHER_RAIN, at, 4, 1.1);
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 800, c -> c.sky(c.p.position(), 0.6, 360, 0xC8D0F0), c -> {
            Vec3 at = c.spot(74), s = c.side();
            c.fx(Fx.RAINBOW, at.add(s.scale(-58)).add(0, -4, 0), at.add(s.scale(58)).add(0, -4, 0), 11, 330, WHITE, 0, 620);
            c.sound(Reg.CHOIR.get(), at, 14, 1.3);
            double turn = c.r.nextDouble() * 6.28;
            c.act(310, t -> {
                if (t > 26 && t < 276 && t % 5 == 0) {
                    // seven colours go round like the spokes of a wheel
                    for (int i = 0; i < 7; i++) {
                        double a = turn + i * Math.PI * 2 / 7 + t * 0.021, r = 9 + 22 * (0.5 + 0.5 * Math.sin(t * 0.035 + i * 1.7));
                        Vec3 q = c.ground(at.add(Math.cos(a) * r, 22, Math.sin(a) * r));
                        c.fx(Fx.PILLAR, q, new Vec3(0, 62, 0), 2.3, 9, BOW[i], BOW[i], 0);
                        if (t % 10 == 0) {
                            colour(c, i, q.add(0, 1, 0), 4.4, 9);
                            Ruin.crater(c.level, q, 2.2, 0.6, 8, i == 0 ? 1 : 0);
                            Ruin.topple(c.level, q, 6, 0.35, 0.8);
                            if (i == 4) {
                                Ruin.freeze(c.level, q, 4);
                            }
                        }
                    }
                    if (t % 20 == 0) {
                        c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, at, 14, 0.6 + (t / 20 % 7) * 0.13);
                        c.shake(at, 1, 22, 100);
                    }
                }
                if (t >= 276 && t < 290 && t % 2 == 0) {
                    c.fx(Fx.SHOCK, at, 44 - (t - 276) * 2, 16, BOW[(t - 276) / 2], WHITE, 1);
                }
                if (t == 292) {
                    // all the colours together make white
                    c.fx(Fx.NOVA, at.add(0, 7, 0), Vec3.ZERO, 34, 60, WHITE, 0xF0E0FF, 4);
                    for (int i = 0; i < 7; i++) {
                        c.fx(Fx.SHOCK, at, 30 + i * 5, 30 + i * 3, BOW[i], WHITE, i == 0 ? 0 : 1);
                    }
                    c.fx(Fx.RIPPLE, at, 32, 38, 20);
                    c.flash(at, 1.5, 28, 150, WHITE);
                    c.shake(at, 3.8, 46, 130);
                    c.sound(Reg.BOOM.get(), at, 17, 0.6);
                    c.sound(SoundEvents.GLASS_BREAK, at, 14, 0.7);
                    c.hurt(at, 36, 70, 2.6);
                    Ruin.crater(c.level, at, 10, 0.6, 50, 0);
                    Ruin.topple(c.level, at, 36, 0.75, 1.5);
                }
                return true;
            });
        }) };

    private static int ticks(double v) {
        return Math.max(8, (int) Math.ceil(v));
    }

    // --- Tyche ---------------------------------------------------------------------------------------------------------------

    static final Power[] TYCHE = {
        Power.of("hurl", 16, 7, 16, c -> {
            // heads, it goes off; tails, it comes back worth twice as much
            CompoundTag k = Divine.store(c.p);
            int stake = Math.max(1, Math.min(16, k.getInt("stake")));
            Vec3 a = c.hand(), to = c.aim(64);
            LivingEntity e = c.target(64, 1.8);
            double size = 0.9 + Math.sqrt(stake) * 0.5;
            c.fx(Fx.PROP, a, to, size, Moves.flight(a, to, 2), LUCK, 0, Moves.COIN + Moves.SPIN);
            c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), a, 2, 1.5);
            Moves.hurl(c, a, to, e, 2, 1.4, w -> {
                boolean heads = stake >= 16 || c.r.nextBoolean();
                c.hurt(w, 2.2, 8, 0.3);
                c.spray(w, UP.scale(0.2), 13, 16, 0.4, 36, LUCK);
                if (!heads) {
                    k.putInt("stake", stake * 2);
                    c.p.displayClientMessage(Component.translatable("theomachy.tails", stake * 2), true);
                    c.fx(Fx.PROP, w, c.p.position().add(0, 1.2, 0), size * 1.3, Moves.flight(w, c.p.position(), 2.4), LUCK, 0, Moves.COIN + Moves.SPIN);
                    c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), w, 3, 0.9);
                    return;
                }
                k.putInt("stake", 1);
                c.p.displayClientMessage(Component.translatable("theomachy.heads", stake), true);
                double s = Math.sqrt(stake);
                c.fx(Fx.BLAST, w, 3 + s * 3.4, 30, 4);
                c.fx(Fx.SHOCK, c.ground(w), 6 + s * 6, 18, LUCK, CLOVER, 0);
                c.shake(w, 0.6 + s * 0.6, 14, 40 + s * 10);
                c.sound(Reg.BOOM.get(), w, 4 + s * 2, 1.5 - s * 0.2);
                c.sound(SoundEvents.PLAYER_LEVELUP, w, 3, 1);
                c.hurt(w, 2.8 + s * 2.6, 16 + stake * 5, 0.8 + s * 0.3);
                Ruin.crater(c.level, w, 1.6 + s * 1.7, 0.7, 6 + stake * 2, 0);
                Ruin.topple(c.level, w, 3 + s * 4, 0.5, 1);
            });
        }),
        Power.of("scoop", 13, 16, 110, c -> {
            Vec3 f = c.ahead(), s = c.side(), a = c.p.position().add(f.scale(3));
            int x = 1 + c.r.nextInt(6), y = 1 + c.r.nextInt(6), life = 30;
            for (int i = 0; i < 2; i++) {
                Vec3 from = c.ground(a.add(s.scale(i == 0 ? -2.2 : 2.2)).add(0, 3, 0)), to = c.ground(a.add(f.scale(24)).add(s.scale(i == 0 ? -3.2 : 3.2)).add(0, 6, 0));
                // the colour says which side comes up
                c.fx(Fx.PROP, from, to, 2.8, life, i == 0 ? x : y, 34, Moves.DIE + Moves.ROLL);
            }
            c.sound(SoundEvents.BONE_BLOCK_HIT, a, 5, 0.6);
            Set<Integer> had = new HashSet<>();
            c.act(life + 24, t -> {
                Vec3 q = c.ground(a.add(f.scale(24.0 * Math.min(1, t / (double) life))).add(0, 4, 0));
                if (t < life) {
                    for (LivingEntity e : c.foes(q.add(0, 1, 0), 5)) {
                        if (had.add(e.getId())) {
                            c.hurt(e, 14);
                            c.shove(e, f.scale(0.7).add(0, 0.4, 0));
                        }
                    }
                    if (t % 5 == 0) {
                        c.sound(SoundEvents.BONE_BLOCK_HIT, q, 5, 0.5 + c.r.nextDouble() * 0.4);
                        c.shake(q, 0.5, 6, 30);
                        Ruin.smash(c.level, q.add(0, 1.6, 0), 3.4, 3, f, false);
                    }
                }
                if (t == life) {
                    c.p.displayClientMessage(Component.translatable(x + y == 12 ? "theomachy.sixes" : x + y == 2 ? "theomachy.ones" : "theomachy.dice", x, y, x + y), true);
                }
                if (t == life + 16) {
                    int n = x + y;
                    if (n == 2) {
                        // even a goddess has her bad days; but it's never bad for her
                        c.mend(c.p, 40);
                        c.give(c.p, MobEffects.ABSORPTION, 600, 4);
                        Divine.of(c.p).wait[1] = 0;
                        c.sound(SoundEvents.VILLAGER_NO, q, 4, 0.8);
                        return false;
                    }
                    double size = 2.5 + n * 0.95 + (n == 12 ? 7 : 0);
                    c.fx(Fx.BLAST, q.add(0, 1.5, 0), size, 26 + n * 2, n > 9 ? 0 : 4);
                    c.fx(Fx.SHOCK, q, size * 2, 20, LUCK, CLOVER, 0);
                    c.fx(Fx.PILLAR, q, new Vec3(0, 6 + n * 3, 0), size * 0.3, 24, LUCK, CLOVER, 0);
                    c.flash(q, n * 0.07, 10, 30 + n * 6, 0xFFF4C8);
                    c.shake(q, 0.5 + n * 0.22, 12 + n * 2, 40 + n * 5);
                    c.sound(Reg.BOOM.get(), q, 4 + n * 0.7, 1.5 - n * 0.07);
                    c.hurt(q, size + 1, 8 + n * 4.4 + (n == 12 ? 40 : 0), 0.6 + n * 0.13);
                    Ruin.crater(c.level, q, 1 + n * 0.55, 0.7, 6 + n * 2, n > 9 ? 1 : 0);
                    Ruin.topple(c.level, q, 4 + n * 1.3, 0.55, 1.1);
                    return false;
                }
                return true;
            });
        }),
        Power.of("bless", 20, 16, 460, c -> {
            Divine d = Divine.of(c.p);
            d.luck = 400;
            Vec3 at = c.p.position();
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.2, 400, LUCK, CLOVER, c.p.getId());
            c.fx(Fx.SHOCK, at, 9, 20, LUCK, CLOVER, 1);
            c.spray(at.add(0, 2.4, 0), UP.scale(0.1), 8, 34, 0.7, 80, 0x9CF08A);
            c.spray(at.add(0, 2.4, 0), UP.scale(0.1), 13, 34, 0.7, 60, LUCK);
            c.sound(SoundEvents.PLAYER_LEVELUP, at, 2, 1.3);
            c.sound(SoundEvents.TOTEM_USE, at, 1, 1.6);
            c.give(c.p, MobEffects.LUCK, 400, 4);
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 400, 1);
        }),
        Power.of("toast", 16, 18, 500, c -> {
            Vec3 at = c.p.position().add(c.ahead().scale(2.4)).add(0, 1.4, 0), f = c.ahead();
            net.minecraft.world.item.Item[] good = { Items.GOLDEN_APPLE, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.GOLDEN_CARROT, Items.EXPERIENCE_BOTTLE, Items.COOKED_BEEF, Items.IRON_INGOT, Items.CAKE, Items.ENDER_PEARL, Items.LAPIS_LAZULI, Items.ARROW, Items.PUMPKIN_PIE, Items.AMETHYST_SHARD };
            c.sound(Reg.HORN.get(), at, 4, 1.6);
            c.act(60, t -> {
                if (t % 5 == 0) {
                    // for you
                    net.minecraft.world.item.Item g = c.r.nextInt(60) == 0 ? Items.ENCHANTED_GOLDEN_APPLE : c.r.nextInt(40) == 0 ? Items.NETHERITE_INGOT : good[c.r.nextInt(good.length)];
                    ItemEntity i = new ItemEntity(c.level, at.x, at.y, at.z, new ItemStack(g, g == Items.ARROW || g == Items.EXPERIENCE_BOTTLE ? 4 + c.r.nextInt(8) : 1 + c.r.nextInt(2)));
                    i.setDeltaMovement(f.scale(0.16 + c.r.nextDouble() * 0.16).add(c.r.nextGaussian() * 0.1, 0.34, c.r.nextGaussian() * 0.1));
                    i.setPickUpDelay(12);
                    c.level.addFreshEntity(i);
                    c.sound(SoundEvents.ITEM_PICKUP, at, 1.4, 0.8 + c.r.nextDouble() * 0.6);
                }
                if (t % 3 == 0) {
                    c.spray(at, f.scale(0.3).add(0, 0.3, 0), t % 2 == 0 ? 13 : 4, 6, 0.3, 50, t % 2 == 0 ? LUCK : WHITE);
                }
                if (t % 4 == 2) {
                    // and for everyone else
                    List<LivingEntity> l = c.foes(at, 40);
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(c.r.nextInt(Math.min(6, l.size())));
                        int what = new int[] { Moves.APPLE, Moves.COIN, Moves.POMEGRANATE }[c.r.nextInt(3)];
                        c.fx(Fx.PROP, at, middle(e), 0.9, Moves.flight(at, middle(e), 1.7), LUCK, 0, what + Moves.SPIN);
                        Moves.hurl(c, at, middle(e), e, 1.7, 1, w -> {
                            c.fx(Fx.BLAST, w, 2.8, 20, 4);
                            c.sound(SoundEvents.GENERIC_EXPLODE, w, 2, 1.5);
                            c.hurt(w, 2.4, 13, 0.6);
                        });
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("ascend", 50, 60, 800, c -> {
        }, c -> {
            Vec3 at = c.spot(70), f = c.ahead().scale(-1), hub = at.add(0, 24, 0);
            int slot = c.r.nextInt(8);
            c.fx(Fx.FORTUNE, hub, f, 13, 118, LUCK, CLOVER, slot);
            c.sound(Reg.HORN.get(), at, 12, 1.2);
            c.act(118, t -> {
                // tick, tick, tick, slower and slower
                int gap = t < 34 ? 2 : t < 56 ? 4 : t < 70 ? 7 : 12;
                if (t < 80 && t % gap == 0) {
                    c.sound(SoundEvents.NOTE_BLOCK_HAT.value(), hub, 14, 1.2);
                }
                if (t == 82) {
                    c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), hub, 16, 0.7);
                    c.sound(SoundEvents.PLAYER_LEVELUP, hub, 10, 0.7);
                    c.fx(Fx.BLAST, hub, 14, 30, 4);
                    c.p.displayClientMessage(Component.translatable("theomachy.fortune." + slot), true);
                }
                if (t == 104) {
                    fortune(c, at, slot);
                }
                return true;
            });
        }) };

    /** Where the wheel stopped. */
    private static void fortune(Cast c, Vec3 at, int slot) {
        switch (slot) {
            case 0 -> {
                c.sky(at, 0.8, 200, 0x3A2030);
                c.act(170, t -> {
                    if (t % 5 == 0) {
                        Vec3 q = c.ground(c.about(at, 34).add(0, 24, 0));
                        PowersFive.meteor(c, q.add(-24, 60, c.r.nextGaussian() * 14), q, 2 + c.r.nextDouble() * 4, 20);
                    }
                    return true;
                });
            }
            case 1 -> {
                c.sky(at, 0.9, 200, 0x2A3040);
                c.act(170, t -> {
                    if (t % 4 == 0) {
                        List<LivingEntity> l = c.foes(at, 34);
                        Vec3 q = c.ground(!l.isEmpty() && c.r.nextBoolean() ? l.get(c.r.nextInt(l.size())).position() : c.about(at, 32).add(0, 24, 0));
                        PowersOne.bolt(c, q.add(c.r.nextGaussian() * 6, 54, c.r.nextGaussian() * 6), q, 0.8, 4, 24);
                    }
                    return true;
                });
            }
            case 2 -> {
                for (int i = 0; i < 4; i++) {
                    Vec3 w = new Vec3(Math.cos(i * Math.PI / 2), 0, Math.sin(i * Math.PI / 2));
                    c.later(i * 26, () -> PowersOne.wave(c, c.ground(at.subtract(w.scale(38)).add(0, 12, 0)), w, 34, 9, 76, 34));
                }
            }
            case 3 -> {
                c.sky(at, 0.8, 240, 0x66747C);
                for (int i = 0; i < 3; i++) {
                    Vec3 go = new Vec3(Math.cos(i * 2.09) * 30, 40, Math.sin(i * 2.09) * 30);
                    c.fx(Fx.TORNADO, at, go, 13, 220, 0xC4CCD0, 0x9CC4D0, 0);
                    c.act(220, t -> {
                        PowersFive.twist(c, Fx.roam(at, go, t, 220), 13, 40, t);
                        return true;
                    });
                }
            }
            case 4 -> {
                // the jackpot
                c.sky(at, 0.6, 220, 0xFFE0A0);
                c.fx(Fx.RAIN, at, 30, 190, LUCK, 240, 0);
                c.act(190, t -> {
                    if (t % 6 == 0) {
                        Vec3 q = c.ground(c.about(at, 30).add(0, 24, 0));
                        double size = 3 + c.r.nextDouble() * 4;
                        c.fx(Fx.PROP, q.add(0, 44, 0), q.add(0, 1, 0), size, 14, LUCK, 60, Moves.COIN + Moves.SPIN);
                        c.later(14, () -> {
                            c.fx(Fx.BLAST, q.add(0, 1, 0), size * 1.5, 28, 4);
                            c.fx(Fx.SHOCK, q, size * 3, 16, LUCK, CLOVER, 0);
                            c.sound(SoundEvents.BELL_BLOCK, q, 6, 1.1);
                            c.sound(Reg.BOOM.get(), q, 4, 1.3);
                            c.shake(q, 1, 10, 50);
                            c.hurt(q, size * 1.4, 26, 1.1);
                            Ruin.crater(c.level, q, size * 0.6, 0.7, 12, 0);
                            Ruin.topple(c.level, q, size * 2, 0.5, 1);
                            if (c.r.nextInt(3) == 0) {
                                c.level.addFreshEntity(new ItemEntity(c.level, q.x, q.y + 1, q.z, new ItemStack(c.r.nextInt(3) == 0 ? Items.DIAMOND : Items.GOLD_INGOT, 1 + c.r.nextInt(4))));
                            }
                        });
                    }
                    return true;
                });
            }
            case 5 -> {
                c.sky(at, 0.9, 240, 0x3A1A0A);
                c.fx(Fx.CRACK, at, 26, 240, 0xFF7A1C, 0, 0);
                c.sound(Reg.QUAKE.get(), at, 14, 0.7);
                c.act(200, t -> {
                    if (t % 7 == 0) {
                        Vec3 q = c.ground(c.about(at, 28).add(0, 20, 0));
                        c.fx(Fx.PILLAR, q, new Vec3(0, 34, 0), 3, 40, 0xFFB04A, 0xFF5A1C, 1);
                        c.fx(Fx.BLAST, q.add(0, 1, 0), 7, 32, 0);
                        c.sound(Reg.BOOM.get(), q, 6, 1.1);
                        c.shake(q, 1, 12, 60);
                        c.hurt(q, 6.5, 28, 1.3);
                        c.foes(q, 7).forEach(e -> e.setSecondsOnFire(8));
                        Ruin.crater(c.level, q, 3.4, 0.9, 14, 1);
                        Ruin.topple(c.level, q, 9, 0.55, 1.2);
                    }
                    return true;
                });
            }
            case 6 -> {
                c.sky(at, 0.95, 240, 0xC8D8E4);
                c.fx(Fx.SNOW, at, new Vec3(0.9, -0.16, 0.5), 38, 220, ICE, COLD, 0);
                Ruin.freeze(c.level, at, 32);
                c.act(210, t -> {
                    if (t % 7 == 0) {
                        Vec3 q = c.ground(c.about(at, 30).add(0, 20, 0));
                        c.fx(Fx.SPIKES, q, 5, 120, ICE, COLD, 0);
                        Ruin.ice(c.level, q, 5 + c.r.nextInt(8));
                        burst(c, q, 5, 22);
                    }
                    return true;
                });
            }
            default -> {
                c.sky(at, 0.95, 220, 0x0A0618);
                Vec3 hole = at.add(0, 13, 0);
                c.fx(Fx.VOID, hole, 6, 190, 0xFFE8B0, 0x9A5AD0, 0);
                c.sound(Reg.GATE.get(), at, 14, 0.6);
                c.act(190, t -> {
                    Moves.suck(c, hole, 38, 0.14, 0.05);
                    if (t % 5 == 0) {
                        c.foes(hole, 9).forEach(e -> c.hurt(e, 13));
                    }
                    if (t % 12 == 0) {
                        Ruin.topple(c.level, at, 30, 0.12, -1.2);
                    }
                    if (t == 186) {
                        c.fx(Fx.BLAST, hole, 24, 50, 7);
                    }
                    return true;
                });
            }
        }
        c.later(slot == 2 ? 170 : 196, () -> {
            c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 7, 34, LUCK, CLOVER, 0);
            c.fx(Fx.BLAST, at.add(0, 3, 0), 19, 46, 4);
            c.fx(Fx.SHOCK, at, 50, 34, LUCK, CLOVER, 0);
            c.fx(Fx.RIPPLE, at, 30, 38, 20);
            c.flash(at, 1.1, 20, 130, 0xFFF4C8);
            c.shake(at, 3.6, 44, 120);
            c.sound(Reg.BOOM.get(), at, 16, 0.5);
            c.hurt(at, 30, 64, 2.6);
            Ruin.crater(c.level, at, 9, 0.6, 50, 0);
            Ruin.topple(c.level, at, 32, 0.75, 1.5);
        });
    }

    private PowersSeven() {
    }
}
