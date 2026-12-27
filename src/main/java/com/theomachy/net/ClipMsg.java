package com.theomachy.net;

import com.theomachy.client.PlayerClips;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** A player's body plays a clip. */
public record ClipMsg(int who, String name, int ticks) {
    public ClipMsg(FriendlyByteBuf b) {
        this(b.readVarInt(), b.readUtf(32), b.readVarInt());
    }

    public void write(FriendlyByteBuf b) {
        b.writeVarInt(this.who);
        b.writeUtf(this.name, 32);
        b.writeVarInt(this.ticks);
    }

    public void handle(Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlayerClips.play(this.who, this.name, this.ticks)));
        c.get().setPacketHandled(true);
    }
}
