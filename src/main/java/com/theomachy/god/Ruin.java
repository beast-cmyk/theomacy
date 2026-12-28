package com.theomachy.god;

import com.theomachy.Conf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** What powers do to the world: break it, burn it, flood it, freeze it, bury it in green. Big jobs are spread over a few ticks so the game keeps up. */
public final class Ruin {
    private record Job(ServerLevel level, BlockPos pos, Consumer<BlockPos> what) {
    }

    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();
    private static int falling;

    // what stood where before any power touched it, so that time can be turned back
    private static final int REMEMBERED = 260000;
    private static final Map<ResourceKey<Level>, LinkedHashMap<BlockPos, BlockState>> WAS = new HashMap<>();
    private static final ArrayList<FallingBlockEntity> THROWN = new ArrayList<>();

    public static void clear() {
        JOBS.clear();
        WAS.clear();
        THROWN.clear();
    }

    private static LinkedHashMap<BlockPos, BlockState> was(ServerLevel level) {
        return WAS.computeIfAbsent(level.dimension(), k -> new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<BlockPos, BlockState> e) {
                return size() > REMEMBERED;
            }
        });
    }

    private static void note(ServerLevel level, BlockPos p) {
        was(level).putIfAbsent(p.immutable(), level.getBlockState(p));
    }

    /** Change a block, and remember what it was. */
    public static void put(ServerLevel level, BlockPos p, BlockState s, int flags) {
        note(level, p);
        level.setBlock(p, s, flags);
    }

    /** Everything that powers changed near here, lowest first, to be put back a little at a time. It's forgotten as it's handed over. */
    static List<Map.Entry<BlockPos, BlockState>> changed(ServerLevel level, Vec3 at, double radius) {
        List<Map.Entry<BlockPos, BlockState>> l = new ArrayList<>();
        // what's still in the air has nowhere to come down
        for (FallingBlockEntity f : THROWN) {
            if (f.level() == level && f.position().distanceTo(at) < radius + 40) {
                f.discard();
            }
        }
        was(level).entrySet().removeIf(e -> {
            if (e.getKey().distToCenterSqr(at) > radius * radius) {
                return false;
            }
            if (level.getBlockState(e.getKey()) != e.getValue()) {
                l.add(Map.entry(e.getKey(), e.getValue()));
            }
            return true;
        });
        l.sort((a, b) -> Integer.compare(a.getKey().getY(), b.getKey().getY()));
        return l;
    }

    /** Put one back, without the ones round it noticing: they may not be there yet. */
    static void restore(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Pieces of something that was never really there, wherever they were thrown: what was in their place comes back. */
    static void sweep(ServerLevel level, Vec3 at, double radius, java.util.function.Predicate<BlockState> what) {
        was(level).forEach((p, b) -> {
            if (b != null && p.distToCenterSqr(at) < radius * radius && !what.test(b) && what.test(level.getBlockState(p))) {
                restore(level, p, b);
            }
        });
    }

    public static void tick() {
        falling = 0;
        for (int i = THROWN.size() - 1; i >= 0; i--) {
            FallingBlockEntity f = THROWN.get(i);
            if (f.isRemoved()) {
                // where it came down there was nothing
                for (int k = -1; k <= 1; k++) {
                    BlockPos at = f.blockPosition().above(k);
                    if (f.level() instanceof ServerLevel l && l.isLoaded(at) && l.getBlockState(at).is(f.getBlockState().getBlock()) && !was(l).containsKey(at) && (k == 0 || l.getBlockState(at.above()).isAir() && built(l.getBlockState(at)))) {
                        was(l).put(at.immutable(), Blocks.AIR.defaultBlockState());
                    }
                }
                THROWN.remove(i);
            }
        }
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
        put(level, p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | (level.getBlockState(p).getBlock() instanceof DoorBlock ? Block.UPDATE_NEIGHBORS : 0));
    }

    /** Send this block flying, for real: it comes down somewhere as a block. */
    public static void fling(ServerLevel level, BlockPos p, Vec3 v) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.hasBlockEntity() || !s.getFluidState().isEmpty() || falling >= 70 || !s.isCollisionShapeFullBlock(level, p)) {
            gone(level, p);
            return;
        }
        falling++;
        note(level, p);
        FallingBlockEntity f = FallingBlockEntity.fall(level, p, s);
        if (THROWN.size() < 4000) {
            THROWN.add(f);
        }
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
            put(level, p, (burn == 2 ? Blocks.SOUL_SOIL : r.nextInt(3) == 0 ? Blocks.COAL_BLOCK : Blocks.COARSE_DIRT).defaultBlockState(), 2);
        } else if (b.is(Tags.Blocks.STONE) && burn == 1 && r.nextInt(5) == 0) {
            put(level, p, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        } else if (b.is(BlockTags.SAND) && burn == 1) {
            put(level, p, Blocks.GLASS.defaultBlockState(), 2);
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
                    put(level, p.below(), Blocks.SOUL_SOIL.defaultBlockState(), 2);
                    f = Blocks.SOUL_FIRE.defaultBlockState();
                }
            }
            if (f.canSurvive(level, p)) {
                put(level, p, f, 3);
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
                        put(level, q.relative(s), soul && s == Direction.UP ? Blocks.FIRE.defaultBlockState() : BaseFireBlock.getState(level, q.relative(s)), 3);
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
        smash(level, at, radius, force, along, true);
    }

    /** The same; soil says whether the ground goes too, or only what stands on it. */
    public static void smash(ServerLevel level, Vec3 at, double radius, double force, Vec3 along, boolean soil) {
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
            if (!gives(level, q, b, force) || b.getBlock() instanceof LiquidBlock || !soil && !built(b) && !b.is(BlockTags.LEAVES) && !b.canBeReplaced() && b.isCollisionShapeFullBlock(level, q)) {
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
            put(level, p, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, Mth.clamp(8 - depth, 1, 7)), 3);
            level.scheduleTick(p, net.minecraft.world.level.material.Fluids.FLOWING_WATER, 20 + level.random.nextInt(30));
        }
    }

    public static void freeze(ServerLevel level, Vec3 at, double radius) {
        each(level, at, radius, radius * 0.7, (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.is(Blocks.WATER)) {
                put(level, q, (d < 0.6 ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState(), 3);
            } else if (b.is(Blocks.LAVA)) {
                put(level, q, Blocks.OBSIDIAN.defaultBlockState(), 3);
            } else if (b.is(BlockTags.FIRE)) {
                gone(level, q);
            } else if (b.is(BlockTags.LEAVES) && level.random.nextInt(3) == 0) {
                put(level, q, Blocks.SNOW_BLOCK.defaultBlockState(), 2);
            } else if (b.canBeReplaced() && b.getFluidState().isEmpty() && level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP) && Blocks.SNOW.defaultBlockState().canSurvive(level, q)) {
                put(level, q, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + level.random.nextInt(Math.max(1, (int) (4 * (1.2 - d))))), 2);
            }
        });
    }

    /** Everything that can grow, grows; and flowers come up. */
    public static void bloom(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, radius * 0.6, (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if ((b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.SOUL_SOIL)) && !level.getBlockState(q.above()).isSolidRender(level, q.above())) {
                put(level, q, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            } else if (b.getBlock() instanceof BonemealableBlock g && !b.is(Blocks.GRASS_BLOCK) && r.nextDouble() < how * 0.8 && g.isValidBonemealTarget(level, q, b, false)) {
                g.performBonemeal(level, r, q, b);
            } else if (b.is(Blocks.GRASS_BLOCK) && level.getBlockState(q.above()).isAir() && r.nextDouble() < how * 0.28) {
                Block[] f = { Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.PINK_TULIP, Blocks.GRASS, Blocks.GRASS, Blocks.ALLIUM };
                put(level, q.above(), f[r.nextInt(f.length)].defaultBlockState(), 2);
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
                    put(level, q, (vines ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
                } else if (k < 9) {
                    put(level, q, (b.is(BlockTags.PLANKS) || b.is(BlockTags.LOGS) ? Blocks.ROOTED_DIRT : Blocks.MOSSY_COBBLESTONE).defaultBlockState(), 2);
                } else {
                    put(level, q, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                }
            } else if (b.is(Blocks.GRASS_BLOCK) && r.nextInt(3) == 0) {
                put(level, q, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                if (level.getBlockState(q.above()).isAir() && r.nextInt(3) == 0) {
                    put(level, q.above(), (vines ? Blocks.FLOWERING_AZALEA : Blocks.FERN).defaultBlockState(), 2);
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
                    put(level, q, Blocks.STONE.defaultBlockState(), 2);
                } else if (b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT)) {
                    put(level, q, (level.random.nextBoolean() ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState(), 2);
                }
            }
        });
    }

    /** Every light goes out. */
    public static void darken(ServerLevel level, Vec3 at, double radius) {
        each(level, at, radius, Math.min(radius, 24), (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.isAir()) {
                return;
            }
            if (b.is(BlockTags.CAMPFIRES) || b.is(BlockTags.CANDLES) || b.is(Blocks.REDSTONE_LAMP) || b.is(Blocks.REDSTONE_TORCH) || b.is(Blocks.FURNACE)) {
                if (b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)) {
                    put(level, q, b.setValue(BlockStateProperties.LIT, false), 2);
                }
            } else if (b.is(Blocks.TORCH) || b.is(Blocks.WALL_TORCH) || b.is(Blocks.LANTERN) || b.is(Blocks.SOUL_LANTERN) || b.is(Blocks.SOUL_TORCH) || b.is(Blocks.SOUL_WALL_TORCH) || b.is(BlockTags.FIRE)) {
                gone(level, q);
            } else if (b.is(Blocks.GLOWSTONE) || b.is(Blocks.SEA_LANTERN) || b.is(Blocks.SHROOMLIGHT) || b.is(Blocks.JACK_O_LANTERN)) {
                put(level, q, (b.is(Blocks.JACK_O_LANTERN) ? Blocks.CARVED_PUMPKIN : Blocks.SMOOTH_BASALT).defaultBlockState(), 2);
            }
        });
    }

    /** A hundred years go by: wood rots away, stone cracks and grows moss, copper turns green, crops ripen and die. */
    public static void age(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, Math.min(radius, 26), (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if (b.isAir() || r.nextDouble() > how * (1.2 - d)) {
                return;
            }
            int k = r.nextInt(10);
            if (b.is(Blocks.STONE_BRICKS)) {
                put(level, q, (k < 5 ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS).defaultBlockState(), 2);
            } else if (b.is(Blocks.CRACKED_STONE_BRICKS) || b.is(Blocks.MOSSY_COBBLESTONE) || b.is(Blocks.MOSSY_STONE_BRICKS)) {
                if (k < 6) {
                    dust(level, q, b);
                }
            } else if (b.is(Blocks.COBBLESTONE)) {
                put(level, q, (k < 8 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRAVEL).defaultBlockState(), 2);
            } else if (b.is(Blocks.IRON_BLOCK) || b.is(Blocks.COPPER_BLOCK) || b.is(Blocks.CUT_COPPER)) {
                put(level, q, (b.is(Blocks.CUT_COPPER) ? Blocks.OXIDIZED_CUT_COPPER : Blocks.OXIDIZED_COPPER).defaultBlockState(), 2);
            } else if (b.is(BlockTags.LEAVES) || b.is(BlockTags.FLOWERS) || b.is(BlockTags.CROPS)) {
                gone(level, q);
            } else if (b.is(Blocks.GRASS_BLOCK)) {
                if (k < 3) {
                    put(level, q, (k == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState(), 2);
                }
            } else if (built(b) && gives(level, q, b, 6)) {
                dust(level, q, b);
            }
        });
    }

    private static void dust(ServerLevel level, BlockPos q, BlockState b) {
        if (level.random.nextInt(9) == 0) {
            debris(level, Vec3.atCenterOf(q), new Vec3(0, 0.3, 0), 0.12, 6, b);
        }
        gone(level, q);
    }

    /** Whatever grows here dies. */
    public static void wither(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, Math.min(radius, 26), (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if (b.isAir() || r.nextDouble() > how * (1.25 - d)) {
                return;
            }
            if (b.is(BlockTags.LEAVES) || b.is(BlockTags.CROPS) || b.is(Blocks.VINE) || b.is(Blocks.TALL_GRASS)) {
                gone(level, q);
            } else if (b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.MOSS_BLOCK)) {
                int k = r.nextInt(12);
                put(level, q, (k < 6 ? Blocks.COARSE_DIRT : k < 9 ? Blocks.PODZOL : k < 11 ? Blocks.DIRT : Blocks.SOUL_SOIL).defaultBlockState(), 2);
            } else if (b.is(BlockTags.FLOWERS) || b.is(Blocks.GRASS) || b.is(Blocks.FERN) || b.is(BlockTags.SAPLINGS)) {
                put(level, q, r.nextInt(3) == 0 && Blocks.DEAD_BUSH.defaultBlockState().canSurvive(level, q) ? Blocks.DEAD_BUSH.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        });
    }

    /** The heat of noon: water boils away, snow and ice go, grass burns up; and whatever will catch, does. */
    public static void parch(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, Math.min(radius, 12), (q, d) -> {
            BlockState b = level.getBlockState(q);
            RandomSource r = level.random;
            if (b.isAir() || !level.canSeeSky(q.above()) || r.nextDouble() > how * (1.3 - d)) {
                return;
            }
            if (b.is(Blocks.WATER) || b.is(BlockTags.SNOW) || b.is(BlockTags.ICE)) {
                gone(level, q);
            } else if (b.is(Blocks.GRASS_BLOCK)) {
                put(level, q, (r.nextInt(3) == 0 ? Blocks.SAND : Blocks.COARSE_DIRT).defaultBlockState(), 2);
            } else if (b.is(Blocks.SAND) && r.nextInt(5) == 0) {
                put(level, q, Blocks.GLASS.defaultBlockState(), 2);
            } else if (b.ignitedByLava()) {
                light(level, q.above(), false);
            }
        });
    }

    /** A shaft straight down. */
    public static void shaft(ServerLevel level, Vec3 at, double radius, int deep) {
        if (!allowed(level)) {
            return;
        }
        int n = Mth.ceil(radius + 1);
        BlockPos c = BlockPos.containing(at);
        for (int y = 6; y >= -deep; y--) {
            double w = radius * (1 - Math.max(0, -y) * 0.35 / deep);
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    double a = Math.atan2(z, x), d = Math.sqrt(x * x + z * z) / (w * (0.9 + 0.1 * Math.sin(a * 5 + y * 0.4)));
                    if (d > 1.18) {
                        continue;
                    }
                    int yy = y;
                    job(level, c.offset(x, y, z), q -> {
                        BlockState b = level.getBlockState(q);
                        if (!gives(level, q, b, 50) && b.getFluidState().isEmpty()) {
                            return;
                        }
                        if (d <= 1) {
                            put(level, q, yy == -deep ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                        } else if (yy <= 0) {
                            put(level, q, (level.random.nextInt(3) == 0 ? Blocks.BLACKSTONE : level.random.nextInt(9) == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.BASALT).defaultBlockState(), 2);
                        }
                    });
                }
            }
        }
    }

    /** The land itself is pushed up by this much here, with whatever is on it. */
    public static void lift(ServerLevel level, int x, int z, int by) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top - 1, z);
        // the ground is under anything that was built or grew on it
        for (int i = 0; i < 24 && (level.getBlockState(p).isAir() || built(level.getBlockState(p)) || !level.getBlockState(p).isCollisionShapeFullBlock(level, p)); i++) {
            p.setY(p.getY() - 1);
        }
        int soil = p.getY(), high = Math.min(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), soil + 26);
        BlockState skin = level.getBlockState(p), under = level.getBlockState(p.below());
        if (!skin.getFluidState().isEmpty() || !gives(level, p, skin, 60)) {
            skin = Blocks.STONE.defaultBlockState();
        }
        for (int y = high; y > soil; y--) {
            BlockPos from = new BlockPos(x, y, z), to = from.above(by);
            BlockState b = level.getBlockState(from);
            if (!b.isAir() || !level.getBlockState(to).isAir()) {
                if (level.isInWorldBounds(to) && !b.hasBlockEntity()) {
                    put(level, to, b, 2 | 16);
                }
            }
        }
        for (int y = soil + by; y > soil - 1; y--) {
            BlockPos q = new BlockPos(x, y, z);
            if (level.isInWorldBounds(q)) {
                int deep = soil + by - y;
                put(level, q, deep == 0 ? skin : deep < 3 && under.is(BlockTags.DIRT) ? under : level.random.nextInt(5) == 0 ? Blocks.ANDESITE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2 | 16);
            }
        }
    }

    /** A field of poppies. */
    public static void poppies(ServerLevel level, Vec3 at, double radius, double how) {
        each(level, at, radius, 5, (q, d) -> {
            if (level.getBlockState(q).is(Blocks.GRASS_BLOCK) && level.getBlockState(q.above()).isAir() && level.random.nextDouble() < how * (1.3 - d)) {
                put(level, q.above(), Blocks.POPPY.defaultBlockState(), 2);
            }
        });
    }

    /** A tree, all at once, through whatever was in the way. */
    public static void tree(ServerLevel level, Vec3 at, int high) {
        if (!allowed(level)) {
            return;
        }
        RandomSource r = level.random;
        BlockPos foot = BlockPos.containing(at);
        boolean dark = r.nextInt(3) == 0;
        BlockState log = (dark ? Blocks.DARK_OAK_LOG : Blocks.OAK_LOG).defaultBlockState(), leaf = (dark ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        int thick = high > 15 ? 1 : 0;
        double lx = r.nextGaussian() * 0.12, lz = r.nextGaussian() * 0.12;
        for (int y = -2; y <= high; y++) {
            for (int x = 0; x <= thick; x++) {
                for (int z = 0; z <= thick; z++) {
                    grow(level, foot.offset(x + (int) Math.round(lx * y), y, z + (int) Math.round(lz * y)), log, true);
                }
            }
        }
        // a few boughs, and a crown on each
        int boughs = 3 + high / 5;
        for (int i = 0; i <= boughs; i++) {
            double a = i * 2.4 + r.nextDouble(), y = i == boughs ? high : high * (0.6 + 0.36 * i / boughs), out = i == boughs ? 0 : 2 + r.nextDouble() * high * 0.24, w = 1.6 + high * 0.055 + r.nextDouble() * 0.8;
            double bx = foot.getX() + lx * y, bz = foot.getZ() + lz * y;
            for (double t = 0; t < out; t += 0.7) {
                grow(level, BlockPos.containing(bx + Math.cos(a) * t + 0.5, foot.getY() + y + t * 0.4, bz + Math.sin(a) * t + 0.5), log, true);
            }
            Vec3 c = new Vec3(bx + Math.cos(a) * out + 0.5, foot.getY() + y + out * 0.4 + 0.5, bz + Math.sin(a) * out + 0.5);
            int n = Mth.ceil(w);
            for (int x = -n; x <= n; x++) {
                for (int k = -n; k <= n; k++) {
                    for (int z = -n; z <= n; z++) {
                        if (x * x + k * k * 1.7 + z * z < w * w * (0.55 + r.nextDouble() * 0.6)) {
                            grow(level, BlockPos.containing(c.x + x, c.y + k, c.z + z), leaf, false);
                        }
                    }
                }
            }
        }
    }

    private static void grow(ServerLevel level, BlockPos p, BlockState s, boolean through) {
        job(level, p, q -> {
            BlockState b = level.getBlockState(q);
            if ((b.canBeReplaced() || through && (built(b) || b.is(BlockTags.LEAVES) || b.is(BlockTags.DIRT)) && gives(level, q, b, 6)) && !b.hasBlockEntity()) {
                put(level, q, s, 2);
            }
        });
    }

    /** Shut someone in ice. Gives back where it was put. */
    static java.util.List<BlockPos> encase(ServerLevel level, net.minecraft.world.phys.AABB b) {
        java.util.List<BlockPos> l = new java.util.ArrayList<>();
        if (!allowed(level)) {
            return l;
        }
        for (BlockPos q : BlockPos.betweenClosed(Mth.floor(b.minX - 0.4), Mth.floor(b.minY), Mth.floor(b.minZ - 0.4), Mth.floor(b.maxX + 0.4), Mth.floor(b.maxY + 0.3), Mth.floor(b.maxZ + 0.4))) {
            if (l.size() < 60 && level.getBlockState(q).canBeReplaced() && level.random.nextInt(9) > 0) {
                put(level, q.immutable(), Blocks.ICE.defaultBlockState(), 3);
                l.add(q.immutable());
            }
        }
        return l;
    }

    /** A spire of ice, pointed at the top. */
    public static void ice(ServerLevel level, Vec3 at, int high) {
        if (!allowed(level)) {
            return;
        }
        BlockPos foot = BlockPos.containing(at);
        double lx = level.random.nextGaussian() * 0.16, lz = level.random.nextGaussian() * 0.16, wide = 0.9 + high * 0.13;
        int n = Mth.ceil(wide);
        for (int y = -1; y <= high; y++) {
            double w = wide * (1 - (double) y / (high + 1));
            for (int x = -n; x <= n; x++) {
                for (int z = -n; z <= n; z++) {
                    if (x * x + z * z <= w * w + 0.2) {
                        int k = level.random.nextInt(5);
                        grow(level, foot.offset(x + (int) Math.round(lx * y), y, z + (int) Math.round(lz * y)), (k == 0 ? Blocks.ICE : k == 1 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState(), true);
                    }
                }
            }
        }
    }

    /** Snow piles up here. */
    public static void drift(ServerLevel level, Vec3 at, double radius) {
        each(level, at, radius, 3, (q, d) -> {
            BlockState b = level.getBlockState(q), under = level.getBlockState(q.below());
            if (b.canBeReplaced() && b.getFluidState().isEmpty() && under.isFaceSturdy(level, q.below(), Direction.UP)) {
                put(level, q, level.random.nextInt(3) == 0 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2 + level.random.nextInt(6)), 2);
            }
        });
    }

    /** Fires go out, and what grows drinks. */
    public static void rain(ServerLevel level, Vec3 at, double radius) {
        each(level, at, radius, radius * 0.7, (q, d) -> {
            BlockState b = level.getBlockState(q);
            if (b.is(BlockTags.FIRE)) {
                gone(level, q);
            } else if (b.getBlock() instanceof BonemealableBlock g && !b.is(Blocks.GRASS_BLOCK) && level.random.nextInt(4) == 0 && g.isValidBonemealTarget(level, q, b, false)) {
                g.performBonemeal(level, level.random, q, b);
            }
        });
    }

    /** One of the pillars that hold up the sky. */
    public static void pillar(ServerLevel level, Vec3 at, int high) {
        if (!allowed(level)) {
            return;
        }
        BlockPos foot = BlockPos.containing(at);
        for (int y = -1; y <= high; y++) {
            boolean end = y <= 0 || y == high;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (end || Math.abs(x) + Math.abs(z) < 2) {
                        BlockState s = (end ? Blocks.CHISELED_STONE_BRICKS : x == 0 && z == 0 ? Blocks.STONE_BRICKS : level.random.nextInt(6) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.QUARTZ_PILLAR).defaultBlockState();
                        grow(level, foot.offset(x, y, z), s, true);
                    }
                }
            }
        }
    }

    public static int top(ServerLevel level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    private Ruin() {
    }
}
