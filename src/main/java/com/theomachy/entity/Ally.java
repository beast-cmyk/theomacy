package com.theomachy.entity;

import com.theomachy.Reg;
import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import com.theomachy.god.Minds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/** Someone called up to fight for a god, for a while: the dead, the ranks of Athens, the wolves of the moon, a man made of bronze. */
public class Ally extends PathfinderMob implements GeoEntity {
    public enum Kind {
        SHADE(0.7f, 1.9f, 34, 8, 0.36, 2.4, 22, 9), HOPLITE(0.7f, 1.95f, 60, 12, 0.30, 3.2, 24, 10), WOLF(0.9f, 1.0f, 40, 9, 0.38, 2.0, 18, 7), TALOS(2.1f, 5.2f, 420, 30, 0.28, 4.6, 30, 14), CLAY(0.7f, 1.95f, 80, 14, 0.29, 3.2, 24, 10);

        public final float wide, high;
        final double health, harm, speed, reach;
        final int rest, strike;

        Kind(float wide, float high, double health, double harm, double speed, double reach, int rest, int strike) {
            this.wide = wide;
            this.high = high;
            this.health = health;
            this.harm = harm;
            this.speed = speed;
            this.reach = reach;
            this.rest = rest;
            this.strike = strike;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public AttributeSupplier.Builder attributes() {
            return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, this.health).add(Attributes.ATTACK_DAMAGE, this.harm).add(Attributes.MOVEMENT_SPEED, this.speed).add(Attributes.FOLLOW_RANGE, 40)
                    .add(Attributes.ARMOR, this == TALOS ? 20 : 6).add(Attributes.KNOCKBACK_RESISTANCE, this == TALOS ? 1 : 0.4);
        }
    }

    public static final Kind SHADE = Kind.SHADE, HOPLITE = Kind.HOPLITE, WOLF = Kind.WOLF, TALOS = Kind.TALOS, CLAY = Kind.CLAY;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"), RUN = RawAnimation.begin().thenLoop("run"), HIT = RawAnimation.begin().thenPlay("swing");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Kind kind;
    private UUID lord;
    private int life = 1200, into = -1;

    public Ally(EntityType<? extends Ally> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.setMaxUpStep(kind == Kind.TALOS ? 2.1f : 1.1f);
    }

