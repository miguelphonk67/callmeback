package com.meliutils;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Revision del cliente (mejor esfuerzo), en un hilo aparte para no congelar el juego:
 * mods cargados, archivos de la instancia, CONTENIDO de los jars de mods/, argumentos de Java,
 * classpath, hilos y pilas de ejecucion.
 */
public class ClientScanner {
    private record Result(List<String> findings, String summary) { }

    public static void handle(List<String> keywords) {
        Thread t = new Thread(() -> {
            Result r;
            try {
                r = scan(keywords);
            } catch (Throwable ex) {
                r = new Result(new ArrayList<>(), "error: " + ex);
            }
            final Result res = r;
            Minecraft.getInstance().execute(() ->
                    Net.CH.sendToServer(new ScanReportPacket(res.findings(), res.summary())));
        }, "scan-worker");
        t.setDaemon(true);
        t.start();
    }

    private static String hit(String text, List<String> kws) {
        if (text == null) return null;
        String t = text.toLowerCase(Locale.ROOT);
        for (String k : kws) if (!k.isBlank() && t.contains(k)) return k;
        return null;
    }

    private static void add(List<String> out, String where, String what, String kw) {
        String s = where + ":" + (what.length() > 70 ? what.substring(0, 70) : what) + " [" + kw + "]";
        if (out.size() < 20) out.add(s);
    }

    private static Result scan(List<String> keywords) {
        List<String> kws = new ArrayList<>();
        for (String k : keywords) kws.add(k.toLowerCase(Locale.ROOT));
        List<String> out = new ArrayList<>();
        int mods = 0, jars = 0, files = 0, threads = 0;

        try { // mods cargados
            for (IModInfo m : ModList.get().getMods()) {
                mods++;
                String all = m.getModId() + " " + m.getDisplayName() + " " + m.getOwningFile().getFile().getFileName();
                String k = hit(all, kws);
                if (k != null) add(out, "mod", m.getModId(), k);
            }
        } catch (Throwable ignored) { }

        try { // nombres de archivos de la instancia (2 niveles: mods/, config/, etc.)
            try (Stream<Path> s = Files.walk(FMLPaths.GAMEDIR.get(), 2)) {
                for (Path f : (Iterable<Path>) s::iterator) {
                    if (++files > 5000) break;
                    Path n = f.getFileName();
                    String k = n == null ? null : hit(n.toString(), kws);
                    if (k != null) add(out, "archivo", n.toString(), k);
                }
            }
        } catch (Throwable ignored) { }

        try { // contenido de cada .jar de mods/ (detecta jars renombrados)
            try (Stream<Path> s = Files.list(FMLPaths.MODSDIR.get())) {
                for (Path f : (Iterable<Path>) s::iterator) {
                    String name = f.getFileName().toString();
                    if (!name.toLowerCase(Locale.ROOT).endsWith(".jar")) continue;
                    jars++;
                    try (ZipFile z = new ZipFile(f.toFile())) {
                        Enumeration<? extends ZipEntry> en = z.entries();
                        int n = 0;
                        while (en.hasMoreElements() && n++ < 30000) {
                            String entry = en.nextElement().getName();
                            String k = hit(entry, kws);
                            if (k != null) { add(out, "contenido", name + "!" + entry, k); break; }
                        }
                    } catch (Throwable ignored) { }
                }
            }
        } catch (Throwable ignored) { }

        try { // argumentos de la JVM (javaagent, etc.), comando de arranque y classpath
            for (String a : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                String k = hit(a, kws);
                if (k != null) add(out, "jvm", a, k);
            }
            String k = hit(System.getProperty("sun.java.command"), kws);
            if (k != null) add(out, "cmd", "sun.java.command", k);
            String cp = hit(System.getProperty("java.class.path"), kws);
            if (cp != null) add(out, "classpath", "java.class.path", cp);
        } catch (Throwable ignored) { }

        try { // hilos y clases que se estan ejecutando
            for (Map.Entry<Thread, StackTraceElement[]> en : Thread.getAllStackTraces().entrySet()) {
                threads++;
                String k = hit(en.getKey().getName(), kws);
                if (k != null) add(out, "hilo", en.getKey().getName(), k);
                for (StackTraceElement el : en.getValue()) {
                    String k2 = hit(el.getClassName(), kws);
                    if (k2 != null) { add(out, "pila", el.getClassName(), k2); break; }
                }
            }
        } catch (Throwable ignored) { }

        return new Result(out, "mods=" + mods + " jars=" + jars + " archivos=" + files + " hilos=" + threads);
    }
}
