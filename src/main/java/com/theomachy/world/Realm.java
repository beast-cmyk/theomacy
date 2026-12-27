package com.theomachy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.theomachy.Reg;
import com.theomachy.entity.Beast;
import com.theomachy.entity.Idol;
import com.theomachy.entity.Worshipper;
import com.theomachy.god.God;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** The two places that aren't in the world of men: Olympus, a mountain in the sky, and the Underworld, a cavern without an end. */
public class Realm extends ChunkGenerator {
    public static final Codec<Realm> CODEC = RecordCodecBuilder.create(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource), Codec.BOOL.fieldOf("below").forGetter(g -> g.below)).apply(i, i.stable(Realm::new)));
    /** Where you arrive, looking towards the palace. */
    static final int GATE = -128;
    static final int SUMMIT = 150, HALL = 58;
    private static final int LOW = 0, HIGH = 256;

    /** A building that has its own place: what, where, and which way round. */
    record Site(God god, Architect.Size size, int x, int y, int z, Rotation turn) {
        /** A place in it, in the world's own numbers. */
        BlockPos spot(int lx, int ly, int lz) {
            BlockPos p = new BlockPos(lx, ly, lz).rotate(this.turn);
            return new BlockPos(this.x + p.getX(), this.y + p.getY(), this.z + p.getZ());
        }

        boolean near(int x0, int z0) {
            BlockPos a = spot(-this.size.wide() / 2 - 12, 0, -18), b = spot(this.size.wide() / 2 + 12, 0, this.size.length() + 8);
            return x0 + 15 >= Math.min(a.getX(), b.getX()) && x0 <= Math.max(a.getX(), b.getX()) && z0 + 15 >= Math.min(a.getZ(), b.getZ()) && z0 <= Math.max(a.getZ(), b.getZ());
        }
    }

    private final boolean below;
    private final List<Site> sites = new ArrayList<>();

    public Realm(BiomeSource biomes, boolean below) {
        super(biomes);
        this.below = below;
        int back = Architect.Size.GREAT.length();
        if (below) {
            this.sites.add(new Site(God.HADES, Architect.Size.GREAT, 0, HALL, -back / 2, Rotation.NONE));
        } else {
            this.sites.add(new Site(God.ZEUS, Architect.Size.GREAT, 0, SUMMIT, -back / 2 + 8, Rotation.NONE));
            // everyone else has a temple on the terrace below, looking in towards the palace
            int n = 0;
            for (God g : God.ALL) {
                // the older gods never lived here, and worlds that already have an Olympus have to keep the one they have
                if (g == God.ZEUS || g.ordinal() > God.HESTIA.ordinal()) {
                    continue;
                }
                double a = Math.toRadians(-90 + 34 + n++ * (292.0 / 12));
                double x = Math.cos(a) * 112, z = Math.sin(a) * 112;
                // the front looks along -z to begin with; turn it to look inwards
                Rotation t = Math.abs(x) > Math.abs(z) ? x > 0 ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90 : z > 0 ? Rotation.NONE : Rotation.CLOCKWISE_180;
                this.sites.add(new Site(g, Architect.Size.SHRINE, (int) Math.round(x - Math.signum(Math.abs(x) > Math.abs(z) ? x : 0) * 8), SUMMIT - 12, (int) Math.round(z - Math.signum(Math.abs(x) > Math.abs(z) ? 0 : z) * 8), t));
            }
        }
    }

    // --- one chunk -----------------------------------------------------------------------------------------------------------

    private static final class Grid implements Architect.Place {
        final BlockState[] all = new BlockState[256 * (HIGH - LOW)];
        int x0, z0;

        @Override
        public void set(int x, int y, int z, BlockState s) {
            int i = x - this.x0, k = z - this.z0;
            if (i >= 0 && i < 16 && k >= 0 && k < 16 && y >= LOW && y < HIGH) {
                this.all[(y - LOW) * 256 + k * 16 + i] = s;
            }
        }

        private boolean empty(int x, int y, int z) {
            BlockState s = x < 0 || x > 15 || z < 0 || z > 15 || y < LOW ? Blocks.STONE.defaultBlockState() : this.all[(y - LOW) * 256 + z * 16 + x];
            return s == null || s.isAir() || s.getFluidState().isEmpty() && s.canBeReplaced();
        }

        /** Whether water here would run out at the side or underneath. */
        boolean open(int x, int y, int z) {
            return empty(x + 1, y, z) || empty(x - 1, y, z) || empty(x, y, z + 1) || empty(x, y, z - 1) || empty(x, y - 1, z);
        }
    }

    private void build(ChunkAccess chunk) {
        Grid g = new Grid();
        ChunkPos c = chunk.getPos();
        g.x0 = c.getMinBlockX();
        g.z0 = c.getMinBlockZ();
        if (this.below) {
            Depths.fill(g, g.x0, g.z0);
        } else {
            Heights.fill(g, g.x0, g.z0);
        }
        for (Site s : this.sites) {
            if (s.near(g.x0, g.z0)) {
                Architect.Place o = Architect.at(g, s.x, s.y, s.z, s.turn);
                Style style = Style.of(s.god);
                Architect.temple(o, s.size, style, s.god);
                if (s.size != Architect.Size.GREAT) {
                    Architect.garden(o, s.size, style, s.god, RandomSource.create(s.god.ordinal() * 7919L));
                }
            }
        }
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), top = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < g.all.length; i++) {
            BlockState s = g.all[i];
            if (s == null || s.isAir()) {
                continue;
            }
            int x = i & 15, z = i >> 4 & 15, y = LOW + (i >> 8);
            chunk.setBlockState(at.set(g.x0 + x, y, g.z0 + z), s, false);
            floor.update(x, y, z, s);
            top.update(x, y, z, s);
            if (!s.getFluidState().isEmpty() && g.open(x, y, z)) {
                // it has somewhere to run to
                chunk.markPosForPostprocessing(at.immutable());
            }
        }
    }

    /** The mountain and the islands about it. */
    private static final class Heights {
        static final BlockState AIR = null, GRASS = Blocks.GRASS_BLOCK.defaultBlockState(), DIRT = Blocks.DIRT.defaultBlockState(), STONE = Blocks.CALCITE.defaultBlockState(), MARBLE = Blocks.SMOOTH_QUARTZ.defaultBlockState(), DARK = Blocks.DIORITE.defaultBlockState();

        static void fill(Grid g, int x0, int z0) {
            BlockState cloud = Reg.CLOUD.get().defaultBlockState();
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    double r = Math.sqrt((double) x * x + (double) z * z);
                    // the sea of clouds, that thins out to nothing now and then
                    double n = Noise.hills(x / 46.0, z / 46.0, 3, 5), m = Noise.hills(x / 15.0, z / 15.0, 2, 9);
                    double puff = n * 0.7 + m * 0.3;
                    if (puff > 0.40) {
                        int up = (int) ((puff - 0.40) * 46), low = 60 - (int) ((puff - 0.40) * 14);
                        for (int y = low; y <= 60 + up; y++) {
                            g.set(x, y, z, cloud);
                        }
                    }
                    if (r < 210) {
                        mountain(g, x, z, r);
                    }
                    if (r > 200) {
                        islands(g, x, z);
                    }
                }
            }
        }

        static void mountain(Grid g, int x, int z, double r) {
            double a = Math.atan2(z, x), ragged = Noise.flat(Math.cos(a) * 5 + 40, Math.sin(a) * 5 + 40, 21) * 26 + Noise.flat(Math.cos(a) * 16 + 40, Math.sin(a) * 16 + 40, 22) * 8, edge = 152 + ragged;
            if (r > edge) {
                return;
            }
            boolean stair = z < 0 && Math.abs(x) <= 9 && r > 74;
            int top = r < 82 ? SUMMIT - 1 : r < 140 ? SUMMIT - 13 : SUMMIT - 24;
            if (stair) {
                // the great stair, from the gate up to the palace
                top = Math.min(SUMMIT - 1, Math.max(SUMMIT - 24, SUMMIT - 1 - (int) Math.max(0, (-z - 80))));
            }
            double in = 1 - r / edge;
            int deep = (int) (top - 14 - Math.pow(in, 0.62) * 118 - Noise.hills(x / 13.0, z / 13.0, 3, 23) * 34 * (0.3 + in));
            for (int y = Math.max(66, deep); y <= top; y++) {
                boolean face = y > top - 3;
                BlockState s = Noise.solid(x / 9.0, y / 4.0, z / 9.0, 24) > 0.62 ? DARK : STONE;
                if (face) {
                    s = r < 82 || stair ? MARBLE : y == top ? GRASS : DIRT;
                }
                g.set(x, y, z, s);
            }
            if (stair) {
                boolean rail = Math.abs(x) >= 8;
                if (rail) {
                    for (int y = top + 1; y <= top + 2; y++) {
                        g.set(x, y, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                    }
                    if (Math.floorMod(z, 12) == 0 && Math.abs(x) == 9) {
                        for (int y = top + 3; y < top + 9; y++) {
                            g.set(x, y, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                        }
                        g.set(x, top + 9, z, Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                } else if (z % 2 == 0) {
                    g.set(x, top, z, Blocks.POLISHED_DIORITE.defaultBlockState());
                }
                if (Math.abs(x) <= 1) {
                    g.set(x, top, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                }
                return;
            }
            if (r < 82) {
                // the paved court round the palace, with a parapet and a ring of water
                int k = Math.floorMod(x, 6), j = Math.floorMod(z, 6);
                if (r > 78.5) {
                    g.set(x, top + 1, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                    if ((int) (a * 78 / 7) != (int) ((a + 0.013) * 78 / 7)) {
                        g.set(x, top + 2, z, Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                } else if (r > 70 && r < 74 && !(z < 0 && Math.abs(x) < 12)) {
                    g.set(x, top, z, Blocks.WATER.defaultBlockState());
                    g.set(x, top - 1, z, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                } else {
                    g.set(x, top, z, (k == 0 || j == 0 ? Blocks.QUARTZ_BRICKS : (k + j) % 5 == 0 ? Blocks.CALCITE : Blocks.POLISHED_DIORITE).defaultBlockState());
                }
            } else {
                boolean wall = r > 82 && r < 84.5 || r > 137.5 && r < 140;
                if (r < 84.5) {
                    for (int y = top; y < SUMMIT; y++) {
                        g.set(x, y, z, (y % 5 == 0 ? Blocks.CHISELED_QUARTZ_BLOCK : Math.floorMod((int) (a * 83), 4) == 0 ? Blocks.QUARTZ_PILLAR : Blocks.QUARTZ_BRICKS).defaultBlockState());
                    }
                } else if (wall) {
                    g.set(x, top, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                    g.set(x, top + 1, z, Blocks.QUARTZ_BRICKS.defaultBlockState());
                } else if (r > 86 && r < 90) {
                    g.set(x, top, z, (Math.floorMod(x + z, 3) == 0 ? Blocks.CALCITE : Blocks.POLISHED_DIORITE).defaultBlockState());
                } else {
                    grow(g, x, top, z, r > 142 && r < edge - 5 || r > 92 && r < 96);
                }
            }
        }

        static void grow(Grid g, int x, int top, int z, boolean trees) {
            double h = Noise.hash(x, 3, z, 31);
            if (h < 0.10) {
                g.set(x, top + 1, z, (h < 0.02 ? Blocks.OXEYE_DAISY : h < 0.03 ? Blocks.LILY_OF_THE_VALLEY : h < 0.035 ? Blocks.CORNFLOWER : Blocks.GRASS).defaultBlockState());
            }
            // a tree belongs to one spot in each square of ground, and every chunk it reaches into draws its own part
            if (trees) {
                tree(g, x, top, z);
            }
        }

        private static void tree(Grid g, int x, int top, int z) {
            int s = 11, cx = Math.floorDiv(x, s), cz = Math.floorDiv(z, s);
            int tx = cx * s + 3 + (int) (Noise.hash(cx, 1, cz, 32) * 5), tz = cz * s + 3 + (int) (Noise.hash(cx, 2, cz, 32) * 5);
            double kind = Noise.hash(cx, 4, cz, 32);
            int d = Math.max(Math.abs(x - tx), Math.abs(z - tz)), e = Math.abs(x - tx) + Math.abs(z - tz);
            if (kind < 0.25) {
                return;
            }
            if (kind < 0.7) {
                int tall = 8 + (int) (Noise.hash(cx, 5, cz, 32) * 6);
                for (int k = 1; k <= tall; k++) {
                    if (d == 0 && k < tall) {
                        g.set(x, top + k, z, Blocks.SPRUCE_LOG.defaultBlockState());
                    } else if (e == 0 || k > 1 && k < tall && e == 1 || k > 2 && k < tall * 0.6 && d == 1) {
                        g.set(x, top + k, z, Architect.leaves(Blocks.SPRUCE_LEAVES));
                    }
                }
            } else {
                Block l = kind < 0.85 ? Blocks.OAK_LEAVES : Blocks.CHERRY_LEAVES;
                double r2 = (x - tx) * (x - tx) + (z - tz) * (z - tz);
                for (int k = 1; k < 8; k++) {
                    if (d == 0 && k < 5) {
                        g.set(x, top + k, z, Blocks.OAK_LOG.defaultBlockState());
                    } else if (k > 3 && r2 + (k - 5) * (k - 5) * 2.4 < 8.5 + Noise.hash(x, k, z, 33) * 3) {
                        g.set(x, top + k, z, Architect.leaves(l));
                    }
                }
            }
        }

        static void islands(Grid g, int x, int z) {
            int s = 120, ix = Math.floorDiv(x, s), iz = Math.floorDiv(z, s);
            for (int i = ix - 1; i <= ix + 1; i++) {
                for (int k = iz - 1; k <= iz + 1; k++) {
                    double pick = Noise.hash(i, 0, k, 41);
                    double cx = (i + 0.25 + 0.5 * Noise.hash(i, 1, k, 41)) * s, cz = (k + 0.25 + 0.5 * Noise.hash(i, 2, k, 41)) * s, size = 14 + 34 * Noise.hash(i, 3, k, 41);
                    if (pick < 0.28 || Math.sqrt(cx * cx + cz * cz) < 230 + size) {
                        continue;
                    }
                    double dx = x - cx, dz = z - cz, d = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx), edge = size * (0.75 + 0.5 * Noise.flat(Math.cos(a) * 2 + i * 7, Math.sin(a) * 2 + k * 7, 42));
                    if (d > edge) {
                        continue;
                    }
                    double in = 1 - d / edge;
                    int y0 = 88 + (int) (Noise.hash(i, 5, k, 41) * 80), top = y0 + (int) (Noise.hills(x / 24.0, z / 24.0, 3, 43) * 12 * Math.min(1, in * 3)), low = y0 - 3 - (int) (Math.pow(in, 0.6) * size * 1.1 + Noise.hills(x / 8.0, z / 8.0, 2, 44) * 9);
                    for (int y = low; y <= top; y++) {
                        g.set(x, y, z, y == top ? GRASS : y > top - 3 ? DIRT : Noise.solid(x / 9.0, y / 4.0, z / 9.0, 24) > 0.62 ? DARK : STONE);
                    }
                    grow(g, x, top, z, in > 0.2);
                    // some have a spring that runs over the side
                    if (Noise.hash(i, 6, k, 41) > 0.5 && Math.abs(dz) < 1.6 && dx > 0) {
                        if (d < edge - 1) {
                            g.set(x, top, z, Blocks.WATER.defaultBlockState());
                            g.set(x, top + 1, z, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    /** The land of the dead. */
    private static final class Depths {
        static int river(int x, int z) {
            // 1 the Styx, round the palace and away; 2 the Phlegethon, that is fire
            double r = Math.sqrt((double) x * x + (double) z * z), ring = 116 + Noise.flat(x / 40.0, z / 40.0, 61) * 16;
            if (Math.abs(r - ring) < 9) {
                return 1;
            }
            double s = 190 + Math.sin(z / 73.0) * 40 + Noise.flat(z / 30.0, 0, 62) * 20;
            if (Math.abs(Math.abs(x) - s) < 8) {
                return x > 0 ? 1 : 2;
            }
            return 0;
        }

        static double land(int x, int z) {
            double r = Math.sqrt((double) x * x + (double) z * z), h = 46 + Noise.hills(x / 60.0, z / 60.0, 4, 51) * 26;
            if (r < 100) {
                // the palace stands on a rock of its own
                h = Mth.lerp(Mth.clamp((r - 66) / 30, 0, 1), HALL - 1, h);
            }
            double best = 99;
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI / 4, w = i == 8 ? 0 : 5;
                if (river(x + (int) (Math.cos(a) * w), z + (int) (Math.sin(a) * w)) > 0) {
                    best = Math.min(best, i == 8 ? 0 : 1);
                }
            }
            return best == 0 ? 40 : best == 1 ? Math.min(h, 47) : h;
        }

        static void fill(Grid g, int x0, int z0) {
            BlockState black = Blocks.BLACKSTONE.defaultBlockState(), deep = Blocks.DEEPSLATE.defaultBlockState(), rock = Blocks.BASALT.defaultBlockState();
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    double r = Math.sqrt((double) x * x + (double) z * z), where = Noise.hills(x / 130.0, z / 130.0, 2, 55);
                    int w = river(x, z);
                    boolean bridge = Math.abs(x) <= 5 && z < 0 && r > 84 && r < 150;
                    int h = (int) land(x, z);
                    // Elysium, where it's green; Asphodel, where it's grey; the burning places
                    int kind = r < 100 ? 0 : x > 250 ? 1 : where > 0.60 ? 3 : where > 0.42 ? 2 : 0;
                    for (int y = LOW; y <= h; y++) {
                        BlockState s = y == LOW ? Blocks.BEDROCK.defaultBlockState() : y < 20 ? deep : Noise.solid(x / 11.0, y / 6.0, z / 11.0, 56) > 0.6 ? rock : black;
                        if (y > h - 3 && w == 0) {
                            s = switch (kind) {
                                case 1 -> (y == h ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
                                case 2 -> (Noise.hash(x, y, z, 57) < 0.7 ? Blocks.SOUL_SOIL : Blocks.SOUL_SAND).defaultBlockState();
                                case 3 -> (Noise.hash(x, y, z, 57) < 0.2 ? Blocks.MAGMA_BLOCK : Noise.hash(x, y, z, 58) < 0.5 ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT).defaultBlockState();
                                default -> (Noise.hash(x, y, z, 57) < 0.25 ? Blocks.GRAVEL : Noise.hash(x, y, z, 58) < 0.5 ? Blocks.DEEPSLATE : Blocks.TUFF).defaultBlockState();
                            };
                        }
                        g.set(x, y, z, s);
                    }
                    if (w > 0) {
                        for (int y = h + 1; y <= 45; y++) {
                            g.set(x, y, z, (w == 1 ? Blocks.WATER : Blocks.LAVA).defaultBlockState());
                        }
                    }
                    plants(g, x, h, z, kind, w, r);
                    roof(g, x, z, r, kind, black, deep);
                    if (bridge) {
                        boolean side = Math.abs(x) == 5;
                        int y = 57;
                        g.set(x, y, z, (side ? Blocks.CHISELED_POLISHED_BLACKSTONE : Math.floorMod(z, 4) == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
                        g.set(x, y - 1, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
                        for (int k = y + 1; k < y + 14; k++) {
                            g.set(x, k, z, null);
                        }
                        if (side) {
                            g.set(x, y + 1, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
                            if (Math.floorMod(z, 9) == 0) {
                                g.set(x, y + 2, z, Blocks.POLISHED_BASALT.defaultBlockState());
                                g.set(x, y + 3, z, Blocks.POLISHED_BASALT.defaultBlockState());
                                g.set(x, y + 4, z, Blocks.SOUL_LANTERN.defaultBlockState());
                            }
                        }
                        // arches under it
                        int k = Math.floorMod(z, 12);
                        for (int q = h + 1; q < y - 1; q++) {
                            if (k < 3 || y - q < 2 + Math.abs(k - 7) * Math.abs(k - 7) / 4) {
                                g.set(x, q, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                            }
                        }
                    } else if (r < 66 && h == HALL - 1) {
                        int k = Math.floorMod(x, 7), j = Math.floorMod(z, 7);
                        g.set(x, h, z, (k == 0 || j == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : (k + j) % 6 == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState());
                    }
                }
            }
        }

        static void plants(Grid g, int x, int h, int z, int kind, int w, double r) {
            if (w > 0 || r < 70) {
                return;
            }
            double p = Noise.hash(x, 7, z, 59);
            if (kind == 1) {
                Heights.grow(g, x, h, z, true);
            } else if (kind == 2) {
                // asphodel: pale flowers without end
                if (p < 0.16) {
                    g.set(x, h + 1, z, (p < 0.09 ? Blocks.WITHER_ROSE : Blocks.WARPED_ROOTS).defaultBlockState());
                } else if (p > 0.996) {
                    g.set(x, h + 1, z, Blocks.SOUL_FIRE.defaultBlockState());
                    g.set(x, h, z, Blocks.SOUL_SOIL.defaultBlockState());
                }
            } else if (kind == 3) {
                double c = Noise.solid(x / 5.0, 0, z / 5.0, 60);
                if (c > 0.80) {
                    for (int y = 1; y < (c - 0.80) * 90; y++) {
                        g.set(x, h + y, z, Blocks.BASALT.defaultBlockState());
                    }
                } else if (Noise.hills(x / 14.0, z / 14.0, 2, 63) > 0.66) {
                    g.set(x, h, z, Blocks.LAVA.defaultBlockState());
                    g.set(x, h - 1, z, Blocks.MAGMA_BLOCK.defaultBlockState());
                }
            } else if (p > 0.997) {
                for (int y = 1; y < 4 + p * 3; y++) {
                    g.set(x, h + y, z, Blocks.BONE_BLOCK.defaultBlockState());
                }
            }
        }

        static void roof(Grid g, int x, int z, double r, int kind, BlockState black, BlockState deep) {
            double n = Noise.hills(x / 48.0, z / 48.0, 4, 71), spike = Math.max(0, Noise.flat(x / 6.5, z / 6.5, 72) - 0.70) / 0.30;
            int y0 = 158 + (int) (n * 40) - (int) (spike * spike * 42);
            if (r < 130) {
                y0 += (int) ((130 - r) * 0.25);
            }
            for (int y = Math.min(y0, HIGH - 6); y < HIGH; y++) {
                g.set(x, y, z, y > HIGH - 2 ? Blocks.BEDROCK.defaultBlockState() : y > y0 + 12 ? deep : black);
            }
            double p = Noise.hash(x, 9, z, 73);
            if (spike > 0.75 && p < 0.3) {
                g.set(x, y0, z, Blocks.SHROOMLIGHT.defaultBlockState());
            } else if (kind == 1 && p < 0.06) {
                // the stars of Elysium
                g.set(x, Math.min(y0, HIGH - 7), z, Blocks.GLOWSTONE.defaultBlockState());
            } else if (p < 0.004) {
                g.set(x, y0, z, Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
        }
    }

    // --- who lives there -----------------------------------------------------------------------------------------------------

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos c = region.getCenter();
        RandomSource r = RandomSource.create(c.toLong() * 31 + 7);
        for (Site s : this.sites) {
            BlockPos i = s.spot(0, s.size.floor() + (s.size.drum() ? 2 : 1), s.size.idol());
            if (new ChunkPos(i).equals(c)) {
                Idol e = Reg.IDOL.get().create(region.getLevel());
                if (e != null) {
                    e.set(s.god.ordinal(), s.size.idolSize());
                    e.moveTo(i.getX() + 0.5, i.getY(), i.getZ() + 0.5, face(s.turn), 0);
                    region.addFreshEntity(e);
                }
            }
            BlockPos f = s.spot(0, 1, -s.size.floor() - 5);
            if (!this.below && new ChunkPos(f).equals(c)) {
                for (int k = 0; k < 3; k++) {
                    Worshipper w = Reg.WORSHIPPER.get().create(region.getLevel());
                    if (w != null) {
                        w.believe(s.god);
                        w.dress(r.nextInt(Worshipper.LOOKS));
                        w.moveTo(f.getX() + k - 1, f.getY(), f.getZ() + 0.5, r.nextFloat() * 360, 0);
                        w.home(f, 26);
                        region.addFreshEntity(w);
                    }
                }
            }
        }
        if (this.below && new ChunkPos(new BlockPos(0, 0, -88)).equals(c)) {
            // the dog at the gate
            Beast b = Reg.beast(Beast.Kind.CERBERUS).create(region.getLevel());
            if (b != null) {
                b.moveTo(0.5, HALL + 1, -87.5, 180, 0);
                region.addFreshEntity(b);
            }
        }
    }

    /** Which way something in the temple looks, once the temple is turned. */
    static float face(Rotation t) {
        return switch (t) {
            case NONE -> 180;
            case CLOCKWISE_90 -> 270;
            case CLOCKWISE_180 -> 0;
            case COUNTERCLOCKWISE_90 -> 90;
        };
    }

    // --- the rest of what the game asks of a generator -----------------------------------------------------------------------

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            build(chunk);
            return chunk;
        }, net.minecraft.Util.backgroundExecutor());
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates) {
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        return this.below ? HALL : SUMMIT;
    }

    @Override
    public int getMinY() {
        return LOW;
    }

    @Override
    public int getGenDepth() {
        return HIGH - LOW;
    }

    @Override
    public int getSeaLevel() {
        return LOW;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return this.below ? HALL : SUMMIT;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[Math.max(1, HALL - level.getMinBuildHeight())];
        java.util.Arrays.fill(column, Blocks.STONE.defaultBlockState());
        return new NoiseColumn(level.getMinBuildHeight(), column);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        lines.add(this.below ? "The Underworld" : "Olympus");
    }
}
