package com.theomachy.entity;

import com.theomachy.Reg;
import com.theomachy.god.Fx;
import com.theomachy.god.Ruin;
import com.theomachy.world.Myth;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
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

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** A monster out of the stories. What each kind does is in {@link Kind}; how it moves is GeckoLib's business. */
public class Beast extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), WALK = RawAnimation.begin().thenLoop("walk"), RUN = RawAnimation.begin().thenLoop("run");

    public enum Kind {
        MINOTAUR(1.7f, 3.5f, 170, 14, 0.30, 0.8, 60),
        CYCLOPS(3.0f, 6.8f, 340, 20, 0.27, 1, 140),
        HYDRA(4.2f, 5.0f, 520, 16, 0.24, 1, 260),
        MEDUSA(1.3f, 2.6f, 190, 10, 0.30, 0.5, 120),
        CERBERUS(2.6f, 3.0f, 380, 18, 0.36, 0.9, 200),
        HARPY(1.0f, 1.9f, 44, 7, 0.34, 0.1, 12),
        LION(1.7f, 1.9f, 130, 12, 0.38, 0.6, 50),
        KRONOS(9.5f, 30f, 2200, 40, 0.3, 1, 1500),
        ATLAS(10.5f, 31f, 2800, 46, 0.26, 1, 1500),
        HYPERION(9.5f, 30f, 2000, 38, 0.34, 1, 1500);

        public final float wide, high;
        final double health, harm, speed, firm;
        final int xp;
        Blow[] blows;

        Kind(float wide, float high, double health, double harm, double speed, double firm, int xp) {
            this.wide = wide;
            this.high = high;
            this.health = health;
            this.harm = harm;
            this.speed = speed;
            this.firm = firm;
            this.xp = xp;
        }

        public boolean titan() {
            return ordinal() >= KRONOS.ordinal();
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public int xpValue() {
            return this.xp;
        }

        /** How fast its walk and its run cover the ground, in blocks a second, when played as they were made. */
        private double stride(boolean run) {
            return switch (this) {
                case MINOTAUR -> run ? 3.2 : 1.8;
                case CYCLOPS -> run ? 4.4 : 2.1;
                case HYDRA -> run ? 1.9 : 1.0;
                case CERBERUS -> run ? 7.3 : 1.25;
                case LION -> run ? 5.1 : 0.87;
                case MEDUSA -> run ? 4.2 : 1.6;
                default -> 5;
            };
        }

        /** The share of its speed at which it walks when nothing's the matter, so that its feet don't slide. */
        double stroll() {
            return titan() || this == HARPY ? 0.6 : Math.sqrt(stride(false) * 1.15 / 44) / this.speed;
        }

        /** How much quicker than it was made the run has to be played. */
        double haste() {
            double v = this.speed * 1.25;
            return this == HARPY ? 1 : titan() ? this.speed * 20 / stride(false) : Mth.clamp(44 * v * v / stride(true), 0.8, 2);
        }

        Blow[] blows() {
            if (this.blows == null) {
                this.blows = Blows.of(this);
            }
            return this.blows;
        }

        public AttributeSupplier.Builder attributes() {
            return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, this.health).add(Attributes.ATTACK_DAMAGE, this.harm).add(Attributes.MOVEMENT_SPEED, this.speed).add(Attributes.KNOCKBACK_RESISTANCE, this.firm)
                    .add(Attributes.FOLLOW_RANGE, titan() ? 120 : 44).add(Attributes.ARMOR, titan() ? 14 : this == LION ? 18 : 6).add(Attributes.FLYING_SPEED, 0.6);
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Kind kind;
    // the blow being struck now, how far through it is, and how long until each can be struck again
    private Blow now;
    private int into, rest;
    private int[] wait;
    /** Hydra: how many heads have grown. */
    int heads;

    public Beast(EntityType<? extends Beast> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind.xp;
        // the other goals are made before the kind is known
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, kind.stroll()));
        this.setMaxUpStep(kind.titan() ? 6 : kind.wide > 2 ? 2.1f : 1.1f);
        if (kind.health > 100) {
            this.setPersistenceRequired();
        }
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new Fight());
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Ally.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Worshipper.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    /** Whether it's in the middle of a blow. */
    boolean busy() {
        return this.now != null;
    }

    double harm() {
        return this.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    void play(String clip) {
        this.triggerAnim("act", clip);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.wait == null) {
            this.wait = new int[this.kind.blows().length];
        }
        for (int i = 0; i < this.wait.length; i++) {
            this.wait[i] = Math.max(0, this.wait[i] - 1);
        }
        this.rest = Math.max(0, this.rest - 1);
        LivingEntity t = this.getTarget();
        if (this.now != null) {
            for (int i = 0; i < this.now.strikes().length; i++) {
                if (this.now.strikes()[i] == this.into) {
                    this.now.hit().land(this, t != null ? t : this, i);
                }
            }
            if (t != null && this.into < this.now.strikes()[0]) {
                face(t, 9);
            }
            if (++this.into >= this.now.ticks()) {
                this.now = null;
                this.rest = this.kind.titan() ? 26 : 9 + this.random.nextInt(10);
            }
            this.getNavigation().stop();
        }
        if (this.kind == Kind.HYDRA && this.tickCount % 10 == 0 && this.getHealth() < this.getMaxHealth() && this.getHealth() > 0 && !this.isOnFire()) {
            // it grows back what it's lost, unless it's burned
            this.heal(1.5f);
        }
    }

    void face(LivingEntity t, float by) {
        double dx = t.getX() - this.getX(), dz = t.getZ() - this.getZ();
        float want = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, turn = Mth.clamp(Mth.wrapDegrees(want - this.getYRot()), -by, by);
        this.setYRot(this.getYRot() + turn);
        this.yBodyRot = this.getYRot();
        this.getLookControl().setLookAt(t, 30, 30);
    }

    double gap(LivingEntity t) {
        double x = t.getX() - this.getX(), z = t.getZ() - this.getZ();
        return Math.max(0, Math.sqrt(x * x + z * z) - this.getBbWidth() * 0.5 - t.getBbWidth() * 0.5);
    }

    /** Begin whatever suits how far away they are. */
    boolean strike(LivingEntity t) {
        if (this.now != null || this.rest > 0 || this.wait == null || !this.isAlive()) {
            return false;
        }
        double d = gap(t);
        List<Integer> can = new ArrayList<>();
        Blow[] all = this.kind.blows();
        for (int i = 0; i < all.length; i++) {
            if (this.wait[i] == 0 && d >= all[i].min() && d <= all[i].max()) {
                can.add(i);
            }
        }
        if (can.isEmpty()) {
            return false;
        }
        int i = can.get(this.random.nextInt(can.size()));
        this.now = all[i];
        this.wait[i] = all[i].again();
        this.into = 0;
        play(this.now.clip());
        return true;
    }

    private class Fight extends Goal {
        private int path;

        Fight() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Beast.this.getTarget() != null && Beast.this.getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = Beast.this.getTarget();
            if (t == null || busy()) {
                return;
            }
            if (strike(t)) {
                return;
            }
            Beast.this.getLookControl().setLookAt(t, 30, 30);
            if (--this.path <= 0) {
                this.path = 6 + Beast.this.random.nextInt(6);
                approach(t);
            }
        }

        @Override
        public void stop() {
            Beast.this.getNavigation().stop();
        }
    }

    void approach(LivingEntity t) {
        if (gap(t) > 1.2) {
            this.getNavigation().moveTo(t, 1.25);
        }
        if (this.horizontalCollision && this.kind.wide > 1.5 && this.level() instanceof ServerLevel l) {
            // walls don't stop the big ones
            Vec3 w = Harm.ahead(this, this.getBbWidth() * 0.8);
            Ruin.smash(l, w.add(0, this.getBbHeight() * 0.5, 0), this.getBbWidth() * 0.8, 3, w.subtract(this.position()).normalize());
        }
    }

    @Override
    public boolean hurt(DamageSource s, float n) {
        if (this.kind == Kind.LION && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR) && !s.is(net.minecraft.tags.DamageTypeTags.WITCH_RESISTANT_TO)) {
            // no iron goes through that hide
            n *= 0.25f;
            if (!this.level().isClientSide) {
                this.playSound(SoundEvents.ANVIL_LAND, 0.6f, 1.8f);
            }
        }
        return super.hurt(s, n);
    }

    @Override
    protected void tickDeath() {
        int long_ = this.kind.titan() ? 110 : 44;
        if (this.deathTime == 0 && !this.level().isClientSide) {
            this.now = null;
            play("death");
        }
        this.deathTime++;
        if (this.kind.titan() && !this.level().isClientSide && this.deathTime == 66) {
            fallen();
        }
        if (this.deathTime >= long_ && !this.level().isClientSide && !this.isRemoved()) {
            Harm.fx(this, Fx.BLAST, this.position().add(0, this.getBbHeight() * 0.2, 0), Vec3.ZERO, this.getBbWidth() * 1.6, 44, 0, 0, 2);
            this.level().broadcastEntityEvent(this, (byte) 60);
            this.remove(RemovalReason.KILLED);
        }
    }

    private void fallen() {
        Vec3 c = Harm.ahead(this, 14);
        Harm.fx(this, Fx.SHOCK, c, Vec3.ZERO, 40, 36, 0xE8DCC8, 0, 0);
        Harm.fx(this, Fx.RIPPLE, c, Vec3.ZERO, 34, 44, 0, 0, 26);
        Harm.shake(this, c, 4, 50, 130);
        Harm.sound(this, Reg.BOOM.get(), c, 14, 0.5);
        for (int i = 0; i < 5; i++) {
            Harm.break_(this, Harm.ahead(this, i * 7), 6, 8, 0);
        }
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (this.level() instanceof ServerLevel l && s.getEntity() instanceof ServerPlayer p) {
            Myth.slain(l, p, this.kind);
        }
    }

    // --- sound ---------------------------------------------------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (this.kind) {
            case MINOTAUR -> SoundEvents.RAVAGER_AMBIENT;
            case CYCLOPS -> SoundEvents.RAVAGER_CELEBRATE;
            case HYDRA -> SoundEvents.ENDER_DRAGON_AMBIENT;
            case MEDUSA -> SoundEvents.CAT_HISS;
            case CERBERUS, LION -> SoundEvents.POLAR_BEAR_WARNING;
            case HARPY -> SoundEvents.PHANTOM_AMBIENT;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return switch (this.kind) {
            case MINOTAUR, CYCLOPS -> SoundEvents.RAVAGER_HURT;
            case HYDRA -> SoundEvents.ENDER_DRAGON_HURT;
            case MEDUSA -> SoundEvents.WITCH_HURT;
            case CERBERUS, LION -> SoundEvents.POLAR_BEAR_HURT;
            case HARPY -> SoundEvents.PHANTOM_HURT;
            default -> SoundEvents.WARDEN_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.kind.titan() ? Reg.ROAR.get() : this.kind == Kind.HARPY ? SoundEvents.PHANTOM_DEATH : SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos p, net.minecraft.world.level.block.state.BlockState s) {
        if (this.kind.wide > 1.5f) {
            this.playSound(SoundEvents.RAVAGER_STEP, this.kind.wide * 0.4f, 1.3f - this.kind.wide * 0.12f);
        }
    }

    @Override
    public float getVoicePitch() {
        return this.kind == Kind.CYCLOPS ? 0.55f : this.kind == Kind.HYDRA ? 0.8f : this.kind == Kind.HARPY ? 1.4f : 0.9f + this.random.nextFloat() * 0.1f;
    }

    @Override
    protected float getSoundVolume() {
        return 1 + this.kind.wide * 0.4f;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance e) {
        return this.kind != Kind.MEDUSA || e.getEffect() != MobEffects.POISON ? super.canBeAffected(e) : false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(this.getBbWidth() * 1.2, this.getBbHeight() * 0.4, this.getBbWidth() * 1.2);
    }

    // --- GeckoLib ------------------------------------------------------------------------------------------------------------

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar all) {
        all.add(new AnimationController<>(this, "move", 6, s -> {
            if (this.kind == Kind.HARPY) {
                return s.setAndContinue(WALK);
            }
            if (!s.isMoving()) {
                return s.setAndContinue(IDLE);
            }
            return s.setAndContinue(this.isAggressive() && !this.kind.titan() ? RUN : WALK);
        }).setAnimationSpeedHandler(b -> b.kind == Kind.HARPY ? 1 : b.kind.titan() ? b.kind.haste() : !b.isAggressive() ? 1.15 : b.kind.haste()));
        AnimationController<Beast> act = new AnimationController<>(this, "act", 4, s -> PlayState.STOP);
        for (Blow b : this.kind.blows()) {
            act.triggerableAnim(b.clip(), RawAnimation.begin().thenPlay(b.clip()));
        }
        act.triggerableAnim("roar", RawAnimation.begin().thenPlay("roar"));
        act.triggerableAnim("death", RawAnimation.begin().thenPlayAndHold("death"));
        all.add(act);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void setTarget(LivingEntity t) {
        boolean first = this.getTarget() == null && t != null;
        super.setTarget(t);
        t = this.getTarget();
        this.setAggressive(t != null);
        if (first && t != null && !this.level().isClientSide && this.now == null && this.isAlive() && this.rest == 0) {
            this.rest = this.kind.titan() ? 60 : 24;
            play("roar");
            this.playSound(this.kind.wide > 2.5f ? Reg.ROAR.get() : SoundEvents.RAVAGER_ROAR, 2 + this.kind.wide * 0.5f, this.kind == Kind.HARPY ? 1.8f : 1.1f - this.kind.wide * 0.05f);
        }
    }
}
