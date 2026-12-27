package com.theomachy.net;

import com.theomachy.Theomachy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** What the server tells the players, and what they ask of it. */
public final class Net {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Theomachy.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void init() {
        CHANNEL.registerMessage(0, SyncMsg.class, SyncMsg::write, SyncMsg::new, SyncMsg::handle);
        CHANNEL.registerMessage(1, FxMsg.class, FxMsg::write, FxMsg::new, FxMsg::handle);
        CHANNEL.registerMessage(2, ClipMsg.class, ClipMsg::write, ClipMsg::new, ClipMsg::handle);
        CHANNEL.registerMessage(3, AskMsg.class, AskMsg::write, AskMsg::new, AskMsg::handle);
    }

    public static void to(ServerPlayer p, Object m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    /** To someone, and everyone who can see them. */
    public static void around(ServerPlayer p, Object m) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), m);
    }

    public static void near(ServerLevel level, Vec3 at, double far, Object m) {
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(at) < far * far) {
                to(p, m);
            }
        }
    }

    /** Move a player's body: once through, or if it goes round, for this many ticks. */
    public static void clip(ServerPlayer p, String name, int ticks) {
        around(p, new ClipMsg(p.getId(), name, ticks));
    }

    public static void clip(ServerPlayer p, String name) {
        clip(p, name, 0);
    }

    private Net() {
    }
}
