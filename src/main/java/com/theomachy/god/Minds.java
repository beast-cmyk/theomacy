package com.theomachy.god;

import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who has hold of a creature's mind, and what it may do meanwhile. Creatures make up their minds again about whom to attack many
 * times a second, so telling them once is no use: the game asks here every time one of them picks somebody, and every time one of
 * them hits somebody.
 */
public final class Minds {
    private enum How {
        /** It fights for a god. */
        LOVE,
        /** It goes for one other and nobody else. */
        SPITE,
        /** It can't think of attacking anyone. */
        LOST,
        /** It has sworn not to fight. It can try. */
        SWORN
    }

    private record Hold(How how, UUID lord, UUID foe, long until) {
    }

    private static final Map<UUID, Hold> HELD = new HashMap<>();
    /** Whatever these do to somebody else, they do to themselves. */
    private static final Map<UUID, Hold> FOOLS = new HashMap<>();

    static void fool(Cast c, LivingEntity e, int ticks) {
        long now = c.level.getGameTime();
        FOOLS.values().removeIf(h -> h.until <= now);
        FOOLS.put(e.getUUID(), new Hold(null, c.p.getUUID(), null, now + ticks));
    }

    /** Whether this one is a fool, and if so whose. */
    public static UUID fooled(LivingEntity e) {
        Hold h = FOOLS.isEmpty() ? null : FOOLS.get(e.getUUID());
        return h != null && h.until > e.level().getGameTime() ? h.lord : null;
    }

    public static void clear() {
        FOOLS.clear();
        HELD.clear();
    }

    private static Hold on(LivingEntity e) {
        Hold h = HELD.get(e.getUUID());
        return h != null && h.until > e.level().getGameTime() ? h : null;
    }

    private static void take(Mob m, How how, ServerPlayer lord, LivingEntity foe, int ticks) {
        long now = m.level().getGameTime();
        HELD.values().removeIf(h -> h.until <= now);
        HELD.put(m.getUUID(), new Hold(how, lord.getUUID(), foe == null ? null : foe.getUUID(), now + ticks + 2));
        LivingEntity t = m.getTarget();
        if (t != null && t != foe) {
            drop(m);
        }
    }

    // --- taking hold ---------------------------------------------------------------------------------------------------------

    public static void love(ServerPlayer lord, Mob m, int ticks) {
        take(m, How.LOVE, lord, null, ticks);
        // all is forgiven
        m.setLastHurtByMob(null);
        if (m instanceof NeutralMob n) {
            n.stopBeingAngry();
        }
        drop(m);
    }

    /** Set it on somebody. A Titan can be pointed at someone, but not held to it. */
    static void spite(Cast c, Mob m, LivingEntity foe, int ticks) {
        if (!(m instanceof Titan)) {
            take(m, How.SPITE, c.p, foe, ticks);
        }
        aim(m, foe);
    }

    /** Whether it's still going for this one, or has been told something else since. */
    static boolean spites(Mob m, LivingEntity foe) {
        Hold h = on(m);
        return m instanceof Titan || h != null && h.how == How.SPITE && foe.getUUID().equals(h.foe);
    }

    /** It forgets whom it was after, and doesn't think of anyone else for a while. */
    static void lose(Cast c, LivingEntity e, int ticks) {
        if (e instanceof Mob m) {
            if (!(e instanceof Titan)) {
                take(m, How.LOST, c.p, null, ticks);
            }
            drop(m);
            m.getNavigation().stop();
        }
    }

    /** It swears not to raise a hand against anyone. What it does about that is its own affair. */
    static void swear(Cast c, Mob m, int ticks) {
        HELD.put(m.getUUID(), new Hold(How.SWORN, c.p.getUUID(), null, c.level.getGameTime() + ticks));
    }

    /** Whether it's breaking its word: if so, whose oath it was. It can only be broken once. */
    public static UUID forswears(LivingEntity by) {
        Hold h = on(by);
        if (h == null || h.how != How.SWORN) {
            return null;
        }
        HELD.remove(by.getUUID());
        return h.lord;
    }

