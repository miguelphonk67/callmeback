package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente: "revisa tu juego buscando estas palabras y respondeme". */
public class ScanRequestPacket {
    private final List<String> keywords;

    public ScanRequestPacket(List<String> keywords) { this.keywords = keywords; }

    public static void encode(ScanRequestPacket p, FriendlyByteBuf b) {
        b.writeCollection(p.keywords, (buf, s) -> buf.writeUtf(s, 64));
    }

    public static ScanRequestPacket decode(FriendlyByteBuf b) {
        return new ScanRequestPacket(b.readCollection(ArrayList::new, buf -> buf.readUtf(64)));
    }

    public static void handle(ScanRequestPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientScanner.handle(p.keywords)));
        ctx.get().setPacketHandled(true);
    }
}
