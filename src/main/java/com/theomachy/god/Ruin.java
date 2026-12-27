package com.theomachy.god;

import com.theomachy.Conf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayDeque;
import java.util.function.Consumer;

/** What powers do to the world: break it, burn it, flood it, freeze it, bury it in green. Big jobs are spread over a few ticks so the game keeps up. */
public final class Ruin {
    private record Job(ServerLevel level, BlockPos pos, Consumer<BlockPos> what) {
    }

    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();
    private static int falling;

    public static void clear() {
        JOBS.clear();
    }

    public static void tick() {
        falling = 0;
        long stop = System.nanoTime() + 12_000_000L;
        for (int i = 0; i < 6000 && !JOBS.isEmpty(); i++) {
            Job j = JOBS.poll();
            if (j.level.isLoaded(j.pos)) {
                j.what.accept(j.pos);
            }
            if ((i & 63) == 0 && System.nanoTime() > stop) {
                break;
            }
        }
    }

    public static void job(ServerLevel level, BlockPos p, Consumer<BlockPos> what) {
        if (JOBS.size() < 240000) {
            JOBS.add(new Job(level, p.immutable(), what));
        }
    }

    public static boolean allowed(ServerLevel level) {
        return Conf.RUIN.get() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** Whether this can be broken at all, and by something this strong. */
    public static boolean gives(ServerLevel level, BlockPos p, BlockState s, double force) {
        if (s.isAir() || !level.isInWorldBounds(p)) {
            return false;
        }
        float h = s.getDestroySpeed(level, p);
        return h >= 0 && h <= force;
    }

    /** Somebody built this. */
    public static boolean built(BlockState s) {
        return s.is(BlockTags.PLANKS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || s.is(BlockTags.WALLS) || s.is(BlockTags.FENCES) || s.is(BlockTags.FENCE_GATES) || s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS)
                || s.is(BlockTags.WOOL) || s.is(BlockTags.BEDS) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.LOGS) || s.is(BlockTags.STONE_BRICKS) || s.is(Tags.Blocks.GLASS) || s.is(Tags.Blocks.GLASS_PANES)
                || s.is(Tags.Blocks.COBBLESTONE) || s.is(Tags.Blocks.CHESTS) || s.is(Tags.Blocks.BOOKSHELVES) || s.is(Tags.Blocks.SANDSTONE) || s.is(Blocks.BRICKS) || s.is(Blocks.HAY_BLOCK) || s.is(Blocks.SMOOTH_STONE)
                || s.is(BlockTags.WOOL_CARPETS) || s.is(BlockTags.CAMPFIRES) || s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.LANTERN) || s.is(Blocks.QUARTZ_BLOCK) || s.is(Blocks.QUARTZ_PILLAR) || s.is(Blocks.QUARTZ_BRICKS);
    }

    static void gone(ServerLevel level, BlockPos p) {
        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | (level.getBlockState(p).getBlock() instanceof DoorBlock ? Block.UPDATE_NEIGHBORS : 0));
    }

    /** Send this block flying, for real: it comes down somewhere as a block. */
    public static void fling(ServerLevel level, BlockPos p, Vec3 v) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty() || falling >= 70 || !s.isCollisionShapeFullBlock(level, p)) {
            gone(level, p);
            return;
        }
        falling++;
        FallingBlockEntity f = FallingBlockEntity.fall(level, p, s);
        f.dropItem = false;
        f.setHurtsEntities(1.5f, 12);
        f.setDeltaMovement(v);
        f.hurtMarked = true;
    }

    private static void debris(ServerLevel level, Vec3 at, Vec3 way, double speed, int n, BlockState s) {
        if (!s.isAir()) {
            Fx.DEBRIS.at(level, at, way, speed, 90, 0, n, Block.getId(s));
        }
    }

    /** What the ground is made of here, for things to be thrown up from. */
    public static BlockState under(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y - 0.5, at.z);
        for (int i = 0; i < 4; i++) {
            BlockState s = level.getBlockState(p.below(i));
            if (!s.isAir() && s.getFluidState().isEmpty()) {
                return s;
            }
        }
        return Blocks.DIRT.defaultBlockState();
    }

    /** A hole in the world, ragged at the edge, with pieces thrown out of it. burn is how likely each part of the rim is to catch: 1 ordinary fire, 2 soul fire. */
    public static void crater(ServerLevel level, Vec3 at, double radius, double deep, double force, int burn) {
        BlockState s = under(level, at);
        debris(level, at.add(0, 0.6, 0), new Vec3(0, 1, 0), 0.35 + radius * 0.06, (int) Math.min(90, 10 + radius * 9), s);
        if (!allowed(level)) {
            return;
        }
        RandomSource r = level.random;
        double seed = r.nextDouble() * 100;
        int n = Mth.ceil(radius + 1);
        BlockPos c = BlockPos.containing(at);
        for (int y = n; y >= -n; y--) {
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double a = Math.atan2(z, x), edge = radius * (0.86 + 0.14 * Math.sin(a * 3 + seed) + 0.10 * Math.sin(a * 7 + seed * 2)), h = y < 0 ? y / deep : y, d = Math.sqrt(x * x + z * z + h * h) / edge;
                    if (d > 1.12) {
                        continue;
                    }
                    BlockPos p = c.offset(x, y, z);
                    boolean rim = d > 0.88;
                    job(level, p, q -> {
                        BlockState b = level.getBlockState(q);
                        if (!gives(level, q, b, force)) {
                            return;
                        }
                        if (rim) {
                            scorch(level, q, b, burn);
                        } else if (r.nextInt(14) == 0) {
                            Vec3 o = Vec3.atCenterOf(q).subtract(at).normalize();
                            fling(level, q, new Vec3(o.x * 0.7, 0.55 + r.nextDouble() * 0.7, o.z * 0.7));
                        } else {
                            gone(level, q);
                        }
                    });
                }
            }
        }
    }

    private static void scorch(ServerLevel level, BlockPos p, BlockState b, int burn) {
        RandomSource r = level.random;
        if (b.is(Blocks.GRASS_BLOCK) || b.is(BlockTags.DIRT)) {
            level.setBlock(p, (burn == 2 ? Blocks.SOUL_SOIL : r.nextInt(3) == 0 ? Blocks.COAL_BLOCK : Blocks.COARSE_DIRT).defaultBlockState(), 2);
        } else if (b.is(Tags.Blocks.STONE) && burn == 1 && r.nextInt(5) == 0) {
            level.setBlock(p, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        } else if (b.is(BlockTags.SAND) && burn == 1) {
            level.setBlock(p, Blocks.GLASS.defaultBlockState(), 2);
        } else if (!b.isCollisionShapeFullBlock(level, p)) {
            gone(level, p);
        }
        if (burn > 0 && r.nextInt(3) == 0) {
            light(level, p.above(), burn == 2);
        }
    }

    public static void light(ServerLevel level, BlockPos p, boolean soul) {
        if (allowed(level) && level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty()) {
            BlockState f = BaseFireBlock.getState(level, p);
            if (soul && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                if (gives(level, p.below(), level.getBlockState(p.below()), 3)) {
                    level.setBlock(p.below(), Blocks.SOUL_SOIL.defaultBlockState(), 2);
                    f = Blocks.SOUL_FIRE.defaultBlockState();
                }
            }
            if (f.canSurvive(level, p)) {
                level.setBlock(p, f, 3);
            }
        }
    }

    /** Set fire to anything that will burn, and to some of the ground. */
    public static void burn(ServerLevel level, Vec3 at, double radius, double chance, boolean soul) {
        each(level, at, radius, radius * 0.8, (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.ignitedByLava() && level.random.nextDouble() < chance * 1.6 * (1.15 - d)) {
                for (Direction s : Direction.values()) {
                    if (level.getBlockState(q.relative(s)).isAir()) {
                        level.setBlock(q.relative(s), soul && s == Direction.UP ? Blocks.FIRE.defaultBlockState() : BaseFireBlock.getState(level, q.relative(s)), 3);
                        break;
                    }
                }
            } else if (!b.isAir() && level.getBlockState(q.above()).isAir() && level.random.nextDouble() < chance * 0.35 * (1.1 - d)) {
                light(level, q.above(), soul);
            }
        });
    }

    interface Each {
        void at(BlockPos p, double d);
    }

    static void each(ServerLevel level, Vec3 at, double radius, double high, Each what) {
        if (!allowed(level)) {
            return;
        }
        int n = Mth.ceil(radius), m = Mth.ceil(high);
        BlockPos c = BlockPos.containing(at);
        for (int y = -m; y <= m; y++) {
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double d = Math.sqrt((x * x + z * z) / (radius * radius) + y * y / (high * high));
                    if (d <= 1) {
                        job(level, c.offset(x, y, z), q -> what.at(q, d));
                    }
                }
            }
        }
    }

    /** Everything built here is shaken loose and comes down. how: 1 brings down most of a house. */
    public static void topple(ServerLevel level, Vec3 at, double radius, double how, double push) {
        each(level, at, radius, Math.min(radius, 26), (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.isAir() || !built(b) || !gives(level, q, b, 6) || level.random.nextDouble() > how * (1.25 - d * 0.7)) {
                return;
            }
            Vec3 o = Vec3.atCenterOf(q).subtract(at).multiply(1, 0, 1).normalize().scale(push);
            if (level.random.nextInt(5) < 3 && falling < 70) {
                fling(level, q, new Vec3(o.x * level.random.nextDouble(), 0.12 + level.random.nextDouble() * push * 0.7, o.z * level.random.nextDouble()));
            } else {
                gone(level, q);
            }
        });
    }

    /** The ground breaks: cracks run out from the middle, and pieces of it jump. */
    public static void quake(ServerLevel level, Vec3 at, double radius, int cracks) {
        topple(level, at, radius, 0.55, 0.25);
        if (!allowed(level)) {
            return;
        }
        RandomSource r = level.random;
        for (int k = 0; k < cracks; k++) {
            double a = k * Math.PI * 2 / cracks + r.nextGaussian() * 0.2, x = at.x, z = at.z;
            for (double d = 1; d < radius; d += 0.8) {
                a += r.nextGaussian() * 0.16;
                x += Math.cos(a) * 0.8;
                z += Math.sin(a) * 0.8;
                int deep = 1 + (int) ((1 - d / radius) * 7), wide = d < radius * 0.4 ? 1 : 0;
                for (int w = 0; w <= wide; w++) {
                    BlockPos top = BlockPos.containing(Cast.ground(level, new Vec3(x + w, at.y + 3, z))).below();
                    for (int i = 0; i < deep; i++) {
                        job(level, top.below(i), q -> {
                            if (gives(level, q, level.getBlockState(q), 50)) {
                                gone(level, q);
                            }
                        });
                    }
                }
            }
        }
    }

    /** Break what's weaker than this in a ball, throwing some of it along. */
    public static void smash(ServerLevel level, Vec3 at, double radius, double force, Vec3 along) {
        if (!allowed(level)) {
            return;
        }
        int n = Mth.ceil(radius), told = 0;
        BlockPos c = BlockPos.containing(at);
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
            if (q.distToCenterSqr(at) > radius * radius) {
                continue;
            }
            BlockState b = level.getBlockState(q);
            if (!gives(level, q, b, force) || b.getBlock() instanceof LiquidBlock) {
                continue;
            }
            if (told++ < 2) {
                debris(level, Vec3.atCenterOf(q), along.add(0, 0.4, 0).normalize(), 0.5, 7, b);
            }
            if (level.random.nextInt(6) == 0) {
                fling(level, q.immutable(), along.scale(0.6).add(0, 0.3, 0));
            } else {
                gone(level, q.immutable());
            }
        }
    }

    /** Water lies here a little while: it has no spring, so it drains away. */
    public static void wet(ServerLevel level, BlockPos p, int depth) {
        if (allowed(level) && level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty() && !level.dimensionType().ultraWarm()) {
            level.setBlock(p, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, Mth.clamp(8 - depth, 1, 7)), 3);
            level.scheduleTick(p, net.minecraft.world.level.material.Fluids.FLOWING_WATER, 20 + level.random.nextInt(30));
        }
    }

    public static void freeze(ServerLevel level, Vec3 at, double radius) {
        each(level, at, radius, radius * 0.7, (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.is(Blocks.WATER)) {
                level.setBlock(q, (d < 0.6 ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState(), 3);
            } else if (b.is(Blocks.LAVA)) {
                level.setBlock(q, Blocks.OBSIDIAN.defaultBlockState(), 3);
            } else if (b.is(BlockTags.FIRE)) {
                gone(level, q);
            } else if (b.is(BlockTags.LEAVES) && level.random.nextInt(3) == 0) {
                level.setBlock(q, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
            } else if (b.canBeReplaced() && b.getFluidState().isEmpty() && level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP) && Blocks.SNOW.defaultBlockState().canSurvive(level, q)) {
                level.setBlock(q, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + level.random.nextInt(Math.max(1, (int) (4 * (1.2 - d))))), 2);
            }
        });
    }

    /** Everything that can grow, grows; and flowers come up. */
    public static void bloom(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, radius * 0.6, (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if ((b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.SOUL_SOIL)) && !level.getBlockState(q.above()).isSolidRender(level, q.above())) {
                level.setBlock(q, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            } else if (b.getBlock() instanceof BonemealableBlock g && !b.is(Blocks.GRASS_BLOCK) && r.nextDouble() < how * 0.8 && g.isValidBonemealTarget(level, q, b, false)) {
                g.performBonemeal(level, r, q, b);
            } else if (b.is(Blocks.GRASS_BLOCK) && level.getBlockState(q.above()).isAir() && r.nextDouble() < how * 0.28) {
                Block[] f = { Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.PINK_TULIP, Blocks.GRASS, Blocks.GRASS, Blocks.ALLIUM };
                level.setBlock(q.above(), f[r.nextInt(f.length)].defaultBlockState(), 2);
            }
        });
    }

    /** The green takes a place over: walls turn to leaves and moss, roofs go, trees come up through the floors. */
    public static void overgrow(ServerLevel level, Vec3 at, double radius, double how, boolean vines) {
        each(level, at, radius, radius * 0.8, (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if (b.isAir() || r.nextDouble() > how * (1.2 - d)) {
                return;
            }
            if (built(b) && gives(level, q, b, 5)) {
                int k = r.nextInt(10);
                if (k < 4) {
                    gone(level, q);
                } else if (k < 6) {
                    level.setBlock(q, (vines ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
                } else if (k < 9) {
                    level.setBlock(q, (b.is(BlockTags.PLANKS) || b.is(BlockTags.LOGS) ? Blocks.ROOTED_DIRT : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), 2);
                } else {
                    level.setBlock(q, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                }
            } else if (b.is(Blocks.GRASS_BLOCK) && r.nextInt(3) == 0) {
                level.setBlock(q, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                if (level.getBlockState(q.above()).isAir() && r.nextInt(3) == 0) {
                    level.setBlock(q.above(), (vines ? Blocks.FLOWERING_AZALEA : Blocks.FERN).defaultBlockState(), 2);
                }
            }
        });
    }

    /** Turn a place to stone: those things that were soft and living. */
    public static void petrify(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, radius * 0.6, (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (level.random.nextDouble() < how * (1.1 - d)) {
                if (b.is(BlockTags.LEAVES) || b.is(BlockTags.LOGS) || b.is(BlockTags.PLANKS)) {
                    level.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                } else if (b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT)) {
                    level.setBlock(q, (level.random.nextBoolean() ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState(), 2);
                }
            }
        });
    }

    public static int top(ServerLevel level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    private Ruin() {
    }
}
