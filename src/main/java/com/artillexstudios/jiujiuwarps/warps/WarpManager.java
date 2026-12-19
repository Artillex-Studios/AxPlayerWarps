package com.artillexstudios.jiujiuwarps.warps;

import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class WarpManager {
    private static final List<Warp> warps = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void load() {
        JiuJiuWarp.getThreadedQueue().submit(() -> {
            JiuJiuWarp.getDatabase().loadWarps();
        });
    }

    public static List<Warp> getWarps() { return Collections.unmodifiableList(warps); }

    public static List<Warp> getWarps(OfflinePlayer offlinePlayer) {
        return getWarps(offlinePlayer.getUniqueId());
    }

    public static List<Warp> getWarps(UUID uuid) {
        List<Warp> collected = new ArrayList<>();
        for (Warp warp : warps) {
            if (!warp.getOwner().equals(uuid)) continue;
            collected.add(warp);
        }
        return collected;
    }

    private static final java.util.Map<Integer,Warp> ids = new java.util.concurrent.ConcurrentHashMap<>();
    public static Warp getWarp(int id) {
        Warp cached=ids.get(id);
        if(cached != null) return cached;
        for(Warp warp:warps) if(warp.getId()==id) { ids.put(id,warp); return warp; }
        ids.remove(id); return null;
    }
    public static void add(Warp warp) { ids.put(warp.getId(),warp); warps.add(warp); }
    public static void remove(Warp warp) {
        ids.remove(warp.getId(),warp);
        if (warps.remove(warp)) warp.dispose();
    }
    public static void clear() { warps.forEach(Warp::dispose); warps.clear(); ids.clear(); }

    @Nullable
    public static Warp getWarp(String name) {
        return getWarp(name, false);
    }

    @Nullable
    public static Warp getWarp(String name, boolean caseSensitive) {
        Warp matching = null; // first look for exact matches, if none are found, then insensitive matches are also good
        for (Warp warp : warps) {
            if (warp.getName().equals(name)) {
                return warp;
            }
            if (caseSensitive) continue;
            if (!warp.getName().equalsIgnoreCase(name)) continue;
            matching = warp;
        }
        return matching;
    }
}