    public static void call(ServerPlayer p, Kind kind, Vec3 at, int life) {
        Ally a = Reg.ally(kind).create(p.serverLevel());
        if (a == null) {
            return;
        }
        a.lord = p.getUUID();
        a.life = life;
        a.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        a.yBodyRot = a.yHeadRot = p.getYRot();
        double might = Divine.of(p).strength();
        a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health * might);
        a.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kind.harm * might);
        a.setHealth(a.getMaxHealth());
        p.serverLevel().addFreshEntity(a);
    }

    public UUID lord() {
        return this.lord;
    }

    public static boolean charmed(LivingEntity e, UUID by) {
        return Minds.loves(e, by);
    }

    /** Whether this is someone who can be made to love a god: any creature but a Titan. */
    public static boolean heart(LivingEntity e) {
        return e instanceof Mob && !(e instanceof Titan);
    }

    /** Make someone love you enough to fight for you. */
    public static void charm(ServerPlayer p, LivingEntity e, int ticks) {
        if (!heart(e) || !(e instanceof Mob m)) {
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, ticks, 2));
            return;
        }
        ServerLevel level = p.serverLevel();
        UUID lord = p.getUUID();
        Minds.love(p, m, ticks);
        m.setPersistenceRequired();
        com.theomachy.god.Act.run(level, e, ticks, t -> {
            if (!charmed(m, lord)) {
                return false;
            }
            Minds.watch(m);
            // it may be a new body, after dying
            ServerPlayer q = level.getServer().getPlayerList().getPlayer(lord);
            if (t % 10 != 0 || q == null || q.level() != level || !q.isAlive()) {
                return true;
            }
            LivingEntity foe = nearest(m, q, 22);
            Minds.aim(m, foe);
            if (foe == null) {
                if (m.distanceTo(q) > 6) {
                    m.getNavigation().moveTo(q, 1.2);
                }
            } else {
                m.getNavigation().moveTo(foe, 1.3);
                if (m.distanceTo(foe) < 2.6 + m.getBbWidth() && t % 20 == 0) {
                    foe.hurt(level.damageSources().mobAttack(m), 8);
                    m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            return true;
        });
    }

    /** The nearest thing that should be fought on this god's behalf. */
    private static LivingEntity nearest(LivingEntity by, ServerPlayer p, double far) {
        LivingEntity best = null;
        double d = far * far;
        for (LivingEntity e : by.level().getEntitiesOfClass(LivingEntity.class, new AABB(by.blockPosition()).inflate(far), e -> e != by && e.isAlive())) {
            if (hostile(e, p) && e.distanceToSqr(by) < d && !charmed(e, p.getUUID())) {
                d = e.distanceToSqr(by);
                best = e;
            }
        }
        return best;
    }

    /** Whether whoever fights for this god should fight this one. */
    public static boolean hostile(LivingEntity e, ServerPlayer p) {
        if (e == p || e instanceof Ally a && p.getUUID().equals(a.lord)) {
            return false;
        }
        return e instanceof Enemy || e == p.getLastHurtMob() && p.tickCount - p.getLastHurtMobTimestamp() < 200 || e == p.getLastHurtByMob();
    }

    boolean against(LivingEntity e) {
        ServerPlayer p = god();
        return p != null && (e == this.getTarget() || hostile(e, p));
    }

    private ServerPlayer god() {
        if (this.lord == null || !(this.level() instanceof ServerLevel l)) {
            return null;
        }
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(this.lord);
        return p != null && p.level() == l ? p : null;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new Serve());
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    private class Serve extends Goal {
        private int wait, path;

        Serve() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return god() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Ally a = Ally.this;
            ServerPlayer p = god();
            if (p == null) {
                return;
            }
            this.wait = Math.max(0, this.wait - 1);
            Minds.watch(a);
            if (a.tickCount % 10 == 0 && (a.getTarget() == null || !a.getTarget().isAlive() || a.random.nextInt(8) == 0)) {
                a.setTarget(nearest(a, p, 30));
            }
            LivingEntity t = a.getTarget();
            if (a.into >= 0) {
                if (++a.into == a.kind.strike) {
                    a.land(t);
                }
                if (a.into > a.kind.strike + 8) {
                    a.into = -1;
                }
                return;
            }
            if (t != null && t.isAlive()) {
                a.getLookControl().setLookAt(t, 30, 30);
                double d = Math.sqrt(a.distanceToSqr(t)) - t.getBbWidth() * 0.5 - a.getBbWidth() * 0.5;
                if (d < a.kind.reach && this.wait == 0) {
                    this.wait = a.kind.rest;
                    a.into = 0;
                    a.triggerAnim("act", "swing");
                    a.getNavigation().stop();
                } else if (d >= a.kind.reach * 0.8 && --this.path <= 0) {
                    this.path = 8;
                    a.getNavigation().moveTo(t, 1.25);
                }
            } else if (--this.path <= 0) {
                this.path = 10;
                double d = a.distanceTo(p);
                if (d > 32) {
                    a.teleportTo(p.getX() + a.random.nextGaussian() * 3, p.getY(), p.getZ() + a.random.nextGaussian() * 3);
                } else if (d > 6 + a.getBbWidth() * 2) {
                    a.getNavigation().moveTo(p, 1.15);
                }
            }
        }
    }

    private void land(LivingEntity t) {
        if (this.kind == Kind.TALOS) {
            Vec3 at = Harm.ahead(this, 3.4);
            Harm.blow(this, at.add(0, 0.6, 0), 4, this.getAttributeValue(Attributes.ATTACK_DAMAGE), 1.3);
            Harm.fx(this, Fx.SHOCK, at, Vec3.ZERO, 8, 16, 0xFFC45A, 0, 0);
            Harm.shake(this, at, 0.9, 10, 30);
            Harm.sound(this, SoundEvents.ANVIL_LAND, at, 2, 0.5);
            Harm.break_(this, at, 1.6, 4, 0);
            return;
        }
        if (t != null && t.isAlive() && this.distanceTo(t) < this.kind.reach + 1.4 + t.getBbWidth()) {
            t.invulnerableTime = 0;
            t.hurt(this.level().damageSources().mobAttack(this), (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            Harm.shove(t, t.position().subtract(this.position()).multiply(1, 0, 1).normalize().scale(0.35));
            Harm.sound(this, this.kind == Kind.WOLF ? SoundEvents.FOX_BITE : SoundEvents.PLAYER_ATTACK_SWEEP, this.position(), 1, this.kind == Kind.SHADE ? 0.6 : 0.9);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && --this.life <= 0 && this.isAlive()) {
            Harm.fx(this, Fx.SPRAY, this.position().add(0, this.getBbHeight() * 0.5, 0), new Vec3(0, 0.4, 0), 0.25, 40, light(), 26, this.kind == Kind.SHADE ? 12 : this.kind == Kind.TALOS ? 1 : this.kind == Kind.CLAY ? 14 : 13);
            this.discard();
        }
    }

    public int light() {
        return switch (this.kind) {
            case SHADE -> 0x46F0C8;
            case HOPLITE -> 0xF4D98A;
            case WOLF -> 0xDCEBFF;
            case TALOS -> 0xFF8A2A;
            case CLAY -> 0xFFB06A;
        };
    }

    @Override
    public boolean hurt(DamageSource s, float n) {
        Entity by = s.getEntity();
        return !(by instanceof ServerPlayer p && p.getUUID().equals(this.lord)) && !(by instanceof Ally a && this.lord != null && this.lord.equals(a.lord)) && super.hurt(s, n);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        if (this.lord != null) {
            t.putUUID("Lord", this.lord);
        }
        t.putInt("Life", this.life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        this.lord = t.hasUUID("Lord") ? t.getUUID("Lord") : null;
        this.life = t.contains("Life") ? t.getInt("Life") : 1200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return this.kind == Kind.SHADE ? SoundEvents.VEX_HURT : this.kind == Kind.WOLF ? SoundEvents.WOLF_HURT : this.kind == Kind.TALOS ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.ARMOR_EQUIP_CHAIN;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.kind == Kind.TALOS ? SoundEvents.IRON_GOLEM_DEATH : SoundEvents.SOUL_ESCAPE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar all) {
        all.add(new AnimationController<>(this, "move", 5, s -> s.setAndContinue(!s.isMoving() ? IDLE : this.isAggressive() || this.kind == Kind.WOLF ? RUN : WALK)).setAnimationSpeedHandler(a -> a.kind == Kind.TALOS ? 1.5 : 1.9));
        AnimationController<Ally> act = new AnimationController<>(this, "act", 3, s -> PlayState.STOP);
        act.triggerableAnim("swing", HIT);
        all.add(act);
    }

    @Override
    public void setTarget(LivingEntity t) {
        super.setTarget(t);
        this.setAggressive(this.getTarget() != null);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
