package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import com.theomachy.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Persephone, Eros, Nike, Nemesis and Eris. */
final class PowersSix {
    private static final int WHITE = 0xFFFFFF, ROSE = 0xFF9CC0, BLOOD = 0xC02A4A, GOLD = 0xFFE08A, LEAD = 0x7A8294, STEEL = 0xDCE6F4, SLATE = 0x5A6A8A, STRIFE = 0xFFC83A, WINE = 0x8A2A5A;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersFour.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 d = v.multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : d.normalize();
    }

    // --- Persephone ----------------------------------------------------------------------------------------------------------

    /** A flower as big as a cart comes up under someone, and shuts. */
    static void bite(Cast c, Vec3 at, double size, double harm) {
        c.fx(Fx.FLOWER, at, Vec3.ZERO, size, 70, 0xE84A86, 0xFFE08A, 18);
        c.fx(Fx.ROOTS, at, size * 1.1, 70, 7);
        c.sound(SoundEvents.CHERRY_LEAVES_PLACE, at, 4, 0.5);
        c.sound(SoundEvents.ROOTED_DIRT_BREAK, at, 3, 0.7);
        List<LivingEntity> in = new ArrayList<>();
        c.act(66, t -> {
            if (t == 14) {
                in.addAll(c.foes(at.add(0, 1, 0), size * 0.95));
                in.forEach(e -> Moves.root(c, e, 50));
            }
            if (t == 19) {
                c.sound(SoundEvents.EVOKER_FANGS_ATTACK, at, 4, 0.5);
                c.shake(at, 0.8, 8, 30);
                c.spray(at.add(0, size * 0.8, 0), UP.scale(0.2), 4, 24, 0.5, 60, WHITE);
                Ruin.smash(c.level, at.add(0, size * 0.7, 0), size * 0.8, 3, UP, false);
            }
            if (t >= 19 && t % 9 == 1) {
                for (LivingEntity e : in) {
                    if (e.isAlive() && e.position().distanceTo(at) < size + 2) {
                        c.hurt(e, harm);
                        c.spray(middle(e), UP.scale(0.2), 1, 6, 0.3, 24, 0xFF4A6A);
                    }
                }
            }
            return true;
        });
    }

    static final Power[] PERSEPHONE = {
        Power.of("hurl", 16, 9, 18, c -> {
            Vec3 a = c.hand(), to = c.aim(60);
            LivingEntity e = c.target(60, 1.8);
            c.fx(Fx.PROP, a, to, 1.1, Moves.flight(a, to, 1.9), 0xFF5A7A, 0, Moves.POMEGRANATE + Moves.SPIN);
            c.sound(SoundEvents.SNOWBALL_THROW, a, 2, 0.6);
            Moves.hurl(c, a, to, e, 1.9, 1.6, w -> {
                c.fx(Fx.BLAST, w, 4.2, 26, 6);
                c.fx(Fx.SHOCK, c.ground(w), 8, 14, 0xFF5A7A, BLOOD, 0);
                c.sound(SoundEvents.SLIME_BLOCK_BREAK, w, 4, 0.6);
                c.sound(SoundEvents.GENERIC_EXPLODE, w, 2, 1.3);
                c.hurt(w, 3.8, 15, 0.7);
                Ruin.crater(c.level, w, 2.2, 0.7, 5, 0);
                // six seeds, and each of them finds somebody
                List<LivingEntity> l = c.foes(w, 14);
                for (int i = 0; i < 6; i++) {
                    LivingEntity x = l.isEmpty() ? null : l.get(i % l.size());
                    Vec3 up = w.add(c.r.nextGaussian() * 2.5, 2.5 + c.r.nextDouble() * 2, c.r.nextGaussian() * 2.5), goal = x != null ? middle(x) : c.ground(c.about(w, 7).add(0, 3, 0));
                    c.fx(Fx.ORB, w, up, 0.5, 6, 0xFF3A5A, 13, 0);
                    c.later(6, () -> {
                        c.fx(Fx.ORB, up, goal, 0.5, Moves.flight(up, goal, 1.5), 0xFF3A5A, 13, x != null ? x.getId() : 0);
                        Moves.hurl(c, up, goal, x, 1.5, 0.8, q -> {
                            c.fx(Fx.BLAST, q, 1.6, 16, 6);
                            c.hurt(q, 1.6, 8, 0.2);
                            c.foes(q, 1.8).forEach(y -> {
                                // whoever has tasted it belongs below
                                c.give(y, MobEffects.WITHER, 100, 1);
                                c.give(y, MobEffects.MOVEMENT_SLOWDOWN, 100, 1);
                            });
                        });
                    });
                }
            });
        }),
        Power.of("scoop", 13, 14, 70, c -> {
            Vec3 at = c.spot(46);
            List<LivingEntity> l = Moves.first(c.foes(at, 12), 5);
            bite(c, l.isEmpty() ? at : c.ground(l.get(0).position()), 3.4, 9);
            for (int i = 1; i < Math.max(3, l.size()); i++) {
                Vec3 q = i < l.size() ? c.ground(l.get(i).position()) : c.ground(c.about(at, 8).add(0, 4, 0));
                c.later(i * 4, () -> bite(c, q, 2.6, 7));
            }
        }),
        Power.of("raise", 22, 16, 240, c -> {
            Vec3 at = c.p.position();
            double wide = 8.5;
            c.sound(SoundEvents.SWEET_BERRY_BUSH_PLACE, at, 5, 0.5);
            c.sound(Reg.QUAKE.get(), at, 3, 1.7);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8, b = a + Math.PI / 8;
                Vec3 p = c.ground(at.add(Math.cos(a) * wide, 2, Math.sin(a) * wide)), q = c.ground(at.add(Math.cos(b) * wide, 2, Math.sin(b) * wide));
                c.fx(Fx.ROOTS, p, q.subtract(p), 1.5, 220, 0x5A7A3A, 0x3A2A22, 5);
                if (i % 2 == 0) {
                    c.fx(Fx.SPIKES, p, q.subtract(p).scale(2), 1.1, 210, 0xC8A0B0, 0x4A2A3A, 2);
                }
            }
            c.spray(at.add(0, 1, 0), UP.scale(0.3), 4, 60, 1.4, 90, WHITE);
            Ruin.bloom(c.level, at, 8, 0.8);
            c.act(216, t -> {
                if (t % 5 == 0) {
                    for (LivingEntity e : c.foes(at, wide + 2.5)) {
                        double d = Math.hypot(e.getX() - at.x, e.getZ() - at.z);
                        if (d > wide - 2.2) {
                            if (t % 10 == 0) {
                                c.hurt(e, 8);
                                c.give(e, MobEffects.POISON, 60, 1);
                                c.spray(middle(e), UP.scale(0.1), 4, 5, 0.3, 40, WHITE);
                            }
                            c.shove(e, flat(e.position().subtract(at)).scale(d > wide ? 0.5 : -0.2));
                        }
                    }
                    if (t % 20 == 0 && c.p.position().distanceTo(at) < wide) {
                        c.mend(c.p, 2);
                    }
                }
                return true;
            });
        }),
        Power.of("dash", 3, 10, 40, c -> {
            // down through the ground, and up again somewhere else
            Vec3 a = c.p.position(), way = c.look(), b = c.wall(56).subtract(way.scale(1.2)), to = c.ground(b);
            Divine d = Divine.of(c.p);
            d.noFall = 90;
            d.ward = Math.max(d.ward, 22);
            c.fx(Fx.CRACK, a, 3.4, 60, 0x46F0C8, 0, 0);
            c.fx(Fx.BLAST, a.add(0, 0.8, 0), 3, 26, 1);
            c.spray(a.add(0, 1, 0), UP.scale(0.2), 4, 40, 0.7, 70, WHITE);
            c.sound(SoundEvents.SOUL_ESCAPE, a, 5, 0.7);
            c.p.setInvisible(true);
            c.later(9, () -> {
                c.p.teleportTo(to.x, to.y, to.z);
                c.p.fallDistance = 0;
                c.p.setInvisible(false);
                c.fx(Fx.CRACK, to, 4, 70, 0xFF9CC0, 0, 0);
                c.fx(Fx.FLOWER, to, Vec3.ZERO, 3, 46, 0xF4A0C4, GOLD, 0);
                c.fx(Fx.SHOCK, to, 9, 16, ROSE, 0x46F0C8, 0);
                c.fx(Fx.BLAST, to.add(0, 1, 0), 4, 26, 6);
                c.sound(SoundEvents.CHERRY_LEAVES_BREAK, to, 5, 0.6);
                c.sound(Reg.BOOM.get(), to, 3, 1.4);
                c.hurt(to, 5.5, 20, 1.1);
                Ruin.bloom(c.level, to, 6, 0.9);
            });
        }),
        Power.of("ascend", 50, 60, 820, c -> c.sky(c.p.position(), 0.55, 120, 0xBFE0B0), c -> {
            Vec3 at = c.spot(74);
            double wide = 36;
            c.sound(Reg.CHOIR.get(), at, 12, 1.1);
            c.act(360, t -> {
                // spring
                if (t == 0) {
                    c.fx(Fx.SHOCK, at, 44, 50, 0xBFF08A, ROSE, 1);
                    c.fx(Fx.VORTEX, at, new Vec3(0, 14, 0), 26, 90, ROSE, 0xBFF08A, 1);
                    Ruin.overgrow(c.level, at, wide * 0.8, 0.3, true);
                    Ruin.bloom(c.level, at, wide * 0.8, 1);
                }
                if (t < 84 && t % 9 == 0) {
                    List<LivingEntity> l = c.foes(at, wide);
                    Vec3 q = !l.isEmpty() && c.r.nextInt(3) > 0 ? c.ground(l.get(c.r.nextInt(l.size())).position()) : c.ground(c.about(at, wide * 0.8).add(0, 12, 0));
                    bite(c, q, 3 + c.r.nextDouble() * 4, 8);
                }
                // summer
                if (t == 90) {
                    c.sky(at, 0.7, 80, 0xFFD890);
                    c.fx(Fx.SUN, at.add(0, 60, 0), at.add(0, 44, 0), 7, 84, 0xFFE9A0, 0xFF9A1E, 0);
                    c.sound(SoundEvents.BEACON_POWER_SELECT, at, 10, 0.5);
                    Ruin.parch(c.level, at, wide, 0.5);
                }
                if (t >= 90 && t < 170 && t % 8 == 0) {
                    Vec3 q = c.ground(c.about(at, wide * 0.8).add(0, 14, 0));
                    c.fx(Fx.PILLAR, q, new Vec3(0, 44, 0), 2.6, 22, 0xFFE9A0, 0xFF9A1E, 0);
                    c.fx(Fx.BLAST, q, 5, 24, 0);
                    c.hurt(q, 6, 16, 0.8);
                    Ruin.burn(c.level, q, 5, 0.3, false);
                    c.foes(at, wide).forEach(e -> e.setSecondsOnFire(3));
                }
                // autumn
                if (t == 176) {
                    c.sky(at, 0.75, 90, 0xB07A3A);
                    c.fx(Fx.TORNADO, at, new Vec3(0, 34, 0), 15, 84, 0xB07038, 0xC88A4A, 0);
                    c.sound(Reg.WAVE.get(), at, 12, 0.6);
                    Ruin.wither(c.level, at, wide, 0.5);
                }
                if (t >= 176 && t < 256) {
                    PowersFive.twist(c, Fx.roam(at, Vec3.ZERO, t - 176, 84), 14, 34, t);
                    if (t % 3 == 0) {
                        c.spray(c.about(at, wide * 0.7).add(0, 4 + c.r.nextInt(12), 0), new Vec3(0.3, 0, 0.2), 9, 10, 1.4, 60, WHITE);
                    }
                }
                // winter
                if (t == 262) {
                    c.sky(at, 0.9, 110, 0xD8E8F4);
                    c.fx(Fx.SNOW, at, new Vec3(0.5, -0.2, 0.3), wide + 6, 96, 0xE8FAFF, 0x9CC8E8, 0);
                    c.sound(SoundEvents.GLASS_BREAK, at, 10, 0.5);
                    Ruin.freeze(c.level, at, wide);
                    c.foes(at, wide).forEach(e -> Moves.still(c, e, e instanceof Titan ? 20 : 78));
                }
                if (t >= 262 && t < 336 && t % 6 == 0) {
                    Vec3 q = c.ground(c.about(at, wide * 0.8).add(0, 14, 0));
                    c.fx(Fx.SPIKES, q, 3, 80, 0xE8FAFF, 0x9CC8E8, 0);
                    c.sound(SoundEvents.GLASS_PLACE, q, 5, 0.5);
                    c.hurt(q, 4, 10, 0.2);
                }
                if (t == 342) {
                    // and all of it breaks
                    c.fx(Fx.SHOCK, at, 50, 34, 0xFFE0F0, 0x46F0C8, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 19, 46, 6);
                    c.fx(Fx.RIPPLE, at, 30, 36, 16);
                    c.fx(Fx.FLOWER, at, Vec3.ZERO, 15, 90, 0xF4A0C4, GOLD, 0);
                    c.flash(at, 1, 18, 130, 0xFFF0F6);
                    c.shake(at, 3.2, 40, 120);
                    c.sound(SoundEvents.GLASS_BREAK, at, 14, 0.4);
                    c.sound(Reg.BOOM.get(), at, 15, 0.6);
                    c.hurt(at, wide, 62, 2);
                    Ruin.topple(c.level, at, 32, 0.6, 1.2);
                    Ruin.bloom(c.level, at, wide * 0.8, 1);
                }
                return true;
            });
        }) };

    // --- Eros ----------------------------------------------------------------------------------------------------------------

    /** Gold doesn't hurt whoever it can win over. It only hurts Titans, and people with minds of their own. */
    private static void love(Cast c, LivingEntity e, double harm, int ticks) {
        if (!Ally.heart(e)) {
            c.hurt(e, harm);
        } else if (e.isAlive() && !c.mine(e)) {
            e.heal(e.getMaxHealth());
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, ticks, ROSE, GOLD, e.getId());
        }
        if (e.isAlive() && !c.mine(e)) {
            Ally.charm(c.p, e, ticks);
        }
    }

    /** Everyone hates whoever has the lead in them. When that one's gone it's somebody else's turn, until there's only one left. */
    private static void hate(Cast c, LivingEntity first, int ticks) {
        LivingEntity[] it = { null };
        Vec3[] at = { first.position() };
        List<Mob> all = new ArrayList<>();
        c.act(ticks, t -> {
            int left = ticks - t;
            LivingEntity x = it[0];
            if (x == null || !x.isAlive()) {
                x = t == 0 && first.isAlive() ? first : null;
                for (LivingEntity e : x == null ? c.foes(at[0], 30) : List.<LivingEntity>of()) {
                    if (x == null && e instanceof Mob) {
                        x = e;
                    }
                }
                if (x == null) {
                    return false;
                }
                it[0] = x;
                c.give(x, MobEffects.GLOWING, left, 0);
                c.give(x, MobEffects.WEAKNESS, left, 1);
                c.fx(Fx.AURA, x.position(), Vec3.ZERO, 1.2, left, LEAD, BLOOD, x.getId());
                if (t > 0) {
                    c.fx(Fx.SHOCK, x.position(), 9, 16, LEAD, BLOOD, 1);
                    c.fx(Fx.BLAST, middle(x), 1.6, 18, 7);
                    c.sound(SoundEvents.ANVIL_LAND, x.position(), 2, 0.7);
                }
            }
            LivingEntity h = x;
            at[0] = h.position();
            if (t % 8 == 0 || all.contains(h)) {
                all.clear();
                for (LivingEntity e : Moves.first(c.foes(at[0], 34), 32)) {
                    if (e != h && e instanceof Mob m) {
                        all.add(m);
                        if (Minds.spites(m, h) && !(m instanceof Titan)) {
                            Minds.aim(m, h);
                        } else {
                            Minds.spite(c, m, h, left);
                        }
                        m.getNavigation().moveTo(h, 1.6);
                    }
                }
                // and that one has its hands full. With nobody left to hate it, it just stands there
                if (h instanceof Mob m && !(h instanceof Titan)) {
                    if (all.isEmpty()) {
                        Minds.lose(c, m, 14);
                    } else {
                        Minds.spite(c, m, all.get(0), 14);
                        m.getNavigation().moveTo(all.get(0), 1.2);
                    }
                }
            }
            for (Mob m : all) {
                Minds.watch(m);
                double reach = 2 + (m.getBbWidth() + h.getBbWidth()) * 0.5;
                if (m.isAlive() && t % 12 == m.getId() % 12 && m.distanceToSqr(h) < reach * reach) {
                    m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    c.hurt(h, 6);
                    c.spray(middle(h), UP.scale(0.1), 1, 5, 0.25, 20, 0xFF6A6A);
                }
            }
            return true;
        });
    }

    static final Power[] EROS = {
        Power.of("bow", 23, 9, 26, c -> {
            Vec3 a = c.hand(), to = c.aim(90);
            LivingEntity e = c.target(90, 2);
            c.fx(Fx.PROP, a, to, 1.3, Moves.flight(a, to, 3.2), GOLD, 0, Moves.ARROW + Moves.FLY);
            c.sound(SoundEvents.ARROW_SHOOT, a, 2, 0.8);
            c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, a, 3, 1.4);
            Moves.hurl(c, a, to, e, 3.2, 1.6, w -> {
                c.fx(Fx.BLAST, w, 3.4, 24, 6);
                c.fx(Fx.PROP, w.add(0, 2.6, 0), new Vec3(0, 0.02, 0), 1.5, 34, ROSE, 0, Moves.HEART + Moves.HOLD);
                c.sound(Reg.HEART.get(), w, 3, 1.3);
                List<LivingEntity> l = c.foes(w, 2.6);
                for (LivingEntity x : l) {
                    love(c, x, 12, 2400);
                }
                Ruin.smash(c.level, w, 1.3, 2, c.look());
            });
        }),
        Power.of("bow", 23, 11, 90, c -> {
            Vec3 a = c.hand(), to = c.aim(90);
            LivingEntity e = c.target(90, 2);
            c.fx(Fx.PROP, a, to, 1.5, Moves.flight(a, to, 2.8), 0xA8B4C8, 0, Moves.ARROW + Moves.FLY);
            c.sound(SoundEvents.ARROW_SHOOT, a, 2, 0.5);
            Moves.hurl(c, a, to, e, 2.8, 1.6, w -> {
                c.fx(Fx.BLAST, w, 3, 26, 7);
                c.fx(Fx.SHOCK, c.ground(w), 24, 24, LEAD, BLOOD, 1);
                c.sound(SoundEvents.ANVIL_LAND, w, 3, 0.5);
                List<LivingEntity> l = c.foes(w, 5);
                if (l.isEmpty()) {
                    return;
                }
                // it stings, but it's the others who should finish it
                LivingEntity h = l.get(0);
                c.hurt(h, h instanceof Titan ? 30 : Math.min(14, h.getHealth() * 0.4 / c.might));
                hate(c, h, 300);
            });
        }),
        Power.of("cast", 19, 16, 240, c -> {
            List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(c.aim(44), 16), 9));
            c.sound(Reg.LYRE.get(), c.p.position(), 4, 0.8);
            c.sound(Reg.HEART.get(), c.p.position(), 4, 0.8);
            if (l.size() < 2) {
                l.forEach(e -> c.hurt(e, 22));
                return;
            }
            float[] had = new float[l.size()];
            for (int i = 0; i < had.length; i++) {
                had[i] = l.get(i).getHealth();
                c.hurt(l.get(i), 6);
            }
            boolean[] busy = { false };
            c.act(260, t -> {
                float worst = 0;
                int alive = 0;
                for (int i = 0; i < had.length; i++) {
                    LivingEntity e = l.get(i);
                    float now = e.isAlive() ? e.getHealth() : 0;
                    worst = Math.max(worst, had[i] - now);
                    had[i] = now;
                    alive += e.isAlive() ? 1 : 0;
                }
                // what one of them feels, they all feel
                if (worst > 1 && !busy[0]) {
                    busy[0] = true;
                    for (int i = 0; i < had.length; i++) {
                        LivingEntity e = l.get(i);
                        if (e.isAlive()) {
                            c.hurt(e, worst * 0.8 / c.might);
                            c.spray(middle(e), UP.scale(0.15), 4, 6, 0.3, 30, WHITE);
                            had[i] = e.isAlive() ? e.getHealth() : 0;
                        }
                    }
                    c.sound(Reg.HEART.get(), l.get(0).position(), 4, 1.4);
                    busy[0] = false;
                }
                if (t % 6 == 0) {
                    LivingEntity was = null;
                    for (LivingEntity e : l) {
                        if (e.isAlive()) {
                            if (was != null) {
                                c.fx(Fx.BEAM, middle(was), middle(e), 0.18, 9, 0xFF5A7A, BLOOD, 0);
                            }
                            was = e;
                        }
                    }
                }
                return alive > 0;
            });
        }),
        Power.of("leap", 6, 12, 60, c -> {
            c.p.setDeltaMovement(c.look().multiply(-0.9, 0, -0.9).add(0, 1.15, 0));
            c.p.hurtMarked = true;
            Divine.of(c.p).noFall = 120;
            c.spray(c.p.position().add(0, 1, 0), UP.scale(0.1), 6, 24, 0.6, 60, WHITE);
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, c.p.position(), 3, 1.4);
            c.later(9, () -> {
                Vec3 a = c.hand();
                List<LivingEntity> near = c.foes(c.aim(60), 18), l = near;
                if (near.isEmpty()) {
                    // nobody out there, so whoever is right in front
                    l = new ArrayList<>(c.foes(c.p.position(), 34));
                    l.removeIf(e -> e.position().subtract(c.p.position()).multiply(1, 0, 1).normalize().dot(c.ahead()) < 0.4);
                }
                for (int i = 0; i < 11; i++) {
                    LivingEntity e = l.isEmpty() ? null : l.get(i % l.size());
                    Vec3 to = e != null ? middle(e) : c.eye().add(c.look().yRot((i - 5) * 0.09f).scale(44));
                    boolean lead = i % 3 == 2;
                    c.later(i / 2, () -> {
                        c.fx(Fx.PROP, a, to, 0.9, Moves.flight(a, to, 2.6), lead ? 0xA8B4C8 : GOLD, 0, Moves.ARROW + Moves.FLY);
                        c.sound(SoundEvents.ARROW_SHOOT, a, 1.4, 1 + c.r.nextDouble() * 0.4);
                        Moves.hurl(c, a, to, e, 2.6, 1.1, w -> {
                            c.fx(Fx.BLAST, w, 1.7, 18, lead ? 7 : 6);
                            if (lead) {
                                c.hurt(w, 1.8, 15, 0.3);
                            } else {
                                c.foes(w, 1.8).forEach(x -> love(c, x, 9, 800));
                            }
                            Ruin.smash(c.level, w, 1, 2, c.look());
                        });
                    });
                }
            });
        }),
        Power.of("storm", 28, 60, 800, c -> c.sky(c.p.position(), 0.7, 380, 0xE88AA8), c -> {
            Vec3 at = c.spot(74), heart = at.add(0, 24, 0);
            c.fx(Fx.PROP, heart, new Vec3(0, 0.02, 0), 9, 290, 0xFF5A86, 0, Moves.HEART + Moves.HOLD);
            c.sound(Reg.CHOIR.get(), at, 12, 1.2);
            c.fx(Fx.RAIN, at, 32, 200, GOLD, 200, 0);
            c.act(296, t -> {
                if (t % 30 == 10 && t < 250) {
                    // it beats
                    c.sound(Reg.HEART.get(), heart, 16, 0.7);
                    c.fx(Fx.SHOCK, at, 34, 24, 0xFFB0C8, 0xFF5A86, 0);
                    c.fx(Fx.BLAST, heart, 11, 26, 6);
                    c.shake(at, 1.4, 14, 90);
                    c.hurt(at, 34, 9, 1.1);
                    Ruin.topple(c.level, at, 24, 0.2, 0.9);
                }
                if (t > 12 && t < 230 && t % 5 == 0) {
                    List<LivingEntity> l = c.foes(at, 34);
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(c.r.nextInt(l.size()));
                        boolean lead = c.r.nextInt(3) == 0;
                        c.fx(Fx.PROP, heart, middle(e), 1.7, 8, lead ? 0xA8B4C8 : GOLD, 4, Moves.ARROW + Moves.FLY);
                        c.later(8, () -> {
                            if (!lead) {
                                love(c, e, 12, 1600);
                            } else {
                                c.hurt(e, 26);
                                PowersTwo.turn(c, List.of(e), 200);
                            }
                        });
                    }
                }
                if (t == 288) {
                    // and then it breaks
                    c.fx(Fx.BLAST, heart, 26, 60, 6);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 17, 46, 6);
                    c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 7, 34, 0xFFD0E0, 0xFF5A86, 0);
                    c.fx(Fx.SHOCK, at, 54, 36, 0xFFD0E0, 0xFF5A86, 0);
                    c.fx(Fx.RIPPLE, at, 32, 38, 20);
                    c.flash(at, 1.1, 20, 130, 0xFFE0EC);
                    c.shake(at, 3.6, 44, 120);
                    c.sound(SoundEvents.GLASS_BREAK, heart, 16, 0.5);
                    c.sound(Reg.BOOM.get(), at, 16, 0.55);
                    c.hurt(at, 34, 72, 2.6);
                    Ruin.crater(c.level, at, 9, 0.6, 50, 0);
                    Ruin.topple(c.level, at, 32, 0.75, 1.4);
                }
                return true;
            });
        }) };

    // --- Nike ----------------------------------------------------------------------------------------------------------------

    static final Power[] NIKE = {
        Power.of("dash", 2, 8, 60, c -> {
            LivingEntity e = c.target(40, 3.4);
            Divine d = Divine.of(c.p);
            if (e == null) {
                Moves.dash(c, 2.4, 9, 20, 3, at -> c.spray(at, Vec3.ZERO, 13, 4, 0.4, 24, GOLD));
                return;
            }
            Vec3 a = c.p.position(), w = flat(e.position().subtract(a)), b = e.position().subtract(w.scale(1.6 + e.getBbWidth() * 0.5));
            c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 22, GOLD, 0, c.p.getId());
            c.fx(Fx.BEAM, a.add(0, 1, 0), b.add(0, 1, 0), 0.8, 9, 0xFFF4C8, 0xFFC83A, 0);
            d.noFall = 60;
            c.p.teleportTo(b.x, Cast.solid(c.level, BlockPos.containing(b)) ? b.y + 1 : b.y, b.z);
            c.fx(Fx.SLASH, middle(e), w, 4.6, 11, 0xFFF4C8, 0xFFC83A, c.r.nextInt(80) - 40);
            c.fx(Fx.BLAST, middle(e), 2.8, 18, 4);
            c.spray(middle(e), UP.scale(0.1), 6, 10, 0.4, 40, GOLD);
            c.sound(SoundEvents.PLAYER_ATTACK_CRIT, b, 3, 1.1);
            c.sound(SoundEvents.TRIDENT_RIPTIDE_1, b, 2, 1.4);
            c.hurt(e, 26);
            c.shove(e, w.scale(0.9).add(0, 0.35, 0));
            if (!e.isAlive()) {
                // win, and go again
                d.wait[0] = 0;
                d.ichor = Math.min(Divine.FULL, d.ichor + 14);
                c.mend(c.p, 6);
                c.sound(SoundEvents.PLAYER_LEVELUP, b, 1.5, 1.5);
                c.fx(Fx.SHOCK, b, 6, 14, 0xFFF4C8, 0xFFC83A, 1);
            }
        }),
        Power.of("bless", 20, 18, 460, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.PILLAR, at, new Vec3(0, 30, 0), 2, 40, 0xFFF4C8, 0xFFC83A, 0);
            c.fx(Fx.SHOCK, at, 16, 24, 0xFFF4C8, 0xFFC83A, 1);
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.3, 440, 0xFFF4C8, 0xFFC83A, c.p.getId());
            c.spray(at.add(0, 2.4, 0), UP.scale(-0.05), 8, 40, 1, 90, 0xFFE08A);
            c.sound(Reg.HORN.get(), at, 5, 1.3);
            c.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, at, 1.5, 1);
            Divine.of(c.p).rage = 440;
            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, c.p.getBoundingBox().inflate(22), x -> c.mine(x) || x instanceof net.minecraft.world.entity.player.Player)) {
                c.give(e, MobEffects.MOVEMENT_SPEED, 440, 2);
                c.give(e, MobEffects.DAMAGE_BOOST, 440, 2);
                c.give(e, MobEffects.ABSORPTION, 440, 3);
                c.mend(e, 14);
                if (e != c.p) {
                    c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 300, 0xFFF4C8, 0xFFC83A, e.getId());
                }
            }
        }),
        Power.of("plant", 17, 20, 320, c -> {
            Vec3 at = c.spot(40);
            c.fx(Fx.PROP, at.add(0, 0.2, 0), new Vec3(0, 7, 0), 3.4, 280, GOLD, 0, Moves.TROPHY + Moves.RISE);
            c.fx(Fx.CRACK, at, 5, 120, GOLD, 0, 0);
            c.fx(Fx.SHOCK, at, 16, 22, 0xFFF4C8, 0xFFC83A, 0);
            c.sound(Reg.HORN.get(), at, 6, 0.9);
            c.sound(SoundEvents.ANVIL_LAND, at, 3, 0.7);
            c.shake(at, 1.2, 16, 44);
            c.hurt(at, 5, 18, 1.2);
            c.act(280, t -> {
                Vec3 top = at.add(0, 5.6, 0);
                if (t > 16 && t % 12 == 0) {
                    List<LivingEntity> l = Moves.first(c.foes(at, 24), 3);
                    for (LivingEntity e : l) {
                        c.fx(Fx.BEAM, top, middle(e), 0.5, 7, 0xFFF4C8, 0xFFC83A, 0);
                        c.fx(Fx.BLAST, middle(e), 1.6, 16, 4);
                        c.sound(SoundEvents.TRIDENT_HIT, e.position(), 1.6, 1.4);
                        c.hurt(e, 9);
                    }
                }
                if (t % 20 == 0) {
                    c.foes(at, 24).forEach(e -> {
                        c.give(e, MobEffects.WEAKNESS, 40, 1);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                    });
                    if (c.p.position().distanceTo(at) < 24) {
                        c.mend(c.p, 2);
                    }
                }
                if (t == 278) {
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 9, 34, 4);
                    c.fx(Fx.SHOCK, at, 22, 22, 0xFFF4C8, 0xFFC83A, 0);
                    c.shake(at, 1.6, 18, 60);
                    c.sound(Reg.BOOM.get(), at, 8, 0.9);
                    c.hurt(at, 13, 32, 1.8);
                    Ruin.topple(c.level, at, 13, 0.5, 1.2);
                }
                return true;
            });
        }),
        Power.of("dash", 2, 16, 200, c -> {
            // once round the field, and nobody inside it gets out
            Vec3 mid = c.spot(36), from = c.p.position();
            double wide = 13;
            double begin = Math.atan2(from.z - mid.z, from.x - mid.x);
            int life = 40;
            Divine d = Divine.of(c.p);
            d.noFall = life + 80;
            d.ward = Math.max(d.ward, life + 10);
            c.sound(Reg.HORN.get(), mid, 6, 1.4);
            c.act(life + 26, t -> {
                if (t < life) {
                    double a = begin + (t + 1.0) / life * Math.PI * 2;
                    Vec3 g = c.ground(mid.add(Math.cos(a) * wide, 5, Math.sin(a) * wide)).add(0, 0.4, 0);
                    c.p.teleportTo(g.x, g.y, g.z);
                    c.p.fallDistance = 0;
                    c.fx(Fx.PILLAR, g, new Vec3(0, 9, 0), 0.9, life + 24 - t, 0xFFF4C8, 0xFFC83A, 0);
                    c.spray(g.add(0, 1, 0), Vec3.ZERO, 6, 3, 0.4, 40, GOLD);
                    if (t % 6 == 0) {
                        c.fx(Fx.GHOST, g, Vec3.ZERO, 1, 18, GOLD, 0, c.p.getId());
                        c.sound(SoundEvents.TRIDENT_RIPTIDE_1, g, 2, 1.2 + t * 0.015);
                    }
                    for (LivingEntity e : c.foes(g.add(0, 1, 0), 3)) {
                        c.hurt(e, 12);
                        c.shove(e, flat(mid.subtract(e.position())).scale(0.9).add(0, 0.2, 0));
                    }
                } else {
                    for (LivingEntity e : c.foes(mid, wide + 1)) {
                        c.pull(e, mid, 0.24);
                    }
                }
                if (t == life + 20) {
                    c.fx(Fx.PILLAR, mid, new Vec3(0, 46, 0), 5.5, 26, 0xFFFBE8, 0xFFC83A, 0);
                    c.fx(Fx.BLAST, mid.add(0, 2, 0), 12, 34, 4);
                    c.fx(Fx.SHOCK, mid, 24, 24, 0xFFF4C8, 0xFFC83A, 0);
                    c.flash(mid, 0.8, 12, 70, 0xFFF8DC);
                    c.shake(mid, 2.2, 22, 70);
                    c.sound(Reg.BOOM.get(), mid, 10, 0.8);
                    c.hurt(mid, wide + 2, 40, 1.4);
                    Ruin.crater(c.level, mid, 5, 0.5, 12, 0);
                    Ruin.topple(c.level, mid, 15, 0.6, 1.2);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("ascend", 50, 60, 800, c -> c.sky(c.p.position(), 0.75, 330, 0xFFE0A0), c -> {
            Vec3 at = c.spot(74), f = c.ahead().scale(-1), top = at.add(0, 30, 0);
            c.fx(Fx.WINGS, top, f, 34, 280, 0xFFF4C8, 0xFFC83A, 40);
            c.sound(Reg.HORN.get(), at, 14, 0.7);
            c.sound(Reg.CHOIR.get(), at, 12, 1.2);
            c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 5, 270, 0xFFF4C8, 0xFFC83A, 0);
            c.act(284, t -> {
                // down come the wings
                if (t >= 40 && t <= 240 && t % 40 == 20) {
                    double how = 1 + t / 240.0;
                    c.sound(SoundEvents.ENDER_DRAGON_FLAP, at, 16, 0.4);
                    c.sound(Reg.WAVE.get(), at, 14, 0.6);
                    c.later(4, () -> {
                        c.fx(Fx.SHOCK, at, 46, 26, 0xFFF4C8, 0xFFC83A, 0);
                        c.fx(Fx.RIPPLE, at, 26, 26, (int) (9 * how));
                        c.fx(Fx.BLAST, at.add(0, 2, 0), 13, 34, 2);
                        c.shake(at, 2 * how, 24, 110);
                        c.sound(Reg.BOOM.get(), at, 12, 0.6);
                        for (LivingEntity e : c.foes(at, 42)) {
                            Vec3 o = e.position().subtract(at);
                            c.hurt(e, 16 * how);
                            c.shove(e, flat(o).scale(1.9 * how * (1.1 - o.length() / 60)).add(0, 0.6, 0));
                        }
                        Ruin.topple(c.level, at, 30, 0.34, 1.7 * how);
                        Ruin.smash(c.level, at.add(0, 5, 0), 12, 0.6, UP, false);
                    });
                    for (int i = 0; i < 14; i++) {
                        c.fx(Fx.PROP, c.about(top, 26), c.ground(c.about(at, 34).add(0, 12, 0)), 2.2, 16 + c.r.nextInt(8), 0xD8D0C0, 40, Moves.FEATHER + Moves.FALL);
                    }
                }
                if (t == 276) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 90, 0), 11, 40, 0xFFFBE8, 0xFFC83A, 0);
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 21, 50, 4);
                    c.fx(Fx.SHOCK, at, 58, 38, 0xFFF4C8, 0xFFC83A, 0);
                    c.flash(at, 1.3, 22, 150, 0xFFF8DC);
                    c.shake(at, 4, 46, 130);
                    c.sound(Reg.BOOM.get(), at, 17, 0.45);
                    c.hurt(at, 34, 66, 3);
                    Ruin.crater(c.level, at, 10, 0.6, 50, 0);
                    Ruin.topple(c.level, at, 36, 0.8, 1.8);
                }
                return true;
            });
        }) };

    // --- Nemesis -------------------------------------------------------------------------------------------------------------

    static final Power[] NEMESIS = {
        Power.of("slash", 12, 8, 18, c -> {
            // the more they've hurt you, the more it hurts them
            double lost = 1 - c.p.getHealth() / c.p.getMaxHealth();
            double harm = 16 + lost * 44;
            Vec3 a = c.eye().add(0, -0.3, 0), f = c.look();
            Set<Integer> had = new HashSet<>();
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, a, 3, 0.7);
            c.act(8 + (int) (lost * 10), t -> {
                Vec3 q = a.add(f.scale(2 + t * 1.9));
                c.fx(Fx.SLASH, q, f, 3.4 + lost * 3, 9, lost > 0.5 ? 0xFFB0A0 : STEEL, lost > 0.5 ? 0xC0303A : SLATE, t % 2 == 0 ? 62 : -62);
                for (LivingEntity e : c.foes(q, 2.8 + lost * 2.4)) {
                    if (had.add(e.getId())) {
                        c.hurt(e, harm);
                        c.fx(Fx.BLAST, middle(e), 2, 16, 9);
                        c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 2, 0.7);
                        c.shove(e, f.scale(0.6).add(0, 0.25, 0));
                    }
                }
                Ruin.smash(c.level, q, 2 + lost, 2 + lost * 6, f, false);
                return true;
            });
        }),
        Power.of("fan", 6, 16, 340, c -> {
            Net.clip(c.p, "guard", 26);
            Vec3 at = c.p.position();
            Divine.of(c.p).mirror = 170;
            c.fx(Fx.DOME, at, Vec3.ZERO, 2.4, 170, STEEL, SLATE, c.p.getId());
            c.fx(Fx.SHOCK, at, 9, 18, STEEL, SLATE, 1);
            c.sound(SoundEvents.GLASS_PLACE, at, 3, 0.5);
            c.sound(SoundEvents.BEACON_ACTIVATE, at, 2, 1.7);
        }),
        Power.of("scoop", 13, 14, 90, c -> {
            Vec3 f = c.ahead(), a = c.ground(c.p.position().add(f.scale(3)).add(0, 3, 0)), b = a.add(f.scale(48));
            int life = 44;
            double size = 7;
            c.fx(Fx.PROP, a, b, size, life, 0xDCE6F4, 8, Moves.WHEEL + Moves.ROLL);
            c.sound(Reg.QUAKE.get(), a, 5, 1.2);
            Set<Integer> had = new HashSet<>();
            c.act(life, t -> {
                Vec3 q = c.ground(a.add(f.scale(48.0 * (t + 1) / life)).add(0, 4, 0));
                for (LivingEntity e : c.foes(q.add(0, 2, 0), 3.6)) {
                    if (had.add(e.getId())) {
                        c.hurt(e, 34);
                        c.shove(e, f.scale(0.8).add(c.side().scale(c.r.nextBoolean() ? 0.7 : -0.7)).add(0, 0.6, 0));
                    }
                }
                Ruin.smash(c.level, q.add(0, 2.6, 0), 3.2, 6, f, false);
                if (t % 3 == 0) {
                    c.fx(Fx.CRACK, q, 2.6, 90, STEEL, 0, 0);
                    c.sound(SoundEvents.ANVIL_LAND, q, 2, 0.5);
                    c.shake(q, 0.8, 7, 34);
                    Ruin.crater(c.level, q, 1.5, 0.7, 6, 0);
                }
                if (t == life - 1) {
                    c.fx(Fx.BLAST, q.add(0, 2, 0), 7, 34, 2);
                    c.fx(Fx.SHOCK, q, 14, 18, STEEL, SLATE, 0);
                    c.sound(Reg.BOOM.get(), q, 7, 0.9);
                    c.hurt(q, 7, 26, 1.6);
                    Ruin.topple(c.level, q, 11, 0.6, 1.2);
                }
                return true;
            });
        }),
        Power.of("point", 9, 12, 90, c -> {
            // whoever hurt you last, wherever they've got to
            LivingEntity by = c.p.getLastHurtByMob(), e = by != null && c.foe(by) && by.distanceTo(c.p) < 90 ? by : c.target(64, 4);
            if (e == null) {
                c.fx(Fx.BLAST, c.hand(), 1.2, 14, 9);
                return;
            }
            Vec3 at = c.p.position().add(c.ahead().scale(3.4));
            c.fx(Fx.CHAINS, e.position(), Vec3.ZERO, 1, 70, STEEL, SLATE, e.getId());
            c.fx(Fx.BEAM, c.hand(), middle(e), 0.5, 14, STEEL, SLATE, 0);
            c.sound(Reg.CHAINS.get(), e.position(), 5, 0.8);
            c.sound(Reg.CHAINS.get(), at, 4, 1.1);
            c.later(8, () -> {
                if (!e.isAlive()) {
                    return;
                }
                if (!(e instanceof Titan)) {
                    c.fx(Fx.BLAST, middle(e), 2, 18, 9);
                    Vec3 g = c.ground(at.add(0, 1, 0));
                    e.teleportTo(g.x, g.y + 0.1, g.z);
                }
                Moves.root(c, e, 70);
                c.give(e, MobEffects.WEAKNESS, 120, 3);
                c.give(e, MobEffects.GLOWING, 120, 0);
                c.hurt(e, 24);
                c.fx(Fx.SHOCK, e.position(), 7, 14, STEEL, SLATE, 0);
                c.fx(Fx.CHAINS, e.position(), Vec3.ZERO, 1, 64, STEEL, SLATE, e.getId());
                c.sound(SoundEvents.ANVIL_LAND, at, 2, 0.6);
            });
        }),
        Power.of("judge", 33, 60, 820, c -> c.sky(c.p.position(), 0.85, 330, 0x5A6478), c -> {
            Vec3 at = c.spot(74);
            double wide = 38;
            c.fx(Fx.SCALES, at.add(0, 38, 0), 20, 260, STEEL, SLATE, 110);
            c.sound(SoundEvents.BELL_BLOCK, at, 16, 0.5);
            c.sound(Reg.CHOIR.get(), at, 12, 0.7);
            c.fx(Fx.SHOCK, at, wide, 40, STEEL, SLATE, 1);
            c.act(256, t -> {
                if (t % 20 == 0 && t < 180) {
                    c.sound(SoundEvents.BELL_BLOCK, at, 12, 0.5 + t * 0.002);
                    c.foes(at, wide).forEach(e -> {
                        c.give(e, MobEffects.GLOWING, 40, 0);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 4);
                        c.give(e, MobEffects.WEAKNESS, 40, 3);
                    });
                }
                if (t >= 112 && t < 210 && t % 3 == 0) {
                    // everyone gets what they weigh
                    List<LivingEntity> l = c.foes(at, wide);
                    boolean one = !l.isEmpty() && c.r.nextInt(4) > 0;
                    LivingEntity e = one ? l.get(c.r.nextInt(l.size())) : null;
                    Vec3 q = one ? e.position() : c.ground(c.about(at, wide * 0.9).add(0, 26, 0));
                    c.fx(Fx.PROP, q.add(0, 34, 0), q.add(0, 1.6, 0), 4.6, 7, STEEL, 36, Moves.SWORD + Moves.FALL);
                    c.later(7, () -> {
                        if (one && e.isAlive()) {
                            c.hurt(e, e instanceof Titan ? 40 : 14 + e.getHealth() * 0.55 / c.might);
                        }
                        c.hurt(q, 3.4, 12, 0.6);
                        c.fx(Fx.BLAST, q.add(0, 0.6, 0), 3.6, 24, 9);
                        c.fx(Fx.SHOCK, q, 7, 14, STEEL, SLATE, 0);
                        c.fx(Fx.CRACK, q, 3.4, 90, STEEL, 0, 0);
                        c.sound(SoundEvents.ANVIL_LAND, q, 4, 0.6);
                        c.shake(q, 0.8, 9, 44);
                        Ruin.crater(c.level, q, 1.8, 0.8, 9, 0);
                        Ruin.topple(c.level, q, 6, 0.55, 0.8);
                    });
                }
                if (t == 236) {
                    c.fx(Fx.PROP, at.add(0, 90, 0), at.add(0, 8, 0), 24, 14, STEEL, 40, Moves.SWORD + Moves.FALL);
                }
                if (t == 250) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 70, 0), 7, 34, STEEL, SLATE, 0);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 20, 50, 9);
                    c.fx(Fx.SHOCK, at, 52, 36, STEEL, SLATE, 0);
                    c.fx(Fx.RIPPLE, at, 32, 38, 22);
                    c.fx(Fx.CRACK, at, 22, 240, STEEL, 0, 0);
                    c.flash(at, 1.2, 20, 140, 0xF4F8FF);
                    c.shake(at, 4, 46, 130);
                    c.sound(Reg.BOOM.get(), at, 17, 0.45);
                    c.hurt(at, 32, 70, 2.6);
                    Ruin.crater(c.level, at, 11, 0.7, 50, 0);
                    Ruin.topple(c.level, at, 36, 0.75, 1.5);
                }
                return true;
            });
        }) };

    // --- Eris ----------------------------------------------------------------------------------------------------------------

    /** It starts small. Each of them sets off two more. */
    private static void row(Cast c, Vec3 at, double way, int left, double size) {
        int[] kinds = { 0, 4, 6, 7, 0, 4 };
        int k = kinds[c.r.nextInt(kinds.length)];
        c.fx(Fx.BLAST, at.add(0, 0.8, 0), size, 24, k);
        c.fx(Fx.SHOCK, at, size * 1.8, 12, STRIFE, WINE, 0);
        c.sound(SoundEvents.GENERIC_EXPLODE, at, 2 + size * 0.3, 1.6 - size * 0.12);
        c.shake(at, 0.3 + size * 0.14, 9, 34);
        c.hurt(at.add(0, 1, 0), size, 7 + size * 2.4, 0.7);
        Ruin.crater(c.level, at, size * 0.55, 0.7, 6 + size, k == 0 ? 1 : 0);
        Ruin.topple(c.level, at, size * 1.7, 0.4, 0.8);
        if (left > 0) {
            for (int s = -1; s <= 1; s += 2) {
                double a = way + s * (0.45 + c.r.nextDouble() * 0.35);
                Vec3 to = c.ground(at.add(Math.cos(a) * (size + 2.4), 4, Math.sin(a) * (size + 2.4)));
                c.later(5, () -> row(c, to, a, left - 1, size * 1.13));
            }
        }
    }

    static final Power[] ERIS = {
        Power.of("hurl", 16, 12, 60, c -> {
            Vec3 a = c.hand(), to = c.spot(60).add(0, 0.6, 0);
            int life = Moves.flight(a, to, 1.5);
            c.fx(Fx.PROP, a, to, 1.1, life, STRIFE, 96, Moves.APPLE + Moves.SPIN);
            c.sound(SoundEvents.SNOWBALL_THROW, a, 2, 0.7);
            c.later(life, () -> {
                c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), to, 4, 0.7);
                c.fx(Fx.SHOCK, to, 20, 30, STRIFE, WINE, 1);
                c.fx(Fx.AURA, to, Vec3.ZERO, 1, 1);
                List<LivingEntity> l = Moves.first(c.foes(to, 22), 26);
                PowersTwo.turn(c, l, 130);
                c.act(98, t -> {
                    if (t % 10 == 0) {
                        // everyone wants it
                        c.spray(to.add(0, 0.6, 0), UP.scale(0.12), 13, 6, 0.4, 30, STRIFE);
                        for (LivingEntity e : c.foes(to, 22)) {
                            c.pull(e, to, 0.3);
                            if (e.position().distanceTo(to) < 3.5) {
                                c.hurt(e, 5);
                            }
                        }
                        c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), to, 2, 0.7 + t * 0.008);
                    }
                    if (t == 94) {
                        c.fx(Fx.BLAST, to.add(0, 1, 0), 9, 36, 4);
                        c.fx(Fx.BLAST, to.add(0, 1, 0), 6, 30, 0);
                        c.fx(Fx.SHOCK, to, 18, 20, STRIFE, WINE, 0);
                        c.shake(to, 1.8, 18, 60);
                        c.sound(Reg.BOOM.get(), to, 8, 0.9);
                        c.hurt(to, 9, 36, 1.8);
                        Ruin.crater(c.level, to, 4, 0.7, 14, 1);
                        Ruin.topple(c.level, to, 12, 0.6, 1.2);
                    }
                    return true;
                });
            });
        }),
        Power.of("clap", 15, 14, 90, c -> {
            // bang their heads together
            List<LivingEntity> l = Moves.first(c.foes(c.aim(36), 18), 12);
            c.sound(SoundEvents.WITCH_CELEBRATE, c.p.position(), 2, 0.8);
            for (int i = 0; i + 1 < l.size(); i += 2) {
                LivingEntity x = l.get(i), y = l.get(i + 1);
                c.fx(Fx.BEAM, middle(x), middle(y), 0.35, 14, STRIFE, WINE, 0);
                c.act(26, t -> {
                    if (!x.isAlive() || !y.isAlive()) {
                        return false;
                    }
                    Vec3 d = y.position().subtract(x.position());
                    if (t < 5) {
                        c.shove(x, new Vec3(0, 0.12, 0));
                        c.shove(y, new Vec3(0, 0.12, 0));
                    } else if (d.length() < 2.2 + x.getBbWidth() * 0.5 + y.getBbWidth() * 0.5 || t == 25) {
                        Vec3 m = middle(x).lerp(middle(y), 0.5);
                        c.fx(Fx.BLAST, m, 3.6, 22, 4);
                        c.fx(Fx.SHOCK, c.ground(m), 7, 14, STRIFE, WINE, 0);
                        c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, m, 4, 0.5);
                        c.shake(m, 0.7, 8, 34);
                        c.hurt(x, 24);
                        c.hurt(y, 24);
                        c.shove(x, d.normalize().scale(-0.7).add(0, 0.4, 0));
                        c.shove(y, d.normalize().scale(0.7).add(0, 0.4, 0));
                        PowersTwo.turn(c, List.of(x, y), 120);
                        return false;
                    } else {
                        for (LivingEntity e : List.of(x, y)) {
                            if (!(e instanceof Titan)) {
                                e.setDeltaMovement(d.normalize().scale(e == x ? 0.95 : -0.95).add(0, 0.05, 0));
                                e.hurtMarked = true;
                            }
                        }
                    }
                    return true;
                });
            }
            if (l.size() % 2 == 1) {
                LivingEntity e = l.get(l.size() - 1);
                c.hurt(e, 20);
                c.shove(e, UP.scale(0.9));
                c.fx(Fx.BLAST, middle(e), 3, 20, 4);
            }
        }),
        Power.of("scoop", 13, 18, 140, c -> {
            Vec3 f = c.ahead(), at = c.ground(c.p.position().add(f.scale(5)).add(0, 3, 0));
            row(c, at, Math.atan2(f.z, f.x), 5, 1.7);
        }),
        Power.of("fan", 6, 10, 70, c -> {
            LivingEntity e = c.target(60, 3);
            Vec3 a = c.p.position();
            Vec3 b = e != null && !(e instanceof Titan) ? e.position() : c.ground(c.wall(44).subtract(c.look().scale(1.2)));
            Divine.of(c.p).noFall = 70;
            c.fx(Fx.BLAST, a.add(0, 1, 0), 2.4, 22, 7);
            c.fx(Fx.BLAST, b.add(0, 0.2, 0), 1.3, 16, 7);
            c.p.teleportTo(b.x, b.y, b.z);
            c.p.fallDistance = 0;
            if (e != null && !(e instanceof Titan)) {
                e.teleportTo(a.x, a.y, a.z);
            }
            c.sound(SoundEvents.CHORUS_FRUIT_TELEPORT, b, 2, 1.2);
            c.sound(SoundEvents.WITCH_CELEBRATE, a, 2, 1.2);
            // and what's waiting for them where you were
            c.fx(Fx.PROP, a.add(0, 0.7, 0), new Vec3(0, 0.02, 0), 1.6, 24, STRIFE, 0, Moves.APPLE + Moves.HOLD);
            c.later(22, () -> {
                c.fx(Fx.BLAST, a.add(0, 1, 0), 7.5, 32, 0);
                c.fx(Fx.BLAST, a.add(0, 1, 0), 5, 26, 4);
                c.fx(Fx.SHOCK, a, 14, 18, STRIFE, WINE, 0);
                c.shake(a, 1.5, 16, 50);
                c.sound(Reg.BOOM.get(), a, 7, 1);
                c.hurt(a, 7.5, 38, 1.6);
                Ruin.crater(c.level, a, 3.6, 0.8, 12, 1);
                Ruin.topple(c.level, a, 9, 0.5, 1.1);
            });
        }),
        Power.of("whirl", 12, 60, 800, c -> c.sky(c.p.position(), 0.85, 360, 0x4A1E3A), c -> {
            Vec3 at = c.spot(74);
            double wide = 36;
            c.sound(SoundEvents.WITCH_CELEBRATE, at, 14, 0.5);
            c.sound(Reg.HORN.get(), at, 12, 1.5);
            c.fx(Fx.VORTEX, at, new Vec3(0, 30, 0), 28, 280, STRIFE, WINE, 4);
            c.act(300, t -> {
                if (t % 60 == 0 && t < 250) {
                    PowersTwo.turn(c, Moves.first(c.foes(at, wide), 40), 70);
                }
                if (t > 8 && t < 256 && t % 9 == 0) {
                    Vec3 q = c.ground(c.about(at, wide).add(0, 26, 0));
                    double size = 1.6 + c.r.nextDouble() * 2.6;
                    c.fx(Fx.PROP, q.add(c.r.nextGaussian() * 9, 46, c.r.nextGaussian() * 9), q.add(0, size * 0.4, 0), size, 16, STRIFE, 0, Moves.APPLE + Moves.FALL);
                    c.later(16, () -> row(c, q, c.r.nextDouble() * 6.28, size > 2.8 ? 2 : 1, size * 1.5));
                }
                if (t % 23 == 11 && Ruin.allowed(c.level)) {
                    // things go up that ought to stay down
                    Vec3 q = c.ground(c.about(at, wide * 0.8).add(0, 26, 0));
                    Ruin.topple(c.level, q.add(0, 2, 0), 7, 0.5, 2.4);
                    c.fx(Fx.PILLAR, q, new Vec3(0, 20, 0), 2.4, 20, STRIFE, WINE, 0);
                    c.foes(q, 7).forEach(e -> c.shove(e, UP.scale(1.7)));
                }
                if (t == 254) {
                    c.fx(Fx.PROP, at.add(0, 110, 0), at.add(0, 6, 0), 17, 38, STRIFE, 0, Moves.APPLE + Moves.FALL);
                    c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), at, 16, 0.5);
                }
                if (t == 292) {
                    for (int i = 0; i < 6; i++) {
                        row(c, c.ground(at.add(Math.cos(i * 1.047) * 9, 9, Math.sin(i * 1.047) * 9)), i * 1.047, 2, 3.4);
                    }
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 24, 56, 4);
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 15, 46, 0);
                    c.fx(Fx.SHOCK, at, 58, 38, STRIFE, WINE, 0);
                    c.fx(Fx.RIPPLE, at, 34, 40, 22);
                    c.flash(at, 1.2, 22, 140, 0xFFE9A0);
                    c.shake(at, 4, 50, 130);
                    c.sound(Reg.BOOM.get(), at, 18, 0.45);
                    c.hurt(at, 32, 76, 3);
                    Ruin.crater(c.level, at, 12, 0.7, 50, 1);
                    Ruin.topple(c.level, at, 36, 0.8, 1.8);
                }
                return true;
            });
        }) };

    private PowersSix() {
    }
}
