package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Gaia, Ouranos, Tartarus, Helios and Aeolus. */
final class PowersFive {
    private static final int WHITE = 0xFFFFFF, MOSS = 0xC8E07A, EARTH = 0x8A6A44, STAR = 0xDCE8FF, SKY = 0x3A5AC8, RED = 0xFF5A3A, PIT = 0x3A0A10, SUN = 0xFFE9A0, FIRE = 0xFF9A1E, WIND = 0xF0FCFF, AIR = 0x9CC4D0;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    // --- Gaia ----------------------------------------------------------------------------------------------------------------

    private static BlockState rock(Cast c) {
        return (switch (c.r.nextInt(8)) {
            case 0, 1 -> Blocks.COBBLESTONE;
            case 2 -> Blocks.MOSSY_COBBLESTONE;
            case 3, 4 -> Blocks.ANDESITE;
            default -> Blocks.STONE;
        }).defaultBlockState();
    }

    static final Power[] GAIA = {
        Power.of("scoop", 13, 10, 28, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(f.scale(2.5));
            c.fx(Fx.SPIKES, at, f.scale(26), 2.3, 80, MOSS, EARTH, 1);
            c.sound(Reg.QUAKE.get(), at, 6, 1.4);
            c.shake(at, 1.3, 24, 44);
            Set<Integer> had = new HashSet<>();
            c.act(20, t -> {
                Vec3 q = c.ground(at.add(f.scale(t * 1.35)).add(0, 3, 0));
                for (LivingEntity e : c.foes(q.add(0, 1, 0), 3.2)) {
                    if (had.add(e.getId())) {
                        c.hurt(e, 21);
                        c.shove(e, f.scale(0.3).add(0, 0.85, 0));
                    }
                }
                if (t % 3 == 0) {
                    c.fx(Fx.DEBRIS, q, UP, 0.5, 80, 0, 12, Block.getId(Ruin.under(c.level, q)));
                    c.sound(SoundEvents.DRIPSTONE_BLOCK_BREAK, q, 4, 0.6);
                    Ruin.topple(c.level, q, 5, 0.6, 0.8);
                }
                return true;
            });
        }),
        Power.of("raise", 22, 14, 70, c -> {
            Vec3 at = c.spot(44), s = c.side(), f = c.ahead();
            c.sound(Reg.QUAKE.get(), at, 7, 1.2);
            c.shake(at, 1.2, 24, 44);
            c.fx(Fx.SHOCK, at, 12, 20, MOSS, EARTH, 0);
            if (!Ruin.allowed(c.level)) {
                c.fx(Fx.SPIKES, at.subtract(s.scale(9)), s.scale(18), 2.6, 200, MOSS, EARTH, 1);
            }
            c.act(14, t -> {
                if (t % 2 == 0) {
                    int y = t / 2;
                    for (int i = -9; i <= 9; i++) {
                        for (int k = 0; k < 2; k++) {
                            // it leans back a little, and the top is ragged
                            Vec3 g = c.ground(at.add(s.scale(i)).add(f.scale(k - Math.abs(i) * 0.12)).add(0, 3 - (y > 0 ? 3 : 0), 0));
                            int high = 6 - (Math.abs(i) > 7 ? 2 : 0) - ((i * 7 + 3) % 4 == 0 ? 1 : 0) - k;
                            BlockPos q = BlockPos.containing(g.x, g.y, g.z);
                            if (y < high && Ruin.allowed(c.level) && c.level.getBlockState(q).canBeReplaced()) {
                                Ruin.put(c.level, q, rock(c), 3);
                            }
                            if (c.r.nextInt(12) == 0) {
                                c.fx(Fx.DEBRIS, g, UP, 0.35, 70, 0, 6, Block.getId(rock(c)));
                            }
                        }
                    }
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(11, 8, 11))) {
                        Vec3 d = e.position().subtract(at);
                        if (Math.abs(d.dot(f)) < 2 && Math.abs(d.dot(s)) < 10) {
                            if (c.foe(e)) {
                                c.hurt(e, 5);
                                c.shove(e, f.scale(0.7).add(0, 0.55, 0));
                            } else {
                                e.teleportTo(e.getX(), e.getY() + 1.1, e.getZ());
                            }
                        }
                    }
                }
                return true;
            });
        }),
        Power.of("bless", 20, 18, 340, c -> {
            Vec3 at = c.p.position();
            c.sound(SoundEvents.IRON_GOLEM_REPAIR, at, 3, 0.4);
            c.sound(Reg.QUAKE.get(), at, 3, 1.7);
            c.fx(Fx.SHOCK, at, 10, 20, MOSS, EARTH, 0);
            c.fx(Fx.DEBRIS, at, UP, 0.4, 80, 0, 26, Block.getId(Blocks.STONE.defaultBlockState()));
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.1, 460, MOSS, EARTH, c.p.getId());
            c.give(c.p, MobEffects.DAMAGE_RESISTANCE, 460, 3);
            c.give(c.p, MobEffects.ABSORPTION, 460, 5);
            c.give(c.p, MobEffects.DAMAGE_BOOST, 460, 1);
            Ruin.bloom(c.level, at, 9, 0.6);
            c.act(460, t -> {
                if (t % 20 == 0 && c.p.onGround()) {
                    c.mend(c.p, 4);
                    c.spray(c.p.position(), new Vec3(0, 0.22, 0), 8, 5, 0.3, 40, WHITE);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("crush", 16, 20, 170, c -> {
            Vec3 at = c.spot(48);
            List<LivingEntity> l = Moves.first(c.foes(at, 13), 9);
            c.sound(Reg.QUAKE.get(), at, 9, 0.9);
            c.shake(at, 1.8, 60, 60);
            c.fx(Fx.CRACK, at, 12, 70, MOSS, 0, 0);
            for (LivingEntity e : l) {
                if (e instanceof Titan || !Ruin.allowed(c.level)) {
                    c.hurt(e, 34);
                    Moves.root(c, e, 60);
                    continue;
                }
                Vec3 g = c.ground(e.position());
                BlockPos top = BlockPos.containing(g).below();
                List<BlockPos> hole = new ArrayList<>();
                List<BlockState> was = new ArrayList<>();
                int wide = (int) Math.ceil(e.getBbWidth() * 0.5 + 0.4), deep = 3 + (int) Math.ceil(e.getBbHeight());
                for (int y = 0; y < deep; y++) {
                    for (int x = -wide; x <= wide; x++) {
                        for (int z = -wide; z <= wide; z++) {
                            BlockPos q = top.offset(x, -y, z);
                            BlockState b = c.level.getBlockState(q);
                            if (x * x + z * z <= wide * wide + 1 && (b.isAir() || Ruin.gives(c.level, q, b, 50)) && !b.hasBlockEntity()) {
                                hole.add(q);
                                was.add(b);
                                Ruin.put(c.level, q, Blocks.AIR.defaultBlockState(), 2 | 16);
                            }
                        }
                    }
                }
                c.fx(Fx.DEBRIS, g, UP, 0.45, 80, 0, 14, Block.getId(Ruin.under(c.level, g.subtract(0, deep, 0))));
                e.setDeltaMovement(0, -1, 0);
                e.hurtMarked = true;
                c.act(34, t -> {
                    if (t < 30) {
                        e.setDeltaMovement(0, Math.min(-0.3, e.getDeltaMovement().y), 0);
                        e.hurtMarked = true;
                        return true;
                    }
                    // and it closes
                    for (int i = 0; i < hole.size(); i++) {
                        BlockState b = was.get(i);
                        Ruin.restore(c.level, hole.get(i), b.isAir() || !b.getFluidState().isEmpty() ? Blocks.STONE.defaultBlockState() : b);
                    }
                    c.fx(Fx.SHOCK, g, 5, 14, MOSS, EARTH, 0);
                    c.fx(Fx.BLAST, g.add(0, 0.5, 0), 3, 24, 2);
                    c.sound(SoundEvents.GENERIC_EXPLODE, g, 2, 0.5);
                    boolean in = e.getY() < g.y - 1;
                    c.hurt(e, in ? 60 : 16);
                    if (e.isAlive()) {
                        e.teleportTo(g.x, g.y + 0.1, g.z);
                    }
                    return false;
                });
            }
        }),
        Power.of("slam", 17, 60, 900, c -> c.sky(c.p.position(), 0.6, 320, 0x8A7A62), c -> {
            Vec3 at = c.spot(64);
            int wide = 21, tall = 24, cx = (int) Math.floor(at.x), cz = (int) Math.floor(at.z);
            double seed = c.r.nextDouble() * 50;
            c.sound(Reg.QUAKE.get(), at, 16, 0.55);
            c.sound(Reg.CHOIR.get(), at, 8, 0.6);
            c.shake(at, 2.6, 190, 120);
            c.fx(Fx.CRACK, at, 26, 200, MOSS, 0, 0);
            Ruin.topple(c.level, at, 22, 0.25, 0.4);
            c.act(200, t -> {
                if (t % 6 == 3 && t < 156) {
                    int step = t / 6;
                    if (step % 2 == 0) {
                        c.fx(Fx.RIPPLE, at.add(0, step, 0), wide - step * 0.4, 20, 5);
                        c.fx(Fx.SHOCK, at, wide + 6, 24, MOSS, EARTH, 0);
                        c.sound(Reg.BOOM.get(), at, 10, 0.6);
                    }
                    if (Ruin.allowed(c.level)) {
                        for (int x = -wide; x <= wide; x++) {
                            for (int z = -wide; z <= wide; z++) {
                                double d = Math.sqrt(x * x + z * z) / wide, a = Math.atan2(z, x);
                                // ridges run down from the top
                                double ridge = 0.82 + 0.18 * Math.abs(Math.sin(a * 2.5 + seed)) + 0.05 * Math.sin(x * 0.9 + seed) + 0.05 * Math.cos(z * 1.1 - seed);
                                double high = d >= 1 ? 0 : tall * Math.pow(1 - d, 1.15) * ridge;
                                if (high > step + 0.5) {
                                    int px = cx + x, pz = cz + z;
                                    Ruin.job(c.level, new BlockPos(px, (int) at.y, pz), q -> Ruin.lift(c.level, px, pz, 1));
                                }
                            }
                        }
                        // everyone on it goes up with it
                        for (Entity e : c.level.getEntities((Entity) null, new AABB(at, at).inflate(wide, 60, wide), e -> e instanceof LivingEntity)) {
                            double d = Math.hypot(e.getX() - at.x, e.getZ() - at.z) / wide;
                            if (d < 1 && tall * Math.pow(1 - d, 1.15) > step + 0.5) {
                                e.teleportTo(e.getX(), Math.max(e.getY(), Math.min(e.getY() + 1.4, Ruin.top(c.level, e.getX(), e.getZ()) + 1.2)), e.getZ());
                            }
                        }
                    }
                    for (LivingEntity e : c.foes(at, wide)) {
                        c.hurt(e, 5);
                    }
                    for (int i = 0; i < 3; i++) {
                        Vec3 q = c.ground(c.about(at, wide).add(0, 26, 0));
                        c.fx(Fx.DEBRIS, q, UP, 0.7, 90, 0, 12, Block.getId(Blocks.STONE.defaultBlockState()));
                        c.fx(Fx.BLAST, q, 7, 50, 2);
                    }
                }
                if (t == 160 && Ruin.allowed(c.level)) {
                    // nothing but rock higher up
                    for (int x = -wide; x <= wide; x++) {
                        for (int z = -wide; z <= wide; z++) {
                            double d = Math.sqrt(x * x + z * z) / wide;
                            if (d < 0.62 && c.r.nextDouble() < (0.62 - d) * 5) {
                                int px = cx + x, pz = cz + z;
                                Ruin.job(c.level, new BlockPos(px, (int) at.y, pz), q -> {
                                    BlockPos top = new BlockPos(px, Ruin.top(c.level, px, pz) - 1, pz);
                                    if (!Ruin.built(c.level.getBlockState(top)) && Ruin.gives(c.level, top, c.level.getBlockState(top), 50)) {
                                        Ruin.put(c.level, top, rock(c), 2);
                                        Ruin.put(c.level, top.below(), Blocks.STONE.defaultBlockState(), 2);
                                    }
                                });
                            }
                        }
                    }
                }
                if (t == 176) {
                    // snow on the top of it
                    Ruin.freeze(c.level, at.add(0, tall - 2, 0), 9);
                    c.fx(Fx.SHOCK, at, 50, 34, MOSS, EARTH, 0);
                    c.shake(at, 3, 30, 120);
                    c.sound(Reg.BOOM.get(), at, 16, 0.45);
                    c.hurt(at, 30, 46, 2);
                    Ruin.topple(c.level, at, 36, 0.35, 1);
                }
                return true;
            });
        }) };

    // --- Ouranos -------------------------------------------------------------------------------------------------------------

    /** Burning rock out of the sky. */
    static void meteor(Cast c, Vec3 from, Vec3 to, double size, int life) {
        c.fx(Fx.PROP, from, to, size, life, 0xFF8A2A, 0, Moves.BOULDER + Moves.SPIN);
        c.later(life, () -> {
            c.fx(Fx.BLAST, to.add(0, 1, 0), 3.5 + size * 1.5, 34, 0);
            c.fx(Fx.SHOCK, to, 6 + size * 2.4, 18, 0xFFC07A, 0x8A5A3A, 0);
            c.flash(to, Math.min(1, size * 0.09), 8, 40 + size * 6, 0xFFD8A8);
            c.sound(Reg.BOOM.get(), to, 5 + size, 1.25 - size * 0.045);
            c.shake(to, 0.6 + size * 0.22, 14 + (int) size, 44 + size * 5);
            c.hurt(to, 3.4 + size * 1.1, 16 + size * 4, 1.1);
            c.foes(to, 4 + size).forEach(e -> e.setSecondsOnFire(5));
            Ruin.crater(c.level, to, 1.6 + size * 0.85, 0.8, 50, 1);
            Ruin.topple(c.level, to, 5 + size * 1.6, 0.6, 1);
        });
    }

    static final Power[] OURANOS = {
        Power.of("point", 9, 10, 22, c -> {
            LivingEntity e = c.target(96, 2);
            Vec3 to = e != null ? e.position() : c.spot(96), from = to.add(c.look().multiply(-22, 0, -22)).add(c.r.nextGaussian() * 6, 62, c.r.nextGaussian() * 6);
            c.fx(Fx.ORB, from, to, 2.6, 13, STAR, 13, 0);
            c.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, to, 5, 0.5);
            c.later(13, () -> {
                c.fx(Fx.BLAST, to.add(0, 1, 0), 6, 30, STAR, 0, 9);
                c.fx(Fx.PILLAR, to, new Vec3(0, 40, 0), 1.1, 18, STAR, SKY, 0);
                c.fx(Fx.SHOCK, to, 11, 16, STAR, SKY, 0);
                c.flash(to, 0.5, 9, 50, STAR);
                c.shake(to, 1.2, 14, 50);
                c.sound(Reg.BOOM.get(), to, 7, 1.2);
                c.sound(SoundEvents.AMETHYST_CLUSTER_BREAK, to, 6, 0.6);
                c.hurt(to, 5.5, 32, 1.2);
                Ruin.crater(c.level, to, 3.3, 0.8, 14, 0);
                Ruin.topple(c.level, to, 6.5, 0.5, 0.9);
            });
        }),
        Power.of("crush", 16, 18, 130, c -> {
            Vec3 at = c.spot(54);
            c.fx(Fx.SEAL, at.add(0, 15, 0), DOWN, 13, 74, STAR, SKY, 2);
            c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 9, 66, STAR, SKY, 0);
            c.sound(SoundEvents.WARDEN_SONIC_CHARGE, at, 6, 0.5);
            c.sound(Reg.QUAKE.get(), at, 6, 0.8);
            c.shake(at, 1.3, 60, 50);
            c.act(62, t -> {
                for (LivingEntity e : c.foes(at.add(0, 4, 0), 14)) {
                    e.setDeltaMovement(e instanceof Titan ? e.getDeltaMovement() : new Vec3(0, -1.6, 0));
                    e.hurtMarked = true;
                    if (t % 8 == 0) {
                        c.hurt(e, 6);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 6);
                        c.give(e, MobEffects.WEAKNESS, 40, 2);
                        c.give(e, MobEffects.JUMP, 20, 200);
                    }
                }
                if (t == 8 || t == 28 || t == 50) {
                    c.fx(Fx.SHOCK, at, 16, 14, STAR, SKY, 0);
                    c.fx(Fx.RIPPLE, at, 12, 16, 3);
                    c.sound(Reg.BOOM.get(), at, 7, 0.7);
                    Ruin.topple(c.level, at.add(0, 4, 0), 13, 0.55, 0.06);
                }
                if (t == 50) {
                    Ruin.crater(c.level, at, 11.5, 0.17, 6, 0);
                    c.hurt(at, 13, 14, 0);
                }
                return true;
            });
        }),
        Power.of("raise", 22, 20, 180, c -> {
            Vec3 at = c.spot(50);
            c.fx(Fx.SEAL, at.add(0, 0.3, 0), 14, 96, STAR, SKY, 2);
            c.sound(SoundEvents.BEACON_ACTIVATE, at, 6, 0.5);
            c.sound(Reg.CHOIR.get(), at, 5, 1.4);
            List<LivingEntity> l = c.foes(at, 14);
            // pieces of the ground and the houses go up with them
            Ruin.each(c.level, at.add(0, 3, 0), 13, 7, (q, d) -> {
                BlockState b = c.level.getBlockState(q);
                if (!b.isAir() && c.r.nextInt(Ruin.built(b) ? 3 : 22) == 0 && Ruin.gives(c.level, q, b, 6) && (Ruin.built(b) || c.level.getBlockState(q.above()).isAir())) {
                    Ruin.fling(c.level, q, new Vec3(c.r.nextGaussian() * 0.06, 0.9 + c.r.nextDouble() * 0.9, c.r.nextGaussian() * 0.06));
                }
            });
            c.act(96, t -> {
                if (t < 72) {
                    if (t % 3 == 0) {
                        c.spray(c.about(at, 13).add(0, 0.5, 0), new Vec3(0, 0.4, 0), 13, 5, 0.12, 50, STAR);
                    }
                    for (LivingEntity e : l) {
                        if (!(e instanceof Titan) && e.isAlive()) {
                            double want = at.y + 13 + Math.sin(t * 0.13 + e.getId()) * 2;
                            e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(0, Math.max(-0.05, Math.min(0.16, (want - e.getY()) * 0.02)), 0));
                            e.hurtMarked = true;
                            e.fallDistance = 0;
                        }
                    }
                } else if (t == 72) {
                    c.sound(SoundEvents.BEACON_DEACTIVATE, at, 6, 0.6);
                    l.forEach(e -> c.shove(e, new Vec3(0, -3, 0)));
                } else if (t == 80) {
                    c.fx(Fx.SHOCK, at, 20, 20, STAR, SKY, 0);
                    c.fx(Fx.RIPPLE, at, 14, 22, 10);
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 9, 32, 2);
                    c.shake(at, 2, 22, 60);
                    c.sound(Reg.BOOM.get(), at, 9, 0.8);
                    l.forEach(e -> c.hurt(e, 34));
                    return false;
                }
                return true;
            });
        }),
        Power.of("bow", 23, 18, 280, c -> {
            c.fx(Fx.STARS, c.p.position(), Vec3.ZERO, 1, 270, STAR, SKY, c.p.getId());
            c.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, c.p.position(), 4, 0.6);
            c.sound(Reg.CHOIR.get(), c.p.position(), 2, 1.5);
            c.act(260, t -> {
                if (t > 18 && t % 8 == 0) {
                    List<LivingEntity> l = c.foes(c.p.position(), 42);
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(c.r.nextInt(Math.min(5, l.size())));
                        double[] s = Fx.SEVEN[t / 8 % 7];
                        Vec3 a = c.p.position().add(s[0], s[1], s[2]), to = PowersFour.middle(e);
                        c.fx(Fx.BEAM, a, to, 0.55, 8, STAR, SKY, 0);
                        c.fx(Fx.BLAST, to, 2, 16, STAR, 0, 9);
                        c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, a, 3, 0.8 + (t / 8 % 7) * 0.12);
                        c.hurt(to, 1.8, 14, 0.4);
                    }
                }
                return c.p.isAlive();
            });
        }),
        Power.of("storm", 28, 60, 800, c -> c.sky(c.p.position(), 0.9, 400, 0x10183A), c -> {
            Vec3 at = c.spot(80), slant = c.ahead().scale(-34);
            c.fx(Fx.SEAL, at.add(0, 56, 0), DOWN, 48, 320, STAR, SKY, 2);
            c.sound(Reg.CHOIR.get(), at, 14, 0.55);
            c.act(300, t -> {
                if (t > 10 && t < 236 && t % 4 == 0) {
                    List<LivingEntity> l = c.foes(at, 48);
                    Vec3 to = !l.isEmpty() && c.r.nextInt(3) == 0 ? l.get(c.r.nextInt(l.size())).position() : c.ground(c.about(at, 50).add(0, 30, 0));
                    double size = 1.2 + Math.pow(c.r.nextDouble(), 3) * 4;
                    meteor(c, to.add(slant).add(c.r.nextGaussian() * 6, 66, c.r.nextGaussian() * 6), to, size, 20 + (int) (size * 1.5));
                }
                if (t == 230) {
                    // and then the big one
                    meteor(c, at.add(slant.scale(1.7)).add(0, 120, 0), at, 15, 46);
                    c.sound(SoundEvents.WITHER_SPAWN, at, 10, 0.5);
                }
                if (t == 276) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 70, 0), 9, 40, 0xFFD8A8, FIRE, 1);
                    c.fx(Fx.SHOCK, at, 60, 40, 0xFFC07A, 0x8A5A3A, 0);
                    c.fx(Fx.RIPPLE, at, 38, 44, 26);
                    c.fx(Fx.CRACK, at, 26, 260, 0xFF7A1C, 0, 0);
                    c.flash(at, 1.4, 26, 160, 0xFFF0D8);
                    c.shake(at, 4.4, 60, 150);
                    c.sound(Reg.BOOM.get(), at, 18, 0.4);
                    c.hurt(at, 36, 70, 3);
                    Ruin.topple(c.level, at, 42, 0.8, 1.6);
                    Ruin.burn(c.level, at, 26, 0.3, false);
                }
                return true;
            });
        }) };

    // --- Tartarus ------------------------------------------------------------------------------------------------------------

    static final Power[] TARTARUS = {
        Power.of("scoop", 13, 12, 38, c -> {
            Vec3 at = c.spot(44);
            List<LivingEntity> l = Moves.first(c.foes(at, 11), 6);
            int n = Math.max(3, l.size());
            for (int i = 0; i < n; i++) {
                int k = i;
                c.later(i * 2, () -> {
                    LivingEntity e = k < l.size() ? l.get(k) : null;
                    Vec3 q = c.ground(e != null ? e.position() : c.about(at, 5).add(0, 2, 0));
                    double size = e != null ? 2.4 + e.getBbHeight() * 0.5 : 2.6;
                    c.fx(Fx.CRACK, q, 3.4, 90, RED, 0, 0);
                    c.fx(Fx.PROP, q.add(0, -0.4, 0), new Vec3(0, size * 2.2, 0), size, 40, RED, 12, Moves.HAND + Moves.RISE);
                    c.fx(Fx.DEBRIS, q, UP, 0.5, 80, 0, 14, Block.getId(Ruin.under(c.level, q)));
                    c.sound(Reg.CHAINS.get(), q, 3, 0.7);
                    c.sound(SoundEvents.WARDEN_DIG, q, 2, 0.8);
                    if (e != null) {
                        c.hurt(e, 9);
                        Moves.root(c, e, 34);
                    }
                    c.later(26, () -> {
                        c.fx(Fx.SHOCK, q, 7, 14, RED, PIT, 0);
                        c.fx(Fx.BLAST, q.add(0, 0.6, 0), 3.4, 26, 0);
                        c.sound(Reg.BOOM.get(), q, 4, 1);
                        c.shake(q, 1, 12, 40);
                        c.hurt(q, 3.6, 20, 0.6);
                        Ruin.crater(c.level, q, 2.2, 0.8, 12, 1);
                        Ruin.topple(c.level, q, 5, 0.5, 0.6);
                    });
                });
            }
        }),
        Power.of("plant", 17, 22, 260, c -> {
            Vec3 at = c.spot(54);
            c.fx(Fx.CRACK, at, 11, 220, RED, 0, 0);
            c.fx(Fx.SHOCK, at, 14, 20, RED, PIT, 0);
            c.fx(Fx.BLAST, at.add(0, 1, 0), 9, 50, 2);
            c.sound(Reg.GATE.get(), at, 9, 0.7);
            c.sound(Reg.QUAKE.get(), at, 9, 0.7);
            c.shake(at, 2.2, 40, 70);
            Ruin.shaft(c.level, at, 5.2, 36);
            Ruin.topple(c.level, at, 11, 0.5, 0.4);
            c.act(150, t -> {
                if (t < 40) {
                    Moves.suck(c, at.add(0, -3, 0), 13, 0.24, 0.05);
                }
                if (t % 10 == 0) {
                    c.fx(Fx.PILLAR, at.add(0, -26, 0), new Vec3(0, 34, 0), 3.4, 24, RED, 0x8A1A10, 0);
                    for (LivingEntity e : c.foes(at.add(0, -14, 0), 24)) {
                        if (e.getY() < at.y - 1 && Math.hypot(e.getX() - at.x, e.getZ() - at.z) < 7) {
                            c.hurt(e, 7);
                            e.setSecondsOnFire(4);
                        }
                    }
                }
                return true;
            });
            c.hurt(at, 7, 14, 0);
        }),
        Power.of("crush", 16, 18, 180, c -> {
            LivingEntity e = c.target(50, 3);
            Vec3 at = c.ground(e != null ? e.position() : c.spot(50));
            BlockPos m = BlockPos.containing(at);
            List<BlockPos> bars = new ArrayList<>();
            if (Ruin.allowed(c.level)) {
                for (int y = 0; y <= 5; y++) {
                    for (int x = -4; x <= 4; x++) {
                        for (int z = -4; z <= 4; z++) {
                            double d = Math.sqrt(x * x + z * z);
                            boolean wall = d > 3.4 && d < 4.4 && (y == 0 || (x + z & 1) == 0), roof = y == 5 && d < 4.4 && ((x + z & 1) == 0 || d > 3.4);
                            BlockPos q = m.offset(x, y, z);
                            if ((wall || roof) && c.level.getBlockState(q).canBeReplaced()) {
                                bars.add(q);
                                Ruin.put(c.level, q, (y == 0 ? Blocks.OBSIDIAN : y == 5 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_WALL).defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }
            c.fx(Fx.CRACK, at, 6, 180, RED, 0, 0);
            c.fx(Fx.SHOCK, at, 9, 18, RED, PIT, 0);
            c.sound(Reg.CHAINS.get(), at, 5, 0.6);
            c.sound(SoundEvents.IRON_DOOR_CLOSE, at, 5, 0.5);
            c.shake(at, 1.3, 18, 44);
            List<LivingEntity> l = c.foes(at.add(0, 2, 0), 4.4);
            l.forEach(x -> c.fx(Fx.CHAINS, x.position(), Vec3.ZERO, 1, 170, RED, PIT, x.getId()));
            c.act(180, t -> {
                if (t % 10 == 0 && t < 172) {
                    c.fx(Fx.PILLAR, c.about(at, 2.6), new Vec3(0, 4.4, 0), 0.8, 16, 0xFFA060, RED, 1);
                    for (LivingEntity x : l) {
                        if (x.isAlive()) {
                            c.hurt(x, 6);
                            x.setSecondsOnFire(3);
                            if (x.position().distanceTo(at) > 3.6 && !(x instanceof Titan)) {
                                x.teleportTo(at.x, at.y + 0.1, at.z);
                            }
                        }
                    }
                }
                if (t == 176) {
                    for (BlockPos q : bars) {
                        BlockState b = c.level.getBlockState(q);
                        if (b.is(Blocks.OBSIDIAN) || b.is(Blocks.CRYING_OBSIDIAN) || b.is(Blocks.POLISHED_BLACKSTONE_WALL)) {
                            Ruin.gone(c.level, q);
                        }
                    }
                    c.sound(Reg.BOOM.get(), at, 4, 0.8);
                    c.fx(Fx.BLAST, at.add(0, 2, 0), 5, 34, 2);
                }
                return true;
            });
        }),
        Power.of("beam_in", 9, 16, 140, c -> {
            Vec3 mouth = c.eye().add(c.look().scale(5));
            c.fx(Fx.VOID, mouth, 1.05, 60, 0xFFA070, RED, 0);
            c.sound(Reg.GATE.get(), mouth, 3, 1.4);
            c.sound(SoundEvents.WARDEN_ROAR, mouth, 3, 0.6);
            c.act(58, t -> {
                Moves.suck(c, mouth, 24, 0.30, 0.06);
                if (t % 4 == 0) {
                    for (LivingEntity e : c.foes(mouth, 4.4)) {
                        c.hurt(e, 7);
                        c.mend(c.p, 1.6);
                        c.fx(Fx.ORB, PowersFour.middle(e), c.p.position().add(0, 1.2, 0), 0.4, 8, RED, 0, c.p.getId());
                    }
                }
                if (t % 6 == 0) {
                    Ruin.smash(c.level, mouth, 3.4, 3, c.look().scale(-1));
                }
                if (t == 55) {
                    c.fx(Fx.BLAST, mouth, 5.5, 28, 0);
                    c.fx(Fx.SHOCK, c.ground(mouth), 12, 18, RED, PIT, 0);
                    c.shake(mouth, 1.3, 14, 40);
                    c.sound(Reg.BOOM.get(), mouth, 6, 0.9);
                    c.hurt(mouth, 6, 20, 1.6);
                    c.give(c.p, MobEffects.DAMAGE_BOOST, 300, 1);
                }
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 900, c -> c.sky(c.p.position(), 0.95, 420, 0x1A0508), c -> {
            Vec3 g = c.spot(80), at = g.add(0, 17, 0);
            c.fx(Fx.VOID, at, 8, 312, 0xFFA868, 0xC02A18, 0);
            c.sound(Reg.GATE.get(), at, 16, 0.5);
            c.shake(g, 1.5, 300, 120);
            c.act(306, t -> {
                double reach = Math.min(48, 14 + t * 0.2);
                if (t > 12 && t < 296) {
                    Moves.suck(c, at, reach, 0.11 + t * 0.0006, 0.05);
                    if (Ruin.allowed(c.level)) {
                        for (int i = 0; i < 12; i++) {
                            // whatever's on top goes first
                            BlockPos q = null;
                            BlockState b = null;
                            // it likes houses best
                            for (int k = 0; k < 5 && (b == null || !Ruin.built(b)); k++) {
                                Vec3 p = c.about(g, reach * 0.95);
                                q = new BlockPos((int) Math.floor(p.x), Ruin.top(c.level, p.x, p.z) - 1, (int) Math.floor(p.z));
                                b = c.level.getBlockState(q);
                            }
                            if (!Ruin.gives(c.level, q, b, 8) || Math.abs(q.getY() - g.y) > 34) {
                                continue;
                            }
                            Vec3 to = at.subtract(Vec3.atCenterOf(q)), d = to.normalize();
                            if (i < 4) {
                                Ruin.fling(c.level, q, d.scale(0.7).add(-d.z * 0.35, 0.35, d.x * 0.35));
                            } else {
                                // a whole corner of a house at once
                                for (int k = 0; k < 3; k++) {
                                    BlockPos w = q.offset(c.r.nextInt(3) - 1, -c.r.nextInt(3), c.r.nextInt(3) - 1);
                                    if (Ruin.gives(c.level, w, c.level.getBlockState(w), 6) && (Ruin.built(c.level.getBlockState(w)) || k == 0)) {
                                        Ruin.gone(c.level, w);
                                    }
                                }
                                if (i < 6) {
                                    c.fx(Fx.DEBRIS, Vec3.atCenterOf(q), d, 1.1, 60, 0, 8, Block.getId(b));
                                }
                            }
                        }
                    }
                    for (FallingBlockEntity f : c.level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(at, at).inflate(9))) {
                        f.discard();
                    }
                }
                if (t % 5 == 0) {
                    for (LivingEntity e : c.foes(at, 10)) {
                        c.hurt(e, 13);
                    }
                }
                if (t % 40 == 0) {
                    c.sound(SoundEvents.WARDEN_ROAR, at, 14, 0.5);
                    c.sound(Reg.QUAKE.get(), g, 12, 0.6);
                }
                if (t == 304) {
                    c.fx(Fx.BLAST, at, 26, 56, 0);
                    c.fx(Fx.SHOCK, g, 64, 44, 0xFFC09A, RED, 0);
                    c.fx(Fx.RIPPLE, g, 38, 44, 26);
                    c.fx(Fx.CRACK, g, 24, 260, RED, 0, 0);
                    c.fx(Fx.PILLAR, g, new Vec3(0, 80, 0), 8, 36, 0xFFE0C8, RED, 0);
                    c.flash(at, 1.5, 28, 170, WHITE);
                    c.shake(g, 4.6, 60, 150);
                    c.sound(Reg.BOOM.get(), at, 20, 0.4);
                    c.hurt(g, 42, 90, 3.4);
                    Ruin.crater(c.level, g, 15, 0.7, 60, 1);
                    Ruin.topple(c.level, g, 44, 0.7, 1.7);
                }
                return true;
            });
        }) };

    // --- Helios --------------------------------------------------------------------------------------------------------------

    static final Power[] HELIOS = {
        Power.of("hurl", 16, 9, 14, c -> {
            Vec3 a = c.hand(), to = c.aim(80);
            LivingEntity e = c.target(80, 1.6);
            c.fx(Fx.PROP, a, to, 1.5, Moves.flight(a, to, 2.8), 0xFFC040, 14, Moves.SUNSPEAR + Moves.FLY);
            c.sound(SoundEvents.TRIDENT_THROW, a, 3, 0.7);
            c.sound(SoundEvents.BLAZE_SHOOT, a, 2, 1.3);
            Moves.hurl(c, a, to, e, 2.8, 1.5, w -> {
                c.fx(Fx.BLAST, w, 5, 28, 0);
                c.fx(Fx.PILLAR, c.ground(w), new Vec3(0, 16, 0), 0.9, 22, SUN, FIRE, 0);
                c.fx(Fx.SHOCK, c.ground(w), 9, 16, SUN, FIRE, 0);
                c.flash(w, 0.35, 7, 36, 0xFFF0C8);
                c.sound(SoundEvents.GENERIC_EXPLODE, w, 3, 0.9);
                c.shake(w, 0.9, 10, 36);
                c.hurt(w, 4.8, 25, 0.9);
                c.foes(w, 4.8).forEach(x -> x.setSecondsOnFire(8));
                Ruin.crater(c.level, w, 2.6, 0.8, 9, 1);
                Ruin.burn(c.level, w, 5, 0.45, false);
            });
        }),
        Power.of("clap", 15, 20, 260, c -> {
            Vec3 at = c.p.position();
            long now = c.level.getDayTime(), day = now % 24000;
            c.level.setDayTime(now - day + (day > 6000 ? 30000 : 6000));
            c.fx(Fx.SUN, at.add(0, 70, 0), at.add(0, 52, 0), 8, 170, SUN, FIRE, 0);
            c.fx(Fx.SHOCK, at, 40, 30, SUN, FIRE, 1);
            c.sky(at, 0.55, 170, 0xFFE2A0);
            c.flash(at, 1, 18, 80, 0xFFF6DC);
            c.sound(Reg.CHOIR.get(), at, 6, 1.2);
            c.sound(SoundEvents.BEACON_POWER_SELECT, at, 5, 0.6);
            c.act(150, t -> {
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(at, 42)) {
                        if (c.level.canSeeSky(BlockPos.containing(e.getX(), e.getY() + e.getBbHeight(), e.getZ()))) {
                            c.hurt(e, e.getMobType() == MobType.UNDEAD ? 18 : 6);
                            e.setSecondsOnFire(4);
                            c.give(e, MobEffects.BLINDNESS, 50, 0);
                        }
                    }
                }
                if (t == 12 || t == 60 || t == 110) {
                    Ruin.parch(c.level, at, 38, 0.35);
                }
                if (t % 5 == 0) {
                    Vec3 q = c.ground(c.about(at, 34).add(0, 16, 0));
                    c.fx(Fx.PILLAR, q, new Vec3(0, 50, 0), 0.8, 18, SUN, FIRE, 0);
                }
                return true;
            });
        }),
        Power.of("fan", 6, 18, 220, c -> {
            Divine.of(c.p).noFall = 260;
            c.fx(Fx.CHARIOT, c.p.position(), Vec3.ZERO, 1.25, 130, SUN, FIRE, c.p.getId());
            c.sound(Reg.HORN.get(), c.p.position(), 5, 1.2);
            c.sound(SoundEvents.HORSE_GALLOP, c.p.position(), 4, 0.8);
            Set<Integer> had = new HashSet<>();
            Vec3[] way = { c.look() };
            c.act(126, t -> {
                way[0] = way[0].scale(0.86).add(c.look().scale(0.14)).normalize();
                Vec3 v = way[0].scale(Math.min(1.5, 0.3 + t * 0.08)), at = c.p.position();
                if (c.p.isShiftKeyDown() && t > 10) {
                    return false;
                }
                c.p.setDeltaMovement(v);
                c.p.hurtMarked = true;
                c.p.fallDistance = 0;
                c.p.clearFire();
                Vec3 front = at.add(way[0].scale(3.4)).add(0, 1, 0);
                for (LivingEntity e : c.foes(front, 3.6)) {
                    if (had.add(e.getId())) {
                        c.hurt(e, 26);
                        c.shove(e, way[0].scale(1.4).add(0, 0.5, 0));
                        c.fx(Fx.BLAST, PowersFour.middle(e), 3, 20, 0);
                    }
                }
                if (t % 2 == 0) {
                    Ruin.smash(c.level, front, 2.8, 4, way[0]);
                }
                if (t % 3 == 0) {
                    // what's below burns
                    Vec3 g = c.ground(at);
                    if (at.y - g.y < 36) {
                        c.fx(Fx.PILLAR, g, new Vec3(0, 7, 0), 1.5, 26, 0xFFB04A, 0xFF5A1C, 1);
                        Ruin.burn(c.level, g, 4, 0.5, false);
                        for (LivingEntity e : c.foes(g.add(0, 1, 0), 5)) {
                            c.hurt(e, 8);
                            e.setSecondsOnFire(8);
                        }
                    }
                }
                if (t % 9 == 0) {
                    c.sound(SoundEvents.HORSE_GALLOP, at, 3, 0.8);
                    c.sound(SoundEvents.FIRECHARGE_USE, at, 2, 0.5);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("beam_in", 9, 18, 110, c -> {
            c.sound(SoundEvents.BEACON_ACTIVATE, c.p.position(), 5, 1.6);
            c.sound(Reg.CHOIR.get(), c.p.position(), 2, 1.6);
            int[] n = { 0 };
            Moves.stream(c, 64, 70, 2.1, 7.5, end -> {
                c.fx(Fx.BLAST, end, 4, 18, 0);
                c.foes(end, 4).forEach(x -> {
                    c.hurt(x, 4);
                    x.setSecondsOnFire(8);
                });
                Ruin.burn(c.level, end, 5, 0.4, false);
                if (n[0]++ % 3 == 0) {
                    Ruin.crater(c.level, end, 2.3, 0.8, 9, 1);
                    c.shake(end, 0.6, 8, 40);
                    c.sound(SoundEvents.GENERIC_EXPLODE, end, 2, 1.1);
                }
            });
        }),
        Power.of("judge", 33, 60, 800, c -> c.sky(c.p.position(), 0.8, 300, 0xFFB060), c -> {
            Vec3 f = c.ahead(), mid = c.spot(84), from = mid.subtract(f.scale(86)).add(0, 78, 0), end = c.ground(mid.add(f.scale(34)).add(0, 12, 0)).add(0, 1.5, 0);
            int life = 116;
            c.fx(Fx.CHARIOT, from, end, 4.6, life, SUN, FIRE, 0);
            c.sound(Reg.HORN.get(), mid, 14, 0.7);
            c.sound(SoundEvents.HORSE_DEATH, mid, 10, 0.6);
            c.act(life + 60, t -> {
                if (t < life) {
                    // the same way down that everyone sees it come
                    double k = Math.min(1, (t + 1.0) / life);
                    Vec3 q = from.lerp(end, k), at = new Vec3(q.x, end.y + (from.y - end.y) * (1 - k) * (1 - k), q.z), g = c.ground(at);
                    double over = at.y - g.y;
                    if (over < 34 && t % 2 == 0) {
                        double w = 5 + 5 * (1 - over / 34);
                        c.fx(Fx.PILLAR, g, new Vec3(0, 6 + w, 0), w * 0.36, 40, 0xFFB04A, 0xFF5A1C, 1);
                        Ruin.burn(c.level, g, w, 0.4, false);
                        c.hurt(g.add(0, 2, 0), w + 1, 12, 0.6);
                        c.foes(g, w + 1).forEach(e -> e.setSecondsOnFire(9));
                        if (over < 12) {
                            c.fx(Fx.BLAST, g.add(0, 1.4, 0), 8, 34, 0);
                            c.fx(Fx.CRACK, g, 7, 200, 0xFF7A1C, 0, 0);
                            c.shake(g, 1.8, 14, 80);
                            c.sound(Reg.BOOM.get(), g, 7, 0.9 + c.r.nextDouble() * 0.3);
                            c.hurt(g, 8, 18, 1.4);
                            Ruin.crater(c.level, g, 4.2, 0.6, 24, 1);
                            Ruin.topple(c.level, g, 13, 0.6, 1.2);
                        }
                    }
                }
                if (t == life) {
                    c.fx(Fx.BLAST, end.add(0, 3, 0), 21, 54, 0);
                    c.fx(Fx.PILLAR, end, new Vec3(0, 70, 0), 8, 60, 0xFFB04A, 0xFF5A1C, 1);
                    c.fx(Fx.SHOCK, end, 50, 36, SUN, FIRE, 0);
                    c.fx(Fx.RIPPLE, end, 30, 40, 22);
                    c.fx(Fx.CRACK, end, 20, 240, 0xFF8A2C, 0, 0);
                    c.flash(end, 1.4, 24, 150, 0xFFF2D0);
                    c.shake(end, 4, 50, 140);
                    c.sound(Reg.BOOM.get(), end, 18, 0.45);
                    c.hurt(end, 28, 84, 3);
                    Ruin.crater(c.level, end, 11, 0.7, 50, 1);
                    Ruin.topple(c.level, end, 32, 0.8, 1.6);
                    Ruin.burn(c.level, end, 26, 0.35, false);
                }
                return true;
            });
        }) };

    // --- Aeolus --------------------------------------------------------------------------------------------------------------

    /** What a tornado does to whatever it's over, each tick. */
    static void twist(Cast c, Vec3 at, double wide, double high, int t) {
        Vec3 g = c.ground(at.add(0, 6, 0));
        for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(g, g).inflate(wide + 7, 0, wide + 7).expandTowards(0, high, 0), c::foe)) {
            Vec3 d = g.subtract(e.position()).multiply(1, 0, 1);
            double far = Math.max(0.5, d.length()), rise = (e.getY() - g.y) / high, best = 2 + rise * wide * 0.8;
            if (far > wide * 0.6 + 7) {
                continue;
            }
            // round, in, and up; and out over the top
            Vec3 in = d.normalize(), round = new Vec3(-in.z, 0, in.x);
            if (e instanceof Titan) {
                c.shove(e, in.scale(0.3));
            } else {
                e.setDeltaMovement(e.getDeltaMovement().scale(0.55).add(round.scale(0.42 + rise * 0.3)).add(in.scale(far > best ? 0.24 : -0.1)).add(0, rise > 0.8 ? -0.05 : 0.19, 0));
                e.hurtMarked = true;
                e.fallDistance = Math.min(e.fallDistance, 14);
            }
            if (t % 10 == 0) {
                c.hurt(e, 5);
            }
        }
        List<FallingBlockEntity> up = c.level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(g, g).inflate(wide + 4, 0, wide + 4).expandTowards(0, high * 0.8, 0));
        for (FallingBlockEntity f : up) {
            Vec3 d = g.subtract(f.position()).multiply(1, 0, 1), in = d.normalize(), round = new Vec3(-in.z, 0, in.x);
            double how = (f.getY() - g.y) / high;
            f.setDeltaMovement(f.getDeltaMovement().scale(0.7).add(round.scale(0.34)).add(in.scale(d.length() > 3 + how * wide ? 0.2 : -0.12)).add(0, how > 0.18 + (f.getId() % 11) * 0.065 || f.tickCount > 160 ? 0.02 : 0.13, 0));
            f.hurtMarked = true;
        }
        // enough is enough: more than this in the air at once and the game would crawl
        boolean more = up.size() < 90;
        if (t % 6 == 0 && more) {
            Ruin.topple(c.level, g.add(0, 3, 0), wide * 0.55 + 3, 0.34, 0.9);
        }
        if (t % 2 == 0 && more && Ruin.allowed(c.level)) {
            Vec3 p = c.about(g, wide * 0.45 + 1);
            BlockPos q = new BlockPos((int) Math.floor(p.x), Ruin.top(c.level, p.x, p.z) - 1, (int) Math.floor(p.z));
            BlockState b = c.level.getBlockState(q);
            if (Math.abs(q.getY() - g.y) < 14 && Ruin.gives(c.level, q, b, 2.2)) {
                Ruin.fling(c.level, q, new Vec3(c.r.nextGaussian() * 0.2, 0.7 + c.r.nextDouble() * 0.4, c.r.nextGaussian() * 0.2));
            }
        }
        if (t % 5 == 0) {
            Ruin.each(c.level, g.add(0, 3, 0), wide * 0.6 + 2, 9, (q, d) -> {
                BlockState b = c.level.getBlockState(q);
                if (!b.isAir() && c.r.nextInt(3) == 0 && (b.is(net.minecraft.tags.BlockTags.LEAVES) || b.canBeReplaced() && b.getFluidState().isEmpty())) {
                    Ruin.gone(c.level, q);
                }
            });
        }
        if (t % 24 == 0) {
            c.sound(Reg.WAVE.get(), g, 8, 0.55);
            c.sound(SoundEvents.ELYTRA_FLYING, g, 3, 0.6);
        }
    }

    static final Power[] AEOLUS = {
        Power.of("wave", 13, 8, 22, c -> {
            Vec3 f = c.look(), a = c.p.position().add(0, 1, 0);
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, a, 5, 0.6);
            c.sound(Reg.WAVE.get(), a, 5, 1.7);
            c.shake(a, 0.9, 14, 36);
            c.act(12, t -> {
                Vec3 q = a.add(f.scale(2 + t * 2.4));
                double w = 2 + t * 0.6;
                c.spray(q, f.scale(0.9), t % 3 == 0 ? 8 : 14, 8, 0.5, 34, t % 3 == 0 ? WHITE : 0xC8BCA8);
                c.fx(Fx.BLAST, q, w * 0.9, 16, 3);
                if (t % 3 == 0) {
                    c.fx(Fx.SLASH, q, f, w + 1.5, 9, WIND, AIR, c.r.nextInt(120) - 60);
                }
                for (LivingEntity e : c.foes(q, w + 1)) {
                    if (t % 3 == 0) {
                        c.hurt(e, 5);
                    }
                    c.shove(e, f.scale(0.85).add(0, 0.24, 0));
                }
                Ruin.smash(c.level, q, Math.min(4, w), 0.6, f, false);
                if (t % 3 == 2) {
                    Ruin.topple(c.level, q.add(0, 1.5, 0), w + 2, 0.42, 1.5);
                }
                return true;
            });
        }),
        Power.of("slash", 12, 10, 34, c -> {
            Vec3 a = c.eye().add(0, -0.3, 0), f = c.look(), s = c.side();
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, a, 4, 1.3);
            for (int i = -2; i <= 2; i++) {
                Vec3 d = f.add(s.scale(i * 0.2)).normalize();
                int tilt = i * 26;
                Set<Integer> had = new HashSet<>();
                c.later((i + 2) * 2, () -> c.act(18, t -> {
                    Vec3 q = a.add(d.scale(2 + t * 2));
                    c.fx(Fx.SLASH, q, d, 2.7, 6, WIND, AIR, tilt);
                    for (LivingEntity e : c.foes(q, 2.4)) {
                        if (had.add(e.getId())) {
                            c.hurt(e, 14);
                            c.shove(e, d.scale(0.6).add(0, 0.2, 0));
                        }
                    }
                    // through trees and wooden walls, but not stone
                    Ruin.smash(c.level, q, 1.9, 2.1, d, false);
                    if (Cast.solid(c.level, BlockPos.containing(q)) && t > 0) {
                        c.fx(Fx.BLAST, q, 2, 18, 2);
                        return false;
                    }
                    return true;
                }));
            }
        }),
        Power.of("leap", 6, 8, 36, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.VORTEX, at, new Vec3(0, 20, 0), 7, 46, WIND, AIR, 4);
            c.fx(Fx.SHOCK, at, 14, 18, WIND, AIR, 0);
            c.sound(SoundEvents.ENDER_DRAGON_FLAP, at, 5, 0.9);
            c.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, at, 3, 0.5);
            Divine.of(c.p).noFall = 200;
            c.p.setDeltaMovement(c.look().multiply(0.7, 0, 0.7).add(0, 2.3, 0));
            c.p.hurtMarked = true;
            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(11), x -> x != c.p)) {
                boolean foe = c.foe(e);
                if (foe) {
                    c.hurt(e, 8);
                    c.shove(e, new Vec3(0, 2.5, 0));
                } else if (c.mine(e) || e instanceof net.minecraft.world.entity.player.Player) {
                    c.shove(e, new Vec3(0, 1.7, 0));
                    c.give(e, MobEffects.SLOW_FALLING, 200, 0);
                }
            }
            Ruin.topple(c.level, at.add(0, 3, 0), 9, 0.35, 0.3);
        }),
        Power.of("whirl", 12, 20, 260, c -> {
            Vec3[] at = { c.spot(54) };
            int life = 220;
            c.fx(Fx.TORNADO, at[0], new Vec3(0, 36, 0), 10, life, 0xC4CCD0, AIR, c.p.getId());
            c.sound(Reg.WAVE.get(), at[0], 9, 0.7);
            c.act(life, t -> {
                Vec3 d = c.wall(70).subtract(at[0]).multiply(1, 0, 1);
                at[0] = at[0].add(d.length() > 0.6 ? d.normalize().scale(0.6) : d);
                Vec3 g = c.ground(at[0].add(0, 6, 0));
                at[0] = new Vec3(at[0].x, g.y, at[0].z);
                twist(c, at[0], 10, 36, t);
                return true;
            });
        }),
        Power.of("storm", 28, 60, 820, c -> c.sky(c.p.position(), 0.85, 390, 0x66747C), c -> {
            Vec3 at = c.spot(70);
            int life = 300;
            Vec3[] go = new Vec3[6];
            double turn = c.r.nextDouble() * 6.28;
            for (int i = 0; i < 6; i++) {
                double a = turn + i * Math.PI * 2 / 5;
                go[i] = i == 5 ? new Vec3(0, 60, 0) : new Vec3(Math.cos(a) * 46, 40, Math.sin(a) * 46);
                c.fx(Fx.TORNADO, at.add(i, 0, -i), go[i], i == 5 ? 18 : 9, life, 0xC4CCD0, AIR, 0);
            }
            c.sound(Reg.HORN.get(), at, 12, 0.6);
            c.sound(Reg.WAVE.get(), at, 14, 0.45);
            c.shake(at, 1.4, life, 110);
            c.act(life, t -> {
                for (int i = 0; i < 6; i++) {
                    twist(c, Fx.roam(at.add(i, 0, -i), go[i], t, life), i == 5 ? 17 : 9, go[i].y, t + i);
                }
                if (t % 19 == 0) {
                    Vec3 q = c.ground(c.about(at, 40).add(0, 20, 0));
                    PowersOne.bolt(c, q.add(c.r.nextGaussian() * 8, 56, c.r.nextGaussian() * 8), q, 0.6, 3, 16);
                }
                if (t == life - 6) {
                    c.fx(Fx.SHOCK, at, 56, 34, WIND, AIR, 0);
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 20, 46, 3);
                    c.flash(at, 0.8, 14, 110, WIND);
                    c.shake(at, 3, 34, 120);
                    c.sound(Reg.BOOM.get(), at, 14, 0.7);
                    c.hurt(at, 34, 44, 3.4);
                    Ruin.topple(c.level, at, 34, 0.6, 1.7);
                }
                return true;
            });
        }) };

    private PowersFive() {
    }
}
