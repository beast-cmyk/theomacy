package com.theomachy.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.theomachy.Theomachy;
import com.theomachy.entity.Beast;
import com.theomachy.god.Act;
import com.theomachy.god.Divine;
import com.theomachy.god.Fx;
import com.theomachy.god.God;
import com.theomachy.god.Minds;
import com.theomachy.god.Ruin;
import com.theomachy.net.Net;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.Locale;

/** The game's own happenings that gods have something to do with. */
@Mod.EventBusSubscriber(modid = Theomachy.ID)
public final class Events {
    @SubscribeEvent
    public static void server(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            Act.tick();
            Ruin.tick();
            Fates.tick(e.getServer());
        }
    }

    @SubscribeEvent
    public static void player(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.isAlive()) {
            Divine.of(p).tick();
        }
    }

    @SubscribeEvent
    public static void in(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine.of(p).apply();
            Net.to(p, Divine.of(p).message());
        }
    }

    @SubscribeEvent
    public static void out(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine.forget(p);
        }
    }

    @SubscribeEvent
    public static void again(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine.of(p).apply();
            p.setHealth(p.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void world(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine.of(p).apply();
        }
    }

    @SubscribeEvent
    public static void seen(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer o && e.getEntity() instanceof ServerPlayer p) {
            Net.to(p, Divine.of(o).message());
        }
    }

    /** A Titan at their proper size takes up room to match. Each player's own game does the same: see Giants. */
    @SubscribeEvent
    public static void body(net.minecraftforge.event.entity.EntityEvent.Size e) {
        if (e.getEntity() instanceof Mob m && !m.level().isClientSide && com.theomachy.god.Small.is(m)) {
            e.setNewSize(e.getNewSize().scale(com.theomachy.god.Small.SIZE));
            e.setNewEyeHeight(e.getNewEyeHeight() * com.theomachy.god.Small.SIZE);
        }
        if (e.getEntity() instanceof ServerPlayer p && Divine.giant(p.getUUID())) {
            e.setNewSize(e.getNewSize().scale(Divine.TITAN));
            e.setNewEyeHeight(e.getNewEyeHeight() * Divine.TITAN);
        }
    }

    /** Anyone who was stopped in time when the world was closed goes on now. */
    @SubscribeEvent
    public static void loaded(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide) {
            com.theomachy.god.Moves.wake(e.getEntity());
            if (e.loadedFromDisk() && e.getEntity().getPersistentData().getBoolean(com.theomachy.god.Fallen.RAISED)) {
                // the dead don't stay
                e.setCanceled(true);
            }
        }
    }

    /** Put back whatever was only there for a while. */
    @SubscribeEvent
    public static void stopping(net.minecraftforge.event.server.ServerStoppingEvent e) {
        Act.tidy();
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        Act.clear();
        Minds.clear();
        com.theomachy.god.Small.clear();
        com.theomachy.god.Fallen.clear();
        com.theomachy.god.Powers.clear();
        Ruin.clear();
        Fates.clear();
        Divine.clear();
    }

    /** A creature has picked somebody to attack. It may not be its own master. */
    @SubscribeEvent
    public static void picked(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && e.getEntity() instanceof Mob m && !m.level().isClientSide && !Minds.may(m, e.getNewTarget())) {
            e.setCanceled(true);
        }
    }

    /** Whoever fights for a god can't hurt them, whatever was already on its way. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void spared(LivingAttackEvent e) {
        if (!e.getEntity().level().isClientSide && e.getSource().getEntity() instanceof Mob by && by != e.getEntity()) {
            java.util.UUID oath = Minds.forswears(by);
            if (oath != null) {
                // the river hears
                e.setCanceled(true);
                com.theomachy.god.PowersEleven.forsworn(by, oath);
                return;
            }
        }
        if (!e.getEntity().level().isClientSide && e.getSource().getEntity() instanceof Mob by && by != e.getEntity() && Minds.fooled(by) != null) {
            e.setCanceled(true);
            com.theomachy.god.PowersSixteen.backfire(by, Minds.fooled(by), e.getAmount());
            return;
        }
        if (!e.getEntity().level().isClientSide && e.getSource().getEntity() instanceof Mob by && Minds.spares(by, e.getEntity())) {
            e.setCanceled(true);
        }
    }

    /** Behind a shield, nothing gets through; and some of it goes back. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void attacked(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Divine d = Divine.of(p);
            if (d.god() != null && d.ward > 0) {
                e.setCanceled(true);
                if (p.tickCount % 4 == 0) {
                    p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1, 1.2f);
                }
                if (e.getSource().getEntity() instanceof LivingEntity by && by != p && by.distanceTo(p) < 8) {
                    by.hurt(p.damageSources().thorns(p), e.getAmount() * 0.6f);
                }
            } else if (d.god() != null && d.fluid > 0) {
                // it goes straight through him, and gets wet
                e.setCanceled(true);
                if (p.tickCount % 3 == 0) {
                    Fx.SPRAY.at(p.serverLevel(), p.position().add(0, 1.1, 0), new Vec3(0, 0.16, 0), 0.4, 26, 0xB8FFE8, 14, 2);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.2f, 1.4f);
                }
            } else if (d.god() != null && d.nick > 0) {
                // there was a moment to get out of the way, and that's all he needs
                e.setCanceled(true);
                com.theomachy.god.PowersSixteen.nick(p, e.getSource().getEntity());
            } else if (d.god() != null && d.bear > 0) {
                // he bears it, and remembers
                d.borne += e.getAmount();
                e.setCanceled(true);
                if (p.tickCount % 5 == 0) {
                    p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8f, 0.6f);
                }
            } else if (d.god() != null && d.dipped > 0 && !com.theomachy.god.PowersEleven.heel(p, e.getSource())) {
                // the river let nothing through but at the heel
                e.setCanceled(true);
                if (p.tickCount % 4 == 0) {
                    Fx.SPRAY.at(p.serverLevel(), p.position().add(0, 1.1, 0), new Vec3(0, 0.1, 0), 0.4, 22, 0x9AB0E8, 10, 2);
                    p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.4f, 0.6f);
                }
            } else if (d.god() != null && d.mirror > 0) {
                e.setCanceled(true);
                if (e.getSource().getEntity() instanceof LivingEntity by && by != p) {
                    Vec3 a = p.position().add(0, 1.2, 0), b = by.position().add(0, by.getBbHeight() * 0.6, 0);
                    Fx.BEAM.at(p.serverLevel(), a, b, 0.4, 9, 0xDCE6F4, 0x5A6A8A, 0);
                    Fx.BLAST.at(p.serverLevel(), b, Vec3.ZERO, 2, 18, 0, 0, 9);
                    p.level().playSound(null, by.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6f, 1.3f);
                    by.invulnerableTime = 0;
                    by.hurt(p.damageSources().indirectMagic(p, p), Math.max(8, e.getAmount() * 2.5f));
                }
            } else if (d.god() != null && d.foresight > 0) {
                // he knew it was coming
                e.setCanceled(true);
                if (p.tickCount % 3 == 0) {
                    Fx.GHOST.at(p.serverLevel(), p.position(), Vec3.ZERO, 1, 18, 0xFFC27A, 0, p.getId());
                    p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1, 1.4f);
                }
            } else if (d.god() != null && d.luck > 0 && p.getRandom().nextInt(3) == 0) {
                e.setCanceled(true);
                Fx.SPRAY.at(p.serverLevel(), p.position().add(0, 1.4, 0), new Vec3(0, 0.2, 0), 0.4, 34, 0xFFE27A, 14, 13);
                p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 1.6f);
            } else if ((d.god() == God.POSEIDON || d.god() == God.OCEANUS || d.god() == God.TRITON || d.god() == God.PROTEUS) && e.getSource().is(DamageTypeTags.IS_DROWNING) || d.god() == God.BOREAS && e.getSource().is(DamageTypeTags.IS_FREEZING) || d.god() == God.ZEUS && e.getSource().is(DamageTypeTags.IS_LIGHTNING)) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity by && com.theomachy.god.Small.is(by)) {
            // from something that small it hardly counts
            e.setAmount(e.getAmount() * 0.12f);
        }
        if (com.theomachy.god.Small.is(e.getEntity())) {
            e.setAmount(e.getAmount() * 3);
        }
        e.setAmount(e.getAmount() * com.theomachy.god.PowersSixteen.exposed(e.getEntity(), e.getSource().getEntity()));
        com.theomachy.god.PowersSeventeen.share(e.getEntity(), e.getSource().getEntity(), e.getAmount());
        if (e.getEntity() instanceof ServerPlayer p && Divine.of(p).god() != null) {
            Divine d = Divine.of(p);
            // it takes a lot to hurt a god
            float n = e.getAmount() * (e.getSource().getEntity() instanceof Beast b && b.kind.titan() ? 0.75f : 0.5f);
            e.setAmount(d.rage > 0 ? n * 0.7f : n);
        }
    }

    @SubscribeEvent
    public static void fell(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine d = Divine.of(p);
            if (d.god() != null || d.noFall > 0) {
                e.setCanceled(true);
                if (d.god() != null && e.getDistance() > 9) {
                    // gods land hard, but it's the ground that suffers
                    double how = Math.min(1, e.getDistance() / 60.0);
                    Vec3 at = p.position();
                    Fx.SHOCK.at(p.serverLevel(), at, 6 + how * 16, 20, d.god().light);
                    Fx.CRACK.at(p.serverLevel(), at, Vec3.ZERO, 3 + how * 7, 100, d.god().light, 0, 0);
                    Fx.BLAST.at(p.serverLevel(), at.add(0, 0.6, 0), Vec3.ZERO, 3 + how * 5, 30, 0, 0, 2);
                    Fx.SHAKE.at(p.serverLevel(), at, new Vec3(40, 0, 0), 0.8 + how * 1.8, 16, 0, 0, 0);
                    p.level().playSound(null, p.blockPosition(), com.theomachy.Reg.BOOM.get(), SoundSource.PLAYERS, 2 + (float) how * 5, 1.2f - (float) how * 0.4f);
                    if (how > 0.3) {
                        Ruin.crater(p.serverLevel(), at, 2 + how * 4, 0.5, 6, 0);
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void dying(LivingDeathEvent e) {
        if (!e.getEntity().level().isClientSide && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && com.theomachy.god.PowersEleven.saved(e.getEntity())) {
            e.setCanceled(true);
            return;
        }
        if (e.getEntity() instanceof ServerPlayer p) {
            Divine d = Divine.of(p);
            if (d.revive > 0 && (d.god() == God.HESTIA || d.god() == God.MNEMOSYNE) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                // there was an ember left
                e.setCanceled(true);
                d.revive = 0;
                p.setHealth(p.getMaxHealth());
                p.removeAllEffects();
                d.ward = 80;
                Vec3 at = p.position();
                Fx.PILLAR.at(p.serverLevel(), at, new Vec3(0, 40, 0), 3, 50, 0xFFB04A, 0xFF5A1C, 1);
                Fx.SHOCK.at(p.serverLevel(), at, 18, 26, 0xFFC87A);
                p.level().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 2, 0.8f);
                Net.clip(p, "ascend");
            }
        }
    }

    /** Everyone who really has died is remembered for a while. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void died(LivingDeathEvent e) {
        com.theomachy.god.Fallen.note(e.getEntity());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("theomachy").requires(s -> s.hasPermission(2))
                .then(Commands.literal("god").then(Commands.argument("name", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(Arrays.stream(God.ALL).map(God::id), java.util.stream.Stream.of("mortal")), b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    String n = StringArgumentType.getString(c, "name");
                    Divine.of(p).become(God.named(n.toLowerCase(Locale.ROOT)));
                    return 1;
                })))
                .then(Commands.literal("world").then(Commands.literal("vanilla").executes(c -> {
                    Myth.choose(c.getSource().getPlayerOrException(), Myth.PLAIN);
                    return 1;
                })).then(Commands.literal("myth").executes(c -> {
                    Myth.choose(c.getSource().getPlayerOrException(), Myth.MYTH);
                    return 1;
                })))
                .then(Commands.literal("titan").then(Commands.argument("name", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] { "kronos", "atlas", "hyperion" }, b)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    for (Beast.Kind k : Beast.Kind.values()) {
                        if (k.titan() && k.id().equals(StringArgumentType.getString(c, "name"))) {
                            Fates.loose(p.serverLevel(), p, k);
                            return 1;
                        }
                    }
                    c.getSource().sendFailure(Component.translatable("theomachy.command.titan"));
                    return 0;
                })))
                .then(Commands.literal("temple").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    God g = Divine.of(p).god() != null ? Divine.of(p).god() : God.ZEUS;
                    Vec3 f = Vec3.directionFromRotation(0, p.getYRot()).scale(44).add(p.position());
                    BlockPos b = BlockPos.containing(f);
                    boolean ok = Myth.place(p.serverLevel(), Myth.of(p.serverLevel()), b.getX(), b.getZ(), g, net.minecraft.util.RandomSource.create());
                    c.getSource().sendSuccess(() -> Component.translatable(ok ? "theomachy.command.temple" : "theomachy.command.no"), false);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("faith").executes(c -> {
                    Divine.of(c.getSource().getPlayerOrException()).believe(100);
                    return 1;
                })));
    }

    private Events() {
    }
}
