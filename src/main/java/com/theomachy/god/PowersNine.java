package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Beast;
import com.theomachy.entity.Titan;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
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

/** Heracles, the Furies, the Fates, and Phobos with his brother Deimos. */
final class PowersNine {
    private static final int BRASS = 0xFFD890, HIDE = 0xB0702A, STONE = 0xD8CCB8, RAGE = 0xFF9A6A, GORE = 0x7A1E2A, YARN = 0xFFF0C8, FLAX = 0xB8A888, FEAR = 0xFF6A3A, DREAD = 0x1A0C10, WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    static Vec3 flat(Vec3 v) {
        Vec3 w = v.multiply(1, 0, 1);
        return w.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : w.normalize();
    }

    /** Whether this one can be picked up, thrown about, and done away with at a stroke. */
    static boolean light(LivingEntity e) {
        return !(e instanceof Titan) && e.getMaxHealth() <= 220;
    }

    /** Someone who has been thrown: what they land on knows about it, and so do they. */
    static void tumble(Cast c, LivingEntity e, double harm, double size) {
        Set<Integer> had = new HashSet<>();
        had.add(e.getId());
        c.act(70, t -> {
            if (!e.isAlive()) {
                return false;
            }
            Vec3 v = e.getDeltaMovement();
            for (LivingEntity o : c.foes(middle(e), 1.6 + e.getBbWidth() * 0.5)) {
                if (had.add(o.getId())) {
                    c.hurt(o, harm * 0.7);
                    c.shove(o, v.scale(0.7).add(0, 0.25, 0));
                }
            }
            if (t < 4 || !e.onGround() && !e.horizontalCollision) {
                return true;
            }
            Vec3 at = e.position();
            c.fx(Fx.SHOCK, at, 4 + size * 2, 16, STONE, 0, 0);
            c.fx(Fx.BLAST, at.add(0, 0.6, 0), 1.6 + size, 24, 2);
            c.fx(Fx.CRACK, at, 1.4 + size, 90, STONE, 0, 0);
            c.shake(at, 0.5 + size * 0.2, 10, 34);
            c.sound(Reg.BOOM.get(), at, 2.5, 1.3);
            Ruin.crater(c.level, at, 0.8 + size * 0.7, 0.6, 12, 0);
            c.hurt(at, 2 + size, harm * 0.6, 0.6);
            c.hurt(e, harm);
            return false;
        });
    }

    // --- Heracles ------------------------------------------------------------------------------------------------------------

