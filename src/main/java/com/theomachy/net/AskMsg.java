package com.theomachy.net;

import com.theomachy.god.Divine;
import com.theomachy.god.God;
import com.theomachy.world.Myth;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** A player asks for something: 0 to be a god (or -1, mortal), 1 to use a power, 2 what kind of world this is, 3 to go somewhere, 4 to be as big as a Titan or no longer. */
public record AskMsg(int what, int value) {
    public static final int GOD = 0, POWER = 1, WORLD = 2, TRAVEL = 3, GROW = 4;

    public AskMsg(FriendlyByteBuf b) {
        this(b.readByte(), b.readByte());
    }

    public void write(FriendlyByteBuf b) {
        b.writeByte(this.what);
        b.writeByte(this.value);
    }

    public void handle(Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> {
            ServerPlayer p = c.get().getSender();
            if (p == null) {
                return;
            }
            switch (this.what) {
                case GOD -> Divine.of(p).become(God.of(this.value));
                case POWER -> Divine.of(p).use(this.value);
                case WORLD -> Myth.choose(p, this.value);
                case TRAVEL -> Myth.travel(p, this.value);
                case GROW -> Divine.of(p).grow();
                default -> {
                }
            }
        });
        c.get().setPacketHandled(true);
    }
}
