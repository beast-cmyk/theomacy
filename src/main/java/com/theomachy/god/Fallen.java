package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Who has died lately, and where: for the gods who don't leave it at that. */
public final class Fallen {
    /** Written on whoever was fetched back, so that they aren't fetched twice, and don't stay when the world is closed. */
    public static final String RAISED = "theomachyRaised";
    private static final int KEEP = 1800;

    public record One(EntityType<?> what, ServerLevel level, Vec3 at, long when) {
    }

    private static final List<One> LATELY = new ArrayList<>();

    public static void clear() {
        LATELY.clear();
    }

    public static void note(LivingEntity e) {
        if (!(e instanceof Mob) || e instanceof Titan || e instanceof Ally || e.getPersistentData().getBoolean(RAISED) || !(e.level() instanceof ServerLevel l)) {
            return;
        }
        long now = l.getGameTime();
        LATELY.removeIf(o -> now - o.when > KEEP);
        if (LATELY.size() >= 120) {
            LATELY.remove(0);
        }
        LATELY.add(new One(e.getType(), l, e.position(), now));
    }

    /** The latest ones near here, taken off the list as they're given. */
    static List<One> take(ServerLevel level, Vec3 at, double radius, int many) {
        List<One> l = new ArrayList<>();
        for (int i = LATELY.size() - 1; i >= 0 && l.size() < many; i--) {
            One o = LATELY.get(i);
            if (o.level == level && level.getGameTime() - o.when <= KEEP && o.at.distanceTo(at) < radius) {
                l.add(LATELY.remove(i));
            }
        }
        return l;
    }

    /** It gets up again, on your side, for as long as this. */
    static Mob raise(Cast c, One o, int ticks) {
        Vec3 at = c.ground(o.at.add(0, 0.5, 0));
        return raise(c, o.what, at, ticks);
    }

    static Mob raise(Cast c, EntityType<?> what, Vec3 at, int ticks) {
        Entity e = what.create(c.level);
        if (!(e instanceof Mob m)) {
            return null;
        }
        m.moveTo(at.x, at.y, at.z, c.p.getYRot(), 0);
        m.getPersistentData().putBoolean(RAISED, true);
        // so that a skeleton has its bow
        m.finalizeSpawn(c.level, c.level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null, null);
        if (!c.level.addFreshEntity(m)) {
            return null;
        }
        Ally.charm(c.p, m, ticks);
        Act.run(c.level, m, ticks + 1, t -> {
            if (t >= ticks) {
                go(c.level, m);
            }
            return m.isAlive();
        });
        return m;
    }

    /** And back to where they came from. */
    static void go(ServerLevel level, Entity m) {
        Fx.BLAST.at(level, m.position().add(0, m.getBbHeight() * 0.5, 0), Vec3.ZERO, 1.4 + m.getBbWidth(), 24, 0, 0, 2);
        level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SOUL_ESCAPE, net.minecraft.sounds.SoundSource.PLAYERS, 2, 0.8f);
        m.discard();
    }

    private Fallen() {
    }
}
