package com.theomachy.entity;

import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import com.theomachy.god.God;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Somebody who lives by a temple and believes in the god it was built for. */
public class Worshipper extends PathfinderMob {
    public static final int LOOKS = 8;
    private static final EntityDataAccessor<Integer> GOD = SynchedEntityData.defineId(Worshipper.class, EntityDataSerializers.INT), LOOK = SynchedEntityData.defineId(Worshipper.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> KNEEL = SynchedEntityData.defineId(Worshipper.class, EntityDataSerializers.BOOLEAN);
    private int gift = 400;
    // on the player's screen, how far down on their knees they are
    public float down, downO;

    public Worshipper(EntityType<? extends Worshipper> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation n) {
            n.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 32);
    }

    public void believe(God g) {
        this.entityData.set(GOD, g.ordinal());
    }

    public God god() {
        return God.of(this.entityData.get(GOD));
    }

    public int look() {
        return this.entityData.get(LOOK);
    }

    public boolean kneeling() {
        return this.entityData.get(KNEEL);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GOD, 0);
        this.entityData.define(LOOK, 0);
        this.entityData.define(KNEEL, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Monster.class, 14, 1.4, 1.7));
        this.goalSelector.addGoal(3, new Pray());
        this.goalSelector.addGoal(4, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.9));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.75));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Whether this player is the god they pray to, standing there. */
    private boolean mine(Player p) {
        return p instanceof ServerPlayer s && Divine.of(s).god() == god();
    }

    /** Down on their knees, because their god has come; or before the altar, when it's their hour. */
    private class Pray extends Goal {
        private Player to;
        private int left;

        Pray() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Worshipper w = Worshipper.this;
            if (w.tickCount % 10 != 0) {
                return false;
            }
            Player p = w.level().getNearestPlayer(w, 13);
            if (p != null && !p.isInvisible() && mine(p) && w.hasLineOfSight(p)) {
                this.to = p;
                this.left = 120 + w.random.nextInt(120);
                return true;
            }
            this.to = null;
            if (w.hasRestriction() && w.random.nextInt(60) == 0 && w.blockPosition().closerThan(w.getRestrictCenter(), 12)) {
                this.left = 160 + w.random.nextInt(200);
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return --this.left > 0 && (this.to == null || this.to.isAlive() && this.to.distanceTo(Worshipper.this) < 18);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            Worshipper.this.getNavigation().stop();
            Worshipper.this.entityData.set(KNEEL, true);
        }

        @Override
        public void stop() {
            Worshipper.this.entityData.set(KNEEL, false);
        }

        @Override
        public void tick() {
            Worshipper w = Worshipper.this;
            if (this.to != null) {
                w.getLookControl().setLookAt(this.to, 20, 20);
                if (this.left % 40 == 0 && this.to instanceof ServerPlayer p) {
                    Divine.of(p).believe(1);
                    Harm.fx(w, Fx.SPRAY, w.position().add(0, 1.2, 0), new Vec3(0, 0.25, 0), 0.08, 40, god().light, 4, 13);
                }
                if (w.gift <= 0) {
                    offer();
                }
            } else if (w.hasRestriction()) {
                w.getLookControl().setLookAt(Vec3.atCenterOf(w.getRestrictCenter()).add(0, 2, 0));
            }
        }

        private void offer() {
            Worshipper w = Worshipper.this;
            w.gift = 1800 + w.random.nextInt(1800);
            Item[] all = { Items.BREAD, Items.HONEY_BOTTLE, Items.GOLD_INGOT, Items.GOLDEN_APPLE, Items.COOKED_BEEF, Items.EMERALD, Items.GLISTERING_MELON_SLICE, Items.SWEET_BERRIES, Items.LAPIS_LAZULI, Items.DIAMOND };
            Item i = all[Math.min(w.random.nextInt(all.length), w.random.nextInt(all.length) + 2)];
            ItemEntity e = new ItemEntity(w.level(), w.getX(), w.getY() + 1, w.getZ(), new ItemStack(i, 1 + w.random.nextInt(i == Items.DIAMOND || i == Items.GOLDEN_APPLE ? 1 : 3)));
            Vec3 d = this.to.position().subtract(w.position()).scale(0.09);
            e.setDeltaMovement(d.x, 0.24, d.z);
            w.level().addFreshEntity(e);
            w.swing(InteractionHand.MAIN_HAND);
            this.to.displayClientMessage(Component.translatable("theomachy.offering", w.getDisplayName()), true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.gift = Math.max(0, this.gift - 1);
        this.downO = this.down;
        this.down += ((kneeling() ? 1 : 0) - this.down) * 0.16f;
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND) {
            if (!this.level().isClientSide) {
                boolean mine = mine(p);
                String say = "say.theomachy." + (mine ? "god." : p instanceof ServerPlayer s && Divine.of(s).god() != null ? "other." : "mortal.") + this.random.nextInt(4);
                p.displayClientMessage(Component.translatable(say, god().title(), p.getDisplayName()), false);
                this.playSound(SoundEvents.VILLAGER_AMBIENT, 1, 0.9f);
                if (mine) {
                    this.heal(24);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    @Override
    public void die(DamageSource s) {
        super.die(s);
        if (s.getEntity() instanceof ServerPlayer p) {
            Divine.of(p).believe(mine(p) ? -12 : -2);
        }
    }

    /** Their god has done something great near them. */
    public void awe(LivingEntity of, boolean mine) {
        if (mine) {
            this.gift = Math.min(this.gift, 100);
        } else {
            Vec3 d = this.position().subtract(of.position()).multiply(1, 0, 1).normalize().scale(14).add(this.position());
            this.getNavigation().moveTo(d.x, d.y, d.z, 1.6);
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType type, SpawnGroupData data, CompoundTag tag) {
        this.entityData.set(LOOK, this.random.nextInt(LOOKS));
        if (type == MobSpawnType.SPAWN_EGG) {
            Player p = level.getNearestPlayer(this, 8);
            God g = p instanceof ServerPlayer s ? Divine.of(s).god() : null;
            believe(g != null ? g : God.ALL[this.random.nextInt(God.ALL.length)]);
        }
        return super.finalizeSpawn(level, d, type, data, tag);
    }

    public void dress(int look) {
        this.entityData.set(LOOK, look);
    }

    public void home(BlockPos at, int far) {
        this.restrictTo(at, far);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putInt("God", this.entityData.get(GOD));
        t.putInt("Look", look());
        if (this.hasRestriction()) {
            t.putLong("Home", this.getRestrictCenter().asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        this.entityData.set(GOD, t.getInt("God"));
        this.entityData.set(LOOK, t.getInt("Look"));
        if (t.contains("Home")) {
            this.restrictTo(BlockPos.of(t.getLong("Home")), 26);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
