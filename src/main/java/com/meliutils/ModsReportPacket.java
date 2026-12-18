package com.meliutils;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Cliente -> servidor: jars cargados ("jar|id1,id2") y jars de la carpeta mods que no se cargaron. */
public class ModsReportPacket {
    private final List<String> loaded;
    private final List<String> extra;

    public ModsReportPacket(List<String> loaded, List<String> extra) {
        this.loaded = loaded;
        this.extra = extra;
    }

    public static void encode(ModsReportPacket p, FriendlyByteBuf b) {
        b.writeCollection(p.loaded, (buf, s) -> buf.writeUtf(s, 300));
        b.writeCollection(p.extra, (buf, s) -> buf.writeUtf(s, 300));
    }

    public static ModsReportPacket decode(FriendlyByteBuf b) {
        List<String> l = b.readCollection(ArrayList::new, buf -> buf.readUtf(300));
        List<String> e = b.readCollection(ArrayList::new, buf -> buf.readUtf(300));
        return new ModsReportPacket(l, e);
    }

    public static void handle(ModsReportPacket p, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (sender != null) ModsCheck.onReport(sender, p.loaded, p.extra);
        });
        ctx.get().setPacketHandled(true);
    }
}
