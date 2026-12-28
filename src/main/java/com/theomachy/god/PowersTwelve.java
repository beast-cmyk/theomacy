package com.theomachy.god;

import com.theomachy.Reg;
import com.theomachy.entity.Titan;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Proteus, Ananke and Geras. */
public final class PowersTwelve {
    private static final int SEA = 0x2A8C88, FOAM = 0xB8FFE8, BRINE = 0x1E6A74, FATE = 0xFFDCA8, VIOLET = 0x8A5AA8, DUST = 0xEAE0C8, AGE = 0x8A8272, STONE = 0xD8CCB8, WHITE = 0xFFFFFF, FIRE = 0xFF8A2A, LEAF = 0x6AAE4A;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    private static Vec3 middle(LivingEntity e) {
        return PowersNine.middle(e);
    }

    private static Vec3 flat(Vec3 v) {
        return PowersNine.flat(v);
    }

    /** Turned this far to the side. */
    static Vec3 turned(Vec3 d, double degrees) {
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(d.x * c - d.z * s, d.y, d.x * s + d.z * c);
    }

    // --- Proteus -------------------------------------------------------------------------------------------------------------

    /** He's something else for this long. */
    private static void become(Cast c, int what, double size, int ticks) {
        c.fx(Fx.FORM, c.p.position(), Vec3.ZERO, size * Divine.big(c.p), ticks, FOAM, what, c.p.getId());
        c.spray(c.p.position().add(0, 1, 0), UP.scale(0.12), 2, 22, 0.5, 28, FOAM);
        c.spray(c.p.position().add(0, 1, 0), Vec3.ZERO, 3, 8, 0.6, 20, FOAM);
        c.sound(SoundEvents.PLAYER_SPLASH, c.p.position(), 2, 1.1);
    }

    /** In one leap on to someone, claws first. */
    private static void pounce(Cast c, LivingEntity e, Vec3 to, double harm) {
        become(c, Moves.LION, 1, 30);
        c.sound(Reg.ROAR.get(), c.p.position(), 4, 1.25);
        Divine.of(c.p).noFall = 90;
        Vec3 from = c.p.position();
        double far = Math.min(30, from.distanceTo(to));
        int air = Mth.clamp((int) (far / 1.7), 5, 17);
        c.act(air + 1, t -> {
            Vec3 goal = e != null && e.isAlive() ? e.position() : to, d = goal.subtract(c.p.position());
            if (t < air && (t < 4 || d.length() > 2.2)) {
                double left = Math.max(1, air - t);
                Vec3 v = d.scale(1 / left);
                // up at first, and then down on to them
                c.p.setDeltaMovement(v.x, v.y + (left / air - 0.45) * Math.min(0.9, far * 0.05), v.z);
                c.p.hurtMarked = true;
                c.p.fallDistance = 0;
                return true;
            }
            c.p.setDeltaMovement(0, -0.1, 0);
            c.p.hurtMarked = true;
            Vec3 at = c.p.position().add(d.length() < 5 ? d : Vec3.ZERO), f = flat(goal.subtract(from));
            c.fx(Fx.SHOCK, at, 7, 14, FOAM, SEA, 0);
            c.fx(Fx.BLAST, at.add(0, 0.6, 0), 2.6, 22, 3);
            c.shake(at, 0.9, 12, 34);
            c.sound(Reg.BOOM.get(), at, 3, 1.4);
            c.hurt(at, 3.4, harm, 0.7);
            Ruin.crater(c.level, at, 1.8, 0.4, 8, 0);
            // one, two, and the teeth
            for (int i = 0; i < 3; i++) {
                int k = i;
                c.later(3 + i * 4, () -> {
                    Vec3 q = e != null && e.isAlive() && e.position().distanceTo(at) < 6 ? middle(e) : at.add(f).add(0, 1, 0);
                    c.fx(Fx.SLASH, q, f, 2.6, 9, FOAM, SEA, k == 0 ? 55 : k == 1 ? -55 : 88);
                    c.sound(k == 2 ? SoundEvents.EVOKER_FANGS_ATTACK : SoundEvents.PLAYER_ATTACK_SWEEP, q, 2.4, k == 2 ? 0.8 : 0.9);
                    c.hurt(q, 2.6, k == 2 ? harm * 0.8 : harm * 0.45, 0.25);
                });
            }
            return false;
        });
    }

    /** Head down, through anything, wherever he looks. */
    private static void gore(Cast c, int ticks, LivingEntity after, boolean round, double harm) {
        become(c, Moves.BOAR, 1.15, ticks + 4);
        c.sound(SoundEvents.HOGLIN_ANGRY, c.p.position(), 4, 0.6);
        Divine.of(c.p).noFall = ticks + 60;
        Set<Integer> had = new HashSet<>();
        Vec3[] way = { after != null ? flat(after.position().subtract(c.p.position())) : c.ahead() };
        c.act(ticks, t -> {
            Vec3 want = after == null && round ? turned(way[0], 42) : after != null && after.isAlive() && !had.contains(after.getId()) ? flat(after.position().subtract(c.p.position())) : after != null ? way[0] : c.ahead();
            way[0] = flat(way[0].scale(0.72).add(want.scale(0.28)));
            Vec3 f = way[0], at = c.p.position();
            // up over whatever step is in front, and down with the ground behind it
            c.p.setDeltaMovement(f.x * 1.15, c.p.horizontalCollision ? 0.42 : c.p.onGround() ? -0.08 : -0.36, f.z * 1.15);
            c.p.hurtMarked = true;
            c.p.fallDistance = 0;
            Vec3 snout = at.add(f.scale(1.7)).add(0, 0.9, 0);
            for (LivingEntity e : c.foes(snout, 2.2)) {
                if (had.add(e.getId())) {
                    c.fx(Fx.SLASH, middle(e), f, 2.4, 9, FOAM, SEA, 80);
                    c.sound(SoundEvents.HOGLIN_ATTACK, e.position(), 3, 0.7);
                    c.hurt(e, harm);
                    // over his shoulder
                    if (PowersNine.light(e)) {
                        c.shove(e, new Vec3(-f.x * 0.5 + c.r.nextGaussian() * 0.2, 1.05, -f.z * 0.5 + c.r.nextGaussian() * 0.2));
                        PowersNine.tumble(c, e, harm * 0.7, 1);
                    }
                }
            }
            if (t % 2 == 0) {
                Ruin.smash(c.level, snout.add(0, 0.4, 0), 2.1, 6, f, false);
            }
            if (t % 3 == 0 && c.p.onGround()) {
                Vec3 g = c.ground(at);
                Ruin.crater(c.level, g.add(0, 0.2, 0), 1.3, 0.35, 5, 0);
                c.fx(Fx.DEBRIS, g, new Vec3(-f.x * 0.2, 0.3, -f.z * 0.2), 0.3, 30, 0, 6, net.minecraft.world.level.block.Block.getId(Ruin.under(c.level, g)));
                c.shake(g, 0.4, 6, 24);
                c.sound(SoundEvents.HOGLIN_STEP, g, 3, 0.6);
            }
            return true;
        });
    }

