package com.meliutils;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** /meliutils mods <jugador>: pide los mods al cliente y se los muestra en el chat a quien lo pidio. */
public class ModsCheck {
    private static final UUID CONSOLE = new UUID(0, 0);
    private record Req(UUID requester, long deadline) { }
    private static final Map<UUID, Req> pending = new HashMap<>();

    public static int request(CommandSourceStack src, ServerPlayer target) {
        UUID requester = src.getEntity() instanceof ServerPlayer sp ? sp.getUUID() : CONSOLE;
        pending.put(target.getUUID(), new Req(requester, src.getServer().getTickCount() + 200L));
        Net.CH.send(PacketDistributor.PLAYER.with(() -> target), new ModsRequestPacket());
        src.sendSuccess(() -> Component.literal("Pidiendo los mods de " + target.getGameProfile().getName() + "..."), false);
        return 1;
    }

    public static void forget(UUID id) { pending.remove(id); }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0 || pending.isEmpty()) return;
        Iterator<Map.Entry<UUID, Req>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            if (server.getTickCount() < en.getValue().deadline()) continue;
            it.remove();
            ServerPlayer t = server.getPlayerList().getPlayer(en.getKey());
            String name = t != null ? t.getGameProfile().getName() : en.getKey().toString();
            reply(server, en.getValue().requester(),
                    Component.literal(name + " no respondio (puede tener el mod modificado).").withStyle(ChatFormatting.RED));
        }
    }

    public static void onReport(ServerPlayer target, List<String> loaded, List<String> extra) {
        Req r = pending.remove(target.getUUID());
        if (r == null) return; // respuesta no pedida: se ignora
        MinecraftServer server = target.server;
        List<? extends String> kws = MeliConfig.KEYWORDS.get();

        reply(server, r.requester(), Component.literal("== Mods de " + target.getGameProfile().getName()
                + " (" + loaded.size() + " jars) ==").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        int shown = 0;
        for (String line : loaded) {
            if (shown++ >= 300) { reply(server, r.requester(), Component.literal("... (lista recortada)")); break; }
            int i = line.indexOf('|');
            String jar = i < 0 ? line : line.substring(0, i);
            String ids = i < 0 ? "" : line.substring(i + 1);
            boolean bad = isBlocked(line, kws);
            Component c = Component.literal((bad ? "⚠ " : "") + jar)
                    .withStyle(bad ? ChatFormatting.RED : ChatFormatting.GREEN)
                    .append(Component.literal("  ->  " + ids).withStyle(ChatFormatting.GRAY));
            reply(server, r.requester(), c);
        }
        if (!extra.isEmpty()) {
            reply(server, r.requester(), Component.literal("-- En la carpeta mods pero NO cargados:").withStyle(ChatFormatting.YELLOW));
            int n = 0;
            for (String f : extra) {
                if (n++ >= 100) { reply(server, r.requester(), Component.literal("... (recortado)")); break; }
                boolean bad = isBlocked(f, kws);
                reply(server, r.requester(), Component.literal((bad ? "⚠ " : "") + f)
                        .withStyle(bad ? ChatFormatting.RED : ChatFormatting.YELLOW));
            }
        }
    }

    private static boolean isBlocked(String text, List<? extends String> kws) {
        String t = text.toLowerCase(Locale.ROOT);
        for (String k : kws) if (!k.isBlank() && t.contains(k.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    private static void reply(MinecraftServer server, UUID to, Component c) {
        if (CONSOLE.equals(to)) { server.sendSystemMessage(c); return; }
        ServerPlayer p = server.getPlayerList().getPlayer(to);
        if (p != null) p.sendSystemMessage(c);
    }
}
