package com.theomachy.net;

import com.theomachy.client.fx.FxEngine;
import com.theomachy.god.Fx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Something to be seen: see {@link Fx} for what each number means. */
public record FxMsg(Fx kind, Vec3 a, Vec3 b, float size, int life, int c1, int c2, int x, int seed) {
    public FxMsg(FriendlyByteBuf f) {
        this(Fx.ALL[f.readByte()], new Vec3(f.readDouble(), f.readDouble(), f.readDouble()), new Vec3(f.readDouble(), f.readDouble(), f.readDouble()), f.readFloat(), f.readVarInt(), f.readInt(), f.readInt(), f.readInt(), f.readInt());
    }

    public void write(FriendlyByteBuf f) {
        f.writeByte(this.kind.ordinal());
        f.writeDouble(this.a.x);
        f.writeDouble(this.a.y);
        f.writeDouble(this.a.z);
        f.writeDouble(this.b.x);
        f.writeDouble(this.b.y);
        f.writeDouble(this.b.z);
        f.writeFloat(this.size);
        f.writeVarInt(this.life);
        f.writeInt(this.c1);
        f.writeInt(this.c2);
        f.writeInt(this.x);
        f.writeInt(this.seed);
    }

    public void handle(Supplier<NetworkEvent.Context> c) {
        c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> FxEngine.show(this)));
        c.get().setPacketHandled(true);
    }
}
