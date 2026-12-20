package dev.granite.graniteskills.fabric;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Disposable-server probes: record XP gain shown in boss bar / action bar notifications. */
public final class FabricXpNotificationCapture {

    public record Event(double xpGained, long nanoTime) {}

    private static final ConcurrentHashMap<UUID, List<Event>> EVENTS = new ConcurrentHashMap<>();

    private FabricXpNotificationCapture() {}

    public static void record(UUID playerId, double xpGained) {
        if (playerId == null || xpGained <= 0.0) {
            return;
        }
        EVENTS.computeIfAbsent(playerId, id -> new CopyOnWriteArrayList<>()).add(new Event(xpGained, System.nanoTime()));
    }

    public static List<Event> snapshot(UUID playerId) {
        List<Event> list = EVENTS.get(playerId);
        return list == null ? List.of() : List.copyOf(list);
    }

    public static double sumXp(UUID playerId) {
        double sum = 0.0;
        for (Event e : snapshot(playerId)) {
            sum += e.xpGained();
        }
        return sum;
    }

    public static void clear(UUID playerId) {
        if (playerId != null) {
            EVENTS.remove(playerId);
        }
    }
}
