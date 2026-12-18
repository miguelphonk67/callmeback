package com.meliutils;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod(MeliUtils.MODID)
public class MeliUtils {
    public static final String MODID = "meliutils";

    public MeliUtils() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::onConfigReload);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MeliConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }

    private void commonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(Net::register);
    }

    /** Si editas el .toml mientras el server corre, la esquina nueva le llega a todos al instante. */
    private void onConfigReload(ModConfigEvent.Reloading e) {
        if (e.getConfig().getSpec() != MeliConfig.SPEC) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(() -> ServerEvents.broadcastHud(server));
    }
}