    static boolean sworn(LivingEntity e) {
        Hold h = on(e);
        return h != null && h.how == How.SWORN;
    }

    public static boolean loves(LivingEntity e, UUID lord) {
        Hold h = on(e);
        return h != null && h.how == How.LOVE && h.lord.equals(lord);
    }

    // --- what the game asks --------------------------------------------------------------------------------------------------

    /** Whether this one may go for that one. */
    public static boolean may(Mob m, LivingEntity to) {
        if (to instanceof ServerPlayer p && (Divine.of(p).veil > 0 || Divine.of(p).guise > 0)) {
            return false;
        }
        // whoever follows the same god is a friend
        UUID lord = m instanceof Ally a ? a.lord() : m instanceof OwnableEntity o ? o.getOwnerUUID() : null;
        if (lord != null && loves(to, lord)) {
            return false;
        }
        Hold h = on(m);
        if (h == null || h.how == How.SWORN) {
            return true;
        }
        if (h.how == How.LOVE) {
            ServerPlayer p = to.getServer() == null ? null : to.getServer().getPlayerList().getPlayer(h.lord);
            return p != null && Ally.hostile(to, p) && !loves(to, h.lord);
        }
        return to.getUUID().equals(h.foe);
    }

    /** Whether a blow from this one does nothing to that one: its god, and everyone on the same side. */
    public static boolean spares(LivingEntity by, LivingEntity who) {
        if (by == who) {
            return false;
        }
        if (Moves.asleep(by)) {
            return true;
        }
        Hold h = on(by);
        if (h != null && (h.how == How.SWORN || who.getUUID().equals(h.foe))) {
            return false;
        }
        UUID lord = h != null ? h.lord : by instanceof Ally a ? a.lord() : null;
        return lord != null && (lord.equals(who.getUUID()) || who instanceof Ally b && lord.equals(b.lord()) || loves(who, lord));
    }

    // --- moving them ---------------------------------------------------------------------------------------------------------

    /** Some creatures keep whom they're after somewhere else altogether. */
    public static void aim(Mob m, LivingEntity at) {
        if (at == null) {
            drop(m);
            return;
        }
        m.setTarget(at);
        if (m.getTarget() != at && may(m, at)) {
            m.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, at);
        }
    }

    private static void drop(Mob m) {
        m.setTarget(null);
        Brain<?> b = m.getBrain();
        b.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        b.eraseMemory(MemoryModuleType.ANGRY_AT);
        if (m instanceof Creeper k) {
            // or it goes off all the same
            k.setSwellDir(-1);
        }
    }

    /** Not everything asks before it picks somebody. */
    public static void watch(Mob m) {
        LivingEntity t = m.getTarget();
        if (t != null && !may(m, t)) {
            drop(m);
        }
    }

    /** For this tick, it doesn't go anywhere by itself. */
    static void mute(Mob m) {
        watch(m);
        m.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        m.goalSelector.disableControlFlag(Goal.Flag.LOOK);
        m.goalSelector.disableControlFlag(Goal.Flag.JUMP);
        m.getNavigation().stop();
        if (m instanceof Creeper k) {
            k.setSwellDir(-1);
        }
    }

    /** For this tick, it goes that way, whatever is in front of it and whatever it would rather do. */
    static void steer(Mob m, Vec3 way, double speed) {
        mute(m);
        if (m.isPassenger()) {
            m.stopRiding();
        }
        Vec3 w = way.multiply(1, 0, 1).normalize();
        float y = (float) (Mth.atan2(-w.x, w.z) * Mth.RAD_TO_DEG);
        m.setYRot(y);
        m.yBodyRot = y;
        m.setYHeadRot(y);
        Vec3 v = m.getDeltaMovement();
        if (m instanceof FlyingMob || m.isNoGravity()) {
            m.setDeltaMovement(way.normalize().scale(speed));
        } else {
            m.setDeltaMovement(w.x * speed, m.horizontalCollision && m.onGround() ? 0.46 : v.y, w.z * speed);
        }
    }

    private Minds() {
    }
}
