package com.theomachy.entity;

import com.theomachy.Reg;
import com.theomachy.god.Act;
import com.theomachy.god.Cast;
import com.theomachy.god.Fx;
import com.theomachy.god.Ruin;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What each of the monsters and Titans does in a fight. */
final class Blows {
    private static final int BOULDER = 11 + 400, SCYTHE = 9 + 300, SPEAR = 3 + 100;

    private static ServerLevel level(Beast b) {
        return (ServerLevel) b.level();
    }

    private static Vec3 ground(Beast b, Vec3 at) {
        return Cast.ground(level(b), at.add(0, 3, 0));
    }

    /** A blow with something heavy, in front of it. */
    private static void pound(Beast b, double ahead, double r, double harm, double push, double hole) {
        Vec3 at = ground(b, Harm.ahead(b, ahead));
        Harm.blow(b, at.add(0, 0.5, 0), r, harm, push);
        Harm.fx(b, Fx.SHOCK, at, Vec3.ZERO, r * 2, 16, 0xD8CCB8, 0, 0);
        Harm.shake(b, at, 0.35 + r * 0.13, 12, 16 + r * 4);
        Harm.sound(b, Reg.BOOM.get(), at, 1.5 + r * 0.4, 1.6 - Math.min(1, r * 0.09));
        Harm.break_(b, at, hole, r > 5 ? 8 : 3, 0);
    }

    private static void swing(Beast b, double reach, double harm, double push) {
        Vec3 f = Harm.ahead(b, 1).subtract(b.position());
        for (LivingEntity e : Harm.near(b, b.position().add(0, b.getBbHeight() * 0.3, 0).add(f.scale(reach * 0.5)), reach * 0.75)) {
            e.invulnerableTime = 0;
            e.hurt(b.level().damageSources().mobAttack(b), (float) harm);
            Harm.shove(e, f.scale(push).add(0, push * 0.4, 0));
        }
        Harm.sound(b, SoundEvents.PLAYER_ATTACK_SWEEP, b.position(), 1 + reach * 0.2, 1.2 - Math.min(0.8, reach * 0.05));
        Ruin.smash(level(b), b.position().add(f.scale(reach * 0.8)).add(0, b.getBbHeight() * 0.35, 0), reach * 0.45, 3, f);
    }

    /** Fire, or worse, from the mouth. */
    private static void breath(Beast b, LivingEntity at, double high, double range, int c1, int c2, double harm, int burn, java.util.function.Consumer<LivingEntity> also) {
        Act.run(level(b), b, 34, t -> {
            Vec3 m = Harm.ahead(b, b.getBbWidth() * 0.7).add(0, b.getBbHeight() * high, 0), to = at.position().add(0, 0.6, 0), d = to.subtract(m).normalize();
            if (t % 3 == 0) {
                Vec3 end = m.add(d.scale(Math.min(range, to.distanceTo(m) + 2)));
                Harm.fx(b, Fx.BEAM, m, end, 1.3, 5, c1, c2, 0);
                Harm.fx(b, Fx.BLAST, end, Vec3.ZERO, 2.6, 18, 0, 0, burn == 2 ? 1 : burn == 1 ? 0 : 5);
                for (double s = 2; s < m.distanceTo(end); s += 2) {
                    for (LivingEntity e : Harm.near(b, m.add(d.scale(s)), 1.7)) {
                        e.hurt(b.level().damageSources().mobAttack(b), (float) harm);
                        also.accept(e);
                    }
                }
                if (burn > 0) {
                    Ruin.burn(level(b), end, 2.6, 0.35, burn == 2);
                }
            }
            b.face(at, 6);
            return b.isAlive();
        });
        Harm.sound(b, SoundEvents.ENDER_DRAGON_SHOOT, b.position(), 3, 0.8);
    }

    private static void leap(Beast b, LivingEntity at, double up) {
        Vec3 d = at.position().subtract(b.position());
        b.setDeltaMovement(d.x * 0.13, up, d.z * 0.13);
        b.hasImpulse = true;
    }

