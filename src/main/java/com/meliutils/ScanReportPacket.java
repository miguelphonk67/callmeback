package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Cliente -> servidor: resultado de la revision (lista vacia = limpio) y un resumen de lo que reviso. */
public class ScanReportPacket {
    private final List<String> findings;
    private final String summary;

    public ScanReportPacket(List<String> findings, String summary) {
        this.findings = findings;
        this.summary = summary;
    }

    public static void encode(ScanReportPacket p, FriendlyByteBuf b) {
        b.writeCollection(p.findings, (buf, s) -> buf.writeUtf(s, 120));
        b.writeUtf(p.summary, 200);
    }

    public static ScanReportPacket decode(FriendlyByteBuf b) {
        List<String> f = b.readCollection(ArrayList::new, buf -> buf.readUtf(120));
        String s = b.readUtf(200);
        return new ScanReportPacket(f, s);
    }

    public static void handle(ScanReportPacket p, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (sender != null) AntiCheat.onReport(sender, p.findings, p.summary);
        });
        ctx.get().setPacketHandled(true);
    }
}
