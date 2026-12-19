package com.artillexstudios.jiujiuwarps.world;

import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import com.artillexstudios.jiujiuwarps.utils.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class WorldManager {
    /* World objects are region-owned and must not be retained by a global cache. */
    private static final ConcurrentHashMap<String, Integer> worlds = new ConcurrentHashMap<>();

    public static void reload() {
        worlds.clear();

        Tasks.global(() -> {
            List<String> names = Bukkit.getWorlds().stream().map(World::getName).toList();
            JiuJiuWarp.getThreadedQueue().submit(() -> {
                for (String name : names) worlds.put(name, JiuJiuWarp.getDatabase().getWorldId(name));
            });
        });
    }

    public static ConcurrentHashMap<String, Integer> getWorlds() {
        return worlds;
    }

    public static void onWorldLoad(World world) {
        String name = world.getName();
        JiuJiuWarp.getThreadedQueue().submit(() -> {
            WorldManager.getWorlds().put(name, JiuJiuWarp.getDatabase().getWorldId(name));
        });
    }

    public static void onWorldUnload(World world) {
        WorldManager.getWorlds().remove(world.getName());
    }
}
