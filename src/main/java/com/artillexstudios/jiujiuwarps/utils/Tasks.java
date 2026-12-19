package com.artillexstudios.jiujiuwarps.utils;

import com.artillexstudios.jiujiuwarps.JiuJiuWarp;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** All plugin-owned scheduling uses the public Paper/Folia API. */
public final class Tasks {
    private static final boolean FOLIA = detectFolia();
    private static final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private Tasks() {}

    private static boolean detectFolia() {
        try { Class.forName("io.papermc.paper.threadedregions.RegionizedServer"); return true; }
        catch (ClassNotFoundException ignored) { return false; }
    }

    public static boolean owns(Player player) {
        return FOLIA ? Bukkit.isOwnedByCurrentRegion(player) : Bukkit.isPrimaryThread();
    }

    public static CompletableFuture<Void> player(Player player, Runnable action) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        var plugin = JiuJiuWarp.getInstance();
        if (plugin == null || !plugin.isEnabled()) {
            future.completeExceptionally(new CancellationException("Plugin stopped"));
            return future;
        }
        pending.add(future);
        future.whenComplete((ignored, error) -> pending.remove(future));
        Runnable execute = () -> {
            try {
                if (!player.isOnline()) throw new CancellationException("Player left");
                action.run();
                future.complete(null);
            } catch (Throwable error) { future.completeExceptionally(error); }
        };
        if (owns(player)) execute.run();
        else if (FOLIA) {
            var task = player.getScheduler().run(plugin, ignored -> execute.run(),
                    () -> future.completeExceptionally(new CancellationException("Player retired")));
            if (task == null) future.completeExceptionally(new CancellationException("Player retired"));
        } else Bukkit.getScheduler().runTask(plugin, execute);
        return future;
    }

    public static void region(Location location, Runnable action) {
        var plugin = JiuJiuWarp.getInstance();
        if (plugin == null || !plugin.isEnabled()) return;
        if (FOLIA) Bukkit.getRegionScheduler().run(plugin, location, ignored -> action.run());
        else Bukkit.getScheduler().runTask(plugin, action);
    }

    public static void global(Runnable action) {
        var plugin = JiuJiuWarp.getInstance();
        if (plugin == null || !plugin.isEnabled()) return;
        if (FOLIA) Bukkit.getGlobalRegionScheduler().run(plugin, ignored -> action.run());
        else Bukkit.getScheduler().runTask(plugin, action);
    }

    public static Runnable repeat(Player player, Runnable action, long period) {
        return repeat(player, action, period, () -> {});
    }

    public static Runnable repeat(Player player, Runnable action, long period, Runnable retired) {
        long ticks = Math.max(1, period);
        var plugin = JiuJiuWarp.getInstance();
        if (plugin == null || !plugin.isEnabled()) return () -> {};
        if (FOLIA) {
            ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, ignored -> action.run(), retired, ticks, ticks);
            return () -> { if (task != null) task.cancel(); };
        }
        var task = Bukkit.getScheduler().runTaskTimer(plugin, action, ticks, ticks);
        return task::cancel;
    }

    public static void stop() {
        pending.forEach(future -> future.cancel(false));
        pending.clear();
    }
}
