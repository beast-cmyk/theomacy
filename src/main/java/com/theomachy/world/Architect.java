package com.theomachy.world;

import com.theomachy.god.God;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Draws temples and houses, block by block, into whatever is given to hold them. The front looks towards -z, and x runs from side to side with 0 in the middle. */
final class Architect {
    interface Place {
        void set(int x, int y, int z, BlockState s);
    }

    /** The same, somewhere else and turned round. */
    static Place at(Place to, int x0, int y0, int z0, Rotation r) {
        return (x, y, z, s) -> {
            BlockPos p = new BlockPos(x, y, z).rotate(r);
            to.set(x0 + p.getX(), y0 + p.getY(), z0 + p.getZ(), s.rotate(r));
        };
    }

    /** How big a temple is: columns across, columns along, how tall they are, how far apart, and whether each is one block or a whole drum. */
    record Size(int across, int along, int tall, int gap, boolean drum) {
        static final Size SHRINE = new Size(4, 6, 7, 4, false), TEMPLE = new Size(6, 9, 10, 4, false), GREAT = new Size(8, 13, 20, 6, true);

        int wide() {
            return -2 * column(0) + (this.drum ? 7 : 5);
        }

        /** Where the columns across the front are: always one each side of the way in. */
        int column(int i) {
            int half = this.across / 2, mid = this.drum ? 4 : 2;
            return i < half ? -(mid + (half - 1 - i) * this.gap) : mid + (i - half) * this.gap;
        }

        int length() {
            return (this.along - 1) * this.gap + (this.drum ? 7 : 5);
        }

        /** How high the floor is over the ground. */
        int floor() {
            return this.drum ? 5 : 3;
        }

        /** Where the statue stands: how far back. */
        int idol() {
            return length() - (this.drum ? 17 : 9);
        }

        float idolSize() {
            return this.drum ? 9f : this.tall > 8 ? 3.6f : 2.7f;
        }
    }

