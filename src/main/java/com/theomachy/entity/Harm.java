package com.theomachy.entity;

import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import com.theomachy.god.Ruin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Blows struck by things that aren't players. */
final class Harm {
    static List<LivingEntity> near(Mob by, Vec3 c, double r) {
        return by.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e != by && e.isAlive() && wants(by, e) && e.getBoundingBox().inflate(r).contains(c));
    }

    /** Whether this one would hurt that one. */
    static boolean wants(Mob by, LivingEntity e) {
        if (by instanceof Ally a) {
            return a.against(e) && !com.theomachy.god.Minds.spares(by, e);
        }
        return !com.theomachy.god.Minds.spares(by, e) && (!(e instanceof Beast) || e == by.getTarget());
    }

    static void blow(Mob by, Vec3 c, double r, double harm, double push) {
        for (LivingEntity e : near(by, c, r)) {
            e.invulnerableTime = 0;
            e.hurt(by.level().damageSources().mobAttack(by), (float) harm);
            shove(e, e.position().subtract(c).multiply(1, 0, 1).normalize().scale(push).add(0, push * 0.45, 0));
        }
    }

    static void shove(LivingEntity e, Vec3 v) {
        if (e instanceof ServerPlayer p && Divine.of(p).ward > 0) {
            return;
        }
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    static Vec3 ahead(LivingEntity e, double d) {
        float y = e.yBodyRot * Mth.DEG_TO_RAD;
        return e.position().add(-Mth.sin(y) * d, 0, Mth.cos(y) * d);
    }

    static void fx(Mob by, Fx k, Vec3 a, Vec3 b, double size, int life, int c1, int c2, int x) {
        if (by.level() instanceof ServerLevel l) {
            k.at(l, a, b, size, life, c1, c2, x);
        }
    }

    static void shake(Mob by, Vec3 at, double how, int ticks, double reach) {
        fx(by, Fx.SHAKE, at, new Vec3(reach, 0, 0), how, ticks, 0, 0, 0);
    }

    static void sound(Mob by, SoundEvent s, Vec3 at, double vol, double pitch) {
        by.level().playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, (float) vol, (float) pitch);
    }

    /** The ground gives way under a heavy blow. */
    static void break_(Mob by, Vec3 at, double r, double force, int burn) {
        if (by.level() instanceof ServerLevel l) {
            Ruin.crater(l, at, r, 0.6, force, burn);
        }
    }

    private Harm() {
    }
}
