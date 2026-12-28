package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Titan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Charon, Styx, the three winds and Asclepius. */
public final class PowersEleven {
    private static final int SOUL = 0x9AF0C8, MURK = 0x16241F, BLACK = 0x0E1420, STYGIAN = 0x9AB0E8, STONE = 0xD8CCB8, WIND = 0xF0FFE8, SPRING = 0xBFE8A0, SAND = 0xE0C080, AUTUMN = 0xC87A3A, HEAL = 0xD0FFC8, LEAF = 0x4A9A6A, WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersNine.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        return PowersNine.flat(v);
    }

    // --- Charon --------------------------------------------------------------------------------------------------------------

    /** His boat, going that way: whoever it meets is aboard. */
    private static void sail(Cast c, Vec3 from, Vec3 f, double far, double size, int life, double harm, boolean sink) {
        Vec3 to = c.ground(from.add(f.scale(far)).add(0, 5, 0));
        c.fx(Fx.LEAP, from, to, size, life + 12, SOUL, 0, Moves.BOAT);
        c.sound(SoundEvents.BOAT_PADDLE_WATER, from, 5, 0.5);
        c.sound(SoundEvents.SOUL_ESCAPE, from, 5, 0.5);
        List<LivingEntity> aboard = new ArrayList<>();
        c.act(life, t -> {
            Vec3 at = from.lerp(to, (double) t / (life + 12));
            if (t % 2 == 0) {
                for (LivingEntity e : c.foes(at.add(0, 1, 0), size * 1.25)) {
                    if (aboard.size() < 14 && !aboard.contains(e) && PowersNine.light(e)) {
                        aboard.add(e);
                        Minds.lose(c, e, life - t + 10);
                        c.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, e.position(), 1.6, 0.5);
                        c.spray(middle(e), UP.scale(0.1), 12, 8, 0.3, 30, SOUL);
                    } else if (!aboard.contains(e)) {
                        c.hurt(e, 6);
                        c.shove(e, f.scale(0.4));
                    }
                }
            }
            for (int i = 0; i < aboard.size(); i++) {
                LivingEntity e = aboard.get(i);
                if (!e.isAlive()) {
                    continue;
                }
                Vec3 s = new Vec3(-f.z, 0, f.x), seat = at.add(f.scale((i / 2 % 5 - 2) * size * 0.34)).add(s.scale((i % 2 - 0.5) * size * 0.42)).add(0, size * 0.34, 0), v = seat.subtract(e.position());
                if (v.length() > 7) {
                    e.teleportTo(seat.x, seat.y, seat.z);
                }
                e.setDeltaMovement(v.length() > 1.3 ? v.normalize().scale(1.3) : v);
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (e instanceof Mob m) {
                    Minds.mute(m);
                }
                if (t % 20 == 0) {
                    c.hurt(e, 4);
                }
            }
            if (t % 16 == 0) {
                c.sound(SoundEvents.BOAT_PADDLE_WATER, at, 3, 0.6);
            }
            if (t == life - 1 && sink) {
                // and that's the other side
                Vec3 g = c.ground(at.add(0, 1, 0));
                c.fx(Fx.VOID, g.add(0, 0.06, 0), size * 1.3, 40, SOUL, MURK, 0);
                c.fx(Fx.SHOCK, g, size * 4, 20, SOUL, MURK, 0);
                c.fx(Fx.BLAST, g.add(0, 1, 0), size * 1.4, 34, 1);
                c.sound(Reg.GATE.get(), g, 4, 0.8);
                c.shake(g, 1.4, 20, 50);
                for (LivingEntity e : aboard) {
                    if (e.isAlive()) {
                        c.hurt(e, harm);
                        c.shove(e, new Vec3(0, -0.8, 0));
                    }
                }
                Ruin.crater(c.level, g, size * 0.8, 0.7, 14, 0);
            }
            return true;
        });
    }

    private static void obol(Cast c, LivingEntity e) {
        c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.8, 400, 0xE0A050, SOUL, e.getId());
        c.act(400, t -> {
            if (e.isAlive()) {
                return !e.isRemoved();
            }
            if (e.isDeadOrDying()) {
                // it's paid for the crossing, and now it owes him
                Vec3 at = c.ground(e.position().add(0, 0.5, 0));
                c.fx(Fx.PILLAR, at, new Vec3(0, 14, 0), 0.8, 26, SOUL, MURK, 0);
                c.sound(SoundEvents.SOUL_ESCAPE, at, 4, 0.7);
                Ally.call(c.p, Ally.SHADE, at, 900);
                c.mend(c.p, 6);
                Divine d = Divine.of(c.p);
                d.ichor = Math.min(100, d.ichor + 6);
            }
            return false;
        });
    }

    private static void lantern(Cast c) {
        Vec3 at = c.spot(40), lamp = at.add(0, 3.4, 0);
        int life = 280;
        Divine d = Divine.of(c.p);
        c.fx(Fx.PROP, lamp, Vec3.ZERO, 1.6, life, SOUL, 0, Moves.LANTERN + Moves.HOLD);
        c.fx(Fx.SHOCK, at, 26, 26, SOUL, MURK, 1);
        c.sound(SoundEvents.LANTERN_PLACE, at, 5, 0.6);
        c.sound(SoundEvents.SOUL_ESCAPE, at, 5, 0.6);
        Set<LivingEntity> seen = new HashSet<>();
        int[] souls = { 0 };
        Runnable[] me = { null };
        boolean[] out = { false };
        me[0] = () -> {
            if (out[0]) {
                return;
            }
            out[0] = true;
            c.fx(Fx.BLAST, lamp, 3 + souls[0] * 0.2, 30, 1);
            c.fx(Fx.SHOCK, at, 18, 20, SOUL, MURK, 0);
            c.sound(Reg.BOOM.get(), at, 3, 1.4);
            // everyone it has caught, and one more for luck
            int n = 5 + souls[0] * 2;
            for (int i = 0; i < n; i++) {
                int k = i;
                c.later(i * 2, () -> {
                    List<LivingEntity> l = c.foes(at, 36);
                    Vec3 to = l.isEmpty() ? c.ground(c.about(at, 14).add(0, 6, 0)) : middle(l.get(k % l.size()));
                    LivingEntity e = l.isEmpty() ? null : l.get(k % l.size());
                    c.fx(Fx.ORB, lamp, to, 0.8, Moves.flight(lamp, to, 1.6), SOUL, 12, e == null ? 0 : e.getId());
                    c.sound(SoundEvents.SOUL_ESCAPE, lamp, 2, 1.2);
                    Moves.hurl(c, lamp, to, e, 1.6, 1.2, w -> {
                        c.fx(Fx.BLAST, w, 2, 22, 1);
                        c.hurt(w, 2.2, 17, 0.4);
                    });
                });
            }
        };
        c.act(3, t -> {
            if (t == 2) {
                d.again(3, me[0]);
            }
            return true;
        });
        c.act(life, t -> {
            if (out[0]) {
                return false;
            }
            if (t == life - 1 || t > 3 && !d.waiting(3, me[0])) {
                d.done(3, me[0]);
                me[0].run();
                return false;
            }
            for (LivingEntity e : t % 10 == 0 ? c.foes(at, 28) : List.<LivingEntity>of()) {
                seen.add(e);
                Minds.lose(c, e, 14);
            }
            for (java.util.Iterator<LivingEntity> i = seen.iterator(); i.hasNext();) {
                LivingEntity e = i.next();
                if (!e.isAlive()) {
                    i.remove();
                    if (e.isDeadOrDying()) {
                        souls[0]++;
                        c.fx(Fx.ORB, middle(e), lamp, 1, 24, SOUL, 12, 0);
                        c.sound(SoundEvents.SOUL_ESCAPE, e.position(), 3, 0.9);
                        c.mend(c.p, 4);
                    }
                    continue;
                }
                Vec3 to = at.subtract(e.position());
                if (e instanceof Mob m && !(e instanceof Titan) && to.length() < 30) {
                    // they come to the light, as moths do
                    if (to.multiply(1, 0, 1).length() > 1.8) {
                        Minds.steer(m, to, 0.15);
                    } else {
                        Minds.mute(m);
                    }
                }
            }
            if (t % 20 == 10) {
                for (LivingEntity e : c.foes(at, 6)) {
                    c.hurt(e, 7);
                    c.spray(middle(e), UP.scale(0.12), 12, 5, 0.3, 26, SOUL);
                }
            }
            return true;
        });
    }

    static final Power[] CHARON = {
        Power.of("sweep", 9, 8, 26, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(0, 1.3, 0).add(f);
            c.fx(Fx.PROP, at, f, 3.4, 13, SOUL, 0, Moves.OAR + Moves.SWING);
            c.fx(Fx.SLASH, at.add(f), f, 7.5, 14, SOUL, MURK, 0);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 3, 0.4);
            c.sound(SoundEvents.BOAT_PADDLE_WATER, at, 3, 0.6);
            for (LivingEntity e : c.foes(at.add(f.scale(3)), 5.4)) {
                c.hurt(e, 14);
                if (!e.isAlive()) {
                    continue;
                }
                // the soul goes flying. The body stays where it is, for a moment
                Vec3 from = e.position(), d = flat(from.subtract(c.p.position())), out = from.add(d.scale(7)).add(0, 1.4, 0);
                c.fx(Fx.GHOST, from.add(d.scale(1.6)), UP, 1, 30, SOUL, 0, e.getId());
                c.fx(Fx.GHOST, from.add(d.scale(3.4)), UP, 1, 40, SOUL, 0, e.getId());
                c.fx(Fx.ORB, middle(e), out, 0.9, 12, SOUL, 12, 0);
                if (PowersNine.light(e)) {
                    Minds.lose(c, e, 44);
                    Moves.root(c, e, 40);
                }
                c.later(30, () -> c.fx(Fx.ORB, out, middle(e), 0.9, 8, SOUL, 12, e.getId()));
                c.later(38, () -> {
                    if (e.isAlive()) {
                        c.fx(Fx.BLAST, middle(e), 1.8, 22, 1);
                        c.sound(SoundEvents.SOUL_ESCAPE, e.position(), 3, 1.3);
                        c.hurt(e, 17);
                    }
                });
            }
            Ruin.smash(c.level, at.add(f.scale(3.4)), 1.8, 2, f, false);
        }),
        Power.of("hurl", 16, 10, 60, c -> {
            Vec3 a = c.hand();
            List<LivingEntity> l = Moves.first(c.foes(c.aim(44), 9), 4);
            c.sound(SoundEvents.NOTE_BLOCK_BELL.value(), a, 2.4, 1.6);
            if (l.isEmpty()) {
                Vec3 to = c.spot(30);
                c.fx(Fx.PROP, a, to, 0.6, Moves.flight(a, to, 1.8), 0xE0A050, 0, Moves.COIN + Moves.SPIN);
                return;
            }
            for (LivingEntity e : l) {
                Vec3 to = middle(e);
                c.fx(Fx.PROP, a, to, 0.6, Moves.flight(a, to, 1.8), 0xE0A050, 0, Moves.COIN + Moves.SPIN);
                Moves.hurl(c, a, to, e, 1.8, 0.2, w -> {
                    if (e.isAlive()) {
                        // first the coin: what comes of the blow counts too
                        obol(c, e);
                        c.sound(SoundEvents.CHAIN_PLACE, w, 3, 1.4);
                        c.hurt(e, 12);
                    }
                });
            }
        }),
        Power.of("point", 9, 18, 260, c -> {
            Vec3 f = c.ahead();
            sail(c, c.ground(c.p.position().add(f.scale(3)).add(0, 1, 0)), f, 46, 3, 84, 58, true);
            c.fx(Fx.RIVER, c.ground(c.p.position().add(0, 1, 0)), c.ground(c.p.position().add(f.scale(52)).add(0, 5, 0)), 6, 120, MURK, SOUL, 0);
        }),
        Power.of("plant", 14, 16, 300, PowersEleven::lantern),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.85, 400, 0x0E1C18), c -> {
            Vec3 mid = c.spot(56), f = flat(mid.subtract(c.p.position())), from = c.ground(mid.subtract(f.scale(44)).add(0, 10, 0)), to = c.ground(mid.add(f.scale(44)).add(0, 10, 0)), s = new Vec3(-f.z, 0, f.x);
            double wide = 17, far = 88;
            c.sound(Reg.GATE.get(), mid, 14, 0.5);
            c.sound(Reg.CHOIR.get(), mid, 14, 0.4);
            c.sound(Reg.WAVE.get(), mid, 12, 0.5);
            c.fx(Fx.RIVER, from, to, wide, 330, MURK, SOUL, 0);
            c.fx(Fx.VOID, to.add(0, 0.1, 0), 9, 330, SOUL, MURK, 0);
            c.act(320, t -> {
                double head = Math.min(far, t * far / 26.0);
                if (t % 2 == 0) {
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide, 9, wide), c::foe)) {
                        Vec3 q = e.position().subtract(from);
                        double k = q.dot(f), w = q.dot(s);
                        if (k < -2 || k > Math.min(head, far + 6) || Math.abs(w) > wide * 0.55 || e.getY() - c.ground(e.position()).y > 4) {
                            continue;
                        }
                        if (k > far - 6) {
                            // nobody comes back from there
                            if (t % 10 == 0) {
                                c.fx(Fx.CHAINS, e.position(), Vec3.ZERO, 0.6, 20, SOUL, 0, e.getId());
                                c.hurt(e, 26);
                            }
                            e.setDeltaMovement(e.getDeltaMovement().scale(0.4));
                        } else {
                            e.setDeltaMovement(f.x * 0.42 - s.x * w * 0.02, e.horizontalCollision ? 0.4 : Math.min(0.02, e.getDeltaMovement().y), f.z * 0.42 - s.z * w * 0.02);
                        }
                        e.hurtMarked = true;
                        if (t % 20 == 0) {
                            c.hurt(e, 8);
                            Minds.lose(c, e, 24);
                        }
                    }
                }
                if (t < 30 || t % 12 == 0) {
                    double k = t < 30 ? head : c.r.nextDouble() * far;
                    Vec3 q = c.ground(from.add(f.scale(k)).add(s.scale(c.r.nextGaussian() * wide * 0.25)).add(0, 8, 0));
                    Ruin.smash(c.level, q.add(0, 2.4, 0), 5, 5, f, false);
                    Ruin.crater(c.level, q, 4, 0.3, 14, 0);
                    Ruin.topple(c.level, q, 9, 0.4, 0.8);
                }
                if (t % 46 == 30 && t < 260) {
                    // the whole fleet is out tonight
                    double w = (t / 46 % 3 - 1) * wide * 0.3;
                    sail(c, from.add(s.scale(w)), f, far - 4, 4.2, 96, 40, false);
                }
                if (t % 30 == 0) {
                    c.shake(mid, 1.2, 30, 110);
                    c.sound(SoundEvents.SOUL_ESCAPE, mid, 12, 0.5);
                }
                return true;
            });
            c.later(322, () -> {
                c.fx(Fx.BLAST, to.add(0, 3, 0), 16, 50, 1);
                c.fx(Fx.SHOCK, to, 40, 30, SOUL, MURK, 0);
                c.shake(to, 3, 36, 130);
                c.sound(Reg.BOOM.get(), to, 14, 0.5);
                c.hurt(to, 16, 70, 1.6);
                Ruin.crater(c.level, to, 10, 0.5, 40, 2);
            });
        }) };

    // --- Styx ----------------------------------------------------------------------------------------------------------------

    /** Whether this blow comes from behind, where the river didn't reach. */
    public static boolean heel(ServerPlayer p, DamageSource s) {
        Vec3 at = s.getSourcePosition();
        if (at == null) {
            return false;
        }
        Vec3 d = at.subtract(p.position()).multiply(1, 0, 1);
        return d.lengthSqr() > 0.04 && d.normalize().dot(Vec3.directionFromRotation(0, p.getYRot())) < -0.35;
    }

    /** It gave its word, and it broke it. */
    public static void forsworn(Mob by, UUID to) {
        ServerPlayer p = by.level() instanceof ServerLevel l ? l.getServer().getPlayerList().getPlayer(to) : null;
        if (p == null || p.level() != by.level() || !p.isAlive()) {
            return;
        }
        Cast c = new Cast(p, God.STYX);
        // not in the middle of its blow
        c.later(1, () -> {
            if (!by.isAlive()) {
                return;
            }
            Vec3 at = c.ground(by.position().add(0, 0.3, 0));
            c.fx(Fx.BOLT, at.add(0, 34, 0), at, 0.7, 14, STYGIAN, BLACK, 3);
            c.fx(Fx.PILLAR, at, new Vec3(0, 18, 0), 1.3, 26, STYGIAN, BLACK, 0);
            c.fx(Fx.BLAST, middle(by), 3, 28, 7);
            c.fx(Fx.SHOCK, at, 8, 16, STYGIAN, BLACK, 0);
            c.sound(Reg.THUNDER.get(), at, 4, 0.7);
            c.hurt(by, by instanceof Titan ? 60 : 52);
            c.hurt(at, 4, 10, 0.6);
        });
    }

    /** One drop, and what it does to whatever is under it. */
    private static void drop(Cast c, Vec3 at, double wide, int deep) {
        c.fx(Fx.BLAST, at, 2.4 + wide * 0.5, 26, 7);
        c.fx(Fx.SHOCK, c.ground(at), 4 + wide * 2, 14, STYGIAN, BLACK, 0);
        c.sound(SoundEvents.LAVA_EXTINGUISH, at, 3, 0.6);
        c.act(deep * 2, t -> {
            if (t % 2 == 0) {
                Vec3 q = at.add(0, -t / 2.0, 0);
                Ruin.each(c.level, q, wide, 0.9, (p, d) -> {
                    BlockState b = c.level.getBlockState(p);
                    if (!b.isAir() && !b.hasBlockEntity() && b.getDestroySpeed(c.level, p) >= 0 && Ruin.allowed(c.level)) {
                        Ruin.gone(c.level, p);
                    }
                });
                c.spray(q, UP.scale(0.12), 2, 6, wide * 0.3, 22, STYGIAN);
                if (t % 6 == 0) {
                    c.sound(SoundEvents.FIRE_EXTINGUISH, q, 1.4, 0.5);
                }
            }
            if (t % 8 == 0) {
                for (LivingEntity e : c.foes(at.add(0, -t / 4.0, 0), wide + 1.6)) {
                    c.hurt(e, 8);
                }
            }
            return true;
        });
    }

    static final Power[] STYX = {
        Power.of("hurl", 16, 9, 30, c -> {
            Vec3 a = c.hand(), to = c.aim(70);
            LivingEntity e = c.target(70, 1.8);
            c.fx(Fx.ORB, a, to, 1.5, Moves.flight(a, to, 2.2), STYGIAN, 2, e == null ? 0 : e.getId());
            c.fx(Fx.PROP, a, to, 0.5, Moves.flight(a, to, 2.2), 0x4A5A8A, 0, Moves.BOULDER + Moves.FLY);
            c.sound(SoundEvents.BUCKET_EMPTY, a, 3, 0.5);
            Moves.hurl(c, a, to, e, 2.2, 1.4, w -> {
                for (LivingEntity x : c.foes(w, 3)) {
                    c.hurt(x, 20);
                    // iron runs like water
                    if (x instanceof Mob m && !(x instanceof Titan)) {
                        for (EquipmentSlot s : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
                            if (!m.getItemBySlot(s).isEmpty()) {
                                m.setItemSlot(s, ItemStack.EMPTY);
                            }
                        }
                    }
                    c.give(x, MobEffects.WITHER, 80, 1);
                }
                drop(c, w, 1.7, 13);
            });
        }),
        Power.of("bless", 20, 18, 380, c -> {
            Vec3 at = c.p.position();
            Divine.of(c.p).dipped = 240;
            c.fx(Fx.RIVER, at, new Vec3(1, 7, 0), 1.6, 26, BLACK, STYGIAN, 34);
            c.fx(Fx.PILLAR, at, new Vec3(0, 9, 0), 1.6, 34, STYGIAN, BLACK, 0);
            c.fx(Fx.AURA, at, Vec3.ZERO, 1.8, 240, STYGIAN, BLACK, c.p.getId());
            c.fx(Fx.SHOCK, at, 9, 18, STYGIAN, BLACK, 0);
            c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, at, 4, 0.4);
            c.sound(SoundEvents.ARMOR_EQUIP_NETHERITE, at, 4, 0.6);
            c.p.displayClientMessage(Component.translatable("theomachy.heel"), true);
            c.p.clearFire();
        }),
        Power.of("point", 9, 16, 260, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 26, 24, STYGIAN, BLACK, 1);
            c.sound(SoundEvents.BELL_RESONATE, at, 5, 0.5);
            c.sound(Reg.CHAINS.get(), at, 4, 0.6);
            int life = 220;
            for (LivingEntity e : Moves.first(c.foes(at, 28), 20)) {
                c.fx(Fx.RIVER, e.position(), new Vec3(9, 0, 0), 0.7, 40, BLACK, STYGIAN, 24);
                if (e instanceof Mob m) {
                    Minds.swear(c, m, life);
                    c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.9, life, STYGIAN, BLACK, e.getId());
                    c.give(e, MobEffects.GLOWING, life, 0);
                    // it's still tempted
                    if (m.getTarget() == null) {
                        Minds.aim(m, c.p);
                    }
                } else {
                    c.give(e, MobEffects.WEAKNESS, life, 4);
                }
            }
        }),
        Power.of("whirl", 12, 18, 240, c -> {
            Vec3 at = c.p.position();
            c.sound(Reg.WAVE.get(), at, 5, 0.6);
            c.sound(SoundEvents.ELDER_GUARDIAN_CURSE, at, 3, 0.6);
            for (int i = 0; i < 9; i++) {
                // out, one after another
                int n = i;
                c.later(i * 6, () -> {
                    c.fx(Fx.RIVER, at, new Vec3(30 + n * 20, 0, 0), 1.7, 130 - n * 6, BLACK, STYGIAN, 10);
                    c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, at, 2, 0.5 + n * 0.05);
                });
            }
            c.act(130, t -> {
                if (t < 76) {
                    if (t % 6 == 0) {
                        // nobody crosses nine rivers without getting wet
                        for (LivingEntity e : c.foes(at, 22)) {
                            Vec3 d = e.position().subtract(at).multiply(1, 0, 1);
                            c.hurt(e, 5);
                            c.shove(e, flat(d).scale(d.length() < 12 ? 0.42 : 0.06));
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                        }
                    }
                } else {
                    if (t == 76) {
                        for (int i = 0; i < 9; i++) {
                            c.fx(Fx.RIVER, at, new Vec3(8, 0, 0), 2, 52, BLACK, STYGIAN, 30 + i * 20);
                        }
                        c.sound(Reg.WAVE.get(), at, 6, 0.4);
                    }
                    for (LivingEntity e : c.foes(at, 24)) {
                        c.pull(e, at, 0.16);
                    }
                }
                if (t == 126) {
                    c.fx(Fx.PILLAR, at, new Vec3(0, 24, 0), 3, 34, STYGIAN, BLACK, 0);
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 7, 40, 7);
                    c.fx(Fx.SHOCK, at, 24, 24, STYGIAN, BLACK, 0);
                    c.shake(at, 2.4, 24, 70);
                    c.sound(Reg.BOOM.get(), at, 7, 0.7);
                    c.hurt(at, 8, 44, 1.7);
                }
                return true;
            });
        }),
        Power.of("slam", 17, 60, 860, c -> c.sky(c.p.position(), 0.9, 420, 0x0A0E1A), c -> {
            Vec3 mid = c.spot(56);
            double wide = 26;
            c.sound(Reg.CHOIR.get(), mid, 14, 0.4);
            c.sound(Reg.QUAKE.get(), mid, 12, 0.4);
            c.fx(Fx.CRACK, mid, 26, 330, STYGIAN, 0, 0);
            for (int i = 0; i < 9; i++) {
                // nine times round, out of the sky
                int n = i;
                c.later(i * 9, () -> c.fx(Fx.RIVER, mid.add(0, 40 - n * 2, 0), new Vec3(60 + n * 24, -39 + n * 2, 0), 3.4, 110, BLACK, STYGIAN, 420 - n * 20));
            }
            c.act(330, t -> {
                if (t == 100) {
                    c.fx(Fx.FLOOD, mid, new Vec3(0, 3.4, 0), wide + 6, 220, BLACK, STYGIAN, 0);
                    c.sound(Reg.WAVE.get(), mid, 14, 0.4);
                    c.shake(mid, 2.4, 60, 140);
                }
                if (t % 26 == 0 && t < 300) {
                    // black water where there was never any
                    Vec3 q = c.ground(c.about(mid, wide - 4).add(0, 10, 0));
                    c.fx(Fx.PILLAR, q, new Vec3(0, 20, 0), 1.6, 34, STYGIAN, BLACK, 0);
                    c.fx(Fx.BLAST, q.add(0, 1, 0), 4, 30, 7);
                    c.hurt(q, 4.5, 28, 1);
                    c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, q, 8, 0.4);
                    drop(c, q, 2.2, 6);
                }
                if (t >= 110 && t < 300) {
                    if (t % 3 == 0) {
                        // everything under it is eaten, from the middle outward
                        double r = wide * Math.min(1, (t - 110) / 130.0);
                        Vec3 q = c.about(mid, r);
                        Ruin.crater(c.level, c.ground(q.add(0, 9, 0)), 4.6, 0.5, 60, 0);
                        Ruin.topple(c.level, c.ground(q.add(0, 9, 0)), 7, 0.6, 0.2);
                    }
                    if (t % 10 == 0) {
                        for (LivingEntity e : c.foes(mid, wide + 4)) {
                            c.hurt(e, 10);
                            c.pull(e, mid, 0.14);
                            c.shove(e, new Vec3(0, -0.3, 0));
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 3);
                        }
                    }
                }
                if (t == 310) {
                    c.fx(Fx.PILLAR, mid, new Vec3(0, 90, 0), 9, 50, STYGIAN, BLACK, 0);
                    c.fx(Fx.BLAST, mid.add(0, 3, 0), 22, 56, 7);
                    c.fx(Fx.SHOCK, mid, 56, 38, STYGIAN, BLACK, 0);
                    c.flash(mid, 0.9, 20, 140, STYGIAN);
                    c.shake(mid, 4.4, 50, 150);
                    c.sound(Reg.BOOM.get(), mid, 16, 0.4);
                    c.hurt(mid, wide, 64, 2);
                }
                return true;
            });
        }) };

    // --- the three winds -----------------------------------------------------------------------------------------------------

    /** Everything that isn't tied down goes that way. */
    private static void blow(Cast c, Vec3 at, double radius, Vec3 w, int t, double harm) {
        for (LivingEntity e : c.foes(at, radius)) {
            Vec3 v = e.getDeltaMovement();
            if (e instanceof Titan) {
                continue;
            }
            if (e instanceof Mob m) {
                // nobody walks against that
                Minds.mute(m);
            }
            e.setDeltaMovement(v.x * 0.7 + w.x, e.onGround() && t % 12 == e.getId() % 12 ? 0.3 : v.y, v.z * 0.7 + w.z);
            e.hurtMarked = true;
            if (e.horizontalCollision && t % 10 == 0) {
                // against the wall, again and again
                c.hurt(e, harm);
            }
        }
        for (Entity e : c.level.getEntities((Entity) null, new AABB(at, at).inflate(radius), x -> !(x instanceof LivingEntity) && !(x instanceof Projectile p && p.getOwner() == c.p))) {
            e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(w.scale(1.2)));
            e.hurtMarked = true;
        }
    }

    private static void kite(Cast c) {
        Divine d = Divine.of(c.p);
        List<LivingEntity> l = new ArrayList<>();
        for (LivingEntity e : c.foes(c.aim(40), 13)) {
            if (l.size() < 8 && PowersNine.light(e)) {
                l.add(e);
            }
        }
        if (l.isEmpty()) {
            c.p.displayClientMessage(Component.translatable("theomachy.nobody"), true);
            d.wait[1] = 20;
            return;
        }
        int life = 150;
        c.sound(SoundEvents.ELYTRA_FLYING, c.p.position(), 1, 1.4);
        c.sound(SoundEvents.PHANTOM_FLAP, c.p.position(), 4, 1.2);
        for (LivingEntity e : l) {
            c.fx(Fx.THREAD, c.p.position(), Vec3.ZERO, 0.05, life, WIND, e.getId(), c.p.getId());
            c.fx(Fx.BLAST, e.position(), 2, 20, 3);
            Minds.lose(c, e, life);
        }
        Runnable[] me = { null };
        boolean[] cut = { false };
        me[0] = () -> {
            cut[0] = true;
            // and down
            Vec3 to = c.spot(60);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, c.p.position(), 3, 0.6);
            for (LivingEntity e : l) {
                if (e.isAlive()) {
                    e.setDeltaMovement(to.add(c.r.nextGaussian() * 1.6, 0, c.r.nextGaussian() * 1.6).subtract(e.position()).normalize().scale(2.5));
                    e.hurtMarked = true;
                    PowersNine.tumble(c, e, 34, 1.8);
                }
            }
        };
        d.again(1, me[0]);
        c.p.displayClientMessage(Component.translatable("theomachy.throw"), true);
        c.act(life, t -> {
            if (cut[0] || !d.waiting(1, me[0])) {
                return false;
            }
            l.removeIf(e -> !e.isAlive());
            if (l.isEmpty() || !c.p.isAlive()) {
                d.done(1, me[0]);
                return false;
            }
            if (t == life - 1) {
                d.done(1, me[0]);
                me[0].run();
                return false;
            }
            Vec3 f = c.look(), at = c.eye().add(f.scale(13)).add(0, 5.5, 0), s = c.side();
            for (int i = 0; i < l.size(); i++) {
                LivingEntity e = l.get(i);
                double k = i - (l.size() - 1) / 2.0;
                Vec3 to = at.add(s.scale(k * 2.4 + Math.sin(t * 0.11 + i) * 0.9)).add(0, Math.sin(t * 0.09 + i * 2) * 1.2, 0), v = to.subtract(e.position());
                if (e.horizontalCollision && e.getDeltaMovement().length() > 0.5 && t % 6 == 0) {
                    c.hurt(e, 12);
                    c.sound(SoundEvents.PLAYER_ATTACK_STRONG, e.position(), 2, 0.7);
                    Ruin.smash(c.level, middle(e).add(v.normalize()), 1.4, 2, v.normalize());
                }
                e.setDeltaMovement(v.length() > 5 ? v.normalize().scale(1.15) : v.scale(0.23));
                e.hurtMarked = true;
                e.fallDistance = 0;
                if (e instanceof Mob m) {
                    Minds.mute(m);
                }
            }
            return true;
        });
    }

    static final Power[] WINDS = {
        Power.of("point", 9, 14, 340, c -> {
            int life = 200;
            c.sound(Reg.WAVE.get(), c.p.position(), 4, 1.5);
            c.fx(Fx.SHOCK, c.p.position(), 30, 26, WIND, SPRING, 1);
            c.act(life, t -> {
                // the wind goes where you look
                Vec3 at = c.p.position().add(c.ahead().scale(12)), w = c.ahead().scale(0.14);
                blow(c, at, 32, w, t, 9);
                if (t % 4 == 0) {
                    for (int i = 0; i < 3; i++) {
                        Vec3 q = c.about(at, 24).add(0, 1 + c.r.nextDouble() * 5, 0);
                        c.spray(q, w.scale(3.4), i == 0 ? 8 : i == 1 ? 4 : 13, 4, 0.12, 40, i == 2 ? WIND : WHITE);
                    }
                }
                if (t % 24 == 0) {
                    c.fx(Fx.SNOW, at, w.scale(4).add(0, 0.02, 0), 20, 30, WIND, SPRING, 0);
                    c.sound(SoundEvents.ELYTRA_FLYING, c.p.position(), 0.7, 1.3);
                }
                if (t % 18 == 0) {
                    Ruin.topple(c.level, c.ground(c.about(at, 20).add(0, 8, 0)), 5, 0.18, 0.8);
                }
                return c.p.isAlive();
            });
        }),
        Power.of("scoop", 11, 14, 160, PowersEleven::kite),
        Power.of("raise", 22, 18, 280, c -> {
            Vec3 at = c.spot(48);
            int life = 130;
            c.sky(at, 0.4, life, SAND);
            c.fx(Fx.SNOW, at, new Vec3(0.7, -0.24, 0.3), 16, life, SAND, 0xB08A50, 0);
            c.fx(Fx.TORNADO, at, new Vec3(0, 16, 0), 5, life, SAND, 0xB08A50, 0);
            c.sound(Reg.WAVE.get(), at, 7, 0.6);
            c.sound(SoundEvents.HUSK_AMBIENT, at, 4, 0.4);
            c.act(life, t -> {
                if (t % 5 == 0 && Ruin.allowed(c.level)) {
                    // it doesn't stop: it piles up
                    for (int i = 0; i < 26; i++) {
                        Vec3 q = c.about(at, 11 - t * 0.03);
                        BlockPos p = new BlockPos(Mth.floor(q.x), Ruin.top(c.level, q.x, q.z), Mth.floor(q.z));
                        if (Math.abs(p.getY() - at.y) < 9 && c.level.getBlockState(p).canBeReplaced() && !c.p.getBoundingBox().inflate(0.4).intersects(new AABB(p)) && !c.level.getBlockState(p.below()).isAir()) {
                            Ruin.put(c.level, p, Blocks.SAND.defaultBlockState(), 2);
                        }
                    }
                    c.sound(SoundEvents.SAND_FALL, at, 4, 0.6);
                }
                if (t % 10 == 0) {
                    for (LivingEntity e : c.foes(at, 13)) {
                        // up to the neck
                        c.hurt(e, 5);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 5);
                        c.give(e, MobEffects.BLINDNESS, 60, 0);
                        Minds.lose(c, e, 14);
                    }
                }
                if (t == life - 1) {
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 10, 44, 2);
                    c.fx(Fx.SHOCK, at, 24, 22, SAND, 0xB08A50, 0);
                    c.shake(at, 2, 20, 60);
                    c.sound(Reg.BOOM.get(), at, 5, 0.9);
                    c.hurt(at, 12, 30, 0.4);
                }
                return true;
            });
        }),
        Power.of("fan", 4, 12, 160, c -> {
            Vec3 a = c.p.position().add(0, 1, 0), b = c.aim(80);
            if (b.distanceTo(a) < 8) {
                b = a.add(c.look().scale(8));
            }
            Vec3 to = b, d = to.subtract(a), f = d.normalize();
            double far = d.length(), wide = 2.6;
            int life = 320;
            c.fx(Fx.ROAD, a, to, wide, life, WIND, SPRING, 0);
            c.sound(SoundEvents.ELYTRA_FLYING, a, 1.4, 1.5);
            c.act(life, t -> {
                for (Entity e : c.level.getEntities((Entity) null, new AABB(a, to).inflate(wide + 1), x -> !x.isSpectator() && !(x instanceof Titan) && !(x instanceof Projectile))) {
                    Vec3 q = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(a);
                    double k = q.dot(f), off = q.subtract(f.scale(k)).length();
                    if (k < -1 || k > far - 1 || off > wide + 0.4) {
                        continue;
                    }
                    boolean mine = e == c.p;
                    if (mine) {
                        if (c.p.isShiftKeyDown()) {
                            continue;
                        }
                        Divine.of(c.p).noFall = 100;
                    }
                    // along it, and back towards the middle of it
                    Vec3 in = f.scale(k).subtract(q);
                    e.setDeltaMovement(f.scale(mine ? 1.7 : 1.4).add(in.scale(0.16)));
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof LivingEntity l && c.foe(l)) {
                        if (k > far - 4) {
                            // and off the end of it
                            e.setDeltaMovement(f.scale(1.9).add(0, 0.5, 0));
                            Minds.lose(c, l, 40);
                            PowersNine.tumble(c, l, 24, 1.4);
                        } else if (l instanceof Mob m) {
                            Minds.mute(m);
                        }
                    }
                }
                if (t % 30 == 0) {
                    c.sound(SoundEvents.ELYTRA_FLYING, a, 0.5, 1.6);
                }
                return true;
            });
        }),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.6, 420, 0xA8B8A0), c -> {
            Vec3 mid = c.spot(58), f0 = flat(mid.subtract(c.p.position()));
            c.sound(Reg.CHOIR.get(), mid, 12, 1.1);
            int[] tint = { SPRING, SAND, 0x6A7484 }, bits = { 4, 14, 9 };
            for (int i = 0; i < 3; i++) {
                // one from here, one from there, and one from over there
                int n = i;
                double turn = i * 2.094;
                Vec3 f = new Vec3(f0.x * Math.cos(turn) - f0.z * Math.sin(turn), 0, f0.x * Math.sin(turn) + f0.z * Math.cos(turn)), s = new Vec3(-f.z, 0, f.x);
                c.later(i * 84, () -> {
                    int life = 80;
                    double far = 88, wide = 30;
                    Vec3 from = c.ground(mid.subtract(f.scale(44)).add(0, 12, 0));
                    c.fx(Fx.FRONT, from, f.scale(far), wide, life, tint[n], 17, 0);
                    c.sound(Reg.WAVE.get(), mid, 16, 0.5 + n * 0.15);
                    c.sound(Reg.HORN.get(), from, 12, 0.6 + n * 0.2);
                    c.act(life, t -> {
                        Vec3 at = from.add(f.scale(far * t / life));
                        if (t % 2 == 0) {
                            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(wide + 6, 18, wide + 6), c::foe)) {
                                Vec3 q = e.position().subtract(at);
                                if (Math.abs(q.dot(s)) < wide && q.dot(f) > -12 && q.dot(f) < 4 && !(e instanceof Titan)) {
                                    e.setDeltaMovement(f.scale(1.15).add(0, q.dot(f) > -3 ? 0.42 : e.getDeltaMovement().y, 0));
                                    e.hurtMarked = true;
                                    if (t % 10 == 0) {
                                        c.hurt(e, 12);
                                        Minds.lose(c, e, 40);
                                    }
                                }
                            }
                        }
                        if (t % 4 == 0) {
                            for (int k = -2; k <= 2; k++) {
                                // the roofs first, then the walls, and then the floors
                                Vec3 q = c.ground(at.add(s.scale(k * wide / 2.6 + c.r.nextGaussian() * 2)).add(0, 9, 0));
                                Ruin.smash(c.level, q.add(0, 7 - n * 2.4, 0), 4.4, 3 + n * 2, f, false);
                                Ruin.topple(c.level, q, 6, 0.35 + n * 0.15, 1.5);
                                c.spray(q.add(0, 3, 0), f.scale(1.1), bits[n], 10, 0.5, 40, n == 2 ? AUTUMN : WHITE);
                            }
                        }
                        if (t % 16 == 0) {
                            c.shake(at, 1.5, 18, 100);
                        }
                        return true;
                    });
                });
            }
            c.later(262, () -> {
                // where they meet
                c.fx(Fx.TORNADO, mid, new Vec3(0, 44, 0), 15, 90, WIND, 0xA8B8A0, 0);
                c.fx(Fx.SHOCK, mid, 56, 38, WIND, SPRING, 0);
                c.fx(Fx.BLAST, mid.add(0, 4, 0), 20, 56, 3);
                c.flash(mid, 0.8, 18, 130, WIND);
                c.shake(mid, 4, 50, 140);
                c.sound(Reg.BOOM.get(), mid, 16, 0.6);
                for (LivingEntity e : c.foes(mid, 36)) {
                    c.hurt(e, 58);
                    if (e.isAlive() && !(e instanceof Titan)) {
                        e.setDeltaMovement(flat(e.position().subtract(mid)).scale(0.8).add(0, 2.1, 0));
                        e.hurtMarked = true;
                        PowersNine.tumble(c, e, 26, 1.8);
                    }
                }
                Ruin.crater(c.level, mid, 12, 0.35, 30, 0);
                Ruin.topple(c.level, mid, 34, 0.8, 1.8);
            });
        }) };

    // --- Asclepius -----------------------------------------------------------------------------------------------------------

    /** What isn't an illness isn't his business. */
    private static void cure(Cast c, LivingEntity e, double how) {
        c.mend(e, how);
        e.clearFire();
        List<MobEffect> bad = new ArrayList<>();
        for (MobEffectInstance i : e.getActiveEffects()) {
            if (i.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                bad.add(i.getEffect());
            }
        }
        bad.forEach(e::removeEffect);
        c.fx(Fx.AURA, e.position(), Vec3.ZERO, 1, 40, HEAL, LEAF, e.getId());
    }

    /** Whoever is a friend, or never did anybody any harm. */
    private static boolean patient(Cast c, LivingEntity e) {
        return c.mine(e) || e instanceof Player || e instanceof net.minecraft.world.entity.npc.AbstractVillager || e instanceof com.theomachy.entity.Worshipper || e instanceof net.minecraft.world.entity.animal.Animal;
    }

    /** Whether someone who would have died just now doesn't. */
    public static boolean saved(LivingEntity e) {
        if (!(e.level() instanceof ServerLevel l)) {
            return false;
        }
        for (ServerPlayer p : l.players()) {
            Divine d = Divine.of(p);
            if (d.deathless <= 0 || d.god() != God.ASCLEPIUS && d.god() != God.MNEMOSYNE || p.distanceTo(e) > 48 || p.isDeadOrDying() && p != e) {
                continue;
            }
            Cast c = new Cast(p, God.ASCLEPIUS);
            if (!c.mine(e) && !(e instanceof net.minecraft.world.entity.npc.AbstractVillager) && !(e instanceof com.theomachy.entity.Worshipper)) {
                continue;
            }
            e.setHealth(Math.max(1, e.getMaxHealth() * 0.5f));
            c.fx(Fx.PILLAR, e.position(), new Vec3(0, 16, 0), 1, 26, HEAL, LEAF, 0);
            c.fx(Fx.BLAST, middle(e), 2, 24, 4);
            c.sound(SoundEvents.TOTEM_USE, e.position(), 1.6, 1.4);
            return true;
        }
        return false;
    }

    private static void rise(Cast c, Fallen.One o, int ticks) {
        Vec3 at = c.ground(o.at().add(0, 0.5, 0));
        c.fx(Fx.PILLAR, at, new Vec3(0, 20, 0), 1.1, 34, HEAL, LEAF, 0);
        c.fx(Fx.ROOTS, at, 1.4, 60, 5);
        c.sound(SoundEvents.TOTEM_USE, at, 2, 0.8);
        c.later(10, () -> {
            Mob m = Fallen.raise(c, o, ticks);
            if (m != null) {
                c.fx(Fx.AURA, at, Vec3.ZERO, 1, ticks, HEAL, LEAF, m.getId());
                c.fx(Fx.BLAST, middle(m), 1.8, 24, 4);
            }
        });
    }

    static final Power[] ASCLEPIUS = {
        Power.of("point", 9, 8, 22, c -> {
            LivingEntity e = null;
            double best = 1.0E9;
            // his snake goes to whoever is in front of him, friend or not, and knows which is which
            Vec3 o = c.eye(), f = c.look();
            for (LivingEntity x : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(34), x -> x != c.p && x.isAlive() && (c.foe(x) || patient(c, x)))) {
                Vec3 d = middle(x).subtract(o);
                double k = d.dot(f), off = d.subtract(f.scale(k)).length();
                if (k > 0 && off < 2 + k * 0.05 && off * 4 + k * 0.3 < best) {
                    best = off * 4 + k * 0.3;
                    e = x;
                }
            }
            Vec3 to = e != null ? middle(e) : c.wall(22), base = c.ground(to.subtract(flat(to.subtract(c.p.position())).scale(3.4)).add(0, 1, 0));
            c.fx(Fx.SERPENT, base, to, 0.4, 30, 0x6AB87A, HEAL, 9);
            c.sound(SoundEvents.CAT_HISS, base, 3, 0.6);
            LivingEntity x = e;
            c.later(9, () -> {
                if (x == null || !x.isAlive()) {
                    return;
                }
                if (!c.foe(x) || patient(c, x)) {
                    cure(c, x, 14);
                    c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, x.position(), 3, 1.2);
                    return;
                }
                c.hurt(x, 16);
                c.sound(SoundEvents.EVOKER_FANGS_ATTACK, x.position(), 2, 1.4);
                // the same drop that cures one of them
                c.act(81, t -> {
                    if (!x.isAlive()) {
                        return false;
                    }
                    if (t % 16 == 15) {
                        c.hurt(x, 6);
                        c.mend(c.p, 2);
                        c.fx(Fx.ORB, middle(x), middle(c.p), 0.4, 14, HEAL, 13, c.p.getId());
                    }
                    return true;
                });
            });
        }),
        Power.of("raise", 22, 16, 240, c -> {
            Vec3 at = c.p.position();
            double r = 20;
            c.fx(Fx.SHOCK, at, 34, 28, HEAL, LEAF, 1);
            c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 2.4, 40, HEAL, LEAF, 0);
            c.fx(Fx.PROP, at.add(c.ahead().scale(1.6)), new Vec3(0, 2.2, 0), 2.2, 50, HEAL, 0, Moves.STAFF + Moves.RISE);
            c.sound(Reg.CHOIR.get(), at, 5, 1.2);
            c.sound(SoundEvents.TOTEM_USE, at, 2, 1.2);
            cure(c, c.p, 24);
            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), x -> x != c.p && x.isAlive() && x.position().distanceTo(at) < r)) {
                if (e instanceof ZombieVillager z) {
                    // under all that there's still somebody
                    Villager v = z.convertTo(EntityType.VILLAGER, false);
                    if (v != null) {
                        v.setVillagerData(z.getVillagerData());
                        v.setVillagerXp(z.getVillagerXp());
                        c.fx(Fx.BLAST, middle(v), 2.2, 26, 4);
                        c.sound(SoundEvents.ZOMBIE_VILLAGER_CONVERTED, v.position(), 3, 1);
                        c.give(v, MobEffects.REGENERATION, 200, 1);
                    }
                } else if (patient(c, e)) {
                    cure(c, e, 24);
                } else if (c.foe(e) && e.getMobType() == MobType.UNDEAD) {
                    // and the cure for being dead is death
                    c.fx(Fx.PILLAR, e.position(), new Vec3(0, 12, 0), 0.7, 24, HEAL, LEAF, 0);
                    c.hurt(e, 48);
                }
            }
            Ruin.bloom(c.level, at, 12, 0.3);
        }),
        Power.of("judge", 33, 24, 460, c -> {
            Vec3 at = c.p.position();
            List<Fallen.One> l = Fallen.take(c.level, at, 48, 8);
            c.fx(Fx.SHOCK, at, 30, 30, HEAL, LEAF, 1);
            c.sound(Reg.CHOIR.get(), at, 5, 0.9);
            if (l.isEmpty()) {
                c.p.displayClientMessage(Component.translatable("theomachy.nodead"), true);
                Divine d = Divine.of(c.p);
                d.wait[2] = 30;
                d.ichor = Math.min(100, d.ichor + 24);
                return;
            }
            for (int i = 0; i < l.size(); i++) {
                Fallen.One o = l.get(i);
                c.later(i * 4, () -> rise(c, o, 1200));
            }
        }),
        Power.of("dash", 5, 12, 100, c -> {
            LivingEntity e = c.target(38, 2.6);
            if (e == null) {
                Moves.dash(c, 1.5, 7, 12, 0, q -> c.spray(q, Vec3.ZERO, 13, 4, 0.3, 20, HEAL));
                return;
            }
            Vec3 from = c.p.position(), d = flat(from.subtract(e.position())), to = c.ground(e.position().add(d.scale(1.6 + e.getBbWidth() * 0.5)).add(0, 0.6, 0));
            c.fx(Fx.GHOST, from, UP, 1, 20, HEAL, 0, c.p.getId());
            c.p.teleportTo(to.x, to.y, to.z);
            Divine.of(c.p).noFall = 60;
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, to, 2, 1.8);
            String[] said = { "eyes", "hands", "legs", "heart" };
            c.act(17, t -> {
                if (!e.isAlive()) {
                    return false;
                }
                if (t % 4 != 0 || t > 12) {
                    return true;
                }
                int k = t / 4;
                Vec3 at = e.position().add(0, e.getBbHeight() * new double[] { 0.9, 0.55, 0.2, 0.65 }[k], 0);
                c.fx(Fx.SLASH, at, flat(e.position().subtract(c.p.position())), 1.9, 7, WHITE, HEAL, new int[] { 0, 60, -20, -75 }[k]);
                c.spray(at, UP.scale(0.05), 13, 10, 0.2, 20, HEAL);
                c.sound(SoundEvents.SHEEP_SHEAR, at, 2.4, 1.6 + k * 0.1);
                c.p.displayClientMessage(Component.translatable("theomachy.cut." + said[k]), true);
                boolean titan = e instanceof Titan;
                switch (k) {
                    case 0 -> {
                        // it can't see
                        c.give(e, MobEffects.BLINDNESS, 200, 0);
                        Minds.lose(c, e, 200);
                    }
                    case 1 -> {
                        // or hold anything
                        c.give(e, MobEffects.WEAKNESS, 200, 4);
                        if (e instanceof Mob m && !titan && !m.getMainHandItem().isEmpty()) {
                            ItemStack s = m.getMainHandItem();
                            m.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                            m.spawnAtLocation(s);
                        }
                    }
                    case 2 -> {
                        // or walk
                        if (titan) {
                            c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 100, 3);
                        } else {
                            Moves.root(c, e, 160);
                        }
                    }
                    default -> {
                    }
                }
                c.hurt(e, k == 3 ? 24 : 8);
                return true;
            });
        }),
        Power.of("ascend", 50, 60, 900, c -> c.sky(c.p.position(), 0.5, 380, 0x8AE0A0), c -> {
            Vec3 mid = c.p.position();
            int life = 320;
            Divine d = Divine.of(c.p);
            d.deathless = life;
            Vec3 foot = c.ground(mid.add(c.ahead().scale(9)).add(0, 4, 0));
            c.fx(Fx.PROP, foot, new Vec3(0, 11, 0), 11, life, HEAL, 0, Moves.STAFF + Moves.RISE);
            c.fx(Fx.PILLAR, foot, new Vec3(0, 90, 0), 5, 70, HEAL, LEAF, 0);
            c.fx(Fx.SHOCK, foot, 50, 40, HEAL, LEAF, 0);
            c.fx(Fx.CRACK, foot, 12, life, HEAL, 0, 0);
            c.shake(foot, 2.4, 40, 110);
            c.sound(Reg.CHOIR.get(), mid, 14, 1);
            c.sound(Reg.QUAKE.get(), foot, 9, 0.9);
            int[] back = { 0 };
            c.act(life, t -> {
                Vec3 at = c.p.position();
                if (d.deathless <= 0) {
                    return false;
                }
                if (t % 10 == 0) {
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(40), x -> x.isAlive() && patient(c, x))) {
                        c.mend(e, 3);
                        if (t % 40 == 0) {
                            c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.8, 44, HEAL, LEAF, e.getId());
                        }
                    }
                    // whoever falls gets up again, on the other side
                    if (back[0] < 20) {
                        for (Fallen.One o : Fallen.take(c.level, at, 46, 2)) {
                            back[0]++;
                            rise(c, o, 900);
                        }
                    }
                }
                if (t % 9 == 4) {
                    List<LivingEntity> l = c.foes(at, 38);
                    l.removeIf(e -> patient(c, e));
                    if (!l.isEmpty()) {
                        LivingEntity e = l.get(c.r.nextInt(Math.min(l.size(), 8)));
                        Vec3 to = middle(e), base = c.ground(to.subtract(flat(to.subtract(foot)).scale(5)).add(0, 1, 0));
                        c.fx(Fx.SERPENT, base, to, 0.8, 34, 0x6AB87A, HEAL, 11);
                        c.sound(SoundEvents.CAT_HISS, base, 4, 0.4);
                        c.later(11, () -> {
                            c.hurt(to, 3, 28, 0.6);
                            c.fx(Fx.SHOCK, c.ground(to), 7, 14, HEAL, LEAF, 0);
                        });
                    }
                }
                if (t % 60 == 0) {
                    c.fx(Fx.SHOCK, at, 40, 40, HEAL, LEAF, 1);
                    c.sound(Reg.HEART.get(), at, 6, 0.8);
                    Ruin.bloom(c.level, at, 16, 0.12);
                }
                if (t == life - 1) {
                    c.fx(Fx.BLAST, foot.add(0, 12, 0), 14, 50, 4);
                    c.flash(foot, 1, 24, 120, HEAL);
                    c.sound(Reg.BOOM.get(), foot, 10, 1);
                    for (LivingEntity e : c.foes(at, 38)) {
                        if (!patient(c, e)) {
                            c.hurt(e, e.getMobType() == MobType.UNDEAD ? 90 : 44);
                        }
                    }
                }
                return true;
            });
        }) };

    private PowersEleven() {
    }
}