    private static BlockState stairs(Block b, Direction up, boolean over) {
        return b.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, over ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block b, SlabType t) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, t);
    }

    static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** z = 0 is the front step's middle row; the temple goes back from there. */
    static void temple(Place o, Size n, Style s, God g) {
        int w = n.wide(), l = n.length(), x0 = -w / 2, x1 = x0 + w - 1, f = n.floor(), edge = n.drum ? 3 : 2;
        BlockState air = Blocks.AIR.defaultBlockState(), wall = s.wall().defaultBlockState(), gold = s.gold().defaultBlockState(), frieze = s.frieze().defaultBlockState(), cap = s.cap().defaultBlockState(), pillar = s.pillar().defaultBlockState();
        // the steps, all the way round
        for (int k = 0; k < f; k++) {
            int out = f - 1 - k, ax = x0 - out, bx = x1 + out, az = -out, bz = l - 1 + out;
            for (int x = ax; x <= bx; x++) {
                for (int z = az; z <= bz; z++) {
                    boolean ex = x == ax || x == bx, ez = z == az || z == bz;
                    if (ex && ez) {
                        o.set(x, k, z, cap);
                    } else if (ex || ez) {
                        o.set(x, k, z, stairs(s.stairs(), x == ax ? Direction.EAST : x == bx ? Direction.WEST : z == az ? Direction.SOUTH : Direction.NORTH, false));
                    } else {
                        o.set(x, k, z, k == f - 1 ? ((x + z & 1) == 0 && !n.drum || (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 && n.drum ? s.floor() : s.wall()).defaultBlockState() : s.step().defaultBlockState());
                    }
                }
            }
        }
        int top = f + n.tall;
        for (int x = x0; x <= x1; x++) {
            for (int z = 0; z < l; z++) {
                for (int y = f; y < top; y++) {
                    o.set(x, y, z, air);
                }
            }
        }
        // the columns
        for (int i = 0; i < n.across; i++) {
            for (int j = 0; j < n.along; j++) {
                if (i > 0 && i < n.across - 1 && j > 0 && j < n.along - 1) {
                    continue;
                }
                column(o, n.column(i), f, edge + j * n.gap, n.tall, n.drum, s);
            }
        }
        // what they hold up: a plain beam, a painted band, a cornice
        int band = n.drum ? 3 : 1;
        for (int x = x0; x <= x1; x++) {
            for (int z = 0; z < l; z++) {
                int in = Math.min(Math.min(x - x0, x1 - x), Math.min(z, l - 1 - z));
                if (in < edge + 1) {
                    for (int y = 0; y < (n.drum ? 2 : 1); y++) {
                        o.set(x, top + y, z, in == 0 && !n.drum ? air : wall);
                    }
                }
                int y = top + (n.drum ? 2 : 1);
                for (int k = 0; k < band; k++) {
                    if (in >= edge + 1) {
                        o.set(x, y + k, z, k == 0 ? (x - x0) % 4 == 0 || z % 4 == 0 ? cap : wall : air);
                    } else if (in == 0 || n.drum && in == 1) {
                        int along = x == x0 || x == x1 ? z : x - x0;
                        o.set(x, y + k, z, along % 3 == 1 ? pillar : k == band / 2 && along % 6 == 3 ? gold : frieze);
                    } else {
                        o.set(x, y + k, z, wall);
                    }
                }
            }
        }
        int eave = top + (n.drum ? 5 : 2);
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = -1; z <= l; z++) {
                boolean ex = x == x0 - 1 || x == x1 + 1, ez = z == -1 || z == l;
                o.set(x, eave, z, ex || ez ? ex && ez ? cap : stairs(s.stairs(), x == x0 - 1 ? Direction.EAST : x == x1 + 1 ? Direction.WEST : z == -1 ? Direction.SOUTH : Direction.NORTH, true) : wall);
            }
        }
        // the roof, two blocks along for each one up, with the gables at front and back
        int half = (w + 2) / 2;
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            int d = Math.min(x - x0 + 1, x1 + 1 - x), y = eave + 1 + d / 2;
            boolean low = d % 2 == 0;
            for (int z = -1; z <= l; z++) {
                boolean rim = z == -1 || z == l;
                o.set(x, y, z, d == half ? s.ridge().defaultBlockState() : rim ? low ? slab(s.roof(), SlabType.DOUBLE) : gold : slab(s.roof(), low ? SlabType.BOTTOM : SlabType.DOUBLE));
                for (int k = eave + 1; k < y; k++) {
                    boolean gable = z == 1 || z == l - 2;
                    o.set(x, k, z, gable || z == 0 && k == eave + 1 || z == l - 1 && k == eave + 1 ? gable ? frieze : wall : z > 1 && z < l - 2 && (x - x0) % 4 == 0 && k == y - 1 ? wall : air);
                }
            }
            // ornaments on the ridge and the corners
            if (d == half || d == 0) {
                o.set(x, y + 1, -1, gold);
                o.set(x, y + 1, l, gold);
            }
        }
        // the god's sign in the gable
        int gy = eave + 1 + half / 4;
        Emblem.draw(g, n.drum ? 2 : 1, (x, y) -> {
            o.set(x, gy + y, 0, gold);
            o.set(-x, gy + y, l - 1, gold);
        });
        // the room inside
        int in = n.gap + edge + (n.drum ? 1 : -1), rx0 = x0 + in, rx1 = x1 - in, rz0 = in + (n.drum ? 5 : 0), rz1 = l - 1 - in;
        int door = n.drum ? 3 : 1, high = Math.min(n.tall - 2, n.drum ? 13 : 5);
        if (rx1 - rx0 >= 4) {
            for (int x = rx0; x <= rx1; x++) {
                for (int z = rz0; z <= rz1; z++) {
                    boolean side = x == rx0 || x == rx1 || z == rz0 || z == rz1;
                    if (!side) {
                        continue;
                    }
                    for (int y = f; y < top; y++) {
                        boolean open = z == rz0 && Math.abs(x) <= door && y - f < high;
                        boolean frame = z == rz0 && Math.abs(x) <= door + 1 && y - f <= high;
                        boolean corner = (x == rx0 || x == rx1) && (z == rz0 || z == rz1);
                        o.set(x, y, z, open ? air : frame ? gold : corner ? pillar : y == f ? s.step().defaultBlockState() : y == f + 2 && n.tall > 8 || y == top - 2 ? frieze : wall);
                    }
                }
            }
        }
        // a strip of colour up to the statue, and what it stands on
        int iz = n.idol(), base = n.drum ? 4 : 1;
        for (int z = 0; z < iz - base; z++) {
            for (int x = -door + 1; x <= door - 1; x++) {
                o.set(x, f, z, s.carpet().defaultBlockState());
            }
        }
        for (int x = -base; x <= base; x++) {
            for (int z = iz - base; z <= iz + base; z++) {
                boolean rim = Math.abs(x) == base || Math.abs(z - iz) == base;
                o.set(x, f, z, rim ? cap : wall);
                if (n.drum) {
                    o.set(x, f + 1, z, rim ? gold : wall);
                }
            }
        }
        // fire, in bowls
        int bx = rx1 - (n.drum ? 4 : 1);
        for (int k = -1; k <= 1; k += 2) {
            bowl(o, k * bx, f, iz, s, n.drum);
            bowl(o, k * (door + 2), f, Math.max(1, rz0 - 2), s, false);
            if (n.drum) {
                for (int z = rz0 + 6; z < iz - 6; z += 8) {
                    bowl(o, k * (rx1 - 4), f, z, s, true);
                }
            }
        }
        for (int z = rz0 + 3; z < rz1 - 2; z += n.drum ? 6 : 4) {
            for (int x = n.drum ? -8 : 0; x <= (n.drum ? 8 : 0); x += 8) {
                o.set(x, top - 1 + (n.drum ? 2 : 1), z, (s.soul() ? Blocks.SHROOMLIGHT : Blocks.GLOWSTONE).defaultBlockState());
            }
        }
    }

    private static void column(Place o, int x, int y, int z, int tall, boolean drum, Style s) {
        BlockState p = s.pillar().defaultBlockState();
        if (!drum) {
            for (int k = 0; k < tall; k++) {
                o.set(x, y + k, z, k == 0 || k == tall - 1 ? s.cap().defaultBlockState() : p);
            }
        } else {
            for (int k = 0; k < tall; k++) {
                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        boolean end = k == 0 || k >= tall - 2;
                        if (i == 0 || j == 0 || end) {
                            o.set(x + i, y + k, z + j, k == 0 || k == tall - 1 ? s.cap().defaultBlockState() : end ? s.gold().defaultBlockState() : p);
                        }
                    }
                }
            }
        }
        int t = y + tall - 1, r = drum ? 2 : 1;
        for (int i = -(r - 1); i <= r - 1; i++) {
            o.set(x + r, t, z + i, stairs(s.stairs(), Direction.WEST, true));
            o.set(x - r, t, z + i, stairs(s.stairs(), Direction.EAST, true));
            o.set(x + i, t, z + r, stairs(s.stairs(), Direction.NORTH, true));
            o.set(x + i, t, z - r, stairs(s.stairs(), Direction.SOUTH, true));
        }
    }

    static void bowl(Place o, int x, int y, int z, Style s, boolean tall) {
        int h = tall ? 3 : 1;
        for (int k = 0; k < h; k++) {
            o.set(x, y + k, z, k == h - 1 ? s.gold().defaultBlockState() : s.pillar().defaultBlockState());
        }
        o.set(x, y + h, z, (s.soul() ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState().setValue(CampfireBlock.LIT, true));
    }

    /** Where offerings are burned, out in front. */
    static void altar(Place o, int z, Style s) {
        for (int x = -3; x <= 3; x++) {
            for (int k = -2; k <= 2; k++) {
                boolean rim = Math.abs(x) == 3 || Math.abs(k) == 2;
                o.set(x, 0, z + k, rim ? slab(Blocks.SMOOTH_STONE_SLAB, SlabType.BOTTOM) : s.step().defaultBlockState());
            }
        }
        for (int x = -1; x <= 1; x++) {
            o.set(x, 1, z, x == 0 ? s.cap().defaultBlockState() : s.wall().defaultBlockState());
            o.set(x, 2, z, x == 0 ? Blocks.NETHERRACK.defaultBlockState() : s.gold().defaultBlockState());
        }
        o.set(0, 3, z, (s.soul() ? Blocks.SOUL_CAMPFIRE : Blocks.CAMPFIRE).defaultBlockState());
    }

    static void cypress(Place o, int x, int y, int z, int tall) {
        BlockState l = leaves(Blocks.SPRUCE_LEAVES);
        for (int k = 0; k < tall; k++) {
            if (k < tall - 1) {
                o.set(x, y + k, z, Blocks.SPRUCE_LOG.defaultBlockState());
            } else {
                o.set(x, y + k, z, l);
            }
            if (k > 0 && k < tall - 1) {
                o.set(x + 1, y + k, z, l);
                o.set(x - 1, y + k, z, l);
                o.set(x, y + k, z + 1, l);
                o.set(x, y + k, z - 1, l);
                if (k > 1 && k < tall * 0.6) {
                    o.set(x + 1, y + k, z + 1, l);
                    o.set(x - 1, y + k, z - 1, l);
                    o.set(x + 1, y + k, z - 1, l);
                    o.set(x - 1, y + k, z + 1, l);
                }
            }
        }
        o.set(x, y + tall, z, l);
    }

    static void olive(Place o, int x, int y, int z, Block leaf, RandomSource r) {
        BlockState l = leaves(leaf);
        int h = 3 + r.nextInt(2);
        for (int k = 0; k < h; k++) {
            o.set(x, y + k, z, Blocks.OAK_LOG.defaultBlockState());
        }
        for (int i = -3; i <= 3; i++) {
            for (int k = -1; k <= 2; k++) {
                for (int j = -3; j <= 3; j++) {
                    if (i * i + j * j + k * k * 3 < 9.5 + r.nextInt(3) && !(i == 0 && j == 0 && k < 0)) {
                        o.set(x + i, y + h + k, z + j, l);
                    }
                }
            }
        }
    }

    /** A small white house with a tiled roof, for the people who live by the temple. The door is at the front. */
    static void house(Place o, RandomSource r) {
        int w = 3, l = 6 + r.nextInt(3), h = 4;
        BlockState wall = (r.nextBoolean() ? Blocks.CALCITE : Blocks.WHITE_CONCRETE).defaultBlockState(), air = Blocks.AIR.defaultBlockState(), beam = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        Block door = Blocks.SPRUCE_DOOR;
        for (int x = -w; x <= w; x++) {
            for (int z = 0; z <= l; z++) {
                o.set(x, 0, z, Blocks.PACKED_MUD.defaultBlockState());
                boolean side = Math.abs(x) == w || z == 0 || z == l, corner = Math.abs(x) == w && (z == 0 || z == l);
                for (int y = 1; y <= h; y++) {
                    o.set(x, y, z, !side ? air : corner ? beam : y == 1 ? Blocks.STONE_BRICKS.defaultBlockState() : wall);
                }
            }
        }
        o.set(0, 1, 0, door.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        o.set(0, 2, 0, door.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int k = -1; k <= 1; k += 2) {
            o.set(k * w, 2, l / 2, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, k > 0 ? Direction.WEST : Direction.EAST));
        }
        for (int x = -w - 1; x <= w + 1; x++) {
            int d = w + 1 - Math.abs(x), y = h + 1 + d / 2;
            for (int z = -1; z <= l + 1; z++) {
                o.set(x, y, z, slab(Blocks.BRICK_SLAB, d % 2 == 0 ? SlabType.BOTTOM : SlabType.DOUBLE));
                for (int k = h + 1; k < y; k++) {
                    o.set(x, k, z, z == 0 || z == l ? wall : air);
                }
            }
        }
        o.set(-w + 1, 1, l - 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        o.set(-w + 1, 1, l - 2, Blocks.BARREL.defaultBlockState());
        o.set(w - 1, 1, l - 1, Blocks.HAY_BLOCK.defaultBlockState());
        o.set(w - 1, 2, l - 1, Blocks.WHITE_CARPET.defaultBlockState());
        o.set(0, h, l / 2, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        o.set(0, h + 1, l / 2, beam);
        o.set(2, 1, -1, (r.nextBoolean() ? Blocks.POTTED_OAK_SAPLING : Blocks.DECORATED_POT).defaultBlockState());
        o.set(0, 1, 2, Blocks.LIGHT_BLUE_CARPET.defaultBlockState());
    }

    /** What grows and stands about a temple, by whose it is. */
    static void garden(Place o, Size n, Style s, God g, RandomSource r) {
        int w = n.wide() / 2 + n.floor() + 3, l = n.length();
        for (int k = -1; k <= 1; k += 2) {
            for (int z = -3; z < l; z += 6) {
                int x = k * (w + 1);
                switch (g) {
                    case ARTEMIS -> olive(o, x, 0, z, Blocks.BIRCH_LEAVES, r);
                    case APHRODITE -> olive(o, x, 0, z, Blocks.CHERRY_LEAVES, r);
                    case ATHENA, HESTIA, HERA, GAIA, AEOLUS -> olive(o, x, 0, z, Blocks.OAK_LEAVES, r);
                    case DIONYSUS -> olive(o, x, 0, z, Blocks.FLOWERING_AZALEA_LEAVES, r);
                    case HADES, HEPHAESTUS, ARES, NYX, HECATE, THANATOS, TYPHON, TARTARUS -> bowl(o, x, 0, z, s, true);
                    default -> cypress(o, x, 0, z, 7 + r.nextInt(4));
                }
            }
            if (g == God.DEMETER || g == God.HESTIA) {
                for (int x = 0; x < 6; x++) {
                    for (int z = 0; z < l; z++) {
                        o.set(k * (w + 4 + x), -1, z, x == 3 ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState());
                        if (x != 3) {
                            o.set(k * (w + 4 + x), 0, z, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 4 + r.nextInt(4)));
                        }
                    }
                }
            }
            if (g == God.POSEIDON) {
                for (int x = 0; x < 6; x++) {
                    for (int z = 0; z < l; z++) {
                        boolean rim = x == 0 || x == 5 || z == 0 || z == l - 1;
                        o.set(k * (w + 4 + x), -1, z, rim ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
                        o.set(k * (w + 4 + x), -2, z, Blocks.PRISMARINE_BRICKS.defaultBlockState());
                    }
                }
            }
        }
        // two columns where the way in begins
        for (int k = -1; k <= 1; k += 2) {
            for (int y = 0; y < 6; y++) {
                o.set(k * 5, y, -13, y == 0 || y == 5 ? s.cap().defaultBlockState() : s.pillar().defaultBlockState());
            }
            o.set(k * 5, 6, -13, s.gold().defaultBlockState());
        }
        for (int z = -16; z < -n.floor() + 1; z++) {
            for (int x = -2; x <= 2; x++) {
                o.set(x, -1, z, (Math.abs(x) == 2 ? s.step() : r.nextInt(4) == 0 ? Blocks.CALCITE : Blocks.POLISHED_DIORITE).defaultBlockState());
            }
        }
    }

    private Architect() {
    }
}
