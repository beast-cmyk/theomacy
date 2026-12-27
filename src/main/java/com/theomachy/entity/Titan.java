package com.theomachy.entity;

import com.theomachy.Reg;
import com.theomachy.god.Cast;
import com.theomachy.god.Fx;
import com.theomachy.god.Ruin;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One of those who had the world before the gods did. It walks over what's in the way. */
public class Titan extends Beast {
    private final ServerBossEvent bar;
    private double walked;
    private boolean left;

    public Titan(EntityType<? extends Titan> type, Level level, Kind kind) {
        super(type, level, kind);
        this.bar = new ServerBossEvent(Component.translatable("entity.theomachy." + kind.id()), kind == Kind.HYPERION ? BossEvent.BossBarColor.YELLOW : kind == Kind.ATLAS ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.NOTCHED_12);
        this.bar.setDarkenScreen(true);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    void approach(LivingEntity t) {
        // it doesn't look for a path: see customServerAiStep
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        ServerLevel l = (ServerLevel) this.level();
        LivingEntity t = this.getTarget();
        if (this.isAlive() && t != null && !busy()) {
            face(t, 2.2f);
            double d = gap(t);
            if (d > 7) {
                float y = this.getYRot() * Mth.DEG_TO_RAD;
                double sp = this.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                this.setDeltaMovement(-Mth.sin(y) * sp, 0, Mth.cos(y) * sp);
                this.walked += sp;
                if (this.walked > 7.1) {
                    this.walked = 0;
                    this.left = !this.left;
                    Vec3 foot = Harm.ahead(this, 3).add(Mth.cos(y) * (this.left ? 3 : -3), 0, Mth.sin(y) * (this.left ? 3 : -3));
                    tread(l, foot);
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
        }
        // stand on the land, not in it
        double[] h = new double[5];
        for (int i = 0; i < 5; i++) {
            h[i] = Ruin.top(l, this.getX() + (i == 1 ? 4 : i == 2 ? -4 : 0), this.getZ() + (i == 3 ? 4 : i == 4 ? -4 : 0));
        }
        java.util.Arrays.sort(h);
        this.setPos(this.getX(), this.getY() + Mth.clamp(h[1] - this.getY(), -0.5, 0.5), this.getZ());
    }

    private void tread(ServerLevel l, Vec3 at) {
        Vec3 g = Cast.ground(l, at.add(0, 6, 0));
        Harm.sound(this, Reg.STEP.get(), g, 8, 0.9);
        Harm.shake(this, g, 1.3, 12, 60);
        Harm.fx(this, Fx.SHOCK, g, Vec3.ZERO, 9, 18, 0xD8CCB8, 0, 0);
        Harm.blow(this, g, 4.5, 18, 1);
        Ruin.topple(l, g, 6.5, 0.8, 0.5);
        Ruin.crater(l, g, 3, 0.45, 5, 0);
    }

    @Override
    public void travel(Vec3 v) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean hurt(DamageSource s, float n) {
        return !s.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && !s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) && !(this.kind == Kind.HYPERION && s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) && super.hurt(s, n);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        this.bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        this.bar.removePlayer(p);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }
}
