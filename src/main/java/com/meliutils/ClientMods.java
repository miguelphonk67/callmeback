package com.meliutils;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Recoge los mods del cliente agrupados por archivo .jar. */
public class ClientMods {
    private static final Set<String> SKIP = Set.of("minecraft", "forge");

    public static void handle() {
        Map<String, List<String>> byJar = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        try {
            for (IModInfo m : ModList.get().getMods()) {
                String jar = m.getOwningFile().getFile().getFileName();
                byJar.computeIfAbsent(jar, k -> new ArrayList<>()).add(m.getModId());
            }
        } catch (Throwable ignored) { }

        List<String> loaded = new ArrayList<>();
        for (var en : byJar.entrySet()) {
            if (SKIP.containsAll(en.getValue())) continue; // jar de forge/minecraft
            loaded.add(en.getKey() + "|" + String.join(",", en.getValue()));
        }

        List<String> extra = new ArrayList<>();
        try {
            try (Stream<Path> s = Files.list(FMLPaths.MODSDIR.get())) {
                s.map(f -> f.getFileName().toString())
                        .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".jar"))
                        .filter(n -> !byJar.containsKey(n))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .forEach(extra::add);
            }
        } catch (Throwable ignored) { }

        Net.CH.sendToServer(new ModsReportPacket(loaded, extra));
    }
}
