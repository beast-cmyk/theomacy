package com.theomachy.world;

import com.theomachy.Conf;
import com.theomachy.Reg;
import com.theomachy.entity.Beast;
import com.theomachy.entity.Idol;
import com.theomachy.entity.Worshipper;
import com.theomachy.god.Act;
import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import com.theomachy.god.God;
import com.theomachy.god.Ruin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What kind of world this is, and what the myths have put in it so far. */
public class Myth extends SavedData {
    /** Not said yet; the world as it always was, with gods in it; the world of myth. */
    public static final int UNSAID = 0, PLAIN = 1, MYTH = 2;
    public static final ResourceKey<Level> OLYMPUS = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("theomachy", "olympus")), UNDERWORLD = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("theomachy", "underworld"));

    /** A temple that stands in the world of men. */
    record Shrine(BlockPos at, God god) {
    }

    int mode;
    long titanDay = -1;
    int titans;
    final Set<Long> tried = new HashSet<>();
    final List<Shrine> shrines = new ArrayList<>();

    static Myth of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(Myth::load, Myth::new, "theomachy");
    }

    static Myth load(CompoundTag t) {
        Myth m = new Myth();
        m.mode = t.getInt("Mode");
        m.titanDay = t.contains("TitanDay") ? t.getLong("TitanDay") : -1;
        m.titans = t.getInt("Titans");
        for (long l : t.getLongArray("Tried")) {
            m.tried.add(l);
        }
        for (Tag g : t.getList("Shrines", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) g;
            m.shrines.add(new Shrine(BlockPos.of(c.getLong("At")), God.ALL[Mth.clamp(c.getInt("God"), 0, God.ALL.length - 1)]));
        }
        return m;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("Mode", this.mode);
        t.putLong("TitanDay", this.titanDay);
        t.putInt("Titans", this.titans);
        t.putLongArray("Tried", this.tried.stream().mapToLong(Long::longValue).toArray());
        ListTag l = new ListTag();
        for (Shrine s : this.shrines) {
            CompoundTag c = new CompoundTag();
            c.putLong("At", s.at.asLong());
            c.putInt("God", s.god.ordinal());
            l.add(c);
        }
        t.put("Shrines", l);
        return t;
    }

    public static int mode(ServerLevel level) {
        return of(level).mode;
    }

    /** Whoever has the say here decides what sort of world it is. */
    public static void choose(ServerPlayer p, int mode) {
        Myth m = of(p.serverLevel());
        if (mode != PLAIN && mode != MYTH || m.mode != UNSAID && !p.hasPermissions(2) && !p.getServer().isSingleplayerOwner(p.getGameProfile())) {
            return;
        }
        boolean changed = m.mode != mode;
        m.mode = mode;
        m.titanDay = mode == MYTH ? p.serverLevel().getServer().overworld().getDayTime() / 24000 : -1;
        m.setDirty();
        if (changed) {
            for (ServerPlayer o : p.getServer().getPlayerList().getPlayers()) {
                o.displayClientMessage(Component.translatable(mode == MYTH ? "theomachy.world.myth" : "theomachy.world.plain"), false);
                com.theomachy.net.Net.to(o, Divine.of(o).message());
            }
            if (mode == MYTH) {
                p.level().playSound(null, p.blockPosition(), Reg.CHOIR.get(), SoundSource.AMBIENT, 2, 0.8f);
            }
        }
    }

    // --- going between the worlds ----------------------------------------------------------------------------------------------

    /** 0 the world of men, 1 Olympus, 2 the Underworld. */
    public static void travel(ServerPlayer p, int where) {
        if (Divine.of(p).god() == null || mode(p.serverLevel()) != MYTH) {
            p.displayClientMessage(Component.translatable("theomachy.travel.no"), true);
            return;
        }
        ResourceKey<Level> now = p.level().dimension(), to = where == 1 ? OLYMPUS : where == 2 ? UNDERWORLD : Level.OVERWORLD;
        ServerLevel level = p.getServer().getLevel(to);
        if (level == null || now == to) {
            return;
        }
        CompoundTag d = p.getPersistentData();
        if (now != OLYMPUS && now != UNDERWORLD) {
            d.putLong("TheomachyFrom", p.blockPosition().asLong());
            d.putString("TheomachyWorld", now.location().toString());
        }
        ServerLevel from = p.serverLevel();
        Fx.PILLAR.at(from, p.position(), new Vec3(0, 70, 0), 1.8, 40, where == 2 ? 0x46F0C8 : 0xFFF1B8, 0xFFFFFF, 0);
        from.playSound(null, p.blockPosition(), Reg.GATE.get(), SoundSource.PLAYERS, 2, where == 2 ? 0.7f : 1.2f);
        Vec3 at;
        float yaw = 0;
        if (where == 1) {
            at = new Vec3(0.5, Realm.SUMMIT - 23, Realm.GATE + 0.5 - 24);
        } else if (where == 2) {
            at = new Vec3(0.5, Realm.HALL + 1, Realm.GATE + 0.5 - 8);
        } else {
            if (d.contains("TheomachyWorld")) {
                ServerLevel back = p.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(d.getString("TheomachyWorld"))));
                level = back != null ? back : level;
            }
            BlockPos b = d.contains("TheomachyFrom") ? BlockPos.of(d.getLong("TheomachyFrom")) : level.getSharedSpawnPos();
            level.getChunk(b);
            if (!d.contains("TheomachyFrom")) {
                b = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b);
            }
            at = Vec3.atBottomCenterOf(b);
            yaw = p.getYRot();
        }
        arrive(p, level, at, yaw, where);
    }

    private static void arrive(ServerPlayer p, ServerLevel level, Vec3 at, float yaw, int where) {
        level.getChunk(BlockPos.containing(at));
        // never inside anything
        BlockPos.MutableBlockPos q = BlockPos.containing(at).mutable();
        for (int i = 0; i < 40 && !(level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()); i++) {
            q.move(0, 1, 0);
        }
        p.stopRiding();
        p.teleportTo(level, at.x, q.getY(), at.z, yaw, 0);
        p.fallDistance = 0;
        Divine v = Divine.of(p);
        v.noFall = 200;
        v.apply();
        Act.later(level, p, 6, () -> {
            Fx.PILLAR.at(level, p.position(), new Vec3(0, 70, 0), 1.8, 40, where == 2 ? 0x46F0C8 : 0xFFF1B8, 0xFFFFFF, 0);
            Fx.SHOCK.at(level, p.position(), 9, 22, where == 2 ? 0x46F0C8 : 0xFFF1B8);
            level.playSound(null, p.blockPosition(), where == 0 ? Reg.GATE.get() : Reg.CHOIR.get(), SoundSource.PLAYERS, 2, where == 2 ? 0.6f : 1);
        });
        if (where > 0) {
            p.displayClientMessage(Component.translatable(where == 1 ? "theomachy.olympus" : "theomachy.underworld"), true);
        }
    }

    /** Anyone who falls off Olympus falls out of the sky of the world below. */
    static void fall(ServerPlayer p) {
        if (p.level().dimension() == OLYMPUS && p.getY() < 24) {
            ServerLevel low = p.getServer().overworld();
            CompoundTag d = p.getPersistentData();
            BlockPos b = d.contains("TheomachyFrom") ? BlockPos.of(d.getLong("TheomachyFrom")) : low.getSharedSpawnPos();
            Vec3 v = p.getDeltaMovement();
            p.teleportTo(low, b.getX() + 0.5, 315, b.getZ() + 0.5, p.getYRot(), p.getXRot());
            p.setDeltaMovement(v);
            p.hurtMarked = true;
            Divine.of(p).noFall = 600;
            Divine.of(p).apply();
        }
    }

    // --- temples ---------------------------------------------------------------------------------------------------------------

    /** See whether there's a temple to be built near someone. Each square of the map gets one try. */
    static void settle(ServerLevel level, ServerPlayer p) {
        Myth m = of(level);
        int gap = Conf.TEMPLES.get(), cx = Math.floorDiv(p.chunkPosition().x, gap), cz = Math.floorDiv(p.chunkPosition().z, gap);
        for (int i = cx - 1; i <= cx + 1; i++) {
            for (int k = cz - 1; k <= cz + 1; k++) {
                long key = ChunkPos.asLong(i, k);
                if (m.tried.contains(key)) {
                    continue;
                }
                RandomSource r = RandomSource.create(level.getSeed() ^ key * 341873128712L);
                r.nextInt();
                int x = (i * gap + 3 + r.nextInt(Math.max(1, gap - 6))) * 16 + 8, z = (k * gap + 3 + r.nextInt(Math.max(1, gap - 6))) * 16 + 8;
                double d = Math.hypot(p.getX() - x, p.getZ() - z);
                // far enough off not to be seen going up, near enough that the land is there
                if (d > 150 || !level.hasChunksAt(x - 44, z - 44, x + 44, z + 44)) {
                    continue;
                }
                m.tried.add(key);
                m.setDirty();
                // the first one is always for the god they are
                God own = Divine.of(p).god();
                God g = own != null && m.shrines.stream().noneMatch(s -> s.god == own) ? own : God.ALL[r.nextInt(God.ALL.length)];
                if (place(level, m, x, z, g, r)) {
                    return;
                }
            }
        }
    }

    static boolean place(ServerLevel level, Myth m, int x, int z, God g, RandomSource r) {
        Architect.Size n = r.nextInt(3) == 0 ? Architect.Size.TEMPLE : Architect.Size.SHRINE;
        Rotation turn = Rotation.values()[r.nextInt(4)];
        int half = n.length() / 2, low = 999, high = -999, sum = 0, count = 0, wet = 0;
        for (int i = -half - 4; i <= half + 4; i += 5) {
            for (int k = -half - 4; k <= half + 4; k += 5) {
                int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + i, z + k);
                BlockState s = level.getBlockState(new BlockPos(x + i, h - 1, z + k));
                wet += s.getFluidState().isEmpty() ? 0 : 1;
                low = Math.min(low, h);
                high = Math.max(high, h);
                sum += h;
                count++;
            }
        }
        if (high - low > 13 || wet * 5 > count || sum / count > 200 || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        int y = sum / count + 1;
        Realm.Site site = new Realm.Site(g, n, x, y, z, turn);
        // it's built back from its front step, so move that forward
        BlockPos f = site.spot(0, 0, -half);
        site = new Realm.Site(g, n, f.getX(), y, f.getZ(), turn);
        raise(level, site, r);
        m.shrines.add(new Shrine(site.spot(0, 0, -6), g));
        m.setDirty();
        return true;
    }

    /** Build it for real: clear the ground, make it level, then the temple, the garden, the altar and the houses. */
    static void raise(ServerLevel level, Realm.Site s, RandomSource r) {
        Style style = Style.of(s.god());
        Architect.Size n = s.size();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        Architect.Place world = (x, y, z, b) -> Ruin.job(level, new BlockPos(x, y, z), q -> level.setBlock(q, b, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        Architect.Place o = Architect.at(world, s.x(), s.y(), s.z(), s.turn());
        int w = n.wide() / 2 + 12, l = n.length() + 6, tall = n.tall() + n.wide() / 4 + 9;
        for (int x = -w; x <= w; x++) {
            for (int z = -20; z <= l; z++) {
                double out = Math.max(Math.max(Math.abs(x) - w + 5, z - l + 5), -15 - z);
                BlockPos c = s.spot(x, 0, z);
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ()) - 1;
                // the platform's edge runs into the hill instead of stopping at a wall
                int top = out <= 0 ? -1 : (int) Mth.lerp(Mth.clamp(out / 6, 0, 1), -1, ground - s.y());
                for (int y = Math.max(ground - s.y(), top) + 26; y > top; y--) {
                    BlockPos q = new BlockPos(c.getX(), s.y() + y, c.getZ());
                    if (!level.getBlockState(q).isAir()) {
                        world.set(q.getX(), q.getY(), q.getZ(), Blocks.AIR.defaultBlockState());
                    }
                }
                for (int y = Math.min(ground - s.y(), top) - 1; y <= top; y++) {
                    if (y > -30) {
                        world.set(c.getX(), s.y() + y, c.getZ(), y == top ? grass : dirt);
                    }
                }
            }
        }
        Architect.temple(o, n, style, s.god());
        Architect.garden(o, n, style, s.god(), r);
        Architect.altar(o, -n.floor() - 6, style);
        // a few houses, off to the sides where the land allows
        int homes = 2 + r.nextInt(3);
        List<BlockPos> doors = new ArrayList<>();
        for (int i = 0; i < homes; i++) {
            int side = i % 2 == 0 ? -1 : 1, hx = side * (n.wide() / 2 + 22 + r.nextInt(5)), hz = -6 + i / 2 * 17;
            BlockPos c = s.spot(hx, 0, hz);
            if (!level.hasChunkAt(c)) {
                continue;
            }
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            if (Math.abs(h - s.y()) > 9 || !level.getBlockState(new BlockPos(c.getX(), h - 1, c.getZ())).getFluidState().isEmpty()) {
                continue;
            }
            // doors look in towards the temple
            Rotation t = s.turn().getRotated(side < 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90);
            Architect.Place at = Architect.at(world, c.getX(), h - 1, c.getZ(), t);
            for (int x = -5; x <= 5; x++) {
                for (int z = -3; z <= 10; z++) {
                    for (int y = -5; y < 11; y++) {
                        if (y < 0 && x > -5 && x < 5 && z >= 0) {
                            at.set(x, y, z, Blocks.COBBLESTONE.defaultBlockState());
                        } else if (y > 0) {
                            at.set(x, y, z, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            Architect.house(at, r);
            BlockPos out = new BlockPos(0, 0, -2).rotate(t);
            doors.add(new BlockPos(c.getX() + out.getX(), h, c.getZ() + out.getZ()));
        }
        // when it's finished, the statue and the people
        Act.later(level, null, 160, () -> {
            BlockPos i = s.spot(0, n.floor() + (n.drum() ? 2 : 1), n.idol());
            Idol idol = Reg.IDOL.get().create(level);
            if (idol != null) {
                idol.set(s.god().ordinal(), n.idolSize());
                idol.moveTo(i.getX() + 0.5, i.getY(), i.getZ() + 0.5, Realm.face(s.turn()), 0);
                level.addFreshEntity(idol);
            }
            BlockPos altar = s.spot(0, 1, -n.floor() - 9);
            for (int k = 0; k < 4 + doors.size() * 2; k++) {
                BlockPos q = k < 4 || doors.isEmpty() ? s.spot(r.nextInt(7) - 3, 1, -n.floor() - 9 - r.nextInt(3)) : doors.get(k % doors.size());
                Worshipper e = Reg.WORSHIPPER.get().create(level);
                if (e != null) {
                    e.believe(s.god());
                    e.dress(r.nextInt(Worshipper.LOOKS));
                    e.moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, r.nextFloat() * 360, 0);
                    e.home(altar, 26);
                    level.addFreshEntity(e);
                }
            }
        });
    }

    // --- what people make of it ------------------------------------------------------------------------------------------------

    /** A god has used a power: those who see it are moved by it, or run. */
    public static void witnessed(ServerPlayer p, int slot) {
        ServerLevel level = p.serverLevel();
        Divine d = Divine.of(p);
        double far = slot == 4 ? 70 : 34;
        int seen = 0;
        for (Worshipper w : level.getEntitiesOfClass(Worshipper.class, p.getBoundingBox().inflate(far))) {
            boolean mine = w.god() == d.god();
            w.awe(p, mine);
            seen += mine ? 2 : 0;
        }
        for (Villager v : level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(far))) {
            Vec3 w = v.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(16).add(v.position());
            v.getNavigation().moveTo(w.x, w.y, w.z, 1.1);
            level.broadcastEntityEvent(v, (byte) 42);
            seen++;
        }
        if (seen > 0) {
            d.believe(slot == 4 ? seen * 2 : 1 + seen / 3);
        }
    }

    /** A monster or a Titan has been killed by a player. */
    public static void slain(ServerLevel level, ServerPlayer p, Beast.Kind kind) {
        Divine d = Divine.of(p);
        int faith = kind.titan() ? 220 : Math.max(4, kind.xpValue() / 8);
        for (ServerPlayer o : kind.titan() ? level.players() : List.of(p)) {
            if (o == p || o.distanceTo(p) < 200) {
                Divine.of(o).believe(faith);
                Divine.of(o).ichor = Divine.FULL;
            }
        }
        if (kind.titan()) {
            Component c = Component.translatable("theomachy.titan.slain", Component.translatable("entity.theomachy." + kind.id()), p.getDisplayName());
            level.getServer().getPlayerList().getPlayers().forEach(o -> o.displayClientMessage(c, false));
            level.playSound(null, p.blockPosition(), Reg.CHOIR.get(), SoundSource.AMBIENT, 6, 1);
        } else if (d.god() != null) {
            p.displayClientMessage(Component.translatable("theomachy.slain", Component.translatable("entity.theomachy." + kind.id()), faith), true);
        }
    }
}
