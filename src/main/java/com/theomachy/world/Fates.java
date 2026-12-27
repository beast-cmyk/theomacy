package com.theomachy.world;

import com.theomachy.Conf;
import com.theomachy.Reg;
import com.theomachy.entity.Beast;
import com.theomachy.god.Act;
import com.theomachy.god.Cast;
import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Decides what happens in a world of myth: where monsters turn up, when a temple is attacked, when a Titan breaks loose. */
public final class Fates {
    private static final Map<UUID, Integer> NEXT = new HashMap<>(), PRAYER = new HashMap<>();

    public static void clear() {
        NEXT.clear();
        PRAYER.clear();
    }

    public static void tick(MinecraftServer server) {
        ServerLevel over = server.overworld();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Myth.fall(p);
        }
        Myth m = Myth.of(over);
        if (m.mode != Myth.MYTH) {
            return;
        }
        for (ServerPlayer p : over.players()) {
            if (p.isSpectator()) {
                continue;
            }
            if (server.getTickCount() % 60 == 0) {
                Myth.settle(over, p);
            }
            if (over.getDifficulty() == Difficulty.PEACEFUL || Conf.MONSTERS.get() <= 0) {
                continue;
            }
            RandomSource r = over.random;
            UUID id = p.getUUID();
            // the first is a few minutes in
            int left = NEXT.computeIfAbsent(id, u -> 2400 + r.nextInt(1800)) - 20;
            if (left <= 0) {
                left = (int) ((2200 + r.nextInt(2600)) / Conf.MONSTERS.get());
                prowl(over, p, r);
            }
            NEXT.put(id, left);
            int pray = PRAYER.computeIfAbsent(id, u -> 9000 + r.nextInt(6000)) - 20;
            if (pray <= 0) {
                pray = prayer(over, m, p, r) ? 12000 + r.nextInt(9000) : 600;
            }
            PRAYER.put(id, pray);
        }
        // Titans
        long day = over.getDayTime() / 24000;
        if (m.titanDay < 0) {
            m.titanDay = day;
            m.setDirty();
        }
        if (over.getDifficulty() != Difficulty.PEACEFUL && day - m.titanDay >= Conf.TITAN_DAYS.get() && over.getDayTime() % 24000 > 1000 && !over.players().isEmpty()) {
            ServerPlayer p = over.players().get(over.random.nextInt(over.players().size()));
            if (!p.isSpectator() && Divine.of(p).god() != null) {
                m.titanDay = day;
                Beast.Kind[] all = { Beast.Kind.HYPERION, Beast.Kind.ATLAS, Beast.Kind.KRONOS };
                loose(over, p, all[m.titans++ % 3]);
                m.setDirty();
            }
        }
    }

    /** Somewhere on the ground, this far off, that isn't water. */
    private static BlockPos spot(ServerLevel l, Vec3 c, double near, double far, RandomSource r, boolean water) {
        for (int i = 0; i < 14; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = near + r.nextDouble() * (far - near);
            int x = Mth.floor(c.x + Math.cos(a) * d), z = Mth.floor(c.z + Math.sin(a) * d);
            if (!l.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos p = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            BlockState s = l.getBlockState(p.below());
            if (s.getFluidState().isEmpty() || water) {
                return p;
            }
        }
        return null;
    }

    static Beast spawn(ServerLevel l, Beast.Kind k, BlockPos p) {
        Beast b = Reg.beast(k).create(l);
        if (b == null) {
            return null;
        }
        b.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, l.random.nextFloat() * 360, 0);
        l.addFreshEntity(b);
        return b;
    }

    private static void prowl(ServerLevel l, ServerPlayer p, RandomSource r) {
        int about = l.getEntitiesOfClass(Beast.class, new AABB(p.blockPosition()).inflate(120)).size();
        if (about > 5 * Conf.MONSTERS.get()) {
            return;
        }
        BlockPos at = spot(l, p.position(), 42, 76, r, false);
        if (at == null) {
            return;
        }
        var biome = l.getBiome(at);
        boolean wet = biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH) || biome.is(net.minecraft.world.level.biome.Biomes.SWAMP) || biome.is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP);
        boolean high = at.getY() > 95 || biome.is(BiomeTags.IS_MOUNTAIN), night = l.isNight();
        Beast.Kind k;
        int n = r.nextInt(10);
        if (high) {
            k = n < 6 ? Beast.Kind.HARPY : Beast.Kind.CYCLOPS;
        } else if (wet) {
            k = n < 5 ? Beast.Kind.HYDRA : Beast.Kind.MEDUSA;
        } else if (biome.is(BiomeTags.IS_FOREST)) {
            k = n < 5 ? Beast.Kind.MINOTAUR : n < 8 ? Beast.Kind.LION : Beast.Kind.CYCLOPS;
        } else {
            k = night && n < 2 ? Beast.Kind.MEDUSA : n < 5 ? Beast.Kind.LION : n < 7 ? Beast.Kind.MINOTAUR : n < 9 ? Beast.Kind.HARPY : Beast.Kind.CYCLOPS;
        }
        int many = k == Beast.Kind.HARPY ? 3 + r.nextInt(3) : k == Beast.Kind.MINOTAUR && r.nextInt(3) == 0 ? 2 : 1;
        for (int i = 0; i < many; i++) {
            BlockPos q = i == 0 ? at : spot(l, Vec3.atCenterOf(at), 2, 7, r, false);
            if (q != null) {
                spawn(l, k, k == Beast.Kind.HARPY ? q.above(6) : q);
            }
        }
    }

    /** Word comes from a temple that something is there. */
    private static boolean prayer(ServerLevel l, Myth m, ServerPlayer p, RandomSource r) {
        if (Divine.of(p).god() == null) {
            return false;
        }
        for (Myth.Shrine s : m.shrines) {
            double d = Math.sqrt(s.at().distSqr(p.blockPosition()));
            if (d < 400 && l.isLoaded(s.at()) && (s.god() == Divine.of(p).god() || r.nextInt(3) == 0)) {
                BlockPos at = spot(l, Vec3.atCenterOf(s.at()), 18, 34, r, false);
                if (at == null) {
                    continue;
                }
                Beast.Kind[] all = { Beast.Kind.MINOTAUR, Beast.Kind.CYCLOPS, Beast.Kind.LION, Beast.Kind.MEDUSA, Beast.Kind.HYDRA };
                Beast.Kind k = all[r.nextInt(all.length)];
                spawn(l, k, at);
                p.displayClientMessage(Component.translatable("theomachy.prayer", s.god().title(), Component.translatable("entity.theomachy." + k.id()), s.at().getX(), s.at().getZ()), false);
                l.playSound(null, p.blockPosition(), Reg.LYRE.get(), SoundSource.AMBIENT, 1, 0.8f);
                return true;
            }
        }
        return false;
    }

    /** The ground opens, and one of the old ones gets out. */
    public static void loose(ServerLevel l, ServerPlayer p, Beast.Kind k) {
        BlockPos at = spot(l, p.position(), 58, 84, l.random, true);
        if (at == null) {
            at = p.blockPosition().offset(60, 0, 0);
        }
        Vec3 v = Cast.ground(l, Vec3.atCenterOf(at));
        Component c = Component.translatable("theomachy.titan.loose", Component.translatable("entity.theomachy." + k.id()));
        l.getServer().getPlayerList().getPlayers().forEach(o -> o.displayClientMessage(c, false));
        l.playSound(null, p.blockPosition(), Reg.QUAKE.get(), SoundSource.HOSTILE, 10, 0.5f);
        Fx.SKY.at(l, v, Vec3.ZERO, 0.85, 400, k == Beast.Kind.HYPERION ? 0x8A4A14 : k == Beast.Kind.ATLAS ? 0x3A3E46 : 0x2E1E4A, 0, 0);
        Fx.SHAKE.at(l, v, new Vec3(160, 0, 0), 2.4, 160, 0, 0, 0);
        Fx.CRACK.at(l, v, 26, 420, 0xFF7A1C);
        Act.run(l, null, 141, t -> {
            if (t % 20 == 0) {
                Fx.BLAST.at(l, v.add(l.random.nextGaussian() * 8, 2, l.random.nextGaussian() * 8), Vec3.ZERO, 9, 50, 0, 0, t % 40 == 0 ? 0 : 2);
                l.playSound(null, v.x, v.y, v.z, Reg.BOOM.get(), SoundSource.HOSTILE, 10, 0.7f);
            }
            if (t == 140) {
                com.theomachy.god.Ruin.quake(l, v, 26, 9);
                Beast b = spawn(l, k, BlockPos.containing(v));
                if (b != null) {
                    b.setTarget(p);
                }
                Fx.PILLAR.at(l, v, new Vec3(0, 90, 0), 8, 60, 0xFFB04A, 0xFF5A1C, 1);
                Fx.SHOCK.at(l, v, 50, 40, 0xFFD0A0);
                l.playSound(null, v.x, v.y, v.z, Reg.ROAR.get(), SoundSource.HOSTILE, 16, 0.5f);
            }
            return true;
        });
    }

    private Fates() {
    }
}
