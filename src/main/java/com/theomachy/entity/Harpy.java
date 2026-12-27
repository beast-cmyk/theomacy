package com.theomachy.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The one that flies. It circles overhead, and stoops. */
public class Harpy extends Beast {
    private double round = Math.random() * 6.28;

    public Harpy(EntityType<? extends Beast> type, Level level) {
        super(type, level, Kind.HARPY);
        this.setNoGravity(true);
    }

    @Override
    void approach(LivingEntity t) {
        // see customServerAiStep
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = this.getTarget();
        Vec3 to;
        double sp = 0.075;
        if (t != null) {
            this.round += 0.045;
            boolean stoop = (this.tickCount + this.getId() * 37) % 150 < 45;
            to = stoop ? t.position().add(0, 0.7, 0) : t.position().add(Math.cos(this.round) * 9, 6 + Math.sin(this.round * 1.7) * 2, Math.sin(this.round) * 9);
            sp = stoop ? 0.13 : 0.085;
            face(t, 14);
        } else {
            this.round += 0.012;
            int g = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.getBlockX(), this.getBlockZ());
            to = new Vec3(this.getX() + Math.cos(this.round) * 8, g + 11, this.getZ() + Math.sin(this.round) * 8);
            this.setYRot((float) Math.toDegrees(this.round) - 90);
            this.yBodyRot = this.getYRot();
        }
        Vec3 d = to.subtract(this.position());
        double far = d.length();
        this.setDeltaMovement(this.getDeltaMovement().scale(0.86).add(d.normalize().scale(sp * Math.min(1, far / 2))));
        if (this.horizontalCollision) {
            this.setDeltaMovement(this.getDeltaMovement().add(0, 0.12, 0));
        }
    }

    @Override
    public void travel(Vec3 v) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float d, float m, net.minecraft.world.damagesource.DamageSource s) {
        return false;
    }
}
