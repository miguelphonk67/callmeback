package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: en que esquina se muestra el texto "Estas en otra ventana". */
public class HudConfigPacket {
    private final String position;

    public HudConfigPacket(String position) { this.position = position; }

    public static void encode(HudConfigPacket p, FriendlyByteBuf b) { b.writeUtf(p.position, 32); }

    public static HudConfigPacket decode(FriendlyByteBuf b) { return new HudConfigPacket(b.readUtf(32)); }

    public static void handle(HudConfigPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.setHudPosition(p.position)));
        ctx.get().setPacketHandled(true);
    }
}
