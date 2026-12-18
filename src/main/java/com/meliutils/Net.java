package com.meliutils;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    // Ambos lados exigen el canal con la misma version: un cliente sin el mod (canal ausente) es rechazado al conectar.
    private static final String V = "3";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MeliUtils.MODID, "main"), () -> V, V::equals, V::equals);

    public static void register() {
        CH.messageBuilder(LockPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LockPacket::encode)
                .decoder(LockPacket::decode)
                .consumerMainThread(LockPacket::handle)
                .add();
        CH.messageBuilder(ScanRequestPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ScanRequestPacket::encode)
                .decoder(ScanRequestPacket::decode)
                .consumerMainThread(ScanRequestPacket::handle)
                .add();
        CH.messageBuilder(ScanReportPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ScanReportPacket::encode)
                .decoder(ScanReportPacket::decode)
                .consumerMainThread(ScanReportPacket::handle)
                .add();
        CH.messageBuilder(ModsRequestPacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ModsRequestPacket::encode)
                .decoder(ModsRequestPacket::decode)
                .consumerMainThread(ModsRequestPacket::handle)
                .add();
        CH.messageBuilder(ModsReportPacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ModsReportPacket::encode)
                .decoder(ModsReportPacket::decode)
                .consumerMainThread(ModsReportPacket::handle)
                .add();
        CH.messageBuilder(HudConfigPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HudConfigPacket::encode)
                .decoder(HudConfigPacket::decode)
                .consumerMainThread(HudConfigPacket::handle)
                .add();
        CH.messageBuilder(WindowStatePacket.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WindowStatePacket::encode)
                .decoder(WindowStatePacket::decode)
                .consumerMainThread(WindowStatePacket::handle)
                .add();
    }
}
