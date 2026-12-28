package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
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

/** Circe, Enyo and Themis. */
public final class PowersThirteen {
    private static final int BREW = 0xD8FF8A, WINE = 0x9A3A6E, PINK = 0xFF9AD0, TAWNY = 0xD8A860, WAR = 0xFFB45A, BLOOD = 0xA83418, LAW = 0xFFF6DC, GOLD = 0xFFE08A, STONE = 0xD8CCB8, WHITE = 0xFFFFFF, VIOLET = 0xC89AFF;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersNine.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        return PowersNine.flat(v);
    }

    private static Vec3 turned(Vec3 d, double degrees) {
        return PowersTwelve.turned(d, degrees);
    }

    // --- Circe ---------------------------------------------------------------------------------------------------------------

    /** What's in the flask: she knows, you'll see. */
    private static void flask(Cast c) {
        Divine d = Divine.of(c.p);
        int which = d.combo++ % 3, tint = which == 0 ? 0xFF7A3A : which == 1 ? BREW : VIOLET;
        Vec3 a = c.hand(), to = c.aim(46);
        LivingEntity e = c.target(46, 2);
        c.fx(Fx.PROP, a, to, 1.0, Moves.flight(a, to, 1.6), tint, 0, Moves.FLASK + Moves.SPIN);
        c.sound(SoundEvents.SPLASH_POTION_THROW, a, 2, 0.8);
        Moves.hurl(c, a, to, e, 1.6, 0.9, w -> {
            Vec3 g = c.ground(w);
            c.sound(SoundEvents.SPLASH_POTION_BREAK, w, 4, 0.9);
            c.spray(w, UP.scale(0.12), 2, 26, 0.4, 34, tint);
            c.fx(Fx.SHOCK, g, 7, 14, tint, WINE, 1);
            if (which == 0) {
                // the red one goes off
                c.fx(Fx.BLAST, w, 5, 32, 0);
                c.shake(w, 1, 12, 36);
                c.sound(Reg.BOOM.get(), w, 4, 1.3);
                c.hurt(w, 4.4, 24, 1.1);
                Ruin.crater(c.level, w, 2.2, 0.8, 10, 1);
            } else if (which == 1) {
                // the green one eats
                c.fx(Fx.BLAST, w, 3.4, 26, 8);
                c.fx(Fx.VOID, g.add(0, 0.05, 0), 4.6, 120, BREW, 0x2A4A1A, 0);
                c.act(116, t -> {
                    if (t % 8 == 0) {
                        for (LivingEntity o : c.foes(g.add(0, 0.6, 0), 4.6)) {
                            c.hurt(o, 5);
                            c.give(o, MobEffects.MOVEMENT_SLOWDOWN, 30, 4);
                            c.spray(o.position().add(0, 0.3, 0), UP.scale(0.08), 13, 4, 0.3, 24, BREW);
                        }
                        c.spray(c.about(g, 4).add(0, 0.2, 0), UP.scale(0.07), 2, 5, 0.2, 24, BREW);
                    }
                    if (t % 30 == 0) {
                        c.sound(SoundEvents.LAVA_EXTINGUISH, g, 1.4, 0.7);
                        Ruin.crater(c.level, g, 3.4, 0.22, 10, 0);
                    }
                    return true;
                });
            } else {
                // and nobody comes down from the violet one until it wears off
                c.fx(Fx.BLAST, w, 3.8, 28, 9);
                for (LivingEntity o : c.foes(w, 5)) {
                    c.hurt(o, 12);
                    c.fx(Fx.BUBBLE, o.position(), Vec3.ZERO, 1 + o.getBbWidth(), 90, VIOLET, PINK, o.getId());
                    c.act(90, t -> {
                        if (!o.isAlive()) {
                            return false;
                        }
                        if (!(o instanceof Titan)) {
                            o.setDeltaMovement(o.getDeltaMovement().x * 0.8, t < 60 ? 0.13 : 0.02, o.getDeltaMovement().z * 0.8);
                            o.hurtMarked = true;
                            o.fallDistance = 0;
                            if (o instanceof Mob m) {
                                Minds.mute(m);
                            }
                        }
                        if (t == 89) {
                            c.fx(Fx.BLAST, middle(o), 1.8, 18, 9);
                            PowersNine.tumble(c, o, 16, 0.6);
                            o.setDeltaMovement(0, -1.4, 0);
                            o.hurtMarked = true;
                        }
                        return true;
                    });
                }
            }
        });
    }

    /** Someone is an animal for this long. When it's over they're who they were, unless something ate them first. */
    static boolean beast(Cast c, LivingEntity e, EntityType<?> what, int ticks) {
        if (!(e instanceof Mob) || !PowersNine.light(e) || e.isPassenger() || e.isVehicle() || e.getPersistentData().getBoolean(Fallen.RAISED)) {
            return false;
        }
        Entity made = what.create(c.level);
        if (!(made instanceof Mob pig)) {
            return false;
        }
        Vec3 at = e.position();
        Moves.rouse(e);
        Moves.wake(e);
        CompoundTag kept = new CompoundTag();
        if (!e.saveAsPassenger(kept)) {
            return false;
        }
        pig.moveTo(at.x, at.y, at.z, e.getYRot(), 0);
        // if the world is closed, the animal isn't there when it's opened again: the one it was made of is
        pig.getPersistentData().putBoolean(Fallen.RAISED, true);
        pig.setPersistenceRequired();
        e.discard();
        c.level.addFreshEntity(pig);
        c.fx(Fx.BLAST, at.add(0, 0.8, 0), 2.2, 22, 6);
        c.spray(at.add(0, 0.8, 0), UP.scale(0.1), 13, 14, 0.4, 34, PINK);
        boolean[] back = { false };
        Runnable home = () -> {
            if (back[0]) {
                return;
            }
            back[0] = true;
            if (pig.isDeadOrDying() || pig.isRemoved() && pig.getRemovalReason() != null && pig.getRemovalReason().shouldDestroy()) {
                // somebody ate it
                return;
            }
            Vec3 q = pig.isRemoved() ? at : pig.position();
            pig.discard();
            Entity o = EntityType.loadEntityRecursive(kept, c.level, x -> {
                x.moveTo(q.x, q.y, q.z, x.getYRot(), x.getXRot());
                return x;
            });
            if (o != null) {
                c.level.addFreshEntity(o);
                c.fx(Fx.BLAST, q.add(0, 0.8, 0), 1.8, 20, 6);
            }
        };
        Act.undo(c.level, ticks, home);
        return true;
    }

    /** The loudest of the three things she says over the cup. */
    private static void swine(Cast c) {
        Vec3 at = c.aim(34);
        c.fx(Fx.BEAM, c.hand(), at, 0.6, 14, PINK, BREW, 0);
        c.fx(Fx.SHOCK, c.ground(at), 9, 18, PINK, WINE, 1);
        c.sound(SoundEvents.ILLUSIONER_CAST_SPELL, c.p.position(), 3, 0.8);
        List<LivingEntity> l = Moves.first(c.foes(at, 8.5), 12);
        for (int i = 0; i < l.size(); i++) {
            LivingEntity e = l.get(i);
            c.later(i, () -> {
                if (!e.isAlive()) {
                    return;
                }
                if (beast(c, e, EntityType.PIG, 360)) {
                    c.sound(SoundEvents.PIG_AMBIENT, e.position(), 2.4, 0.8 + c.r.nextDouble() * 0.4);
                } else {
                    // it only comes out in bristles
                    c.fx(Fx.BLAST, middle(e), 2.6, 22, 6);
                    c.hurt(e, 26);
                    c.give(e, MobEffects.WEAKNESS, 200, 2);
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 200, 2);
                }
            });
        }
    }

    private static void drinkMe(Cast c) {
        List<LivingEntity> l = Moves.first(c.foes(c.aim(38), 9), 7);
        c.sound(SoundEvents.WITCH_DRINK, c.p.position(), 3, 0.7);
        Vec3 h = c.hand();
        if (l.isEmpty()) {
            Vec3 to = c.spot(30);
            c.fx(Fx.PROP, h, to, 0.8, Moves.flight(h, to, 1.6), PINK, 0, Moves.FLASK + Moves.SPIN);
            c.later(Moves.flight(h, to, 1.6), () -> c.fx(Fx.BLAST, to, 2.4, 20, 6));
            return;
        }
        for (LivingEntity e : l) {
            Vec3 to = middle(e);
            c.fx(Fx.PROP, h, to, 0.7, Moves.flight(h, to, 1.8), PINK, 0, Moves.FLASK + Moves.SPIN);
            c.later(Moves.flight(h, to, 1.8), () -> {
                if (!e.isAlive()) {
                    return;
                }
                if (!PowersNine.light(e)) {
                    c.fx(Fx.BLAST, middle(e), 3, 24, 6);
                    c.hurt(e, 34);
                    return;
                }
                int life = 66;
                c.sound(SoundEvents.GENERIC_DRINK, e.position(), 3, 0.7);
                c.fx(Fx.BLOAT, e.position(), Vec3.ZERO, 2.9, life + 2, PINK, 0, e.getId());
                c.act(life, t -> {
                    if (!e.isAlive()) {
                        return false;
                    }
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                    // up they go, like something at a fair
                    double k = t / (double) life;
                    e.setDeltaMovement(Math.sin(t * 0.13 + e.getId()) * 0.05, k < 0.2 ? 0 : 0.06 + 0.13 * k, Math.cos(t * 0.11 + e.getId()) * 0.05);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (t % 12 == 0) {
                        c.sound(SoundEvents.SLIME_SQUISH, e.position(), 1.6, 0.6 + k);
                    }
                    if (t == life - 1) {
                        Vec3 q = middle(e);
                        c.fx(Fx.BLAST, q, 4.6, 30, 6);
                        c.fx(Fx.NOVA, q, 6, 16, PINK, BREW, 1);
                        c.spray(q, UP.scale(0.1), 2, 50, 0.8, 50, BREW);
                        c.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, q, 6, 0.8);
                        c.sound(SoundEvents.SLIME_BLOCK_BREAK, q, 5, 0.6);
                        c.hurt(q, 6, 17, 0.8);
                        c.hurt(e, 42);
                    }
                    return true;
                });
            });
        }
    }

    /** One of the tame ones. Not very tame. */
    static void pack(Cast c, int what, Vec3 from, LivingEntity e, double size, int tint, double harm) {
        Vec3 to = e.position();
        int run = Mth.clamp((int) (from.distanceTo(to) / 0.85), 8, 60);
        c.fx(Fx.PACK, from, to, size, run + 40, tint, what, e.getId());
        c.later(run, () -> {
            if (!e.isAlive()) {
                return;
            }
            c.sound(Reg.ROAR.get(), e.position(), 3, 1.4);
            c.fx(Fx.SHOCK, e.position(), 4, 12, STONE, 0, 0);
            c.hurt(e, harm);
            if (e.isAlive() && PowersNine.light(e)) {
                // down, and staying down
                Minds.lose(c, e, 40);
                Moves.root(c, e, 36);
            }
            c.act(34, t -> {
                if (t % 8 == 4 && e.isAlive()) {
                    c.hurt(e, harm * 0.42);
                    c.fx(Fx.SLASH, middle(e), turned(new Vec3(1, 0, 0), c.r.nextInt(360)), 1.8, 8, WHITE, tint, c.r.nextInt(120) - 60);
                    c.spray(middle(e), UP.scale(0.08), 5, 6, 0.2, 20, 0x9A1A1A);
                    c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 1.6, 0.7);
                }
                return e.isAlive();
            });
        });
    }

    private static void lions(Cast c) {
        Vec3 at = c.p.position(), f = c.ahead();
        c.sound(Reg.ROAR.get(), at, 5, 1.0);
        for (int i = 0; i < 6; i++) {
            int k = i;
            c.later(i * 5, () -> {
                Vec3 from = c.ground(at.add(turned(f, 100 + k * 32).scale(4.5)).add(0, 3, 0));
                List<LivingEntity> l = c.foes(at.add(f.scale(12)), 34);
                c.fx(Fx.BLAST, from.add(0, 0.8, 0), 1.8, 22, 6);
                if (l.isEmpty()) {
                    // nobody to eat: it goes for a run
                    Vec3 to = c.ground(at.add(turned(f, (k - 2.5) * 16).scale(26)).add(0, 6, 0));
                    c.fx(Fx.PACK, from, to, 1, 70, TAWNY, Moves.LION, 0);
                    return;
                }
                pack(c, Moves.LION, from, l.get(k % l.size()), 1, TAWNY, 18);
            });
        }
    }

    private static final EntityType<?>[] FARM = { EntityType.PIG, EntityType.CHICKEN, EntityType.RABBIT, EntityType.FROG, EntityType.SHEEP };

    private static void cauldron(Cast c) {
        Vec3 at = c.spot(50);
        double wide = 7.5, reach = 32, rim = 7.2;
        int boil = 210;
        c.fx(Fx.CAULDRON, at, wide, 330, BREW, PINK, boil);
        c.fx(Fx.CRACK, at, 9, 330, BREW, 0, 0);
        c.fx(Fx.DEBRIS, at, UP.scale(0.8), 0.7, 50, 0, 60, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, at)));
        c.sound(Reg.GATE.get(), at, 12, 0.5);
        c.sound(SoundEvents.BREWING_STAND_BREW, at, 10, 0.4);
        c.shake(at, 1.8, 40, 90);
        Ruin.crater(c.level, at, wide * 0.8, 0.12, 20, 0);
        Ruin.smash(c.level, at.add(0, 4, 0), wide, 20, UP, false);
        c.act(boil + 2, t -> {
            Vec3 mouth = at.add(0, rim, 0);
            if (t > 24 && t < boil) {
                for (LivingEntity e : c.foes(at.add(0, 4, 0), reach)) {
                    Vec3 d = mouth.subtract(e.position());
                    double off = d.multiply(1, 0, 1).length();
                    if (e instanceof Titan) {
                        if (t % 20 == 0) {
                            c.hurt(e, 8);
                        }
                        continue;
                    }
                    if (off < wide * 0.86 && e.getY() < at.y + rim + 2.5) {
                        // in the pot: round it goes
                        double a = Math.atan2(-d.z, -d.x) + 0.11, r = Math.max(1.4, off * 0.99), y = at.y + rim - 1.7 + 0.3 * Math.sin(t * 0.17 + e.getId());
                        Vec3 to = new Vec3(at.x + Math.cos(a) * r, y, at.z + Math.sin(a) * r);
                        if (e.position().distanceTo(to) > 3) {
                            e.teleportTo(to.x, to.y, to.z);
                        }
                        e.setDeltaMovement(to.subtract(e.position()));
                        if ((t + e.getId()) % 14 == 0) {
                            // it's no good to her overdone
                            if (e.getHealth() > 12 || !PowersNine.light(e)) {
                                c.hurt(e, 5);
                            }
                            c.spray(e.position().add(0, 0.8, 0), UP.scale(0.12), 2, 8, 0.3, 24, BREW);
                        }
                    } else {
                        // along the ground, up the side and over the edge
                        Vec3 in = flat(d);
                        boolean by = off < wide + 3.5;
                        e.setDeltaMovement(in.x * (by ? 0.42 : 0.52), by ? e.getY() < at.y + rim + 0.6 ? 0.62 : -0.2 : e.horizontalCollision ? 0.5 : e.getDeltaMovement().y * 0.9, in.z * (by ? 0.42 : 0.52));
                        if (by && e.getY() < at.y + rim + 0.4) {
                            e.setDeltaMovement(in.x * (off > wide + 1.3 ? 0.2 : 0), 0.62, in.z * (off > wide + 1.3 ? 0.2 : 0));
                        }
                    }
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                }
                if (t % 5 == 0) {
                    // a pinch of this and that: whatever was standing nearby
                    Vec3 q = c.ground(c.about(at, reach - 6).add(0, 24, 0));
                    if (q.distanceTo(at) > wide + 3) {
                        Vec3 in = flat(at.subtract(q));
                        for (int i = 0; i < 4; i++) {
                            BlockPos p = BlockPos.containing(q.add(c.r.nextGaussian() * 1.6, i - 0.5, c.r.nextGaussian() * 1.6));
                            if (Ruin.built(c.level.getBlockState(p)) && Ruin.gives(c.level, p, c.level.getBlockState(p), 9)) {
                                Ruin.fling(c.level, p, in.scale(0.55 + q.distanceTo(at) * 0.02).add(0, 0.95, 0));
                            }
                        }
                        Ruin.topple(c.level, q, 5, 0.4, 0.6);
                    }
                }
                if (t % 16 == 0) {
                    c.sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, mouth, 8, 0.5);
                    c.sound(SoundEvents.LAVA_POP, mouth, 8, 0.6);
                }
            }
            if (t == boil) {
                c.fx(Fx.BLAST, mouth, 13, 44, 8);
                c.fx(Fx.PILLAR, mouth, new Vec3(0, 34, 0), 5, 36, BREW, PINK, 0);
                c.fx(Fx.FLOOD, at, new Vec3(0, 2.4, 0), 30, 100, 0x5A9A2A, BREW, 0);
                c.fx(Fx.SHOCK, at, 38, 34, BREW, WINE, 0);
                c.flash(at, 0.6, 14, 80, BREW);
                c.shake(at, 2.8, 36, 120);
                c.sound(Reg.BOOM.get(), at, 14, 0.7);
                c.sound(Reg.WAVE.get(), at, 12, 0.7);
                int n = 0;
                for (LivingEntity e : c.foes(at.add(0, 4, 0), 34)) {
                    c.shove(e, flat(e.position().subtract(at)).scale(1.3).add(0, 0.7, 0));
                    // whoever comes out isn't who went in. The ones too big for that are only boiled
                    if (n < 40 && beast(c, e, FARM[c.r.nextInt(FARM.length)], 500)) {
                        n++;
                    } else {
                        c.hurt(e, 90);
                    }
                }
                Ruin.topple(c.level, at, 30, 0.6, 1);
            }
            return true;
        });
    }

    static final Power[] CIRCE = {
        Power.of("hurl", 16, 8, 24, PowersThirteen::flask),
        Power.of("point", 9, 16, 220, PowersThirteen::swine),
        Power.of("toast", 16, 14, 170, PowersThirteen::drinkMe),
        Power.of("raise", 22, 16, 240, PowersThirteen::lions),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.7, 360, 0x24122A), PowersThirteen::cauldron) };

    // --- Enyo ----------------------------------------------------------------------------------------------------------------

    /** Through the wall, whatever it's made of, and what it was made of goes on ahead. */
    private static void ram(Cast c, Vec3 at, Vec3 f, double size, double harm) {
        c.fx(Fx.ENGINE, at, f, size, 34, WAR, 12, Moves.RAM);
        c.sound(SoundEvents.CHAIN_PLACE, at, 3, 0.5);
        c.later(12, () -> {
            Vec3 head = at.add(f.scale(size * 1.9)).add(0, size * 0.62, 0);
            c.fx(Fx.BLAST, head, 3 + size, 28, 2);
            c.fx(Fx.SONIC, head, f.scale(12 * size), 3.4 * size, 14, WAR, STONE, 0);
            c.fx(Fx.SHOCK, c.ground(head), 6 * size, 16, STONE, 0, 0);
            c.shake(head, 1.3 * size, 14, 44);
            c.sound(Reg.BOOM.get(), head, 5, 1.0);
            c.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, head, 4, 0.5);
            Set<LivingEntity> had = new HashSet<>();
            for (int i = 0; i < 6; i++) {
                int k = i;
                c.later(i, () -> {
                    Vec3 q = head.add(f.scale(k * 1.9 * size));
                    Ruin.smash(c.level, q, 2.2 * size, 30, f.scale(1.6).add(0, 0.2, 0), false);
                    for (LivingEntity e : c.foes(q, 2.5 * size)) {
                        if (had.add(e)) {
                            c.hurt(e, harm);
                            c.shove(e, f.scale(1.9).add(0, 0.45, 0));
                            if (PowersNine.light(e)) {
                                PowersNine.tumble(c, e, harm * 0.5, 1);
                            }
                        }
                    }
                });
            }
        });
    }

    /** One stone, still burning, from there to there. */
    private static void stone(Cast c, Vec3 a, Vec3 to, double size, double harm) {
        int fly = Mth.clamp(Moves.flight(a, to, 1.9), 8, 46);
        c.fx(Fx.PROP, a, to, size, fly, 0xFF8A2A, 0, Moves.BOULDER + Moves.FLY);
        c.sound(SoundEvents.FIRECHARGE_USE, a, 4, 0.5);
        c.later(fly, () -> {
            Vec3 g = to;
            c.fx(Fx.BLAST, g, 3 + size, 32, 0);
            c.fx(Fx.SHOCK, c.ground(g), 6 + size * 3, 18, WAR, BLOOD, 0);
            c.shake(g, 1.2, 14, 50);
            c.sound(Reg.BOOM.get(), g, 6, 0.95);
            c.hurt(g, 2.6 + size, harm, 1);
            Ruin.crater(c.level, g, 1.6 + size, 0.7, 26, 2);
            Ruin.topple(c.level, g, 4 + size * 2, 0.6, 0.9);
        });
    }

    private static void catapults(Cast c) {
        Vec3 f = c.ahead(), s = c.side(), at = c.p.position();
        c.sound(Reg.HORN.get(), at, 12, 0.9);
        for (int i = 0; i < 3; i++) {
            int k = i;
            Vec3 q = c.ground(at.add(s.scale((i - 1) * 6.5)).subtract(f.scale(i == 1 ? 5 : 3.5)).add(0, 4, 0));
            for (int shot = 0; shot < 3; shot++) {
                int n = shot;
                c.later(shot * 40 + i * 9, () -> {
                    Vec3 way = n == 0 ? f : flat(c.aim(76).subtract(q));
                    c.fx(Fx.ENGINE, q, way, 1.5, n == 2 ? 48 : 40, WAR, 16, Moves.CATAPULT);
                    c.sound(SoundEvents.LEASH_KNOT_PLACE, q, 4, 0.4);
                    c.later(16, () -> {
                        // where you're looking now, not where you were
                        LivingEntity e = c.target(76, 5);
                        Vec3 to = (e != null ? e.position() : c.aim(76)).add(c.r.nextGaussian() * 1.4, 0, c.r.nextGaussian() * 1.4);
                        c.sound(SoundEvents.CROSSBOW_SHOOT, q, 6, 0.4);
                        c.shake(q, 0.5, 8, 24);
                        stone(c, q.add(0, 5.4, 0).add(way), to, 1.5, 30);
                    });
                });
            }
        }
    }

    private static void pullDown(Cast c) {
        Vec3 at = c.aim(52), me = c.p.position().add(0, 1.4, 0), f = flat(me.subtract(at)), s = new Vec3(-f.z, 0, f.x);
        // six hooks, as high up as there's anything to catch on
        List<Vec3> hooks = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Vec3 q = at.add(s.scale((i % 3 - 1) * 4.2));
            double y = q.y;
            for (int k = 0; k < 13; k++) {
                if (Ruin.built(c.level.getBlockState(BlockPos.containing(q.x, q.y + k, q.z)))) {
                    y = q.y + k * (i < 3 ? 1 : 0.5);
                }
            }
            Vec3 h = new Vec3(q.x, y + 0.5, q.z);
            hooks.add(h);
            c.fx(Fx.PROP, me, h, 1.1, Moves.flight(me, h, 3), WAR, 0, Moves.NAIL + Moves.FLY);
            c.fx(Fx.THREAD, me, h, 0.10, 40, 0xD8A870, 0, 0);
            c.later(Moves.flight(me, h, 3), () -> c.sound(SoundEvents.CHAIN_BREAK, h, 3, 0.6));
        }
        c.sound(SoundEvents.TRIDENT_THROW, me, 3, 0.6);
        c.later(18, () -> {
            c.shake(at, 1.6, 30, 60);
            c.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, at, 6, 0.4);
            c.sound(Reg.QUAKE.get(), at, 7, 0.9);
        });
        c.later(24, () -> {
            Vec3 mid = at.add(f.scale(-3)).add(0, 4, 0);
            c.fx(Fx.BLAST, mid, 9, 46, 2);
            c.fx(Fx.SHOCK, c.ground(at), 20, 24, STONE, 0, 0);
            c.sound(Reg.BOOM.get(), at, 9, 0.7);
            int[] n = { 0 };
            Ruin.each(c.level, mid, 10, 11, (p, d) -> {
                BlockState b = c.level.getBlockState(p);
                if (Ruin.built(b) && Ruin.gives(c.level, p, b, 24)) {
                    // the top comes furthest
                    double k = 0.25 + Math.max(0, p.getY() - at.y) * 0.075;
                    if (n[0]++ % 5 == 0) {
                        Ruin.fling(c.level, p, f.scale(k + c.r.nextDouble() * 0.25).add(c.r.nextGaussian() * 0.08, 0.16, c.r.nextGaussian() * 0.08));
                    } else {
                        Ruin.gone(c.level, p);
                    }
                }
            });
            for (LivingEntity e : c.foes(mid, 11)) {
                c.hurt(e, n[0] > 20 ? 44 : 24);
                c.shove(e, f.scale(1.5).add(0, 0.5, 0));
            }
        });
    }

    private static void straight(Cast c) {
        int life = 220;
        Divine d = Divine.of(c.p);
        d.rage = Math.max(d.rage, life);
        d.haste = Math.max(d.haste, life);
        c.sound(Reg.HORN.get(), c.p.position(), 8, 1.2);
        c.fx(Fx.SHOCK, c.p.position(), 9, 18, WAR, BLOOD, 0);
        c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 1.4, life, 0xFF6A2A, BLOOD, c.p.getId());
        c.give(c.p, MobEffects.MOVEMENT_SPEED, life, 2);
        Vec3[] was = { c.p.position() };
        Map<LivingEntity, Integer> had = new HashMap<>();
        c.act(life, t -> {
            Vec3 at = c.p.position(), go = at.subtract(was[0]).multiply(1, 0, 1);
            was[0] = at;
            // she doesn't go round
            Vec3 f = go.length() > 0.08 ? go.normalize() : c.p.horizontalCollision ? c.ahead() : null;
            if (f == null) {
                return true;
            }
            Vec3 q = at.add(f.scale(1.5)).add(0, 1.3, 0);
            if (t % 2 == 0) {
                int walls = 0;
                for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(q.add(-1, -1, -1)), BlockPos.containing(q.add(1, 1, 1)))) {
                    walls += Ruin.built(c.level.getBlockState(p)) ? 1 : 0;
                }
                if (walls > 0) {
                    Ruin.smash(c.level, q, 2.3, 26, f.scale(1.2), false);
                    c.fx(Fx.BLAST, q, 2.4, 20, 2);
                    c.sound(Reg.BOOM.get(), q, 2.4, 1.5);
                    c.shake(q, 0.5, 6, 24);
                    // every wall does her good
                    c.mend(c.p, Math.min(4, walls * 0.5));
                    d.ichor = Math.min(100, d.ichor + Math.min(3, walls * 0.4f));
                }
            }
            for (LivingEntity e : c.foes(q, 2.2)) {
                if (t - had.getOrDefault(e, -99) > 14) {
                    had.put(e, t);
                    c.hurt(e, 20);
                    c.shove(e, f.scale(1.6).add(0, 0.5, 0));
                    c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, e.position(), 2, 0.7);
                }
            }
            return true;
        });
    }

    private static void sack(Cast c) {
        Vec3 mid = c.spot(58);
        double far = 32;
        int life = 320;
        c.sound(Reg.HORN.get(), mid, 16, 0.7);
        c.sound(Reg.HORN.get(), mid, 12, 0.6);
        c.fx(Fx.HOOP, mid, new Vec3(0, 7, 0), far + 2, life - 20, 0xFF7A2A, BLOOD, 0);
        // a tower on every side of it
        Vec3[] towers = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            Vec3 d = turned(new Vec3(1, 0, 0), i * 90 + 45);
            towers[i] = c.ground(mid.add(d.scale(far)).add(0, 14, 0));
            c.fx(Fx.ENGINE, towers[i], d.scale(-1), 2.4, life - 10, WAR, 0, Moves.TOWER);
        }
        c.shake(mid, 1, 40, 110);
        c.act(life, t -> {
            // nobody gets out
            if (t % 3 == 0) {
                for (LivingEntity e : c.foes(mid, far + 8)) {
                    Vec3 d = e.position().subtract(mid).multiply(1, 0, 1);
                    if (d.length() > far - 1.5 && d.length() < far + 4) {
                        c.shove(e, d.normalize().scale(-0.9).add(0, 0.2, 0));
                        e.setSecondsOnFire(4);
                    }
                }
            }
            if (t >= 30 && t < 230 && t % 8 == 0) {
                List<LivingEntity> l = c.foes(mid, far);
                Vec3 to = !l.isEmpty() && c.r.nextInt(3) == 0 ? l.get(c.r.nextInt(l.size())).position() : c.ground(c.about(mid, far - 5).add(0, 24, 0));
                stone(c, towers[t / 8 % 4].add(0, 15, 0), to.add(0, 1, 0), 1.3 + c.r.nextDouble() * 0.6, 26);
            }
            if (t >= 60 && t % 14 == 0 && t < 260) {
                Ruin.burn(c.level, c.ground(c.about(mid, far - 6).add(0, 20, 0)).add(0, 2, 0), 8, 0.22, false);
            }
            if (t >= 200 && t < 296 && t % 4 == 0) {
                // then the walls go, from the outside in
                double r = far * (1 - (t - 200) / 100.0);
                for (int i = 0; i < 5; i++) {
                    Vec3 q = c.ground(mid.add(turned(new Vec3(1, 0, 0), i * 72 + t * 7).scale(r)).add(0, 20, 0));
                    Ruin.topple(c.level, q.add(0, 2, 0), 8, 0.95, 0.5);
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 4, 30, 2);
                }
                c.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, mid, 9, 0.4);
                c.shake(mid, 1.1, 8, 90);
            }
            if (t == 210 || t == 240) {
                for (int i = 0; i < 4; i++) {
                    Vec3 d = turned(new Vec3(1, 0, 0), i * 90 + (t == 240 ? 45 : 0));
                    ram(c, c.ground(mid.add(d.scale(17)).add(0, 14, 0)), d.scale(-1), 2.1, 30);
                }
            }
            if (t == life - 14) {
                c.fx(Fx.BLAST, mid.add(0, 3, 0), 15, 56, 0);
                c.fx(Fx.SHOCK, mid, far + 6, 32, WAR, BLOOD, 0);
                c.fx(Fx.RIPPLE, mid, far, 40, 20);
                c.flash(mid, 0.8, 16, 110, WAR);
                c.shake(mid, 3.2, 40, 140);
                c.sound(Reg.BOOM.get(), mid, 16, 0.5);
                c.hurt(mid, far, 62, 0.9);
                Ruin.topple(c.level, mid, far, 0.95, 0.9);
                Ruin.crater(c.level, mid, 7, 0.5, 40, 2);
            }
            return true;
        });
    }

    static final Power[] ENYO = {
        Power.of("pushout", 12, 9, 34, c -> {
            Vec3 f = c.ahead();
            ram(c, c.ground(c.p.position().add(0, 1, 0)).add(f.scale(1.4)), f, 1.3, 26);
        }),
        Power.of("point", 9, 18, 260, PowersThirteen::catapults),
        Power.of("pull", 13, 14, 130, PowersThirteen::pullDown),
        Power.of("fury", 19, 16, 420, PowersThirteen::straight),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.7, 350, 0x3A1408), PowersThirteen::sack) };

    // --- Themis --------------------------------------------------------------------------------------------------------------

    /** A sword out of the air, point first. */
    private static void blade(Cast c, Vec3 at, double size, Runnable hit) {
        c.fx(Fx.PROP, at.add(0, 22 + size * 2, 0), at.add(0, size * 0.55, 0), size, 9, LAW, 16, Moves.SWORD + Moves.FALL);
        c.sound(SoundEvents.TRIDENT_THROW, at, 3, 1.4);
        c.later(9, () -> {
            c.fx(Fx.PILLAR, at, new Vec3(0, 18, 0), size * 0.28, 16, LAW, GOLD, 0);
            c.fx(Fx.SHOCK, at, 2.5 + size, 14, LAW, GOLD, 0);
            c.sound(SoundEvents.ANVIL_LAND, at, 2.4, 1.3);
            c.sound(SoundEvents.TRIDENT_HIT_GROUND, at, 3, 0.7);
            hit.run();
        });
    }

    private static void law(Cast c) {
        Vec3 at = c.p.position();
        double wide = 22;
        int life = 180, turn = Divine.of(c.p).combo++ % 3;
        // there's no keeping apart if there's only one of them
        int which = turn == 2 && c.foes(at, wide).size() < 2 ? 0 : turn;
        c.p.displayClientMessage(Component.translatable("theomachy.law." + which), true);
        c.fx(Fx.SEAL, at.add(0, 0.2, 0), wide, life, LAW, GOLD, 2);
        c.fx(Fx.SCALES, at.add(0, 16, 0), 7, life, GOLD, LAW, 60);
        c.fx(Fx.SHOCK, at, wide, 22, LAW, GOLD, 1);
        c.sound(SoundEvents.BELL_BLOCK, at, 8, 0.6);
        c.sound(Reg.BOOM.get(), at, 4, 1.4);
        Map<LivingEntity, Vec3> was = new HashMap<>();
        Map<LivingEntity, Integer> last = new HashMap<>();
        c.act(life, t -> {
            if (t < 24 || t % 6 != 0) {
                return true;
            }
            List<LivingEntity> l = c.foes(at, wide);
            for (LivingEntity e : l) {
                Vec3 q = was.put(e, e.position());
                if (q == null || t - last.getOrDefault(e, -99) < 18) {
                    continue;
                }
                double went = q.distanceTo(e.position());
                boolean guilty = switch (which) {
                    case 0 -> went > 0.22;
                    case 1 -> went < 0.12;
                    default -> l.stream().anyMatch(o -> o != e && o.distanceTo(e) < 4);
                };
                if (guilty) {
                    last.put(e, t);
                    Vec3 g = e.position();
                    blade(c, g, 2.2, () -> {
                        if (e.isAlive() && e.position().distanceTo(g) < 7) {
                            c.hurt(e, 19);
                            c.give(e, MobEffects.GLOWING, 60, 0);
                        }
                    });
                }
            }
            return true;
        });
    }

    private static void equal(Cast c) {
        Vec3 at = c.p.position();
        List<LivingEntity> l = c.foes(at, 30);
        c.fx(Fx.SCALES, at.add(c.ahead().scale(6)).add(0, 11, 0), 6, 70, GOLD, LAW, 34);
        c.sound(SoundEvents.CHAIN_PLACE, at, 5, 0.6);
        double[] least = { 0.75 };
        for (LivingEntity e : l) {
            least[0] = Math.min(least[0], e.getHealth() / e.getMaxHealth());
        }
        c.later(34, () -> {
            c.sound(SoundEvents.BELL_BLOCK, at, 6, 0.8);
            c.fx(Fx.SHOCK, at, 30, 24, LAW, GOLD, 1);
            LivingEntity worst = null;
            for (LivingEntity e : l) {
                if (e.isAlive() && (worst == null || e.getHealth() / e.getMaxHealth() < worst.getHealth() / worst.getMaxHealth())) {
                    worst = e;
                }
            }
            for (LivingEntity e : l) {
                if (!e.isAlive()) {
                    continue;
                }
                // everyone is as badly off as whoever is worst off. Titans can be talked round to an eighth
                double to = Math.max(least[0], e instanceof Titan || e instanceof Player ? e.getHealth() / e.getMaxHealth() - 0.125 : 0.04), off = e.getHealth() - to * e.getMaxHealth();
                if (worst != null && worst != e) {
                    c.fx(Fx.THREAD, middle(worst), middle(e), 0.08, 24, GOLD, 0, 0);
                }
                c.fx(Fx.PILLAR, e.position(), new Vec3(0, 9, 0), 0.5, 20, LAW, GOLD, 0);
                c.hurt(e, 1);
                if (off > 0 && e.isAlive()) {
                    e.setHealth((float) Math.max(1, Math.min(e.getHealth(), to * e.getMaxHealth())));
                    c.fx(Fx.BLAST, middle(e), 1.8, 18, 4);
                }
            }
        });
    }

    private static void trial(Cast c) {
        LivingEntity e = c.target(46, 3);
        c.sound(SoundEvents.BELL_BLOCK, c.p.position(), 5, 0.5);
        if (e == null) {
            c.p.displayClientMessage(Component.translatable("theomachy.nobody"), true);
            return;
        }
        int life = 76;
        Vec3 at = e.position(), stand = at.add(0, e instanceof Titan ? 0 : 2.4, 0);
        for (int i = 0; i < 3; i++) {
            Vec3 q = c.ground(at.add(turned(c.ahead(), 60 + i * 120).scale(5)).add(0, 3, 0));
            c.fx(Fx.PROP, q.add(0, 3.2, 0), new Vec3(0, 7, 0), 3.4, life + 10, Math.floorMod((int) Math.toDegrees(Math.atan2(at.x - q.x, at.z - q.z)), 360), 0, Moves.STONE + Moves.RISE);
        }
        c.fx(Fx.SEAL, at.add(0, 0.15, 0), 5.5, life + 10, LAW, GOLD, 2);
        c.fx(Fx.SCALES, at.add(0, 11, 0), 4.5, life + 14, GOLD, LAW, 50);
        // everyone who was there has something to say about it
        List<LivingEntity> seen = new ArrayList<>(Moves.first(c.foes(at, 16), 11));
        seen.remove(e);
        for (int i = 0; i < seen.size(); i++) {
            LivingEntity w = seen.get(i);
            if (w instanceof Mob m && !(w instanceof Titan)) {
                Minds.lose(c, w, life);
                Moves.root(c, w, life);
                m.getLookControl().setLookAt(e, 60, 60);
            }
            c.later(16 + i * 4, () -> {
                if (w.isAlive()) {
                    c.fx(Fx.BEAM, middle(w), stand.add(0, 1, 0), 0.25, 12, GOLD, LAW, 0);
                    c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), w.position(), 2, 0.6);
                }
            });
        }
        c.act(life, t -> {
            if (!e.isAlive()) {
                return false;
            }
            if (!(e instanceof Titan)) {
                Vec3 d = stand.subtract(e.position());
                e.setDeltaMovement(d.scale(0.3));
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (e instanceof Mob m) {
                    Minds.mute(m);
                }
            }
            return true;
        });
        c.later(life - 9, () -> {
            c.p.displayClientMessage(Component.translatable("theomachy.guilty", seen.size()), true);
            blade(c, at, 6, () -> {
                c.fx(Fx.BLAST, at.add(0, 2, 0), 5, 30, 4);
                c.shake(at, 1.8, 18, 60);
                c.sound(Reg.BOOM.get(), at, 6, 1);
                if (e.isAlive() && e.position().distanceTo(at) < 12) {
                    c.hurt(e, 40 + 11 * seen.size());
                }
                Ruin.crater(c.level, at, 2.4, 0.6, 20, 0);
            });
        });
    }

    /** What's on this side, and what's on that side, and nothing in between. */
    private static void cleave(Cast c) {
        Vec3 f = c.ahead(), s = c.side(), from = c.ground(c.p.position().add(f.scale(7)).add(0, 2, 0));
        double far = 78;
        Vec3 mid = c.ground(from.add(f.scale(far * 0.45)).add(0, 14, 0)), to = from.add(f.scale(far));
        c.fx(Fx.SCALES, mid.add(0, 44, 0), 20, 190, GOLD, LAW, 70);
        c.sound(Reg.CHOIR.get(), mid, 14, 0.8);
        c.sound(SoundEvents.BELL_BLOCK, mid, 14, 0.4);
        // everyone is weighed: up they come, and there's a sword over each of them
        List<LivingEntity> l = Moves.first(c.foes(mid, 46), 40);
        c.act(74, t -> {
            for (LivingEntity e : l) {
                if (e.isAlive() && !(e instanceof Titan)) {
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.5, t < 30 ? 0.12 : 0, e.getDeltaMovement().z * 0.5);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                }
            }
            return true;
        });
        for (LivingEntity e : l) {
            c.fx(Fx.PROP, e.position().add(0, 11, 0), DOWN, 2.4, 62, LAW, 0, Moves.SWORD + Moves.HOLD);
        }
        c.later(66, () -> {
            for (LivingEntity e : l) {
                if (e.isAlive()) {
                    blade(c, e.position(), 2.6, () -> c.hurt(e, 34));
                }
            }
        });
        // then the big one, edge down
        c.later(78, () -> {
            c.fx(Fx.PROP, from.add(0, 0.5, 0), f, 40, 26, LAW, 90, Moves.SWORD + Moves.SWING);
            c.sound(SoundEvents.TRIDENT_THUNDER, from, 14, 0.5);
        });
        c.later(96, () -> {
            c.fx(Fx.CLEFT, from, to, 3, 150, LAW, GOLD, 0);
            c.flash(mid, 0.9, 16, 120, LAW);
            c.shake(mid, 3.4, 44, 150);
            c.sound(Reg.BOOM.get(), mid, 16, 0.5);
            c.sound(Reg.QUAKE.get(), mid, 14, 0.6);
            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(16, 26, 16), c::foe)) {
                Vec3 q = e.position().subtract(from);
                double k = q.dot(f), w = q.dot(s);
                if (k < -3 || k > far + 3 || Math.abs(w) > 14) {
                    continue;
                }
                c.hurt(e, Math.abs(w) < 4 ? 110 : 40);
                c.shove(e, s.scale(w < 0 ? -1.2 : 1.2).add(0, 0.5, 0));
            }
        });
        for (int i = 0; i < 26; i++) {
            int k = i;
            c.later(96 + i / 3, () -> {
                Vec3 q = from.add(f.scale(k * 3 + 1.5));
                Vec3 g = c.ground(q.add(0, 24, 0));
                // a straight cut has straight sides
                for (int d = -1; d <= 1; d++) {
                    for (int w = -1; w <= 1; w++) {
                        Vec3 o = q.add(f.scale(d)).add(s.scale(w));
                        for (int y = 26; y > -13 + Math.abs(w) * 3; y--) {
                            BlockPos p = BlockPos.containing(o.x, g.y + y - 1, o.z);
                            BlockState b = c.level.getBlockState(p);
                            if (!b.isAir() && b.getFluidState().isEmpty() && Ruin.allowed(c.level) && Ruin.gives(c.level, p, b, 60)) {
                                Ruin.gone(c.level, p);
                            }
                        }
                    }
                }
                if (k % 3 == 0) {
                    c.fx(Fx.BLAST, g.add(0, 1, 0), 5, 34, 4);
                    c.fx(Fx.PILLAR, g, new Vec3(0, 30, 0), 1.4, 30, LAW, GOLD, 0);
                }
            });
        }
    }

    static final Power[] THEMIS = {
        Power.of("judge", 33, 9, 40, c -> {
            Vec3 at = c.spot(56);
            blade(c, at, 5, () -> {
                c.fx(Fx.BLAST, at.add(0, 1, 0), 4, 26, 4);
                c.fx(Fx.CRACK, at, 4, 80, LAW, 0, 0);
                c.shake(at, 1.3, 14, 44);
                c.sound(Reg.BOOM.get(), at, 4, 1.3);
                for (LivingEntity e : c.foes(at.add(0, 1, 0), 4.6)) {
                    // the bigger they are
                    c.hurt(e, Mth.clamp(e.getMaxHealth() * 0.30, 16, 130));
                }
                Ruin.crater(c.level, at, 2, 0.8, 18, 0);
            });
        }),
        Power.of("plant", 16, 16, 260, PowersThirteen::law),
        Power.of("bless", 20, 18, 300, PowersThirteen::equal),
        Power.of("point", 9, 16, 200, PowersThirteen::trial),
        Power.of("judge", 33, 60, 860, c -> c.sky(c.p.position(), 0.6, 230, 0x6A5A3A), PowersThirteen::cleave) };

    private PowersThirteen() {
    }
}
