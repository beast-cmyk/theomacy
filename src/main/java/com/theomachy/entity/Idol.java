package com.theomachy.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

/** The great statue of a god in their temple: marble and gold, in the same robes they wear themselves. */
public class Idol extends Entity {
    private static final EntityDataAccessor<Integer> GOD = SynchedEntityData.defineId(Idol.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Idol.class, EntityDataSerializers.FLOAT);

    public Idol(EntityType<? extends Idol> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void set(int god, float size) {
        this.entityData.set(GOD, god);
        this.entityData.set(SIZE, size);
    }

    public int god() {
        return this.entityData.get(GOD);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(GOD, 0);
        this.entityData.define(SIZE, 3f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        set(t.getInt("God"), t.contains("Size") ? t.getFloat("Size") : 3);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("God", god());
        t.putFloat("Size", size());
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource s, float n) {
        if (!this.level().isClientSide && n > 12 && !this.isRemoved()) {
            this.playSound(SoundEvents.ANVIL_LAND, 2, 0.5f);
            this.playSound(SoundEvents.STONE_BREAK, 3, 0.6f);
            this.discard();
        }
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double s = size();
        return new AABB(getX() - s, getY(), getZ() - s, getX() + s, getY() + s * 2.6, getZ() + s);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
