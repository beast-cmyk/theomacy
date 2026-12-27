package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Hephaestus, Hermes, Dionysus and Hestia. */
final class PowersThree {
    private static final int WHITE = 0xFFFFFF;

    // --- Hephaestus ----------------------------------------------------------------------------------------------------------

    static void bomb(Cast c, Vec3 from, Vec3 to, double size) {
        int life = Moves.flight(from, to, 1.1);
        c.fx(Fx.PROP, from, to, size, life, 0xFF8A2A, 6, Moves.BOULDER + Moves.SPIN);
        c.later(life, () -> {
            c.fx(Fx.BLAST, to.add(0, 1, 0), 4 + size * 1.6, 30, 0);
            c.sound(Reg.BOOM.get(), to, 5, 1.2);
            c.shake(to, 1, 12, 40);
            c.hurt(to, 5 + size, 24, 1.1);
            Ruin.crater(c.level, to, 2.6 + size * 0.7, 0.8, 12, 1);
            Ruin.topple(c.level, to, 6 + size, 0.55, 0.9);
            if (Ruin.allowed(c.level) && c.r.nextInt(3) == 0) {
                BlockPos q = BlockPos.containing(c.ground(to));
                if (c.level.getBlockState(q).canBeReplaced()) {
                    c.level.setBlock(q, Blocks.LAVA.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 2), 3);
                }
            }
        });
    }

    static final Power[] HEPHAESTUS = {
        Power.of("hurl", 16, 10, 20, c -> {
            Vec3 a = c.hand(), to = c.aim(56);
            LivingEntity e = c.target(56, 1.6);
            int life = Moves.flight(a, to, 2.2);
            c.fx(Fx.PROP, a, to, 2.1, life, 0xFF8A2A, 0, Moves.HAMMER + Moves.SPIN);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, a, 3, 0.5);
            Moves.hurl(c, a, to, e, 2.2, 1.8, w -> {
                c.fx(Fx.BLAST, w, 4.5, 24, 0);
                c.fx(Fx.SHOCK, c.ground(w), 9, 16);
                c.spray(w, new Vec3(0, 1, 0), 1, 40, 0.55, 46, WHITE);
                c.sound(SoundEvents.ANVIL_LAND, w, 5, 0.6);
                c.shake(w, 1.2, 14, 40);
                c.hurt(w, 5, 26, 1.4);
                c.foes(w, 5).forEach(x -> c.give(x, MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
                Ruin.crater(c.level, w, 3, 0.8, 14, 1);
                Ruin.topple(c.level, w, 6, 0.5, 1);
                // and it comes back
                c.fx(Fx.PROP, w, c.p.position().add(0, 1.2, 0), 2.1, Moves.flight(w, c.p.position(), 2.6), 0xFF8A2A, 0, Moves.HAMMER + Moves.SPIN);
            });
        }),
        Power.of("slam", 17, 20, 100, c -> {
            Vec3 at = c.p.position().add(c.ahead().scale(3)), f = c.ahead();
            c.sound(Reg.QUAKE.get(), at, 6, 1.3);
            c.shake(at, 1.8, 40, 50);
            c.fx(Fx.SHOCK, at, 10, 16);
            c.act(34, t -> {
                if (t % 3 == 0) {
                    Vec3 q = c.ground(at.add(f.scale(t * 1.0)).add(c.side().scale(Math.sin(t * 0.6) * 1.5)).add(0, 4, 0));
                    c.fx(Fx.PILLAR, q, new Vec3(0, 12, 0), 1.7, 34, 0xFFB04A, 0xFF5A1C, 1);
                    c.fx(Fx.CRACK, q, 4.5, 130, 0xFF7A1C, 0, 0);
                    c.fx(Fx.DEBRIS, q, new Vec3(0, 1, 0), 0.6, 80, 0, 8, Block.getId(Ruin.under(c.level, q)));
                    c.sound(SoundEvents.LAVA_EXTINGUISH, q, 3, 0.6);
                    c.hurt(q.add(0, 1, 0), 4.2, 22, 0.5);
                    c.foes(q, 4.2).forEach(e -> {
                        e.setSecondsOnFire(8);
                        c.shove(e, new Vec3(0, 0.9, 0));
                    });
                    Ruin.crater(c.level, q, 2.2, 1.1, 12, 1);
                    if (Ruin.allowed(c.level)) {
                        c.later(6, () -> {
                            BlockPos b = BlockPos.containing(c.ground(q.add(0, 1, 0))).below();
                            if (Ruin.gives(c.level, b, c.level.getBlockState(b), 50)) {
                                c.level.setBlock(b, (c.r.nextBoolean() ? Blocks.MAGMA_BLOCK : Blocks.LAVA).defaultBlockState(), 3);
                            }
                        });
                    }
                }
                return true;
            });
        }),
        Power.of("pound", 15, 34, 500, c -> {
            Vec3 at = c.ground(c.p.position().add(c.ahead().scale(5)).add(0, 3, 0));
            c.fx(Fx.BLAST, at.add(0, 2, 0), 6, 34, 0);
            c.fx(Fx.CRACK, at, 5, 90, 0xFF7A1C, 0, 0);
            c.spray(at.add(0, 2, 0), new Vec3(0, 1, 0), 1, 60, 0.6, 60, WHITE);
            c.sound(SoundEvents.ANVIL_USE, at, 5, 0.5);
            c.sound(SoundEvents.IRON_GOLEM_REPAIR, at, 4, 0.5);
            c.shake(at, 1.4, 24, 40);
            Ally.call(c.p, Ally.TALOS, at, 1800);
        }),
        Power.of("pound", 15, 16, 300, c -> {
            Vec3 at = c.p.position();
            c.sound(SoundEvents.ANVIL_USE, at, 3, 0.9);
            c.fx(Fx.BLAST, at.add(0, 1, 0), 3.4, 22, 0);
            c.spray(at.add(0, 1, 0), new Vec3(0, 1, 0), 1, 50, 0.5, 50, WHITE);
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.3, 400, 0xFF8A2A, 0xFFC45A, c.p.getId());
            c.give(c.p, MobEffects.DAMAGE_RESISTANCE, 500, 2);
            c.give(c.p, MobEffects.DAMAGE_BOOST, 500, 2);
            c.give(c.p, MobEffects.DIG_SPEED, 500, 3);
            // everything they carry is made good
            for (int i = 0; i < c.p.getInventory().getContainerSize(); i++) {
                ItemStack s = c.p.getInventory().getItem(i);
                if (s.isDamageableItem()) {
                    s.setDamageValue(0);
                }
            }
        }),
        Power.of("slam", 17, 60, 700, c -> c.sky(c.p.position(), 0.9, 360, 0x3A1A0A), c -> {
            Vec3 at = c.spot(64);
            c.sound(Reg.QUAKE.get(), at, 14, 0.7);
            c.shake(at, 2.6, 280, 110);
            c.fx(Fx.CRACK, at, 26, 300, 0xFF7A1C, 0, 0);
            int high = 17;
            c.act(280, t -> {
                if (t < 60 && t % 3 == 0 && Ruin.allowed(c.level)) {
                    // the mountain comes up
                    int y = t / 3, base = BlockPos.containing(at).getY() - 1;
                    double w = 15 * Math.pow(1 - y / (double) (high + 5), 1.35) + 2.4;
                    if (y <= high) {
                        for (int x = -16; x <= 16; x++) {
                            for (int z = -16; z <= 16; z++) {
                                double d = Math.sqrt(x * x + z * z) + Math.sin(x * 1.7) * 0.6 + Math.cos(z * 1.3 + y) * 0.6;
                                if (d < w) {
                                    boolean core = d < 2.4;
                                    Block b = core ? y < high - 1 ? Blocks.LAVA : Blocks.AIR : c.r.nextInt(6) == 0 ? Blocks.MAGMA_BLOCK : c.r.nextInt(3) == 0 ? Blocks.BASALT : Blocks.BLACKSTONE;
                                    BlockPos q = new BlockPos((int) at.x + x, base + y, (int) at.z + z);
                                    BlockState old = c.level.getBlockState(q);
                                    if (old.isAir() || Ruin.gives(c.level, q, old, 50) || !old.getFluidState().isEmpty()) {
                                        Ruin.job(c.level, q, p -> c.level.setBlock(p, b.defaultBlockState(), 2));
                                    }
                                }
                            }
                        }
                    }
                    c.fx(Fx.BLAST, at.add(c.r.nextGaussian() * 7, y + 2, c.r.nextGaussian() * 7), 6, 40, 2);
                    c.hurt(at, 16, 12, 1.6);
                }
                Vec3 mouth = at.add(0, high + 1, 0);
                if (t == 62) {
                    c.fx(Fx.PILLAR, mouth.subtract(0, 3, 0), new Vec3(0, 44, 0), 4.5, 210, 0xFFB04A, 0xFF5A1C, 1);
                    c.fx(Fx.BLAST, mouth, 18, 56, 0);
                    c.sound(Reg.BOOM.get(), mouth, 16, 0.45);
                    c.flash(at, 0.9, 20, 120, 0xFFB46A);
                }
                if (t > 62 && t < 260 && t % 6 == 0) {
                    List<LivingEntity> l = c.foes(at, 60);
                    Vec3 to = l.isEmpty() || c.r.nextInt(3) == 0 ? c.ground(c.about(at, 46).add(0, 30, 0)) : l.get(c.r.nextInt(l.size())).position();
                    bomb(c, mouth.add(0, 14, 0), to, 1.5 + c.r.nextDouble() * 1.8);
                }
                if (t > 62 && t % 16 == 0) {
                    c.fx(Fx.BLAST, mouth.add(c.r.nextGaussian() * 3, 16 + c.r.nextInt(12), c.r.nextGaussian() * 3), 15, 70, 2);
                }
                return true;
            });
        }) };

    // --- Hermes --------------------------------------------------------------------------------------------------------------

    static final Power[] HERMES = {
        Power.of("dash", 2, 10, 26, c -> {
            // one after another, too fast to see
            List<LivingEntity> l = Moves.first(c.foes(c.p.position().add(c.look().scale(9)), 18), 9);
            if (l.isEmpty()) {
                Moves.dash(c, 2.6, 9, 14, 0, at -> {
                });
                return;
            }
            c.act(l.size() * 3 + 1, t -> {
                if (t % 3 == 0 && t / 3 < l.size()) {
                    LivingEntity e = l.get(t / 3);
                    if (e.isAlive()) {
                        Vec3 a = c.p.position(), w = e.position().subtract(a).multiply(1, 0, 1).normalize(), b = e.position().add(w.scale(1.6));
                        c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 16, 0xFFE9B0, 0, c.p.getId());
                        c.fx(Fx.SLASH, e.position().add(0, e.getBbHeight() * 0.5, 0), w, 3.2, 9, 0xFFE9B0, 0xBFF0FF, c.r.nextInt(120) - 60);
                        c.p.teleportTo(b.x, Cast.solid(c.level, BlockPos.containing(b)) ? b.y + 1 : b.y, b.z);
                        c.hurt(e, 17);
                        c.shove(e, new Vec3(0, 0.3, 0));
                        c.sound(SoundEvents.PLAYER_ATTACK_CRIT, b, 2, 1.5);
                    }
                }
                c.p.fallDistance = 0;
                return true;
            });
        }),
        Power.of("wave", 13, 14, 120, c -> {
            // the staff that closes men's eyes
            Vec3 f = c.look();
            c.sound(Reg.LYRE.get(), c.p.position(), 2, 0.7);
            c.fx(Fx.SHOCK, c.p.position().add(c.ahead().scale(5)), 14, 26, 1);
            c.spray(c.hand(), f, 13, 40, 0.6, 50, 0xBFF0FF);
            for (LivingEntity e : c.foes(c.p.position(), 24)) {
                if (e.position().subtract(c.p.position()).normalize().dot(f) > 0.35) {
                    c.give(e, MobEffects.BLINDNESS, 200, 0);
                    c.give(e, MobEffects.WEAKNESS, 200, 4);
                    Moves.root(c, e, 200);
                    if (e instanceof Mob m && e.getMaxHealth() < 150) {
                        m.setTarget(null);
                        m.setNoAi(true);
                        Act.later(c.level, e, 180, () -> m.setNoAi(false));
                    }
                }
            }
        }),
        Power.of("fan", 12, 20, 320, c -> {
            Divine.of(c.p).haste = 200;
            c.sound(SoundEvents.BEACON_POWER_SELECT, c.p.position(), 3, 1.8);
            c.fx(Fx.SHOCK, c.p.position(), 30, 16, 1);
            c.flash(c.p.position(), 0.5, 12, 30, 0xBFF0FF);
            c.sky(c.p.position(), 0.4, 200, 0x5A6A7A);
            c.give(c.p, MobEffects.MOVEMENT_SPEED, 200, 4);
            c.give(c.p, MobEffects.DIG_SPEED, 200, 4);
            // everyone else goes slowly
            c.act(200, t -> {
                for (LivingEntity e : c.foes(c.p.position(), 40)) {
                    if (t % 20 == 0) {
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 4);
                        c.give(e, MobEffects.DIG_SLOWDOWN, 30, 4);
                        c.give(e, MobEffects.SLOW_FALLING, 30, 0);
                    }
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.72));
                }
                c.level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, c.p.getBoundingBox().inflate(30), x -> x.getOwner() != c.p).forEach(x -> x.setDeltaMovement(x.getDeltaMovement().scale(0.55)));
                return true;
            });
        }),
        Power.of("leap", 6, 6, 14, c -> {
            Vec3 v = c.look().scale(2.1).add(0, 0.9, 0);
            c.p.setDeltaMovement(v);
            c.p.hurtMarked = true;
            Divine.of(c.p).noFall = 120;
            c.fx(Fx.SHOCK, c.p.position(), 7, 14);
            c.fx(Fx.GHOST, c.p.position(), Vec3.ZERO, 1, 18, 0xFFE9B0, 0, c.p.getId());
            c.spray(c.p.position(), new Vec3(0, 0.4, 0), 6, 16, 0.4, 44, WHITE);
            c.hurt(c.p.position(), 6, 10, 1.2);
            c.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, c.p.position(), 3, 0.7);
        }),
        Power.of("whirl", 12, 60, 700, c -> {
            Vec3 home = c.p.position();
            c.sky(home, 0.5, 170, 0x6A5A3A);
            Divine.of(c.p).noFall = 260;
            c.act(150, t -> {
                if (t % 2 == 0) {
                    List<LivingEntity> l = c.foes(home, 36);
                    Vec3 a = c.p.position(), b;
                    if (l.isEmpty() || c.r.nextInt(4) == 0) {
                        b = c.ground(c.about(home, 28).add(0, 8, 0));
                    } else {
                        LivingEntity e = l.get(c.r.nextInt(l.size()));
                        b = e.position().add(c.r.nextGaussian() * 1.4, 0, c.r.nextGaussian() * 1.4);
                        c.hurt(e, 15);
                        c.shove(e, new Vec3(c.r.nextGaussian() * 0.4, 0.35, c.r.nextGaussian() * 0.4));
                        c.fx(Fx.SLASH, e.position().add(0, 1, 0), b.subtract(a).normalize(), 3.4, 9, 0xFFE9B0, 0xBFF0FF, c.r.nextInt(160) - 80);
                    }
                    c.fx(Fx.GHOST, a, Vec3.ZERO, 1, 14, 0xFFE9B0, 0, c.p.getId());
                    c.fx(Fx.BEAM, a.add(0, 1, 0), b.add(0, 1, 0), 0.5, 7, 0xFFE9B0, 0xBFF0FF, 0);
                    c.p.teleportTo(b.x, b.y, b.z);
                    c.p.fallDistance = 0;
                    if (t % 8 == 0) {
                        // the sound arrives afterwards
                        c.fx(Fx.SHOCK, b, 10, 12);
                        c.sound(Reg.BOOM.get(), b, 4, 1.8);
                        Ruin.topple(c.level, b, 8, 0.45, 1.1);
                    }
                }
                if (t == 148) {
                    c.p.teleportTo(home.x, home.y, home.z);
                    c.fx(Fx.SHOCK, home, 38, 24);
                    c.fx(Fx.RIPPLE, home, 30, 34, 16);
                    c.fx(Fx.BLAST, home.add(0, 2, 0), 12, 34, 4);
                    c.flash(home, 0.9, 14, 90, 0xFFF4D8);
                    c.shake(home, 3, 34, 90);
                    c.sound(Reg.BOOM.get(), home, 14, 0.9);
                    c.hurt(home, 30, 46, 2.4);
                    Ruin.topple(c.level, home, 32, 0.6, 1.5);
                }
                return c.p.isAlive();
            });
        }) };

    // --- Dionysus ------------------------------------------------------------------------------------------------------------

    static void dance(Cast c, double radius, int ticks) {
        c.act(ticks, t -> {
            for (LivingEntity e : c.foes(c.p.position(), radius)) {
                if (t % 20 == 0) {
                    c.give(e, MobEffects.CONFUSION, 120, 0);
                    c.give(e, MobEffects.WEAKNESS, 60, 2);
                    if (e instanceof Mob m) {
                        m.setTarget(null);
                        m.getNavigation().stop();
                    }
                }
                e.setYRot(e.getYRot() + 24);
                e.yBodyRot = e.getYRot();
                e.setYHeadRot(e.getYRot());
                if ((t + e.getId()) % 12 == 0 && e.onGround()) {
                    c.shove(e, new Vec3(0, 0.42, 0));
                }
            }
            return true;
        });
    }

    static final Power[] DIONYSUS = {
        Power.of("scoop", 13, 10, 24, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(f.scale(2));
            c.fx(Fx.WAVE, at, f.scale(22), 11, 21, 0x8E1F5A, 0xE0A0C8, 34);
            c.sound(Reg.WAVE.get(), at, 4, 1.5);
            c.act(21, t -> {
                Vec3 q = c.ground(at.add(f.scale(t * 1.05)).add(0, 3, 0));
                for (LivingEntity e : c.foes(q, 5)) {
                    if (t % 3 == 0) {
                        c.hurt(e, 7);
                    }
                    c.shove(e, f.scale(0.28).add(0, 0.06, 0));
                    c.give(e, MobEffects.CONFUSION, 200, 1);
                    c.give(e, MobEffects.POISON, 100, 1);
                }
                Ruin.smash(c.level, q.add(0, 1.4, 0), 2.6, 2, f);
                return true;
            });
        }),
        Power.of("crush", 16, 14, 90, c -> {
            Vec3 at = c.spot(44);
            c.fx(Fx.ROOTS, at, Vec3.ZERO, 8, 120, 0x6A8F3A, 0x4E3A22, 22);
            c.spray(at.add(0, 1, 0), new Vec3(0, 1, 0), 10, 30, 0.4, 60, WHITE);
            c.sound(SoundEvents.VINE_BREAK, at, 5, 0.5);
            List<LivingEntity> l = c.foes(at, 9);
            l.forEach(e -> Moves.root(c, e, 120));
            c.act(120, t -> {
                if (t % 12 == 0) {
                    l.forEach(e -> c.hurt(e, 6));
                }
                return true;
            });
        }),
        Power.of("leap", 6, 12, 40, c -> {
            // the panther
            LivingEntity e = c.target(34, 3);
            Vec3 to = e != null ? e.position() : c.spot(26), d = to.subtract(c.p.position());
            c.p.setDeltaMovement(d.x * 0.115, 0.55 + Math.max(0, d.y) * 0.09, d.z * 0.115);
            c.p.hurtMarked = true;
            Divine.of(c.p).noFall = 80;
            c.sound(Reg.ROAR.get(), c.p.position(), 3, 1.6);
            c.act(40, t -> {
                if (t > 4 && (c.p.onGround() || c.p.position().distanceTo(to) < 2.4)) {
                    Vec3 w = c.p.position();
                    c.fx(Fx.SHOCK, w, 11, 16);
                    c.fx(Fx.BLAST, w.add(0, 1, 0), 5, 24, 5);
                    c.fx(Fx.CRACK, w, 6, 70);
                    c.shake(w, 1.4, 16, 40);
                    c.sound(Reg.BOOM.get(), w, 5, 1.1);
                    c.hurt(w, 7, 28, 1.3);
                    Ruin.crater(c.level, w, 3, 0.6, 7, 0);
                    return false;
                }
                return true;
            });
        }),
        Power.of("toast", 16, 18, 260, c -> {
            c.sound(Reg.LYRE.get(), c.p.position(), 4, 1.25);
            c.spray(c.hand().add(0, 1, 0), new Vec3(0, 1, 0), 5, 60, 0.6, 70, WHITE);
            c.fx(Fx.BLAST, c.hand().add(0, 0.6, 0), 3, 26, 5);
            c.fx(Fx.SHOCK, c.p.position(), 24, 24, 1);
            dance(c, 24, 200);
        }),
        Power.of("fury", 19, 60, 700, c -> c.sky(c.p.position(), 0.8, 300, 0x3E1450), c -> {
            Vec3 at = c.spot(50);
            c.sound(Reg.HORN.get(), at, 8, 1.2);
            c.sound(Reg.ROAR.get(), at, 8, 0.7);
            c.fx(Fx.ROOTS, at, Vec3.ZERO, 26, 260, 0x6A8F3A, 0x4E3A22, 44);
            c.fx(Fx.VORTEX, at, new Vec3(0, 16, 0), 24, 240, 0xB45AD0, 0xE8C0F8, 5);
            Ruin.overgrow(c.level, at, 28, 0.7, true);
            PowersTwo.turn(c, c.foes(at, 34), 220);
            dance(c, 34, 60);
            c.act(230, t -> {
                if (t % 9 == 0) {
                    Vec3 q = c.ground(c.about(at, 24).add(0, 6, 0));
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 6, 30, 5);
                    c.sound(SoundEvents.SLIME_BLOCK_BREAK, q, 4, 0.5);
                    c.hurt(q, 6, 20, 0.8);
                    c.foes(q, 6).forEach(e -> c.give(e, MobEffects.CONFUSION, 200, 1));
                    Ruin.topple(c.level, q, 8, 0.6, 0.7);
                }
                if (t % 70 == 69) {
                    PowersTwo.turn(c, c.foes(at, 34), 70);
                }
                return true;
            });
        }) };

    // --- Hestia --------------------------------------------------------------------------------------------------------------

    static final Power[] HESTIA = {
        Power.of("hurl", 16, 8, 14, c -> {
            Vec3 a = c.hand(), to = c.aim(70);
            LivingEntity e = c.target(70, 1.6);
            c.fx(Fx.ORB, a, to, 1.5, Moves.flight(a, to, 2.2), 0xFFB04A, 1, 0);
            c.sound(SoundEvents.BLAZE_SHOOT, a, 3, 0.7);
            Moves.hurl(c, a, to, e, 2.2, 1.6, w -> {
                c.fx(Fx.BLAST, w, 5, 28, 0);
                c.sound(SoundEvents.GENERIC_EXPLODE, w, 3, 0.9);
                c.shake(w, 0.7, 9, 30);
                c.hurt(w, 4.6, 20, 0.7);
                c.foes(w, 4.6).forEach(x -> x.setSecondsOnFire(8));
                Ruin.crater(c.level, w, 2.4, 0.7, 6, 1);
                Ruin.burn(c.level, w, 5, 0.5, false);
            });
        }),
        Power.of("clap", 15, 18, 100, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 26, 34);
            c.sound(SoundEvents.BLAZE_SHOOT, at, 5, 0.4);
            c.act(34, t -> {
                double ring = t * 0.75;
                if (t % 2 == 0) {
                    for (int i = 0; i < 7; i++) {
                        double a = (i + (t % 4) * 0.25) * Math.PI * 2 / 7;
                        c.fx(Fx.PILLAR, c.ground(at.add(Math.cos(a) * ring, 3, Math.sin(a) * ring)), new Vec3(0, 5, 0), 1.3, 18, 0xFFB04A, 0xFF6A1C, 1);
                    }
                    for (LivingEntity e : c.foes(at, ring + 2)) {
                        if (Math.abs(e.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) - ring) < 2.4) {
                            c.hurt(e, 16);
                            e.setSecondsOnFire(10);
                            c.shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.3, 0));
                        }
                    }
                }
                return true;
            });
            Ruin.burn(c.level, at, 24, 0.3, false);
        }),
        Power.of("bless", 20, 18, 240, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.DOME, at, Vec3.ZERO, 12, 300, 0xFFC87A, 0xF08A3A, 0);
            c.sound(Reg.CHOIR.get(), at, 3, 0.9);
            // nobody is turned away from the hearth, but no monster comes in
            c.act(300, t -> {
                if (t % 10 == 0) {
                    c.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(12), e -> !(e instanceof Enemy)).forEach(e -> {
                        e.heal(3);
                        c.give(e, MobEffects.DAMAGE_RESISTANCE, 30, 1);
                        c.give(e, MobEffects.REGENERATION, 60, 1);
                    });
                }
                for (LivingEntity e : c.foes(at, 13)) {
                    if (e instanceof Enemy) {
                        c.shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.45).add(0, 0.06, 0));
                        if (t % 10 == 0) {
                            c.hurt(e, 6);
                            e.setSecondsOnFire(3);
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("bless", 20, 26, 600, c -> {
            Divine.of(c.p).revive = 2400;
            c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 1, 2400, 0xFFC87A, 0xF08A3A, c.p.getId());
            c.fx(Fx.PILLAR, c.p.position(), new Vec3(0, 16, 0), 1.4, 40);
            c.sound(SoundEvents.TOTEM_USE, c.p.position(), 2, 0.8);
            c.mend(c.p, 60);
            c.p.displayClientMessage(net.minecraft.network.chat.Component.translatable("theomachy.ember"), true);
        }),
        Power.of("ascend", 50, 60, 700, c -> c.sky(c.p.position(), 0.8, 300, 0x7A3A10), c -> {
            Vec3 at = c.spot(70);
            c.sound(Reg.BOOM.get(), at, 12, 0.6);
            c.shake(at, 2.2, 230, 100);
            c.fx(Fx.PILLAR, at, new Vec3(0, 90, 0), 9, 240, 0xFFB04A, 0xFF5A1C, 1);
            c.fx(Fx.SHOCK, at, 40, 34);
            c.fx(Fx.CRACK, at, 20, 260, 0xFF9A3C, 0, 0);
            Ruin.crater(c.level, at, 9, 0.5, 50, 1);
            c.act(230, t -> {
                double w = 9 + t * 0.08;
                if (t % 6 == 0) {
                    for (LivingEntity e : c.foes(at.add(0, 6, 0), w + 6)) {
                        c.hurt(e, 15);
                        e.setSecondsOnFire(12);
                    }
                    Ruin.burn(c.level, at, w + 6, 0.22, false);
                    Ruin.topple(c.level, c.ground(c.about(at, w + 5).add(0, 5, 0)), 7, 0.5, 0.8);
                }
                if (t % 30 == 0) {
                    c.fx(Fx.SHOCK, at, 34, 24);
                    c.fx(Fx.BLAST, c.about(at, w).add(0, 3, 0), 11, 44, 0);
                }
                Moves.suck(c, at.add(0, 3, 0), 28, 0.05, 0.05);
                return true;
            });
        }) };

    private PowersThree() {
    }
}