    private static void club(Cast c) {
        Divine d = Divine.of(c.p);
        d.combo = d.combo % 3 + 1;
        boolean third = d.combo == 3;
        Vec3 f = c.ahead(), at = c.p.position().add(0, 1.2, 0).add(f.scale(1.4));
        double reach = third ? 6.6 : 5;
        c.fx(Fx.PROP, at.subtract(f.scale(0.6)), f, third ? 3.4 : 2.2, 12, HIDE, third ? 78 : d.combo == 1 ? 8 : -12, Moves.CLUB + Moves.SWING);
        c.fx(Fx.SLASH, at, f, reach, 12, BRASS, HIDE, third ? 78 : d.combo == 1 ? 8 : -12);
        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 2.4, third ? 0.4 : 0.6);
        boolean any = false;
        for (LivingEntity e : c.foes(at.add(f.scale(reach * 0.42)), reach * 0.62)) {
            any = true;
            c.fx(Fx.BLAST, middle(e), third ? 2.6 : 1.4, 18, 2);
            c.hurt(e, third ? 34 : 20);
            if (!e.isAlive()) {
                continue;
            }
            if (third && !(e instanceof Titan)) {
                // out of the ground, over the houses
                e.setDeltaMovement(f.scale(2.3).add(0, 1.05, 0));
                e.hurtMarked = true;
                tumble(c, e, 26, 2);
            } else {
                c.shove(e, f.scale(0.9).add(0, 0.35, 0));
            }
        }
        Vec3 hit = c.ground(at.add(f.scale(reach * 0.6)));
        Ruin.smash(c.level, at.add(f.scale(reach * 0.55)), third ? 2.8 : 1.9, 8, f, false);
        if (third) {
            c.fx(Fx.SHOCK, hit, 13, 18, STONE, 0, 0);
            c.fx(Fx.CRACK, hit, 6, 120, STONE, 0, 0);
            c.fx(Fx.RIPPLE, hit, 8, 18, 5);
            c.shake(hit, 1.6, 16, 46);
            Ruin.crater(c.level, hit, 2.2, 0.5, 14, 0);
        }
        c.sound(third || any ? Reg.BOOM.get() : SoundEvents.PLAYER_ATTACK_NODAMAGE, hit, third ? 5 : 2.4, third ? 0.9 : 1.4);
    }

    /** Over his head, until it's thrown. */
    private static void wrestle(Cast c) {
        LivingEntity e = c.target(16, 2.2);
        Divine d = Divine.of(c.p);
        Vec3 h = c.p.position().add(0, 3, 0);
        if (e == null || !light(e)) {
            if (e != null) {
                // too big to lift: it gets a rock instead
                c.hurt(e, 20);
            }
            Vec3 from = c.ground(c.p.position().add(c.ahead().scale(2.4))), to = c.aim(70);
            Ruin.crater(c.level, from, 2.2, 0.9, 16, 0);
            c.fx(Fx.DEBRIS, from, UP.scale(0.3), 0.5, 40, 0, 26, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, from)));
            c.sound(Reg.QUAKE.get(), from, 3, 1.5);
            LivingEntity after = c.target(70, 2);
            c.later(5, () -> {
                c.fx(Fx.PROP, h, to, 2.1, Moves.flight(h, to, 2.0), STONE, 0, Moves.BOULDER + Moves.SPIN);
                Moves.hurl(c, h, to, after, 2.0, 2, w -> {
                    c.fx(Fx.BLAST, w, 5, 30, 2);
                    c.fx(Fx.SHOCK, c.ground(w), 12, 18, STONE, 0, 0);
                    c.shake(w, 1.5, 14, 50);
                    c.sound(Reg.BOOM.get(), w, 5, 1);
                    c.hurt(w, 5, 40, 1.3);
                    Ruin.crater(c.level, w, 3, 0.7, 22, 0);
                });
            });
            return;
        }
        Mob m = e instanceof Mob q ? q : null;
        boolean[] gone = { false };
        Runnable[] me = { null };
        me[0] = () -> {
            gone[0] = true;
            if (!e.isAlive()) {
                return;
            }
            Vec3 f = c.look();
            e.setDeltaMovement(f.scale(2.7).add(0, 0.12, 0));
            e.hurtMarked = true;
            e.fallDistance = 0;
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, c.p.position(), 3, 0.5);
            c.fx(Fx.SHOCK, c.p.position(), 6, 12, STONE, 0, 0);
            tumble(c, e, 42, 2.6);
        };
        d.again(1, me[0]);
        c.sound(SoundEvents.IRON_GOLEM_ATTACK, c.p.position(), 3, 0.6);
        c.fx(Fx.SHOCK, c.p.position(), 5, 12, STONE, 0, 0);
        c.p.displayClientMessage(Component.translatable("theomachy.throw"), true);
        c.act(200, t -> {
            if (gone[0] || !d.waiting(1, me[0])) {
                return false;
            }
            if (!e.isAlive() || !c.p.isAlive()) {
                d.done(1, me[0]);
                return false;
            }
            if (t == 199) {
                // even he gets tired
                d.done(1, me[0]);
                me[0].run();
                return false;
            }
            Vec3 at = c.p.position().add(0, c.p.getBbHeight() + 0.25, 0), v = at.subtract(e.position());
            if (v.length() > 9) {
                e.teleportTo(at.x, at.y, at.z);
            }
            e.setDeltaMovement(v.length() > 1.2 ? v.normalize().scale(1.1) : v.scale(0.7).add(c.p.getDeltaMovement().multiply(1, 0, 1)));
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (m != null) {
                if (t % 10 == 0) {
                    Minds.lose(c, m, 14);
                }
                Minds.mute(m);
            }
            return true;
        });
    }

    /** The river he turned to wash out thirty years of cattle. */
    private static void stables(Cast c) {
        Vec3 f = c.ahead(), from = c.ground(c.p.position().add(f.scale(2)).add(0, 2, 0)), to = c.ground(from.add(f.scale(46)).add(0, 4, 0));
        int life = 170;
        double wide = 9;
        c.fx(Fx.RIVER, from, to, wide, life, 0x2A6A7A, 0xD8F4F0, 0);
        c.fx(Fx.WAVE, from, f.scale(46), wide * 0.55, 34, 0x3A8A98, 0xE8FFFF, 34);
        c.sound(Reg.WAVE.get(), from, 6, 0.8);
        c.sound(Reg.QUAKE.get(), from, 4, 1.2);
        c.shake(from, 1.2, 40, 50);
        Vec3 run = to.subtract(from), way = flat(run), side = new Vec3(-way.z, 0, way.x);
        double far = run.multiply(1, 0, 1).length();
        c.act(life - 20, t -> {
            double head = Math.min(far, (t + 1) * far / 24.0);
            if (t % 2 == 0) {
                AABB b = new AABB(from, to).inflate(wide, 6, wide);
                for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, b, c::foe)) {
                    Vec3 q = e.position().subtract(from);
                    double k = q.dot(way), w = q.dot(side);
                    if (k < -1 || k > head || Math.abs(w) > wide * 0.55 || Math.abs(q.y - run.y * k / Math.max(1, far)) > 3.4) {
                        continue;
                    }
                    e.setDeltaMovement(way.x * 0.85 - side.x * w * 0.03, Math.max(e.getDeltaMovement().y, e.horizontalCollision ? 0.35 : 0.04), way.z * 0.85 - side.z * w * 0.03);
                    e.hurtMarked = true;
                    if (t % 10 == 0) {
                        c.hurt(e, e.horizontalCollision ? 11 : 5);
                    }
                }
            }
            if (t < 26) {
                Vec3 at = from.add(run.scale(head / Math.max(1, far)));
                Ruin.smash(c.level, c.ground(at.add(0, 3, 0)).add(0, 2.2, 0), 4.2, 4, way, false);
                Ruin.crater(c.level, c.ground(at.add(0, 3, 0)), 3, 0.24, 8, 0);
            }
            return true;
        });
    }

    private static final Map<UUID, UUID> LEASHED = new HashMap<>();

    /** The dog of the Underworld, on loan. */
    private static void cerberus(Cast c) {
        Vec3 at = c.ground(c.p.position().add(c.ahead().scale(5)).add(0, 1, 0));
        if (c.level.getEntity(LEASHED.getOrDefault(c.p.getUUID(), new UUID(0, 0))) instanceof LivingEntity old && old.isAlive()) {
            Fallen.go(c.level, old);
        }
        c.fx(Fx.CRACK, at, 6, 120, 0xFF7A3A, 0, 0);
        c.fx(Fx.BLAST, at.add(0, 1, 0), 5, 40, 0);
        c.fx(Fx.SHOCK, at, 12, 20, BRASS, 0, 0);
        c.shake(at, 1.4, 20, 50);
        c.sound(Reg.CHAINS.get(), at, 5, 0.7);
        c.sound(Reg.ROAR.get(), at, 5, 1.1);
        Mob dog = Fallen.raise(c, Reg.beast(Beast.Kind.CERBERUS), at, 700);
        if (dog == null) {
            return;
        }
        LEASHED.put(c.p.getUUID(), dog.getUUID());
        dog.setHealth(dog.getMaxHealth());
        c.fx(Fx.AURA, at, Vec3.ZERO, 1.6, 700, 0xFF8A4A, HIDE, dog.getId());
        c.fx(Fx.THREAD, at, Vec3.ZERO, 0.09, 700, 0xFFB070, dog.getId(), c.p.getId());
    }

    private static final int LABOURS = 12;

    /** Twelve of them, one after another. */
    private static void labour(Cast c, int i, Vec3 mid) {
        List<LivingEntity> l = c.foes(mid, 36);
        LivingEntity e = l.isEmpty() ? null : l.get(c.r.nextInt(Math.min(l.size(), 6)));
        Vec3 at = e != null ? c.ground(e.position().add(0, 0.5, 0)) : c.ground(c.about(mid, 18).add(0, 12, 0)), f = flat(at.subtract(c.p.position())), side = new Vec3(-f.z, 0, f.x);
        c.p.displayClientMessage(Component.translatable("theomachy.labour." + i), true);
        c.sound(Reg.HORN.get(), c.p.position(), 2, 0.8 + i * 0.05);
        switch (i) {
            case 0 -> { // the lion
                c.fx(Fx.FACE, at.add(0, 3, 0).subtract(f.scale(5)), f, 3.4, 26, 0xFFC45A, 0x6A4A20, 12);
                c.later(12, () -> bite(c, at, 5, 34));
            }
            case 1 -> { // the hydra
                for (int k = 0; k < 5; k++) {
                    double a = k * 1.257;
                    c.fx(Fx.SERPENT, c.ground(at.add(Math.cos(a) * 6, 2, Math.sin(a) * 6)), at.add(0, 0.8, 0), 0.55, 44, 0x6E8048, 0xFFB040, 14);
                }
                c.later(14, () -> {
                    c.hurt(at, 5, 30, 0.4);
                    c.foes(at, 6).forEach(x -> c.give(x, MobEffects.POISON, 120, 1));
                });
            }
            case 2 -> { // the hind
                c.fx(Fx.HERD, at.subtract(f.scale(18)), f.scale(36), 1.5, 26, 0xFFE8A0, 0xFFC040, 1);
                c.later(12, () -> line(c, at.subtract(f.scale(8)), f, 16, 3, 28));
            }
            case 3 -> { // the boar
                c.fx(Fx.SPIKES, at.subtract(f.scale(7)), f.scale(14), 2.6, 60, 0xF4EAD8, 0x8A6A44, 1);
                c.sound(SoundEvents.HOGLIN_ANGRY, at, 4, 0.5);
                line(c, at.subtract(f.scale(7)), f, 14, 3, 30);
            }
            case 4 -> { // the stables
                c.fx(Fx.WAVE, at.subtract(f.scale(12)), f.scale(30), 9, 30, 0x3A8A98, 0xE8FFFF, 40);
                c.sound(Reg.WAVE.get(), at, 5, 1);
                c.later(10, () -> {
                    line(c, at.subtract(f.scale(10)), f, 26, 8, 22);
                    Ruin.topple(c.level, at, 9, 0.5, 1);
                });
            }
            case 5 -> { // the birds, with feathers of bronze
                c.fx(Fx.RAIN, at, 9, 44, 0xE0A050, 90, 0);
                c.later(16, () -> c.hurt(at, 9, 30, 0.2));
            }
            case 6 -> { // the bull
                c.fx(Fx.HERD, at.subtract(f.scale(18)), f.scale(40), 2.1, 24, 0xE8E0D0, 0xB04A2A, 3);
                c.sound(SoundEvents.RAVAGER_ROAR, at, 5, 0.6);
                c.later(10, () -> {
                    line(c, at.subtract(f.scale(8)), f, 18, 4, 32);
                    Ruin.smash(c.level, at.add(0, 2, 0), 3.6, 8, f, false);
                });
            }
            case 7 -> { // the mares that ate men
                c.fx(Fx.HERD, at.subtract(side.scale(18)), side.scale(38), 1.6, 24, 0xFF9A5A, 0xFF4A1A, 4);
                c.later(10, () -> {
                    line(c, at.subtract(side.scale(8)), side, 18, 4, 30);
                    Ruin.burn(c.level, at, 6, 0.4, false);
                });
            }
            case 8 -> { // the belt
                c.fx(Fx.SLASH, at.add(0, 1.4, 0), f, 9, 14, BRASS, 0xE04A3A, 0);
                c.fx(Fx.SLASH, at.add(0, 1.4, 0), f.scale(-1), 9, 14, BRASS, 0xE04A3A, 0);
                c.sound(SoundEvents.PLAYER_ATTACK_CRIT, at, 4, 0.7);
                c.hurt(at, 8, 32, 0.9);
            }
            case 9 -> { // the cattle
                c.fx(Fx.HERD, at.subtract(f.scale(22)), f.scale(48), 1.8, 34, 0xC86A4A, 0x5A1A10, 12);
                c.sound(Reg.QUAKE.get(), at, 5, 1.4);
                c.later(13, () -> {
                    line(c, at.subtract(f.scale(10)), f, 24, 6, 28);
                    Ruin.topple(c.level, at, 8, 0.5, 1);
                });
            }
            case 10 -> { // the apples
                c.fx(Fx.PROP, at.add(0, 26, 0), at.add(0, 1.8, 0), 2, 12, 0xFFD04A, 0, 20 + Moves.FALL);
                c.later(12, () -> {
                    c.fx(Fx.BLAST, at.add(0, 1.8, 0), 7, 36, 4);
                    c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 2.6, 30, 0xFFE8A0, 0xFFC040, 0);
                    c.hurt(at, 7, 36, 1);
                    c.mend(c.p, 14);
                });
            }
            default -> { // and the dog
                for (int k = -1; k <= 1; k++) {
                    c.fx(Fx.FACE, at.add(0, 3, 0).add(side.scale(k * 5)).subtract(f.scale(6)), f, 3, 28, 0xFF5A2A, 0x2A1410, 13);
                }
                c.sound(Reg.ROAR.get(), at, 6, 0.8);
                c.later(13, () -> bite(c, at, 8, 40));
            }
        }
    }

    static void bite(Cast c, Vec3 at, double r, double harm) {
        c.fx(Fx.SHOCK, at, r * 1.8, 16, STONE, 0, 0);
        c.shake(at, 0.8 + r * 0.1, 12, 30 + r * 4);
        c.sound(SoundEvents.EVOKER_FANGS_ATTACK, at, 4, 0.5);
        c.hurt(at, r, harm, 0.7);
        Ruin.crater(c.level, at, r * 0.5, 0.5, 14, 0);
    }

    static void line(Cast c, Vec3 a, Vec3 f, double far, double wide, double harm) {
        Set<LivingEntity> l = new HashSet<>();
        for (double s = 0; s <= far; s += wide * 0.8) {
            l.addAll(c.foes(c.ground(a.add(f.scale(s)).add(0, 3, 0)).add(0, 1, 0), wide));
        }
        for (LivingEntity e : l) {
            c.hurt(e, harm);
            c.shove(e, f.scale(1.1).add(0, 0.4, 0));
        }
    }

    static final Power[] HERACLES = {
        Power.of("sweep", 9, 6, 13, PowersNine::club),
        Power.of("scoop", 11, 12, 70, PowersNine::wrestle),
        Power.of("slam", 17, 18, 210, PowersNine::stables),
        Power.of("raise", 22, 26, 460, PowersNine::cerberus),
        Power.of("fury", 19, 60, 860, c -> c.sky(c.p.position(), 0.6, 340, 0xE0A050), c -> {
            Vec3 mid = c.spot(60);
            c.sound(Reg.CHOIR.get(), mid, 12, 0.7);
            c.act(300, t -> {
                if (t % 20 == 0 && t < LABOURS * 20) {
                    LivingEntity near = c.foes(mid, 40).isEmpty() ? null : c.foes(mid, 40).get(0);
                    labour(c, t / 20, near == null ? mid : near.position());
                }
                if (t == 250) {
                    // and then he's a god
                    Vec3 f = flat(mid.subtract(c.p.position()));
                    c.fx(Fx.PROP, mid.subtract(f.scale(16)), f, 30, 26, HIDE, 90, Moves.CLUB + Moves.SWING);
                    c.sound(Reg.HORN.get(), mid, 12, 0.5);
                }
                if (t == 264) {
                    c.fx(Fx.SHOCK, mid, 60, 40, BRASS, HIDE, 0);
                    c.fx(Fx.RIPPLE, mid, 34, 40, 26);
                    c.fx(Fx.BLAST, mid.add(0, 3, 0), 20, 56, 2);
                    c.fx(Fx.CRACK, mid, 24, 280, BRASS, 0, 0);
                    c.fx(Fx.PILLAR, mid, new Vec3(0, 80, 0), 6, 46, BRASS, HIDE, 0);
                    c.flash(mid, 1.2, 22, 150, BRASS);
                    c.shake(mid, 4.6, 50, 150);
                    c.sound(Reg.BOOM.get(), mid, 18, 0.45);
                    c.hurt(mid, 32, 80, 2.4);
                    Ruin.crater(c.level, mid, 14, 0.35, 50, 0);
                    Ruin.topple(c.level, mid, 36, 0.8, 1.4);
                }
                return c.p.isAlive();
            });
        }) };

    // --- the Furies ----------------------------------------------------------------------------------------------------------

    private static final Map<UUID, int[]> WEALS = new HashMap<>();

    /** One more lash on this one. The third one opens them all. */
    private static void lash(Cast c, LivingEntity e) {
        int now = (int) c.level.getGameTime();
        WEALS.values().removeIf(w -> now - w[1] > 200 || now < w[1]);
        int[] w = WEALS.computeIfAbsent(e.getUUID(), k -> new int[2]);
        w[0]++;
        w[1] = now;
        c.spray(middle(e), UP.scale(0.1), 1, 6 + w[0] * 5, 0.3, 24, 0xFF5A4A);
        if (w[0] < 3) {
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.5 * w[0], 60, RAGE, GORE, e.getId());
            return;
        }
        WEALS.remove(e.getUUID());
        Vec3 at = middle(e);
        c.fx(Fx.BLAST, at, 3.4, 26, 7);
        c.fx(Fx.SHOCK, c.ground(e.position().add(0, 0.5, 0)), 8, 16, RAGE, GORE, 0);
        c.sound(SoundEvents.TRIDENT_THUNDER, at, 2, 1.7);
        c.hurt(e, 38);
        for (LivingEntity o : c.foes(at, 6)) {
            if (o != e) {
                c.hurt(o, 12);
                int[] q = WEALS.computeIfAbsent(o.getUUID(), k -> new int[2]);
                q[0] = Math.min(2, q[0] + 1);
                q[1] = now;
            }
        }
    }

    /** One of the sisters goes from here to there. */
    private static void fly(Cast c, Vec3 a, Vec3 b, double size, int life) {
        c.fx(Fx.LEAP, a, b, size, life, GORE, (int) (a.distanceTo(b) * 1.6), Moves.FURY);
    }

    private static Vec3 lift(Vec3 v, double y) {
        return v.add(0, y, 0);
    }

    static final Power[] FURIES = {
        Power.of("slash", 8, 6, 12, c -> {
            Vec3 f = c.look(), a = c.hand(), b = c.eye().add(f.scale(Math.min(14, c.wall(14).distanceTo(c.eye()) + 0.5)));
            c.fx(Fx.BEAM, a, b, 0.3, 10, RAGE, GORE, 0);
            c.fx(Fx.SLASH, c.p.position().add(0, 1.2, 0).add(flat(f).scale(3)), flat(f), 8, 10, RAGE, GORE, c.r.nextInt(50) - 25);
            c.sound(SoundEvents.PLAYER_ATTACK_CRIT, a, 3, 0.6);
            c.sound(SoundEvents.TRIDENT_HIT, b, 2, 1.6);
            Set<LivingEntity> l = new HashSet<>();
            for (double s = 1; s <= 14; s += 1.5) {
                l.addAll(c.foes(c.eye().add(f.scale(s)), 1.4 + s * 0.06));
            }
            for (LivingEntity e : l) {
                c.hurt(e, 13);
                c.shove(e, flat(c.p.position().subtract(e.position())).scale(0.35).add(0, 0.15, 0));
                if (e.isAlive()) {
                    lash(c, e);
                }
            }
            Ruin.smash(c.level, b, 1.1, 2, f, false);
        }),
        Power.of("raise", 22, 18, 260, c -> {
            Vec3 at = c.p.position();
            c.sound(SoundEvents.PHANTOM_AMBIENT, at, 6, 0.5);
            c.sound(SoundEvents.VEX_CHARGE, at, 5, 0.5);
            c.fx(Fx.SHOCK, at, 14, 20, RAGE, GORE, 0);
            LivingEntity[] on = new LivingEntity[3];
            Vec3[] where = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double a = i * 2.094;
                where[i] = at.add(Math.cos(a) * 2, 3.5, Math.sin(a) * 2);
            }
            int each = 14;
            c.act(240, t -> {
                for (int i = 0; i < 3; i++) {
                    int n = i;
                    if ((t + i * 5) % each != 0) {
                        continue;
                    }
                    if (on[i] == null || !on[i].isAlive() || on[i].position().distanceTo(c.p.position()) > 60) {
                        on[i] = null;
                        // each of them has somebody of her own, if there are enough to go round
                        for (LivingEntity e : c.foes(c.p.position(), 40)) {
                            boolean had = e == on[0] || e == on[1] || e == on[2];
                            if (on[i] == null || !had && (on[i] == on[(i + 1) % 3] || on[i] == on[(i + 2) % 3])) {
                                on[i] = e;
                            }
                            if (!had) {
                                on[i] = e;
                                break;
                            }
                        }
                    }
                    Vec3 from = where[i], to;
                    LivingEntity e = on[i];
                    if (e == null) {
                        double a = t * 0.08 + i * 2.094;
                        to = c.p.position().add(Math.cos(a) * 4, 4, Math.sin(a) * 4);
                    } else {
                        // through them, and out the other side
                        Vec3 m = middle(e), d = flat(m.subtract(from));
                        to = m.add(d.scale(5)).add(0, 2.5 + c.r.nextDouble() * 2, 0);
                        c.later(each / 2, () -> {
                            if (e.isAlive()) {
                                c.fx(Fx.SLASH, middle(e), d, 2.6, 9, RAGE, GORE, c.r.nextInt(80) - 40);
                                c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, e.position(), 1.6, 1.4);
                                c.hurt(e, 11);
                                Minds.lose(c, e, 24);
                                if (e instanceof Mob q && !(e instanceof Titan)) {
                                    c.act(12, k -> {
                                        Minds.steer(q, d.add(c.r.nextGaussian() * 0.1, 0.1, c.r.nextGaussian() * 0.1), 0.26);
                                        return q.isAlive();
                                    });
                                }
                                if (n == t / each % 3) {
                                    lash(c, e);
                                }
                            }
                        });
                    }
                    fly(c, from, to, 1.25, each);
                    where[i] = to;
                    if (t % 40 < 3) {
                        c.sound(SoundEvents.PHANTOM_FLAP, to, 3, 0.7);
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("point", 9, 16, 260, c -> {
            Vec3 at = c.p.position();
            List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(at, 30), 24));
            c.fx(Fx.SHOCK, at, 30, 24, RAGE, GORE, 1);
            c.sound(SoundEvents.ENDERMAN_STARE, at, 4, 0.6);
            Map<LivingEntity, Vec3> was = new HashMap<>();
            for (LivingEntity e : l) {
                c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.9, 180, RAGE, GORE, e.getId());
                Minds.lose(c, e, 180);
                was.put(e, e.position());
            }
            Map<LivingEntity, Vec3> way = new HashMap<>();
            c.act(180, t -> {
                for (LivingEntity e : l) {
                    if (!e.isAlive()) {
                        continue;
                    }
                    if (t % 12 == 0 && t > 0) {
                        // whoever stands still is found
                        if (e.position().distanceTo(was.get(e)) < 1.1) {
                            Vec3 p = middle(e);
                            c.fx(Fx.SLASH, p, flat(new Vec3(c.r.nextGaussian(), 0, c.r.nextGaussian())), 2.4, 9, RAGE, GORE, c.r.nextInt(120) - 60);
                            c.sound(SoundEvents.PLAYER_ATTACK_CRIT, p, 1.6, 0.7);
                            c.hurt(e, 10);
                        }
                        was.put(e, e.position());
                    }
                    if (e instanceof Mob m && !(e instanceof Titan)) {
                        if (t % 22 == e.getId() % 22) {
                            // it runs; but nobody can run for ever
                            way.put(e, c.r.nextInt(3) == 0 ? Vec3.ZERO : flat(new Vec3(c.r.nextGaussian(), 0, c.r.nextGaussian())));
                        }
                        Vec3 w = way.getOrDefault(e, Vec3.ZERO);
                        if (w == Vec3.ZERO) {
                            Minds.mute(m);
                        } else {
                            Minds.steer(m, w, 0.24);
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("leap", 6, 14, 110, c -> {
            LivingEntity e = c.target(46, 2.6);
            Divine d = Divine.of(c.p);
            d.noFall = 160;
            c.sound(SoundEvents.PHANTOM_SWOOP, c.p.position(), 5, 0.6);
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, c.p.position(), 4, 0.9);
            if (e == null) {
                Vec3 f = c.look();
                c.p.setDeltaMovement(f.scale(1.5).add(0, 0.8, 0));
                c.p.hurtMarked = true;
                fly(c, c.p.position(), c.p.position().add(f.scale(18)).add(0, 8, 0), 1.4, 16);
                return;
            }
            boolean can = light(e);
            boolean[] have = { false };
            int[] left = { 26 };
            c.act(70, t -> {
                if (!e.isAlive() || !c.p.isAlive()) {
                    return false;
                }
                d.noFall = 120;
                c.p.fallDistance = 0;
                if (!have[0]) {
                    // down on them
                    Vec3 to = e.position().add(0, e.getBbHeight() * 0.7, 0).subtract(c.p.position());
                    if (to.length() < 2.6) {
                        have[0] = true;
                        c.hurt(e, 16);
                        c.fx(Fx.BLAST, middle(e), 2.4, 20, 7);
                        if (!can) {
                            c.p.setDeltaMovement(flat(to).scale(-0.6).add(0, 0.9, 0));
                            c.p.hurtMarked = true;
                            c.hurt(e, 20);
                            return false;
                        }
                        return true;
                    }
                    c.p.setDeltaMovement(to.normalize().scale(Math.min(2.4, to.length())));
                    c.p.hurtMarked = true;
                    return t < 40;
                }
                if (--left[0] > 0) {
                    // up, with them
                    c.p.setDeltaMovement(c.look().multiply(0.3, 0, 0.3).add(0, 0.95, 0));
                    c.p.hurtMarked = true;
                    Vec3 to = c.p.position().add(0, -e.getBbHeight() - 0.2, 0).subtract(e.position());
                    e.setDeltaMovement(to.length() > 3 ? to.normalize().scale(1.6) : to.scale(0.6).add(0, 0.95, 0));
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                    if (left[0] % 6 == 0) {
                        c.fx(Fx.LEAP, c.p.position().add(1.6, -1, 0), c.p.position().add(1.6, 4, 0), 1.1, 7, GORE, 0, Moves.FURY);
                        c.sound(SoundEvents.PHANTOM_FLAP, c.p.position(), 3, 0.8);
                    }
                    return true;
                }
                // and let go
                Vec3 to = c.spot(60).subtract(e.position());
                e.setDeltaMovement(to.normalize().scale(2.6));
                e.hurtMarked = true;
                c.p.setDeltaMovement(0, 0.1, 0);
                c.p.hurtMarked = true;
                c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, c.p.position(), 3, 0.5);
                tumble(c, e, 46, 3);
                return false;
            });
        }),
        Power.of("ascend", 50, 60, 840, c -> c.sky(c.p.position(), 0.85, 400, 0x5A0E14), c -> {
            Vec3 mid = c.spot(56);
            c.sound(SoundEvents.PHANTOM_AMBIENT, mid, 14, 0.4);
            c.sound(Reg.CHOIR.get(), mid, 12, 0.45);
            c.act(320, t -> {
                if (t % 3 == 0 && t < 270) {
                    // the air is full of them
                    double a = c.r.nextDouble() * 6.283, h = 8 + c.r.nextDouble() * 10;
                    Vec3 from = mid.add(Math.cos(a) * 38, h, Math.sin(a) * 38);
                    List<LivingEntity> l = t % 6 == 0 ? c.foes(mid, 36) : List.of();
                    if (l.isEmpty()) {
                        fly(c, from, mid.add(-Math.cos(a + 0.5) * 38, h, -Math.sin(a + 0.5) * 38), 1.6, 26);
                    } else {
                        LivingEntity e = l.get(c.r.nextInt(l.size()));
                        fly(c, from, middle(e), 1.6, 16);
                        c.later(16, () -> {
                            if (e.isAlive()) {
                                c.hurt(e, 15);
                                c.fx(Fx.SLASH, middle(e), flat(e.position().subtract(from)), 3, 9, RAGE, GORE, c.r.nextInt(90) - 45);
                                lash(c, e);
                            }
                        });
                    }
                }
                if (t % 40 == 20 && t < 270) {
                    c.sound(SoundEvents.VEX_CHARGE, mid, 12, 0.4);
                    c.sound(SoundEvents.PHANTOM_SWOOP, mid, 10, 0.4);
                }
                if (t == 70 || t == 140 || t == 210) {
                    // one of the three herself, as big as a ship
                    double a = t * 0.9;
                    Vec3 f = new Vec3(Math.cos(a), 0, Math.sin(a)), from = mid.subtract(f.scale(46)).add(0, 26, 0);
                    c.fx(Fx.LEAP, from, mid.add(f.scale(46)).add(0, 26, 0), 13, 36, RAGE, -250, Moves.FURY);
                    c.sound(Reg.ROAR.get(), mid, 14, 1.4);
                    c.act(24, k -> {
                        Vec3 q = c.ground(mid.add(f.scale((k - 12) * 2.4)).add(0, 14, 0));
                        if (k % 3 == 0) {
                            c.fx(Fx.SLASH, q.add(0, 1.4, 0), f, 9, 12, RAGE, GORE, 0);
                            c.fx(Fx.SHOCK, q, 13, 16, RAGE, GORE, 0);
                            c.hurt(q, 8, 26, 1.4);
                            c.shake(q, 1.4, 10, 60);
                            Ruin.smash(c.level, q.add(0, 3.4, 0), 4.6, 6, f, false);
                            Ruin.crater(c.level, q, 3.2, 0.4, 14, 0);
                        }
                        return true;
                    });
                }
                if (t == 270) {
                    for (int i = 0; i < 3; i++) {
                        double a = i * 2.094;
                        fly(c, mid.add(Math.cos(a) * 34, 30, Math.sin(a) * 34), lift(mid, 2), 10, 24);
                    }
                }
                if (t == 293) {
                    c.fx(Fx.BLAST, mid.add(0, 3, 0), 20, 56, 7);
                    c.fx(Fx.BLAST, mid.add(0, 3, 0), 13, 46, 0);
                    c.fx(Fx.SHOCK, mid, 52, 36, RAGE, GORE, 0);
                    c.fx(Fx.CRACK, mid, 20, 260, 0xFF5A3A, 0, 0);
                    c.flash(mid, 1.1, 20, 140, 0xFF8A6A);
                    c.shake(mid, 4, 46, 140);
                    c.sound(Reg.BOOM.get(), mid, 16, 0.5);
                    c.hurt(mid, 30, 74, 2);
                    Ruin.crater(c.level, mid, 11, 0.4, 40, 1);
                    Ruin.topple(c.level, mid, 32, 0.7, 1.2);
                }
                return true;
            });
        }) };

    // --- the Fates -----------------------------------------------------------------------------------------------------------

    /** The end of someone's thread. */
    private static void cut(Cast c, LivingEntity e, double titan) {
        Vec3 at = middle(e);
        c.fx(Fx.BLAST, at, 2 + e.getBbWidth(), 24, 9);
        c.spray(at, UP.scale(0.2), 13, 22, 0.4, 40, YARN);
        c.sound(SoundEvents.SHEEP_SHEAR, at, 3, 0.6);
        c.hurt(e, light(e) ? (e.getHealth() + 60) / Math.min(1, c.might) : titan);
    }

    static final Power[] FATES = {
        Power.of("point", 9, 10, 34, c -> {
            LivingEntity e = c.target(54, 2.4);
            if (e == null) {
                Vec3 w = c.wall(30);
                c.fx(Fx.SHEARS, w, c.look(), 1.6, 18, YARN, 0, 9);
                c.sound(SoundEvents.SHEEP_SHEAR, w, 2, 0.8);
                return;
            }
            c.fx(Fx.THREAD, e.position(), new Vec3(0, 12, 0), 0.07, 24, YARN, -2, e.getId());
            Vec3 at = e.position().add(0, e.getBbHeight() + 2.4, 0), side = c.side();
            c.fx(Fx.SHEARS, at.subtract(side.scale(2.2)), side, 2.2, 24, YARN, 0, 12);
            c.sound(SoundEvents.IRON_TRAPDOOR_OPEN, at, 2, 1.5);
            c.later(12, () -> {
                if (!e.isAlive()) {
                    return;
                }
                c.sound(SoundEvents.SHEEP_SHEAR, at, 4, 0.5);
                if (light(e) && (e.getHealth() <= e.getMaxHealth() * 0.4 || e.getHealth() <= 14)) {
                    // there wasn't much of it left
                    cut(c, e, 0);
                } else {
                    c.fx(Fx.BLAST, middle(e), 2, 20, 9);
                    c.hurt(e, light(e) ? Math.max(14, e.getHealth() * 0.45) / c.might : 40);
                }
            });
        }),
        Power.of("fan", 6, 14, 200, c -> {
            LivingEntity e = c.target(44, 3);
            if (e == null) {
                c.p.displayClientMessage(Component.translatable("theomachy.nobody"), true);
                Divine.of(c.p).wait[1] = 20;
                return;
            }
            float mine = c.p.getHealth() / c.p.getMaxHealth(), theirs = e.getHealth() / e.getMaxHealth();
            c.fx(Fx.THREAD, c.p.position(), Vec3.ZERO, 0.12, 44, YARN, e.getId(), c.p.getId());
            c.fx(Fx.THREAD, c.p.position(), Vec3.ZERO, 0.08, 44, 0xFF9A9A, e.getId(), c.p.getId());
            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1.2, 44, YARN, FLAX, e.getId());
            c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 1.2, 44, YARN, FLAX, c.p.getId());
            c.sound(Reg.LYRE.get(), c.p.position(), 3, 0.6);
            c.later(16, () -> {
                if (!e.isAlive() || !c.p.isAlive()) {
                    return;
                }
                c.fx(Fx.BLAST, middle(e), 2.4, 24, 9);
                c.fx(Fx.BLAST, middle(c.p), 2, 24, 4);
                c.sound(SoundEvents.TOTEM_USE, c.p.position(), 1.4, 1.5);
                if (mine < theirs) {
                    // your thread for theirs
                    c.p.setHealth(Math.max(c.p.getHealth(), c.p.getMaxHealth() * theirs));
                }
                double to = Math.min(theirs * 0.7, mine);
                double off = e.getHealth() - Math.max(1, e.getMaxHealth() * to);
                c.hurt(e, Math.max(12, light(e) ? off : Math.min(off, 70)) / c.might);
            });
        }),
        Power.of("judge", 33, 24, 420, c -> {
            Vec3 at = c.p.position();
            List<LivingEntity> l = new ArrayList<>(Moves.first(c.foes(at, 32), 10));
            c.fx(Fx.SHOCK, at, 32, 24, YARN, FLAX, 1);
            c.sound(Reg.CHOIR.get(), at, 5, 0.6);
            int life = 160;
            for (LivingEntity e : l) {
                c.fx(Fx.THREAD, e.position(), new Vec3(0, 16, 0), 0.10, life, YARN, -1, e.getId());
                c.give(e, MobEffects.GLOWING, life, 0);
            }
            c.act(life + 1, t -> {
                if (t % (t > 120 ? 5 : t > 80 ? 10 : 20) == 0 && t < life) {
                    c.sound(SoundEvents.NOTE_BLOCK_HAT.value(), c.p.position(), 2, 0.8 + t * 0.006);
                }
                if (t == life) {
                    l.forEach(e -> {
                        if (e.isAlive()) {
                            cut(c, e, 90);
                        }
                    });
                }
                return true;
            });
        }),
        Power.of("raise", 22, 16, 280, c -> {
            Vec3 f = c.ahead(), s = c.side(), at = c.spot(40);
            double wide = 9, high = 8;
            int life = 260;
            c.sound(Reg.LYRE.get(), at, 5, 0.5);
            c.fx(Fx.SHOCK, at, 12, 18, YARN, FLAX, 0);
            for (int i = 0; i <= 10; i++) {
                Vec3 foot = at.add(s.scale((i / 5.0 - 1) * wide));
                c.fx(Fx.THREAD, foot, foot.add(0, high, 0), 0.05, life, YARN, 0, 0);
            }
            for (int i = 0; i < 8; i++) {
                double y = 0.35 + i * high / 8;
                c.fx(Fx.THREAD, at.add(s.scale(-wide)).add(0, y, 0), at.add(s.scale(wide)).add(0, y + (i % 2 == 0 ? 0.5 : -0.2), 0), 0.05, life, i % 2 == 0 ? YARN : 0xFFC8A0, 0, 0);
            }
            c.act(life, t -> {
                if (t < 8) {
                    return true;
                }
                AABB b = new AABB(at, at).inflate(wide + 1, high + 1, wide + 1);
                if (t % 4 == 0) {
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, b, c::foe)) {
                        Vec3 q = e.position().subtract(at);
                        if (Math.abs(q.dot(f)) < 0.7 + e.getBbWidth() * 0.5 && Math.abs(q.dot(s)) < wide && q.y > -3 && q.y < high) {
                            c.hurt(e, 13);
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 3);
                            c.spray(middle(e), UP.scale(0.05), 13, 6, 0.3, 20, YARN);
                            c.sound(SoundEvents.PLAYER_ATTACK_CRIT, e.position(), 1.4, 1.5);
                        }
                    }
                }
                for (Projectile e : c.level.getEntitiesOfClass(Projectile.class, b, x -> x.getOwner() != c.p)) {
                    Vec3 q = e.position().subtract(at);
                    if (Math.abs(q.dot(f)) < 0.8 + e.getDeltaMovement().length() && Math.abs(q.dot(s)) < wide && q.y > -3 && q.y < high) {
                        // nothing gets through a loom like that
                        c.spray(e.position(), UP.scale(0.05), 13, 8, 0.3, 20, YARN);
                        e.discard();
                    }
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.75, 400, 0x3A3448), c -> {
            Vec3 mid = c.spot(58), top = mid.add(0, 26, 0);
            c.sound(Reg.CHOIR.get(), mid, 14, 0.5);
            c.fx(Fx.SEAL, top.add(0, 8, 0), new Vec3(0, -1, 0), 22, 330, YARN, FLAX, 1);
            for (LivingEntity e : Moves.first(c.foes(mid, 46), 40)) {
                c.fx(Fx.THREAD, e.position(), new Vec3(0, 30, 0), 0.09, 310, YARN, -2, e.getId());
            }
            for (int i = 0; i < 16; i++) {
                Vec3 q = c.ground(c.about(mid, 34).add(0, 20, 0));
                c.fx(Fx.THREAD, q, q.add(0, 34, 0), 0.06, 320, i % 3 == 0 ? 0xFFC8A0 : YARN, 0, 0);
            }
            c.act(330, t -> {
                int n = t / 95;
                if (t % 95 == 0 && n < 3) {
                    // spun, measured, and cut
                    double a = n * 1.047 + 0.4;
                    Vec3 f = new Vec3(Math.cos(a), 0, Math.sin(a)), from = mid.subtract(f.scale(26)).add(0, 7, 0);
                    c.fx(Fx.SHEARS, from, f, 34, 74, YARN, FLAX, 44);
                    c.sound(Reg.CHAINS.get(), mid, 10, 0.5);
                    c.later(44, () -> {
                        c.sound(Reg.BOOM.get(), mid, 14, 0.8);
                        c.sound(SoundEvents.SHEEP_SHEAR, mid, 14, 0.3);
                        c.flash(mid, 1, 14, 130, WHITE);
                        c.shake(mid, 3, 26, 130);
                        c.fx(Fx.SHOCK, mid, 44, 28, YARN, FLAX, 0);
                        for (LivingEntity e : c.foes(mid, 40)) {
                            if (light(e) && (n == 2 || e.getHealth() < e.getMaxHealth() * 0.5)) {
                                cut(c, e, 0);
                            } else {
                                c.hurt(e, light(e) ? Math.max(24, e.getMaxHealth() * 0.5) / c.might : 60);
                            }
                        }
                        // and whatever was between the blades, houses too
                        for (int i = 0; i < 22; i++) {
                            Vec3 q = from.add(f.scale(4 + i * 2.4));
                            Ruin.smash(c.level, new Vec3(q.x, mid.y + 5.4, q.z), 2.4, 12, new Vec3(0, -0.2, 0), false);
                            Vec3 g = c.ground(new Vec3(q.x, mid.y + 6, q.z));
                            Ruin.crater(c.level, g, 1.7, 1.1, 40, 0);
                            if (i % 4 == 0) {
                                c.fx(Fx.CRACK, g, 5, 200, YARN, 0, 0);
                                Ruin.topple(c.level, g, 8, 0.5, 0.6);
                            }
                        }
                    });
                }
                return true;
            });
        }) };

    // --- Phobos and Deimos ---------------------------------------------------------------------------------------------------

    /** Fear, that goes from one to the next. */
    private static void dread(Cast c, LivingEntity e, int left, Set<Integer> had) {
        if (!had.add(e.getId())) {
            return;
        }
        c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1.1, left, FEAR, DREAD, e.getId());
        c.sound(e instanceof net.minecraft.world.entity.npc.AbstractVillager ? SoundEvents.VILLAGER_HURT : SoundEvents.GOAT_SCREAMING_AMBIENT, e.position(), 2, 1.1);
        Minds.lose(c, e, left);
        Vec3[] way = { flat(e.position().subtract(c.p.position())) };
        c.act(left, t -> {
            if (!e.isAlive()) {
                return false;
            }
            if (e instanceof Mob m && !(e instanceof Titan)) {
                if (t % 14 == 0) {
                    // it runs to the others, of course
                    LivingEntity to = null;
                    for (LivingEntity o : c.foes(e.position(), 18)) {
                        if (to == null && !had.contains(o.getId())) {
                            to = o;
                        }
                    }
                    way[0] = to != null ? flat(to.position().subtract(e.position())) : flat(e.position().subtract(c.p.position())).add(c.r.nextGaussian() * 0.6, 0, c.r.nextGaussian() * 0.6);
                }
                Minds.steer(m, way[0], 0.3);
            }
            if (t % 10 == 5) {
                c.hurt(e, 5);
                for (LivingEntity o : c.foes(e.position(), 4.5)) {
                    dread(c, o, left - t, had);
                }
            }
            return true;
        });
    }

    static final Power[] PHOBOS = {
        Power.of("hurl", 16, 8, 16, c -> {
            Vec3 a = c.hand(), to = c.aim(64);
            LivingEntity e = c.target(64, 2);
            c.fx(Fx.PROP, a, to, 1.5, Moves.flight(a, to, 2.8), FEAR, 0, Moves.SPEAR + Moves.FLY);
            c.sound(SoundEvents.TRIDENT_THROW, a, 2.4, 0.7);
            if (e != null) {
                // and his brother is on the other side
                Vec3 f = flat(e.position().subtract(c.p.position())), b = e.position().add(f.scale(9)).add(0, 1.6, 0);
                c.fx(Fx.GHOST, b.subtract(0, 1.6, 0), UP, 1, 26, FEAR, 0, c.p.getId());
                c.fx(Fx.BLAST, b, 1.8, 20, 7);
                int n = Math.max(1, Moves.flight(a, to, 2.8) - 3);
                c.later(Math.max(0, n - 4), () -> c.fx(Fx.PROP, b, middle(e), 1.5, 5, FEAR, 0, Moves.SPEAR + Moves.FLY));
            }
            Moves.hurl(c, a, to, e, 2.8, 1.5, w -> {
                c.fx(Fx.BLAST, w, 2.6, 22, 7);
                c.sound(SoundEvents.TRIDENT_HIT, w, 3, 0.6);
                boolean both = e != null && e.isAlive() && w.distanceTo(middle(e)) < 3;
                c.hurt(w, 2.2, 15, 0.4);
                if (both) {
                    c.hurt(e, 15);
                    // pinned between the two of them
                    Moves.root(c, e, 40);
                }
                Ruin.smash(c.level, w, 1.4, 3, c.look());
            });
        }),
        Power.of("fury", 19, 16, 260, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.FACE, at.add(0, 4.6, 0).add(c.ahead().scale(3.4)), c.ahead().add(0, -0.12, 0), 2.4, 26, FEAR, DREAD, 10);
            c.sound(SoundEvents.WARDEN_ROAR, at, 5, 1.2);
            c.shake(at, 1, 16, 40);
            Set<Integer> had = new HashSet<>();
            LivingEntity e = c.target(40, 3);
            List<LivingEntity> near = c.foes(at, 12);
            if (e != null) {
                dread(c, e, 220, had);
            } else if (!near.isEmpty()) {
                dread(c, near.get(0), 220, had);
            }
        }),
        Power.of("bless", 20, 16, 300, c -> {
            Vec3 o = c.p.position();
            int life = 220;
            c.fx(Fx.DOME, o, Vec3.ZERO, 9, life, FEAR, DREAD, c.p.getId());
            c.sound(SoundEvents.WARDEN_HEARTBEAT, o, 5, 0.6);
            c.sound(SoundEvents.RAVAGER_ROAR, o, 4, 0.5);
            c.act(life, t -> {
                Vec3 at = c.p.position();
                if (t % 24 == 0) {
                    c.fx(Fx.SHOCK, at, 11, 18, FEAR, DREAD, 1);
                    c.sound(SoundEvents.WARDEN_HEARTBEAT, at, 3, 0.7);
                }
                if (t % 60 == 10) {
                    double a = t * 0.7;
                    c.fx(Fx.FACE, at.add(Math.cos(a) * 5, 3, Math.sin(a) * 5), new Vec3(Math.cos(a), 0, Math.sin(a)), 1.7, 26, FEAR, DREAD, 13);
                }
                for (LivingEntity e : c.foes(at, 10)) {
                    Vec3 d = flat(e.position().subtract(at));
                    if (e instanceof Mob m && !(e instanceof Titan)) {
                        // not one step nearer
                        if (t % 5 == 0) {
                            Minds.lose(c, m, 30);
                        }
                        Minds.steer(m, d, 0.34);
                    } else {
                        c.shove(e, d.scale(0.16));
                    }
                }
                for (Projectile e : c.level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(9), x -> x.getOwner() != c.p && x.position().distanceTo(c.p.position()) < 9 && x.getDeltaMovement().length() > 0.2)) {
                    // even an arrow thinks better of it
                    e.setDeltaMovement(e.getDeltaMovement().scale(-0.12));
                    e.hurtMarked = true;
                }
                return c.p.isAlive();
            });
        }),
        Power.of("crush", 16, 16, 90, c -> {
            Vec3 from = c.p.position(), to = c.spot(48);
            Divine d = Divine.of(c.p);
            d.veil = Math.max(d.veil, 34);
            d.ward = Math.max(d.ward, 34);
            d.noFall = 120;
            c.p.setInvisible(true);
            c.fx(Fx.BLAST, from.add(0, 0.6, 0), 3, 30, 7);
            c.fx(Fx.VOID, from.add(0, 0.05, 0), 1.6, 26, FEAR, DREAD, 0);
            c.sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, from, 3, 0.6);
            for (LivingEntity e : c.foes(from, 30)) {
                if (e instanceof Mob m && m.getTarget() == c.p) {
                    Minds.lose(c, m, 36);
                }
            }
            c.fx(Fx.CRACK, to, 5, 90, FEAR, 0, 0);
            // from under the bed
            c.later(6, () -> c.fx(Fx.FACE, to.add(0, -4.2, 0), UP, 4.4, 34, FEAR, DREAD, 16));
            c.later(8, () -> c.sound(Reg.ROAR.get(), to, 5, 0.7));
            c.later(22, () -> {
                c.fx(Fx.BLAST, to.add(0, 1.4, 0), 5, 34, 7);
                c.fx(Fx.SHOCK, to, 14, 20, FEAR, DREAD, 0);
                c.shake(to, 2, 20, 60);
                c.sound(SoundEvents.EVOKER_FANGS_ATTACK, to, 5, 0.4);
                c.sound(Reg.BOOM.get(), to, 4, 1);
                for (LivingEntity e : c.foes(to.add(0, 1, 0), 5)) {
                    c.hurt(e, 38);
                    c.shove(e, new Vec3(0, 0.9, 0));
                }
                Ruin.crater(c.level, to, 3.4, 0.5, 18, 0);
                Vec3 q = c.ground(to.add(0, 2, 0));
                c.p.teleportTo(q.x, q.y + 0.6, q.z);
                c.p.setDeltaMovement(0, 0.7, 0);
                c.p.hurtMarked = true;
                d.veil = Math.min(d.veil, 1);
            });
        }),
        Power.of("ascend", 50, 60, 860, c -> c.sky(c.p.position(), 0.97, 400, 0x120608), c -> {
            Vec3 mid = c.spot(58), f = flat(mid.subtract(c.p.position())), s = new Vec3(-f.z, 0, f.x);
            c.sound(Reg.CHOIR.get(), mid, 14, 0.35);
            Ruin.darken(c.level, mid, 34);
            for (LivingEntity e : c.foes(mid, 44)) {
                Minds.lose(c, e, 300);
                c.give(e, MobEffects.WEAKNESS, 320, 2);
            }
            c.act(320, t -> {
                if (t % 26 == 0 && t < 260) {
                    c.sound(SoundEvents.WARDEN_HEARTBEAT, mid, 16, 0.4);
                    c.shake(mid, 0.7, 10, 120);
                }
                for (LivingEntity e : t % 2 == 0 ? c.foes(mid, 40) : List.<LivingEntity>of()) {
                    if (e instanceof Mob m && !(e instanceof Titan)) {
                        // round and round
                        Vec3 q = flat(e.position().subtract(mid));
                        Minds.steer(m, new Vec3(-q.z, 0, q.x).add(q.scale(-0.35)), 0.22);
                    }
                }
                if (t % 60 == 0 && t < 240) {
                    // Fear on one side, and Terror on the other
                    int k = t / 60;
                    Vec3 d = k % 2 == 0 ? s : s.scale(-1), at = mid.subtract(d.scale(26)).add(f.scale((k - 1.5) * 8)).add(0, 9, 0);
                    c.fx(Fx.FACE, at, d, 12, 58, k % 2 == 0 ? FEAR : 0xFFD0A0, DREAD, 40);
                    c.sound(Reg.ROAR.get(), at, 14, k % 2 == 0 ? 0.5 : 0.65);
                    c.later(40, () -> {
                        Vec3 b = c.ground(at.add(d.scale(16)).add(0, 4, 0));
                        c.fx(Fx.SHOCK, b, 30, 26, FEAR, DREAD, 0);
                        c.fx(Fx.BLAST, b.add(0, 4, 0), 13, 44, 7);
                        c.shake(b, 3.2, 26, 120);
                        c.sound(SoundEvents.EVOKER_FANGS_ATTACK, b, 14, 0.3);
                        c.sound(Reg.BOOM.get(), b, 12, 0.6);
                        c.hurt(b, 15, 46, 1.2);
                        Ruin.smash(c.level, b.add(0, 7, 0), 8.5, 14, d);
                        Ruin.crater(c.level, b, 8, 0.4, 30, 0);
                    });
                }
                if (t == 250) {
                    // and both of them at once
                    c.fx(Fx.FACE, mid.subtract(s.scale(34)).add(0, 14, 0), s, 19, 64, FEAR, DREAD, 44);
                    c.fx(Fx.FACE, mid.add(s.scale(34)).add(0, 14, 0), s.scale(-1), 19, 64, 0xFFD0A0, DREAD, 44);
                    c.sound(Reg.ROAR.get(), mid, 18, 0.4);
                }
                if (t == 294) {
                    c.fx(Fx.BLAST, mid.add(0, 6, 0), 24, 60, 7);
                    c.fx(Fx.SHOCK, mid, 60, 40, FEAR, DREAD, 0);
                    c.fx(Fx.CRACK, mid, 24, 280, FEAR, 0, 0);
                    c.flash(mid, 1.1, 24, 150, 0xFF6A3A);
                    c.shake(mid, 4.6, 50, 150);
                    c.sound(Reg.BOOM.get(), mid, 18, 0.4);
                    c.hurt(mid, 30, 80, 2);
                    Ruin.smash(c.level, mid.add(0, 9, 0), 14, 16, UP.scale(0.4), false);
                    Ruin.crater(c.level, mid, 12, 0.4, 44, 0);
                    Ruin.topple(c.level, mid, 34, 0.8, 1.2);
                }
                return true;
            });
        }) };

    private PowersNine() {
    }
}
