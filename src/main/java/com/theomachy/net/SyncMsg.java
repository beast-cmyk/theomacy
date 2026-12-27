package com.theomachy.net;

import com.theomachy.client.ClientGods;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Who someone is, and how they're doing. */
public record SyncMsg(int who, int god, int flags, float ichor, int faith, int[] waits, int mode) {
    public SyncMsg(FriendlyByteBuf b) {
        this(b.readVarInt(), b.readByte(), b.readVarInt(), b.readFloat(), b.readVarInt(), new int[] { b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt() }, b.readByte());
    }

    public void write(FriendlyByteBuf b) {
        b.writeVarInt(this.who);
        b.writeByte(this.god);
        b.writeVarInt(this.flags);
        b.writeFloat(this.ichor);
        b.writeVarInt(this.faith);
        for (int w : this.waits) {
            b.writeVarInt(w);
        }
        b.writeByte(this.mode);
    }

    public void handle(Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGods.sync(this)));
        c.get().setPacketHandled(true);
    }
}
