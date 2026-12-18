package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class LockPacket {
    private final boolean locked;

    public LockPacket(boolean locked) { this.locked = locked; }

    public static void encode(LockPacket p, FriendlyByteBuf b) { b.writeBoolean(p.locked); }

    public static LockPacket decode(FriendlyByteBuf b) { return new LockPacket(b.readBoolean()); }

    public static void handle(LockPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.setLocked(p.locked)));
        ctx.get().setPacketHandled(true);
    }
}
