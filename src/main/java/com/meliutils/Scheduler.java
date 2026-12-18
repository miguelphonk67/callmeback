package com.meliutils;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Ejecuta tareas "dentro de N ticks" en el hilo del servidor. */
public class Scheduler {
    private static final Logger LOG = LogUtils.getLogger();

    private record Task(long at, Runnable run) { }

    private static final List<Task> tasks = new ArrayList<>();
    private static long now = 0;

    public static void after(long ticks, Runnable run) {
        tasks.add(new Task(now + Math.max(0, ticks), run));
    }

    public static void tick() {
        now++;
        if (tasks.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Iterator<Task> it = tasks.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.at() <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Throwable ex) {
                LOG.error("[MeliUtils] error en tarea programada", ex);
            }
        }
    }

    public static void clear() { tasks.clear(); }
}
