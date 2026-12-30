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
    public static final int FLYING = 1, RAGE = 2, VEIL = 4, WARD = 8, HASTE = 16, GIANT = 32;
    /** How many times bigger than a man a Titan is, at their proper size. */
    public static final float TITAN = 4.5f;
    private static final java.util.Set<UUID> GIANTS = new java.util.HashSet<>();

    public final ServerPlayer p;
    private God god;
    public float ichor = FULL;
    public int faith;
    public final int[] wait = new int[5];
    // ticks left of each state a power can leave them in
    public int rage, veil, ward, haste, revive, busy, noFall, mirror, bear, foresight, luck, dipped, deathless, fluid, guise, echo, nick, hope;
    /** The last power they used as anybody but Memory, for Memory to use again. */
    public God learned;
    public int knack;
    /** What using a power again does while it's still going on, if it does something else then. */
    private final Runnable[] second = new Runnable[5];
    /** How many blows in a row. */
    public int combo;
    /** What Atlas has borne while he was bearing it. */
    public float borne;
    private boolean giant;
    private double lastX, lastZ;
    private int flags = -1;
    private int spare;

    private Divine(ServerPlayer p) {
        this.p = p;
        CompoundTag t = store(p);
        this.god = God.named(t.getString("god"));
        this.faith = t.getInt("faith");
        this.ichor = t.contains("ichor") ? t.getFloat("ichor") : FULL;
        GIANTS.remove(p.getUUID());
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
        GIANTS.remove(p.getUUID());
        if (d != null) {
            d.save();
        }
    }

    public static void clear() {
        ALL.clear();
        GIANTS.clear();
    }

    public God god() {
        return this.god;
    }

    /** How hard their powers hit: more for every believer, up to double. */
    public double strength() {
        return (1 + Math.min(1.0, this.faith / 400.0)) * (this.rage > 0 ? 1.4 : 1) * (this.giant ? 1.35 : 1)
                // the worse things look, the more it helps
                * (this.hope > 0 ? 1.2 + 0.9 * (1 - this.p.getHealth() / this.p.getMaxHealth()) : 1);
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
        this.rage = this.veil = this.ward = this.haste = this.busy = this.mirror = this.bear = this.foresight = this.luck = this.dipped = this.deathless = this.fluid = this.guise = this.nick = this.hope = this.combo = 0;
        java.util.Arrays.fill(this.second, null);
        if (this.giant) {
            size(false);
        }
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
            this.p.displayClientMessage(g.titan() ? Component.translatable("theomachy.become.titan", g.title(), Component.keybind("key.theomachy.grow")) : Component.translatable("theomachy.become", g.title()), true);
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
        java.util.Arrays.fill(this.second, null);
        boolean strong = this.god == God.PERSES || this.god == God.KRATOS || this.god == God.ENYO || this.god == God.HERACLES || this.god == God.ARES || this.god == God.HEPHAESTUS || this.god == God.ZEUS || this.god != null && this.god.titan(), big = this.giant;
        set(Attributes.MAX_HEALTH, big ? 140 : strong ? 60 : 40, AttributeModifier.Operation.ADDITION);
        set(Attributes.ATTACK_DAMAGE, big ? 34 : strong ? 14 : 9, AttributeModifier.Operation.ADDITION);
        set(Attributes.KNOCKBACK_RESISTANCE, 0.8, AttributeModifier.Operation.ADDITION);
        set(Attributes.MOVEMENT_SPEED, big ? 1.5 : this.god == God.HERMES ? 0.9 : this.god == God.NIKE || this.god == God.PAN ? 0.6 : 0.3, AttributeModifier.Operation.MULTIPLY_BASE);
        // from up there, hands have further to reach and feet step over walls
        set(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get(), big ? 2.6 : 0, AttributeModifier.Operation.ADDITION);
        set(net.minecraftforge.common.ForgeMod.BLOCK_REACH.get(), big ? 12 : 0, AttributeModifier.Operation.ADDITION);
        set(net.minecraftforge.common.ForgeMod.ENTITY_REACH.get(), big ? 10 : 0, AttributeModifier.Operation.ADDITION);
        set(Attributes.ARMOR, 14, AttributeModifier.Operation.ADDITION);
        wings();
        if (this.p.getHealth() > this.p.getMaxHealth()) {
            this.p.setHealth(this.p.getMaxHealth());
        }
        this.flags = -1;
    }

    private void wings() {
        boolean may = this.god != null || this.p.isCreative() || this.p.isSpectator();
        float speed = this.god == null ? 0.05f : this.god == God.HERMES || this.giant ? 0.13f : this.god == God.NIKE || this.god == God.IRIS ? 0.105f : 0.085f;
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
        this.mirror = Math.max(0, this.mirror - 1);
        this.bear = Math.max(0, this.bear - 1);
        this.foresight = Math.max(0, this.foresight - 1);
        this.luck = Math.max(0, this.luck - 1);
        this.dipped = Math.max(0, this.dipped - 1);
        this.deathless = Math.max(0, this.deathless - 1);
        this.fluid = Math.max(0, this.fluid - 1);
        this.guise = Math.max(0, this.guise - 1);
        this.echo = Math.max(0, this.echo - 1);
        this.nick = Math.max(0, this.nick - 1);
        this.hope = Math.max(0, this.hope - 1);
        if (this.giant) {
            walk();
        }
        if (this.veil > 0 && --this.veil == 0) {
            this.p.setInvisible(false);
        }
        if (this.god != null) {
            this.ichor = Math.min(FULL, this.ichor + (float) (Conf.ICHOR.get() * (0.35 + Math.min(0.35, this.faith / 1200.0))));
            passive();
        }
        int f = (this.p.getAbilities().flying && this.god != null ? FLYING : 0) | (this.rage > 0 ? RAGE : 0) | (this.veil > 0 ? VEIL : 0) | (this.ward > 0 ? WARD : 0) | (this.haste > 0 ? HASTE : 0) | (this.giant ? GIANT : 0);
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
            case POSEIDON, OCEANUS, TRITON, PROTEUS -> {
                this.p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 60, 0, true, false, false));
                this.p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false, false));
                if (this.p.isInWater()) {
                    this.p.heal(2);
                }
            }
            case PERSES, ENYO, EOS, HADES, HEPHAESTUS, HESTIA, APOLLO, ARES, TYPHON, TARTARUS, HELIOS, PROMETHEUS, HYPERION -> this.p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
            case ASTRAEUS, EPIMETHEUS, ANANKE, CIRCE, THEMIS, EREBUS, MORPHEUS, CHARON, PHOBOS, FURIES, ARTEMIS, NYX, HECATE, THANATOS, OURANOS, HYPNOS, SELENE, PERSEPHONE, NEMESIS, ERIS -> this.p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
            case GAIA -> {
                if (this.p.onGround()) {
                    this.p.heal(1.5f);
                }
            }
            case PLUTUS, TYCHE -> this.p.addEffect(new MobEffectInstance(MobEffects.LUCK, 60, 1, true, false, false));
            // whoever has lasted this long lasts
            case GERAS -> this.p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, false));
            case MOMUS, PAN -> this.p.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 1, true, false, false));
            case MUSES, ARISTAEUS, HARMONIA, MNEMOSYNE, ASCLEPIUS, EROS, IRIS -> this.p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, false));
            case BOREAS -> this.p.setTicksFrozen(0);
            case KAIROS, WINDS, AEOLUS, NIKE -> this.p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, true, false, false));
            default -> {
            }
        }
        if (this.god == God.TARTARUS || this.god == God.HADES || this.god == God.HESTIA) {
            this.p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false, false));
        }
    }

    // --- a Titan's size ------------------------------------------------------------------------------------------------------

    /** Asked for by anyone, even while a player is still being made, so it mustn't make anything itself. */
    public static boolean giant(UUID who) {
        return GIANTS.contains(who);
    }

    /** How many times bigger than a man they are. */
    static double big(ServerPlayer p) {
        return giant(p.getUUID()) ? TITAN : 1;
    }

    private void size(boolean to) {
        this.giant = to;
        if (to) {
            GIANTS.add(this.p.getUUID());
        } else {
            GIANTS.remove(this.p.getUUID());
        }
        this.p.refreshDimensions();
    }

    /** As tall as a house, or back to the size of a man. */
    public void grow() {
        if (this.god == null || !this.god.titan() || this.busy > 0 || this.spare > 0 || !this.p.isAlive() || this.p.isSpectator()) {
            return;
        }
        this.spare = 24;
        net.minecraft.server.level.ServerLevel level = this.p.serverLevel();
        Vec3 at = this.p.position();
        if (!this.giant) {
            // whatever is in the way of that much shoulder has to go
            Ruin.smash(level, at.add(0, 5.2, 0), 4.8, 6, new Vec3(0, 0.6, 0), false);
            double w = 0.3 * TITAN;
            if (!level.noCollision(this.p, new net.minecraft.world.phys.AABB(at.x - w, at.y + 0.6, at.z - w, at.x + w, at.y + 1.8 * TITAN, at.z + w))) {
                this.p.displayClientMessage(Component.translatable("theomachy.noroom"), true);
                return;
            }
        }
        float had = this.p.getHealth() / this.p.getMaxHealth();
        size(!this.giant);
        apply();
        this.p.setHealth(Math.max(1, had * this.p.getMaxHealth()));
        Net.clip(this.p, this.giant ? "fury" : "bless");
        Fx.SHOCK.at(level, at, this.giant ? 22 : 9, 28, this.god.light);
        Fx.BLAST.at(level, at.add(0, 1, 0), Vec3.ZERO, this.giant ? 11 : 5, 40, 0, 0, 2);
        Fx.PILLAR.at(level, at, new Vec3(0, 40, 0), 2.6, 34, this.god.light, this.god.main, 0);
        Fx.SHAKE.at(level, at, new Vec3(60, 0, 0), this.giant ? 2.4 : 1, 30, 0, 0, 0);
        if (this.giant) {
            Fx.CRACK.at(level, at, Vec3.ZERO, 7, 140, this.god.light, 0, 0);
            Fx.RIPPLE.at(level, at, Vec3.ZERO, 12, 26, 0, 0, 9);
        }
        level.playSound(null, this.p.blockPosition(), this.giant ? Reg.ROAR.get() : Reg.QUAKE.get(), SoundSource.PLAYERS, 6, this.giant ? 0.6f : 1.4f);
        level.playSound(null, this.p.blockPosition(), Reg.BOOM.get(), SoundSource.PLAYERS, 5, 0.8f);
    }

    /** Where someone that size walks, the ground knows about it, and so does anyone under their feet. */
    private void walk() {
        Vec3 at = this.p.position(), go = new Vec3(at.x - this.lastX, 0, at.z - this.lastZ);
        this.lastX = at.x;
        this.lastZ = at.z;
        double fast = go.length();
        if (fast < 0.04 || fast > 8) {
            return;
        }
        net.minecraft.server.level.ServerLevel level = this.p.serverLevel();
        Vec3 way = go.normalize();
        if (this.p.tickCount % 2 == 0) {
            // straight through trees and houses
            for (int i = 0; i < 2; i++) {
                Ruin.smash(level, at.add(way.scale(1.4)).add(0, 3.6 + i * 3.2, 0), 2.7, 3, way, false);
            }
        }
        if (!this.p.onGround() || this.p.tickCount % 11 != 0) {
            return;
        }
        Vec3 side = new Vec3(-way.z, 0, way.x), foot = at.add(side.scale(this.p.tickCount % 22 == 0 ? 0.9 : -0.9)).add(way.scale(1.2));
        Fx.SHOCK.at(level, foot, 5.5, 14, 0xD8CCB8);
        Fx.SHAKE.at(level, foot, new Vec3(34, 0, 0), 0.55, 8, 0, 0, 0);
        level.playSound(null, foot.x, foot.y, foot.z, Reg.STEP.get(), SoundSource.PLAYERS, 3, 0.8f);
        Cast c = new Cast(this.p, this.god);
        for (LivingEntity e : c.foes(foot.add(0, 0.6, 0), 2.6)) {
            c.hurt(e, 14);
            c.shove(e, e.position().subtract(foot).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.2, 0));
        }
    }

    public SyncMsg message() {
        return new SyncMsg(this.p.getId(), this.god == null ? -1 : this.god.ordinal(), Math.max(0, this.flags), this.ichor, this.faith, this.wait.clone(), Myth.mode(this.p.serverLevel()));
    }

    // --- powers that are used twice ------------------------------------------------------------------------------------------

    /** Memory uses everyone else's powers with the same key, whichever of theirs it was. */
    private int mine(int slot) {
        return this.god == God.MNEMOSYNE ? 2 : slot;
    }

    /** Until it's done, using this power again does that instead: at once, and for nothing. */
    void again(int slot, Runnable what) {
        slot = mine(slot);
        this.second[slot] = what;
        this.wait[slot] = 6;
    }

    /** Whether it's still going on, and hasn't been begun again since. */
    boolean waiting(int slot, Runnable what) {
        return this.second[mine(slot)] == what;
    }

    /** It's over: now it has to be waited for like any other. */
    void done(int slot, Runnable what) {
        slot = mine(slot);
        if (this.second[slot] == what) {
            this.second[slot] = null;
            this.wait[slot] = Math.max(8, (int) (Powers.of(this.god)[slot].again() * Conf.WAIT.get()));
        }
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
        Runnable more = this.second[slot];
        if (more != null) {
            done(slot, more);
            this.busy = 4;
            Net.clip(this.p, w.clip());
            more.run();
            Net.to(this.p, message());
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
                if (as != God.MNEMOSYNE) {
                    this.learned = as;
                    this.knack = slot;
                }
                if (this.echo > 0 && slot != 4 && !(as == God.MNEMOSYNE && slot == 3)) {
                    Act.later(this.p.serverLevel(), this.p, 26, () -> repeat(as, slot, w));
                }
            }
        });
        Net.to(this.p, message());
    }

    /** What they did a moment ago happens again, by itself. Not if there's more of it still to come: that would be cut short. */
    private void repeat(God as, int slot, Power w) {
        if (!this.p.isAlive() || this.god != as || this.second[mine(slot)] != null) {
            return;
        }
        Vec3 at = this.p.position();
        Fx.GHOST.at(this.p.serverLevel(), at, Vec3.ZERO, 1, 30, God.MNEMOSYNE.light, 0, this.p.getId());
        Fx.MIRRORS.at(this.p.serverLevel(), at, Vec3.ZERO, 2.2, 22, God.MNEMOSYNE.light, 0, 5);
        this.p.level().playSound(null, this.p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 3, 1.4f);
        w.use().go(new Cast(this.p, as));
    }
}