    /** What each kind of creature can do that he couldn't before. */
    private static void trick(Cast c, EntityType<?> k) {
        Vec3 at = c.p.position(), f = c.look(), mouth = c.eye().add(f);
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(k).getPath();
        switch (id) {
            case "creeper" -> {
                c.sound(SoundEvents.CREEPER_PRIMED, at, 3, 1);
                c.act(22, t -> {
                    if (t < 21) {
                        return true;
                    }
                    Vec3 q = c.p.position().add(0, 0.8, 0);
                    c.fx(Fx.BLAST, q, 9, 40, 0);
                    c.fx(Fx.SHOCK, q, 20, 22, FOAM, SEA, 0);
                    c.flash(q, 0.6, 10, 30, 0xE8FFE0);
                    c.shake(q, 2.2, 20, 60);
                    c.sound(Reg.BOOM.get(), q, 8, 0.9);
                    c.hurt(q, 9, 62, 1.6);
                    Ruin.crater(c.level, c.ground(q), 5.5, 0.7, 24, 1);
                    return false;
                });
            }
            case "enderman", "endermite", "shulker" -> {
                LivingEntity e = c.target(60, 3);
                Vec3 to = e != null ? c.ground(e.position().subtract(flat(e.getLookAngle()).scale(1.8)).add(0, 1, 0)) : c.spot(60);
                c.spray(at.add(0, 1, 0), Vec3.ZERO, 13, 40, 0.8, 30, 0xC84AFF);
                c.sound(SoundEvents.ENDERMAN_TELEPORT, at, 2, 1);
                c.p.teleportTo(to.x, to.y, to.z);
                c.p.fallDistance = 0;
                c.sound(SoundEvents.ENDERMAN_TELEPORT, to, 2, 0.8);
                c.spray(to.add(0, 1, 0), Vec3.ZERO, 13, 40, 0.8, 30, 0xC84AFF);
                c.fx(Fx.BLAST, to.add(0, 1, 0), 3, 20, 7);
                c.hurt(to, 4, 30, 0.8);
            }
            case "blaze", "ghast", "magma_cube", "strider" -> {
                for (int i = 0; i < 5; i++) {
                    c.later(i * 4, () -> {
                        Vec3 a = c.hand(), to = c.aim(60);
                        LivingEntity e = c.target(60, 2.4);
                        c.fx(Fx.ORB, a, to, 1.3, Moves.flight(a, to, 1.9), FIRE, 1, e == null ? 0 : e.getId());
                        c.sound(SoundEvents.BLAZE_SHOOT, a, 2.4, 0.9);
                        Moves.hurl(c, a, to, e, 1.9, 1.2, w -> {
                            c.fx(Fx.BLAST, w, 3, 26, 0);
                            c.hurt(w, 3, 16, 0.6);
                            Ruin.burn(c.level, w, 2.5, 0.3, false);
                        });
                    });
                }
            }
            case "skeleton", "stray", "pillager", "piglin" -> {
                for (int i = 0; i < 9; i++) {
                    int j = i;
                    c.later(i, () -> {
                        Vec3 a = c.hand(), to = a.add(turned(c.look(), (j % 9 - 4) * 4).scale(46));
                        LivingEntity e = c.target(46, 7);
                        Vec3 b = e != null ? middle(e) : to;
                        c.fx(Fx.PROP, a, b, 0.9, Moves.flight(a, b, 2.6), FOAM, 0, Moves.ARROW + Moves.FLY);
                        c.sound(SoundEvents.ARROW_SHOOT, a, 1.6, 1.1);
                        Moves.hurl(c, a, b, e, 2.6, 0.8, w -> c.hurt(w, 1.4, 11, 0.4));
                    });
                }
            }
            case "spider", "cave_spider", "silverfish" -> {
                Vec3 to = c.spot(34);
                c.fx(Fx.ORB, mouth, to, 1.2, Moves.flight(mouth, to, 1.7), WHITE, 11, 0);
                c.sound(SoundEvents.SPIDER_HURT, at, 3, 0.7);
                Moves.hurl(c, mouth, to, null, 1.7, 1.5, w -> {
                    c.fx(Fx.SEAL, c.ground(w).add(0, 0.15, 0), 6, 120, WHITE, FOAM, 1);
                    for (LivingEntity e : c.foes(w, 6)) {
                        Moves.root(c, e, 110);
                        c.give(e, MobEffects.POISON, 200, 2);
                        c.hurt(e, 14);
                    }
                });
            }
            case "warden" -> {
                Vec3 to = c.wall(34);
                c.sound(SoundEvents.WARDEN_SONIC_BOOM, at, 5, 0.9);
                c.fx(Fx.SONIC, mouth, f.scale(34), 4, 18, 0x6AE0E8, SEA, 0);
                c.shake(at, 1.6, 16, 50);
                PowersNine.line(c, mouth, f, mouth.distanceTo(to) + 2, 2.6, 58);
                Ruin.smash(c.level, to, 3.4, 12, f);
            }
            case "iron_golem", "ravager", "polar_bear", "hoglin", "zoglin", "panda" -> {
                c.p.setDeltaMovement(flat(f).scale(1.1).add(0, 0.2, 0));
                c.p.hurtMarked = true;
                c.sound(SoundEvents.IRON_GOLEM_ATTACK, at, 3, 0.7);
                c.later(5, () -> {
                    Vec3 q = c.p.position().add(flat(f).scale(2.4));
                    c.fx(Fx.SHOCK, c.ground(q), 11, 18, FOAM, SEA, 0);
                    c.fx(Fx.RIPPLE, c.ground(q), 9, 20, 7);
                    c.shake(q, 1.5, 16, 40);
                    c.sound(Reg.BOOM.get(), q, 4, 1.1);
                    for (LivingEntity e : c.foes(q, 5)) {
                        c.hurt(e, 38);
                        c.shove(e, new Vec3(0, 1.25, 0));
                    }
                    Ruin.crater(c.level, c.ground(q), 2.6, 0.4, 12, 0);
                });
            }
            case "guardian", "elder_guardian", "squid", "glow_squid" -> Moves.stream(c, 40, 50, 0.8, 9, end -> c.fx(Fx.BLAST, end, 1.8, 14, 3));
            case "wither", "wither_skeleton", "phantom", "vex" -> {
                for (int i = 0; i < 3; i++) {
                    c.later(i * 5, () -> {
                        Vec3 a = c.hand(), to = c.aim(60);
                        LivingEntity e = c.target(60, 2.6);
                        c.fx(Fx.ORB, a, to, 1.6, Moves.flight(a, to, 1.5), 0x3A3048, 12, e == null ? 0 : e.getId());
                        c.sound(SoundEvents.WITHER_SHOOT, a, 2, 1);
                        Moves.hurl(c, a, to, e, 1.5, 1.4, w -> {
                            c.fx(Fx.BLAST, w, 3.6, 28, 7);
                            for (LivingEntity o : c.foes(w, 3.6)) {
                                c.hurt(o, 20);
                                c.give(o, MobEffects.WITHER, 160, 2);
                            }
                            Ruin.crater(c.level, w, 1.8, 0.8, 12, 0);
                        });
                    });
                }
            }
            case "evoker", "vindicator", "witch", "illusioner" -> {
                Vec3 q = c.ground(at.add(flat(f).scale(2)));
                c.fx(Fx.SPIKES, q, flat(f).scale(22), 2.2, 46, FOAM, SEA, 0);
                c.sound(SoundEvents.EVOKER_FANGS_ATTACK, q, 4, 0.8);
                c.act(11, t -> {
                    Vec3 w = c.ground(q.add(flat(f).scale(t * 2.0)).add(0, 3, 0));
                    for (LivingEntity e : c.foes(w, 2.4)) {
                        c.hurt(e, 24);
                        c.shove(e, new Vec3(0, 0.5, 0));
                    }
                    return true;
                });
            }
            case "zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "wolf", "fox", "ocelot", "cat" -> {
                LivingEntity e = c.target(9, 3);
                c.sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, at, 2, 0.8);
                Vec3 q = e != null ? middle(e) : at.add(flat(f).scale(2)).add(0, 1, 0);
                c.fx(Fx.SLASH, q, flat(f), 3, 10, FOAM, SEA, 88);
                c.hurt(q, 3, 36, 0.5);
                if (e != null) {
                    c.mend(c.p, 14);
                    c.spray(q, UP.scale(0.1), 5, 14, 0.3, 26, 0x9A1A1A);
                }
            }
            case "chicken", "bee", "bat", "parrot", "allay" -> {
                // not much of a fighter, but it can get out of the way
                c.p.setDeltaMovement(f.scale(1.8).add(0, 0.6, 0));
                c.p.hurtMarked = true;
                Divine.of(c.p).noFall = 160;
                c.sound(SoundEvents.CHICKEN_HURT, at, 3, 0.8);
                c.spray(at.add(0, 1, 0), UP.scale(0.2), 6, 24, 0.6, 50, WHITE);
                c.hurt(at, 6, 18, 1.4);
            }
            default -> {
                // everything else has hooves, or something as good
                Vec3 q = at.add(flat(f).scale(1.8)).add(0, 1, 0);
                c.sound(SoundEvents.HORSE_GALLOP, at, 3, 0.8);
                c.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, at, 3, 0.7);
                c.fx(Fx.SLASH, q, flat(f), 3, 10, FOAM, SEA, 60);
                for (LivingEntity e : c.foes(q, 3.4)) {
                    c.hurt(e, 28);
                    if (PowersNine.light(e)) {
                        c.shove(e, flat(f).scale(2.3).add(0, 0.55, 0));
                        PowersNine.tumble(c, e, 20, 1.4);
                    }
                }
                Ruin.smash(c.level, q, 2, 4, flat(f), false);
            }
        }
    }

    private static final EntityType<?>[] ANY = { EntityType.WOLF, EntityType.CREEPER, EntityType.POLAR_BEAR, EntityType.ENDERMAN, EntityType.BLAZE, EntityType.IRON_GOLEM, EntityType.SPIDER, EntityType.WARDEN };

    private static void likeness(Cast c) {
        LivingEntity e = c.target(48, 2.6);
        EntityType<?> k = e == null || e instanceof Player ? ANY[c.r.nextInt(ANY.length)] : e.getType();
        Divine d = Divine.of(c.p);
        int life = 400;
        become(c, Moves.KIND + BuiltInRegistries.ENTITY_TYPE.getId(k), 1, life);
        if (e != null) {
            c.fx(Fx.BEAM, middle(e), c.p.position().add(0, 1, 0), 0.4, 10, FOAM, SEA, 0);
        }
        c.p.displayClientMessage(Component.translatable("theomachy.likeness", k.getDescription()), true);
        // to them he's one of their own
        d.guise = life;
        Runnable[] me = { null };
        long[] end = { c.level.getGameTime() + life };
        me[0] = () -> {
            Cast n = new Cast(c.p, c.god);
            trick(n, k);
            if (c.level.getGameTime() < end[0] - 30) {
                // and again, once he's got his breath back
                d.again(3, me[0]);
                d.wait[c.god == d.god() ? 3 : 2] = 26;
            }
        };
        c.later(1, () -> d.again(3, me[0]));
        c.act(life + 1, t -> {
            if (t < life && c.p.isAlive() && d.god() != null) {
                if (t % 4 == 0) {
                    // whoever was after him can't think where he went
                    for (Mob m : c.level.getEntitiesOfClass(Mob.class, new AABB(c.p.position(), c.p.position()).inflate(40), o -> o.getTarget() == c.p)) {
                        Minds.lose(c, m, 6);
                    }
                }
                return true;
            }
            d.done(3, me[0]);
            d.guise = 0;
            return false;
        });
    }

    static final Power[] PROTEUS = {
        Power.of("shift", 8, 9, 30, c -> {
            LivingEntity e = c.target(32, 3);
            pounce(c, e, e != null ? e.position() : c.spot(24), 17);
        }),
        Power.of("shift", 8, 14, 90, c -> gore(c, 54, null, false, 22)),
        Power.of("shift", 8, 16, 240, c -> {
            int life = 130;
            Divine d = Divine.of(c.p);
            d.fluid = life;
            become(c, Moves.WATER, 1, life);
            c.sound(SoundEvents.BUCKET_EMPTY, c.p.position(), 3, 0.7);
            c.give(c.p, MobEffects.MOVEMENT_SPEED, life, 3);
            c.p.clearFire();
            List<LivingEntity> in = new ArrayList<>();
            c.act(life, t -> {
                Vec3 at = c.p.position(), v = c.p.getDeltaMovement();
                in.removeIf(e -> !e.isAlive() || e.position().distanceTo(at) > 7);
                for (LivingEntity e : c.foes(at.add(0, 0.8, 0), 2.6)) {
                    if (!in.contains(e) && in.size() < 10) {
                        in.add(e);
                        c.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, e.position(), 2, 1);
                        c.spray(middle(e), UP.scale(0.12), 2, 16, 0.4, 26, FOAM);
                        c.hurt(e, 9);
                    }
                }
                for (LivingEntity e : in) {
                    // whoever he's washed over goes along with him, head under
                    if (PowersNine.light(e)) {
                        double a = t * 0.3 + e.getId();
                        Vec3 to = at.add(Math.cos(a) * 1.6, 0.5 + 0.3 * Math.sin(a * 0.7), Math.sin(a) * 1.6).subtract(e.position());
                        e.setDeltaMovement(to.scale(0.34).add(v.x * 0.6, 0, v.z * 0.6));
                        e.hurtMarked = true;
                        e.fallDistance = 0;
                    }
                    if (t % 10 == 0) {
                        c.hurt(e, 6);
                    }
                }
                if (t % 4 == 0) {
                    c.spray(at.add(0, 0.6, 0), Vec3.ZERO, 2, 8, 0.5, 20, FOAM);
                    Ruin.rain(c.level, at, 3);
                }
                if (t % 22 == 0) {
                    c.sound(SoundEvents.PLAYER_SWIM, at, 2, 0.8);
                }
                if (t == life - 1 || d.fluid <= 1) {
                    c.fx(Fx.SHOCK, at, 9, 16, FOAM, SEA, 0);
                    c.fx(Fx.BLAST, at.add(0, 1, 0), 3.4, 24, 3);
                    c.sound(Reg.WAVE.get(), at, 3, 1.4);
                    c.hurt(at, 5, 20, 1.5);
                    return false;
                }
                return true;
            });
        }),
        Power.of("shift", 8, 14, 460, PowersTwelve::likeness),
        Power.of("fury", 19, 60, 860, c -> c.sky(c.p.position(), 0.6, 330, 0x0E3A3C), c -> {
            // you have to hold on to him until he's himself again. Nobody ever has
            Divine d = Divine.of(c.p);
            d.fluid = 320;
            d.noFall = 400;
            Vec3 home = c.p.position();
            c.sound(Reg.CHOIR.get(), c.p.position(), 8, 0.7);
            c.sound(Reg.WAVE.get(), c.p.position(), 8, 0.7);
            c.act(306, t -> {
                Vec3 at = c.p.position();
                List<LivingEntity> l = c.foes(home, 34);
                LivingEntity e = l.isEmpty() ? null : l.get(c.r.nextInt(Math.min(4, l.size())));
                switch (t) {
                    case 0, 130 -> pounce(c, e, e != null ? e.position() : c.ground(home.add(turned(c.ahead(), t).scale(9)).add(0, 5, 0)), 30);
                    case 36, 166 -> gore(c, 30, e, true, 34);
                    case 72, 202 -> {
                        // a snake as thick as a tower
                        become(c, Moves.SNAKE, 1, 34);
                        for (int i = 0; i < 5; i++) {
                            int k = i;
                            c.later(i * 3, () -> {
                                List<LivingEntity> m = c.foes(c.p.position(), 30);
                                Vec3 to = m.isEmpty() ? c.ground(c.about(at, 14).add(0, 6, 0)) : m.get(k % m.size()).position(), base = c.ground(to.add(turned(new Vec3(5, 0, 0), k * 72)).add(0, 3, 0));
                                c.fx(Fx.SERPENT, base, to.add(0, 0.6, 0), 1.1, 34, SEA, FOAM, 12);
                                c.sound(SoundEvents.RAVAGER_ROAR, base, 3, 1.4);
                                c.later(12, () -> {
                                    c.fx(Fx.SHOCK, to, 7, 14, FOAM, SEA, 0);
                                    c.hurt(to, 4, 34, 0.8);
                                    Ruin.crater(c.level, to, 2.4, 0.5, 14, 0);
                                });
                            });
                        }
                    }
                    case 100, 230 -> {
                        // fire: he burns, and so does everyone who's holding him
                        become(c, Moves.BLAZE, 1, 28);
                        c.fx(Fx.PILLAR, at, new Vec3(0, 26, 0), 4.5, 30, FIRE, 0xFF4A1A, 1);
                        c.fx(Fx.VORTEX, at, new Vec3(0, 10, 0), 9, 30, FIRE, 0xFF4A1A, 2);
                        c.sound(SoundEvents.FIRECHARGE_USE, at, 6, 0.5);
                        c.act(26, u -> {
                            if (u % 5 == 0) {
                                for (LivingEntity o : c.foes(c.p.position(), 11)) {
                                    c.hurt(o, 9);
                                    o.setSecondsOnFire(6);
                                }
                                Ruin.burn(c.level, c.p.position(), 9, 0.10, false);
                            }
                            return true;
                        });
                    }
                    case 258 -> {
                        // and a tree, with its roots under everybody
                        become(c, Moves.TREE, 1.3, 46);
                        c.fx(Fx.ROOTS, c.ground(at), Vec3.ZERO, 17, 80, LEAF, 0x5B4326, 26);
                        c.sound(SoundEvents.ROOTED_DIRT_BREAK, at, 6, 0.4);
                        c.shake(at, 1.4, 40, 50);
                        Ruin.quake(c.level, c.ground(at), 15, 7);
                        for (LivingEntity o : c.foes(at, 18)) {
                            c.hurt(o, 24);
                            Moves.root(c, o, 44);
                        }
                    }
                    case 304 -> {
                        // and then the sea he came out of
                        Vec3 g = c.ground(at);
                        c.fx(Fx.FLOOD, g, new Vec3(0, 3, 0), 26, 90, BRINE, FOAM, 0);
                        for (int i = 0; i < 8; i++) {
                            Vec3 f = turned(new Vec3(1, 0, 0), i * 45);
                            c.fx(Fx.WAVE, g.add(f.scale(3)), f.scale(26), 13, 34, BRINE, FOAM, 60);
                        }
                        c.fx(Fx.PILLAR, g, new Vec3(0, 50, 0), 5, 40, FOAM, SEA, 0);
                        c.fx(Fx.BLAST, g.add(0, 2, 0), 12, 46, 3);
                        c.fx(Fx.RIPPLE, g, 30, 38, 18);
                        c.flash(g, 0.6, 14, 60, FOAM);
                        c.shake(g, 3, 40, 110);
                        c.sound(Reg.WAVE.get(), g, 14, 0.6);
                        c.sound(Reg.BOOM.get(), g, 14, 0.6);
                        for (LivingEntity o : c.foes(g, 26)) {
                            c.hurt(o, 78);
                            c.shove(o, flat(o.position().subtract(g)).scale(1.9).add(0, 0.7, 0));
                        }
                        Ruin.crater(c.level, g, 8, 0.4, 26, 0);
                        Ruin.topple(c.level, g, 24, 0.7, 1.4);
                    }
                    default -> {
                    }
                }
                return true;
            });
        }) };

    // --- Ananke --------------------------------------------------------------------------------------------------------------

    /** Whoever is nearest to where they look, whatever stands between. */
    private static LivingEntity through(Cast c, double range) {
        Vec3 e = c.eye(), d = c.look();
        LivingEntity best = null;
        double least = 0.30;
        for (LivingEntity o : c.foes(e, range)) {
            Vec3 q = middle(o).subtract(e);
            double off = 1 - q.normalize().dot(d) + q.length() * 0.0008;
            if (off < least * least * 0.5 && (best == null || off < best(best, e, d))) {
                best = o;
            }
        }
        return best;
    }

    private static double best(LivingEntity o, Vec3 e, Vec3 d) {
        Vec3 q = middle(o).subtract(e);
        return 1 - q.normalize().dot(d) + q.length() * 0.0008;
    }

    /** These two seconds, over and over. */
    private static void over(Cast c, LivingEntity e) {
        int long_ = 40, times = 4;
        List<Vec3> path = new ArrayList<>();
        float[] had = { e.getHealth(), 0 };
        boolean still = !(e instanceof Titan);
        c.fx(Fx.SEAL, e.position().add(0, 0.15, 0), 1.6 + e.getBbWidth(), long_ * (times + 1), FATE, VIOLET, 0);
        c.act(long_ * (times + 1), t -> {
            if (!e.isAlive()) {
                return false;
            }
            if (t < long_) {
                path.add(e.position());
                if (e.getHealth() < had[0]) {
                    had[1] += had[0] - e.getHealth();
                }
                had[0] = e.getHealth();
                return true;
            }
            int k = t % long_;
            Vec3 q = path.get(Math.min(k, path.size() - 1));
            if (k == 0) {
                c.fx(Fx.GHOST, e.position(), Vec3.ZERO, 1, 26, FATE, 0, e.getId());
                c.sound(SoundEvents.UI_BUTTON_CLICK.value(), q, 3, 0.6);
                c.sound(SoundEvents.AMETHYST_BLOCK_CHIME, q, 3, 0.5);
                c.fx(Fx.THREAD, middle(e), q.add(0, 1, 0), 0.05, 12, FATE, 0, 0);
            }
            if (still) {
                e.teleportTo(q.x, q.y, q.z);
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
            if (e instanceof Mob m) {
                Minds.mute(m);
            }
            if (k == long_ / 2) {
                // it wasn't enough to go through it once
                double n = Mth.clamp(had[1], 10, e instanceof Titan ? 40 : 60) / Math.max(0.5, c.might);
                c.fx(Fx.BLAST, middle(e), 1.8, 18, 4);
                c.hurt(e, n);
            }
            return true;
        });
    }

    static final Power[] ANANKE = {
        // the wound comes first. What made it comes after, and goes back to her hand
        Power.of("grip", 7, 8, 24, c -> {
            LivingEntity e = through(c, 64);
            Vec3 at = e != null ? middle(e) : c.wall(50), h = c.hand();
            c.fx(Fx.BLAST, at, 2.4, 20, 4);
            c.fx(Fx.SLASH, at, c.look(), 2.2, 8, FATE, VIOLET, 88);
            c.sound(SoundEvents.TRIDENT_HIT, at, 3, 0.7);
            c.sound(SoundEvents.AMETHYST_BLOCK_BREAK, at, 3, 0.6);
            if (e != null) {
                c.hurt(e, 24);
                c.shove(e, c.look().scale(-0.4));
            } else {
                Ruin.smash(c.level, at, 1.8, 6, c.look().scale(-1), false);
            }
            c.later(5, () -> {
                int fly = Moves.flight(at, h, 3.2);
                c.fx(Fx.PROP, at, c.hand(), 1.5, fly, FATE, 0, Moves.BOBBIN + Moves.FLY);
                c.fx(Fx.BEAM, at, c.hand(), 0.2, fly + 6, FATE, VIOLET, 0);
                // anyone in the way on its way back never had a chance either
                Vec3 d = h.subtract(at);
                Set<LivingEntity> had = new HashSet<>();
                for (double s = 2; s < d.length() - 1; s += 1.4) {
                    had.addAll(c.foes(at.add(d.normalize().scale(s)), 1.2));
                }
                had.remove(e);
                had.forEach(o -> c.hurt(o, 13));
                c.later(fly, () -> c.sound(SoundEvents.TRIDENT_RETURN, c.p.position(), 2, 1.2));
            });
        }),
        Power.of("point", 9, 16, 260, c -> {
            double wide = 11;
            int life = 260;
            Vec3 o = c.spot(44), out = o.subtract(c.p.position()).multiply(1, 0, 1);
            // she isn't in it herself
            Vec3 at = out.length() < wide + 2.8 ? c.ground(c.p.position().add((out.lengthSqr() < 1 ? c.ahead() : out.normalize()).scale(wide + 2.8)).add(0, 5, 0)) : o;
            c.fx(Fx.HOOP, at, new Vec3(0, 9, 0), wide, life, FATE, VIOLET, 0);
            c.fx(Fx.SHOCK, at, wide, 18, FATE, VIOLET, 1);
            c.sound(Reg.GATE.get(), at, 4, 1.3);
            Set<LivingEntity> in = new HashSet<>();
            c.act(life, t -> {
                if (t % 2 == 0) {
                    for (LivingEntity e : c.foes(at, wide + 6)) {
                        if (!(e instanceof Titan) && Math.abs(e.getY() - at.y) < 9 && e.position().subtract(at).multiply(1, 0, 1).length() < (t < 4 ? wide + 5 : wide - 0.4)) {
                            in.add(e);
                        }
                    }
                }
                in.removeIf(e -> !e.isAlive());
                for (LivingEntity e : in) {
                    Vec3 d = e.position().subtract(at).multiply(1, 0, 1);
                    if (d.length() <= wide && e.getY() < at.y + 10) {
                        continue;
                    }
                    // out on this side is in on the other
                    Vec3 v = e.getDeltaMovement(), n = d.lengthSqr() < 1 ? new Vec3(1, 0, 0) : d.normalize(), to = c.ground(at.subtract(n.scale(wide - 1.2)).add(0, Mth.clamp(e.getY() - at.y, 0, 6) + 0.5, 0));
                    c.spray(middle(e), Vec3.ZERO, 13, 14, 0.4, 24, FATE);
                    c.fx(Fx.GHOST, e.position(), Vec3.ZERO, 1, 16, FATE, 0, e.getId());
                    e.teleportTo(to.x, to.y, to.z);
                    e.setDeltaMovement(v.x, Math.min(v.y, 0.1), v.z);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    c.sound(SoundEvents.ENDERMAN_TELEPORT, to, 1.6, 0.6);
                    c.spray(to.add(0, 1, 0), Vec3.ZERO, 13, 14, 0.4, 24, FATE);
                    c.hurt(e, 9);
                }
                if (t % 40 == 20) {
                    // and it gets them down
                    in.forEach(e -> c.give(e, MobEffects.WEAKNESS, 60, 1));
                }
                return true;
            });
        }),
        Power.of("cast", 19, 14, 140, c -> {
            List<LivingEntity> l = Moves.first(c.foes(c.aim(44), 9), 6);
            Vec3 at = l.isEmpty() ? c.spot(40) : c.ground(l.get(0).position().add(turned(flat(l.get(0).position().subtract(c.p.position())), c.r.nextBoolean() ? 65 : -65).scale(8)).add(0, 4, 0));
            int when = 90;
            c.fx(Fx.SEAL, at.add(0, 0.15, 0), 5, when + 16, FATE, VIOLET, 1);
            c.sound(SoundEvents.BELL_BLOCK, at, 4, 0.5);
            c.p.displayClientMessage(Component.translatable("theomachy.fated"), true);
            for (int i = 0; i < l.size(); i++) {
                LivingEntity e = l.get(i);
                Vec3 there = at.add(turned(new Vec3(i == 0 ? 0 : 1.7, 0, 0), i * 72));
                // this is where they'll be. You can already see them there
                for (int k = 0; k < when; k += 22) {
                    c.later(k, () -> {
                        if (e.isAlive()) {
                            c.fx(Fx.GHOST, there, Vec3.ZERO, 1, 34, FATE, 0, e.getId());
                        }
                    });
                }
                c.fx(Fx.THREAD, middle(e), there.add(0, 1, 0), 0.05, when, FATE, 0, e.getId());
                c.later(when - 2, () -> {
                    if (e.isAlive() && !(e instanceof Titan)) {
                        c.fx(Fx.GHOST, e.position(), Vec3.ZERO, 1, 20, VIOLET, 0, e.getId());
                        c.fx(Fx.BEAM, middle(e), there.add(0, 1, 0), 0.5, 9, FATE, VIOLET, 0);
                        e.teleportTo(there.x, there.y, there.z);
                        Moves.root(c, e, 20);
                    }
                });
            }
            c.fx(Fx.PROP, at.add(0, 60, 0), at.add(0, 1, 0), 5, when, FATE, 26, Moves.BOBBIN + Moves.FALL);
            c.later(when, () -> {
                c.fx(Fx.PILLAR, at, new Vec3(0, 40, 0), 3, 30, FATE, VIOLET, 0);
                c.fx(Fx.BLAST, at.add(0, 1, 0), 6, 34, 4);
                c.fx(Fx.SHOCK, at, 15, 20, FATE, VIOLET, 0);
                c.fx(Fx.CRACK, at, 6, 110, FATE, 0, 0);
                c.shake(at, 2, 22, 70);
                c.sound(Reg.BOOM.get(), at, 7, 0.8);
                c.hurt(at, 5.5, 56, 0.9);
                Ruin.crater(c.level, at, 3.6, 0.8, 24, 0);
            });
        }),
        Power.of("crush", 16, 16, 280, c -> {
            List<LivingEntity> l = Moves.first(c.foes(c.aim(44), 8), 6);
            c.sound(Reg.CHOIR.get(), c.p.position(), 3, 1.4);
            if (l.isEmpty()) {
                c.fx(Fx.SEAL, c.spot(40).add(0, 0.15, 0), 5, 40, FATE, VIOLET, 0);
                return;
            }
            c.p.displayClientMessage(Component.translatable("theomachy.over"), true);
            l.forEach(e -> over(c, e));
        }),
        Power.of("storm", 28, 60, 860, c -> c.sky(c.p.position(), 0.8, 340, 0x241636), c -> {
            Vec3 at = c.spot(56);
            double high = 44, reach = 30;
            int shut = 250;
            double[] rings = { 6, 11, 16, 21, 26 };
            c.fx(Fx.SPINDLE, at, high, 310, FATE, VIOLET, shut);
            c.fx(Fx.CRACK, at, 9, 320, FATE, 0, 0);
            c.sound(Reg.GATE.get(), at, 14, 0.4);
            c.sound(Reg.CHOIR.get(), at, 14, 0.5);
            c.shake(at, 1.4, 60, 120);
            Map<LivingEntity, double[]> on = new HashMap<>();
            c.act(shut + 24, t -> {
                if (t % 5 == 0 && t < shut - 20) {
                    for (LivingEntity e : c.foes(at.add(0, 5, 0), reach + 4)) {
                        if (!on.containsKey(e) && !(e instanceof Titan) && on.size() < 60) {
                            Vec3 d = e.position().subtract(at);
                            double r = Math.max(4, d.multiply(1, 0, 1).length());
                            int k = Mth.clamp((int) Math.round((r - 6) / 5), 0, 4);
                            // which ring, where on it, and how high
                            on.put(e, new double[] { k, Math.atan2(d.z, d.x), r, 0 });
                        } else if (e instanceof Titan && t % 20 == 0) {
                            c.hurt(e, 9);
                        }
                    }
                }
                double close = t < shut ? 1 : Math.max(0.03, 1 - (t - shut) / 20.0);
                for (var o = on.entrySet().iterator(); o.hasNext();) {
                    var q = o.next();
                    LivingEntity e = q.getKey();
                    double[] w = q.getValue();
                    if (!e.isAlive()) {
                        o.remove();
                        continue;
                    }
                    int k = (int) w[0];
                    w[1] += (k % 2 == 0 ? 1 : -1) * (0.085 - k * 0.010) * (t < shut ? 1 : 2);
                    w[2] += (rings[k] - w[2]) * 0.08;
                    w[3] = Math.min(4 + k * 2.4, w[3] + 0.10);
                    Vec3 to = new Vec3(at.x + Math.cos(w[1]) * w[2] * close, at.y + w[3], at.z + Math.sin(w[1]) * w[2] * close), v = to.subtract(e.position());
                    if (v.length() > 8) {
                        e.teleportTo(to.x, to.y, to.z);
                        v = Vec3.ZERO;
                    }
                    e.setDeltaMovement(v.length() > 1.8 ? v.normalize().scale(1.8) : v);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob m) {
                        Minds.mute(m);
                    }
                    if ((t + e.getId()) % 20 == 0) {
                        c.hurt(e, 8);
                    }
                }
                if (t % 6 == 0 && t < shut) {
                    // the land under each ring is ground round with it
                    double r = rings[t / 6 % 5], a = t * 0.31;
                    for (int i = 0; i < 3; i++) {
                        Vec3 q = c.ground(at.add(Math.cos(a + i * 2.1) * r, 10, Math.sin(a + i * 2.1) * r));
                        Ruin.crater(c.level, q, 2, 0.4, 16, 0);
                        Ruin.topple(c.level, q, 5, 0.5, 0.7);
                    }
                }
                if (t % 30 == 0) {
                    c.shake(at, 0.8, 30, 90);
                    c.sound(SoundEvents.GRINDSTONE_USE, at, 10, 0.4);
                }
                if (t == shut + 22) {
                    c.fx(Fx.NOVA, at.add(0, 6, 0), 26, 40, FATE, VIOLET, 3);
                    c.fx(Fx.BLAST, at.add(0, 4, 0), 15, 50, 4);
                    c.fx(Fx.SHOCK, at, 44, 32, FATE, VIOLET, 0);
                    c.fx(Fx.RIPPLE, at, 32, 40, 22);
                    c.flash(at, 0.9, 18, 110, FATE);
                    c.shake(at, 3.4, 44, 140);
                    c.sound(Reg.BOOM.get(), at, 16, 0.5);
                    c.hurt(at.add(0, 4, 0), 14, 92, 1.8);
                    c.hurt(at, 28, 26, 1.0);
                    Ruin.crater(c.level, at, 11, 0.6, 50, 0);
                    Ruin.topple(c.level, at, 30, 0.8, 1.2);
                    return false;
                }
                return true;
            });
        }) };

    // --- Geras ---------------------------------------------------------------------------------------------------------------

    // how old he's made someone, and until when that's remembered
    private static final Map<UUID, long[]> YEARS = new HashMap<>();

    /** Twenty years go by for this one. At eighty there's nothing left but dust. */
    private static void older(Cast c, LivingEntity e, int years) {
        long now = c.level.getGameTime();
        YEARS.values().removeIf(o -> o[1] < now);
        long[] y = YEARS.computeIfAbsent(e.getUUID(), u -> new long[] { 0, 0 });
        y[0] += years;
        y[1] = now + 1200;
        int k = (int) Math.min(4, y[0] / 20);
        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 600, k);
        c.give(e, MobEffects.WEAKNESS, 600, k);
        c.spray(middle(e), new Vec3(0, 0.03, 0), 14, 8 + k * 4, 0.35, 40, DUST);
        c.p.displayClientMessage(Component.translatable("theomachy.years", y[0]), true);
        if (y[0] < 80) {
            return;
        }
        YEARS.remove(e.getUUID());
        Vec3 at = e.position();
        if (!PowersNine.light(e) || e instanceof Player) {
            c.fx(Fx.BLAST, middle(e), 3, 28, 2);
            c.hurt(e, 60);
            return;
        }
        // that's all anybody gets
        c.fx(Fx.GILD, at, Vec3.ZERO, 1, 12, 0xB8AE98, 0, e.getId());
        c.sound(SoundEvents.SAND_BREAK, at, 4, 0.5);
        c.sound(SoundEvents.SKELETON_HURT, at, 3, 0.5);
        c.later(8, () -> {
            for (int i = 0; i < 3; i++) {
                c.spray(at.add(0, 0.3 + i * 0.6, 0), new Vec3(0, 0.02, 0), 14, 26, 0.4, 60, DUST);
            }
            c.fx(Fx.BLAST, at.add(0, 0.8, 0), 2.4, 36, 2);
            c.hurt(e, 5000);
        });
    }

    static final Power[] GERAS = {
        Power.of("cane", 12, 6, 20, c -> {
            Vec3 f = c.ahead(), at = c.p.position().add(0, 1.2, 0).add(f.scale(0.6));
            c.fx(Fx.PROP, at, f, 2.6, 12, DUST, 84, Moves.CANE + Moves.SWING);
            c.sound(SoundEvents.PLAYER_ATTACK_SWEEP, at, 2, 0.6);
            c.later(4, () -> {
                Vec3 q = c.p.position().add(f.scale(2.8)), g = c.ground(q.add(0, 1, 0));
                c.sound(SoundEvents.BAMBOO_WOOD_HIT, q, 4, 0.5);
                c.fx(Fx.SHOCK, g, 5, 14, DUST, AGE, 0);
                c.shake(g, 0.4, 8, 20);
                for (LivingEntity e : c.foes(q.add(0, 1, 0), 3.2)) {
                    c.hurt(e, 13);
                    if (e.isAlive()) {
                        older(c, e, 20);
                    }
                }
                Ruin.age(c.level, q.add(0, 1, 0), 3, 1);
            });
        }),
        Power.of("blow", 12, 12, 110, c -> {
            // moth and rust
            c.sound(SoundEvents.PHANTOM_FLAP, c.p.position(), 3, 0.4);
            c.sound(SoundEvents.SAND_FALL, c.p.position(), 5, 0.4);
            c.act(34, t -> {
                Vec3 m = c.eye().add(0, -0.2, 0), f = c.look();
                double far = Math.min(24, 5 + t * 1.6);
                for (int i = 0; i < 2; i++) {
                    c.spray(m.add(f.scale(1 + c.r.nextDouble() * 2)), f.scale(0.95), 14, 9, 0.35, 30, DUST);
                }
                if (t % 3 == 0) {
                    c.fx(Fx.SONIC, m.add(f), f.scale(far), 5, 14, 0x8A6A3E, AGE, 0);
                    c.fx(Fx.SNOW, m.add(f.scale(far * 0.5)), f.scale(0.9), 5, 16, 0xC8A870, AGE, 0);
                }
                if (t % 5 == 0) {
                    for (LivingEntity e : c.foes(m.add(f.scale(far * 0.5)), far * 0.6 + 2)) {
                        Vec3 d = middle(e).subtract(m);
                        if (d.length() > far || d.normalize().dot(f) < 0.86) {
                            continue;
                        }
                        c.hurt(e, e instanceof net.minecraft.world.entity.animal.IronGolem ? 26 : 7);
                        c.shove(e, f.scale(0.22));
                        for (EquipmentSlot s : EquipmentSlot.values()) {
                            // whatever they've got on goes to pieces
                            if (!(e instanceof Player) && !e.getItemBySlot(s).isEmpty() && c.r.nextInt(2) == 0) {
                                e.setItemSlot(s, ItemStack.EMPTY);
                                c.sound(SoundEvents.ITEM_BREAK, e.position(), 1.6, 0.7);
                                c.spray(middle(e), UP.scale(0.06), 14, 12, 0.3, 40, 0xA85A2A);
                            }
                        }
                    }
                }
                if (t % 4 == 0) {
                    Vec3 q = c.wall(far);
                    Ruin.age(c.level, q, 4.5, 0.75);
                    Ruin.age(c.level, m.add(f.scale(far * 0.6)), 4, 0.5);
                }
                return true;
            });
        }),
        Power.of("grip", 10, 16, 220, c -> {
            List<LivingEntity> l = Moves.first(c.foes(c.p.position().add(c.ahead().scale(8)), 20), 8);
            c.sound(SoundEvents.BEACON_POWER_SELECT, c.p.position(), 3, 0.5);
            if (l.isEmpty()) {
                c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 0.8, 40, DUST, AGE, c.p.getId());
                return;
            }
            for (LivingEntity e : l) {
                c.fx(Fx.THREAD, middle(e), Vec3.ZERO, 0.07, 100, 0xC8FFB0, c.p.getId(), e.getId());
                c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 110, 4);
            }
            int[] got = { 0 };
            c.act(100, t -> {
                if (t % 10 == 5) {
                    for (LivingEntity e : l) {
                        if (!e.isAlive() || e.distanceTo(c.p) > 40) {
                            continue;
                        }
                        c.hurt(e, 5);
                        c.mend(c.p, 2);
                        got[0]++;
                        c.fx(Fx.ORB, middle(e), c.p.position().add(0, 1, 0), 0.4, 9, 0xC8FFB0, 13, 0);
                        if (t == 45 || t == 95) {
                            older(c, e, 20);
                        }
                    }
                    c.fx(Fx.AURA, c.p.position(), Vec3.ZERO, 1, 14, 0xC8FFB0, DUST, c.p.getId());
                }
                if (t == 99 && got[0] > 0) {
                    // he hasn't felt like this in ages
                    Divine d = Divine.of(c.p);
                    d.haste = Math.max(d.haste, 260);
                    d.rage = Math.max(d.rage, 260);
                    c.give(c.p, MobEffects.MOVEMENT_SPEED, 260, 2);
                    c.give(c.p, MobEffects.JUMP, 260, 1);
                    c.give(c.p, MobEffects.ABSORPTION, 600, Math.min(6, got[0] / 8));
                    c.fx(Fx.PILLAR, c.p.position(), new Vec3(0, 14, 0), 1.4, 28, 0xC8FFB0, DUST, 0);
                    c.sound(SoundEvents.PLAYER_LEVELUP, c.p.position(), 2, 1.2);
                }
                return true;
            });
        }),
        Power.of("pound", 15, 15, 170, c -> {
            Vec3 at = c.p.position();
            c.fx(Fx.SHOCK, at, 24, 24, DUST, AGE, 0);
            c.fx(Fx.RIPPLE, at, 20, 26, 6);
            c.shake(at, 1.2, 18, 50);
            c.sound(Reg.BOOM.get(), at, 5, 1.2);
            for (LivingEntity e : c.foes(at, 22)) {
                Vec3[] was = { e.getDeltaMovement() };
                int[] sore = { 0 };
                c.fx(Fx.AURA, e.position(), Vec3.ZERO, 0.6, 200, 0xF4EEDC, 0, e.getId());
                c.shove(e, new Vec3(c.r.nextGaussian() * 0.12, e instanceof Titan ? 0.2 : 0.85, c.r.nextGaussian() * 0.12));
                boolean[] air = { false };
                c.act(200, t -> {
                    if (!e.isAlive()) {
                        return false;
                    }
                    sore[0]--;
                    Vec3 v = was[0];
                    double hit = e.horizontalCollision ? v.multiply(1, 0, 1).length() : 0;
                    boolean down = air[0] && e.onGround() && t > 4;
                    if (sore[0] <= 0 && (down || hit > 0.3)) {
                        // you can hear it from here
                        sore[0] = 12;
                        c.sound(SoundEvents.SKELETON_DEATH, e.position(), 3, 0.6);
                        c.sound(SoundEvents.BONE_BLOCK_BREAK, e.position(), 3, 0.7);
                        c.spray(middle(e), UP.scale(0.1), 14, 12, 0.3, 34, 0xF4EEDC);
                        c.fx(Fx.SHOCK, e.position(), 2.6, 10, DUST, 0, 0);
                        c.hurt(e, down && t < 60 ? 30 : 17);
                        c.give(e, MobEffects.MOVEMENT_SLOWDOWN, 200, 2);
                    }
                    air[0] = !e.onGround() && v.y < -0.18 || air[0] && !e.onGround();
                    was[0] = e.getDeltaMovement();
                    return true;
                });
            }
        }),
        Power.of("plant", 16, 60, 860, c -> {
            Vec3 at = c.spot(50);
            int life = 300;
            double far = 40;
            // take out whatever fraction of a day it was: it ends as it began, five days on
            c.sound(Reg.GATE.get(), at, 12, 0.35);
            c.sound(Reg.CHOIR.get(), at, 12, 0.35);
            c.fx(Fx.SNOW, at.add(0, 6, 0), new Vec3(0.4, 0.02, 0.2), far, life, DUST, AGE, 0);
            c.fx(Fx.SHOCK, at, far, 40, DUST, AGE, 0);
            c.act(life, t -> {
                c.level.setDayTime(c.level.getDayTime() + 400);
                if (t % 60 == 0) {
                    c.sky(at, 0.55, 34, 0x1A1820);
                } else if (t % 60 == 30) {
                    c.sky(at, 0.30, 34, 0xE8D8B0);
                }
                double r = 5 + (far - 5) * Math.min(1, t / 200.0);
                if (t % 4 == 0 && t < 236) {
                    for (int i = 0; i < 3; i++) {
                        Vec3 q = c.ground(c.about(at, r).add(0, 26, 0));
                        Ruin.age(c.level, q.add(0, 2, 0), 7, 0.55);
                        // the roofs go first
                        Ruin.topple(c.level, q.add(0, 1, 0), 5, 0.30 + t * 0.0014, 0.12);
                    }
                }
                if (t % 60 == 30 && t < 270) {
                    for (LivingEntity e : c.foes(at, r)) {
                        c.hurt(e, 14);
                        if (e.isAlive()) {
                            older(c, e, 20);
                        }
                    }
                }
                if (t % 20 == 0) {
                    c.sound(SoundEvents.SAND_FALL, at, 10, 0.4);
                    c.sound(SoundEvents.UI_BUTTON_CLICK.value(), at, 8, 0.5);
                    c.shake(at, 0.4, 20, 90);
                }
                // nobody remembers who lived here. Then the trees come back
                if (t >= 210 && t % 9 == 0) {
                    Vec3 q = c.ground(c.about(at, far * 0.9).add(0, 26, 0));
                    Ruin.bloom(c.level, q, 6, 0.6);
                    Ruin.tree(c.level, q, 6 + c.r.nextInt(6));
                    c.fx(Fx.ROOTS, q, Vec3.ZERO, 3, 60, LEAF, 0x5B4326, 8);
                    c.sound(SoundEvents.GRASS_BREAK, q, 5, 0.5);
                }
                if (t >= 200 && t % 16 == 0) {
                    Ruin.overgrow(c.level, c.ground(c.about(at, far * 0.8).add(0, 26, 0)), 9, 0.5, true);
                }
                return true;
            });
        }) };

    private PowersTwelve() {
    }
}
