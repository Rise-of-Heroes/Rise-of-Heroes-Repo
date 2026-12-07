package com.plusultra.quirk;

import com.plusultra.PlusUltra;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/** Ejecuta tareas unos ticks despues (para animar ataques: ondas que se expanden, rayos que viajan, explosiones en cadena). */
@EventBusSubscriber(modid = PlusUltra.MODID)
public class Scheduler {
    private record Task(long runAt, Runnable action) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    /** Ejecuta action dentro de delayTicks ticks del servidor (0 = lo antes posible, en el siguiente tick). */
    public static void later(int delayTicks, Runnable action) {
        TASKS.add(new Task(now + Math.max(1, delayTicks), action));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        now++;
        if (TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        for (Task t : TASKS) {
            if (t.runAt() <= now) due.add(t);
        }
        TASKS.removeAll(due);
        for (Task t : due) {
            try {
                t.action().run();
            } catch (Exception e) {
                // una animacion rota no debe tumbar el servidor
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TASKS.clear();
    }
}
