package com.meliutils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWWindowCloseCallback;

@Mod.EventBusSubscriber(modid = MeliUtils.MODID, value = Dist.CLIENT)
public class ClientHandler {
    private static final String WINDOW_TEXT = "Estas en otra ventana";

    private static volatile boolean locked = false;
    private static volatile String hudPos = "top_left";
    private static boolean lastActive = true;
    private static GLFWWindowCloseCallback closeCallback; // referencia fuerte para que no lo recoja el GC

    // ---------- estado que manda el servidor ----------
    public static void setLocked(boolean value) {
        locked = value;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof PauseScreen ps) applyPauseLock(ps.children());
    }

    public static void setHudPosition(String pos) {
        if (MeliConfig.POSITIONS.contains(pos)) hudPos = pos;
    }

    // ---------- ragelock: boton de desconexion (Escape sigue funcionando) ----------
    private static boolean isDisconnect(Button b) {
        if (b.getMessage().getContents() instanceof TranslatableContents tc) {
            String k = tc.getKey();
            return k.equals("menu.disconnect") || k.equals("menu.returnToMenu");
        }
        return false;
    }

    private static void applyPauseLock(Iterable<? extends GuiEventListener> widgets) {
        for (GuiEventListener l : widgets) {
            if (l instanceof Button b && isDisconnect(b)) b.active = !locked;
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post e) {
        if (e.getScreen() instanceof PauseScreen) applyPauseLock(e.getListenersList());
    }

    // ---------- tick: avisar cambios de ventana + reforzar bloqueo ----------
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        if (mc.player != null) {
            boolean active = mc.isWindowActive();
            if (active != lastActive) {
                lastActive = active;
                Net.CH.sendToServer(new WindowStatePacket(active));
            }
        } else {
            lastActive = true;
        }

        if (!locked) return;
        long h = mc.getWindow().getWindow();
        if (GLFW.glfwWindowShouldClose(h)) GLFW.glfwSetWindowShouldClose(h, false);
        if (mc.screen instanceof PauseScreen ps) applyPauseLock(ps.children());
    }

    // ---------- texto "Estas en otra ventana" (siempre activo) ----------
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isWindowActive()) return;
        GuiGraphics g = e.getGuiGraphics();
        Font font = mc.font;
        int w = e.getWindow().getGuiScaledWidth();
        int h = e.getWindow().getGuiScaledHeight();
        int tw = font.width(WINDOW_TEXT);
        int x = hudPos.endsWith("right") ? w - tw - 4 : 4;
        int y = hudPos.startsWith("bottom") ? h - 12 : 4;
        g.drawString(font, WINDOW_TEXT, x, y, 0xFFFF5555, true);
    }

    /** Al salir de un mundo se limpia; el servidor lo vuelve a enviar al reconectar. */
    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        locked = false;
        lastActive = true;
    }

    @Mod.EventBusSubscriber(modid = MeliUtils.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void clientSetup(FMLClientSetupEvent e) {
            e.enqueueWork(() -> {
                long h = Minecraft.getInstance().getWindow().getWindow();
                final GLFWWindowCloseCallback[] prev = new GLFWWindowCloseCallback[1];
                closeCallback = GLFWWindowCloseCallback.create(w -> {
                    if (locked) {
                        // Alt+F4 / boton X / cerrar desde la barra de tareas
                        GLFW.glfwSetWindowShouldClose(w, false);
                    } else if (prev[0] != null) {
                        prev[0].invoke(w);
                    }
                });
                prev[0] = GLFW.glfwSetWindowCloseCallback(h, closeCallback);
            });
        }
    }
}
