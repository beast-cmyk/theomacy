package com.theomachy.god;

import com.theomachy.Conf;
import com.theomachy.Reg;
import com.theomachy.net.Net;
import com.theomachy.net.SyncMsg;
import com.theomachy.world.Myth;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What the server knows about a player who may be a god: which one, how much ichor they have left, how much they're believed in. */
public final class Divine {
    public static final float FULL = 100;
    private static final Map<UUID, Divine> ALL = new HashMap<>();
    private static final UUID MARK = UUID.fromString("5b0f0f5e-7d2a-4c55-9a21-3f6f2c0a7b11");
    public static final int FLYING = 1, RAGE = 2, VEIL = 4, WARD = 8, HASTE = 16;

    public final ServerPlayer p;
    private God god;
    public float ichor = FULL;
    public int faith;
    public final int[] wait = new int[5];
    // ticks left of each state a power can leave them in
    public int rage, veil, ward, haste, revive, busy, noFall;
    private int flags = -1;
    private int spare;

    private Divine(ServerPlayer p) {
        this.p = p;
        CompoundTag t = store(p);
        this.god = God.named(t.getString("god"));
        this.faith = t.getInt("faith");
        this.ichor = t.contains("ichor") ? t.getFloat("ichor") : FULL;
    }

    static CompoundTag store(ServerPlayer p) {
        CompoundTag all = p.getPersistentData(), kept = all.getCompound(Player.PERSISTED_NBT_TAG);
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, kept);
        }
        CompoundTag t = kept.getCompound("theomachy");
        if (!kept.contains("theomachy")) {
            kept.put("theomachy", t);
        }
        return t;
    }

    public static Divine of(ServerPlayer p) {
        Divine d = ALL.get(p.getUUID());
        if (d == null || d.p != p) {
            Divine old = d;
            d = new Divine(p);
            if (old != null) {
                // the same person in a new body: after dying, or coming back from the End
                d.god = old.god;
                d.faith = old.faith;
            }
            ALL.put(p.getUUID(), d);
            d.apply();
        }
        return d;
    }

    public static void forget(ServerPlayer p) {
        Divine d = ALL.remove(p.getUUID());
        if (d != null) {
            d.save();
        }
    }

    public static void clear() {
        ALL.clear();
    }

    public God god() {
        return this.god;
    }

    /** How hard their powers hit: more for every believer, up to double. */
    public double strength() {
        return (1 + Math.min(1.0, this.faith / 400.0)) * (this.rage > 0 ? 1.4 : 1);
    }

    public void save() {
        CompoundTag t = store(this.p);
        t.putString("god", this.god == null ? "" : this.god.id());
        t.putInt("faith", this.faith);
        t.putFloat("ichor", this.ichor);
    }

    /** Become someone else, or mortal again. */
    public void become(God g) {
        if (g == this.god) {
            return;
        }
        this.god = g;
        this.rage = this.veil = this.ward = this.haste = this.busy = 0;
        java.util.Arrays.fill(this.wait, 0);
        this.ichor = FULL;
        this.p.setInvisible(false);
        apply();
        save();
        if (g != null) {
            this.p.setHealth(this.p.getMaxHealth());
            Vec3 at = this.p.position();
            Net.clip(this.p, "ascend");
            Fx.PILLAR.at(this.p.serverLevel(), at, new Vec3(0, 60, 0), 1.6, 60, g.light, g.main, 0);
            Fx.SHOCK.at(this.p.serverLevel(), at, 9, 26, g.light);
            Fx.AURA.at(this.p.serverLevel(), at, Vec3.ZERO, 1.2, 70, g.light, g.main, this.p.getId());
            Fx.FLASH.at(this.p.serverLevel(), at, new Vec3(24, 0, 0), 0.5, 14, g.light, 0, 0);
            this.p.level().playSound(null, this.p.blockPosition(), Reg.ASCEND.get(), SoundSource.PLAYERS, 2.0f, 1.0f);
            this.p.displayClientMessage(Component.translatable("theomachy.become", g.title()), true);
        } else {
            this.p.level().playSound(null, this.p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.7f);
            this.p.displayClientMessage(Component.translatable("theomachy.mortal"), true);
        }
    }

    private void set(Attribute a, double v, AttributeModifier.Operation how) {
        AttributeInstance i = this.p.getAttribute(a);
        if (i == null) {
            return;
        }
        i.removeModifier(MARK);
        if (this.god != null && v != 0) {
            i.addTransientModifier(new AttributeModifier(MARK, "theomachy", v, how));
        }
    }

    /** What every god has over a mortal. */
    public void apply() {
        // somewhere else, or someone else: there's no going back to before that
        java.util.Arrays.fill(this.past, null);
        boolean strong = this.god == God.ARES || this.god == God.HEPHAESTUS || this.god == God.ZEUS;
        set(Attributes.MAX_HEALTH, strong ? 60 : 40, AttributeModifier.Operation.ADDITION);
        set(Attributes.ATTACK_DAMAGE, strong ? 14 : 9, AttributeModifier.Operation.ADDITION);
        set(Attributes.KNOCKBACK_RESISTANCE, 0.8, AttributeModifier.Operation.ADDITION);
        set(Attributes.MOVEMENT_SPEED, this.god == God.HERMES ? 0.9 : 0.3, AttributeModifier.Operation.MULTIPLY_BASE);
        set(Attributes.ARMOR, 14, AttributeModifier.Operation.ADDITION);
        wings();
        if (this.p.getHealth() > this.p.getMaxHealth()) {
            this.p.setHealth(this.p.getMaxHealth());
        }
        this.flags = -1;
    }

    private void wings() {
        boolean may = this.god != null || this.p.isCreative() || this.p.isSpectator();
        float speed = this.god == null ? 0.05f : this.god == God.HERMES ? 0.13f : 0.085f;
        if (this.p.getAbilities().mayfly != may || this.p.getAbilities().getFlyingSpeed() != speed) {
            this.p.getAbilities().mayfly = may;
            this.p.getAbilities().setFlyingSpeed(speed);
            if (!may) {
                this.p.getAbilities().flying = false;
                this.noFall = 200;
            }
            this.p.onUpdateAbilities();
        }
    }

    /** One of their blows has landed. */
    void struck(Cast c, LivingEntity e, float amount) {
        if (this.rage > 0) {
            this.p.heal(amount * 0.12f);
        }
        this.ichor = Math.min(FULL, this.ichor + 0.4f);
    }

    public void believe(int n) {
        this.faith = Math.max(0, Math.min(2000, this.faith + n));
    }

    public void tick() {
        if (this.p.tickCount % 20 == 0) {
            wings();
            save();
        }
        for (int i = 0; i < 5; i++) {
            if (this.wait[i] > 0) {
                this.wait[i]--;
            }
        }
        this.busy = Math.max(0, this.busy - 1);
        this.rage = Math.max(0, this.rage - 1);
        this.ward = Math.max(0, this.ward - 1);
        this.haste = Math.max(0, this.haste - 1);
        this.noFall = Math.max(0, this.noFall - 1);
        this.spare = Math.max(0, this.spare - 1);
        if (this.veil > 0 && --this.veil == 0) {
            this.p.setInvisible(false);
        }
        if (this.god != null) {
            this.ichor = Math.min(FULL, this.ichor + (float) (Conf.ICHOR.get() * (0.35 + Math.min(0.35, this.faith / 1200.0))));
            passive();
        }
        int f = (this.p.getAbilities().flying && this.god != null ? FLYING : 0) | (this.rage > 0 ? RAGE : 0) | (this.veil > 0 ? VEIL : 0) | (this.ward > 0 ? WARD : 0) | (this.haste > 0 ? HASTE : 0);
        if (f != this.flags) {
            this.flags = f;
            Net.around(this.p, message());
        } else if (this.p.tickCount % 5 == 0) {
            Net.to(this.p, message());
        }
    }

    // where they were, and how well, for as long as time can be turned back
    private final double[][] past = new double[128][];
    private int now;

    private void remember() {
        this.now = (this.now + 1) % this.past.length;
        this.past[this.now] = new double[] { this.p.getX(), this.p.getY(), this.p.getZ(), this.p.getHealth() };
    }

    /** Where they were this many ticks ago, or the furthest back that's known, or null. */
    double[] past(int ticks) {
        for (int i = Math.min(ticks, this.past.length - 1); i > 0; i--) {
            double[] q = this.past[Math.floorMod(this.now - i, this.past.length)];
            if (q != null) {
                return q;
            }
        }
        return null;
    }

    private void passive() {
        if (this.god == God.CHRONOS) {
            remember();
        }
        if (this.p.tickCount % 20 != 0) {
            return;
        }
        if (this.p.tickCount % 40 == 0) {
            this.p.heal(1);
            this.p.getFoodData().eat(1, 0.5f);
        }
        switch (this.god) {
            case POSEIDON -> {
                this.p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, false));
                this.p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false, false));
                if (this.p.isInWater()) {
                    this.p.heal(2);
                }
            }
            case HADES, HEPHAESTUS, HESTIA, APOLLO, ARES, TYPHON, TARTARUS, HELIOS -> this.p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
            case ARTEMIS, NYX, HECATE, THANATOS, OURANOS -> this.p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
            case GAIA -> {
                if (this.p.onGround()) {
                    this.p.heal(1.5f);
                }
            }
            case AEOLUS -> this.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, true, false, false));
            default -> {
            }
        }
        if (this.god == God.TARTARUS || this.god == God.HADES || this.god == God.HESTIA) {
            this.p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
        }
    }

    public SyncMsg message() {
        return new SyncMsg(this.p.getId(), this.god == null ? -1 : this.god.ordinal(), Math.max(0, this.flags), this.ichor, this.faith, this.wait.clone(), Myth.mode(this.p.serverLevel()));
    }

    // --- using a power ---------------------------------------------------------------------------------------------------------

    public void use(int slot) {
        if (this.god == null || slot < 0 || slot > 4 || !this.p.isAlive() || this.p.isSpectator() || this.busy > 0) {
            return;
        }
        Power w = Powers.of(this.god)[slot];
        if (this.wait[slot] > 0) {
            return;
        }
        if (this.ichor < w.cost() && !Conf.FREE.get()) {
            if (this.spare == 0) {
                this.spare = 30;
                this.p.displayClientMessage(Component.translatable("theomachy.spent"), true);
                this.p.level().playSound(null, this.p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4f, 1.6f);
            }
            return;
        }
        if (!Conf.FREE.get()) {
            this.ichor -= w.cost();
        }
        this.wait[slot] = Math.max(8, (int) (w.again() * Conf.WAIT.get()));
        this.busy = w.strike() + 3;
        God as = this.god;
        Net.clip(this.p, w.clip());
        if (w.begin() != null) {
            w.begin().go(new Cast(this.p, as));
        }
        Act.later(this.p.serverLevel(), this.p, w.strike(), () -> {
            if (this.p.isAlive() && this.god == as) {
                w.use().go(new Cast(this.p, as));
                Myth.witnessed(this.p, slot);
            }
        });
        Net.to(this.p, message());
    }
}
