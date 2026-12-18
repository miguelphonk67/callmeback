package com.meliutils;

import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Logica de servidor: pide la revision, espera la respuesta y expulsa si no llega o sale algo. */
public class AntiCheat {
    public static final UUID CONSOLE = new UUID(0, 0);
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<UUID, Long> pending = new HashMap<>();
    private static final Map<UUID, UUID> requesters = new HashMap<>(); // jugador revisado -> quien uso el comando

    public static boolean request(ServerPlayer p) { return request(p, null); }

    public static boolean request(ServerPlayer p, UUID requester) {
        if (!CoreApi.ok() || !MeliConfig.ANTICHEAT_ENABLED.get()) return false;
        List<String> kws = new ArrayList<>(MeliConfig.KEYWORDS.get());
        pending.put(p.getUUID(), p.server.getTickCount() + MeliConfig.TIMEOUT_SECONDS.get() * 20L);
        if (requester != null) requesters.put(p.getUUID(), requester); else requesters.remove(p.getUUID());
        Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new ScanRequestPacket(kws));
        return true;
    }

    public static void forget(UUID id) {
        pending.remove(id);
        requesters.remove(id);
    }

    public static void onReport(ServerPlayer p, List<String> findings, String summary) {
        if (pending.remove(p.getUUID()) == null) return; // respuesta no pedida: se ignora
        UUID req = requesters.remove(p.getUUID());
        String name = p.getGameProfile().getName();
        if (findings.isEmpty()) {
            LOG.info("[MeliUtils] {}: limpio ({})", name, summary);
            if (req != null) {
                reply(p.server, req, Component.literal("[MeliUtils] " + name + ": limpio (" + summary + ")")
                        .withStyle(ChatFormatting.GREEN));
            }
            return;
        }
        String what = String.join(", ", findings.subList(0, Math.min(findings.size(), 5)));
        alertOps(p.server, "[MeliUtils] " + name + " expulsado, detectado: " + what);
        p.connection.disconnect(Component.literal("MeliUtils: cliente no permitido (" + findings.get(0) + ")"));
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0 || pending.isEmpty()) return;
        Iterator<Map.Entry<UUID, Long>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            if (server.getTickCount() < en.getValue()) continue;
            it.remove();
            requesters.remove(en.getKey());
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p != null) {
                alertOps(server, "[MeliUtils] " + p.getGameProfile().getName() + " expulsado: no respondio a la verificacion.");
                p.connection.disconnect(Component.literal("MeliUtils: no se recibio la verificacion del cliente."));
            }
        }
    }

    private static void reply(MinecraftServer server, UUID to, Component c) {
        if (CONSOLE.equals(to)) { server.sendSystemMessage(c); return; }
        ServerPlayer p = server.getPlayerList().getPlayer(to);
        if (p != null) p.sendSystemMessage(c);
    }

    private static void alertOps(MinecraftServer server, String text) {
        Component msg = Component.literal(text);
        server.sendSystemMessage(msg);
        for (ServerPlayer op : server.getPlayerList().getPlayers()) {
            if (op.hasPermissions(2)) op.sendSystemMessage(msg);
        }
    }
}
