package com.artillexstudios.jiujiuwarps.utils;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
/** UUID cooldowns cannot retain a disconnected player's entity graph. */
public final class ExpiringIds {
    private static final int MAX_ENTRIES = 2048;
    private final Map<UUID, Long> entries = new ConcurrentHashMap<>();
    public boolean has(UUID uuid) {
        Long until = entries.get(uuid);
        if (until == null) return false;
        if (until <= System.currentTimeMillis()) { entries.remove(uuid, until); return false; }
        return true;
    }
    public void add(UUID uuid, long millis) {
        long now = System.currentTimeMillis();
        entries.entrySet().removeIf(entry -> entry.getValue() <= now);
        if (entries.size() >= MAX_ENTRIES && !entries.containsKey(uuid)) {
            entries.entrySet().stream()
                    .min(Map.Entry.comparingByValue())
                    .ifPresent(entry -> entries.remove(entry.getKey(), entry.getValue()));
        }
        entries.put(uuid, now + Math.clamp(millis, 0, 300_000));
    }
    public void remove(UUID uuid) { entries.remove(uuid); }
    public void clear() { entries.clear(); }
}