    /** A rock, from above its head, to where they are. */
    private static void rock(Beast b, LivingEntity at, double high, double size, double harm, int burn) {
        Vec3 from = b.position().add(0, b.getBbHeight() * high, 0), to = ground(b, at.position().add(at.getDeltaMovement().scale(8)));
        int life = Math.max(6, (int) (from.distanceTo(to) / 1.6));
        Harm.fx(b, Fx.PROP, from, to, size, life, burn > 0 ? 0xFF8A2A : 0x8A8070, 4, BOULDER);
        Act.later(level(b), b, life, () -> {
            Harm.blow(b, to, 2.5 + size, harm, 1.2);
            Harm.fx(b, Fx.BLAST, to.add(0, 1, 0), Vec3.ZERO, 3 + size * 1.5, 30, 0, 0, burn > 0 ? 0 : 2);
            Harm.fx(b, Fx.SHOCK, to, Vec3.ZERO, 6 + size * 2, 18, 0xD8CCB8, 0, 0);
            Harm.shake(b, to, 0.6 + size * 0.25, 14, 30 + size * 8);
            Harm.sound(b, Reg.BOOM.get(), to, 3 + size, 1.1);
            Harm.break_(b, to, 1.4 + size * 0.9, 6, burn);
            Ruin.topple(level(b), to, 3 + size * 2, 0.5, 0.8);
        });
    }

