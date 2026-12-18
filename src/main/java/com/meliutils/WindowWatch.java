package com.meliutils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Avisa en el chat, solo a los OPs que lo activaron con /meliutils window on, cuando alguien sale o vuelve a la ventana del juego. */
public class WindowWatch {
    private static final Map<UUID, Boolean> state = new HashMap<>();

    public static void forget(UUID id) { state.remove(id); }

    public static void onState(ServerPlayer p, boolean focused) {
        Boolean prev = state.put(p.getUUID(), focused);
        if (prev == null && focused) return;          // primer reporte "normal"
        if (prev != null && prev == focused) return;  // sin cambios
        if (!CoreApi.ok()) return;

        LockData data = LockData.get(p.server);
        if (data.watchers().isEmpty()) return;

        String name = p.getGameProfile().getName();
        Component msg = focused
                ? Component.literal("[Ventana] " + name + " volvio al juego").withStyle(ChatFormatting.GREEN)
                : Component.literal("[Ventana] " + name + " salio de la ventana del juego").withStyle(ChatFormatting.YELLOW);

        for (UUID id : data.watchers()) {
            if (id.equals(p.getUUID())) continue;
            ServerPlayer admin = p.server.getPlayerList().getPlayer(id);
            if (admin != null && admin.hasPermissions(2)) admin.sendSystemMessage(msg); // SOLO OPs
        }
    }
}
