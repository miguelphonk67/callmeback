package com.meliutils;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pantalla custom: maneja los text_display del tablero por tags.
 * Modo players: titulo + 3 digitos con los jugadores vivos (baja solo cuando eliminan a alguien).
 * Modo vote: titulo vacio + conteo O (azul) | conteo X (rojo).
 */
public class ScreenManager {
    private record Board(List<Display.TextDisplay> title, List<Display.TextDisplay> left,
                         List<Display.TextDisplay> middle, List<Display.TextDisplay> right) { }

    private static final Map<UUID, String> last = new HashMap<>();
    private static int shown = -1;
    private static int rollGen = 0;
    private static boolean rolling = false;
    public static boolean voteColored = true;

    public static void reset() {
        last.clear();
        shown = -1;
        rollGen++;
        rolling = false;
        voteColored = true;
    }

    // ---------- jugadores vivos ----------
    public static int aliveCount(MinecraftServer s) {
        String team = MeliConfig.SCREEN_ALIVE_TEAM.get().trim();
        boolean creative = MeliConfig.SCREEN_COUNT_CREATIVE.get();
        int n = 0;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            GameType gm = p.gameMode.getGameModeForPlayer();
            if (gm == GameType.SPECTATOR) continue;
            if (gm == GameType.CREATIVE && !creative) continue;
            if (!team.isEmpty()) {
                Team t = p.getTeam();
                if (t == null || !t.getName().equals(team)) continue;
            }
            n++;
        }
        return n;
    }

    // ---------- tablero ----------
    private static boolean any(Set<String> tags, List<? extends String> want) {
        for (String w : want) if (tags.contains(w)) return true;
        return false;
    }

    private static Board resolve(MinecraftServer s) {
        Board b = new Board(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        List<? extends String> tt = MeliConfig.SCREEN_TITLE_TAGS.get();
        List<? extends String> lt = MeliConfig.SCREEN_LEFT_TAGS.get();
        List<? extends String> mt = MeliConfig.SCREEN_MIDDLE_TAGS.get();
        List<? extends String> rt = MeliConfig.SCREEN_RIGHT_TAGS.get();
        for (Entity e : MUtil.level(s).getAllEntities()) {
            if (!(e instanceof Display.TextDisplay td)) continue;
            Set<String> tags = td.getTags();
            if (any(tags, tt)) b.title().add(td);
            if (any(tags, lt)) b.left().add(td);
            if (any(tags, mt)) b.middle().add(td);
            if (any(tags, rt)) b.right().add(td);
        }
        return b;
    }

    /** Igual que /data merge entity ... {text:...}, pero solo si el texto cambio. */
    private static void apply(Display.TextDisplay e, Component text) {
        String json = Component.Serializer.toJson(text);
        UUID uuid = e.getUUID();
        if (json.equals(last.get(uuid))) return;
        CompoundTag tag = new CompoundTag();
        e.saveWithoutId(tag);
        tag.putString("text", json);
        e.load(tag);
        e.setUUID(uuid);
        last.put(uuid, json);
    }

    private static void set(List<Display.TextDisplay> list, Component c) {
        for (Display.TextDisplay e : list) apply(e, c);
    }

    private static Component white(String s) {
        return Component.literal(s).withStyle(ChatFormatting.WHITE);
    }

    private static void sound(MinecraftServer s) {
        MUtil.playAll(s, MeliConfig.SCREEN_SOUND.get(),
                MeliConfig.SCREEN_SOUND_VOLUME.get().floatValue(),
                MeliConfig.SCREEN_SOUND_PITCH.get().floatValue(), SoundSource.MASTER);
    }

    // ---------- modo jugadores ----------
    private static void putTitle(MinecraftServer s) {
        set(resolve(s).title(), white(MeliConfig.SCREEN_TITLE_TEXT.get()));
    }

    private static void put(MinecraftServer s, int n) {
        n = Math.max(0, Math.min(999, n));
        String t = String.format("%03d", n);
        Board b = resolve(s);
        set(b.left(), white(t.substring(0, 1)));
        set(b.middle(), white(t.substring(1, 2)));
        set(b.right(), white(t.substring(2, 3)));
        shown = n;
    }

    /** Muestra el numero directo (sin ruleta). */
    public static void showNumber(MinecraftServer s, int n) {
        rollGen++;
        rolling = false;
        putTitle(s);
        put(s, n);
    }

    /** Ruleta de numeros al azar y al final el numero real (como el /screen viejo). */
    public static void roll(MinecraftServer s, int target, int frames) {
        int gen = ++rollGen;
        putTitle(s);
        if (frames <= 0) {
            rolling = false;
            put(s, target);
            return;
        }
        rolling = true;
        step(s, target, frames, gen);
    }

    private static void step(MinecraftServer s, int target, int left, int gen) {
        if (gen != rollGen) return;
        sound(s);
        if (left <= 0) {
            rolling = false;
            put(s, target);
            return;
        }
        Board b = resolve(s);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        set(b.left(), white(String.valueOf(r.nextInt(1, 10))));
        set(b.middle(), white(String.valueOf(r.nextInt(1, 10))));
        set(b.right(), white(String.valueOf(r.nextInt(1, 10))));
        Scheduler.after(MeliConfig.SCREEN_ROLL_FRAME_TICKS.get(), () -> step(s, target, left - 1, gen));
    }

    /** Textos sueltos para cada display (como el /screen a b c viejo). */
    public static void setRaw(MinecraftServer s, String a, String b2, String c) {
        rollGen++;
        rolling = false;
        Board b = resolve(s);
        set(b.left(), white(a));
        set(b.middle(), white(b2));
        set(b.right(), white(c));
    }

    // ---------- modo votacion ----------
    public static void showVote(MinecraftServer s) {
        LockData d = LockData.get(s);
        Board b = resolve(s);
        set(b.title(), white(""));
        set(b.left(), Component.literal(String.valueOf(d.voteO))
                .withStyle(voteColored ? ChatFormatting.BLUE : ChatFormatting.WHITE));
        set(b.middle(), white("|"));
        set(b.right(), Component.literal(String.valueOf(d.voteX))
                .withStyle(voteColored ? ChatFormatting.DARK_RED : ChatFormatting.WHITE));
    }

    // ---------- general ----------
    /** Vuelve a dibujar lo que corresponde segun el modo actual. */
    public static void refresh(MinecraftServer s) {
        last.clear();
        LockData d = LockData.get(s);
        switch (d.screenMode) {
            case "players" -> {
                rollGen++;
                rolling = false;
                putTitle(s);
                put(s, d.screenAuto ? aliveCount(s) : Math.max(shown, 0));
            }
            case "vote" -> showVote(s);
            default -> { }
        }
    }

    /** Se llama cada tick del servidor: si el modo auto esta activo, baja el numero cuando eliminan a alguien. */
    public static void tick(MinecraftServer s) {
        if (s.getTickCount() % MeliConfig.SCREEN_AUTO_TICKS.get() != 0) return;
        LockData d = LockData.get(s);
        if (!d.screenAuto || !"players".equals(d.screenMode) || rolling) return;
        int n = Math.min(999, aliveCount(s));
        if (n == shown) return;
        int frames = MeliConfig.SCREEN_AUTO_ROLL_FRAMES.get();
        if (shown < 0 || frames <= 0) showNumber(s, n);
        else roll(s, n, frames);
    }

    public static String status(MinecraftServer s) {
        LockData d = LockData.get(s);
        Board b = resolve(s);
        return "Pantalla: modo=" + d.screenMode + ", auto=" + (d.screenAuto ? "on" : "off")
                + ", mostrando=" + shown + ", vivos ahora=" + aliveCount(s)
                + "\nDisplays encontrados: titulo=" + b.title().size() + ", izq=" + b.left().size()
                + ", centro=" + b.middle().size() + ", der=" + b.right().size()
                + (b.left().isEmpty() ? "\n(Si salen en 0, revisa los tags de los text_display y la dimension en el config)" : "");
    }
}
