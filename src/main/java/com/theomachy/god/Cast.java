package com.theomachy.god;

import com.theomachy.Conf;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A power being used: who, where, how strong, and the things every power needs to do. */
public final class Cast {
    public final ServerPlayer p;
    public final ServerLevel level;
    public final God god;
    public final float might;
    public final RandomSource r;

    public Cast(ServerPlayer p, God god) {
        this.p = p;
        this.level = p.serverLevel();
        this.god = god;
        this.r = p.getRandom();
        this.might = (float) (Conf.POWER.get() * Divine.of(p).strength());
    }

    // --- where ---------------------------------------------------------------------------------------------------------------

    public Vec3 eye() {
        return this.p.getEyePosition();
    }

    public Vec3 look() {
        return this.p.getLookAngle();
    }

    /** Which way they face, along the ground. */
    public Vec3 ahead() {
        float y = this.p.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y), 0, Mth.cos(y));
    }

    public Vec3 side() {
        Vec3 a = ahead();
        return new Vec3(-a.z, 0, a.x);
    }

    /** About where the right hand is. */
    public Vec3 hand() {
        double k = Divine.big(this.p);
        return eye().add(look().scale(0.9 * k)).add(side().scale(0.4 * k)).add(0, -0.25 * k, 0);
    }

    /** What they're looking at: a block, someone near the line, or a place in the air. */
    public Vec3 aim(double range) {
        LivingEntity t = target(range, 1.2);
        return t != null ? t.position().add(0, t.getBbHeight() * 0.5, 0) : wall(range);
    }

    public Vec3 wall(double range) {
        BlockHitResult h = this.level.clip(new ClipContext(eye(), eye().add(look().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.p));
        return h.getLocation();
    }

    /** What they're looking at, brought down on to the ground. */
    public Vec3 spot(double range) {
        return ground(aim(range));
    }

    /** The ground under (or just over) a place. */
    public Vec3 ground(Vec3 at) {
        return ground(this.level, at);
    }

    public static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(at.x, at.y + 0.2, at.z);
        for (int i = 0; i < 5 && solid(level, q); i++) {
            q.setY(q.getY() + 1);
        }
        for (int i = 0; i < 48; i++) {
            if (solid(level, q.below())) {
                return new Vec3(at.x, q.getY(), at.z);
            }
            q.setY(q.getY() - 1);
        }
        int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
        return new Vec3(at.x, h, at.z);
    }

    static boolean solid(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && !s.getCollisionShape(level, p).isEmpty();
    }

    // --- whom ----------------------------------------------------------------------------------------------------------------

    public boolean mine(LivingEntity e) {
        return e == this.p || e instanceof Ally a && this.p.getUUID().equals(a.lord()) || Ally.charmed(e, this.p.getUUID()) || e instanceof OwnableEntity o && this.p.getUUID().equals(o.getOwnerUUID());
    }

    public boolean foe(LivingEntity e) {
        return !mine(e) && e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof Player o && (o.isCreative() || o.isSpectator() || !this.p.canHarmPlayer(o)));
    }

    public List<LivingEntity> foes(Vec3 c, double radius) {
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : this.level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius), this::foe)) {
            // near enough to any part of it, for the big ones
            AABB b = e.getBoundingBox();
            double x = Mth.clamp(c.x, b.minX, b.maxX) - c.x, y = Mth.clamp(c.y, b.minY, b.maxY) - c.y, z = Mth.clamp(c.z, b.minZ, b.maxZ) - c.z;
            if (x * x + y * y + z * z <= radius * radius) {
                l.add(e);
            }
        }
        l.sort((a, b) -> Double.compare(a.distanceToSqr(c), b.distanceToSqr(c)));
        return l;
    }

    /** Whoever is nearest the line of sight. */
    public LivingEntity target(double range, double fat) {
        Vec3 e = eye(), d = look();
        double stop = wall(range).distanceTo(e) + 1.5, best = 1.0E9;
        LivingEntity t = null;
        for (LivingEntity o : this.level.getEntitiesOfClass(LivingEntity.class, new AABB(e, e.add(d.scale(range))).inflate(4), this::foe)) {
            Vec3 c = o.position().add(0, o.getBbHeight() * 0.5, 0).subtract(e);
            double along = c.dot(d);
            if (along < 0 || along > stop + o.getBbWidth()) {
                continue;
            }
            double off = c.subtract(d.scale(along)).length() - o.getBbWidth() * 0.5 - o.getBbHeight() * 0.25;
            if (off < fat + along * 0.03 && off * 4 + along * 0.2 < best) {
                best = off * 4 + along * 0.2;
                t = o;
            }
        }
        return t;
    }

    // --- what ----------------------------------------------------------------------------------------------------------------

    public void hurt(LivingEntity e, double amount) {
        if (!foe(e)) {
            return;
        }
        e.invulnerableTime = 0;
        float n = (float) amount * this.might;
        if (Moves.asleep(e)) {
            // it's a bad way to be woken
            n *= 3;
            Moves.rouse(e);
        }
        if (Divine.of(this.p).luck > 0 && this.r.nextInt(4) == 0) {
            n *= 3;
            spray(e.position().add(0, e.getBbHeight() * 0.7, 0), new Vec3(0, 0.2, 0), 13, 14, 0.3, 30, 0xFFE27A);
        }
        if (e.hurt(this.level.damageSources().indirectMagic(this.p, this.p), n) || e instanceof Player) {
            Divine.of(this.p).struck(this, e, n);
        }
        e.invulnerableTime = 0;
    }

    public void hurt(Vec3 c, double radius, double amount, double push) {
        for (LivingEntity e : foes(c, radius)) {
            double near = 1 - 0.5 * Math.min(1, e.position().distanceTo(c) / radius);
            hurt(e, amount * near);
            shove(e, e.position().subtract(c).multiply(1, 0, 1).normalize().scale(push * near).add(0, push * 0.45 * near, 0));
        }
    }

    public void shove(LivingEntity e, Vec3 v) {
        if (e instanceof Titan) {
            v = v.scale(0.04);
        }
        double hold = e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        e.setDeltaMovement(e.getDeltaMovement().add(v.scale(1 - hold * 0.8)));
        e.hurtMarked = true;
    }

    public void pull(LivingEntity e, Vec3 to, double force) {
        Vec3 d = to.subtract(e.position());
        if (d.length() > 0.6) {
            shove(e, d.normalize().scale(force));
        }
    }

    public void give(LivingEntity e, MobEffect what, int ticks, int level) {
        if (what == net.minecraft.world.effect.MobEffects.JUMP && level > 100 && !(e instanceof Player)) {
            // that's how a player is kept from jumping. Anything else would jump as high as the clouds
            return;
        }
        e.addEffect(new MobEffectInstance(what, ticks, level, false, false, true), this.p);
    }

    public void mend(LivingEntity e, double amount) {
        e.heal((float) amount);
    }

    // --- how it looks and sounds ---------------------------------------------------------------------------------------------

    public void fx(Fx k, Vec3 a, Vec3 b, double size, int life, int c1, int c2, int x) {
        k.at(this.level, a, b, size, life, c1, c2, x);
    }

    public void fx(Fx k, Vec3 a, Vec3 b, double size, int life) {
        k.at(this.level, a, b, size, life, this.god.light, this.god.main, 0);
    }

    public void fx(Fx k, Vec3 a, double size, int life, int c1, int c2, int x) {
        k.at(this.level, a, Vec3.ZERO, size, life, c1, c2, x);
    }

    public void fx(Fx k, Vec3 a, double size, int life) {
        k.at(this.level, a, Vec3.ZERO, size, life, this.god.light, this.god.main, 0);
    }

    public void fx(Fx k, Vec3 a, double size, int life, int x) {
        k.at(this.level, a, Vec3.ZERO, size, life, this.god.light, this.god.main, x);
    }

    public void shake(Vec3 at, double how, int ticks, double reach) {
        Fx.SHAKE.at(this.level, at, new Vec3(reach, 0, 0), how, ticks, 0, 0, 0);
    }

    public void flash(Vec3 at, double how, int ticks, double reach, int colour) {
        Fx.FLASH.at(this.level, at, new Vec3(reach, 0, 0), how, ticks, colour, 0, 0);
    }

    public void sky(Vec3 at, double how, int ticks, int colour) {
        Fx.SKY.at(this.level, at, Vec3.ZERO, how, ticks, colour, 0, 0);
    }

    public void sound(SoundEvent s, Vec3 at, double volume, double pitch) {
        this.level.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, (float) volume, (float) pitch);
    }

    /** Small things flung about: which picture, how many, and how widely. */
    public void spray(Vec3 at, Vec3 way, int which, int many, double spread, int life, int tint) {
        Fx.SPRAY.at(this.level, at, way, spread, life, tint, many, which);
    }

    public Vec3 about(Vec3 c, double radius) {
        double a = this.r.nextDouble() * Math.PI * 2, d = Math.sqrt(this.r.nextDouble()) * radius;
        return c.add(Math.cos(a) * d, 0, Math.sin(a) * d);
    }

    public void act(int life, java.util.function.IntPredicate step) {
        Act.run(this.level, this.p, life, step);
    }

    public void later(int ticks, Runnable what) {
        Act.later(this.level, this.p, ticks, what);
    }

    public boolean miss(HitResult h) {
        return h.getType() == HitResult.Type.MISS;
    }
}
