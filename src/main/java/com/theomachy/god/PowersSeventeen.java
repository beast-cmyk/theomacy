package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Harmonia, who holds things together; Pheme, who can't keep anything to herself; and Perses, the Titan who breaks things. */
public final class PowersSeventeen {
    private static final int PEARL = 0xF6E2FF, LAGOON = 0x4A98A4, GOLD = 0xFFD890, BREATH = 0xFFF0DC, LILAC = 0x8E7AA8, EMBER = 0xFF8A4E, BLOOD = 0x7A221A, STONE = 0xD8CCB8, WHITE = 0xFFFFFF;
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
        TIED.clear();
    }

    // --- Harmonia ------------------------------------------------------------------------------------------------------------

    private static void serpents(Cast c) {
        LivingEntity e = c.target(44, 3);
        Vec3 at = e != null ? e.position() : c.spot(40);
        int shut = 16;
        double r = e != null ? Math.max(1.1, e.getBbWidth() * 0.5 + 0.7) : 1.3;
        c.fx(Fx.TWINE, at, Vec3.ZERO, r, 58, PEARL, LAGOON, shut);
        c.sound(SoundEvents.EVOKER_PREPARE_ATTACK, at, 3, 1.5);
        List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(at.add(0, 1, 0), 5), 4));
        for (LivingEntity o : l) {
            // whoever is standing about beside them is brought along
            if (o != e && PowersNine.light(o)) {
                c.shove(o, flat(at.subtract(o.position())).scale(0.45).add(0, 0.1, 0));
            }
        }
        c.later(shut, () -> {
            c.sound(SoundEvents.LEASH_KNOT_PLACE, at, 4, 0.6);
            c.fx(Fx.SHOCK, at, 4, 12, PEARL, LAGOON, 1);
            for (LivingEntity o : c.foes(at.add(0, 1, 0), r + 1.6)) {
                c.hurt(o, 18);
                Moves.root(c, o, 40);
            }
        });
        for (int i = 1; i <= 3; i++) {
            c.later(shut + i * 12, () -> {
                for (LivingEntity o : c.foes(at.add(0, 1, 0), r + 1.2)) {
                    c.hurt(o, 6);
                }
            });
        }
    }

    private record Tie(List<LivingEntity> all, UUID lord, long until) {
    }

    private static final Map<UUID, Tie> TIED = new HashMap<>();
    private static boolean passing;

    /** One of them has been hurt. Those they're tied to feel it as well. */
    public static void share(LivingEntity e, Entity by, float amount) {
        Tie t = TIED.isEmpty() || passing ? null : TIED.get(e.getUUID());
        if (t == null || t.until < e.level().getGameTime() || !(by instanceof ServerPlayer p) || !p.getUUID().equals(t.lord) || amount < 0.5f) {
            return;
        }
        passing = true;
        try {
            int n = 0;
            for (LivingEntity o : t.all) {
                if (o == e || !o.isAlive() || o.level() != e.level() || o.distanceTo(e) > 48) {
                    continue;
                }
                if (n++ < 10 && e.tickCount % 2 == 0) {
                    Fx.ORB.at(p.serverLevel(), middle(e), middle(o), 0.4, 7, PEARL, 13, o.getId());
                }
                o.invulnerableTime = 0;
                o.hurt(p.damageSources().indirectMagic(p, p), amount * 0.7f);
                o.invulnerableTime = 0;
            }
        } finally {
            passing = false;
        }
    }

    private static void together(Cast c) {
        Vec3 at = c.aim(40);
        List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(at, 17), 12));
        int life = 340;
        long now = c.level.getGameTime();
        TIED.values().removeIf(t -> t.until < now);
        c.sound(Reg.LYRE.get(), at, 5, 1);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 5, 0.8);
        c.fx(Fx.SHOCK, c.ground(at), 17, 22, PEARL, LAGOON, 1);
        if (l.isEmpty()) {
            return;
        }
        Tie tie = new Tie(l, c.p.getUUID(), now + life);
        for (int i = 0; i < l.size(); i++) {
            LivingEntity e = l.get(i);
            TIED.put(e.getUUID(), tie);
            c.give(e, MobEffects.GLOWING, life, 0);
        }
        // from each to the next, for as long as they last
        c.act(life, t -> {
            if (t % 40 == 0) {
                List<LivingEntity> on = new ArrayList<>(l);
                on.removeIf(e -> !e.isAlive());
                for (int i = 0; i < on.size() && on.size() > 1; i++) {
                    if (on.size() == 2 && i == 1) {
                        break;
                    }
                    LivingEntity a = on.get(i), b = on.get((i + 1) % on.size());
                    c.fx(Fx.THREAD, middle(a), Vec3.ZERO, 0.07, Math.min(44, life - t), PEARL, b.getId(), a.getId());
                }
                return on.size() > 0;
            }
            return true;
        });
        c.hurt(l.get(0), 14);
    }

    private static final int[] NOTES = { 2, 3, 4, 6 };

    private static void hums(Cast c) {
        Vec3 at = c.spot(38);
        double wide = 15;
        int every = 38;
        for (int i = 0; i < NOTES.length; i++) {
            int n = i;
            c.later(i * every, () -> {
                double pitch = Math.pow(2, new double[] { -7, 0, 5, 12 }[n] / 12.0);
                c.fx(Fx.PATTERN, at, Vec3.ZERO, wide, every + 8, PEARL, GOLD, NOTES[n]);
                c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, at, 7, pitch);
                c.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), at, 6, pitch);
                c.shake(at, 0.35, every - 4, 34);
                // it takes a moment for the ground to find the note
                c.later(12, () -> {
                    c.fx(Fx.SHOCK, at, wide, 14, PEARL, LAGOON, 1);
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 6, pitch);
                    for (LivingEntity e : c.foes(at.add(0, 0.8, 0), wide)) {
                        Vec3 d = e.position().subtract(at).scale(1 / wide);
                        double k = Math.min(1.3, Math.abs(Fx.hum(d.x, d.z, NOTES[n])));
                        // whoever stands on a line is only shaken. Nobody ever does
                        c.hurt(e, 6 + 15 * k);
                        c.shove(e, new Vec3(c.r.nextGaussian() * 0.12, 0.25 + 0.5 * k, c.r.nextGaussian() * 0.12));
                        c.give(e, MobEffects.CONFUSION, 80, 0);
                    }
                    Ruin.topple(c.level, at, wide, 0.12 + 0.04 * n, 0.2);
                });
            });
        }
    }

    /** Something bad, and then something else. */
    private static void trouble(Cast c, LivingEntity e, int what) {
        Vec3 at = e.position(), m = middle(e);
        switch (what) {
            case 0 -> {
                c.fx(Fx.BOLT, at.add(c.r.nextGaussian() * 3, 34, c.r.nextGaussian() * 3), at, 0.5, 10, WHITE, PEARL, 3);
                c.sound(Reg.THUNDER.get(), at, 3, 1.5);
                c.hurt(e, 20);
                e.setSecondsOnFire(3);
            }
            case 1 -> {
                c.fx(Fx.PROP, at.add(0, 18, 0), at.add(0, 0.8, 0), 1.1, 12, STONE, 26, Moves.BOULDER + Moves.FALL);
                c.later(12, () -> {
                    c.fx(Fx.SHOCK, at, 4, 12, STONE, 0, 0);
                    c.sound(SoundEvents.ANVIL_LAND, at, 3, 0.7);
                    c.hurt(at.add(0, 0.8, 0), 2.2, 22, 0.3);
                });
            }
            case 2 -> {
                // over their own feet
                c.sound(SoundEvents.PLAYER_BIG_FALL, at, 3, 0.8);
                c.shove(e, turned(new Vec3(0.5, 0.55, 0), c.r.nextInt(360)));
                PowersNine.tumble(c, e, 16, 0.4);
            }
            case 3 -> {
                c.sound(SoundEvents.FIRECHARGE_USE, at, 3, 0.8);
                c.fx(Fx.BLAST, m, 1.8, 20, 0);
                e.setSecondsOnFire(5);
                c.hurt(e, 14);
            }
            case 4 -> PowersFifteen.bees(c, m.add(c.r.nextGaussian() * 6, 5, c.r.nextGaussian() * 6), e, 0.8, 50, 0);
            default -> {
                // somebody, somewhere, shot at something else
                Vec3 from = m.add(turned(new Vec3(26, 11, 0), c.r.nextInt(360)));
                int fly = Moves.flight(from, m, 2.6);
                c.fx(Fx.PROP, from, m, 1.0, fly, GOLD, 16, Moves.ARROW + Moves.FLY);
                c.later(fly, () -> {
                    c.sound(SoundEvents.ARROW_HIT, e.position(), 3, 0.8);
                    c.hurt(e, 19);
                });
            }
        }
    }

    private static void necklace(Cast c) {
        LivingEntity e = c.target(46, 3);
        if (e == null) {
            List<LivingEntity> l = c.foes(c.aim(46), 10);
            if (l.isEmpty()) {
                c.sound(SoundEvents.ARMOR_EQUIP_GOLD, c.p.position(), 2, 1);
                return;
            }
            e = l.get(0);
        }
        wear(c, e, 260, 4);
    }

    /** It's very old and very beautiful, and nobody who had it ever came to any good. */
    private static void wear(Cast c, LivingEntity e, int life, int heirs) {
        c.fx(Fx.COLLAR, middle(e), Vec3.ZERO, 1, life, GOLD, PEARL, e.getId());
        c.sound(SoundEvents.ARMOR_EQUIP_GOLD, e.position(), 4, 0.8);
        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, e.position(), 3, 0.5);
        c.hurt(e, 8);
        int[] last = { -1 };
        Vec3[] where = { e.position() };
        c.act(life, t -> {
            if (!e.isAlive()) {
                // somebody always picks it up
                List<LivingEntity> l = c.foes(where[0], 20);
                l.remove(e);
                if (heirs > 0 && !l.isEmpty()) {
                    LivingEntity o = l.get(0);
                    c.fx(Fx.ORB, where[0].add(0, 1, 0), middle(o), 0.6, 14, GOLD, 13, o.getId());
                    c.later(14, () -> {
                        if (o.isAlive()) {
                            wear(c, o, Math.max(120, life - t), heirs - 1);
                        }
                    });
                }
                return false;
            }
            where[0] = e.position();
            if (t % 24 == 12) {
                int what;
                do {
                    what = c.r.nextInt(6);
                } while (what == last[0]);
                last[0] = what;
                trouble(c, e, what);
            }
            return true;
        });
    }

    private static void spheres(Cast c) {
        Vec3 at = c.spot(40), over = at.add(0, 25, 0);
        int line = 132, life = 190;
        double wide = 21;
        double[] scale = { 0, 2, 4, 5, 7, 9, 11 };
        c.fx(Fx.SPHERES, over, Vec3.ZERO, wide, life, PEARL, GOLD, line);
        c.sound(Reg.CHOIR.get(), at, 14, 1);
        c.act(life, t -> {
            if (t < line - 8 && t % 16 == 10) {
                // each has its own note, and the further out it is the lower
                int k = t / 16 % 7;
                double pitch = 0.62 * Math.pow(2, scale[k] / 12);
                c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 12, pitch);
                c.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), at, 10, pitch);
                List<LivingEntity> l = Moves.first(c.foes(at, 36), 10);
                Vec3 from = over.add(turned(new Vec3(wide * (0.3 + 0.1 * k), 0, 0), t * 5));
                for (LivingEntity e : l) {
                    c.fx(Fx.BEAM, from, middle(e), 0.4, 10, k % 2 == 0 ? PEARL : GOLD, LAGOON, 0);
                    c.hurt(e, 11);
                }
                c.fx(Fx.SHOCK, at, 36, 22, PEARL, LAGOON, 1);
                c.mend(c.p, 5);
            }
            if (t < line && t > 60 && t % 3 == 0) {
                // everything leans towards the middle, as things do
                for (LivingEntity e : c.foes(at, 26)) {
                    c.pull(e, at, e instanceof Titan ? 0.02 : 0.13);
                }
            }
            if (t == line) {
                c.flash(at, 0.9, 20, 100, PEARL);
                c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 9, 46, PEARL, GOLD, 0);
                c.fx(Fx.NOVA, at.add(0, 3, 0), 26, 34, PEARL, GOLD, 1);
                c.fx(Fx.SHOCK, at, 46, 34, PEARL, LAGOON, 0);
                c.fx(Fx.CRACK, at, 9, 200, GOLD, 0, 0);
                c.shake(at, 3, 34, 100);
                for (double s : new double[] { 0, 4, 7, 12 }) {
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, at, 14, 0.8 * Math.pow(2, s / 12));
                }
                c.sound(Reg.CHOIR.get(), at, 14, 1.4);
                c.sound(Reg.BOOM.get(), at, 12, 0.8);
                c.hurt(at.add(0, 2, 0), 12, 150, 1.4);
                for (LivingEntity e : c.foes(at, 42)) {
                    if (e.position().distanceTo(at) > 12) {
                        c.hurt(e, 55);
                        c.shove(e, flat(e.position().subtract(at)).scale(0.7).add(0, 0.6, 0));
                    }
                }
                Ruin.crater(c.level, at, 7, 0.6, 34, 0);
                c.mend(c.p, 100);
            }
            return true;
        });
    }

    static final Power[] HARMONIA = {
        Power.of("pull", 13, 9, 40, PowersSeventeen::serpents),
        Power.of("fan", 12, 16, 360, PowersSeventeen::together),
        Power.of("conduct", 12, 14, 220, PowersSeventeen::hums),
        Power.of("point", 9, 16, 300, PowersSeventeen::necklace),
        Power.of("ascend", 50, 60, 880, c -> c.sky(c.p.position(), 0.6, 230, 0x2A2A58), PowersSeventeen::spheres) };

    // --- Pheme ---------------------------------------------------------------------------------------------------------------

    /** It's worse every time it's told. */
    private static void tell(Cast c, Vec3 from, LivingEntity e, int n, Set<LivingEntity> told) {
        Vec3 to = middle(e);
        double size = 0.7 + n * 0.22, speed = 1.7;
        int fly = Moves.flight(from, to, speed);
        c.fx(Fx.PROP, from, to, size, fly, n % 2 == 0 ? BREATH : 0xFFB0C8, 0, Moves.LIPS + Moves.FLY);
        c.later(fly, () -> {
            if (!e.isAlive()) {
                return;
            }
            told.add(e);
            c.sound(Reg.WHISPER.get(), e.position(), 2.4, 0.8 + n * 0.08);
            c.fx(Fx.SHOCK, e.position(), 2 + n * 0.5, 10, BREATH, LILAC, 1);
            c.spray(middle(e).add(0, 0.6, 0), UP.scale(0.08), 15, 6 + n * 2, 0.3, 24, LILAC);
            Vec3 at = middle(e);
            c.hurt(e, 11 + n * 5);
            Minds.lose(c, e, 24);
            if (n < 7) {
                List<LivingEntity> l = c.foes(at, 15);
                LivingEntity o = l.stream().filter(x -> !told.contains(x)).findFirst().orElse(l.stream().filter(x -> x != e).findFirst().orElse(null));
                if (o != null) {
                    c.later(6, () -> tell(c, at, o, n + 1, told));
                }
            }
        });
    }

    private static void pass(Cast c) {
        LivingEntity e = c.target(46, 3);
        Vec3 h = c.eye().add(c.look().scale(0.8)).add(0, -0.15, 0);
        c.sound(Reg.WHISPER.get(), h, 2.4, 1.2);
        if (e == null) {
            Vec3 to = c.aim(46);
            c.fx(Fx.PROP, h, to, 0.7, Moves.flight(h, to, 1.7), BREATH, 0, Moves.LIPS + Moves.FLY);
            c.later(Moves.flight(h, to, 1.7), () -> {
                List<LivingEntity> l = c.foes(to, 8);
                if (!l.isEmpty()) {
                    tell(c, to, l.get(0), 1, new HashSet<>());
                }
            });
            return;
        }
        tell(c, h, e, 0, new HashSet<>());
    }

    private static void whispers(Cast c) {
        Vec3 at = c.p.position();
        int life = 280;
        c.fx(Fx.SHOCK, at, 32, 26, BREATH, LILAC, 1);
        c.sound(Reg.WHISPER.get(), at, 8, 0.7);
        Map<LivingEntity, Vec3> to = new HashMap<>();
        c.act(life, t -> {
            Vec3 me = c.p.position();
            if (t % 40 == 0) {
                // "psst. Over here"
                List<LivingEntity> l = Moves.first(c.foes(me, 34), 24);
                Vec3[] from = new Vec3[5];
                double off = c.r.nextInt(360);
                for (int i = 0; i < from.length; i++) {
                    from[i] = c.ground(me.add(turned(new Vec3(15 + c.r.nextInt(12), 0, 0), off + i * 72)).add(0, 8, 0)).add(0, 1.7, 0);
                    c.fx(Fx.PROP, from[i], Vec3.ZERO, 1.1, 38, i % 2 == 0 ? BREATH : 0xFFB0C8, 0, Moves.LIPS + Moves.HOLD);
                    c.sound(Reg.WHISPER.get(), from[i], 3, 0.8 + c.r.nextDouble() * 0.5);
                }
                to.clear();
                for (LivingEntity e : l) {
                    to.put(e, from[c.r.nextInt(from.length)]);
                    c.hurt(e, 7);
                }
            }
            to.forEach((e, q) -> {
                if (!e.isAlive()) {
                    return;
                }
                if (!PowersFifteen.led(e)) {
                    if (t % 20 == 0) {
                        c.give(e, MobEffects.BLINDNESS, 40, 0);
                    }
                    return;
                }
                Minds.lose(c, e, 6);
                Vec3 d = q.subtract(e.position()).multiply(1, 0, 1);
                if (d.length() > 1.8) {
                    Minds.steer((Mob) e, d, 0.25);
                } else if (t % 14 == 0) {
                    // there's nobody here
                    c.hurt(e, 6);
                    c.shove(e, turned(new Vec3(0.25, 0.15, 0), c.r.nextInt(360)));
                }
            });
            return c.p.isAlive();
        });
    }

    private static void hear(Cast c) {
        Vec3 at = c.spot(34), h = c.hand(), d = c.look();
        int gather = 90;
        c.fx(Fx.PROP, h, h.add(d.scale(0.5)), 1.25, 6, GOLD, 22, Moves.TRUMPET + Moves.FLY);
        c.sound(Reg.HORN.get(), h, 10, 1.5);
        for (int i = 0; i < 3; i++) {
            int k = i;
            c.later(i * 6, () -> {
                c.fx(Fx.SONIC, h.add(d.scale(1.4)), d.scale(20), 5 + k * 2, 18, GOLD, BREATH, 0);
                c.fx(Fx.SHOCK, c.p.position(), 24 + k * 14, 24, GOLD, LILAC, 1);
            });
        }
        c.fx(Fx.PILLAR, at, new Vec3(0, 26, 0), 0.8, gather, GOLD, BREATH, 0);
        List<LivingEntity> l = Moves.first(c.foes(at, 52), 30);
        c.act(gather + 1, t -> {
            for (LivingEntity e : l) {
                if (!e.isAlive()) {
                    continue;
                }
                if (!PowersFifteen.led(e)) {
                    if (t % 5 == 0 && e.position().distanceTo(at) > 5) {
                        c.pull(e, at, 0.06);
                    }
                    continue;
                }
                Vec3 q = at.subtract(e.position()).multiply(1, 0, 1);
                Minds.lose(c, e, 6);
                if (q.length() > 4) {
                    Minds.steer((Mob) e, q, Math.max(0.32, q.length() / Math.max(12, gather - t) * 1.25));
                } else {
                    // all ears
                    Minds.mute((Mob) e);
                    e.setDeltaMovement(0, e.getDeltaMovement().y, 0);
                    PowersFifteen.face((Mob) e, flat(c.p.position().subtract(e.position())));
                }
            }
            if (t == gather) {
                // the news isn't good
                c.sound(Reg.HORN.get(), at, 12, 0.9);
                c.sound(Reg.BOOM.get(), at, 7, 1.1);
                c.fx(Fx.PROP, at.add(0, 20, 0), at.add(0, 9, 0), 5, 8, GOLD, 16, Moves.TRUMPET + Moves.FALL);
                c.later(8, () -> {
                    c.fx(Fx.SONIC, at.add(0, 8, 0), new Vec3(0, -9, 0), 9, 16, GOLD, BREATH, 0);
                    c.fx(Fx.SHOCK, at, 17, 20, GOLD, LILAC, 0);
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 7, 34, 4);
                    c.shake(at, 1.8, 18, 60);
                    c.hurt(at.add(0, 1, 0), 9, 62, 1.1);
                    Ruin.crater(c.level, at, 3.4, 0.5, 14, 0);
                });
            }
            return true;
        });
    }

    private static void dead(Cast c) {
        Vec3 f = c.ahead(), at = c.ground(c.p.position().add(f.scale(2.6)).add(0, 1, 0));
        Divine d = Divine.of(c.p);
        int life = 190;
        c.fx(Fx.PROP, at, UP.scale(1.6), 1, life, PowersFifteen.degrees(f), 0, Moves.BIER + Moves.RISE);
        c.fx(Fx.BLAST, at.add(0, 1, 0), 3, 26, 7);
        c.sound(Reg.CHOIR.get(), at, 5, 0.7);
        c.sound(SoundEvents.BELL_BLOCK, at, 6, 0.6);
        d.veil = Math.max(d.veil, life);
        c.p.setInvisible(true);
        c.p.displayClientMessage(Component.translatable("theomachy.reports"), true);
        boolean[] out = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            if (out[0]) {
                return;
            }
            out[0] = true;
            // "greatly exaggerated"
            if (d.veil > 0) {
                d.veil = 0;
                c.p.setInvisible(false);
            }
            c.fx(Fx.BLAST, at.add(0, 1.2, 0), 7, 34, 4);
            c.fx(Fx.SHOCK, at, 16, 22, BREATH, LILAC, 0);
            c.fx(Fx.SONIC, at.add(0, 1, 0), new Vec3(0, 14, 0), 6, 18, BREATH, GOLD, 0);
            c.shake(at, 1.8, 16, 50);
            c.sound(Reg.HORN.get(), at, 8, 1.6);
            c.sound(Reg.BOOM.get(), at, 7, 1.1);
            c.hurt(at.add(0, 1, 0), 9, 66, 1.3);
            for (LivingEntity e : c.foes(at, 20)) {
                // nobody likes to see somebody get up again
                if (PowersFifteen.led(e)) {
                    c.act(70, t -> {
                        Minds.lose(c, e, 6);
                        Minds.steer((Mob) e, e.position().subtract(at).add(0.01, 0, 0), 0.36);
                        return e.isAlive();
                    });
                }
            }
        };
        c.later(1, () -> d.again(3, me[0]));
        c.act(life + 1, t -> {
            if (!out[0]) {
                for (LivingEntity e : c.foes(at, 32)) {
                    if (!PowersFifteen.led(e)) {
                        continue;
                    }
                    Vec3 q = at.subtract(e.position()).multiply(1, 0, 1);
                    Minds.lose(c, e, 6);
                    if (q.length() > 3.4) {
                        Minds.steer((Mob) e, q, 0.27);
                    } else {
                        // they stand round it, and can't think what to say
                        Minds.mute((Mob) e);
                        e.setDeltaMovement(0, e.getDeltaMovement().y, 0);
                        PowersFifteen.face((Mob) e, flat(q));
                        e.setXRot(40);
                    }
                }
                if (t % 46 == 30) {
                    c.sound(SoundEvents.BELL_BLOCK, at, 5, 0.6);
                }
            }
            if (t > 2 && !out[0] && (t >= life - 1 || !d.waiting(3, me[0]))) {
                d.done(3, me[0]);
                me[0].run();
            }
            return !out[0];
        });
    }

    private static final double[] GROWN = { 1.0, 1.9, 3.2, 5.2, 8.6 };

    private static void rumour(Cast c) {
        Vec3 f = c.ahead(), from = c.p.position();
        int every = 30;
        double far = 5;
        for (int i = 0; i < GROWN.length; i++) {
            int k = i;
            double s = GROWN[i], on = far;
            far += 2 + s * 1.05;
            c.later(i * every, () -> {
                // every time it's looked at it's nearer, and it's bigger
                Vec3 at = c.ground(from.add(f.scale(on)).add(0, 8, 0));
                c.fx(Fx.PROP, at, UP.scale(s * 1.4), s, k == 4 ? 74 : every - 2, PowersFifteen.degrees(f), 0, Moves.RUMOUR + Moves.RISE);
                c.sound(Reg.WHISPER.get(), at, 5 + k * 3, 1.3 - k * 0.2);
                c.sound(Reg.ROAR.get(), at, 1 + k * 3, 1.7 - k * 0.25);
                c.fx(Fx.SHOCK, at, 5 + s * 3, 20, BREATH, LILAC, 0);
                c.shake(at, 0.4 + k * 0.4, 16, 30 + k * 14);
                for (int j = 0; j < 4 + k; j++) {
                    c.fx(Fx.SONIC, at.add(0, s * 1.6, 0), turned(new Vec3(6 + s * 3, 0, 0), j * 360.0 / (4 + k) + k * 20), 1.5 + s * 0.8, 18, k % 2 == 0 ? BREATH : LILAC, GOLD, 0);
                }
                for (LivingEntity e : c.foes(at.add(0, s, 0), 6 + s * 2.6)) {
                    c.hurt(e, 15 + k * 9);
                    c.shove(e, f.scale(0.35).add(0, 0.25 + k * 0.05, 0));
                    if (PowersNine.light(e)) {
                        // too frightened to move
                        Minds.lose(c, e, every);
                        Moves.root(c, e, every - 6);
                    }
                }
                Ruin.smash(c.level, at.add(0, s, 0), Math.min(9, 1.5 + s), 7, f, false);
                if (k == 4) {
                    c.sky(at, 0.5, 90, 0x4A3A60);
                    c.later(34, () -> {
                        // and then it falls on them
                        Vec3 q = c.ground(at.add(f.scale(4)).add(0, 6, 0));
                        c.fx(Fx.SHOCK, q, 38, 30, BREATH, LILAC, 0);
                        c.fx(Fx.BLAST, q.add(0, 2, 0), 12, 44, 7);
                        c.fx(Fx.CRACK, q, 10, 200, LILAC, 0, 0);
                        c.fx(Fx.RIPPLE, q, 22, 30, 11);
                        c.shake(q, 3.2, 30, 100);
                        c.sound(Reg.BOOM.get(), q, 14, 0.5);
                        c.sound(Reg.ROAR.get(), q, 14, 0.5);
                        c.hurt(q.add(0, 2, 0), 19, 150, 1.7);
                        Ruin.crater(c.level, q, 7, 0.6, 30, 0);
                        Ruin.topple(c.level, q, 24, 0.7, 0.6);
                    });
                }
            });
        }
    }

    static final Power[] PHEME = {
        Power.of("whisper", 9, 9, 42, PowersSeventeen::pass),
        Power.of("whisper", 9, 16, 300, PowersSeventeen::whispers),
        Power.of("trumpet", 14, 16, 280, PowersSeventeen::hear),
        Power.of("shift", 8, 16, 320, PowersSeventeen::dead),
        Power.of("ascend", 50, 60, 860, PowersSeventeen::rumour) };

    // --- Perses --------------------------------------------------------------------------------------------------------------

    private static void ball(Cast c) {
        double s = Divine.big(c.p) > 1 ? 2.3 : 1;
        int life = 96;
        c.fx(Fx.BALL, c.p.position(), Vec3.ZERO, s, life, EMBER, BLOOD, c.p.getId());
        c.sound(Reg.CHAINS.get(), c.p.position(), 4, 0.8);
        Map<LivingEntity, Integer> had = new HashMap<>();
        c.act(life + 1, t -> {
            Vec3 q = c.p.position().add(Fx.ball(t, life, s)), before = c.p.position().add(Fx.ball(Math.max(0, t - 1), life, s)), way = q.subtract(before);
            if (t == life) {
                // and let go
                Vec3 to = c.aim(60);
                int fly = Moves.flight(q, to, 2.2);
                c.fx(Fx.PROP, q, to, 1.25 * s, fly, STONE, 30, Moves.IRONBALL + Moves.FLY);
                c.sound(SoundEvents.CHAIN_BREAK, q, 4, 0.7);
                Moves.hurl(c, q, to, null, 2.2, 1.6 * s, w -> {
                    c.fx(Fx.SHOCK, w, 11 * s, 20, STONE, 0, 0);
                    c.fx(Fx.BLAST, w, 5 * s, 34, 2);
                    c.fx(Fx.CRACK, c.ground(w), 5 * s, 160, EMBER, 0, 0);
                    c.shake(w, 2, 18, 60);
                    c.sound(Reg.BOOM.get(), w, 8, 0.8);
                    c.sound(SoundEvents.ANVIL_LAND, w, 6, 0.4);
                    c.hurt(w, 5.5 * s, 58, 1.3);
                    Ruin.crater(c.level, w, 3.6 * s, 0.6, 34, 0);
                });
                return false;
            }
            for (LivingEntity e : c.foes(q, 1.7 * s)) {
                if (t - had.getOrDefault(e, -99) > 14) {
                    had.put(e, t);
                    c.hurt(e, 24);
                    c.shove(e, way.normalize().scale(1.0).add(0, 0.45, 0));
                    c.sound(SoundEvents.ANVIL_LAND, e.position(), 2.4, 0.6);
                    c.fx(Fx.BLAST, middle(e), 1.6, 16, 2);
                }
            }
            if (t > 8 && t % 2 == 0) {
                Ruin.smash(c.level, q, 1.9 * s, 12, way.normalize(), false);
            }
            if (t % 16 == 0) {
                c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, q, 3, 0.4 + t * 0.003);
            }
            return c.p.isAlive();
        });
    }

    private static void dominoes(Cast c) {
        Vec3 f = c.ahead(), a = c.p.position().add(f.scale(4));
        double high = Divine.big(c.p) > 1 ? 7 : 4.6, gap = high * 0.62;
        double y = a.y;
        int n = 8, every = 7, first = 16;
        c.fx(Fx.DOMINO, a, f.scale(gap), high, first + every * n + 70, STONE, every, n);
        c.sound(Reg.QUAKE.get(), a, 6, 1.1);
        c.shake(a, 0.8, 16, 50);
        for (int i = 0; i < n; i++) {
            double tall = high * Fx.tall(i);
            Vec3 at = a.add(f.scale(gap * Fx.stride(i)));
            Vec3 q0 = c.ground(new Vec3(at.x, y + 0.6, at.z));
            // up a hill, but not up on to a roof
            y = Math.abs(q0.y - y) > 2.6 ? y : q0.y;
            Vec3 g = new Vec3(at.x, y, at.z);
            boolean last = i == n - 1;
            // they come up out of the ground, and nobody's standing there afterwards
            c.later(2 + i, () -> {
                c.fx(Fx.SHOCK, g, 3 + tall * 0.3, 12, STONE, 0, 0);
                for (LivingEntity e : c.foes(g.add(0, 1, 0), 2.4)) {
                    c.hurt(e, 12);
                    c.shove(e, new Vec3(c.r.nextGaussian() * 0.2, 0.7, c.r.nextGaussian() * 0.2));
                }
            });
            c.later(first + every * i + every, () -> {
                c.sound(SoundEvents.ANVIL_LAND, g, 5, 0.4);
                c.sound(SoundEvents.STONE_BREAK, g, 5, 0.5);
                c.fx(Fx.SHOCK, g.add(f.scale(tall * 0.5)), 4 + tall * 0.4, 14, STONE, 0, 0);
                c.shake(g, 0.7 + (last ? 2 : 0), 10, 50);
                for (LivingEntity e : c.foes(g.add(f.scale(tall * 0.5)).add(0, 1, 0), tall * 0.5 + 1)) {
                    Vec3 d = e.position().subtract(g);
                    double on = d.dot(f), off = Math.abs(d.x * -f.z + d.z * f.x);
                    if (on > -1 && on < tall + 1 && off < tall * 0.34 + 1) {
                        c.hurt(e, last ? 74 : 26);
                        c.shove(e, f.scale(0.5).add(0, 0.2, 0));
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 50, 4);
                    }
                }
                for (double s = 1; s < tall; s += 2.5) {
                    Ruin.smash(c.level, g.add(f.scale(s)).add(0, 1.6, 0), 1.6 + tall * 0.16, 10, f, false);
                }
                if (last) {
                    Vec3 q = g.add(f.scale(tall * 0.6));
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 7, 40, 2);
                    c.fx(Fx.CRACK, q, 7, 180, EMBER, 0, 0);
                    c.sound(Reg.BOOM.get(), q, 9, 0.7);
                    Ruin.crater(c.level, q, 4.5, 0.4, 24, 0);
                }
            });
        }
    }

    private static void rubble(Cast c) {
        Vec3 at = c.p.position();
        Divine d = Divine.of(c.p);
        int life = 420, n = 9;
        double far = 3.6 * (Divine.big(c.p) > 1 ? 2.2 : 1);
        c.fx(Fx.RUBBLE, at, Vec3.ZERO, far, life, EMBER, c.p.getId(), n);
        c.fx(Fx.SHOCK, at, 9, 18, STONE, 0, 0);
        c.sound(Reg.QUAKE.get(), at, 5, 1.2);
        for (int i = 0; i < n; i++) {
            // out of the ground, wherever there is some
            Vec3 q = c.ground(at.add(turned(new Vec3(far + 1.5, 0, 0), i * 40)).add(0, 3, 0));
            Ruin.crater(c.level, q, 1.3, 0.7, 8, 0);
        }
        boolean[] out = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            if (out[0]) {
                return;
            }
            out[0] = true;
            c.fx(Fx.RUBBLE, c.p.position(), Vec3.ZERO, 0, 1, 0, c.p.getId(), 0);
            List<LivingEntity> l = Moves.first(c.foes(c.aim(60), 14), 9);
            for (int i = 0; i < n; i++) {
                int k = i;
                c.later(i * 2, () -> {
                    LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                    Vec3 a = c.p.position().add(turned(new Vec3(far, 1.4 + k % 3 * 0.6, 0), k * 40)), b = e != null && e.isAlive() ? middle(e) : c.aim(60).add(c.r.nextGaussian() * 3, 0, c.r.nextGaussian() * 3);
                    c.fx(Fx.PROP, a, b, 0.9, Moves.flight(a, b, 2.3), STONE, 0, Moves.BOULDER + Moves.SPIN);
                    c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, a, 2, 0.5);
                    Moves.hurl(c, a, b, e, 2.3, 1.1, w -> {
                        c.fx(Fx.SHOCK, w, 5, 14, STONE, 0, 0);
                        c.fx(Fx.BLAST, w, 2.6, 24, 2);
                        c.sound(SoundEvents.STONE_BREAK, w, 4, 0.5);
                        c.sound(Reg.BOOM.get(), w, 2, 1.5);
                        c.hurt(w, 2.8, 27, 0.7);
                        Ruin.crater(c.level, w, 1.8, 0.6, 14, 0);
                    });
                });
            }
        };
        c.later(1, () -> d.again(2, me[0]));
        c.p.displayClientMessage(Component.translatable("theomachy.rubble"), true);
        c.act(life + 1, t -> {
            if (out[0]) {
                return false;
            }
            Vec3 q = c.p.position().add(0, 1.2, 0);
            if (t % 10 == 0) {
                for (LivingEntity e : c.foes(q, far + 1.4)) {
                    c.hurt(e, 5);
                    c.shove(e, flat(e.position().subtract(c.p.position())).scale(0.7).add(0, 0.2, 0));
                    c.sound(SoundEvents.STONE_HIT, e.position(), 3, 0.5);
                }
            }
            // anything thrown at him hits a rock instead
            for (Projectile x : c.level.getEntitiesOfClass(Projectile.class, new AABB(q, q).inflate(far + 1), o -> o.getOwner() != c.p)) {
                c.fx(Fx.BLAST, x.position(), 1, 14, 2);
                c.sound(SoundEvents.STONE_BREAK, x.position(), 2, 0.8);
                x.discard();
            }
            if (t > 2 && (t >= life - 1 || !d.waiting(2, me[0]) || !c.p.isAlive())) {
                d.done(2, me[0]);
                me[0].run();
                return false;
            }
            return true;
        });
    }

    /** Nobody can walk against that. */
    private static void holdOn(Cast c, Vec3 at, double wide, boolean now) {
        if (now) {
            for (LivingEntity e : c.foes(at, wide)) {
                if (PowersFifteen.led(e)) {
                    Minds.mute((Mob) e);
                }
            }
        }
    }

    private static void fallIn(Cast c) {
        Vec3 at = c.spot(46);
        double wide = 17;
        int shut = 58;
        for (int i = 0; i < 4; i++) {
            int k = i;
            c.later(i * 14, () -> {
                c.fx(Fx.CLOSING, at, Vec3.ZERO, wide - k * 2.5, 18, EMBER, BLOOD, 0);
                c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 6, 0.6 + k * 0.2);
                c.shake(at, 0.5 + k * 0.2, 12, 44);
            });
        }
        c.act(shut + 1, t -> {
            Moves.suck(c, at.add(0, 1, 0), wide, 0.07 + t * 0.003, 0);
            holdOn(c, at, wide, t > 8);
            if (t % 4 == 0 && t > 6) {
                // walls go the same way as people
                double r = wide * 0.75 * (1 - t / (double) shut) + 2;
                for (int i = 0; i < 3; i++) {
                    Vec3 q = c.ground(at.add(turned(new Vec3(r, 0, 0), c.r.nextInt(360))).add(0, 7, 0));
                    Ruin.smash(c.level, q.add(0, 1.6, 0), 2.2, 8, flat(at.subtract(q)), false);
                    c.fx(Fx.DEBRIS, q, flat(at.subtract(q)).add(0, 0.4, 0), 0.6, 26, 0, 8, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, q)));
                }
            }
            if (t == shut) {
                c.fx(Fx.NOVA, at.add(0, 1.5, 0), 9, 16, EMBER, WHITE, 1);
                c.fx(Fx.SHOCK, at, 20, 24, EMBER, BLOOD, 0);
                c.fx(Fx.BLAST, at.add(0, 1.2, 0), 7, 40, 0);
                c.shake(at, 2.6, 22, 70);
                c.flash(at, 0.5, 10, 50, EMBER);
                c.sound(Reg.BOOM.get(), at, 10, 0.6);
                c.hurt(at.add(0, 1, 0), 6, 86, 1.1);
                Ruin.crater(c.level, at, 5.5, 0.8, 36, 2);
            }
            return true;
        });
    }

    private static void nothing(Cast c) {
        Vec3 at = c.p.position();
        double wide = 46;
        int out = 100, back = 40;
        Divine.of(c.p).ward = Math.max(Divine.of(c.p).ward, out + back + 10);
        c.sound(Reg.ROAR.get(), at, 14, 0.5);
        c.fx(Fx.PILLAR, at, new Vec3(0, 60, 0), 4, 60, EMBER, BLOOD, 1);
        for (int i = 0; i < 5; i++) {
            int k = i;
            double r = wide * (i + 1) / 5;
            c.later(i * 20, () -> {
                // he hits the ground, and it goes on hitting everything else
                c.fx(Fx.SHOCK, at, r, 24, EMBER, BLOOD, 0);
                c.fx(Fx.RIPPLE, at, r, 26, 10 + k);
                c.fx(Fx.CRACK, at, Math.min(16, 5 + k * 3), 260, EMBER, 0, 0);
                c.shake(at, 2 + k * 0.3, 20, 70 + k * 10);
                c.sound(Reg.BOOM.get(), at, 12, 0.8 - k * 0.07);
                c.sound(Reg.QUAKE.get(), at, 12, 0.8);
                for (LivingEntity e : c.foes(at, r)) {
                    c.hurt(e, 24);
                    c.shove(e, flat(e.position().subtract(at)).scale(0.25).add(0, 0.75, 0));
                    c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                }
                Ruin.topple(c.level, at, r, 0.9, 0.7);
                for (int j = 0; j < 5 + k * 2; j++) {
                    Vec3 q = c.ground(at.add(turned(new Vec3(r * (0.7 + 0.3 * c.r.nextDouble()), 0, 0), j * 360.0 / (5 + k * 2) + k * 17)).add(0, 14, 0));
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 4, 34, 2);
                    Ruin.crater(c.level, q, 2.6, 0.7, 24, 1);
                }
            });
        }
        c.later(out, () -> {
            for (int i = 0; i < 3; i++) {
                int k = i;
                c.later(i * 9, () -> c.fx(Fx.CLOSING, at, Vec3.ZERO, wide - k * 9, back - k * 8, EMBER, BLOOD, 0));
            }
            c.sound(SoundEvents.BEACON_DEACTIVATE, at, 12, 0.4);
        });
        c.act(out + back + 1, t -> {
            if (t > out && t < out + back) {
                // and now all of it comes back
                Moves.suck(c, at.add(c.ahead().scale(9)).add(0, 1, 0), wide, 0.24, 0);
                holdOn(c, at, wide, true);
            }
            if (t == out + back) {
                Vec3 q = c.ground(at.add(c.ahead().scale(9)).add(0, 6, 0));
                c.flash(q, 1, 24, 120, EMBER);
                c.fx(Fx.NOVA, q.add(0, 3, 0), 30, 30, EMBER, WHITE, 1);
                c.fx(Fx.BLAST, q.add(0, 2, 0), 14, 60, 0);
                c.fx(Fx.SHOCK, q, 60, 40, EMBER, BLOOD, 0);
                c.shake(q, 4, 40, 130);
                c.sound(Reg.BOOM.get(), q, 16, 0.4);
                c.sound(Reg.THUNDER.get(), q, 12, 0.5);
                c.hurt(q.add(0, 1, 0), 24, 135, 2.0);
                Ruin.crater(c.level, q, 11, 0.7, 50, 3);
            }
            return true;
        });
    }

    static final Power[] PERSES = {
        Power.of("swing", 10, 10, 130, PowersSeventeen::ball),
        Power.of("pound", 15, 14, 180, PowersSeventeen::dominoes),
        Power.of("raise", 22, 14, 240, PowersSeventeen::rubble),
        Power.of("crush", 16, 16, 220, PowersSeventeen::fallIn),
        Power.of("ascend", 50, 60, 880, c -> c.sky(c.p.position(), 0.7, 260, 0x5A1A10), PowersSeventeen::nothing) };

    private PowersSeventeen() {
    }
}