    static Blow[] of(Beast.Kind k) {
        return switch (k) {
            case MINOTAUR -> new Blow[] {
                Blow.of("swing", 27, 12, 0, 3.4, 30, (b, t, n) -> swing(b, 4.4, b.harm(), 1.1)),
                Blow.of("pound", 33, 15, 0, 5, 90, (b, t, n) -> pound(b, 2.2, 4.2, b.harm() * 1.2, 0.9, 2)),
                // down go the horns
                new Blow("charge", 40, new int[] { 10, 16, 22, 28, 34 }, 5, 22, 120, (b, t, n) -> {
                    Vec3 f = Harm.ahead(b, 1).subtract(b.position());
                    b.setDeltaMovement(f.scale(1.15).add(0, 0.05, 0));
                    Harm.blow(b, Harm.ahead(b, 1.6).add(0, 1, 0), 2.4, b.harm() * 1.1, 1.7);
                    Ruin.smash(level(b), Harm.ahead(b, 2).add(0, 1.7, 0), 2.1, 3, f);
                }) };
            case CYCLOPS -> new Blow[] {
                Blow.of("swing", 27, 12, 0, 6, 36, (b, t, n) -> swing(b, 7.5, b.harm(), 1.8)),
                Blow.of("pound", 33, 15, 0, 7, 90, (b, t, n) -> pound(b, 4, 6.5, b.harm() * 1.2, 1.2, 3.4)),
                Blow.of("throw", 31, 16, 7, 44, 110, (b, t, n) -> rock(b, t, 1.1, 2.4, b.harm() * 1.1, 0)),
                Blow.of("stomp", 30, 14, 0, 9, 140, (b, t, n) -> {
                    pound(b, 1, 9, b.harm() * 0.7, 0.8, 1.5);
                    Harm.fx(b, Fx.RIPPLE, b.position(), Vec3.ZERO, 13, 26, 0, 0, 10);
                }) };
            case HYDRA -> new Blow[] {
                new Blow("bite", 40, new int[] { 9, 15, 21, 27, 33 }, 0, 7, 40, (b, t, n) -> {
                    Vec3 q = t == b ? Harm.ahead(b, 5) : t.position();
                    if (q.distanceTo(b.position()) < 11) {
                        Harm.blow(b, q.add(0, 0.6, 0), 1.9, b.harm() * 0.75, 0.5);
                        Harm.sound(b, SoundEvents.EVOKER_FANGS_ATTACK, q, 1.6, 0.7);
                    }
                }),
                Blow.of("breath", 48, 12, 4, 24, 130, (b, t, n) -> breath(b, t, 0.75, 24, 0x9BE05A, 0x4A7A2A, 5, 0, e -> {
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                })),
                Blow.of("slam", 34, 16, 0, 9, 120, (b, t, n) -> pound(b, 5, 7, b.harm() * 1.1, 1.3, 3)) };
            case MEDUSA -> new Blow[] {
                Blow.of("claw", 24, 10, 0, 3, 24, (b, t, n) -> {
                    swing(b, 3.6, b.harm(), 0.5);
                    t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                }),
                // don't look
                new Blow("gaze", 60, new int[] { 14, 20, 26, 32, 38, 44, 50 }, 0, 26, 130, (b, t, n) -> {
                    Vec3 e = b.getEyePosition(), to = t.getEyePosition().subtract(e).normalize();
                    Harm.fx(b, Fx.BEAM, e, t.getEyePosition(), 0.7, 7, 0xA8F07A, 0xE8FFD0, 0);
                    if (n == 0) {
                        Harm.sound(b, SoundEvents.ELDER_GUARDIAN_CURSE, b.position(), 1.5, 1.4);
                    }
                    if (b.hasLineOfSight(t) && (!(t instanceof Player) || t.getLookAngle().dot(to) < -0.15)) {
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, Math.min(6, n + 1)));
                        t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 2));
                        t.invulnerableTime = 0;
                        t.hurt(b.level().damageSources().mobAttack(b), 3 + n);
                        Harm.fx(b, Fx.SPRAY, t.position().add(0, 1, 0), new Vec3(0, 0.1, 0), 0.3, 24, 0xB0B0A8, 7, 14);
                    }
                }),
                new Blow("shoot", 34, new int[] { 23 }, 6, 34, 50, (b, t, n) -> {
                    Vec3 a = b.getEyePosition(), to = t.position().add(0, t.getBbHeight() * 0.5, 0);
                    int life = Math.max(1, (int) (a.distanceTo(to) / 2.6));
                    Harm.fx(b, Fx.PROP, a, to, 1.2, life, 0x9BE05A, 20, 6);
                    Harm.sound(b, SoundEvents.ARROW_SHOOT, a, 1.5, 0.9);
                    Act.later(level(b), b, life, () -> {
                        if (t.position().distanceTo(to) < 2.6) {
                            t.hurt(b.level().damageSources().mobAttack(b), (float) b.harm());
                            t.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
                        }
                    });
                }) };
            case CERBERUS -> new Blow[] {
                new Blow("bite", 30, new int[] { 8, 14, 20 }, 0, 3.4, 22, (b, t, n) -> {
                    Harm.blow(b, Harm.ahead(b, 3).add(0, 1, 0), 2.3, b.harm() * 0.7, 0.4);
                    Harm.sound(b, SoundEvents.EVOKER_FANGS_ATTACK, b.position(), 1.6, 0.6);
                }),
                Blow.of("pounce", 32, 9, 5, 20, 70, (b, t, n) -> {
                    leap(b, t, 0.62);
                    Act.later(level(b), b, 14, () -> pound(b, 1, 5, b.harm(), 1.1, 2));
                }),
                Blow.of("breath", 48, 10, 3, 24, 110, (b, t, n) -> breath(b, t, 0.75, 24, 0x46F0C8, 0x5B4A86, 6, 2, e -> e.setSecondsOnFire(6))) };
            case HARPY -> new Blow[] {
                Blow.of("claw", 20, 8, 0, 2.6, 20, (b, t, n) -> {
                    swing(b, 2.6, b.harm(), 0.4);
                    Harm.shove(t, new Vec3(0, 0.5, 0));
                }),
                new Blow("shoot", 26, new int[] { 10, 13, 16 }, 5, 26, 70, (b, t, n) -> {
                    Vec3 a = b.position().add(0, 1.2, 0), to = t.position().add(b.getRandom().nextGaussian() * 0.6, t.getBbHeight() * 0.5, b.getRandom().nextGaussian() * 0.6);
                    int life = Math.max(1, (int) (a.distanceTo(to) / 2.2));
                    Harm.fx(b, Fx.PROP, a, to, 0.7, life, 0xD8D0C0, 14, 14);
                    Harm.sound(b, SoundEvents.PHANTOM_FLAP, a, 1.4, 1.7);
                    Act.later(level(b), b, life, () -> Harm.blow(b, to, 1.2, b.harm() * 0.6, 0.2));
                }) };
            case LION -> new Blow[] {
                Blow.of("bite", 26, 9, 0, 2.6, 18, (b, t, n) -> swing(b, 3.2, b.harm(), 0.5)),
                Blow.of("pounce", 32, 9, 4, 17, 54, (b, t, n) -> {
                    leap(b, t, 0.55);
                    Act.later(level(b), b, 12, () -> pound(b, 1, 3.6, b.harm() * 1.2, 0.9, 1.2));
                }) };
            case KRONOS -> new Blow[] {
                // the scythe that cut the sky
                Blow.of("swing", 54, 25, 0, 26, 90, (b, t, n) -> {
                    Vec3 f = Harm.ahead(b, 1).subtract(b.position()), c = b.position().add(0, 3, 0);
                    Harm.fx(b, Fx.SLASH, c, f, 34, 22, 0xD8B45A, 0x7A5AC0, 6);
                    for (LivingEntity e : Harm.near(b, b.position(), 33)) {
                        if (e.position().subtract(b.position()).multiply(1, 0, 1).normalize().dot(f) > 0 && e.getY() < b.getY() + 14) {
                            e.hurt(b.level().damageSources().mobAttack(b), (float) b.harm());
                            Harm.shove(e, f.scale(1.8).add(0, 0.9, 0));
                        }
                    }
                    for (int i = -4; i <= 4; i++) {
                        Ruin.topple(level(b), ground(b, b.position().add(f.yRot(i * 0.3f).scale(24))), 9, 0.7, 1.3);
                    }
                    Harm.sound(b, Reg.BOOM.get(), b.position(), 9, 0.9);
                }),
                Blow.of("pound", 66, 30, 0, 30, 170, (b, t, n) -> titanSlam(b, 14, 17)),
                Blow.of("cast", 80, 38, 0, 70, 360, (b, t, n) -> {
                    // time stops
                    Harm.sound(b, Reg.GATE.get(), b.position(), 12, 0.6);
                    Harm.fx(b, Fx.DOME, b.position(), Vec3.ZERO, 54, 120, 0x7A5AC0, 0xD8B45A, 0);
                    Harm.fx(b, Fx.SKY, b.position(), Vec3.ZERO, 0.8, 130, 0x3A2A5A, 0, 0);
                    for (LivingEntity e : Harm.near(b, b.position(), 54)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 5));
                        e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 5));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    }
                }) };
            case ATLAS -> new Blow[] {
                Blow.of("pound", 66, 30, 0, 30, 90, (b, t, n) -> titanSlam(b, 14, 20)),
                Blow.of("throw", 62, 32, 14, 110, 90, (b, t, n) -> rock(b, t, 1.05, 7, b.harm() * 1.4, 0)),
                Blow.of("stomp", 60, 28, 0, 40, 200, (b, t, n) -> {
                    // the world shakes on its shoulders
                    titanSlam(b, 3, 12);
                    Harm.fx(b, Fx.RIPPLE, b.position(), Vec3.ZERO, 48, 60, 0, 0, 34);
                    Harm.sound(b, Reg.QUAKE.get(), b.position(), 14, 0.7);
                    Ruin.quake(level(b), b.position(), 42, 11);
                    Act.run(level(b), b, 50, x -> {
                        if (x % 2 == 0) {
                            double ring = x * 0.95;
                            for (LivingEntity e : Harm.near(b, b.position(), 50)) {
                                double d = e.position().multiply(1, 0, 1).distanceTo(b.position().multiply(1, 0, 1));
                                if (Math.abs(d - ring) < 2.4 && e.onGround()) {
                                    e.hurt(b.level().damageSources().mobAttack(b), (float) (b.harm() * 0.5));
                                    Harm.shove(e, new Vec3(0, 1.1, 0));
                                }
                            }
                        }
                        return true;
                    });
                }) };
            case HYPERION -> new Blow[] {
                Blow.of("swing", 54, 25, 0, 22, 80, (b, t, n) -> {
                    Vec3 f = Harm.ahead(b, 1).subtract(b.position());
                    Harm.fx(b, Fx.SLASH, b.position().add(0, 4, 0), f, 28, 20, 0xFFC45A, 0xFF6A1C, -12);
                    Harm.blow(b, Harm.ahead(b, 12), 14, b.harm(), 1.8);
                    Ruin.burn(level(b), Harm.ahead(b, 14), 14, 0.35, false);
                    Ruin.topple(level(b), Harm.ahead(b, 14), 14, 0.5, 1.2);
                    Harm.sound(b, Reg.BOOM.get(), b.position(), 9, 1);
                }),
                new Blow("beam", 96, new int[] { 24, 28, 32, 36, 40, 44, 48, 52, 56, 60, 64, 68, 72 }, 8, 110, 200, (b, t, n) -> {
                    // light, from the one the light came from
                    Vec3 a = b.position().add(0, 27, 0).add(Harm.ahead(b, 4).subtract(b.position())), to = ground(b, t.position());
                    Harm.fx(b, Fx.BEAM, a, to, 3.4, 6, 0xFFE9A8, 0xFF9A3C, 0);
                    Harm.fx(b, Fx.BLAST, to.add(0, 1, 0), Vec3.ZERO, 7, 24, 0, 0, 0);
                    Harm.blow(b, to, 5, b.harm() * 0.35, 0.5);
                    Harm.near(b, to, 6).forEach(e -> e.setSecondsOnFire(6));
                    Harm.break_(b, to, 3, 12, 1);
                    Harm.shake(b, to, 0.9, 6, 40);
                    b.face(t, 4);
                    if (n % 3 == 0) {
                        Harm.sound(b, SoundEvents.WARDEN_SONIC_BOOM, to, 5, 1.2);
                    }
                }),
                Blow.of("cast", 80, 38, 0, 80, 420, (b, t, n) -> {
                    for (int i = 0; i < 12; i++) {
                        Vec3 to = ground(b, t.position().add(b.getRandom().nextGaussian() * 18, 0, b.getRandom().nextGaussian() * 18));
                        Act.later(level(b), b, i * 6, () -> {
                            Harm.fx(b, Fx.PROP, to.add(9, 60, 6), to, 3.2, 26, 0xFF8A2A, 4, BOULDER);
                            Act.later(level(b), b, 26, () -> {
                                Harm.fx(b, Fx.BLAST, to.add(0, 2, 0), Vec3.ZERO, 9, 36, 0, 0, 0);
                                Harm.blow(b, to, 7, b.harm() * 0.8, 1.6);
                                Harm.shake(b, to, 1.6, 16, 60);
                                Harm.sound(b, Reg.BOOM.get(), to, 8, 0.9);
                                Harm.break_(b, to, 5, 12, 1);
                                Ruin.topple(level(b), to, 9, 0.6, 1.2);
                            });
                        });
                    }
                }) };
        };
    }

    private static void titanSlam(Beast b, double ahead, double r) {
        Vec3 at = ground(b, Harm.ahead(b, ahead));
        Harm.blow(b, at, r, b.harm() * 1.2, 2.2);
        Harm.fx(b, Fx.SHOCK, at, Vec3.ZERO, r * 2, 30, 0xE8DCC8, 0, 0);
        Harm.fx(b, Fx.RIPPLE, at, Vec3.ZERO, r * 1.6, 40, 0, 0, 24);
        Harm.fx(b, Fx.CRACK, at, Vec3.ZERO, r, 160, 0x7A5AC0, 0, 0);
        Harm.fx(b, Fx.BLAST, at.add(0, 2, 0), Vec3.ZERO, r * 0.8, 40, 0, 0, 2);
        Harm.shake(b, at, 3.6, 36, 110);
        Harm.sound(b, Reg.BOOM.get(), at, 14, 0.6);
        Harm.break_(b, at, r * 0.45, 12, 0);
        Ruin.topple(level(b), at, r * 1.4, 0.8, 1.2);
    }

    private Blows() {
    }
}
