package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Athena, Apollo, Artemis, Ares and Aphrodite. */
final class PowersTwo {
    private static final int WHITE = 0xFFFFFF;

    // --- Athena --------------------------------------------------------------------------------------------------------------

    static final Power[] ATHENA = {
        Power.of("hurl", 16, 10, 16, c -> {
            Vec3 a = c.hand(), way = c.look(), to = c.wall(100);
            int life = Moves.flight(a, to, 3.4);
            c.fx(Fx.PROP, a, to, 2.4, life, 0xF4D98A, 60, Moves.SPEAR);
            c.sound(SoundEvents.TRIDENT_THROW, a, 2, 0.9);
            // it goes through everyone in the way
            java.util.Set<Integer> hit = new java.util.HashSet<>();
            c.act(life + 1, t -> {
                Vec3 q = a.add(way.scale(Math.min(t * 3.4, a.distanceTo(to))));
                for (LivingEntity e : c.foes(q, 2.4)) {
                    if (hit.add(e.getId())) {
                        c.hurt(e, 24);
                        c.fx(Fx.BLAST, e.position().add(0, 1, 0), 1.6, 12, 4);
                        c.shove(e, way.scale(0.7));
                    }
                }
                if (t == life) {
                    c.fx(Fx.SHOCK, c.ground(to), 6, 14);
                    c.sound(SoundEvents.TRIDENT_HIT_GROUND, to, 3, 0.6);
                    c.hurt(to, 4, 14, 0.8);
                    c.shake(to, 0.5, 8, 26);
                    Ruin.crater(c.level, to, 2.2, 0.8, 12, 0);
                }
                return true;
            });
        }),
        Power.of("fan", 6, 16, 150, c -> {
            Divine d = Divine.of(c.p);
            d.ward = 130;
            c.sound(SoundEvents.SHIELD_BLOCK, c.p.position(), 2, 0.6);
            c.fx(Fx.PROP, c.p.position(), Vec3.ZERO, 1.7, 130, 0xF4D98A, 8, Moves.SHIELD + Moves.HOLD);
            Net.clip(c.p, "guard", 110);
            // the Gorgon's face is on it: whoever is in front turns to stone
            c.act(130, t -> {
                Vec3 f = c.look();
                if (t % 6 == 0) {
                    for (LivingEntity e : c.foes(c.p.position(), 17)) {
                        Vec3 w = e.position().subtract(c.p.position()).normalize();
                        if (w.dot(f) < 0.72) {
                            continue;
                        }
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 9);
                        c.hurt(e, 6);
                        c.spray(e.position().add(0, 1, 0), new Vec3(0, 0.2, 0), 14, 8, 0.2, 30, 0xB8B8B8);
                        if (e.isDeadOrDying() || e.getHealth() < 4 && e.getMaxHealth() < 60) {
                            statue(c, e);
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("point", 9, 26, 260, c -> {
            Vec3 f = c.ahead(), s = c.side();
            c.sound(Reg.HORN.get(), c.p.position(), 5, 1);
            for (int i = 0; i < 10; i++) {
                Vec3 at = c.ground(c.p.position().add(f.scale(3.5 + i / 5 * 2)).add(s.scale((i % 5 - 2) * 1.7)).add(0, 2, 0));
                c.later(i % 5, () -> {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 7, 0), 0.6, 20);
                    Ally.call(c.p, Ally.HOPLITE, at, 900);
                });
            }
        }),
        Power.of("dash", 2, 10, 26, c -> {
            c.sound(SoundEvents.PHANTOM_FLAP, c.p.position(), 2, 1.6);
            c.fx(Fx.GHOST, c.p.position(), Vec3.ZERO, 1, 24, 0xF4D98A, 0, c.p.getId());
            // the owl sees everything
            c.foes(c.p.position(), 50).forEach(e -> c.give(e, MobEffects.GLOWING, 300, 0));
            Moves.dash(c, 1.8, 15, 18, 1.2, at -> c.spray(at, new Vec3(0, 0, 0), 6, 3, 0.2, 40, 0xFFF4D8));
        }),
        Power.of("judge", 33, 60, 700, c -> c.sky(c.p.position(), 0.7, 220, 0x5A5030), c -> {
            Vec3 at = c.spot(100);
            c.fx(Fx.PILLAR, at, new Vec3(0, 90, 0), 5, 46);
            c.fx(Fx.PROP, at.add(0, 95, 0), at, 17, 34, 0xF4D98A, 150, Moves.SPEAR + Moves.FALL);
            c.sound(Reg.CHOIR.get(), at, 10, 1.1);
            c.later(34, () -> {
                c.fx(Fx.SHOCK, at, 44, 34);
                c.fx(Fx.RIPPLE, at, 34, 44, 28);
                c.fx(Fx.CRACK, at, 20, 200);
                c.fx(Fx.BLAST, at.add(0, 2, 0), 15, 40, 4);
                c.fx(Fx.BLAST, at.add(0, 1, 0), 18, 60, 2);
                c.flash(at, 1.2, 18, 130, 0xFFF4D0);
                c.shake(at, 4, 46, 130);
                c.sound(Reg.BOOM.get(), at, 16, 0.55);
                c.hurt(at, 24, 85, 2.8);
                Ruin.crater(c.level, at, 12, 0.7, 50, 0);
                Ruin.topple(c.level, at, 30, 0.8, 1.6);
            });
        }) };

    /** What's left of someone who looked. */
    static void statue(Cast c, LivingEntity e) {
        BlockPos q = e.blockPosition();
        if (Ruin.allowed(c.level)) {
            for (int i = 0; i < Math.max(1, Math.round(e.getBbHeight())); i++) {
                if (c.level.getBlockState(q.above(i)).canBeReplaced()) {
                    Ruin.put(c.level, q.above(i), (i == 0 ? Blocks.ANDESITE_WALL : Blocks.CHISELED_STONE_BRICKS).defaultBlockState(), 3);
                }
            }
        }
        c.sound(SoundEvents.STONE_PLACE, e.position(), 2, 0.6);
        c.hurt(e, 200);
    }

    // --- Apollo --------------------------------------------------------------------------------------------------------------

    static final Power[] APOLLO = {
        Power.of("bow", 23, 12, 20, c -> {
            Vec3 a = c.hand(), to = c.aim(120);
            LivingEntity e = c.target(120, 1.6);
            c.fx(Fx.ORB, a, to, 1.1, Moves.flight(a, to, 4), 0xFFD25A, 0, 0);
            c.sound(SoundEvents.ARROW_SHOOT, a, 3, 0.6);
            Moves.hurl(c, a, to, e, 4, 1.4, w -> {
                c.fx(Fx.BLAST, w, 6.5, 30, 0);
                c.fx(Fx.SHOCK, c.ground(w), 9, 18);
                c.flash(w, 0.4, 8, 40, 0xFFE9A8);
                c.shake(w, 1, 12, 40);
                c.sound(Reg.BOOM.get(), w, 6, 1.2);
                c.hurt(w, 6, 28, 1.2);
                c.foes(w, 6).forEach(x -> x.setSecondsOnFire(8));
                Ruin.crater(c.level, w, 3.6, 0.8, 9, 1);
                Ruin.burn(c.level, w, 6, 0.4, false);
            });
        }),
        Power.of("bless", 20, 16, 130, c -> {
            Vec3 at = c.p.position();
            c.flash(at, 1.3, 26, 60, 0xFFF6D8);
            c.fx(Fx.DOME, at, Vec3.ZERO, 26, 20, 0xFFE9A8, 0xFFC53D, 0);
            c.fx(Fx.SHOCK, at, 28, 22, 1);
            c.fx(Fx.PILLAR, at, new Vec3(0, 50, 0), 4, 40);
            c.sound(Reg.CHOIR.get(), at, 5, 1.3);
            for (LivingEntity e : c.foes(at, 30)) {
                c.hurt(e, e.isInvertedHealAndHarm() ? 45 : 14);
                e.setSecondsOnFire(e.isInvertedHealAndHarm() ? 12 : 4);
                c.give(e, MobEffects.BLINDNESS, 160, 0);
                c.give(e, MobEffects.GLOWING, 160, 0);
                Minds.lose(c, e, 100);
            }
            if (c.level.isRaining()) {
                c.level.setWeatherParameters(6000, 0, false, false);
            }
        }),
        Power.of("fan", 4, 16, 220, c -> {
            Net.clip(c.p, "lyre", 100);
            c.sound(Reg.LYRE.get(), c.p.position(), 3, 1);
            c.act(100, t -> {
                if (t % 10 == 0) {
                    c.fx(Fx.SHOCK, c.p.position(), 9, 18, 1);
                    c.spray(c.p.position().add(0, 1.4, 0), new Vec3(0, 0.5, 0), 13, 8, 0.4, 40, 0xFFE28A);
                    c.level.getEntitiesOfClass(LivingEntity.class, c.p.getBoundingBox().inflate(18), e -> !(e instanceof Enemy)).forEach(e -> {
                        e.heal(5);
                        c.give(e, MobEffects.REGENERATION, 100, 1);
                        c.give(e, MobEffects.ABSORPTION, 300, 1);
                    });
                    // monsters stop to listen
                    c.foes(c.p.position(), 18).stream().filter(e -> e instanceof Enemy).forEach(e -> {
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 6);
                        Minds.lose(c, e, 16);
                    });
                }
                for (LivingEntity e : c.foes(c.p.position(), 18)) {
                    if (e instanceof Enemy && e instanceof Mob m && !(e instanceof com.theomachy.entity.Titan)) {
                        Minds.mute(m);
                    }
                }
                return true;
            });
        }),
        Power.of("bow", 23, 20, 170, c -> {
            Vec3 at = c.spot(70);
            c.fx(Fx.RAIN, at, Vec3.ZERO, 11, 70, 0xFFD25A, 90, 0);
            c.sound(SoundEvents.ARROW_SHOOT, c.p.position(), 4, 0.5);
            c.act(110, t -> {
                if (t > 12 && t < 70 && t % 4 == 0) {
                    c.hurt(at.add(0, 1, 0), 11, 9, 0.1);
                    c.sound(SoundEvents.ARROW_HIT, c.about(at, 10), 1.5, 0.8);
                }
                if (t > 20 && t % 10 == 0) {
                    // and the plague he sent on the Greeks at Troy
                    c.fx(Fx.BLAST, c.about(at, 9).add(0, 1, 0), 6, 50, 2);
                    for (LivingEntity e : c.foes(at, 12)) {
                        c.give(e, e.isInvertedHealAndHarm() ? MobEffects.WITHER : MobEffects.POISON, 120, 2);
                        c.give(e, MobEffects.WEAKNESS, 120, 1);
                    }
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 700, c -> c.sky(c.p.position(), 0.9, 260, 0xC8641C), c -> {
            Vec3 at = c.spot(100);
            c.fx(Fx.SUN, at.add(0, 70, 0), at.add(0, 5, 0), 8, 170, 0xFFE28A, 0xFF7A1C, 0);
            c.sound(Reg.CHOIR.get(), at, 12, 0.7);
            c.act(170, t -> {
                double near = Math.min(1, t / 110.0);
                if (t > 40 && t % 8 == 0) {
                    for (LivingEntity e : c.foes(at, 16 + 14 * near)) {
                        e.setSecondsOnFire(10);
                        c.hurt(e, 6 + 8 * near);
                    }
                    Ruin.burn(c.level, at, 14 + 12 * near, 0.10 + 0.18 * near, false);
                }
                if (t == 118) {
                    c.sound(Reg.BOOM.get(), at, 12, 0.7);
                    c.shake(at, 2.4, 60, 110);
                    Ruin.crater(c.level, at, 11, 0.8, 50, 1);
                }
                if (t == 160) {
                    c.fx(Fx.BLAST, at.add(0, 6, 0), 26, 56, 0);
                    c.fx(Fx.SHOCK, at, 48, 36);
                    c.fx(Fx.RIPPLE, at, 36, 44, 22);
                    c.flash(at, 1.6, 26, 160, 0xFFE9B0);
                    c.shake(at, 4.4, 50, 140);
                    c.sound(Reg.BOOM.get(), at, 16, 0.45);
                    c.hurt(at, 30, 90, 3);
                    Ruin.crater(c.level, at, 14, 0.7, 50, 1);
                    Ruin.topple(c.level, at, 34, 0.7, 1.6);
                    Ruin.burn(c.level, at, 30, 0.35, false);
                }
                return true;
            });
        }) };

    // --- Artemis -------------------------------------------------------------------------------------------------------------

    static final Power[] ARTEMIS = {
        Power.of("bow", 23, 8, 12, c -> {
            Vec3 a = c.hand();
            LivingEntity e = c.target(110, 3);
            c.sound(SoundEvents.ARROW_SHOOT, a, 2, 1.2);
            for (int i = -1; i <= 1; i++) {
                Vec3 to = e != null ? e.position().add(0, e.getBbHeight() * 0.6, 0) : c.wall(110).add(c.side().scale(i * 3));
                Vec3 from = a.add(c.side().scale(i * 0.5));
                c.fx(Fx.PROP, from, to, 1.2, Moves.flight(from, to, 4), 0xDCEBFF, 24, Moves.ARROW);
                Moves.hurl(c, from, to, e, 4, 1.2, w -> {
                    c.hurt(w, 1.8, 13, 0.2);
                    c.fx(Fx.BLAST, w, 1.3, 12, 3);
                    c.spray(w, new Vec3(0, 0.6, 0), 13, 6, 0.3, 26, 0xDCEBFF);
                    Ruin.smash(c.level, w, 1.3, 3, c.look());
                });
            }
        }),
        Power.of("point", 9, 24, 280, c -> {
            c.sound(SoundEvents.WOLF_HOWL, c.p.position(), 6, 0.8);
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                Vec3 at = c.ground(c.p.position().add(Math.cos(a) * 3.5, 2, Math.sin(a) * 3.5));
                c.fx(Fx.PILLAR, at, new Vec3(0, 6, 0), 0.7, 24);
                Ally.call(c.p, Ally.WOLF, at, 1000);
            }
        }),
        Power.of("leap", 4, 8, 22, c -> {
            Vec3 a = c.p.position(), way = c.look();
            LivingEntity e = c.target(36, 3);
            // behind them, before they know it
            Vec3 b = e != null ? e.position().subtract(e.getLookAngle().multiply(1, 0, 1).normalize().scale(2)) : c.ground(c.wall(30).subtract(way.scale(1.4)));
            c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 26, 0xDCEBFF, 0, c.p.getId());
            c.fx(Fx.SLASH, b.add(0, 1.2, 0), way, 4, 12, 0xDCEBFF, 0x9DB8E8, 30);
            c.spray(a.add(0, 1, 0), Vec3.ZERO, 13, 22, 0.4, 30, 0xDCEBFF);
            c.p.teleportTo(b.x, b.y, b.z);
            c.p.fallDistance = 0;
            c.sound(SoundEvents.ENDERMAN_TELEPORT, b, 1, 1.7);
            c.spray(b.add(0, 1, 0), Vec3.ZERO, 13, 22, 0.4, 30, 0xDCEBFF);
            if (e != null) {
                c.hurt(e, 24);
            }
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 80, 2);
        }),
        Power.of("scoop", 13, 16, 120, c -> {
            Vec3 at = c.spot(46);
            c.fx(Fx.ROOTS, at, Vec3.ZERO, 9, 130, 0x8FB0A0, 0x4A5A50, 20);
            c.fx(Fx.SHOCK, at, 11, 18);
            c.sound(SoundEvents.CROSSBOW_LOADING_END, at, 3, 0.6);
            for (LivingEntity e : c.foes(at, 10)) {
                c.hurt(e, 14);
                Moves.root(c, e, 130);
                c.give(e, MobEffects.GLOWING, 200, 0);
            }
        }),
        Power.of("storm", 28, 60, 700, c -> c.sky(c.p.position(), 0.95, 280, 0x0E1626), c -> {
            Vec3 at = c.spot(90);
            c.fx(Fx.PROP, at.add(0, 72, 0), at.add(0, 0, 0), 15, 200, 0xE8F2FF, 30, Moves.MOON + Moves.FALL);
            c.fx(Fx.RAIN, at, Vec3.ZERO, 28, 170, 0xDCEBFF, 420, 1);
            c.sound(Reg.CHOIR.get(), at, 10, 1.4);
            c.act(210, t -> {
                if (t > 14 && t < 184 && t % 4 == 0) {
                    for (int i = 0; i < 3; i++) {
                        Vec3 q = c.ground(c.about(at, 26).add(0, 12, 0));
                        c.hurt(q, 4, 13, 0.2);
                        Ruin.smash(c.level, q.add(0, 0.4, 0), 1.7, 3.5, new Vec3(0, -1, 0));
                        c.sound(SoundEvents.TRIDENT_HIT, q, 2, 1.6);
                    }
                }
                if (t == 200) {
                    c.fx(Fx.SHOCK, at, 42, 32);
                    c.fx(Fx.RIPPLE, at, 32, 40, 22);
                    c.fx(Fx.BLAST, at.add(0, 3, 0), 16, 40, 3);
                    c.flash(at, 1.2, 22, 140, 0xE8F2FF);
                    c.shake(at, 3.6, 46, 120);
                    c.sound(Reg.BOOM.get(), at, 14, 0.7);
                    c.hurt(at, 26, 70, 2.4);
                    Ruin.crater(c.level, at, 11, 0.7, 50, 0);
                    Ruin.topple(c.level, at, 28, 0.7, 1.4);
                }
                return true;
            });
        }) };

    // --- Ares ----------------------------------------------------------------------------------------------------------------

    static void cleave(Cast c, double reach, double harm, int tilt, float size) {
        Vec3 at = c.p.position().add(0, 1.2, 0), f = c.look();
        c.fx(Fx.PROP, at, f, size, 11, 0xFF6A2A, tilt, Moves.SWORD + Moves.SWING);
        c.fx(Fx.SLASH, at, f, reach, 13, 0xFF5A2A, 0xC4281F, tilt);
        c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 4, 0.45);
        c.sound(SoundEvents.IRON_GOLEM_ATTACK, at, 2, 0.6);
        for (LivingEntity e : c.foes(at, reach + 1)) {
            if (e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(at).normalize().dot(f) > 0.1) {
                c.hurt(e, harm);
                c.shove(e, f.scale(0.9).add(0, 0.35, 0));
                c.fx(Fx.BLAST, e.position().add(0, e.getBbHeight() * 0.5, 0), 1.4, 12, 0);
            }
        }
        for (int i = -3; i <= 3; i++) {
            Vec3 d = f.yRot(i * 0.24f);
            Ruin.smash(c.level, at.add(d.scale(reach * 0.75)), reach * 0.26, 5, d);
        }
        c.shake(at, 0.6, 8, 20);
    }

    static final Power[] ARES = {
        Power.of("slash", 12, 10, 20, c -> {
            cleave(c, 8, 24, 25, 2.6f);
            c.later(9, () -> {
                Net.clip(c.p, "slash2");
                c.later(8, () -> cleave(c, 9, 26, -30, 2.8f));
            });
        }),
        Power.of("judge", 33, 20, 140, c -> {
            Vec3 at = c.spot(70);
            c.fx(Fx.RAIN, at, Vec3.ZERO, 10, 50, 0xFF8A3C, 44, 2);
            c.sound(Reg.HORN.get(), c.p.position(), 5, 0.8);
            c.act(66, t -> {
                if (t > 12 && t < 62 && t % 2 == 0) {
                    Vec3 q = c.ground(c.about(at, 10).add(0, 8, 0));
                    c.hurt(q, 3.2, 14, 0.5);
                    c.sound(SoundEvents.TRIDENT_HIT_GROUND, q, 3, 0.7);
                    c.shake(q, 0.5, 5, 24);
                    Ruin.crater(c.level, q, 1.7, 1.1, 7, 0);
                }
                return true;
            });
        }),
        Power.of("dash", 3, 14, 46, c -> {
            c.sound(SoundEvents.RAVAGER_ROAR, c.p.position(), 3, 0.8);
            c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 1.6, 26, 0xFF6A2A, 0xC4281F, c.p.getId());
            Moves.dash(c, 1.7, 24, 24, 12, at -> {
                c.spray(at.subtract(0, 0.8, 0), new Vec3(0, 0.6, 0), 1, 5, 0.3, 34, WHITE);
                c.shake(at, 0.7, 5, 22);
            });
        }),
        Power.of("fury", 19, 22, 420, c -> {
            Divine.of(c.p).rage = 400;
            c.sound(Reg.ROAR.get(), c.p.position(), 5, 1);
            c.fx(Fx.SHOCK, c.p.position(), 14, 18);
            c.fx(Fx.BLAST, c.p.position().add(0, 1, 0), 4.5, 26, 0);
            c.shake(c.p.position(), 1.4, 24, 30);
            c.hurt(c.p.position(), 9, 10, 1.4);
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 400, 1);
            c.give(c.p, MobEffects.DAMAGE_BOOST, 400, 2);
            c.give(c.p, MobEffects.DAMAGE_RESISTANCE, 400, 1);
        }),
        Power.of("slam", 17, 60, 700, c -> c.sky(c.p.position(), 0.8, 200, 0x3A0E08), c -> {
            // a sword the size of a tower comes down where he points
            Vec3 at = c.p.position().add(c.ahead().scale(3)), f = c.ahead();
            c.fx(Fx.PROP, at, f, 22, 30, 0xFF6A2A, 90, Moves.SWORD + Moves.SWING);
            c.sound(Reg.HORN.get(), at, 8, 0.6);
            c.later(20, () -> {
                c.flash(at, 1, 14, 90, 0xFF9A5A);
                c.shake(at, 4, 44, 120);
                c.sound(Reg.BOOM.get(), at, 16, 0.6);
                c.sound(Reg.QUAKE.get(), at, 10, 0.9);
                c.act(26, t -> {
                    for (int k = 0; k < 2; k++) {
                        double d = (t * 2 + k) * 1.1;
                        Vec3 q = c.ground(at.add(f.scale(d)).add(0, 5, 0));
                        c.hurt(q, 6, 62, 1.8);
                        if (k == 0) {
                            c.fx(Fx.BLAST, q.add(0, 1.5, 0), 7, 30, 0);
                            c.fx(Fx.DEBRIS, q, new Vec3(0, 1, 0), 0.9, 90, 0, 12, Block.getId(Ruin.under(c.level, q)));
                        }
                        Ruin.crater(c.level, q, 4.2, 1.2, 50, 1);
                        Ruin.topple(c.level, q, 11, 0.5, 1.3);
                    }
                    return true;
                });
                c.fx(Fx.SHOCK, at.add(f.scale(24)), 34, 30);
                c.fx(Fx.RIPPLE, at.add(f.scale(24)), 28, 40, 18);
            });
        }) };

    // --- Aphrodite -----------------------------------------------------------------------------------------------------------

    /** Turn one against another. */
    static void turn(Cast c, List<LivingEntity> l, int ticks) {
        for (LivingEntity e : l) {
            if (e instanceof Mob m) {
                LivingEntity worst = null;
                for (LivingEntity o : c.foes(e.position(), 22)) {
                    if (o != e && (worst == null || c.r.nextInt(3) == 0)) {
                        worst = o;
                    }
                }
                if (worst == null) {
                    // there's nobody left to turn on
                    Minds.lose(c, m, ticks);
                } else {
                    LivingEntity w = worst;
                    Minds.spite(c, m, w, ticks);
                    // even the ones that don't know how to fight
                    c.act(ticks, t -> {
                        if (!m.isAlive() || !Minds.spites(m, w)) {
                            return false;
                        }
                        if (!w.isAlive()) {
                            // that one's done for: the next
                            turn(c, List.of(m), ticks - t);
                            return false;
                        }
                        Minds.watch(m);
                        if (t % 10 == 0) {
                            Minds.aim(m, w);
                            m.getNavigation().moveTo(w, 1.35);
                        }
                        if (t % 16 == 0 && m.distanceToSqr(w) < 7) {
                            w.invulnerableTime = 0;
                            w.hurt(c.level.damageSources().mobAttack(m), (float) (7 * c.might));
                            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        }
                        return true;
                    });
                }
            }
        }
    }

    static final Power[] APHRODITE = {
        Power.of("wave", 13, 8, 18, c -> {
            Vec3 a = c.hand();
            c.sound(SoundEvents.CHERRY_LEAVES_BREAK, a, 3, 0.7);
            for (int i = 0; i < 7; i++) {
                Vec3 to = c.eye().add(c.look().yRot((i - 3) * 0.07f).scale(46));
                LivingEntity e = c.target(46, 3);
                Vec3 goal = e != null ? e.position().add(0, e.getBbHeight() * 0.5, 0) : c.level.clip(new net.minecraft.world.level.ClipContext(c.eye(), to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, c.p)).getLocation();
                c.later(i, () -> {
                    c.fx(Fx.ORB, a, goal, 0.55, Moves.flight(a, goal, 2.8), 0xFF9CC0, 4, 0);
                    Moves.hurl(c, a, goal, e, 2.8, 1.2, w -> {
                        c.hurt(w, 1.6, 8, 0.1);
                        c.spray(w, new Vec3(0, 0.5, 0), 4, 9, 0.35, 50, WHITE);
                        Ruin.smash(c.level, w, 1, 2, c.look());
                    });
                });
            }
        }),
        Power.of("point", 9, 20, 200, c -> {
            List<LivingEntity> l = Moves.first(c.foes(c.aim(30), 16), 8);
            c.sound(Reg.LYRE.get(), c.p.position(), 2, 1.3);
            for (LivingEntity e : l) {
                c.fx(Fx.ORB, c.hand(), e.position().add(0, e.getBbHeight(), 0), 0.5, 14, 0xFF9CC0, 4, e.getId());
                c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 1200, 0xFF9CC0, 0xFFE0EC, e.getId());
                Ally.charm(c.p, e, 1200);
            }
        }),
        Power.of("bless", 20, 14, 200, c -> {
            Vec3 at = c.p.position().add(0, 1, 0);
            c.fx(Fx.VORTEX, c.p.position(), new Vec3(0, 6, 0), 5, 90, 0xFFFFFF, 0xFFE0EC, 1);
            c.spray(at, new Vec3(0, 1, 0), 6, 50, 0.6, 90, WHITE);
            c.sound(SoundEvents.PARROT_FLY, at, 3, 0.8);
            c.sound(Reg.CHOIR.get(), at, 2, 1.5);
            c.mend(c.p, 40);
            c.give(c.p, MobEffects.REGENERATION, 200, 2);
            Divine.of(c.p).ward = Math.max(Divine.of(c.p).ward, 90);
            c.level.getEntitiesOfClass(LivingEntity.class, c.p.getBoundingBox().inflate(14), e -> !(e instanceof Enemy)).forEach(e -> e.heal(24));
        }),
        Power.of("whirl", 12, 22, 150, c -> {
            Vec3 at = c.p.position().add(c.ahead().scale(8)), f = c.ahead();
            c.sound(SoundEvents.CHERRY_LEAVES_BREAK, at, 5, 0.5);
            for (int i = 0; i < 5; i++) {
                int k = i;
                c.later(i * 20, () -> c.fx(Fx.VORTEX, c.ground(at.add(f.scale(k * 6)).add(0, 4, 0)), new Vec3(0, 15, 0), 8, 40, 0xFF9CC0, 0xFFE0EC, 1));
            }
            c.act(110, t -> {
                Vec3 q = c.ground(at.add(f.scale(t * 0.3)).add(0, 4, 0));
                Moves.suck(c, q.add(0, 4, 0), 15, 0.14, 0.16);
                if (t % 5 == 0) {
                    c.hurt(q.add(0, 3, 0), 9, 8, 0);
                    Ruin.topple(c.level, q, 8, 0.35, 0.9);
                    Ruin.smash(c.level, q.add(0, 2, 0), 4, 1.2, new Vec3(0, 1, 0));
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 700, c -> c.sky(c.p.position(), 0.75, 320, 0x9A3E68), c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 42, 34);
            c.fx(Fx.BLAST, at.add(0, 5, 0), 16, 50, 6);
            c.fx(Fx.VORTEX, at, new Vec3(0, 24, 0), 30, 240, 0xFF9CC0, 0xFFE0EC, 1);
            c.sound(Reg.CHOIR.get(), at, 12, 1.2);
            c.sound(Reg.HEART.get(), at, 8, 1);
            List<LivingEntity> all = c.foes(at, 42);
            all.forEach(e -> c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.8, 240, 0xFF6A9C, 0xFFE0EC, e.getId()));
            // everyone wants to be the only one
            turn(c, all, 260);
            c.act(260, t -> {
                if (t % 26 == 13) {
                    c.sound(Reg.HEART.get(), at, 6, 1 + t / 400.0);
                    c.foes(at, 42).forEach(e -> c.hurt(e, 9));
                    c.fx(Fx.SHOCK, at, 30, 22);
                }
                if (t % 60 == 59) {
                    turn(c, c.foes(at, 42), 70);
                }
                return true;
            });
        }) };

    private PowersTwo() {
    }
}
