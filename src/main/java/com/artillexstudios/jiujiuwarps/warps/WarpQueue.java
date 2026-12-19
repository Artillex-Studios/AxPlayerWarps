package com.artillexstudios.jiujiuwarps.warps;
import com.artillexstudios.jiujiuwarps.utils.Tasks;
import org.bukkit.entity.Player;
import java.util.Objects;
import java.util.UUID;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import static com.artillexstudios.jiujiuwarps.JiuJiuWarp.CONFIG;
import static com.artillexstudios.jiujiuwarps.JiuJiuWarp.MESSAGEUTILS;

public final class WarpQueue {
    private static final Map<UUID, Pending> queue = new ConcurrentHashMap<>();
    private static final java.util.Set<UUID> inFlight = ConcurrentHashMap.newKeySet();
    private static final AtomicLong sequence = new AtomicLong();

    private static final class Pending {
        private final long token;
        private final Player player;
        private final TeleportData data;
        private volatile Runnable cancel = () -> {};

        private Pending(long token, Player player, TeleportData data) {
            this.token = token;
            this.player = player;
            this.data = data;
        }
    }

    public static void start() {}
    public static boolean begin(Player player) { return inFlight.add(player.getUniqueId()); }
    public static void finish(Player player) { inFlight.remove(player.getUniqueId()); }

    public static void addToQueue(Player player,Warp warp) {
        remove(player);
        TeleportData data = new TeleportData(warp, System.currentTimeMillis(), warp.getLocation(), warp.getCurrency(), warp.getTeleportPrice());
        Pending pending = new Pending(sequence.incrementAndGet(), player, data);
        pending.cancel = Tasks.repeat(player, () -> {
            if (queue.get(player.getUniqueId()) != pending) {
                pending.cancel.run();
                return;
            }
            if (!player.isOnline()) { remove(player, pending); return; }
            long spent=(System.currentTimeMillis()-data.date())/1000;
            long delay=Math.max(0,CONFIG.getLong("teleport-delay-seconds"));
            if(spent<delay) { MESSAGEUTILS.sendLang(player,"teleport.in",Map.of("%seconds%",String.valueOf(delay-spent))); return; }
            remove(player, pending);
            if(!warp.getLocation().equals(data.location()) || warp.getTeleportPrice()!=data.teleportPrice() || !Objects.equals(warp.getCurrency(),data.currency())) MESSAGEUTILS.sendLang(player,"errors.warp-changed");
            else warp.completeTeleportPlayer(player);
        }, 20, () -> remove(player, pending));
        queue.put(player.getUniqueId(), pending);
    }

    public static boolean isQueued(Player player) {
        Pending pending = queue.get(player.getUniqueId());
        return pending != null && pending.player == player;
    }

    public static void remove(Player player) {
        Pending pending = queue.get(player.getUniqueId());
        if (pending != null && pending.player == player) remove(player, pending);
    }

    private static void remove(Player player, Pending pending) {
        if (!queue.remove(player.getUniqueId(), pending)) return;
        pending.cancel.run();
    }

    public static void stop() {
        queue.values().forEach(pending -> {
            if (queue.remove(pending.player.getUniqueId(), pending)) pending.cancel.run();
        });
        queue.clear();
        inFlight.clear();
    }
}
