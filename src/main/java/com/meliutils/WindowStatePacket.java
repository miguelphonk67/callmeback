package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: la ventana del juego gano (true) o perdio (false) el foco. */
public class WindowStatePacket {
    private final boolean focused;

    public WindowStatePacket(boolean focused) { this.focused = focused; }

    public static void encode(WindowStatePacket p, FriendlyByteBuf b) { b.writeBoolean(p.focused); }

    public static WindowStatePacket decode(FriendlyByteBuf b) { return new WindowStatePacket(b.readBoolean()); }

    public static void handle(WindowStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (sender != null) WindowWatch.onState(sender, p.focused);
        });
        ctx.get().setPacketHandled(true);
    }
}
