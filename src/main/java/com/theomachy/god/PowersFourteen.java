package com.theomachy.god;

import com.theomachy.Conf;
import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import com.theomachy.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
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

/** Mnemosyne, Eos, Plutus, and Kratos with his sister Bia. */
public final class PowersFourteen {
    private static final int GLASS = 0xE4ECFF, MIND = 0x5A78B0, ROSE = 0xFFB0B8, DAWN = 0xFFE2C4, CORAL = 0xF0889A, GOLD = 0xFFD84A, RICH = 0xFFEFA0, FORCE = 0xFFC4A0, BRONZE = 0x7A5248, STONE = 0xD8CCB8, WHITE = 0xFFFFFF;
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

    // --- Mnemosyne -----------------------------------------------------------------------------------------------------------

    private static void shards(Cast c) {
        List<LivingEntity> l = Moves.first(c.foes(c.aim(46), 10), 6);
        Vec3 h = c.hand();
        c.sound(SoundEvents.GLASS_BREAK, h, 3, 1.4);
        for (int i = 0; i < 6; i++) {
            int k = i;
            c.later(i * 2, () -> {
                LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                Vec3 a = c.hand().add(turned(c.look(), 90).scale((k - 2.5) * 0.35)), to = e != null ? middle(e) : c.aim(46).add(c.r.nextGaussian() * 1.5, 0, c.r.nextGaussian() * 1.5);
                c.fx(Fx.PROP, a, to, 0.9, Moves.flight(a, to, 2.4), GLASS, 0, Moves.SHARD + Moves.FLY);
                Moves.hurl(c, a, to, e, 2.4, 0.6, w -> {
                    c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, w, 3, 1.2);
                    c.spray(w, Vec3.ZERO, 13, 8, 0.4, 24, GLASS);
                    for (LivingEntity o : Moves.first(c.foes(w, 1.6), 1)) {
                        c.hurt(o, 9);
                        // and every time they think of it
                        for (int n = 1; n <= 3; n++) {
                            c.later(n * 24, () -> {
                                if (o.isAlive()) {
                                    c.fx(Fx.GHOST, o.position(), Vec3.ZERO, 1, 18, GLASS, 0, o.getId());
                                    c.spray(middle(o), Vec3.ZERO, 13, 6, 0.4, 20, GLASS);
                                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, o.position(), 2, 0.7);
                                    c.hurt(o, 6);
                                }
                            });
                        }
                    }
                });
            });
        }
    }

    private static void forget(Cast c) {
        Vec3 at = c.p.position();
        List<LivingEntity> l = Moves.first(c.foes(at, 24), 24);
        Divine d = Divine.of(c.p);
        c.fx(Fx.SHOCK, at, 24, 26, GLASS, MIND, 1);
        c.fx(Fx.MIRRORS, at, Vec3.ZERO, 3.4, 60, GLASS, 0, 7);
        c.sound(Reg.CHOIR.get(), at, 4, 1.3);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 5, 0.5);
        for (LivingEntity e : l) {
            c.fx(Fx.THREAD, middle(e), Vec3.ZERO, 0.05, 44, GLASS, c.p.getId(), e.getId());
            c.fx(Fx.ORB, middle(e).add(0, 0.6, 0), at.add(0, 1.4, 0), 0.6, 30, GLASS, 13, 0);
            if (e instanceof Titan || !(e instanceof Mob)) {
                c.give(e, MobEffects.WEAKNESS, 200, 2);
                c.hurt(e, 14);
                continue;
            }
            // who it was after, what it came here for, and how its legs work
            Minds.lose(c, e, 240);
            Moves.root(c, e, 50);
            c.hurt(e, 10);
            Minds.lose(c, e, 240);
        }
        if (!l.isEmpty()) {
            // what they've lost she's got: everything else is ready sooner
            for (int i = 0; i < 5; i++) {
                if (i != 1) {
                    d.wait[i] = Math.max(0, d.wait[i] - l.size() * 50);
                }
            }
            d.ichor = Math.min(Divine.FULL, d.ichor + l.size() * 3);
        }
    }

    private static void byHeart(Cast c) {
        Divine d = Divine.of(c.p);
        God g = d.learned;
        int s = d.knack;
        if (g == null) {
            // nothing of your own to remember yet: something of somebody's, then
            do {
                g = God.ALL[c.r.nextInt(God.ALL.length)];
            } while (g == God.MNEMOSYNE);
            s = c.r.nextInt(4);
        }
        Power w = Powers.of(g)[s];
        c.p.displayClientMessage(Component.translatable("theomachy.recalled", g.title(), g.power(s)), true);
        c.fx(Fx.MIRRORS, c.p.position(), Vec3.ZERO, 2.4, 34, g.light, c.p.getId(), 6);
        c.fx(Fx.PILLAR, c.p.position(), new Vec3(0, 16, 0), 1, 24, g.light, g.main, 0);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, c.p.position(), 4, 1.2);
        if (s == 4) {
            // the great ones take longer to come back
            d.wait[2] = Math.max(d.wait[2], (int) (w.again() * 0.9 * Conf.WAIT.get()));
        }
        d.busy = Math.max(d.busy, w.strike() + 3);
        Cast as = new Cast(c.p, g);
        Net.clip(c.p, w.clip());
        if (w.begin() != null) {
            w.begin().go(as);
        }
        c.later(w.strike(), () -> {
            if (c.p.isAlive() && d.god() == God.MNEMOSYNE) {
                w.use().go(new Cast(c.p, as.god));
            }
        });
    }

    // battles she was at: whose power it was, and which
    private static final Object[][] WARS = { { God.POSEIDON, 1 }, { God.TYPHON, 2 }, { God.ARES, 1 }, { God.BOREAS, 3 }, { God.HEPHAESTUS, 1 }, { God.OURANOS, 0 }, { God.KRONOS, 2 }, { God.ATLAS, 2 }, { God.OCEANUS, 1 }, { God.ZEUS, 1 }, { God.HERACLES, 2 } };
    private static final Object[][] ENDS = { { God.ZEUS, 4 }, { God.APOLLO, 4 }, { God.ARTEMIS, 4 }, { God.HEPHAESTUS, 4 }, { God.POSEIDON, 4 } };

    private static void wars(Cast c) {
        List<Object[]> l = new ArrayList<>(List.of(WARS));
        c.sound(Reg.CHOIR.get(), c.p.position(), 12, 0.6);
        c.fx(Fx.MIRRORS, c.p.position(), Vec3.ZERO, 7, 190, GLASS, c.p.getId(), 12);
        for (int i = 0; i < 6; i++) {
            Object[] o = i == 5 ? ENDS[c.r.nextInt(ENDS.length)] : l.remove(c.r.nextInt(l.size()));
            God g = (God) o[0];
            int s = (Integer) o[1], n = i;
            c.later(i * 34, () -> {
                Vec3 at = c.p.position();
                c.p.displayClientMessage(Component.translatable("theomachy.recalled", g.title(), g.power(s)), true);
                c.fx(Fx.GHOST, at.add(turned(new Vec3(3, 0, 0), n * 60)), Vec3.ZERO, 1, 40, g.light, 0, c.p.getId());
                c.fx(Fx.PILLAR, at, new Vec3(0, 30, 0), 1.6, 26, g.light, g.main, 0);
                c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 6, 0.6 + n * 0.12);
                Cast as = new Cast(c.p, g);
                Power w = Powers.of(g)[s];
                if (s == 4 && w.begin() != null) {
                    w.begin().go(as);
                }
                Net.clip(c.p, w.clip());
                c.later(Math.min(14, w.strike()), () -> w.use().go(new Cast(c.p, g)));
            });
        }
    }

    static final Power[] MNEMOSYNE = {
        Power.of("fan", 12, 9, 30, PowersFourteen::shards),
        Power.of("recall", 16, 16, 240, PowersFourteen::forget),
        Power.of("recall", 16, 16, 90, PowersFourteen::byHeart),
        Power.of("bless", 20, 20, 560, c -> {
            Divine d = Divine.of(c.p);
            d.echo = 360;
            Vec3 at = c.p.position();
            c.fx(Fx.MIRRORS, at, Vec3.ZERO, 2, 360, GLASS, c.p.getId(), 5);
            c.fx(Fx.SHOCK, at, 10, 20, GLASS, MIND, 1);
            c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 4, 0.8);
            c.p.displayClientMessage(Component.translatable("theomachy.echo"), true);
        }),
        Power.of("ascend", 50, 60, 900, c -> c.sky(c.p.position(), 0.6, 300, 0x26304E), PowersFourteen::wars) };

    // --- Eos -----------------------------------------------------------------------------------------------------------------

    /** Whoever can't stand the daylight. */
    private static boolean dark(LivingEntity e) {
        return e.getMobType() == MobType.UNDEAD || e instanceof net.minecraft.world.entity.monster.EnderMan;
    }

    private static void fingers(Cast c) {
        double far = 38;
        int life = 44;
        c.fx(Fx.FINGERS, c.hand(), c.look(), far, life, ROSE, CORAL, c.p.getId());
        c.sound(SoundEvents.BEACON_ACTIVATE, c.p.position(), 3, 1.7);
        c.act(life, t -> {
            if (t % 5 != 2) {
                return true;
            }
            Vec3 h = c.hand(), d = c.look();
            Map<LivingEntity, Integer> hit = new HashMap<>();
            for (int k = -2; k <= 2; k++) {
                Vec3 f = turned(d, k * 8.0);
                for (double s = 1; s < far; s += 1.5) {
                    for (LivingEntity e : c.foes(h.add(f.scale(s)), 1.0 + s * 0.015)) {
                        hit.put(e, k);
                    }
                }
                if (t % 10 == 2) {
                    Vec3 g = c.ground(h.add(f.scale(6 + c.r.nextDouble() * (far - 10))));
                    Ruin.bloom(c.level, g, 2.5, 0.35);
                }
            }
            hit.forEach((e, k) -> {
                c.hurt(e, dark(e) ? 13 : 7);
                c.give(e, MobEffects.GLOWING, 60, 0);
                c.spray(middle(e), UP.scale(0.06), 13, 5, 0.3, 22, ROSE);
                if (dark(e)) {
                    e.setSecondsOnFire(4);
                }
            });
            return c.p.isAlive();
        });
    }

    private static void dew(Cast c) {
        Vec3 at = c.spot(44);
        double wide = 13;
        int life = 74;
        c.fx(Fx.DEW, at, wide, life, DAWN, ROSE, 90);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 5, 1.6);
        c.sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, at, 5, 1.2);
        Set<LivingEntity> wet = new HashSet<>();
        c.act(life + 1, t -> {
            if (t % 6 == 0 && t < life) {
                for (LivingEntity e : c.foes(at.add(0, 1, 0), wide)) {
                    if (wet.add(e)) {
                        c.sound(SoundEvents.AXOLOTL_SPLASH, e.position(), 1.4, 1.5);
                    }
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                    c.spray(middle(e), new Vec3(0, -0.02, 0), 2, 4, 0.35, 26, DAWN);
                }
                Ruin.rain(c.level, at, wide);
            }
            if (t == life) {
                // the sun comes over the edge, and every drop is a glass
                c.flash(at, 0.7, 14, 50, DAWN);
                c.fx(Fx.SHOCK, at, wide + 6, 20, DAWN, CORAL, 1);
                c.sound(SoundEvents.GLASS_BREAK, at, 5, 1.7);
                c.sound(SoundEvents.FIRECHARGE_USE, at, 5, 1.4);
                Vec3 sun = at.add(26, 34, 10);
                int n = 0;
                for (LivingEntity e : wet) {
                    if (!e.isAlive() || e.position().distanceTo(at) > wide + 8) {
                        continue;
                    }
                    if (n++ < 14) {
                        c.fx(Fx.BEAM, sun, middle(e), 0.5, 12, DAWN, ROSE, 0);
                        c.fx(Fx.BLAST, middle(e), 2.6, 22, 4);
                    }
                    c.hurt(e, dark(e) ? 56 : 34);
                    c.give(e, MobEffects.BLINDNESS, 80, 0);
                    e.setSecondsOnFire(dark(e) ? 8 : 3);
                }
                Ruin.bloom(c.level, at, wide, 0.8);
                c.mend(c.p, 8);
            }
            return true;
        });
    }

    private static void gates(Cast c) {
        // behind her, so that it all comes past
        Vec3 f = c.ahead(), at = c.ground(c.p.position().subtract(f.scale(3)).add(0, 2, 0));
        double high = 9;
        int open = 22, life = 140;
        c.fx(Fx.GATES, at, f, high, life, DAWN, ROSE, open);
        c.sound(Reg.GATE.get(), at, 6, 1.2);
        c.sound(Reg.CHOIR.get(), at, 5, 1.4);
        c.shake(at, 0.8, 24, 40);
        c.act(life - 12, t -> {
            if (t == open) {
                c.flash(at, 0.5, 12, 40, DAWN);
                c.sound(Reg.BOOM.get(), at, 4, 1.7);
            }
            if (t < open) {
                return true;
            }
            double far = Math.min(46, (t - open) * 3 + 4);
            if (t % 2 == 0) {
                Vec3 from = at.add(0, 2, 0).subtract(f.scale(4));
                for (LivingEntity e : c.foes(at.add(f.scale(far * 0.5)), far * 0.62 + 4)) {
                    Vec3 d = middle(e).subtract(from), w = d.multiply(1, 0, 1);
                    double k = w.dot(f);
                    if (k < 3 || w.length() > far + 4 || w.subtract(f.scale(k)).length() > 5.5 + k * 0.42 || d.y > high + 3) {
                        continue;
                    }
                    // nobody can walk into it
                    if (e instanceof Mob m && !(e instanceof Titan)) {
                        Minds.steer(m, f, 0.30);
                    }
                    if (t % 6 == 0) {
                        c.hurt(e, dark(e) ? 14 : 6);
                        c.shove(e, f.scale(0.30).add(0, 0.05, 0));
                        if (dark(e)) {
                            e.setSecondsOnFire(5);
                        }
                    }
                }
            }
            if (t % 9 == 0) {
                // whatever the light falls on wakes up
                Vec3 q = c.ground(at.add(turned(f, c.r.nextGaussian() * 9).scale(4 + c.r.nextDouble() * far)).add(0, 8, 0));
                Ruin.bloom(c.level, q, 4, 0.5);
                Ruin.parch(c.level, q, 3, 0.05);
            }
            if (t % 20 == 0) {
                c.mend(c.p, 3);
            }
            return true;
        });
    }

    private static void newDay(Cast c) {
        Vec3 f = c.ahead(), s = c.side(), from = c.ground(c.p.position().subtract(f.scale(26)).add(0, 14, 0));
        double far = 124, wide = 46;
        int life = 150;
        long now = c.level.getDayTime(), day = Math.floorMod(now, 24000L), left = (day > 1000 ? 25000 : 1000) - day;
        c.fx(Fx.DAWN, from, f.scale(far), wide, life, DAWN, 30, 0);
        c.sound(Reg.CHOIR.get(), c.p.position(), 14, 1.0);
        c.sound(SoundEvents.HORSE_GALLOP, c.p.position(), 8, 0.8);
        c.level.setWeatherParameters(12000, 0, false, false);
        Set<LivingEntity> had = new HashSet<>();
        c.act(life, t -> {
            c.level.setDayTime(now + left * (t + 1) / life);
            Vec3 on = from.add(f.scale(far * t / life));
            if (t % 2 == 0) {
                for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(on, on).inflate(wide + 4, 34, wide + 4), c::foe)) {
                    Vec3 d = e.position().subtract(from);
                    double k = d.dot(f) - far * t / life;
                    if (k > 2.5 || k < -7 || Math.abs(d.dot(s)) > wide || !had.add(e)) {
                        continue;
                    }
                    // there's no dark left to be in
                    c.hurt(e, dark(e) ? 130 : 72);
                    c.shove(e, f.scale(0.9).add(0, 0.7, 0));
                    c.give(e, MobEffects.BLINDNESS, 100, 0);
                    e.setSecondsOnFire(dark(e) ? 12 : 4);
                    c.fx(Fx.BLAST, middle(e), 3, 26, 4);
                    c.sound(SoundEvents.FIRECHARGE_USE, e.position(), 2, 1.4);
                }
            }
            if (t % 3 == 0) {
                // behind it everything is new
                for (int i = 0; i < 2; i++) {
                    Vec3 q = c.ground(on.subtract(f.scale(4 + c.r.nextDouble() * 8)).add(s.scale((c.r.nextDouble() * 2 - 1) * wide * 0.8)).add(0, 20, 0));
                    Ruin.bloom(c.level, q, 6, 0.6);
                    Ruin.rain(c.level, q, 6);
                }
            }
            if (t == 32) {
                // and so are you
                c.p.setHealth(c.p.getMaxHealth());
                c.p.removeAllEffects();
                c.fx(Fx.PILLAR, c.p.position(), new Vec3(0, 30, 0), 2, 30, DAWN, ROSE, 0);
            }
            if (t % 24 == 0) {
                c.shake(on, 0.6, 24, 70);
                c.sound(SoundEvents.HORSE_GALLOP, on, 10, 0.7);
            }
            return true;
        });
    }

    static final Power[] EOS = {
        Power.of("point", 9, 9, 40, PowersFourteen::fingers),
        Power.of("raise", 22, 14, 150, PowersFourteen::dew),
        Power.of("fury", 19, 16, 220, c -> {
            // the bird that's always up before her
            Vec3 at = c.p.position().add(0, 1, 0);
            c.sound(Reg.CROW.get(), at, 12, 1);
            for (int i = 0; i < 3; i++) {
                int k = i;
                c.later(i * 7, () -> {
                    for (int j = -1; j <= 1; j++) {
                        c.fx(Fx.SONIC, at, turned(c.look(), j * 34).scale(26), 3.4, 18, DAWN, ROSE, 0);
                    }
                    c.fx(Fx.SHOCK, at, 18 + k * 12, 22, DAWN, CORAL, 1);
                });
            }
            for (LivingEntity e : c.foes(at, 50)) {
                c.later((int) (e.position().distanceTo(at) * 0.4), () -> {
                    if (!e.isAlive()) {
                        return;
                    }
                    Moves.rouse(e);
                    if (dark(e)) {
                        // they should have been back by now
                        c.fx(Fx.PILLAR, e.position(), new Vec3(0, 12, 0), 0.8, 22, DAWN, ROSE, 0);
                        c.fx(Fx.BLAST, middle(e), 2.2, 22, 4);
                        c.hurt(e, 74);
                        e.setSecondsOnFire(8);
                    } else {
                        c.hurt(e, 12);
                        c.shove(e, flat(e.position().subtract(at)).scale(0.7).add(0, 0.25, 0));
                        c.later(6, () -> {
                            if (e.isAlive() && PowersNine.light(e) && e instanceof Mob) {
                                Moves.still(c, e, 40);
                            }
                        });
                    }
                });
            }
        }),
        Power.of("fan", 12, 18, 260, PowersFourteen::gates),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.55, 230, 0xF0A0A0), PowersFourteen::newDay) };

    // --- Plutus --------------------------------------------------------------------------------------------------------------

    private static void drop(Cast c, Vec3 at, net.minecraft.world.item.Item what, int many) {
        ItemEntity i = new ItemEntity(c.level, at.x, at.y, at.z, new ItemStack(what, many));
        i.setDeltaMovement(c.r.nextGaussian() * 0.1, 0.25, c.r.nextGaussian() * 0.1);
        i.setDefaultPickUpDelay();
        c.level.addFreshEntity(i);
    }

    private static void money(Cast c) {
        Vec3 h = c.hand(), d = c.look();
        c.fx(Fx.COINS, h, d.scale(1.5), 0.34, 44, GOLD, 0, 46);
        c.sound(Reg.COINS.get(), h, 3, 1.7);
        c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), h, 2, 1.8);
        c.sound(SoundEvents.DISPENSER_LAUNCH, h, 2, 1.2);
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : c.foes(h, 24)) {
            if (middle(e).subtract(h).normalize().dot(d) > 0.90) {
                l.add(e);
            }
        }
        for (LivingEntity e : Moves.first(l, 9)) {
            double far = middle(e).distanceTo(h);
            c.later((int) (far / 2.2), () -> {
                if (!e.isAlive()) {
                    return;
                }
                // the nearer they are, the more of it hits them
                c.hurt(e, 11 + 21 * Math.max(0, 1 - far / 20));
                c.shove(e, d.scale(0.8 * Math.max(0.2, 1 - far / 24)).add(0, 0.15, 0));
                c.spray(middle(e), d.scale(-0.1), 13, 10, 0.3, 24, GOLD);
                c.sound(SoundEvents.CHAIN_HIT, e.position(), 2, 1.8);
                if (!e.isAlive()) {
                    drop(c, middle(e), Items.GOLD_NUGGET, 3 + c.r.nextInt(6));
                    return;
                }
                // and some of it bounces
                List<LivingEntity> n = c.foes(e.position(), 8);
                n.remove(e);
                n.removeAll(l);
                if (!n.isEmpty()) {
                    LivingEntity o = n.get(0);
                    Vec3 a = middle(e), b = middle(o);
                    c.fx(Fx.PROP, a, b, 0.5, Moves.flight(a, b, 1.4), GOLD, 0, Moves.COIN + Moves.SPIN);
                    c.later(Moves.flight(a, b, 1.4), () -> c.hurt(o, 12));
                }
            });
        }
    }

    private static void solid(Cast c) {
        LivingEntity e = c.target(42, 3);
        Vec3 at = e != null ? e.position() : c.spot(36);
        c.fx(Fx.BEAM, c.hand(), at.add(0, 1, 0), 0.5, 12, GOLD, RICH, 0);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 4, 0.7);
        c.sound(SoundEvents.ANVIL_USE, at, 2, 1.5);
        // the ground they stand on, too
        Vec3 g = c.ground(at.add(0, 0.5, 0));
        c.fx(Fx.SHOCK, g, 5, 16, GOLD, RICH, 1);
        Ruin.each(c.level, g.add(0, -0.6, 0), 2.6, 1.2, (p, d) -> {
            BlockState b = c.level.getBlockState(p);
            if (!b.isAir() && b.isCollisionShapeFullBlock(c.level, p) && !b.hasBlockEntity() && Ruin.gives(c.level, p, b, 6) && c.r.nextDouble() < 1.15 - d * 0.6) {
                Ruin.put(c.level, p, (c.r.nextInt(5) == 0 ? Blocks.RAW_GOLD_BLOCK : Blocks.GOLD_BLOCK).defaultBlockState(), 3);
            }
        });
        if (e == null) {
            return;
        }
        if (!PowersNine.light(e) || !(e instanceof Mob)) {
            c.fx(Fx.GILD, at, Vec3.ZERO, 1, 24, GOLD, 0, e.getId());
            c.hurt(e, 46);
            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 4);
            return;
        }
        int life = 170;
        Divine d = Divine.of(c.p);
        c.fx(Fx.GILD, at, Vec3.ZERO, 1, life, GOLD, 0, e.getId());
        Moves.still(c, e, life);
        Minds.lose(c, e, life);
        boolean[] out = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            if (out[0]) {
                return;
            }
            out[0] = true;
            if (!e.isAlive()) {
                return;
            }
            // it's what's inside that counts, and that's gold as well
            Vec3 q = middle(e);
            c.fx(Fx.BLAST, q, 4, 28, 4);
            c.fx(Fx.COINS, q, new Vec3(0, 0.5, 0), 0.9, 40, GOLD, 0, 34);
            c.sound(SoundEvents.ANVIL_DESTROY, q, 4, 1.3);
            c.sound(Reg.COINS.get(), q, 4, 1.4);
            c.shake(q, 0.8, 10, 30);
            float worth = e.getMaxHealth();
            c.hurt(q, 4.5, 14, 0.8);
            Moves.wake(e);
            c.hurt(e, 90);
            if (!e.isAlive()) {
                drop(c, q, Items.GOLD_INGOT, Mth.clamp((int) (worth / 9), 1, 12));
            }
        };
        c.p.displayClientMessage(Component.translatable("theomachy.break"), true);
        c.later(1, () -> d.again(1, me[0]));
        c.act(life + 1, t -> {
            if (t > 2 && !out[0] && (!e.isAlive() || t >= life - 1 || !d.waiting(1, me[0]))) {
                d.done(1, me[0]);
                me[0].run();
            }
            return !out[0];
        });
    }

    private static void chest(Cast c) {
        Vec3 at = c.spot(42);
        int life = 170;
        c.fx(Fx.PROP, at.add(0, 0.9, 0), Vec3.ZERO, 2.0, life, GOLD, 0, Moves.CHEST + Moves.HOLD);
        c.fx(Fx.SHOCK, at, 8, 16, GOLD, RICH, 1);
        c.sound(SoundEvents.CHEST_OPEN, at, 6, 0.6);
        c.sound(Reg.COINS.get(), at, 5, 1.5);
        c.act(life + 1, t -> {
            if (t < life && t % 5 == 0) {
                List<LivingEntity> l = c.foes(at, 30);
                for (int i = 0; i < l.size(); i++) {
                    LivingEntity e = l.get(i);
                    if (!(e instanceof Mob m) || e instanceof Titan) {
                        continue;
                    }
                    Vec3 d = at.subtract(e.position()).multiply(1, 0, 1);
                    if (d.length() > 3.4) {
                        Minds.lose(c, e, 12);
                        Minds.steer(m, d, 0.2);
                    } else {
                        // there's plenty for everybody, but nobody sees it like that
                        List<LivingEntity> near = c.foes(at, 5);
                        LivingEntity o = near.stream().filter(x -> x != e).findFirst().orElse(null);
                        if (o != null) {
                            Minds.spite(c, m, o, 14);
                            if (t % 15 == 0) {
                                c.hurt(o, 7);
                                c.fx(Fx.SLASH, middle(o), flat(o.position().subtract(e.position())), 1.6, 8, WHITE, GOLD, c.r.nextInt(100) - 50);
                                c.sound(SoundEvents.PLAYER_ATTACK_STRONG, o.position(), 1.6, 0.8);
                            }
                        } else {
                            Minds.lose(c, e, 12);
                        }
                    }
                }
            }
            if (t % 14 == 0) {
                c.spray(at.add(0, 1.6, 0), UP.scale(0.12), 13, 6, 0.5, 34, GOLD);
                c.sound(SoundEvents.CHAIN_STEP, at, 2, 1.8);
            }
            if (t == life) {
                // it was never his to begin with
                c.fx(Fx.BLAST, at.add(0, 1, 0), 7, 36, 0);
                c.fx(Fx.COINS, at.add(0, 1, 0), new Vec3(0, 0.95, 0), 1.2, 60, GOLD, 0, 80);
                c.fx(Fx.SHOCK, at, 16, 20, GOLD, RICH, 0);
                c.shake(at, 1.8, 18, 60);
                c.sound(SoundEvents.CHEST_CLOSE, at, 6, 0.5);
                c.sound(Reg.BOOM.get(), at, 7, 1);
                c.hurt(at.add(0, 1, 0), 7.5, 52, 1.4);
                Ruin.crater(c.level, at, 3.4, 0.6, 18, 1);
            }
            return true;
        });
    }

    private static boolean ore(BlockState b) {
        return b.is(BlockTags.GOLD_ORES) || b.is(BlockTags.IRON_ORES) || b.is(BlockTags.DIAMOND_ORES) || b.is(BlockTags.EMERALD_ORES) || b.is(BlockTags.LAPIS_ORES) || b.is(BlockTags.REDSTONE_ORES)
                || b.is(BlockTags.COAL_ORES) || b.is(BlockTags.COPPER_ORES) || b.is(Blocks.ANCIENT_DEBRIS) || b.is(Blocks.NETHER_QUARTZ_ORE);
    }

    /** What's down there comes up, by the straightest way there is. */
    private static void owes(Cast c) {
        Vec3 at = c.p.position();
        int wide = 20, high = Mth.floor(at.y) + 4, low = Math.max(c.level.getMinBuildHeight() + 1, Mth.floor(at.y) - 110);
        c.fx(Fx.SHOCK, at, wide, 30, GOLD, RICH, 0);
        c.fx(Fx.RIPPLE, at, wide, 34, 5);
        c.shake(at, 1, 60, 50);
        c.sound(Reg.QUAKE.get(), at, 5, 1.2);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 5, 0.6);
        List<BlockPos> found = new ArrayList<>();
        int rows = 2 * wide + 1;
        int[] n = { 0 };
        c.act(120, t -> {
            // a slice of the ground at a time, so that nobody has to wait for it
            if (t < rows && found.size() < 220) {
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                int x = Mth.floor(at.x) - wide + t;
                for (int z = Mth.floor(at.z) - wide; z <= Mth.floor(at.z) + wide; z++) {
                    for (int y = low; y <= high; y++) {
                        if (ore(c.level.getBlockState(p.set(x, y, z)))) {
                            found.add(p.immutable());
                        }
                    }
                }
            }
            for (int k = 0; k < 2 && !found.isEmpty() && n[0] < 90; k++) {
                BlockPos p = found.remove(c.r.nextInt(found.size()));
                BlockState b = c.level.getBlockState(p);
                if (!ore(b) || !Ruin.allowed(c.level)) {
                    continue;
                }
                n[0]++;
                List<ItemStack> got = Block.getDrops(b, c.level, p, null, c.p, new ItemStack(Items.NETHERITE_PICKAXE));
                Ruin.put(c.level, p, (b.is(Blocks.ANCIENT_DEBRIS) || b.is(Blocks.NETHER_QUARTZ_ORE) || b.is(Blocks.NETHER_GOLD_ORE) ? Blocks.NETHERRACK : p.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState(), 2);
                Vec3 up = c.ground(new Vec3(p.getX() + 0.5, at.y + 6, p.getZ() + 0.5));
                c.fx(Fx.PILLAR, up, new Vec3(0, 7, 0), 0.35, 18, GOLD, RICH, 0);
                c.fx(Fx.DEBRIS, up, UP.scale(0.45), 0.25, 30, 0, 5, Block.getId(b));
                c.sound(SoundEvents.STONE_BREAK, up, 2, 0.8);
                c.hurt(up, 2.4, 9, 0.5);
                for (ItemStack i : got) {
                    Vec3 to = c.p.position().add(0, 1, 0).subtract(up);
                    ItemEntity e = new ItemEntity(c.level, up.x, up.y + 0.4, up.z, i);
                    // to his hand
                    e.setDeltaMovement(to.x * 0.055, 0.42, to.z * 0.055);
                    e.setPickUpDelay(12);
                    c.level.addFreshEntity(e);
                }
            }
            if (t == 119) {
                c.p.displayClientMessage(Component.translatable("theomachy.ores", n[0]), true);
            }
            return true;
        });
    }

    private static void buried(Cast c) {
        Vec3 at = c.spot(54);
        int life = 230;
        double wide = 12, high = 9;
        c.fx(Fx.COINS, at, new Vec3(0, 44, 0), wide * 0.75, life, GOLD, 1, 110);
        c.fx(Fx.SEAL, at.add(0, 44, 0), new Vec3(0, -1, 0), wide, life + 10, GOLD, RICH, 1);
        c.fx(Fx.PILLAR, at, new Vec3(0, 44, 0), wide * 0.5, life, GOLD, RICH, 0);
        c.sound(Reg.CHOIR.get(), at, 12, 1.2);
        c.act(life + 1, t -> {
            double k = Math.min(1, t / (double) (life - 20)), tall = high * k, r = 3 + (wide - 3) * k;
            if (t % 2 == 0 && t > 10 && Ruin.allowed(c.level)) {
                for (int i = 0; i < 12; i++) {
                    // it lies as it falls: higher in the middle
                    Vec3 q = c.about(at, r);
                    double off = q.subtract(at).multiply(1, 0, 1).length(), top = at.y + tall * (1 - off / r) + 0.6;
                    BlockPos p = BlockPos.containing(q.x, c.ground(new Vec3(q.x, at.y + high + 2, q.z)).y, q.z);
                    if (p.getY() > top || p.getY() < at.y - 6 || !c.level.getBlockState(p).canBeReplaced() || !c.level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(p)).isEmpty()) {
                        continue;
                    }
                    Ruin.put(c.level, p, (switch (c.r.nextInt(12)) {
                        case 0, 1 -> Blocks.RAW_GOLD_BLOCK;
                        case 2 -> c.r.nextInt(14) == 0 ? Blocks.DIAMOND_BLOCK : Blocks.GOLD_BLOCK;
                        case 3 -> c.r.nextInt(14) == 0 ? Blocks.EMERALD_BLOCK : Blocks.GOLD_BLOCK;
                        default -> Blocks.GOLD_BLOCK;
                    }).defaultBlockState(), 3);
                }
            }
            if (t % 10 == 0 && t < life) {
                for (LivingEntity e : c.foes(at.add(0, tall * 0.5, 0), wide + 3)) {
                    c.hurt(e, 11);
                    if (!(e instanceof Titan)) {
                        Vec3 in = at.subtract(e.position()).multiply(1, 0, 1);
                        e.setDeltaMovement(in.scale(0.05).add(0, -0.25, 0));
                        e.hurtMarked = true;
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 5);
                    }
                }
                c.sound(Reg.COINS.get(), at, 9, 1.2 + c.r.nextDouble() * 0.5);
                c.shake(at, 0.7, 10, 60);
            }
            if (t == 24 || t == 90 || t == 150) {
                Ruin.topple(c.level, at, wide + 4, 0.7, 0.4);
            }
            if (t == life) {
                c.fx(Fx.BLAST, at.add(0, high, 0), 10, 44, 4);
                c.fx(Fx.SHOCK, at, 34, 28, GOLD, RICH, 0);
                c.flash(at, 0.5, 14, 70, RICH);
                c.shake(at, 2.6, 30, 110);
                c.sound(Reg.BOOM.get(), at, 13, 0.7);
                c.sound(Reg.COINS.get(), at, 13, 0.8);
                c.hurt(at.add(0, 3, 0), wide + 6, 64, 0.5);
            }
            return true;
        });
    }

    static final Power[] PLUTUS = {
        Power.of("scatter", 11, 8, 22, PowersFourteen::money),
        Power.of("point", 9, 16, 150, PowersFourteen::solid),
        Power.of("scoop", 13, 16, 260, PowersFourteen::chest),
        Power.of("raise", 22, 20, 400, PowersFourteen::owes),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.5, 270, 0xC89A3A), PowersFourteen::buried) };

    // --- Kratos and Bia ------------------------------------------------------------------------------------------------------

    private static void twice(Cast c) {
        Vec3 f = c.ahead(), at = c.p.position().add(0, 1.2, 0);
        // him first
        Vec3 q = at.add(f.scale(2.4));
        c.fx(Fx.PROP, at.subtract(f.scale(0.6)), q.add(f.scale(1.4)), 1.3, 5, FORCE, 5, Moves.FIST + Moves.FLY);
        c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, at, 3, 0.6);
        c.later(3, () -> {
            c.fx(Fx.BLAST, q, 2.6, 20, 2);
            c.shake(q, 0.8, 8, 26);
            c.sound(Reg.BOOM.get(), q, 3, 1.5);
            for (LivingEntity e : c.foes(q, 3)) {
                c.hurt(e, 20);
                c.shove(e, f.scale(0.3).add(0, 0.2, 0));
            }
            Ruin.smash(c.level, q, 1.7, 8, f, false);
        });
        // then her: nothing you can see, only what it does
        c.later(11, () -> {
            Vec3 h = c.p.position().add(0, 1.2, 0), d = c.look();
            c.fx(Fx.SONIC, h.add(d), d.scale(22), 6, 16, FORCE, BRONZE, 0);
            c.fx(Fx.SHOCK, c.ground(h), 6, 14, FORCE, BRONZE, 0);
            c.sound(SoundEvents.WARDEN_SONIC_BOOM, h, 2, 1.6);
            c.sound(SoundEvents.GENERIC_EXPLODE, h, 2, 1.4);
            c.shake(h, 0.9, 10, 30);
            Set<LivingEntity> had = new HashSet<>();
            c.act(9, t -> {
                Vec3 w = h.add(d.scale(2 + t * 2.3));
                for (LivingEntity e : c.foes(w, 1.8 + t * 0.42)) {
                    if (had.add(e)) {
                        c.hurt(e, 16);
                        c.shove(e, d.scale(2.1).add(0, 0.4, 0));
                        if (PowersNine.light(e)) {
                            PowersNine.tumble(c, e, 15, 0.8);
                        }
                    }
                }
                Ruin.smash(c.level, w, 1.5 + t * 0.25, 4, d, false);
                return true;
            });
        });
    }

    /** She doesn't have to touch them. */
    private static void held(Cast c) {
        LivingEntity first = c.target(40, 3);
        Divine d = Divine.of(c.p);
        if (first == null || !PowersNine.light(first)) {
            if (first != null) {
                // that one's too big to pick up, but not to squeeze
                c.fx(Fx.DOME, first.position(), Vec3.ZERO, first.getBbHeight() * 0.8, 24, FORCE, BRONZE, first.getId());
                c.sound(SoundEvents.ANVIL_PLACE, first.position(), 3, 0.5);
                c.hurt(first, 40);
            } else {
                c.p.displayClientMessage(Component.translatable("theomachy.nobody"), true);
            }
            return;
        }
        List<LivingEntity> l = new ArrayList<>(List.of(first));
        for (LivingEntity e : c.foes(first.position(), 4)) {
            if (l.size() < 4 && e != first && PowersNine.light(e)) {
                l.add(e);
            }
        }
        double far = Mth.clamp(middle(first).distanceTo(c.eye()), 6, 14);
        boolean[] gone = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            if (gone[0]) {
                return;
            }
            gone[0] = true;
            Vec3 f = c.look();
            c.sound(SoundEvents.WARDEN_SONIC_BOOM, c.p.position(), 2, 1.5);
            c.fx(Fx.SONIC, c.hand(), f.scale(16), 4, 12, FORCE, BRONZE, 0);
            for (LivingEntity e : l) {
                if (e.isAlive()) {
                    e.setDeltaMovement(f.scale(2.9).add(0, 0.08, 0));
                    e.hurtMarked = true;
                    PowersNine.tumble(c, e, 34, 1.6);
                }
            }
        };
        d.again(1, me[0]);
        c.p.displayClientMessage(Component.translatable("theomachy.throw"), true);
        c.sound(SoundEvents.BEACON_POWER_SELECT, first.position(), 3, 0.5);
        for (LivingEntity e : l) {
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1.2, 160, FORCE, BRONZE, e.getId());
        }
        int[] sore = { 0 };
        c.act(160, t -> {
            if (gone[0] || !d.waiting(1, me[0])) {
                return false;
            }
            l.removeIf(e -> !e.isAlive());
            if (l.isEmpty() || !c.p.isAlive() || t == 159) {
                d.done(1, me[0]);
                if (!l.isEmpty() && c.p.isAlive()) {
                    me[0].run();
                }
                return false;
            }
            Vec3 at = c.eye().add(c.look().scale(far)), s = turned(c.look(), 90).multiply(1, 0, 1);
            if (t % 8 == 0) {
                c.fx(Fx.BEAM, c.hand(), at, 0.35, 10, FORCE, BRONZE, 0);
            }
            sore[0]--;
            for (int i = 0; i < l.size(); i++) {
                LivingEntity e = l.get(i);
                Vec3 to = at.add(s.scale((i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 1.5)).subtract(0, e.getBbHeight() * 0.5, 0), v = to.subtract(e.position());
                Vec3 go = v.length() > 2 ? v.normalize().scale(1.7) : v.scale(0.8);
                // hold somebody against a wall hard enough and it's the wall that gives
                if ((e.horizontalCollision || e.verticalCollision && !e.onGround()) && go.length() > 0.7 && sore[0] <= 0) {
                    sore[0] = 7;
                    Vec3 q = middle(e).add(go.normalize());
                    Ruin.smash(c.level, q, 2, 9, go.normalize(), true);
                    c.fx(Fx.BLAST, q, 2.4, 20, 2);
                    c.shake(q, 0.7, 8, 26);
                    c.sound(Reg.BOOM.get(), q, 2.6, 1.4);
                    c.hurt(e, 13);
                }
                for (LivingEntity o : c.foes(middle(e), 1.5)) {
                    if (!l.contains(o) && go.length() > 0.6 && o.invulnerableTime == 0) {
                        c.hurt(o, 14);
                        c.shove(o, go.scale(0.8).add(0, 0.3, 0));
                        c.hurt(e, 5);
                    }
                }
                e.setDeltaMovement(go);
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (e instanceof Mob m) {
                    if (t % 10 == 0) {
                        Minds.lose(c, e, 14);
                    }
                    Minds.mute(m);
                }
            }
            return true;
        });
    }

    /** As they did for Prometheus, and he was a friend. */
    private static void nailed(Cast c) {
        LivingEntity e = c.target(44, 3);
        if (e == null) {
            c.p.displayClientMessage(Component.translatable("theomachy.nobody"), true);
            return;
        }
        Vec3 f = flat(e.position().subtract(c.p.position())), at = e.position(), s = new Vec3(-f.z, 0, f.x);
        double big = Math.max(2.2, e.getBbHeight() * 1.15);
        int life = 190;
        boolean hold = PowersNine.light(e);
        Vec3 g = c.ground(at.add(f.scale(e.getBbWidth() * 0.5 + 0.8)).add(0, 0.5, 0)), pin = at.add(0, Math.min(1.1, big * 0.25), 0);
        c.fx(Fx.PROP, g.add(0, big * 0.55, 0), new Vec3(0, big * 1.6, 0), big, life, Math.floorMod((int) Math.toDegrees(Math.atan2(-f.x, -f.z)), 360), 0, Moves.CRAG + Moves.RISE);
        c.fx(Fx.CRACK, g, 3.4, life, STONE, 0, 0);
        c.fx(Fx.DEBRIS, g, UP.scale(0.4), 0.4, 40, 0, 22, Block.getId(Ruin.under(c.level, g)));
        c.sound(Reg.QUAKE.get(), g, 4, 1.5);
        c.shake(g, 0.8, 14, 34);
        if (hold) {
            Minds.lose(c, e, life);
            c.act(life, t -> {
                if (!e.isAlive()) {
                    return false;
                }
                Vec3 v = pin.subtract(e.position());
                if (v.length() > 5) {
                    return false;
                }
                e.setDeltaMovement(v.scale(0.5));
                e.hurtMarked = true;
                e.fallDistance = 0;
                e.setYRot((float) Math.toDegrees(Math.atan2(f.x, -f.z)));
                e.yBodyRot = e.getYRot();
                if (e instanceof Mob m) {
                    Minds.mute(m);
                }
                return true;
            });
        }
        double[][] limbs = { { -0.42, 0.78 }, { 0.42, 0.78 }, { -0.2, 0.14 }, { 0.2, 0.14 } };
        for (int i = 0; i < 4; i++) {
            int k = i;
            Vec3 q = (hold ? pin : at).add(s.scale(limbs[i][0] * big * 0.5)).add(0, limbs[i][1] * e.getBbHeight(), 0);
            c.later(12 + i * 9, () -> {
                if (!e.isAlive()) {
                    return;
                }
                Vec3 h = c.hand();
                int fly = Moves.flight(h, q, 3.4);
                c.fx(Fx.PROP, h, q, 1.0, fly, 0xE8A870, life - 30 - k * 9, Moves.NAIL + Moves.FLY);
                c.later(fly, () -> {
                    c.sound(SoundEvents.ANVIL_LAND, q, 3, 0.7 + k * 0.12);
                    c.spray(q, f.scale(-0.15), 0, 12, 0.2, 20, 0xFFC07A);
                    c.shake(q, 0.5, 6, 26);
                    if (e.isAlive()) {
                        c.hurt(e, 14);
                    }
                    if (k == 3 && e.isAlive()) {
                        c.fx(Fx.CHAINS, e.position(), Vec3.ZERO, 0.8, life - 50, 0xE8A870, BRONZE, e.getId());
                    }
                });
            });
        }
        // every day the eagle came
        for (int i = 0; i < 3; i++) {
            c.later(70 + i * 38, () -> {
                if (e.isAlive()) {
                    Vec3 q = middle(e), from = q.add(turned(f.scale(-1), c.r.nextInt(120) - 60).scale(15)).add(0, 12, 0);
                    c.fx(Fx.WINGS, q.add(f.scale(-0.9)).add(0, 0.8, 0), f, 3.2, 22, 0x8A6A4A, 0xE8D8B0, 7);
                    c.fx(Fx.BEAM, from, q, 0.3, 8, 0xC8A070, BRONZE, 0);
                    c.sound(SoundEvents.PARROT_IMITATE_PHANTOM, q, 3, 0.7);
                    c.sound(SoundEvents.PHANTOM_BITE, q, 3, 0.8);
                    c.spray(q, UP.scale(0.1), 5, 10, 0.2, 24, 0x9A1A1A);
                    c.hurt(e, 16);
                }
            });
        }
    }

    private static void closer(Cast c) {
        int life = 150;
        double far = 10;
        c.fx(Fx.DOME, c.p.position(), Vec3.ZERO, far, life, FORCE, BRONZE, c.p.getId());
        c.sound(SoundEvents.WARDEN_SONIC_BOOM, c.p.position(), 2.4, 0.9);
        c.shake(c.p.position(), 1, 14, 30);
        Set<Entity> turnedBack = new HashSet<>();
        c.act(life, t -> {
            Vec3 at = c.p.position().add(0, 1, 0);
            for (LivingEntity e : c.foes(at, far)) {
                Vec3 out = middle(e).subtract(at);
                double k = 1 - Math.min(1, out.length() / (far + 1));
                Vec3 d = flat(out);
                if (e instanceof Titan) {
                    c.shove(e, d.scale(0.4));
                    continue;
                }
                e.setDeltaMovement(d.x * (0.5 + k), Math.max(e.getDeltaMovement().y, 0.12), d.z * (0.5 + k));
                e.hurtMarked = true;
                if (e.horizontalCollision && t % 5 == 0) {
                    // there's a wall behind them, and there's her in front
                    c.hurt(e, 10);
                    c.spray(middle(e), Vec3.ZERO, 14, 8, 0.3, 20, STONE);
                    c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 2, 0.6);
                }
            }
            for (Entity e : c.level.getEntities((Entity) null, new AABB(at, at).inflate(far), x -> x instanceof Projectile q && q.getOwner() != c.p)) {
                if (e.position().distanceTo(at) < far && turnedBack.add(e)) {
                    e.setDeltaMovement(e.getDeltaMovement().scale(-1.1));
                    ((Projectile) e).setOwner(c.p);
                    e.hurtMarked = true;
                    c.spray(e.position(), Vec3.ZERO, 13, 6, 0.2, 16, FORCE);
                }
            }
            if (t % 30 == 0) {
                c.fx(Fx.SHOCK, c.ground(at), far, 16, FORCE, BRONZE, 0);
                c.sound(SoundEvents.BEACON_AMBIENT, at, 3, 0.5);
            }
            if (t == life - 1) {
                // and off you go
                c.fx(Fx.BLAST, at, 6, 26, 2);
                c.fx(Fx.SHOCK, c.ground(at), 22, 20, FORCE, BRONZE, 0);
                c.fx(Fx.RIPPLE, c.ground(at), 20, 26, 8);
                c.sound(Reg.BOOM.get(), at, 6, 1);
                c.shake(at, 1.6, 16, 60);
                for (LivingEntity e : c.foes(at, far + 8)) {
                    c.hurt(e, 26);
                    c.shove(e, flat(e.position().subtract(at)).scale(2.2).add(0, 0.6, 0));
                }
                Ruin.topple(c.level, c.ground(at), far + 6, 0.5, 1.2);
            }
            return true;
        });
    }

    private static void between(Cast c) {
        Vec3 mid = c.spot(54), f = flat(mid.subtract(c.p.position())), s = new Vec3(-f.z, 0, f.x);
        double wide = 26, deep = 15;
        c.sound(Reg.ROAR.get(), mid, 12, 0.5);
        c.sound(Reg.HORN.get(), mid, 10, 0.5);
        for (int n = 0; n < 3; n++) {
            int k = n, at = n * 76, shut = 34;
            double size = n == 2 ? 15 : 11;
            c.later(at, () -> {
                c.fx(Fx.CLAP, mid, s.scale(wide), size, shut + 24, FORCE, BRONZE, shut);
                c.sound(SoundEvents.PHANTOM_SWOOP, mid, 10, 0.3);
                c.shake(mid, 0.7, shut, 90);
                Set<LivingEntity> swept = new HashSet<>();
                c.act(shut + 1, t -> {
                    double u = Math.max(0, (t - 8.0) / (shut - 8)), gap = wide * (1 - u * u);
                    if (t >= 8) {
                        // whatever is between the hands goes where the hands are going
                        for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(wide + 6, 22, wide + 6), c::foe)) {
                            Vec3 d = e.position().subtract(mid);
                            double w = d.dot(s), l = d.dot(f);
                            if (Math.abs(l) > deep || Math.abs(w) < gap - 3 || Math.abs(w) > gap + 5 || e instanceof Titan) {
                                continue;
                            }
                            double in = Math.max(0.3, 2 * wide * u / (shut - 8) + 0.1);
                            swept.add(e);
                            e.setDeltaMovement(-Math.signum(w) * s.x * in, Math.max(0.12, e.getDeltaMovement().y), -Math.signum(w) * s.z * in);
                            e.hurtMarked = true;
                        }
                        if (t % 3 == 0) {
                            for (int i = -1; i <= 1; i += 2) {
                                Vec3 q = mid.add(s.scale(i * gap)), g = c.ground(q.add(f.scale(c.r.nextGaussian() * deep * 0.5)).add(0, 18, 0));
                                Ruin.smash(c.level, g.add(0, 3, 0), 5.5, 12, s.scale(-i * 1.1), false);
                                Ruin.crater(c.level, g, 3, 0.25, 12, 0);
                                c.fx(Fx.BLAST, g.add(0, 1, 0), 4, 26, 2);
                            }
                        }
                    }
                    if (t == shut) {
                        for (LivingEntity e : swept) {
                            // a wall in the way only means that the wall comes too
                            double w = e.position().subtract(mid).dot(s);
                            if (e.isAlive() && Math.abs(w) > 2.5 && Math.abs(w) < wide + 6) {
                                Vec3 q = c.ground(e.position().subtract(s.scale(w - Math.signum(w) * 1.6)).add(0, 4, 0));
                                e.teleportTo(q.x, q.y, q.z);
                            }
                        }
                        c.fx(Fx.BLAST, mid.add(0, 5, 0), 11 + k * 2, 42, 2);
                        c.fx(Fx.SHOCK, mid, 30 + k * 6, 26, FORCE, BRONZE, 0);
                        c.fx(Fx.SONIC, mid.add(0, 6, 0), f.scale(40), 14, 20, FORCE, BRONZE, 0);
                        c.fx(Fx.SONIC, mid.add(0, 6, 0), f.scale(-40), 14, 20, FORCE, BRONZE, 0);
                        c.shake(mid, 2.4 + k * 0.6, 28, 130);
                        c.flash(mid, 0.4, 10, 80, FORCE);
                        c.sound(Reg.BOOM.get(), mid, 15, 0.6 - k * 0.05);
                        c.sound(Reg.THUNDER.get(), mid, 12, 0.5);
                        for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(wide, 20, wide), c::foe)) {
                            Vec3 d = e.position().subtract(mid);
                            if (Math.abs(d.dot(s)) < 7 && Math.abs(d.dot(f)) < deep + 2) {
                                c.hurt(e, k == 2 ? 78 : 42);
                            }
                        }
                        // the ground between them has nowhere to go but up
                        if (Ruin.allowed(c.level)) {
                            for (int l = -(int) deep; l <= deep; l++) {
                                for (int w = -2; w <= 2; w++) {
                                    Vec3 q = mid.add(f.scale(l)).add(s.scale(w));
                                    int by = Math.max(0, (k == 2 ? 3 : 2) - Math.abs(w) - (Math.abs(l) > deep - 4 ? 1 : 0));
                                    if (by > 0) {
                                        Ruin.lift(c.level, Mth.floor(q.x), Mth.floor(q.z), by);
                                    }
                                }
                            }
                        }
                        Ruin.topple(c.level, mid, 20, 0.7, 1);
                    }
                    return true;
                });
            });
        }
    }

    static final Power[] KRATOS = {
        Power.of("thrust", 11, 8, 26, PowersFourteen::twice),
        Power.of("grip", 10, 14, 90, PowersFourteen::held),
        Power.of("pull", 13, 16, 220, PowersFourteen::nailed),
        Power.of("pushout", 12, 16, 260, PowersFourteen::closer),
        Power.of("clap", 14, 60, 860, c -> c.sky(c.p.position(), 0.6, 280, 0x3A2A24), PowersFourteen::between) };

    private PowersFourteen() {
    }
}
